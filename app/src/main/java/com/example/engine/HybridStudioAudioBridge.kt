package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.data.remote.NetworkClientProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class HybridPlaybackOutcome(
  val usedLinkedMediaPlayer: Boolean,
  val fellBackToDsp: Boolean,
  val statusMessage: String,
  val resolvedCachePath: String? = null,
)

/**
 * Clean Hybrid Audio Playback Bridge uniting Android [MediaPlayer] (for local SAF audio files,
 * cached official PokéAPI `.ogg` cries, and linked custom tracks) with [OmniHardwareAudioEngine]
 * (100% offline 44.1kHz 64-step multi-hardware procedural DSP synth).
 *
 * Guarantees:
 * - Zero background audio leaks: full cleanup via [stopAllPlayback] on `ON_STOP` and [release] on `onCleared()`.
 * - Respects Master Volume and Mute across both MediaPlayer and AudioTrack engines.
 * - Automatic, transparent fallback to [OmniHardwareAudioEngine] whenever offline, when a track has no direct stream,
 *   or if MediaPlayer fails to prepare/decode.
 * - Persistent local disk caching (`cacheDir/audio_library_cache/`) so official cries and linked streams
 *   work offline once played.
 */
class HybridStudioAudioBridge(
  private val dspEngine: OmniHardwareAudioEngine,
  private val httpClient: OkHttpClient = NetworkClientProvider.sharedOkHttpClient,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val playerLock = Any()

  @Volatile private var activeBgmPlayer: MediaPlayer? = null
  @Volatile private var activeCryPlayer: MediaPlayer? = null
  @Volatile private var activeLinkedBgmTrackId: String? = null
  @Volatile private var bgmLoadJob: Job? = null
  @Volatile private var cryLoadJob: Job? = null

  @Volatile var isMuted: Boolean = dspEngine.isMuted
    private set

  @Volatile var masterVolume: Float = dspEngine.masterVolume
    private set

  fun setMuted(muted: Boolean) {
    isMuted = muted
    dspEngine.setMuted(muted)
    applyMediaPlayerVolume()
  }

  fun setMasterVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    masterVolume = clamped
    dspEngine.setMasterVolume(clamped)
    applyMediaPlayerVolume()
  }

  private fun applyMediaPlayerVolume() {
    val gain = if (isMuted) 0f else masterVolume
    synchronized(playerLock) {
      runCatching { activeBgmPlayer?.setVolume(gain, gain) }
      runCatching { activeCryPlayer?.setVolume(gain, gain) }
    }
  }

  /**
   * Plays a BGM track in either [AudioPlaybackEngineMode.DSP_OMNI_HARDWARE] or
   * [AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM] (with automatic offline fallback to DSP).
   */
  fun playBgmTrack(
    context: Context,
    track: LinkedAudioTrackSpec,
    mode: AudioPlaybackEngineMode,
    dynamicState: DynamicBattleAudioState = dspEngine.activeDynamicState,
    onOutcome: (HybridPlaybackOutcome) -> Unit = {},
  ) {
    bgmLoadJob?.cancel()
    if (mode == AudioPlaybackEngineMode.DSP_OMNI_HARDWARE || track.streamUrlOrUri.isBlank()) {
      stopLinkedBgmPlayerLocked()
      dspEngine.playBgm(track.fallbackBgmThemeId, dynamicState)
      val reason = if (mode == AudioPlaybackEngineMode.DSP_OMNI_HARDWARE) {
        "Playing Omni-Hardware 44.1kHz DSP: ${track.fallbackBgmThemeId.displayName}"
      } else {
        "Offline / Reference Track → Seamless Omni-Hardware DSP (${track.fallbackBgmThemeId.displayName})"
      }
      onOutcome(
        HybridPlaybackOutcome(
          usedLinkedMediaPlayer = false,
          fellBackToDsp = mode == AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM,
          statusMessage = reason,
        ),
      )
      return
    }

    // Attempt linked / SAF audio via MediaPlayer with automatic fallback to DSP
    bgmLoadJob = scope.launch {
      val resolvedSource = resolvePlayableSource(context, track.streamUrlOrUri, subDir = "bgm")
      if (resolvedSource == null) {
        stopLinkedBgmPlayerLocked()
        dspEngine.playBgm(track.fallbackBgmThemeId, dynamicState)
        withContext(Dispatchers.Main) {
          onOutcome(
            HybridPlaybackOutcome(
              usedLinkedMediaPlayer = false,
              fellBackToDsp = true,
              statusMessage = "Offline / Stream unavailable → Automatic Omni-Hardware DSP (${track.fallbackBgmThemeId.displayName})",
            ),
          )
        }
        return@launch
      }

      val started = startLoopingMediaPlayer(context, resolvedSource, track.trackId)
      if (started) {
        dspEngine.stopBgmImmediate()
        withContext(Dispatchers.Main) {
          onOutcome(
            HybridPlaybackOutcome(
              usedLinkedMediaPlayer = true,
              fellBackToDsp = false,
              statusMessage = "Playing Linked/SAF Audio: ${track.title}",
              resolvedCachePath = (resolvedSource as? PlayableSource.LocalFile)?.file?.absolutePath,
            ),
          )
        }
      } else {
        stopLinkedBgmPlayerLocked()
        dspEngine.playBgm(track.fallbackBgmThemeId, dynamicState)
        withContext(Dispatchers.Main) {
          onOutcome(
            HybridPlaybackOutcome(
              usedLinkedMediaPlayer = false,
              fellBackToDsp = true,
              statusMessage = "Audio decode fallback → Omni-Hardware DSP (${track.fallbackBgmThemeId.displayName})",
            ),
          )
        }
      }
    }
  }

  /**
   * Synchronous/suspend test-friendly helper that plays a Pokémon cry in Official Latest, Official Legacy,
   * or Procedural Omni-Hardware Synth mode, caching official `.ogg` cries locally and falling back cleanly
   * to [OmniHardwareAudioEngine.playPokemonCry] whenever offline or unavailable.
   */
  suspend fun playSpeciesCrySuspend(
    context: Context,
    dexNumber: Int,
    primaryType: String,
    secondaryType: String = "",
    baseHp: Int = 70,
    baseAtk: Int = 80,
    baseSpe: Int = 80,
    cryMode: PokemonCryPlaybackMode = PokemonCryPlaybackMode.PROCEDURAL_DSP,
  ): HybridPlaybackOutcome {
    if (isMuted || masterVolume <= 0.01f) {
      return HybridPlaybackOutcome(
        usedLinkedMediaPlayer = false,
        fellBackToDsp = false,
        statusMessage = "Audio muted.",
      )
    }

    if (cryMode == PokemonCryPlaybackMode.PROCEDURAL_DSP) {
      dspEngine.playPokemonCry(dexNumber, primaryType, secondaryType, baseHp, baseAtk, baseSpe)
      return HybridPlaybackOutcome(
        usedLinkedMediaPlayer = false,
        fellBackToDsp = false,
        statusMessage = "Played Omni-Hardware Synth Cry (#${dexNumber.toString().padStart(4, '0')})",
      )
    }

    val crySpec = LinkedPokemonAudioCatalog.resolveOfficialCryUrls(dexNumber)
    val chosenUrl = when {
      cryMode == PokemonCryPlaybackMode.OFFICIAL_LEGACY && crySpec.hasLegacyCry -> crySpec.legacyUrl
      else -> crySpec.latestUrl
    }
    val modeLabel = if (cryMode == PokemonCryPlaybackMode.OFFICIAL_LEGACY && crySpec.hasLegacyCry) {
      "Official Legacy Cry"
    } else {
      "Official Latest Cry"
    }

    val resolved = withContext(Dispatchers.IO) {
      resolvePlayableSource(context, chosenUrl, subDir = "cries")
    }
    if (resolved != null && startOneShotCryPlayer(context, resolved)) {
      return HybridPlaybackOutcome(
        usedLinkedMediaPlayer = true,
        fellBackToDsp = false,
        statusMessage = "Played $modeLabel (#${dexNumber.toString().padStart(4, '0')}, cached offline)",
        resolvedCachePath = (resolved as? PlayableSource.LocalFile)?.file?.absolutePath,
      )
    }

    // Automatic offline / decode fallback to procedural multi-hardware synth cry
    dspEngine.playPokemonCry(dexNumber, primaryType, secondaryType, baseHp, baseAtk, baseSpe)
    return HybridPlaybackOutcome(
      usedLinkedMediaPlayer = false,
      fellBackToDsp = true,
      statusMessage = "Offline cry fallback → Omni-Hardware Synth Cry (#${dexNumber.toString().padStart(4, '0')})",
    )
  }

  fun playSpeciesCryAsync(
    context: Context,
    dexNumber: Int,
    primaryType: String,
    secondaryType: String = "",
    baseHp: Int = 70,
    baseAtk: Int = 80,
    baseSpe: Int = 80,
    cryMode: PokemonCryPlaybackMode = PokemonCryPlaybackMode.PROCEDURAL_DSP,
    onOutcome: (HybridPlaybackOutcome) -> Unit = {},
  ) {
    cryLoadJob?.cancel()
    cryLoadJob = scope.launch {
      val outcome = playSpeciesCrySuspend(
        context = context,
        dexNumber = dexNumber,
        primaryType = primaryType,
        secondaryType = secondaryType,
        baseHp = baseHp,
        baseAtk = baseAtk,
        baseSpe = baseSpe,
        cryMode = cryMode,
      )
      withContext(Dispatchers.Main) {
        onOutcome(outcome)
      }
    }
  }

  fun stopAllBgm() {
    bgmLoadJob?.cancel()
    bgmLoadJob = null
    stopLinkedBgmPlayerLocked()
    dspEngine.stopBgm()
  }

  fun stopAllPlayback() {
    bgmLoadJob?.cancel()
    bgmLoadJob = null
    cryLoadJob?.cancel()
    cryLoadJob = null
    stopLinkedBgmPlayerLocked()
    stopCryPlayerLocked()
    dspEngine.stopBgmImmediate()
  }

  fun release() {
    stopAllPlayback()
    dspEngine.releaseAll()
    scope.cancel()
  }

  fun isLinkedBgmActive(): Boolean = synchronized(playerLock) {
    activeBgmPlayer != null && activeLinkedBgmTrackId != null
  }

  private sealed interface PlayableSource {
    data class LocalFile(val file: File) : PlayableSource
    data class ContentUri(val uri: Uri) : PlayableSource
  }

  private fun resolvePlayableSource(
    context: Context,
    urlOrUri: String,
    subDir: String,
  ): PlayableSource? {
    val trimmed = urlOrUri.trim()
    if (trimmed.isEmpty()) return null

    if (trimmed.startsWith("content://", ignoreCase = true)) {
      return runCatching { PlayableSource.ContentUri(Uri.parse(trimmed)) }.getOrNull()
    }
    if (trimmed.startsWith("file://", ignoreCase = true)) {
      val path = Uri.parse(trimmed).path ?: return null
      val f = File(path)
      return if (f.exists() && f.length() > 0L) PlayableSource.LocalFile(f) else null
    }
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
      val cached = resolveOrDownloadCachedHttpAudio(context, trimmed, subDir)
      return cached?.let { PlayableSource.LocalFile(it) }
    }
    val direct = File(trimmed)
    return if (direct.exists() && direct.length() > 0L) PlayableSource.LocalFile(direct) else null
  }

  /**
   * Downloads and caches an HTTP(S) audio resource (such as PokéAPI official cries or linked tracks)
   * into `cacheDir/audio_library_cache/<subDir>/` so subsequent playback works 100% offline.
   */
  fun resolveOrDownloadCachedHttpAudio(
    context: Context,
    url: String,
    subDir: String = "cries",
  ): File? {
    val cacheRoot = File(File(context.cacheDir, "audio_library_cache"), subDir).apply { mkdirs() }
    val ext = url.substringBefore('?').substringAfterLast('.', "ogg").take(5)
      .filter { it.isLetterOrDigit() }.ifBlank { "ogg" }
    val hash = sha256Hex(url).take(20)
    val targetFile = File(cacheRoot, "${hash}.$ext")
    if (targetFile.exists() && targetFile.length() > 32L) {
      return targetFile
    }
    return runCatching {
      val request = Request.Builder().url(url).build()
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return null
        val bytes = response.body?.bytes() ?: return null
        if (bytes.size < 32) return null
        val tmpFile = File(cacheRoot, "${hash}.tmp")
        FileOutputStream(tmpFile).use { fos -> fos.write(bytes) }
        if (targetFile.exists()) targetFile.delete()
        tmpFile.renameTo(targetFile)
        targetFile
      }
    }.getOrNull()
  }

  private fun startLoopingMediaPlayer(
    context: Context,
    source: PlayableSource,
    trackId: String,
  ): Boolean {
    return runCatching {
      val mp = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
        )
        when (source) {
          is PlayableSource.LocalFile -> setDataSource(source.file.absolutePath)
          is PlayableSource.ContentUri -> setDataSource(context, source.uri)
        }
        isLooping = true
        prepare()
        val gain = if (isMuted) 0f else masterVolume
        setVolume(gain, gain)
        start()
      }
      synchronized(playerLock) {
        val prev = activeBgmPlayer
        activeBgmPlayer = mp
        activeLinkedBgmTrackId = trackId
        if (prev != null) {
          runCatching { prev.stop() }
          runCatching { prev.release() }
        }
      }
      true
    }.getOrDefault(false)
  }

  private fun startOneShotCryPlayer(
    context: Context,
    source: PlayableSource,
  ): Boolean {
    return runCatching {
      val mp = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        when (source) {
          is PlayableSource.LocalFile -> setDataSource(source.file.absolutePath)
          is PlayableSource.ContentUri -> setDataSource(context, source.uri)
        }
        isLooping = false
        setOnCompletionListener { finished ->
          synchronized(playerLock) {
            if (activeCryPlayer === finished) {
              activeCryPlayer = null
            }
          }
          runCatching { finished.release() }
        }
        setOnErrorListener { errored, _, _ ->
          synchronized(playerLock) {
            if (activeCryPlayer === errored) {
              activeCryPlayer = null
            }
          }
          runCatching { errored.release() }
          true
        }
        prepare()
        val gain = if (isMuted) 0f else masterVolume
        setVolume(gain, gain)
        start()
      }
      synchronized(playerLock) {
        val prev = activeCryPlayer
        activeCryPlayer = mp
        if (prev != null) {
          runCatching { prev.stop() }
          runCatching { prev.release() }
        }
      }
      true
    }.getOrDefault(false)
  }

  private fun stopLinkedBgmPlayerLocked() {
    val prev = synchronized(playerLock) {
      val p = activeBgmPlayer
      activeBgmPlayer = null
      activeLinkedBgmTrackId = null
      p
    }
    if (prev != null) {
      runCatching { prev.stop() }
      runCatching { prev.release() }
    }
  }

  private fun stopCryPlayerLocked() {
    val prev = synchronized(playerLock) {
      val p = activeCryPlayer
      activeCryPlayer = null
      p
    }
    if (prev != null) {
      runCatching { prev.stop() }
      runCatching { prev.release() }
    }
  }

  companion object {
    private fun sha256Hex(input: String): String {
      val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
      return digest.joinToString("") { "%02x".format(it) }
    }
  }
}

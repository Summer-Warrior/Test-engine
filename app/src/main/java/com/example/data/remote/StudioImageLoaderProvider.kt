package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shared Coil ImageLoader singleton backed by [NetworkClientProvider.sharedOkHttpClient]
 * with aggressive memory (25%) and persistent disk (64 MB) caching so linked official sprites,
 * 3D renders, and reference sheets remain available offline once viewed.
 */
object StudioImageLoaderProvider {
  @Volatile
  private var INSTANCE: ImageLoader? = null

  fun get(context: Context): ImageLoader {
    return INSTANCE ?: synchronized(this) {
      INSTANCE ?: buildImageLoader(context.applicationContext).also { INSTANCE = it }
    }
  }

  private fun buildImageLoader(appContext: Context): ImageLoader {
    val cacheDir = File(appContext.cacheDir, "coil_linked_asset_cache")
    return ImageLoader.Builder(appContext)
      .okHttpClient { NetworkClientProvider.sharedOkHttpClient }
      .memoryCache {
        MemoryCache.Builder(appContext)
          .maxSizePercent(0.25)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(cacheDir)
          .maxSizeBytes(64L * 1024L * 1024L)
          .build()
      }
      .memoryCachePolicy(CachePolicy.ENABLED)
      .diskCachePolicy(CachePolicy.ENABLED)
      .networkCachePolicy(CachePolicy.ENABLED)
      .respectCacheHeaders(false)
      .crossfade(false)
      .build()
  }

  /**
   * Loads any remote HTTP(S) URL (via cached Coil) or local SAF `content://` / `file://` URI
   * into a software-backed [Bitmap.Config.ARGB_8888] bitmap suitable for Canvas drawing,
   * Sprite Sheet Slicing, and [com.example.engine.SpritePixelMatrixEngine] pixel sampling.
   *
   * Returns `null` gracefully if offline and uncached, or if decoding fails.
   */
  suspend fun loadSoftwareBitmap(
    context: Context,
    urlOrUri: String,
    maxDimensionPx: Int = 1024,
  ): Bitmap? = withContext(Dispatchers.IO) {
    val trimmed = urlOrUri.trim()
    if (trimmed.isEmpty()) return@withContext null

    if (trimmed.startsWith("content://") || trimmed.startsWith("file://")) {
      return@withContext decodeLocalUriBitmap(context, Uri.parse(trimmed), maxDimensionPx)
    }

    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
      return@withContext runCatching {
        val loader = get(context)
        val request = ImageRequest.Builder(context.applicationContext)
          .data(trimmed)
          .allowHardware(false)
          .memoryCachePolicy(CachePolicy.ENABLED)
          .diskCachePolicy(CachePolicy.ENABLED)
          .build()
        val result = loader.execute(request)
        if (result is SuccessResult) {
          val drawable = result.drawable
          val raw = (drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
          ensureSoftwareArgb8888(raw)
        } else {
          null
        }
      }.getOrNull()
    }

    null
  }

  /**
   * Decodes a local SAF or file URI into a software ARGB_8888 Bitmap with safe downsampling.
   */
  fun decodeLocalUriBitmap(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 1024,
  ): Bitmap? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    }
    val rawW = bounds.outWidth
    val rawH = bounds.outHeight
    if (rawW <= 0 || rawH <= 0) return@runCatching null

    var sample = 1
    while (rawW / sample > maxDimensionPx || rawH / sample > maxDimensionPx) {
      sample *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
      inSampleSize = sample
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return@runCatching null

    ensureSoftwareArgb8888(decoded)
  }.getOrNull()

  private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap {
    return if (bitmap.config == Bitmap.Config.ARGB_8888 && !bitmap.isRecycled) {
      bitmap
    } else {
      bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
    }
  }
}

package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.local.LinkedAudioTrackEntity
import com.example.data.local.ProjectAudioAssignmentEntity
import java.util.UUID

enum class AudioTrackSourceCategory(val token: String, val label: String, val shortBadge: String) {
  OFFICIAL_MAINLINE("OFFICIAL_MAINLINE", "Gen I–IX Mainline", "MAINLINE"),
  OFFICIAL_SPINOFF("OFFICIAL_SPINOFF", "Spin-Offs & Anime", "SPIN-OFF"),
  FAN_REMIX("FAN_REMIX", "Fan Remixes & Soundfonts", "REMIX"),
  USER_SAF_AUDIO("USER_SAF_AUDIO", "My SAF Local Audio", "LOCAL SAF"),
  ADDON_MUSIC_PACK("ADDON_MUSIC_PACK", "Opt-In Music Add-Ons", "ADD-ON"),
  ;

  companion object {
    fun fromToken(token: String): AudioTrackSourceCategory =
      entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: OFFICIAL_MAINLINE
  }
}

enum class AudioContextCategory(val token: String, val label: String) {
  TITLE("TITLE", "Title"),
  TOWN_LAB("TOWN_LAB", "Town / Lab"),
  ROUTE_OVERWORLD("ROUTE_OVERWORLD", "Route / Overworld"),
  WILD_BATTLE("WILD_BATTLE", "Wild Battle"),
  TRAINER_BATTLE("TRAINER_BATTLE", "Trainer Battle"),
  RIVAL("RIVAL", "Rival"),
  GYM_TRIAL("GYM_TRIAL", "Gym / Trial"),
  ELITE_FOUR("ELITE_FOUR", "Elite Four"),
  CHAMPION("CHAMPION", "Champion"),
  LEGENDARY_BOSS("LEGENDARY_BOSS", "Legendary / Boss"),
  VILLAIN_TEAM("VILLAIN_TEAM", "Villain Team"),
  POSTGAME_FACILITY("POSTGAME_FACILITY", "Postgame / Facility"),
  VICTORY_FANFARE("VICTORY_FANFARE", "Victory / Fanfare"),
  ;

  companion object {
    fun fromToken(token: String): AudioContextCategory =
      entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: ROUTE_OVERWORLD
  }
}

enum class AudioPlaybackEngineMode(val token: String, val label: String, val shortBadge: String) {
  DSP_OMNI_HARDWARE("DSP_OMNI_HARDWARE", "Omni-Hardware 44.1kHz DSP", "DSP SYNTH"),
  LINKED_OFFICIAL_CUSTOM("LINKED_OFFICIAL_CUSTOM", "Linked Official / Custom", "LINKED A/B"),
  ;

  companion object {
    fun fromToken(token: String): AudioPlaybackEngineMode =
      entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: DSP_OMNI_HARDWARE
  }
}

enum class PokemonCryPlaybackMode(val token: String, val label: String, val shortLabel: String) {
  OFFICIAL_LATEST("OFFICIAL_LATEST", "Official Cry (Latest)", "Latest"),
  OFFICIAL_LEGACY("OFFICIAL_LEGACY", "Official Cry (Legacy)", "Legacy"),
  PROCEDURAL_DSP("PROCEDURAL_DSP", "Omni-Hardware Synth Cry", "DSP"),
  ;

  companion object {
    fun fromToken(token: String): PokemonCryPlaybackMode =
      entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: PROCEDURAL_DSP
  }
}

data class OfficialPokemonCrySpec(
  val dexNumber: Int,
  val latestUrl: String,
  val legacyUrl: String,
  val hasLegacyCry: Boolean,
)

data class AudioAssignmentSlot(
  val slotKey: String,
  val label: String,
  val groupLabel: String,
  val defaultDspThemeId: BgmThemeId,
)

/**
 * Unified descriptor for any music track in the PokéFusion Studio Audio Library:
 * - Official Mainline Gen I–IX eras across all 13 musical contexts
 * - Official Spin-Offs & Anime cross-media soundtracks
 * - Fan-made & soundfont remixes (GBC/GBA/DS/MSU-1)
 * - User-imported local Android SAF audio (.mp3/.ogg/.wav/.m4a)
 * - Strictly isolated opt-in Non-Pokémon Music Add-On Packs (`addonPackId.isNotBlank()`)
 */
data class LinkedAudioTrackSpec(
  val trackId: String,
  val title: String,
  val gameOrigin: String,
  val eraTag: String,
  val context: AudioContextCategory,
  val sourceCategory: AudioTrackSourceCategory,
  val fallbackBgmThemeId: BgmThemeId,
  val streamUrlOrUri: String = "",
  val sourcePageUrl: String = "",
  val addonPackId: String = "",
  val bpm: Int = fallbackBgmThemeId.bpm.toInt(),
  val accentHex: String = "#00F5D4",
  val description: String = "",
) {
  fun toRoomEntity(projectId: String = ""): LinkedAudioTrackEntity = LinkedAudioTrackEntity(
    trackId = trackId,
    projectId = projectId,
    title = title,
    eraTag = eraTag,
    contextTag = context.token,
    sourceCategory = sourceCategory.token,
    streamUrlOrUri = streamUrlOrUri,
    sourcePageUrl = sourcePageUrl,
    fallbackDspThemeId = fallbackBgmThemeId.id,
    addonPackId = addonPackId,
    bpm = bpm,
    accentHex = accentHex,
    notes = description.ifBlank { gameOrigin },
    updatedAtEpochMs = System.currentTimeMillis(),
  )

  companion object {
    fun fromRoomEntity(entity: LinkedAudioTrackEntity): LinkedAudioTrackSpec = LinkedAudioTrackSpec(
      trackId = entity.trackId,
      title = entity.title,
      gameOrigin = entity.notes.ifBlank { entity.eraTag },
      eraTag = entity.eraTag,
      context = AudioContextCategory.fromToken(entity.contextTag),
      sourceCategory = AudioTrackSourceCategory.fromToken(entity.sourceCategory),
      fallbackBgmThemeId = BgmThemeId.fromId(entity.fallbackDspThemeId),
      streamUrlOrUri = entity.streamUrlOrUri,
      sourcePageUrl = entity.sourcePageUrl,
      addonPackId = entity.addonPackId,
      bpm = entity.bpm.coerceIn(60, 220),
      accentHex = entity.accentHex,
      description = entity.notes,
    )
  }
}

/**
 * Complete Linked Pokémon Music, Official Cries (#0001–#1025), Fan/SAF Audio, and Opt-In Add-On Music Catalog.
 *
 * Every catalog track carries a curated 64-step [BgmThemeId] fallback on [OmniHardwareAudioEngine]
 * so 100% offline playback and 1-tap A/B comparison work seamlessly at all times.
 */
object LinkedPokemonAudioCatalog {

  const val SLOT_BATTLE_WILD = "battle:wild"
  const val SLOT_BATTLE_TRAINER = "battle:trainer"
  const val SLOT_BATTLE_RIVAL = "battle:rival"
  const val SLOT_BATTLE_GYM = "battle:gym"
  const val SLOT_BATTLE_VILLAIN = "battle:villain"
  const val SLOT_BATTLE_CHAMPION = "battle:champion"

  fun regionSlotKey(regionId: String): String = "region:${regionId.lowercase().trim()}"

  /**
   * Resolves PokéAPI's official modern (`latest`) and classic (`legacy`, Gen I–V #0001–#0649) cry `.ogg` URLs
   * for any Pokémon in the National Dex (#0001–#1025).
   */
  fun resolveOfficialCryUrls(dexNumber: Int): OfficialPokemonCrySpec {
    val safeDex = dexNumber.coerceIn(1, 1025)
    val hasLegacy = safeDex in 1..649
    return OfficialPokemonCrySpec(
      dexNumber = safeDex,
      latestUrl = "https://raw.githubusercontent.com/PokeAPI/cries/main/cries/pokemon/latest/$safeDex.ogg",
      legacyUrl = if (hasLegacy) {
        "https://raw.githubusercontent.com/PokeAPI/cries/main/cries/pokemon/legacy/$safeDex.ogg"
      } else {
        ""
      },
      hasLegacyCry = hasLegacy,
    )
  }

  /**
   * All assignable audio slots across all 22 regions + 6 battle contexts.
   */
  val allAssignmentSlots: List<AudioAssignmentSlot> by lazy {
    val battleSlots = listOf(
      AudioAssignmentSlot(SLOT_BATTLE_WILD, "Wild Battle BGM", "Battle Contexts", BgmThemeId.WILD_ENCOUNTER),
      AudioAssignmentSlot(SLOT_BATTLE_TRAINER, "Trainer Battle BGM", "Battle Contexts", BgmThemeId.TRAINER_DUEL),
      AudioAssignmentSlot(SLOT_BATTLE_RIVAL, "Rival Duel BGM", "Battle Contexts", BgmThemeId.TRAINER_DUEL),
      AudioAssignmentSlot(SLOT_BATTLE_GYM, "Gym / Trial Leader BGM", "Battle Contexts", BgmThemeId.GYM_TRIAL),
      AudioAssignmentSlot(SLOT_BATTLE_VILLAIN, "Villain Team Boss BGM", "Battle Contexts", BgmThemeId.TEAM_MONOCHROME),
      AudioAssignmentSlot(SLOT_BATTLE_CHAMPION, "Champion / Legendary BGM", "Battle Contexts", BgmThemeId.CHAMPION_CONVERGENCE),
    )
    val regionSlots = MasterCanonTemplateCatalog.worldChapters.map { ch ->
      AudioAssignmentSlot(
        slotKey = regionSlotKey(ch.id),
        label = "${ch.regionName.substringBefore(" —")} Overworld",
        groupLabel = "22 Regions",
        defaultDspThemeId = ch.resolveBgmTheme(),
      )
    }
    battleSlots + regionSlots
  }

  val eraFilterOptions: List<String> = listOf(
    "All",
    "Gen I",
    "Gen II",
    "Gen III",
    "Gen IV",
    "Gen V",
    "Gen VI",
    "Gen VII",
    "Gen VIII",
    "Gen IX",
    "Spin-Off",
    "Anime",
    "Fan Remix",
    "Local SAF",
    "Add-On OST",
  )

  /**
   * Complete Official Mainline Eras (Gen I–IX) across all 13 musical contexts.
   */
  val officialMainlineTracks: List<LinkedAudioTrackSpec> = listOf(
    // GEN I — Kanto (Red / Blue / Yellow / FRLG)
    LinkedAudioTrackSpec(
      trackId = "main_g1_title",
      title = "Title Screen — Red/Blue/Yellow",
      gameOrigin = "Pokémon Red / Blue / Yellow (GB / SGB)",
      eraTag = "Gen I",
      context = AudioContextCategory.TITLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.PRISM_TITLE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_Red_and_Blue_music",
      bpm = 136,
      accentHex = "#EF4444",
      description = "Iconic DMG-01 dual-pulse opening march & Kanto overture.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g1_pallet_town",
      title = "Pallet Town / Oak's Lab",
      gameOrigin = "Pokémon Red / Blue / Yellow",
      eraTag = "Gen I",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.KANTO_SEVII_CHIPTUNE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pallet_Town",
      bpm = 108,
      accentHex = "#22C55E",
      description = "Nostalgic 25% pulse & gentle triangle hometown theme.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g1_route1",
      title = "Road to Viridian City — Route 1",
      gameOrigin = "Pokémon Red / Blue / Yellow",
      eraTag = "Gen I",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.KANTO_SEVII_CHIPTUNE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Kanto_Route_1",
      bpm = 128,
      accentHex = "#10B981",
      description = "Brisk 8-bit chiptune adventure walking bassline.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g1_wild",
      title = "Battle! (Wild Pokémon — Kanto)",
      gameOrigin = "Pokémon Red / Blue / Yellow",
      eraTag = "Gen I",
      context = AudioContextCategory.WILD_BATTLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.WILD_ENCOUNTER,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Battle!_(Wild_Pok%C3%A9mon)",
      bpm = 148,
      accentHex = "#F59E0B",
      description = "Rapid-fire DMG arpeggio intro & driving noise snare.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g1_gym",
      title = "Battle! (Gym Leader — Kanto)",
      gameOrigin = "Pokémon Red / Blue / Yellow",
      eraTag = "Gen I",
      context = AudioContextCategory.GYM_TRIAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.GYM_TRIAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Battle!_(Gym_Leader)",
      bpm = 152,
      accentHex = "#FF2A85",
      description = "High-stakes Kanto Gym clash with chromatic pulse runs.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g1_champion",
      title = "Battle! (Champion Blue / Indigo Plateau)",
      gameOrigin = "Pokémon Red / Blue / Yellow",
      eraTag = "Gen I",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Battle!_(Champion)",
      bpm = 158,
      accentHex = "#6366F1",
      description = "Relentless final duel across Indigo Plateau.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g1_victory",
      title = "Victory! (Gym Leader / Champion Fanfare)",
      gameOrigin = "Pokémon Red / Blue / Yellow",
      eraTag = "Gen I",
      context = AudioContextCategory.VICTORY_FANFARE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.VICTORY_FANFARE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Victory!_(Gym_Leader)",
      bpm = 144,
      accentHex = "#FACC15",
      description = "Triumphant major-key fanfare celebrating a hard-won badge.",
    ),

    // GEN II — Johto (Gold / Silver / Crystal / HGSS)
    LinkedAudioTrackSpec(
      trackId = "main_g2_ecruteak",
      title = "Ecruteak City & Bell Tower",
      gameOrigin = "Pokémon Gold / Silver / Crystal / HGSS",
      eraTag = "Gen II",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.JOHTO_KITAKAMI_KOTO,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Ecruteak_City",
      bpm = 114,
      accentHex = "#F59E0B",
      description = "Pentatonic koto plucks and temple chime harmonies.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g2_route29",
      title = "Route 29 & National Park",
      gameOrigin = "Pokémon Gold / Silver / Crystal",
      eraTag = "Gen II",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.JOHTO_KITAKAMI_KOTO,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Johto_Route_29",
      bpm = 122,
      accentHex = "#10B981",
      description = "Warm GBC wave-channel stroll across Johto's autumn paths.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g2_rival",
      title = "Battle! (Rival Silver — Johto)",
      gameOrigin = "Pokémon Gold / Silver / Crystal / HGSS",
      eraTag = "Gen II",
      context = AudioContextCategory.RIVAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TRAINER_DUEL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Battle!_(Rival)",
      bpm = 152,
      accentHex = "#EF4444",
      description = "Aggressive syncopated rival bassline & biting square lead.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g2_champion_red",
      title = "Battle! (Champion Lance / Mt. Silver Red)",
      gameOrigin = "Pokémon Gold / Silver / Crystal / HGSS",
      eraTag = "Gen II",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Mt._Silver",
      bpm = 154,
      accentHex = "#FF2A85",
      description = "Legendary snow-peak showdown atop Mt. Silver.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g2_legendary_beasts",
      title = "Battle! (Suicune / Legendary Beasts)",
      gameOrigin = "Pokémon Crystal / HGSS",
      eraTag = "Gen II",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TEAM_MONOCHROME,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Suicune_(Pok%C3%A9mon)",
      bpm = 156,
      accentHex = "#38BDF8",
      description = "Crystal-exclusive rapid arpeggios & soaring wave melody.",
    ),

    // GEN III — Hoenn (Ruby / Sapphire / Emerald / ORAS)
    LinkedAudioTrackSpec(
      trackId = "main_g3_littleroot",
      title = "Littleroot Town & Route 104",
      gameOrigin = "Pokémon Ruby / Sapphire / Emerald",
      eraTag = "Gen III",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.HOENN_ORANGE_BRASS,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Littleroot_Town",
      bpm = 116,
      accentHex = "#22C55E",
      description = "Bright GBA acoustic strings, flute, and warm Hoenn breeze.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g3_route110",
      title = "Hoenn Route 110 — Trumpet Fanfare",
      gameOrigin = "Pokémon Ruby / Sapphire / Emerald",
      eraTag = "Gen III",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.HOENN_ORANGE_BRASS,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Hoenn_Route_110",
      bpm = 136,
      accentHex = "#10B981",
      description = "Signature GBA French horns, crisp trumpets, and marching snare.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g3_elite_four",
      title = "Battle! (Elite Four — Hoenn)",
      gameOrigin = "Pokémon Ruby / Sapphire / Emerald / ORAS",
      eraTag = "Gen III",
      context = AudioContextCategory.ELITE_FOUR,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.GYM_TRIAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Battle!_(Elite_Four)",
      bpm = 156,
      accentHex = "#A855F7",
      description = "Heroic brass stabs and relentless snare ostinato.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g3_weather_trio",
      title = "Battle! (Super-Ancient Rayquaza / Kyogre / Groudon)",
      gameOrigin = "Pokémon Emerald / ORAS",
      eraTag = "Gen III",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Sky_Pillar",
      bpm = 160,
      accentHex = "#00F5D4",
      description = "Cataclysmic Sky Pillar horns & timpani.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g3_frontier_brain",
      title = "Battle! (Frontier Brain — Battle Frontier)",
      gameOrigin = "Pokémon Emerald",
      eraTag = "Gen III",
      context = AudioContextCategory.POSTGAME_FACILITY,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.GYM_TRIAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Battle_Frontier_(Generation_III)",
      bpm = 158,
      accentHex = "#FACC15",
      description = "Iconic postgame Battle Tower & Frontier Brain trumpet sprint.",
    ),

    // GEN IV — Sinnoh (Diamond / Pearl / Platinum / BDSP)
    LinkedAudioTrackSpec(
      trackId = "main_g4_jubilife_route209",
      title = "Route 209 & Canalave Jazz Piano",
      gameOrigin = "Pokémon Diamond / Pearl / Platinum",
      eraTag = "Gen IV",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.SINNOH_HISUI_JAZZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Sinnoh_Route_209",
      bpm = 124,
      accentHex = "#60A5FA",
      description = "DS Rhodes electric piano, alpine lead, and swung hi-hat.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g4_galactic",
      title = "Battle! (Team Galactic Boss Cyrus)",
      gameOrigin = "Pokémon Diamond / Pearl / Platinum",
      eraTag = "Gen IV",
      context = AudioContextCategory.VILLAIN_TEAM,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TEAM_MONOCHROME,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Cyrus",
      bpm = 154,
      accentHex = "#38BDF8",
      description = "Distortion World cosmic synth organ & relentless slap bass.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g4_cynthia",
      title = "Champion Cynthia — Piano Prelude & Battle",
      gameOrigin = "Pokémon Diamond / Pearl / Platinum",
      eraTag = "Gen IV",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Cynthia",
      bpm = 160,
      accentHex = "#FACC15",
      description = "Virtuosic cascading piano prelude into electrifying Champion rock.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g4_giratina",
      title = "Battle! (Giratina — Distortion World)",
      gameOrigin = "Pokémon Platinum",
      eraTag = "Gen IV",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TEAM_MONOCHROME,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Distortion_World",
      bpm = 164,
      accentHex = "#A855F7",
      description = "Asymmetric industrial rhythm and eerie pitch-bent DS strings.",
    ),

    // GEN V — Unova (Black / White / Black 2 / White 2)
    LinkedAudioTrackSpec(
      trackId = "main_g5_driftveil",
      title = "Driftveil City & Skyarrow Bridge",
      gameOrigin = "Pokémon Black / White / B2W2",
      eraTag = "Gen V",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.UNOVA_ORRE_FUNK,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Driftveil_City",
      bpm = 132,
      accentHex = "#00F5D4",
      description = "Funky slap-bass groove, bright brass stabs, and upbeat DS swing.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g5_trainer_b2w2",
      title = "Battle! (Trainer & Low-HP Dynamic Climax)",
      gameOrigin = "Pokémon Black / White / B2W2",
      eraTag = "Gen V",
      context = AudioContextCategory.TRAINER_BATTLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TRAINER_DUEL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_Black_and_White_Versions",
      bpm = 152,
      accentHex = "#38BDF8",
      description = "High-energy Unova synth rock with iconic dynamic tension.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g5_team_plasma",
      title = "Battle! (Team Plasma / Ghetsis / Colress)",
      gameOrigin = "Pokémon Black / White / B2W2",
      eraTag = "Gen V",
      context = AudioContextCategory.VILLAIN_TEAM,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.UNOVA_ORRE_FUNK,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Team_Plasma",
      bpm = 150,
      accentHex = "#6366F1",
      description = "Neo-baroque harpsichord, electronic breakbeats, and choral drama.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g5_pwt",
      title = "Pokémon World Tournament Finals!",
      gameOrigin = "Pokémon Black 2 / White 2",
      eraTag = "Gen V",
      context = AudioContextCategory.POSTGAME_FACILITY,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_World_Tournament",
      bpm = 156,
      accentHex = "#F59E0B",
      description = "Stadium-roaring all-region Champion medley energy.",
    ),

    // GEN VI — Kalos (X / Y)
    LinkedAudioTrackSpec(
      trackId = "main_g6_lumiose",
      title = "Lumiose City — Parisian Accordion & Strings",
      gameOrigin = "Pokémon X / Y (3DS)",
      eraTag = "Gen VI",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.KALOS_GALAR_WALTZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Lumiose_City",
      bpm = 122,
      accentHex = "#F472B6",
      description = "Elegant 3DS Parisian waltz with accordion and pizzicato strings.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g6_gym",
      title = "Battle! (Kalos Gym Leader — Synth Rock)",
      gameOrigin = "Pokémon X / Y",
      eraTag = "Gen VI",
      context = AudioContextCategory.GYM_TRIAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.GYM_TRIAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Kalos",
      bpm = 150,
      accentHex = "#A855F7",
      description = "Shimmering 3DS electric guitar & soaring chorus.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g6_champion_diantha",
      title = "Battle! (Champion Diantha / Radiant Chamber)",
      gameOrigin = "Pokémon X / Y",
      eraTag = "Gen VI",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.KALOS_GALAR_WALTZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Diantha",
      bpm = 152,
      accentHex = "#FF2A85",
      description = "Radiant orchestral fanfare & Mega Evolution strings.",
    ),

    // GEN VII — Alola (Sun / Moon / Ultra Sun / Ultra Moon)
    LinkedAudioTrackSpec(
      trackId = "main_g7_hauoli",
      title = "Hau'oli City & Melemele Island Breeze",
      gameOrigin = "Pokémon Sun / Moon / USUM",
      eraTag = "Gen VII",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.ALOLA_PALDEA_TROPICAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Hau%27oli_City",
      bpm = 118,
      accentHex = "#06B6D4",
      description = "Tropical acoustic ukulele, marimba, and ocean slack-key groove.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g7_gladion_rival",
      title = "Battle! (Rival Gladion — Alola)",
      gameOrigin = "Pokémon Sun / Moon / USUM",
      eraTag = "Gen VII",
      context = AudioContextCategory.RIVAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TRAINER_DUEL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Gladion",
      bpm = 154,
      accentHex = "#EF4444",
      description = "Edgy bass-driven rival anthem with punchy guitar riffs.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g7_ultra_necrozma",
      title = "Battle! (Ultra Necrozma — Megalo Tower)",
      gameOrigin = "Pokémon Ultra Sun / Ultra Moon",
      eraTag = "Gen VII",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Ultra_Megalopolis",
      bpm = 166,
      accentHex = "#FACC15",
      description = "Pipe organ arpeggios and blinding prismatic boss symphony.",
    ),

    // GEN VIII — Galar & Hisui (Sword / Shield / Legends: Arceus)
    LinkedAudioTrackSpec(
      trackId = "main_g8_wild_area",
      title = "Galar Wild Area & Slumbering Weald",
      gameOrigin = "Pokémon Sword / Shield (Switch)",
      eraTag = "Gen VIII",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.KALOS_GALAR_WALTZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Wild_Area",
      bpm = 126,
      accentHex = "#38BDF8",
      description = "Bagpipe-infused Celtic strings and expansive open-field brass.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g8_gym_stadium",
      title = "Battle! (Galar Gym Leader — Dynamax Crowd Chant)",
      gameOrigin = "Pokémon Sword / Shield",
      eraTag = "Gen VIII",
      context = AudioContextCategory.GYM_TRIAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.KALOS_GALAR_WALTZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Galar",
      bpm = 146,
      accentHex = "#FF2A85",
      description = "Electronic stadium techno with roaring final-Pokémon crowd chant.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g8_hisui_volo",
      title = "Hisui Obsidian Fieldlands & Temple of Sinnoh",
      gameOrigin = "Pokémon Legends: Arceus (Switch)",
      eraTag = "Gen VIII",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.SINNOH_HISUI_JAZZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Hisui",
      bpm = 152,
      accentHex = "#F59E0B",
      description = "Ancient shakuhachi flute, taiko drums, and Sinnoh leitmotifs.",
    ),

    // GEN IX — Paldea, Kitakami & Blueberry Academy (Scarlet / Violet)
    LinkedAudioTrackSpec(
      trackId = "main_g9_title_paldea",
      title = "South Province & Mesagoza Overture",
      gameOrigin = "Pokémon Scarlet / Violet (Switch)",
      eraTag = "Gen IX",
      context = AudioContextCategory.TITLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.ALOLA_PALDEA_TROPICAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Paldea",
      bpm = 126,
      accentHex = "#FF5722",
      description = "Spanish nylon guitar, bright brass, and soaring open-world strings.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g9_area_zero",
      title = "Area Zero — Great Crater of Paldea",
      gameOrigin = "Pokémon Scarlet / Violet",
      eraTag = "Gen IX",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.ALOLA_PALDEA_TROPICAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Area_Zero",
      bpm = 134,
      accentHex = "#A855F7",
      description = "Ethereal vocal synth choir over crystalline acoustic arpeggios.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g9_nemona_rival",
      title = "Battle! (Champion Rival Nemona / Kieran)",
      gameOrigin = "Pokémon Scarlet / Violet / Indigo Disk",
      eraTag = "Gen IX",
      context = AudioContextCategory.RIVAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.TRAINER_DUEL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Nemona",
      bpm = 156,
      accentHex = "#10B981",
      description = "Exuberant brass-and-guitar rival showdown.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g9_elite_four_bb",
      title = "Battle! (Blueberry Elite Four — Terarium)",
      gameOrigin = "Pokémon Scarlet / Violet: The Indigo Disk",
      eraTag = "Gen IX",
      context = AudioContextCategory.ELITE_FOUR,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.UNOVA_ORRE_FUNK,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Blueberry_Academy",
      bpm = 154,
      accentHex = "#00F5D4",
      description = "Modern Unova-inspired double-battle jazz fusion.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g9_paradox_boss",
      title = "Battle! (AI Sada / Turo & Terapagos)",
      gameOrigin = "Pokémon Scarlet / Violet",
      eraTag = "Gen IX",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Zero_Lab",
      bpm = 162,
      accentHex = "#FF2A85",
      description = "Primal-vs-futuristic electronic choir and blistering guitar lead.",
    ),
    LinkedAudioTrackSpec(
      trackId = "main_g9_victory",
      title = "Victory! (Terastal Raid & Champion Fanfare)",
      gameOrigin = "Pokémon Scarlet / Violet",
      eraTag = "Gen IX",
      context = AudioContextCategory.VICTORY_FANFARE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_MAINLINE,
      fallbackBgmThemeId = BgmThemeId.VICTORY_FANFARE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Paldea",
      bpm = 142,
      accentHex = "#FACC15",
      description = "Sparkling acoustic-orchestral celebration fanfare.",
    ),
  )

  /**
   * All Official Spin-Off & Cross-Media Soundtracks:
   * Mystery Dungeon, Colosseum/XD (Orre), Pokémon Ranger, Conquest (Ransei),
   * Pokkén Tournament, Pokémon Snap / New Snap, Stadium 1/2, Masters EX, UNITE, and Anime.
   */
  val officialSpinoffAndAnimeTracks: List<LinkedAudioTrackSpec> = listOf(
    LinkedAudioTrackSpec(
      trackId = "spin_pmd_dialga",
      title = "Dialga's Fight to the Finish! (Mystery Dungeon)",
      gameOrigin = "Pokémon Mystery Dungeon: Explorers of Sky",
      eraTag = "Spin-Off",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.TEAM_MONOCHROME,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_Mystery_Dungeon:_Explorers_of_Sky",
      bpm = 158,
      accentHex = "#A855F7",
      description = "Emotional Temporal Tower bells, soaring strings, and breakbeat.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_pmd_treasure_town",
      title = "Treasure Town & Wigglytuff's Guild",
      gameOrigin = "Pokémon Mystery Dungeon: Explorers of Time/Darkness/Sky",
      eraTag = "Spin-Off",
      context = AudioContextCategory.TOWN_LAB,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.ALOLA_PALDEA_TROPICAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Treasure_Town",
      bpm = 120,
      accentHex = "#22C55E",
      description = "Cozy woodwind & marimba explorer hub theme.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_orre_miror_b",
      title = "Orre Colosseum & Miror B. Retro Disco",
      gameOrigin = "Pokémon Colosseum / XD: Gale of Darkness (GameCube)",
      eraTag = "Spin-Off",
      context = AudioContextCategory.VILLAIN_TEAM,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.UNOVA_ORRE_FUNK,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Orre",
      bpm = 136,
      accentHex = "#FF2A85",
      description = "Funky GameCube synth-brass, salsa percussion, and Shadow Cipher rock.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_orre_cipher_boss",
      title = "Battle! (Cipher Admin / Shadow Lugia XD001)",
      gameOrigin = "Pokémon XD: Gale of Darkness (GameCube)",
      eraTag = "Spin-Off",
      context = AudioContextCategory.LEGENDARY_BOSS,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.TEAM_MONOCHROME,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Citadark_Isle",
      bpm = 154,
      accentHex = "#6366F1",
      description = "Gritty industrial bassline and Citadark Isle electric lead.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_ranger_capture",
      title = "Capture On! — Fioban & Almia Capture Styler",
      gameOrigin = "Pokémon Ranger / Shadows of Almia / Guardian Signs",
      eraTag = "Spin-Off",
      context = AudioContextCategory.WILD_BATTLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.WILD_ENCOUNTER,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_Ranger",
      bpm = 148,
      accentHex = "#00F5D4",
      description = "Fast looping capture-ring percussion & heroic DS synth lead.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_conquest_ransei",
      title = "Ransei Warlord Battle — Ignis & Aurora",
      gameOrigin = "Pokémon Conquest (DS)",
      eraTag = "Spin-Off",
      context = AudioContextCategory.GYM_TRIAL,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.JOHTO_KITAKAMI_KOTO,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Ransei",
      bpm = 140,
      accentHex = "#F59E0B",
      description = "Shamisen, shakuhachi, and strategic taiko percussion.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_pokken_ferrum",
      title = "Ferrum League — Tellur Town & Magikarp Festival",
      gameOrigin = "Pokkén Tournament DX (Switch / Arcade)",
      eraTag = "Spin-Off",
      context = AudioContextCategory.TRAINER_BATTLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.KALOS_GALAR_WALTZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Ferrum",
      bpm = 152,
      accentHex = "#EF4444",
      description = "Arcade fighting-game shred guitar & synergy-burst drop.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_snap_lental",
      title = "Lental Florio Nature Park & Illumina Spot",
      gameOrigin = "Pokémon Snap (N64) / New Pokémon Snap (Switch)",
      eraTag = "Spin-Off",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.ALOLA_PALDEA_TROPICAL,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Lental",
      bpm = 118,
      accentHex = "#10B981",
      description = "Lush safari brass, sparkling harp, and photographic wonder.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_stadium_prime_cup",
      title = "Stadium Prime Cup & Gym Leader Castle Finals",
      gameOrigin = "Pokémon Stadium 1 & 2 (N64)",
      eraTag = "Spin-Off",
      context = AudioContextCategory.POSTGAME_FACILITY,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.HOENN_ORANGE_BRASS,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_Stadium_2",
      bpm = 146,
      accentHex = "#FACC15",
      description = "N64 orchestral brass hits & classic announcer stadium hype.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_masters_ex_pasio",
      title = "Pasio PML Decisive Battle — Sync Pair Remix",
      gameOrigin = "Pokémon Masters EX",
      eraTag = "Spin-Off",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pasio",
      bpm = 160,
      accentHex = "#38BDF8",
      description = "High-octane modern rock-orchestral Champion arrangement.",
    ),
    LinkedAudioTrackSpec(
      trackId = "spin_unite_aeos",
      title = "Aeos Island — Final Stretch 2:00 Stadium Sprint",
      gameOrigin = "Pokémon UNITE",
      eraTag = "Spin-Off",
      context = AudioContextCategory.POSTGAME_FACILITY,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.UNOVA_ORRE_FUNK,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Aeos_Island",
      bpm = 148,
      accentHex = "#A855F7",
      description = "Futuristic arena EDM & final-stretch Rayquaza tension.",
    ),
    LinkedAudioTrackSpec(
      trackId = "anime_kanto_journey",
      title = "Indigo League & Orange Islands — Gotta Journey On!",
      gameOrigin = "Pokémon Animated Series (Classic Era)",
      eraTag = "Anime",
      context = AudioContextCategory.TITLE,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.PRISM_TITLE,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_anime",
      bpm = 142,
      accentHex = "#FF2A85",
      description = "Heroic anime opening horns, heroic guitar hooks, and adventure.",
    ),
    LinkedAudioTrackSpec(
      trackId = "anime_xyz_battle_bond",
      title = "Kalos League Climax — Battle Bond Awakening",
      gameOrigin = "Pokémon the Series: XYZ / Journeys",
      eraTag = "Anime",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.OFFICIAL_SPINOFF,
      fallbackBgmThemeId = BgmThemeId.KALOS_GALAR_WALTZ,
      sourcePageUrl = "https://bulbapedia.bulbagarden.net/wiki/Pok%C3%A9mon_the_Series:_XY",
      bpm = 158,
      accentHex = "#00F5D4",
      description = "Soaring anime battle insert theme energy with blazing strings.",
    ),
  )

  /**
   * Curated Fan-Made & Soundfont Remix tracks (GBC chiptune, GBA soundfont, DS/MSU-1 orchestral).
   */
  val fanRemixTracks: List<LinkedAudioTrackSpec> = listOf(
    LinkedAudioTrackSpec(
      trackId = "fan_remix_gbc_paldea",
      title = "Area Zero — 8-Bit GBC DMG/Crystal Demake",
      gameOrigin = "Fan Chiptune Demake (GBC 4-Channel)",
      eraTag = "Fan Remix",
      context = AudioContextCategory.ROUTE_OVERWORLD,
      sourceCategory = AudioTrackSourceCategory.FAN_REMIX,
      fallbackBgmThemeId = BgmThemeId.KANTO_SEVII_CHIPTUNE,
      sourcePageUrl = "https://ocremix.org/",
      bpm = 136,
      accentHex = "#10B981",
      description = "Paldea's Great Crater reimagined on 2A03/GBC pulse + wave channels.",
    ),
    LinkedAudioTrackSpec(
      trackId = "fan_remix_gba_cynthia",
      title = "Champion Cynthia — GBA Hoenn Trumpet Soundfont Remix",
      gameOrigin = "Fan Soundfont Remix (GBA AGB)",
      eraTag = "Fan Remix",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.FAN_REMIX,
      fallbackBgmThemeId = BgmThemeId.HOENN_ORANGE_BRASS,
      sourcePageUrl = "https://ocremix.org/",
      bpm = 160,
      accentHex = "#FACC15",
      description = "Sinnoh Champion showdown arranged with classic Emerald brass & snare.",
    ),
    LinkedAudioTrackSpec(
      trackId = "fan_remix_ds_kanto_gym",
      title = "Kanto Gym Leader — Gen V DS Slap-Bass & Synth Arrange",
      gameOrigin = "Fan Soundfont Remix (NDS Black/White)",
      eraTag = "Fan Remix",
      context = AudioContextCategory.GYM_TRIAL,
      sourceCategory = AudioTrackSourceCategory.FAN_REMIX,
      fallbackBgmThemeId = BgmThemeId.UNOVA_ORRE_FUNK,
      sourcePageUrl = "https://ocremix.org/",
      bpm = 154,
      accentHex = "#00F5D4",
      description = "High-energy Unova B2W2 synth-rock re-arrangement of Kanto Gym.",
    ),
    LinkedAudioTrackSpec(
      trackId = "fan_remix_msu1_prism_medley",
      title = "All-Region Champions — MSU-1 Symphonic Orchestral Medley",
      gameOrigin = "Fan MSU-1 / Symphonic Orchestral Remix",
      eraTag = "Fan Remix",
      context = AudioContextCategory.CHAMPION,
      sourceCategory = AudioTrackSourceCategory.FAN_REMIX,
      fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
      sourcePageUrl = "https://ocremix.org/",
      bpm = 150,
      accentHex = "#A855F7",
      description = "Full-orchestra SNES MSU-1 style convergence spanning Gen I through Gen IX.",
    ),
  )

  /**
   * STRICTLY ISOLATED Opt-In Non-Pokémon Music Add-On Pack tracks.
   * These NEVER appear in the library or on Pokémon: Prism Resonance unless their parent
   * Add-On Pack is explicitly toggled ON in Phase 2's Add-On Packs Manager for the active project!
   */
  private val addonMusicTracksByPack: Map<String, List<LinkedAudioTrackSpec>> = mapOf(
    StudioAddonPackCatalog.PACK_GBC_GBA_STYLE_CHIPTUNE_OST to listOf(
      LinkedAudioTrackSpec(
        trackId = "addon_ost_gbc_castle_march",
        title = "Starlight Keep March (GBC 2A03/DMG Style)",
        gameOrigin = "Add-On Pack: Fantasy RPG Crossover OST",
        eraTag = "Add-On OST",
        context = AudioContextCategory.ROUTE_OVERWORLD,
        sourceCategory = AudioTrackSourceCategory.ADDON_MUSIC_PACK,
        fallbackBgmThemeId = BgmThemeId.KANTO_SEVII_CHIPTUNE,
        addonPackId = StudioAddonPackCatalog.PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
        bpm = 132,
        accentHex = "#FACC15",
        description = "Non-Pokémon fantasy castle overworld crafted in GBC pulse-wave style.",
      ),
      LinkedAudioTrackSpec(
        trackId = "addon_ost_gba_brass_boss",
        title = "Airship Dreadnought Boss (GBA Trumpet Style)",
        gameOrigin = "Add-On Pack: JRPG GBA Brass OST",
        eraTag = "Add-On OST",
        context = AudioContextCategory.LEGENDARY_BOSS,
        sourceCategory = AudioTrackSourceCategory.ADDON_MUSIC_PACK,
        fallbackBgmThemeId = BgmThemeId.HOENN_ORANGE_BRASS,
        addonPackId = StudioAddonPackCatalog.PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
        bpm = 156,
        accentHex = "#00F5D4",
        description = "Non-Pokémon airship boss theme arranged in GBA brass & timpani style.",
      ),
      LinkedAudioTrackSpec(
        trackId = "addon_ost_gba_town_flute",
        title = "Clockwork Harbor (GBA Flute & Harp Style)",
        gameOrigin = "Add-On Pack: Steampunk Village OST",
        eraTag = "Add-On OST",
        context = AudioContextCategory.TOWN_LAB,
        sourceCategory = AudioTrackSourceCategory.ADDON_MUSIC_PACK,
        fallbackBgmThemeId = BgmThemeId.JOHTO_KITAKAMI_KOTO,
        addonPackId = StudioAddonPackCatalog.PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
        bpm = 114,
        accentHex = "#38BDF8",
        description = "Non-Pokémon harbor town styled after Gen II/III acoustic soundfonts.",
      ),
    ),
    StudioAddonPackCatalog.PACK_DS_SWITCH_STYLE_CROSSOVER_OST to listOf(
      LinkedAudioTrackSpec(
        trackId = "addon_ost_ds_piano_duel",
        title = "Twilight Citadel Duel (DS Piano & Synth Style)",
        gameOrigin = "Add-On Pack: Tactical RPG DS OST",
        eraTag = "Add-On OST",
        context = AudioContextCategory.RIVAL,
        sourceCategory = AudioTrackSourceCategory.ADDON_MUSIC_PACK,
        fallbackBgmThemeId = BgmThemeId.SINNOH_HISUI_JAZZ,
        addonPackId = StudioAddonPackCatalog.PACK_DS_SWITCH_STYLE_CROSSOVER_OST,
        bpm = 150,
        accentHex = "#A855F7",
        description = "Non-Pokémon tactical rival theme arranged in Gen IV/V DS piano style.",
      ),
      LinkedAudioTrackSpec(
        trackId = "addon_ost_switch_symphonic_finale",
        title = "Astral Horizon Finale (Switch HD-2D Orchestral)",
        gameOrigin = "Add-On Pack: Crossover Orchestral OST",
        eraTag = "Add-On OST",
        context = AudioContextCategory.CHAMPION,
        sourceCategory = AudioTrackSourceCategory.ADDON_MUSIC_PACK,
        fallbackBgmThemeId = BgmThemeId.CHAMPION_CONVERGENCE,
        addonPackId = StudioAddonPackCatalog.PACK_DS_SWITCH_STYLE_CROSSOVER_OST,
        bpm = 158,
        accentHex = "#FF2A85",
        description = "Non-Pokémon sci-fi/fantasy finale in Switch HD-2D symphonic rock style.",
      ),
    ),
  )

  /**
   * Default core catalog (Mainline Gen I–IX + Official Spin-Offs & Anime + Fan Remixes).
   * Strictly EXCLUDES all opt-in Non-Pokémon Music Add-On Packs!
   */
  val corePokemonAudioTracks: List<LinkedAudioTrackSpec> =
    officialMainlineTracks + officialSpinoffAndAnimeTracks + fanRemixTracks

  /**
   * Resolves ONLY opt-in Non-Pokémon Music Add-On Pack tracks for packs explicitly enabled on the active project.
   * Returns `emptyList()` whenever [enabledAddonPackIds] is empty (the default on Pokémon: Prism Resonance).
   */
  fun resolveEnabledAddonMusicTracks(enabledAddonPackIds: Set<String>): List<LinkedAudioTrackSpec> {
    if (enabledAddonPackIds.isEmpty()) return emptyList()
    return enabledAddonPackIds.flatMap { packId -> addonMusicTracksByPack[packId].orEmpty() }
  }

  /**
   * Builds the full visible audio library for the active project:
   * Core Pokémon tracks + user SAF local tracks + ONLY enabled opt-in Music Add-On tracks.
   */
  fun resolveVisibleLibraryTracks(
    customTracks: List<LinkedAudioTrackEntity>,
    enabledAddonPackIds: Set<String>,
  ): List<LinkedAudioTrackSpec> {
    val userSpecs = customTracks
      .filter { it.addonPackId.isBlank() || it.addonPackId in enabledAddonPackIds }
      .map { LinkedAudioTrackSpec.fromRoomEntity(it) }
    val addonSpecs = resolveEnabledAddonMusicTracks(enabledAddonPackIds)
    return userSpecs + corePokemonAudioTracks + addonSpecs
  }

  fun findTrackById(
    trackId: String,
    customTracks: List<LinkedAudioTrackEntity> = emptyList(),
    enabledAddonPackIds: Set<String> = emptySet(),
  ): LinkedAudioTrackSpec? {
    return resolveVisibleLibraryTracks(customTracks, enabledAddonPackIds)
      .firstOrNull { it.trackId == trackId }
      ?: addonMusicTracksByPack.values.flatten().firstOrNull { it.trackId == trackId }
  }

  fun searchAndFilter(
    tracks: List<LinkedAudioTrackSpec>,
    query: String,
    sourceFilter: AudioTrackSourceCategory? = null,
    eraFilter: String = "All",
    contextFilter: AudioContextCategory? = null,
  ): List<LinkedAudioTrackSpec> {
    val q = query.trim()
    return tracks.filter { t ->
      val srcOk = sourceFilter == null || t.sourceCategory == sourceFilter
      val eraOk = eraFilter == "All" || t.eraTag.equals(eraFilter, ignoreCase = true)
      val ctxOk = contextFilter == null || t.context == contextFilter
      val qOk = q.isEmpty() ||
        t.title.contains(q, ignoreCase = true) ||
        t.gameOrigin.contains(q, ignoreCase = true) ||
        t.eraTag.contains(q, ignoreCase = true) ||
        t.context.label.contains(q, ignoreCase = true) ||
        t.description.contains(q, ignoreCase = true)
      srcOk && eraOk && ctxOk && qOk
    }
  }

  // =========================================================================
  // ZERO-PERMISSION ANDROID SAF LOCAL AUDIO FILE & FOLDER IMPORTERS
  // =========================================================================

  private val supportedAudioExtensions = setOf("mp3", "ogg", "wav", "m4a", "flac", "aac")

  fun isSupportedAudioFileName(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in supportedAudioExtensions
  }

  fun inferContextAndFallbackFromFilename(fileName: String): Pair<AudioContextCategory, BgmThemeId> {
    val lower = fileName.lowercase()
    return when {
      lower.contains("champ") || lower.contains("cynthia") || lower.contains("red") || lower.contains("lance") ->
        AudioContextCategory.CHAMPION to BgmThemeId.CHAMPION_CONVERGENCE
      lower.contains("gym") || lower.contains("trial") || lower.contains("leader") ->
        AudioContextCategory.GYM_TRIAL to BgmThemeId.GYM_TRIAL
      lower.contains("rival") ->
        AudioContextCategory.RIVAL to BgmThemeId.TRAINER_DUEL
      lower.contains("villain") || lower.contains("rocket") || lower.contains("plasma") || lower.contains("galactic") || lower.contains("cipher") ->
        AudioContextCategory.VILLAIN_TEAM to BgmThemeId.TEAM_MONOCHROME
      lower.contains("legend") || lower.contains("boss") || lower.contains("rayquaza") || lower.contains("arceus") ->
        AudioContextCategory.LEGENDARY_BOSS to BgmThemeId.TEAM_MONOCHROME
      lower.contains("elite") ->
        AudioContextCategory.ELITE_FOUR to BgmThemeId.GYM_TRIAL
      lower.contains("wild") ->
        AudioContextCategory.WILD_BATTLE to BgmThemeId.WILD_ENCOUNTER
      lower.contains("battle") || lower.contains("trainer") || lower.contains("duel") ->
        AudioContextCategory.TRAINER_BATTLE to BgmThemeId.TRAINER_DUEL
      lower.contains("victory") || lower.contains("win") || lower.contains("fanfare") ->
        AudioContextCategory.VICTORY_FANFARE to BgmThemeId.VICTORY_FANFARE
      lower.contains("town") || lower.contains("city") || lower.contains("lab") || lower.contains("village") ->
        AudioContextCategory.TOWN_LAB to BgmThemeId.JOHTO_KITAKAMI_KOTO
      lower.contains("title") || lower.contains("opening") || lower.contains("intro") ->
        AudioContextCategory.TITLE to BgmThemeId.PRISM_TITLE
      else ->
        AudioContextCategory.ROUTE_OVERWORLD to BgmThemeId.KANTO_SEVII_CHIPTUNE
    }
  }

  fun importSafAudioFileUri(
    context: Context,
    fileUri: Uri,
    displayName: String,
    projectId: String,
  ): Result<LinkedAudioTrackEntity> = runCatching {
    runCatching {
      context.contentResolver.takePersistableUriPermission(
        fileUri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    val rawName = displayName.substringAfterLast('/').ifBlank { "Custom_Track.ogg" }
    val cleanTitle = rawName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
      .ifBlank { "Custom Audio Track" }
    val ext = rawName.substringAfterLast('.', "audio").uppercase()
    val (ctx, fallbackTheme) = inferContextAndFallbackFromFilename(rawName)
    LinkedAudioTrackEntity(
      trackId = "saf_audio_${UUID.randomUUID().toString().take(8)}",
      projectId = projectId,
      title = cleanTitle.take(72),
      eraTag = "Local SAF",
      contextTag = ctx.token,
      sourceCategory = AudioTrackSourceCategory.USER_SAF_AUDIO.token,
      streamUrlOrUri = fileUri.toString(),
      sourcePageUrl = "",
      fallbackDspThemeId = fallbackTheme.id,
      addonPackId = "",
      bpm = fallbackTheme.bpm.toInt(),
      accentHex = "#00F5D4",
      notes = "Local SAF $ext Audio ($rawName)",
      updatedAtEpochMs = System.currentTimeMillis(),
    )
  }

  fun importSafAudioFolderUri(
    context: Context,
    treeUri: Uri,
    projectId: String,
  ): Result<List<LinkedAudioTrackEntity>> = runCatching {
    runCatching {
      context.contentResolver.takePersistableUriPermission(
        treeUri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
    val folderName = treeDocId.substringAfterLast(':').substringAfterLast('/').trim().ifBlank { "Audio Folder" }
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
    )
    val imported = mutableListOf<LinkedAudioTrackEntity>()
    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
      val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
      val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
      val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
      while (cursor.moveToNext() && imported.size < 48) {
        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else continue
        val fileName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
        if (!isSupportedAudioFileName(fileName) && !mime.startsWith("audio/")) continue

        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val cleanTitle = fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
          .ifBlank { "Track ${imported.size + 1}" }
        val ext = fileName.substringAfterLast('.', "audio").uppercase()
        val (ctx, fallbackTheme) = inferContextAndFallbackFromFilename(fileName)
        imported += LinkedAudioTrackEntity(
          trackId = "saf_audio_${UUID.randomUUID().toString().take(8)}",
          projectId = projectId,
          title = cleanTitle.take(72),
          eraTag = "Local SAF",
          contextTag = ctx.token,
          sourceCategory = AudioTrackSourceCategory.USER_SAF_AUDIO.token,
          streamUrlOrUri = fileUri.toString(),
          sourcePageUrl = "",
          fallbackDspThemeId = fallbackTheme.id,
          addonPackId = "",
          bpm = fallbackTheme.bpm.toInt(),
          accentHex = "#00F5D4",
          notes = "Local SAF Folder '$folderName' • $ext ($fileName)",
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      }
    }
    if (imported.isEmpty()) {
      error("No supported audio files (.mp3, .ogg, .wav, .m4a) found in '$folderName'.")
    }
    imported
  }

  /**
   * Resolves the effective [AudioAssignmentSlot] key for a battle context in Game Test.
   */
  fun resolveBattleSlotKey(
    isChampion: Boolean = false,
    isBossOrGym: Boolean = false,
    isVillain: Boolean = false,
    isRival: Boolean = false,
    isTrainer: Boolean = false,
  ): String = when {
    isChampion -> SLOT_BATTLE_CHAMPION
    isVillain -> SLOT_BATTLE_VILLAIN
    isBossOrGym -> SLOT_BATTLE_GYM
    isRival -> SLOT_BATTLE_RIVAL
    isTrainer -> SLOT_BATTLE_TRAINER
    else -> SLOT_BATTLE_WILD
  }

  fun summarizeAssignmentsForDisplay(assignments: List<ProjectAudioAssignmentEntity>): Map<String, ProjectAudioAssignmentEntity> =
    assignments.associateBy { it.slotKey }
}

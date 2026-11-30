package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.local.StudioAddonPackEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlin.math.abs

/**
 * Source categories for opt-in non-Pokémon Add-On Packs crafted in the Pokémon visual style.
 */
enum class AddonPackSourceCategory(val token: String, val label: String, val shortBadge: String) {
  SPRITERS_STYLE_CUSTOMS("SPRITERS_STYLE_CUSTOMS", "Spriters Style Customs", "2D STYLE"),
  MODELS_STYLE_CUSTOMS("MODELS_STYLE_CUSTOMS", "Models 3D Style Customs", "3D STYLE"),
  MUSIC_STYLE_CUSTOMS("MUSIC_STYLE_CUSTOMS", "Music Style Customs", "AUDIO OST"),
  USER_SAF_PACK("USER_SAF_PACK", "User SAF Local Pack", "LOCAL SAF"),
  ;

  companion object {
    fun fromToken(token: String): AddonPackSourceCategory =
      entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: SPRITERS_STYLE_CUSTOMS
  }
}

enum class AddonAssetKind(val token: String, val label: String) {
  CHARACTER_SPRITE("CHARACTER_SPRITE", "Crossover Hero Sprite"),
  MONSTER_SPRITE("MONSTER_SPRITE", "Custom Monster Sprite"),
  TRAINER_SHEET("TRAINER_SHEET", "Guest Trainer Sheet"),
  TILESET_SHEET("TILESET_SHEET", "Pokémon-Style Tileset"),
  MODEL_3D("MODEL_3D", "Style-Matched 3D Model"),
  TEXTURE_PACK("TEXTURE_PACK", "Cel / Pixel Texture Pack"),
  MUSIC_TRACK("MUSIC_TRACK", "Style-Matched Music Track"),
  ;

  companion object {
    fun fromToken(token: String): AddonAssetKind =
      entries.firstOrNull { it.token.equals(token, ignoreCase = true) } ?: CHARACTER_SPRITE
  }
}

/**
 * A single non-Pokémon custom asset belonging to an opt-in Add-On Pack.
 * Explicitly carries `dexNumber = 0` when bridged to [LinkedAssetCatalogEntry] so it NEVER
 * modifies, replaces, or leaks into National Dex #0001–#1025, default encounters, or Trainer rosters.
 */
data class StudioAddonAssetEntry(
  val id: String,
  val packId: String,
  val displayName: String,
  val subtitle: String,
  val styleEra: String,
  val assetKind: AddonAssetKind,
  val sourceCategory: AddonPackSourceCategory,
  val imageUrlOrUri: String,
  val sourcePageUrl: String = "",
  val accentHex: String = "#A855F7",
  val nonPokemonOriginTag: String = "Non-Pokémon Custom",
  val isPixelArt: Boolean = true,
  val defaultSliceConfig: SpriteSheetSliceConfig? = SpriteSheetSliceConfig(gridW = 32, gridH = 32),
) {
  /**
   * Bridges this opt-in Add-On asset directly into Phase 1's Viewport Compare, Sprite Sheet Slicer,
   * and Sprite Editor Onion-Skin / 1-Tap Sampler pipelines.
   * Uses `dexNumber = 0` to enforce strict isolation from National Dex #0001–#1025.
   */
  fun toLinkedCatalogEntry(): LinkedAssetCatalogEntry {
    val linkedType = when (assetKind) {
      AddonAssetKind.MODEL_3D -> LinkedAssetType.MODEL_3D
      AddonAssetKind.TILESET_SHEET, AddonAssetKind.TRAINER_SHEET -> LinkedAssetType.SPRITE_SHEET
      AddonAssetKind.TEXTURE_PACK, AddonAssetKind.MUSIC_TRACK -> LinkedAssetType.ARTWORK
      AddonAssetKind.CHARACTER_SPRITE, AddonAssetKind.MONSTER_SPRITE ->
        if (defaultSliceConfig != null) LinkedAssetType.SPRITE_SHEET else LinkedAssetType.SPRITE_2D
    }
    val linkedSource = when (sourceCategory) {
      AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS -> LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM
      AddonPackSourceCategory.MODELS_STYLE_CUSTOMS -> LinkedAssetSource.MODELS_RESOURCE_CUSTOM
      AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS -> LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM
      AddonPackSourceCategory.USER_SAF_PACK -> LinkedAssetSource.USER_SAF
    }
    return LinkedAssetCatalogEntry(
      id = "addon_ref_${packId}_$id",
      dexNumber = 0, // Strictly isolated from National Dex #0001-#1025
      displayName = displayName,
      subtitle = "$subtitle • [ADD-ON: $nonPokemonOriginTag]",
      assetType = linkedType,
      source = linkedSource,
      imageUrlOrUri = imageUrlOrUri,
      fallbackImageUrl = "",
      sourcePageUrl = sourcePageUrl,
      eraTag = "$styleEra Style",
      variantTag = "ADD-ON • ${assetKind.label}",
      categoryTag = "Add-On Pack",
      isPixelArt = isPixelArt,
      defaultSliceConfig = defaultSliceConfig,
    )
  }

  fun toJsonObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("packId", packId)
    put("displayName", displayName)
    put("subtitle", subtitle)
    put("styleEra", styleEra)
    put("assetKind", assetKind.token)
    put("sourceCategory", sourceCategory.token)
    put("imageUrlOrUri", imageUrlOrUri)
    put("sourcePageUrl", sourcePageUrl)
    put("accentHex", accentHex)
    put("nonPokemonOriginTag", nonPokemonOriginTag)
    put("isPixelArt", isPixelArt)
    defaultSliceConfig?.let { slice ->
      put("gridW", slice.gridW)
      put("gridH", slice.gridH)
      put("offsetX", slice.offsetX)
      put("offsetY", slice.offsetY)
      put("paddingX", slice.paddingX)
      put("paddingY", slice.paddingY)
      put("col", slice.col)
      put("row", slice.row)
    }
  }

  companion object {
    fun fromJsonObject(packId: String, obj: JSONObject, index: Int): StudioAddonAssetEntry {
      val gridW = obj.optInt("gridW", 32).coerceIn(8, 256)
      val gridH = obj.optInt("gridH", 32).coerceIn(8, 256)
      val hasSlice = obj.has("gridW") || obj.optBoolean("isPixelArt", true)
      return StudioAddonAssetEntry(
        id = obj.optString("id", "asset_${index + 1}"),
        packId = packId,
        displayName = obj.optString("displayName", "Custom Style Asset ${index + 1}"),
        subtitle = obj.optString("subtitle", "User SAF Add-On Asset"),
        styleEra = obj.optString("styleEra", "Multi-Era"),
        assetKind = AddonAssetKind.fromToken(obj.optString("assetKind", AddonAssetKind.CHARACTER_SPRITE.token)),
        sourceCategory = AddonPackSourceCategory.fromToken(
          obj.optString("sourceCategory", AddonPackSourceCategory.USER_SAF_PACK.token),
        ),
        imageUrlOrUri = obj.optString("imageUrlOrUri", ""),
        sourcePageUrl = obj.optString("sourcePageUrl", ""),
        accentHex = obj.optString("accentHex", "#A855F7"),
        nonPokemonOriginTag = obj.optString("nonPokemonOriginTag", "User SAF Custom"),
        isPixelArt = obj.optBoolean("isPixelArt", true),
        defaultSliceConfig = if (hasSlice) {
          SpriteSheetSliceConfig(
            gridW = gridW,
            gridH = gridH,
            offsetX = obj.optInt("offsetX", 0).coerceAtLeast(0),
            offsetY = obj.optInt("offsetY", 0).coerceAtLeast(0),
            paddingX = obj.optInt("paddingX", 0).coerceIn(0, 64),
            paddingY = obj.optInt("paddingY", 0).coerceIn(0, 64),
            col = obj.optInt("col", 0).coerceAtLeast(0),
            row = obj.optInt("row", 0).coerceAtLeast(0),
          )
        } else {
          null
        },
      )
    }
  }
}

/**
 * Curated catalog of opt-in Add-On Packs containing NON-Pokémon customs crafted in the Pokémon
 * art style (GBC/GBA/DS/3DS/Switch), plus zero-permission Android SAF Folder & ZIP Pack importers.
 *
 * STRICT ISOLATION INVARIANT:
 * - Every built-in and user-imported Add-On Pack is DISABLED by default on every project.
 * - Default "Pokémon: Prism Resonance" NEVER enables any Add-On Pack automatically.
 * - Non-Pokémon assets carry `dexNumber = 0` and are NEVER mixed into National Dex #0001–#1025,
 *   the 22-region encounter tables, or the default Trainer roster.
 */
object StudioAddonPackCatalog {

  const val PACK_GBC_CROSS_HEROES = "addon_gbc_cross_rpg_heroes"
  const val PACK_GBA_STYLE_MONSTERS_TRAINERS = "addon_gba_style_monsters_trainers"
  const val PACK_DS_BW_GUEST_BATTLERS = "addon_ds_bw_guest_battlers"
  const val PACK_3DS_PICA200_CUSTOM_3D = "addon_3ds_pica200_custom_3d"
  const val PACK_SWITCH_HD2D_CUSTOM_PACK = "addon_switch_hd2d_custom_pack"
  const val PACK_MULTI_ERA_TILESETS_UI = "addon_multi_era_tilesets_ui"
  const val PACK_GBC_GBA_STYLE_CHIPTUNE_OST = "addon_music_gbc_gba_chiptune_ost"
  const val PACK_DS_SWITCH_STYLE_CROSSOVER_OST = "addon_music_ds_switch_crossover_ost"

  private val builtInAssetsByPack: Map<String, List<StudioAddonAssetEntry>> = mapOf(
    PACK_GBC_CROSS_HEROES to listOf(
      StudioAddonAssetEntry(
        id = "gbc_hero_starlight_knight",
        packId = PACK_GBC_CROSS_HEROES,
        displayName = "Starlight Knight (GBC Crystal Battle Style)",
        subtitle = "56×56 4-Color Battle Sheet • Fantasy RPG Crossover Hero in GBC Pokémon Style",
        styleEra = "GBC",
        assetKind = AddonAssetKind.CHARACTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#FACC15",
        nonPokemonOriginTag = "Fantasy RPG Style",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 56, gridH = 56),
      ),
      StudioAddonAssetEntry(
        id = "gbc_hero_chrono_mage",
        packId = PACK_GBC_CROSS_HEROES,
        displayName = "Chrono Blade & Mage (GBC 16×16 Overworld)",
        subtitle = "16×16 4-Direction Walk Sheet • Classic 16-bit JRPG Heroes in GBC Gold/Silver Proportions",
        styleEra = "GBC",
        assetKind = AddonAssetKind.TRAINER_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#38BDF8",
        nonPokemonOriginTag = "Retro JRPG Style",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 16, gridH = 16),
      ),
      StudioAddonAssetEntry(
        id = "gbc_hero_bounty_hunter",
        packId = PACK_GBC_CROSS_HEROES,
        displayName = "Galactic Visor Hunter (GBC Trainer Card)",
        subtitle = "56×56 Front/Back Trainer Sheet • Sci-Fi Heroine in GBC 4-Shade Palette Discipline",
        styleEra = "GBC",
        assetKind = AddonAssetKind.TRAINER_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#F97316",
        nonPokemonOriginTag = "Sci-Fi Crossover",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 56, gridH = 56),
      ),
      StudioAddonAssetEntry(
        id = "gbc_monster_slime_drake",
        packId = PACK_GBC_CROSS_HEROES,
        displayName = "Crystalline Slime & Clockwork Golem (GBC)",
        subtitle = "56×56 Original RPG Monsters drawn in authentic Game Boy Color dithering",
        styleEra = "GBC",
        assetKind = AddonAssetKind.MONSTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#10B981",
        nonPokemonOriginTag = "Original Monster",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 56, gridH = 56),
      ),
    ),
    PACK_GBA_STYLE_MONSTERS_TRAINERS to listOf(
      StudioAddonAssetEntry(
        id = "gba_mon_cyber_wyvern",
        packId = PACK_GBA_STYLE_MONSTERS_TRAINERS,
        displayName = "Cyber-Wyvern & Digi-Beasts (GBA 64×64)",
        subtitle = "64×64 15-Color Emerald-Style Front/Back Sheet • Non-Pokémon Digital Monsters",
        styleEra = "GBA",
        assetKind = AddonAssetKind.MONSTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#00F5D4",
        nonPokemonOriginTag = "Cyber Monster Custom",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64),
      ),
      StudioAddonAssetEntry(
        id = "gba_mon_aether_mecha",
        packId = PACK_GBA_STYLE_MONSTERS_TRAINERS,
        displayName = "Aether Automaton & Relic Guardian (GBA 64×64)",
        subtitle = "64×64 2-Frame Battle Animation Sheet • Original Steampunk Fantasy Constructs",
        styleEra = "GBA",
        assetKind = AddonAssetKind.MONSTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#F59E0B",
        nonPokemonOriginTag = "Mecha Construct",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64),
      ),
      StudioAddonAssetEntry(
        id = "gba_trainer_crossover_rivals",
        packId = PACK_GBA_STYLE_MONSTERS_TRAINERS,
        displayName = "Anime & Action-RPG Guest Rivals (GBA FR/LG)",
        subtitle = "64×64 Battle Trainer + 16×32 Overworld Sheet in FireRed/Emerald Sprite Proportions",
        styleEra = "GBA",
        assetKind = AddonAssetKind.TRAINER_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#EF4444",
        nonPokemonOriginTag = "Crossover Trainer",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64),
      ),
      StudioAddonAssetEntry(
        id = "gba_tileset_emerald_citadel",
        packId = PACK_GBA_STYLE_MONSTERS_TRAINERS,
        displayName = "Sky Citadel & Clockwork Town (GBA 16×16 Tileset)",
        subtitle = "16×16 Modular RPG Tileset matched to GBA Emerald palette & shading ramps",
        styleEra = "GBA",
        assetKind = AddonAssetKind.TILESET_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#22C55E",
        nonPokemonOriginTag = "Fantasy Tileset",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 16, gridH = 16),
      ),
    ),
    PACK_DS_BW_GUEST_BATTLERS to listOf(
      StudioAddonAssetEntry(
        id = "ds_bw_swordsman_guest",
        packId = PACK_DS_BW_GUEST_BATTLERS,
        displayName = "JRPG Blade Master & Lancer (DS B/W 96×96)",
        subtitle = "96×96 Dynamic Pose Sheet • Cross-Franchise Swordsmen in Gen V Black/White Style",
        styleEra = "DS",
        assetKind = AddonAssetKind.CHARACTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#6366F1",
        nonPokemonOriginTag = "JRPG Crossover",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 96, gridH = 96),
      ),
      StudioAddonAssetEntry(
        id = "ds_bw_arcade_fighters",
        packId = PACK_DS_BW_GUEST_BATTLERS,
        displayName = "Arcade Martial Artists (DS Trainer VS Mugs)",
        subtitle = "80×80 Battle Sprites + Pre-Battle Cut-In Mugs in DS Platinum/B2W2 Art Style",
        styleEra = "DS",
        assetKind = AddonAssetKind.TRAINER_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#EC4899",
        nonPokemonOriginTag = "Arcade Fighter Style",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 80, gridH = 80),
      ),
      StudioAddonAssetEntry(
        id = "ds_bw_elemental_spirits",
        packId = PACK_DS_BW_GUEST_BATTLERS,
        displayName = "Elemental Spirit Guardians (DS 96×96 Monsters)",
        subtitle = "96×96 Skeletal Part Sheet • Original Non-Pokémon Mythic Beasts in Gen V Shading",
        styleEra = "DS",
        assetKind = AddonAssetKind.MONSTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#A855F7",
        nonPokemonOriginTag = "Mythic Spirit Custom",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 96, gridH = 96),
      ),
      StudioAddonAssetEntry(
        id = "ds_hgss_overworld_dungeon",
        packId = PACK_DS_BW_GUEST_BATTLERS,
        displayName = "Crystal Labyrinth & Airship Deck (DS 32×32)",
        subtitle = "32×32 2.5D Isometric Tileset & Props in HeartGold/Black 2 Perspective Style",
        styleEra = "DS",
        assetKind = AddonAssetKind.TILESET_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#38BDF8",
        nonPokemonOriginTag = "2.5D Dungeon Tileset",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 32, gridH = 32),
      ),
    ),
    PACK_3DS_PICA200_CUSTOM_3D to listOf(
      StudioAddonAssetEntry(
        id = "3ds_cel_mecha_unit",
        packId = PACK_3DS_PICA200_CUSTOM_3D,
        displayName = "Low-Poly Toon Mecha & Hover-Droid (3DS Cel)",
        subtitle = "Models Resource Custom • PICA200 Ink-Outline Rigged 3D Mesh Reference (.obj/.dae)",
        styleEra = "3DS",
        assetKind = AddonAssetKind.MODEL_3D,
        sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#A855F7",
        nonPokemonOriginTag = "3DS Cel-3D Mech",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "3ds_crossover_adventurers",
        packId = PACK_3DS_PICA200_CUSTOM_3D,
        displayName = "Chibi Crossover Adventurers (3DS X/Y Rig)",
        subtitle = "Models Resource Custom • Stylized 3DS Chibi Proportions + Flat UV Atlas Textures",
        styleEra = "3DS",
        assetKind = AddonAssetKind.MODEL_3D,
        sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#F472B6",
        nonPokemonOriginTag = "3DS Chibi Custom",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "3ds_arena_props_pack",
        packId = PACK_3DS_PICA200_CUSTOM_3D,
        displayName = "Fantasy Colosseum & Floating Ruins Props (3DS)",
        subtitle = "Models Resource Custom • Hand-Painted Cel-Shaded Environment Props & UV Textures",
        styleEra = "3DS",
        assetKind = AddonAssetKind.TEXTURE_PACK,
        sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#38BDF8",
        nonPokemonOriginTag = "3DS Prop Pack",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
    ),
    PACK_SWITCH_HD2D_CUSTOM_PACK to listOf(
      StudioAddonAssetEntry(
        id = "switch_cel_pbr_heroes",
        packId = PACK_SWITCH_HD2D_CUSTOM_PACK,
        displayName = "Switch Cel-PBR Guest Adventurers (HD 3D)",
        subtitle = "Models Resource Custom • Modern Switch-Era Toon Rim-Lit Non-Pokémon Hero Models",
        styleEra = "Switch",
        assetKind = AddonAssetKind.MODEL_3D,
        sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#00F5D4",
        nonPokemonOriginTag = "Switch Cel-PBR",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "switch_pbr_mythic_fauna",
        packId = PACK_SWITCH_HD2D_CUSTOM_PACK,
        displayName = "Original Mythic Fauna Pack (Switch PBR)",
        subtitle = "Models Resource Custom • Non-Pokémon Original Creatures with PBR Normal/Roughness Maps",
        styleEra = "Switch",
        assetKind = AddonAssetKind.MODEL_3D,
        sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#10B981",
        nonPokemonOriginTag = "Original 3D Fauna",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "switch_modular_town_kit",
        packId = PACK_SWITCH_HD2D_CUSTOM_PACK,
        displayName = "HD-2D Stylized Village & Harbor Kit (Switch)",
        subtitle = "Models Resource Custom • Stylized PBR Textures & Modular Architectural Meshes",
        styleEra = "Switch",
        assetKind = AddonAssetKind.TEXTURE_PACK,
        sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#FACC15",
        nonPokemonOriginTag = "Switch Diorama Kit",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
    ),
    PACK_MULTI_ERA_TILESETS_UI to listOf(
      StudioAddonAssetEntry(
        id = "multi_castle_tileset",
        packId = PACK_MULTI_ERA_TILESETS_UI,
        displayName = "Multi-Era Fantasy Castle & Forest Tiles (16×16)",
        subtitle = "Spriters Style Custom • GBC/GBA/DS Auto-Tile Ready Medieval RPG Terrain",
        styleEra = "Multi-Era",
        assetKind = AddonAssetKind.TILESET_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#10B981",
        nonPokemonOriginTag = "Medieval Tileset",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 16, gridH = 16),
      ),
      StudioAddonAssetEntry(
        id = "multi_scifi_lab_tileset",
        packId = PACK_MULTI_ERA_TILESETS_UI,
        displayName = "Neo-Cyber Lab & Space Station Tiles (32×32)",
        subtitle = "Spriters Style Custom • Clean Pokémon-Proportioned Sci-Fi Interior Tileset",
        styleEra = "Multi-Era",
        assetKind = AddonAssetKind.TILESET_SHEET,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#06B6D4",
        nonPokemonOriginTag = "Sci-Fi Tileset",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 32, gridH = 32),
      ),
      StudioAddonAssetEntry(
        id = "multi_rpg_dialogue_frames",
        packId = PACK_MULTI_ERA_TILESETS_UI,
        displayName = "Custom RPG Dialogue Borders & Battle HUDs",
        subtitle = "Spriters Style Custom • 16×16 9-Slice Window Frames & Status Badges",
        styleEra = "Multi-Era",
        assetKind = AddonAssetKind.TEXTURE_PACK,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#F59E0B",
        nonPokemonOriginTag = "Custom RPG UI",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 16, gridH = 16),
      ),
      StudioAddonAssetEntry(
        id = "multi_custom_items_sheet",
        packId = PACK_MULTI_ERA_TILESETS_UI,
        displayName = "Fantasy Relics, Runes & Potions Icon Sheet",
        subtitle = "Spriters Style Custom • 24×24 Bag Item Icons in GBA/DS Pixel Shading",
        styleEra = "Multi-Era",
        assetKind = AddonAssetKind.CHARACTER_SPRITE,
        sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
        accentHex = "#FF2A85",
        nonPokemonOriginTag = "RPG Item Icons",
        isPixelArt = true,
        defaultSliceConfig = SpriteSheetSliceConfig(gridW = 24, gridH = 24),
      ),
    ),
    PACK_GBC_GBA_STYLE_CHIPTUNE_OST to listOf(
      StudioAddonAssetEntry(
        id = "addon_ost_gbc_castle_march",
        packId = PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
        displayName = "Starlight Keep March (GBC 2A03/DMG Style)",
        subtitle = "Non-Pokémon Fantasy RPG Overworld arranged in GBC Pulse + Wave Soundfont",
        styleEra = "GBC",
        assetKind = AddonAssetKind.MUSIC_TRACK,
        sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        accentHex = "#FACC15",
        nonPokemonOriginTag = "Fantasy Chiptune OST",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "addon_ost_gba_brass_boss",
        packId = PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
        displayName = "Airship Dreadnought Boss (GBA Trumpet Style)",
        subtitle = "Non-Pokémon JRPG Boss Theme arranged in GBA Hoenn Brass & Snare Soundfont",
        styleEra = "GBA",
        assetKind = AddonAssetKind.MUSIC_TRACK,
        sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        accentHex = "#00F5D4",
        nonPokemonOriginTag = "JRPG GBA Brass OST",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "addon_ost_gba_town_flute",
        packId = PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
        displayName = "Clockwork Harbor (GBA Flute & Harp Style)",
        subtitle = "Non-Pokémon Steampunk Village Theme arranged in GBA Acoustic Soundfont",
        styleEra = "GBA",
        assetKind = AddonAssetKind.MUSIC_TRACK,
        sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        accentHex = "#38BDF8",
        nonPokemonOriginTag = "Steampunk Town OST",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
    ),
    PACK_DS_SWITCH_STYLE_CROSSOVER_OST to listOf(
      StudioAddonAssetEntry(
        id = "addon_ost_ds_piano_duel",
        packId = PACK_DS_SWITCH_STYLE_CROSSOVER_OST,
        displayName = "Twilight Citadel Duel (DS Piano & Synth Style)",
        subtitle = "Non-Pokémon Tactical RPG Rival Theme arranged in Gen IV/V DS Soundfont",
        styleEra = "DS",
        assetKind = AddonAssetKind.MUSIC_TRACK,
        sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        accentHex = "#A855F7",
        nonPokemonOriginTag = "Tactical RPG DS OST",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
      StudioAddonAssetEntry(
        id = "addon_ost_switch_symphonic_finale",
        packId = PACK_DS_SWITCH_STYLE_CROSSOVER_OST,
        displayName = "Astral Horizon Finale (Switch HD-2D Orchestral)",
        subtitle = "Non-Pokémon Sci-Fi/Fantasy Climax arranged in Switch Symphonic Rock Style",
        styleEra = "Switch",
        assetKind = AddonAssetKind.MUSIC_TRACK,
        sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS,
        imageUrlOrUri = "",
        accentHex = "#FF2A85",
        nonPokemonOriginTag = "Crossover Orchestral OST",
        isPixelArt = false,
        defaultSliceConfig = null,
      ),
    ),
  )

  /**
   * Built-in catalog rows seeded into `studio_addon_packs`.
   * IMPORTANT: Seeding these rows ONLY populates the catalog — zero rows are ever inserted into
   * `project_enabled_addons` automatically, keeping every pack disabled by default!
   */
  val builtInPackEntities: List<StudioAddonPackEntity> = listOf(
    StudioAddonPackEntity(
      packId = PACK_GBC_CROSS_HEROES,
      name = "GBC 4-Color Cross-Franchise RPG Heroes",
      styleEra = "GBC",
      sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS.token,
      description = "Non-Pokémon fantasy & sci-fi RPG heroes and original monsters rendered in 4-shade GBC Crystal proportions.",
      assetCount = builtInAssetsByPack[PACK_GBC_CROSS_HEROES]?.size ?: 4,
      isBuiltInCatalog = true,
      accentHex = "#FACC15",
    ),
    StudioAddonPackEntity(
      packId = PACK_GBA_STYLE_MONSTERS_TRAINERS,
      name = "GBA 64×64 Style Original Monsters & Trainers",
      styleEra = "GBA",
      sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS.token,
      description = "Original cyber-beasts, steampunk constructs, guest rival trainers, and fantasy tilesets in GBA Emerald 15-color style.",
      assetCount = builtInAssetsByPack[PACK_GBA_STYLE_MONSTERS_TRAINERS]?.size ?: 4,
      isBuiltInCatalog = true,
      accentHex = "#00F5D4",
    ),
    StudioAddonPackEntity(
      packId = PACK_DS_BW_GUEST_BATTLERS,
      name = "DS Gen V 96×96 Style Crossover Battlers",
      styleEra = "DS",
      sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS.token,
      description = "JRPG bladesmen, arcade guest trainers, mythic spirits, and 2.5D dungeon tilesets crafted in DS Black/White sprite style.",
      assetCount = builtInAssetsByPack[PACK_DS_BW_GUEST_BATTLERS]?.size ?: 4,
      isBuiltInCatalog = true,
      accentHex = "#6366F1",
    ),
    StudioAddonPackEntity(
      packId = PACK_3DS_PICA200_CUSTOM_3D,
      name = "3DS PICA200 Cel-Shaded Custom 3D Models",
      styleEra = "3DS",
      sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS.token,
      description = "Non-Pokémon low-poly cel-shaded mechs, chibi crossover adventurers, and arena props from Models Resource Customs.",
      assetCount = builtInAssetsByPack[PACK_3DS_PICA200_CUSTOM_3D]?.size ?: 3,
      isBuiltInCatalog = true,
      accentHex = "#A855F7",
    ),
    StudioAddonPackEntity(
      packId = PACK_SWITCH_HD2D_CUSTOM_PACK,
      name = "Switch HD-2D & Cel-PBR Custom Pack",
      styleEra = "Switch",
      sourceCategory = AddonPackSourceCategory.MODELS_STYLE_CUSTOMS.token,
      description = "Modern Switch-era cel-shaded guest heroes, original mythic fauna, and stylized village dioramas in PBR/HD-2D style.",
      assetCount = builtInAssetsByPack[PACK_SWITCH_HD2D_CUSTOM_PACK]?.size ?: 3,
      isBuiltInCatalog = true,
      accentHex = "#10B981",
    ),
    StudioAddonPackEntity(
      packId = PACK_MULTI_ERA_TILESETS_UI,
      name = "Multi-Era Pokémon-Style Tilesets & RPG UI",
      styleEra = "Multi-Era",
      sourceCategory = AddonPackSourceCategory.SPRITERS_STYLE_CUSTOMS.token,
      description = "Non-Pokémon fantasy castles, sci-fi labs, dialogue frames, and RPG item icons matched to GBC/GBA/DS sprite grids.",
      assetCount = builtInAssetsByPack[PACK_MULTI_ERA_TILESETS_UI]?.size ?: 4,
      isBuiltInCatalog = true,
      accentHex = "#FF2A85",
    ),
    StudioAddonPackEntity(
      packId = PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
      name = "GBC/GBA Pokémon-Style Crossover Chiptune OST",
      styleEra = "GBA",
      sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS.token,
      description = "Opt-in non-Pokémon JRPG & fantasy music tracks arranged in authentic GBC pulse-wave and GBA brass soundfonts.",
      assetCount = builtInAssetsByPack[PACK_GBC_GBA_STYLE_CHIPTUNE_OST]?.size ?: 3,
      isBuiltInCatalog = true,
      accentHex = "#FACC15",
    ),
    StudioAddonPackEntity(
      packId = PACK_DS_SWITCH_STYLE_CROSSOVER_OST,
      name = "DS/Switch Style Crossover Orchestral OST",
      styleEra = "Switch",
      sourceCategory = AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS.token,
      description = "Opt-in non-Pokémon tactical RPG & sci-fi soundtracks styled after DS piano/slap-bass and Switch HD-2D orchestral arrangements.",
      assetCount = builtInAssetsByPack[PACK_DS_SWITCH_STYLE_CROSSOVER_OST]?.size ?: 2,
      isBuiltInCatalog = true,
      accentHex = "#A855F7",
    ),
  )

  fun serializeAssetManifest(assets: List<StudioAddonAssetEntry>): String {
    val arr = JSONArray()
    assets.forEach { arr.put(it.toJsonObject()) }
    return arr.toString()
  }

  fun parseAssetManifest(packId: String, manifestJson: String): List<StudioAddonAssetEntry> {
    if (manifestJson.isBlank() || manifestJson == "[]") return emptyList()
    return runCatching {
      val arr = JSONArray(manifestJson)
      (0 until arr.length()).mapNotNull { idx ->
        val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
        StudioAddonAssetEntry.fromJsonObject(packId, obj, idx)
      }
    }.getOrDefault(emptyList())
  }

  /**
   * Resolves all non-Pokémon custom assets belonging to a single [StudioAddonPackEntity].
   */
  fun resolveAssetsForPack(pack: StudioAddonPackEntity): List<StudioAddonAssetEntry> {
    if (pack.isBuiltInCatalog) {
      val builtIn = builtInAssetsByPack[pack.packId]
      if (!builtIn.isNullOrEmpty()) return builtIn
    }
    return parseAssetManifest(pack.packId, pack.manifestJson)
  }

  /**
   * STRICT ISOLATION RESOLVER:
   * Returns ONLY assets from packs explicitly present in [enabledPackIds].
   * When [enabledPackIds] is empty (the default on Pokémon: Prism Resonance and every new project),
   * this returns `emptyList()`.
   */
  fun resolveEnabledAddonAssets(
    allPacks: List<StudioAddonPackEntity>,
    enabledPackIds: Set<String>,
  ): List<StudioAddonAssetEntry> {
    if (enabledPackIds.isEmpty()) return emptyList()
    return allPacks
      .filter { it.packId in enabledPackIds }
      .flatMap { resolveAssetsForPack(it) }
  }

  /**
   * Renders a clean-room, non-Pokémon procedural placeholder bitmap (pixel-exact `setPixels`)
   * for any Add-On Pack asset when offline or when a curated catalog link has no local file yet.
   * Ensures Slicer, Viewport Compare, and Sprite Editor Onion-Skin work 100% offline with zero
   * reliance on Pokémon species rigs.
   */
  fun renderOfflineAddonPlaceholderBitmap(
    asset: StudioAddonAssetEntry,
    sizePx: Int = 64,
  ): Bitmap {
    val dim = sizePx.coerceIn(16, 128)
    val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(dim * dim) { Color.TRANSPARENT }
    val seed = abs(asset.id.hashCode() * 31 + asset.packId.hashCode())
    val primary = runCatching { Color.parseColor(asset.accentHex) }.getOrDefault(Color.parseColor("#A855F7"))
    val ink = Color.parseColor("#111827")
    val highlight = Color.argb(
      255,
      ((Color.red(primary) + 255) / 2).coerceAtMost(255),
      ((Color.green(primary) + 255) / 2).coerceAtMost(255),
      ((Color.blue(primary) + 255) / 2).coerceAtMost(255),
    )
    val shadow = Color.argb(
      255,
      (Color.red(primary) * 2 / 3),
      (Color.green(primary) * 2 / 3),
      (Color.blue(primary) * 2 / 3),
    )

    val grid = 16
    val cell = (dim / grid).coerceAtLeast(1)
    fun fillCell(gx: Int, gy: Int, color: Int) {
      if (gx !in 0 until grid || gy !in 0 until grid) return
      for (dy in 0 until cell) {
        val py = gy * cell + dy
        if (py >= dim) continue
        for (dx in 0 until cell) {
          val px = gx * cell + dx
          if (px < dim) pixels[py * dim + px] = color
        }
      }
    }

    when (asset.assetKind) {
      AddonAssetKind.TILESET_SHEET, AddonAssetKind.TEXTURE_PACK -> {
        // Crisp 4-quadrant retro tileset pattern (stone/brick/emblem/border)
        for (gy in 1 until 15) {
          for (gx in 1 until 15) {
            val isBorder = gx == 1 || gx == 14 || gy == 1 || gy == 14 || gx == 8 || gy == 8
            val checker = ((gx + gy + (seed and 3)) % 2 == 0)
            val col = when {
              isBorder -> ink
              gx < 8 && gy < 8 -> if (checker) primary else highlight
              gx >= 8 && gy < 8 -> if ((gx * gy + seed) % 3 == 0) shadow else primary
              gx < 8 && gy >= 8 -> if (gy % 2 == 0) highlight else shadow
              else -> if (checker) shadow else primary
            }
            fillCell(gx, gy, col)
          }
        }
      }

      AddonAssetKind.MODEL_3D -> {
        // Isometric 3D cel-shaded prism/crystal cube icon
        for (gy in 2 until 14) {
          for (gx in 2 until 14) {
            val dx = gx - 8
            val dy = gy - 8
            val manhattan = abs(dx) + abs(dy)
            if (manhattan <= 5) {
              val col = when {
                manhattan == 5 -> ink
                dy < 0 -> highlight
                dx < 0 -> primary
                else -> shadow
              }
              fillCell(gx, gy, col)
            }
          }
        }
      }

      else -> {
        // Symmetric RPG hero / custom monster silhouette in Pokémon-style ink outline
        val mask = Array(grid) { BooleanArray(grid) }
        for (gy in 2..13) {
          for (gx in 3..7) {
            val h = abs((seed xor (gx * 97 + gy * 151)))
            val body = (gx >= 5 && gy in 4..11) || (gy in 3..6 && gx >= 4) || (h % 4 == 0 && gy in 3..12)
            if (body) {
              mask[gy][gx] = true
              mask[gy][grid - 1 - gx] = true
            }
          }
        }
        for (gy in 1 until 15) {
          for (gx in 1 until 15) {
            if (mask[gy][gx]) {
              val col = when {
                gy == 5 && (gx == 6 || gx == 9) -> ink
                gy <= 4 -> highlight
                gy >= 10 -> shadow
                else -> primary
              }
              fillCell(gx, gy, col)
            } else {
              val neighbor = mask[gy - 1][gx] || mask[gy + 1][gx] || mask[gy][gx - 1] || mask[gy][gx + 1]
              if (neighbor) fillCell(gx, gy, ink)
            }
          }
        }
      }
    }

    bmp.setPixels(pixels, 0, dim, 0, 0, dim, dim)
    return bmp
  }

  /**
   * Pure-Kotlin helper that infers style era, [AddonAssetKind], and default slice grid from a filename.
   */
  fun classifyImportedAssetFilename(fileName: String): Triple<AddonAssetKind, String, SpriteSheetSliceConfig?> {
    val lower = fileName.lowercase()
    val era = when {
      lower.contains("3ds") || lower.contains("pica") -> "3DS"
      lower.contains("gbc") || lower.contains("crystal") || lower.contains("dmg") -> "GBC"
      lower.contains("gba") || lower.contains("emerald") || lower.contains("frlg") -> "GBA"
      lower.contains("nds") || lower.contains("bw") || lower.contains("ds") -> "DS"
      lower.contains("switch") || lower.contains("hd2d") || lower.contains("pbr") -> "Switch"
      else -> "Multi-Era"
    }
    val is3d = lower.endsWith(".obj") || lower.endsWith(".glb") || lower.endsWith(".gltf") || lower.endsWith(".fbx")
    if (is3d) {
      return Triple(AddonAssetKind.MODEL_3D, if (era == "Multi-Era") "3DS" else era, null)
    }
    return when {
      lower.contains("tile") || lower.contains("map") ->
        Triple(AddonAssetKind.TILESET_SHEET, era, SpriteSheetSliceConfig(gridW = 16, gridH = 16))
      lower.contains("trainer") || lower.contains("hero") || lower.contains("npc") ->
        Triple(AddonAssetKind.TRAINER_SHEET, era, SpriteSheetSliceConfig(gridW = 64, gridH = 64))
      lower.contains("tex") || lower.contains("ui") || lower.contains("frame") ->
        Triple(AddonAssetKind.TEXTURE_PACK, era, SpriteSheetSliceConfig(gridW = 32, gridH = 32))
      lower.contains("mon") || lower.contains("beast") || lower.contains("creature") ->
        Triple(AddonAssetKind.MONSTER_SPRITE, era, SpriteSheetSliceConfig(gridW = 64, gridH = 64))
      else ->
        Triple(AddonAssetKind.CHARACTER_SPRITE, era, SpriteSheetSliceConfig(gridW = 32, gridH = 32))
    }
  }

  private val supportedExtensions = setOf("png", "webp", "jpg", "jpeg", "obj", "glb", "gltf", "fbx")

  fun isSupportedAddonFile(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in supportedExtensions
  }

  /**
   * Zero-permission Android SAF Folder Importer (`ActivityResultContracts.OpenDocumentTree`).
   * Scans the user-selected folder using [DocumentsContract], extracts supported sprite sheets,
   * tilesets, and 3D models into a reusable [StudioAddonPackEntity] (`USER_SAF_PACK`).
   * Strictly disabled by default until the user toggles it ON for a specific project.
   */
  fun importFromSafTreeUri(
    context: Context,
    treeUri: Uri,
  ): Result<StudioAddonPackEntity> = runCatching {
    runCatching {
      context.contentResolver.takePersistableUriPermission(
        treeUri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }

    val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
    val folderName = treeDocId
      .substringAfterLast(':')
      .substringAfterLast('/')
      .trim()
      .ifBlank { "Custom SAF Pack" }
    val packId = "saf_folder_${UUID.randomUUID().toString().take(8)}"
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)

    val discoveredAssets = mutableListOf<StudioAddonAssetEntry>()
    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
    )
    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
      val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
      val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
      val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
      var idx = 0
      while (cursor.moveToNext() && discoveredAssets.size < 64) {
        val docId = if (idCol >= 0) cursor.getString(idCol).orEmpty() else continue
        val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
        if (!isSupportedAddonFile(displayName) && !mime.startsWith("image/")) continue

        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val (kind, era, sliceCfg) = classifyImportedAssetFilename(displayName)
        val cleanTitle = displayName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
          .ifBlank { "SAF Asset ${idx + 1}" }
        discoveredAssets += StudioAddonAssetEntry(
          id = "saf_${idx + 1}",
          packId = packId,
          displayName = cleanTitle,
          subtitle = "Local SAF Folder ($displayName) • $folderName",
          styleEra = era,
          assetKind = kind,
          sourceCategory = AddonPackSourceCategory.USER_SAF_PACK,
          imageUrlOrUri = fileUri.toString(),
          accentHex = "#00F5D4",
          nonPokemonOriginTag = "SAF Folder Pack",
          isPixelArt = kind != AddonAssetKind.MODEL_3D,
          defaultSliceConfig = sliceCfg,
        )
        idx++
      }
    }

    if (discoveredAssets.isEmpty()) {
      error("No supported sprite/tileset images (.png/.webp/.jpg) or 3D models (.obj/.glb) found in '$folderName'.")
    }

    val dominantEra = discoveredAssets.groupingBy { it.styleEra }.eachCount().maxByOrNull { it.value }?.key ?: "Multi-Era"
    StudioAddonPackEntity(
      packId = packId,
      name = folderName.take(64),
      styleEra = dominantEra,
      sourceCategory = AddonPackSourceCategory.USER_SAF_PACK.token,
      description = "User SAF folder pack mounted from '$folderName' (${discoveredAssets.size} custom Pokémon-style assets).",
      assetCount = discoveredAssets.size,
      isBuiltInCatalog = false,
      rootTreeUri = treeUri.toString(),
      manifestJson = serializeAssetManifest(discoveredAssets),
      accentHex = "#00F5D4",
      updatedAtEpochMs = System.currentTimeMillis(),
    )
  }

  /**
   * Zero-permission Android SAF ZIP Archive Importer (`ActivityResultContracts.OpenDocument`).
   * Safely extracts supported image/3D entries into `filesDir/addon_packs/<packId>/` with strict
   * zip-slip protection so imported packs remain 100% available offline.
   */
  fun importFromSafZipUri(
    context: Context,
    zipUri: Uri,
    displayName: String,
  ): Result<StudioAddonPackEntity> = runCatching {
    val cleanPackName = displayName
      .substringAfterLast('/')
      .substringBeforeLast('.')
      .replace('_', ' ')
      .trim()
      .ifBlank { "Imported ZIP Add-On Pack" }
    val packId = "saf_zip_${UUID.randomUUID().toString().take(8)}"
    val packDir = File(File(context.filesDir, "addon_packs"), packId).apply { mkdirs() }
    val canonicalRoot = packDir.canonicalFile

    val extractedAssets = mutableListOf<StudioAddonAssetEntry>()
    val input = context.contentResolver.openInputStream(zipUri)
      ?: error("Unable to open selected ZIP archive.")

    input.use { rawStream ->
      ZipInputStream(rawStream).use { zis ->
        var entry = zis.nextEntry
        var idx = 0
        while (entry != null && extractedAssets.size < 64) {
          if (!entry.isDirectory) {
            val baseName = entry.name.substringAfterLast('/').trim()
            if (baseName.isNotEmpty() && !baseName.startsWith(".") && isSupportedAddonFile(baseName)) {
              val safeFileName = "${idx + 1}_${baseName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
              val outFile = File(packDir, safeFileName).canonicalFile
              // Zip-slip path traversal guard
              if (outFile.path.startsWith(canonicalRoot.path + File.separator)) {
                FileOutputStream(outFile).use { fos ->
                  val buf = ByteArray(8192)
                  var total = 0L
                  var read = zis.read(buf)
                  while (read > 0 && total < 8L * 1024L * 1024L) {
                    fos.write(buf, 0, read)
                    total += read
                    read = zis.read(buf)
                  }
                }
                val (kind, era, sliceCfg) = classifyImportedAssetFilename(baseName)
                val title = baseName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                  .ifBlank { "ZIP Asset ${idx + 1}" }
                extractedAssets += StudioAddonAssetEntry(
                  id = "zip_${idx + 1}",
                  packId = packId,
                  displayName = title,
                  subtitle = "Local ZIP Pack ($baseName) • $cleanPackName",
                  styleEra = era,
                  assetKind = kind,
                  sourceCategory = AddonPackSourceCategory.USER_SAF_PACK,
                  imageUrlOrUri = Uri.fromFile(outFile).toString(),
                  accentHex = "#A855F7",
                  nonPokemonOriginTag = "SAF ZIP Pack",
                  isPixelArt = kind != AddonAssetKind.MODEL_3D,
                  defaultSliceConfig = sliceCfg,
                )
                idx++
              }
            }
          }
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }
    }

    if (extractedAssets.isEmpty()) {
      packDir.deleteRecursively()
      error("No supported sprite sheets (.png/.webp/.jpg) or 3D models (.obj/.glb) found inside '$displayName'.")
    }

    val dominantEra = extractedAssets.groupingBy { it.styleEra }.eachCount().maxByOrNull { it.value }?.key ?: "Multi-Era"
    StudioAddonPackEntity(
      packId = packId,
      name = cleanPackName.take(64),
      styleEra = dominantEra,
      sourceCategory = AddonPackSourceCategory.USER_SAF_PACK.token,
      description = "User SAF ZIP Add-On Pack extracted offline (${extractedAssets.size} custom Pokémon-style assets).",
      assetCount = extractedAssets.size,
      isBuiltInCatalog = false,
      rootTreeUri = zipUri.toString(),
      manifestJson = serializeAssetManifest(extractedAssets),
      accentHex = "#A855F7",
      updatedAtEpochMs = System.currentTimeMillis(),
    )
  }
}

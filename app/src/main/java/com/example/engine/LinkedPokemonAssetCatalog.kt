package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import com.example.data.local.CreatureVariantForm
import com.example.data.local.LinkedAssetReferenceEntity
import com.example.data.local.NationalAtlasIndex

enum class LinkedAssetType(val token: String, val label: String) {
  SPRITE_2D("SPRITE_2D", "2D Sprite"),
  SPRITE_SHEET("SPRITE_SHEET", "Sprite Sheet"),
  MODEL_3D("MODEL_3D", "3D Model"),
  ARTWORK("ARTWORK", "Official Art"),
}

enum class LinkedAssetSource(val token: String, val label: String, val shortBadge: String) {
  POKEAPI_OFFICIAL("POKEAPI_OFFICIAL", "PokéAPI Official", "POKEAPI"),
  SPRITERS_RESOURCE_OFFICIAL("SPRITERS_RESOURCE_OFFICIAL", "Spriters Resource (Official)", "TSR OFF."),
  SPRITERS_RESOURCE_CUSTOM("SPRITERS_RESOURCE_CUSTOM", "Spriters Resource (Custom)", "TSR CUST."),
  MODELS_RESOURCE_OFFICIAL("MODELS_RESOURCE_OFFICIAL", "Models Resource (Official)", "TMR 3D"),
  MODELS_RESOURCE_CUSTOM("MODELS_RESOURCE_CUSTOM", "Models Resource (Custom)", "TMR CUST."),
  USER_SAF("USER_SAF", "Local Device Import (SAF)", "LOCAL SAF"),
}

enum class PokemonSpriteEra(
  val token: String,
  val label: String,
  val maxDexSupported: Int,
  val supportsBack: Boolean,
  val supportsShiny: Boolean,
  val isPixelArt: Boolean,
) {
  GEN1_RBY("GEN1_RBY", "Gen I R/B", 151, true, false, true),
  GEN1_YELLOW("GEN1_YELLOW", "Gen I Yellow", 151, true, false, true),
  GEN2_GOLD("GEN2_GOLD", "Gen II Gold", 251, true, true, true),
  GEN2_CRYSTAL("GEN2_CRYSTAL", "Gen II Crystal", 251, true, true, true),
  GEN3_EMERALD("GEN3_EMERALD", "Gen III Emerald", 386, false, true, true),
  GEN3_FRLG("GEN3_FRLG", "Gen III FR/LG", 151, true, true, true),
  GEN4_PLATINUM("GEN4_PLATINUM", "Gen IV Platinum", 493, true, true, true),
  GEN4_HGSS("GEN4_HGSS", "Gen IV HG/SS", 493, true, true, true),
  GEN5_BW("GEN5_BW", "Gen V B/W", 649, true, true, true),
  GEN6_8_SHOWDOWN("GEN6_8_SHOWDOWN", "Gen VI–IX Showdown", 1025, true, true, true),
  HOME_3D("HOME_3D", "HOME 3D Render", 1025, false, true, false),
  OFFICIAL_ARTWORK("OFFICIAL_ARTWORK", "Official Sugimori Art", 1025, false, true, false),
}

enum class PokemonFormVariant(val token: String, val label: String) {
  DEFAULT("DEFAULT", "Standard"),
  REGIONAL_ALOLA("REGIONAL_ALOLA", "Alolan"),
  REGIONAL_GALAR("REGIONAL_GALAR", "Galarian"),
  REGIONAL_HISUI("REGIONAL_HISUI", "Hisuian"),
  REGIONAL_PALDEA("REGIONAL_PALDEA", "Paldean"),
  MEGA("MEGA", "Mega"),
  MEGA_X("MEGA_X", "Mega X"),
  MEGA_Y("MEGA_Y", "Mega Y"),
  GIGANTAMAX("GIGANTAMAX", "Gigantamax"),
  PARADOX("PARADOX", "Paradox"),
}

data class SpriteSheetSliceConfig(
  val gridW: Int = 32,
  val gridH: Int = 32,
  val offsetX: Int = 0,
  val offsetY: Int = 0,
  val paddingX: Int = 0,
  val paddingY: Int = 0,
  val col: Int = 0,
  val row: Int = 0,
) {
  fun normalized(): SpriteSheetSliceConfig = copy(
    gridW = gridW.coerceIn(8, 256),
    gridH = gridH.coerceIn(8, 256),
    offsetX = offsetX.coerceAtLeast(0),
    offsetY = offsetY.coerceAtLeast(0),
    paddingX = paddingX.coerceIn(0, 64),
    paddingY = paddingY.coerceIn(0, 64),
    col = col.coerceAtLeast(0),
    row = row.coerceAtLeast(0),
  )
}

data class SliceRectPx(
  val left: Int,
  val top: Int,
  val width: Int,
  val height: Int,
  val totalCols: Int,
  val totalRows: Int,
  val clampedCol: Int,
  val clampedRow: Int,
) {
  val right: Int get() = left + width
  val bottom: Int get() = top + height
}

data class ObjMeshSummary(
  val vertexCount: Int,
  val texCoordCount: Int,
  val normalCount: Int,
  val faceCount: Int,
  val objectNames: List<String>,
) {
  val isValidObj: Boolean get() = vertexCount > 0 && faceCount > 0
}

data class LinkedAssetCatalogEntry(
  val id: String,
  val dexNumber: Int,
  val displayName: String,
  val subtitle: String,
  val assetType: LinkedAssetType,
  val source: LinkedAssetSource,
  val imageUrlOrUri: String,
  val fallbackImageUrl: String = "",
  val sourcePageUrl: String = "",
  val eraTag: String = "",
  val variantTag: String = "",
  val categoryTag: String = "Sprites",
  val isPixelArt: Boolean = true,
  val defaultSliceConfig: SpriteSheetSliceConfig? = null,
) {
  fun toRoomEntity(
    projectId: String,
    sliceOverride: SpriteSheetSliceConfig? = defaultSliceConfig,
    notes: String = subtitle,
  ): LinkedAssetReferenceEntity {
    val sc = (sliceOverride ?: SpriteSheetSliceConfig()).normalized()
    return LinkedAssetReferenceEntity(
      id = id,
      projectId = projectId,
      dexNumber = dexNumber.coerceIn(0, 1025),
      displayName = displayName,
      assetType = assetType.token,
      source = source.token,
      urlOrUri = imageUrlOrUri,
      sourcePageUrl = sourcePageUrl,
      eraTag = eraTag,
      variantTag = variantTag,
      gridW = sc.gridW,
      gridH = sc.gridH,
      offsetX = sc.offsetX,
      offsetY = sc.offsetY,
      paddingX = sc.paddingX,
      paddingY = sc.paddingY,
      sliceCol = sc.col,
      sliceRow = sc.row,
      notes = notes,
      updatedAtEpochMs = System.currentTimeMillis(),
    )
  }

  companion object {
    fun fromRoomEntity(entity: LinkedAssetReferenceEntity): LinkedAssetCatalogEntry {
      val type = LinkedAssetType.entries.firstOrNull { it.token == entity.assetType } ?: LinkedAssetType.SPRITE_2D
      val src = LinkedAssetSource.entries.firstOrNull { it.token == entity.source } ?: LinkedAssetSource.POKEAPI_OFFICIAL
      return LinkedAssetCatalogEntry(
        id = entity.id,
        dexNumber = entity.dexNumber,
        displayName = entity.displayName,
        subtitle = entity.notes.ifBlank { "${src.label} • ${entity.eraTag.ifBlank { type.label }}" },
        assetType = type,
        source = src,
        imageUrlOrUri = entity.urlOrUri,
        fallbackImageUrl = LinkedPokemonAssetCatalog.resolveOfficialSpriteUrl(
          dexNumber = entity.dexNumber.coerceIn(1, 1025),
          era = PokemonSpriteEra.HOME_3D,
        ),
        sourcePageUrl = entity.sourcePageUrl,
        eraTag = entity.eraTag,
        variantTag = entity.variantTag,
        categoryTag = type.label,
        isPixelArt = type == LinkedAssetType.SPRITE_2D || type == LinkedAssetType.SPRITE_SHEET,
        defaultSliceConfig = SpriteSheetSliceConfig(
          gridW = entity.gridW,
          gridH = entity.gridH,
          offsetX = entity.offsetX,
          offsetY = entity.offsetY,
          paddingX = entity.paddingX,
          paddingY = entity.paddingY,
          col = entity.sliceCol,
          row = entity.sliceRow,
        ).normalized(),
      )
    }
  }
}

/**
 * Pure-Kotlin Unified Linked Pokémon Reference Catalog (#0001–#1025 + Regional/Mega/Gmax/Paradox forms)
 * plus searchable indexes for The Spriters Resource (Official & Custom) and The Models Resource
 * (Official & Custom 3D). 100% offline-safe URL resolution with deterministic fallbacks.
 */
object LinkedPokemonAssetCatalog {
  const val POKEAPI_SPRITES_BASE =
    "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon"

  /**
   * Canonical PokeAPI alternate-form sprite IDs for flagship Regional, Mega, Gigantamax, and Paradox forms.
   */
  private val alternateFormSpriteIds: Map<Pair<Int, PokemonFormVariant>, Int> = mapOf(
    // Mega Evolutions
    (3 to PokemonFormVariant.MEGA) to 10033,
    (6 to PokemonFormVariant.MEGA) to 10034,
    (6 to PokemonFormVariant.MEGA_X) to 10034,
    (6 to PokemonFormVariant.MEGA_Y) to 10035,
    (9 to PokemonFormVariant.MEGA) to 10036,
    (65 to PokemonFormVariant.MEGA) to 10037,
    (94 to PokemonFormVariant.MEGA) to 10038,
    (130 to PokemonFormVariant.MEGA) to 10041,
    (150 to PokemonFormVariant.MEGA) to 10043,
    (150 to PokemonFormVariant.MEGA_X) to 10043,
    (150 to PokemonFormVariant.MEGA_Y) to 10044,
    (212 to PokemonFormVariant.MEGA) to 10046,
    (248 to PokemonFormVariant.MEGA) to 10049,
    (254 to PokemonFormVariant.MEGA) to 10065,
    (257 to PokemonFormVariant.MEGA) to 10050,
    (260 to PokemonFormVariant.MEGA) to 10064,
    (282 to PokemonFormVariant.MEGA) to 10051,
    (373 to PokemonFormVariant.MEGA) to 10089,
    (376 to PokemonFormVariant.MEGA) to 10076,
    (384 to PokemonFormVariant.MEGA) to 10079,
    (445 to PokemonFormVariant.MEGA) to 10058,
    (448 to PokemonFormVariant.MEGA) to 10059,
    // Regional Alolan
    (19 to PokemonFormVariant.REGIONAL_ALOLA) to 10091,
    (26 to PokemonFormVariant.REGIONAL_ALOLA) to 10100,
    (37 to PokemonFormVariant.REGIONAL_ALOLA) to 10103,
    (38 to PokemonFormVariant.REGIONAL_ALOLA) to 10104,
    (52 to PokemonFormVariant.REGIONAL_ALOLA) to 10107,
    (103 to PokemonFormVariant.REGIONAL_ALOLA) to 10114,
    (105 to PokemonFormVariant.REGIONAL_ALOLA) to 10115,
    // Regional Galarian
    (52 to PokemonFormVariant.REGIONAL_GALAR) to 10161,
    (77 to PokemonFormVariant.REGIONAL_GALAR) to 10162,
    (78 to PokemonFormVariant.REGIONAL_GALAR) to 10163,
    (83 to PokemonFormVariant.REGIONAL_GALAR) to 10166,
    (110 to PokemonFormVariant.REGIONAL_GALAR) to 10167,
    (144 to PokemonFormVariant.REGIONAL_GALAR) to 10169,
    (145 to PokemonFormVariant.REGIONAL_GALAR) to 10170,
    (146 to PokemonFormVariant.REGIONAL_GALAR) to 10171,
    (263 to PokemonFormVariant.REGIONAL_GALAR) to 10174,
    // Regional Hisuian
    (58 to PokemonFormVariant.REGIONAL_HISUI) to 10229,
    (59 to PokemonFormVariant.REGIONAL_HISUI) to 10230,
    (100 to PokemonFormVariant.REGIONAL_HISUI) to 10231,
    (157 to PokemonFormVariant.REGIONAL_HISUI) to 10233,
    (215 to PokemonFormVariant.REGIONAL_HISUI) to 10235,
    (503 to PokemonFormVariant.REGIONAL_HISUI) to 10236,
    (570 to PokemonFormVariant.REGIONAL_HISUI) to 10238,
    (571 to PokemonFormVariant.REGIONAL_HISUI) to 10239,
    (706 to PokemonFormVariant.REGIONAL_HISUI) to 10242,
    (724 to PokemonFormVariant.REGIONAL_HISUI) to 10244,
    // Regional Paldean
    (128 to PokemonFormVariant.REGIONAL_PALDEA) to 10250,
    (194 to PokemonFormVariant.REGIONAL_PALDEA) to 10253,
    // Gigantamax
    (6 to PokemonFormVariant.GIGANTAMAX) to 10196,
    (25 to PokemonFormVariant.GIGANTAMAX) to 10199,
    (94 to PokemonFormVariant.GIGANTAMAX) to 10202,
    (131 to PokemonFormVariant.GIGANTAMAX) to 10204,
    (133 to PokemonFormVariant.GIGANTAMAX) to 10205,
    (143 to PokemonFormVariant.GIGANTAMAX) to 10206,
    (812 to PokemonFormVariant.GIGANTAMAX) to 10209,
    (815 to PokemonFormVariant.GIGANTAMAX) to 10210,
    (818 to PokemonFormVariant.GIGANTAMAX) to 10211,
    // Paradox (maps classic relatives to their Paradox Dex entries + direct Paradox dex IDs)
    (39 to PokemonFormVariant.PARADOX) to 985,   // Scream Tail
    (200 to PokemonFormVariant.PARADOX) to 987,  // Flutter Mane
    (225 to PokemonFormVariant.PARADOX) to 991,  // Iron Bundle
    (232 to PokemonFormVariant.PARADOX) to 984,  // Great Tusk
    (248 to PokemonFormVariant.PARADOX) to 995,  // Iron Thorns
    (373 to PokemonFormVariant.PARADOX) to 1005, // Roaring Moon
    (475 to PokemonFormVariant.PARADOX) to 1006, // Iron Valiant
    (245 to PokemonFormVariant.PARADOX) to 1009, // Walking Wake
    (1007 to PokemonFormVariant.PARADOX) to 1007,
    (1008 to PokemonFormVariant.PARADOX) to 1008,
  )

  /**
   * Returns all form variants explicitly registered for [dexNumber] (always includes [PokemonFormVariant.DEFAULT]).
   */
  fun availableFormVariants(dexNumber: Int): List<PokemonFormVariant> {
    val clamped = dexNumber.coerceIn(1, 1025)
    val extras = PokemonFormVariant.entries.filter { variant ->
      variant != PokemonFormVariant.DEFAULT &&
        (alternateFormSpriteIds.containsKey(clamped to variant) ||
          (variant == PokemonFormVariant.PARADOX && clamped in 984..1010))
    }
    return listOf(PokemonFormVariant.DEFAULT) + extras
  }

  /**
   * Resolves the effective PokeAPI sprite numeric ID for a base Dex # + optional form variant.
   */
  fun resolveEffectiveSpriteId(
    dexNumber: Int,
    formVariant: PokemonFormVariant = PokemonFormVariant.DEFAULT,
  ): Int {
    val clamped = dexNumber.coerceIn(1, 1025)
    if (formVariant == PokemonFormVariant.DEFAULT) return clamped
    return alternateFormSpriteIds[clamped to formVariant] ?: clamped
  }

  /**
   * Resolves the canonical PokeAPI / GitHub `PokeAPI/sprites` URL for any species #0001–#1025
   * across all eras, Shiny/Back variants, and alternate forms.
   * Automatically falls back to canonical modern pixel sprite or HOME 3D render when a newer Pokémon
   * or form did not exist in an older retro generation (e.g., Gen IX Pokémon queried under Gen I R/B).
   */
  fun resolveOfficialSpriteUrl(
    dexNumber: Int,
    era: PokemonSpriteEra,
    shiny: Boolean = false,
    back: Boolean = false,
    formVariant: PokemonFormVariant = PokemonFormVariant.DEFAULT,
  ): String {
    val clampedDex = dexNumber.coerceIn(1, 1025)
    val effectiveId = resolveEffectiveSpriteId(clampedDex, formVariant)
    val isAlternateForm = effectiveId > 1025

    // Alternate forms (Mega/Regional/Gmax) use canonical sprite root / showdown / home / artwork
    if (isAlternateForm) {
      return when (era) {
        PokemonSpriteEra.OFFICIAL_ARTWORK -> {
          if (shiny) "$POKEAPI_SPRITES_BASE/other/official-artwork/shiny/$effectiveId.png"
          else "$POKEAPI_SPRITES_BASE/other/official-artwork/$effectiveId.png"
        }
        PokemonSpriteEra.HOME_3D -> {
          if (shiny) "$POKEAPI_SPRITES_BASE/other/home/shiny/$effectiveId.png"
          else "$POKEAPI_SPRITES_BASE/other/home/$effectiveId.png"
        }
        PokemonSpriteEra.GEN6_8_SHOWDOWN -> buildShowdownUrl(effectiveId, shiny, back)
        else -> buildRootSpriteUrl(effectiveId, shiny, back)
      }
    }

    // If the Pokémon debuted after the requested retro era, gracefully fall back to root pixel sprite
    if (clampedDex > era.maxDexSupported) {
      return buildRootSpriteUrl(clampedDex, shiny, back)
    }

    return when (era) {
      PokemonSpriteEra.GEN1_RBY -> {
        val segment = if (back) "back/" else ""
        "$POKEAPI_SPRITES_BASE/versions/generation-i/red-blue/transparent/${segment}$clampedDex.png"
      }
      PokemonSpriteEra.GEN1_YELLOW -> {
        val segment = if (back) "back/" else ""
        "$POKEAPI_SPRITES_BASE/versions/generation-i/yellow/transparent/${segment}$clampedDex.png"
      }
      PokemonSpriteEra.GEN2_GOLD -> {
        val seg = buildString {
          if (back) append("back/")
          if (shiny) append("shiny/")
        }
        "$POKEAPI_SPRITES_BASE/versions/generation-ii/gold/transparent/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN2_CRYSTAL -> {
        val seg = buildString {
          if (back) append("back/")
          if (shiny) append("shiny/")
        }
        "$POKEAPI_SPRITES_BASE/versions/generation-ii/crystal/transparent/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN3_EMERALD -> {
        val seg = if (shiny) "shiny/" else ""
        "$POKEAPI_SPRITES_BASE/versions/generation-iii/emerald/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN3_FRLG -> {
        val seg = buildString {
          if (back) append("back/")
          if (shiny) append("shiny/")
        }
        "$POKEAPI_SPRITES_BASE/versions/generation-iii/firered-leafgreen/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN4_PLATINUM -> {
        val seg = buildString {
          if (back) append("back/")
          if (shiny) append("shiny/")
        }
        "$POKEAPI_SPRITES_BASE/versions/generation-iv/platinum/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN4_HGSS -> {
        val seg = buildString {
          if (back) append("back/")
          if (shiny) append("shiny/")
        }
        "$POKEAPI_SPRITES_BASE/versions/generation-iv/heartgold-soulsilver/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN5_BW -> {
        val seg = buildString {
          if (back) append("back/")
          if (shiny) append("shiny/")
        }
        "$POKEAPI_SPRITES_BASE/versions/generation-v/black-white/${seg}$clampedDex.png"
      }
      PokemonSpriteEra.GEN6_8_SHOWDOWN -> buildShowdownUrl(clampedDex, shiny, back)
      PokemonSpriteEra.HOME_3D -> {
        if (shiny) "$POKEAPI_SPRITES_BASE/other/home/shiny/$clampedDex.png"
        else "$POKEAPI_SPRITES_BASE/other/home/$clampedDex.png"
      }
      PokemonSpriteEra.OFFICIAL_ARTWORK -> {
        if (shiny) "$POKEAPI_SPRITES_BASE/other/official-artwork/shiny/$clampedDex.png"
        else "$POKEAPI_SPRITES_BASE/other/official-artwork/$clampedDex.png"
      }
    }
  }

  private fun buildRootSpriteUrl(spriteId: Int, shiny: Boolean, back: Boolean): String {
    val seg = buildString {
      if (back) append("back/")
      if (shiny) append("shiny/")
    }
    return "$POKEAPI_SPRITES_BASE/${seg}$spriteId.png"
  }

  private fun buildShowdownUrl(spriteId: Int, shiny: Boolean, back: Boolean): String {
    val seg = buildString {
      if (back) append("back/")
      if (shiny) append("shiny/")
    }
    return "$POKEAPI_SPRITES_BASE/other/showdown/${seg}$spriteId.gif"
  }

  /**
   * Builds a [LinkedAssetCatalogEntry] for any species #0001–#1025 with the chosen era, shiny, back, and form options.
   */
  fun buildOfficialSpeciesEntry(
    dexNumber: Int,
    speciesName: String = NationalAtlasIndex.peekSpecies(dexNumber).name,
    era: PokemonSpriteEra = PokemonSpriteEra.GEN5_BW,
    shiny: Boolean = false,
    back: Boolean = false,
    formVariant: PokemonFormVariant = PokemonFormVariant.DEFAULT,
  ): LinkedAssetCatalogEntry {
    val clamped = dexNumber.coerceIn(1, 1025)
    val url = resolveOfficialSpriteUrl(clamped, era, shiny, back, formVariant)
    val fallbackUrl = resolveOfficialSpriteUrl(clamped, PokemonSpriteEra.HOME_3D, shiny, false, formVariant)
    val variantTokens = buildList {
      if (formVariant != PokemonFormVariant.DEFAULT) add(formVariant.label)
      if (shiny) add("Shiny")
      if (back) add("Back")
    }
    val variantLabel = variantTokens.joinToString(" • ").ifEmpty { "Standard Front" }
    val assetType = when (era) {
      PokemonSpriteEra.HOME_3D -> LinkedAssetType.MODEL_3D
      PokemonSpriteEra.OFFICIAL_ARTWORK -> LinkedAssetType.ARTWORK
      else -> LinkedAssetType.SPRITE_2D
    }
    val padded = clamped.toString().padStart(4, '0')
    return LinkedAssetCatalogEntry(
      id = "pokeapi_${clamped}_${era.token}_${formVariant.token}_${if (shiny) "sh" else "nm"}_${if (back) "bk" else "fr"}",
      dexNumber = clamped,
      displayName = "#$padded $speciesName (${era.label})",
      subtitle = "$variantLabel • PokéAPI / GitHub Sprites",
      assetType = assetType,
      source = LinkedAssetSource.POKEAPI_OFFICIAL,
      imageUrlOrUri = url,
      fallbackImageUrl = fallbackUrl,
      sourcePageUrl = "https://github.com/PokeAPI/sprites/tree/master/sprites/pokemon",
      eraTag = era.label,
      variantTag = variantLabel,
      categoryTag = era.label,
      isPixelArt = era.isPixelArt,
      defaultSliceConfig = null,
    )
  }

  /**
   * Generates all era entries for a single species (#0001–#1025) so users can compare Gen I → Gen IX + HOME 3D.
   */
  fun getAllMultiGenEntriesForSpecies(
    dexNumber: Int,
    speciesName: String = NationalAtlasIndex.peekSpecies(dexNumber).name,
    shiny: Boolean = false,
    back: Boolean = false,
    formVariant: PokemonFormVariant = PokemonFormVariant.DEFAULT,
  ): List<LinkedAssetCatalogEntry> {
    val clamped = dexNumber.coerceIn(1, 1025)
    return PokemonSpriteEra.entries.map { era ->
      buildOfficialSpeciesEntry(
        dexNumber = clamped,
        speciesName = speciesName,
        era = era,
        shiny = shiny && era.supportsShiny,
        back = back && era.supportsBack,
        formVariant = formVariant,
      )
    }
  }

  // ===============================================================================================
  // THE SPRITERS RESOURCE — OFFICIAL POKÉMON SPRITE SHEETS INDEX
  // ===============================================================================================

  val spritersResourceOfficialCatalog: List<LinkedAssetCatalogEntry> = listOf(
    LinkedAssetCatalogEntry(
      id = "tsr_off_gb_rby_battle",
      dexNumber = 25,
      displayName = "Pokémon Red / Blue / Yellow — Battle Sprites",
      subtitle = "Game Boy DMG/SGB • 56×56 Front/Back Battle Sheet • The Spriters Resource",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(25, PokemonSpriteEra.GEN1_YELLOW),
      fallbackImageUrl = resolveOfficialSpriteUrl(25, PokemonSpriteEra.GEN1_RBY),
      sourcePageUrl = "https://www.spriters-resource.com/game_boy_gbc/pokemonredblue/",
      eraTag = "GB / SGB",
      variantTag = "56×56 Sheet",
      categoryTag = "Battle",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 56, gridH = 56, offsetX = 0, offsetY = 0, paddingX = 2, paddingY = 2),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_gbc_crystal_animated",
      dexNumber = 249,
      displayName = "Pokémon Gold / Silver / Crystal — Animated Battle & Overworld",
      subtitle = "Game Boy Color • 56×56 Battle + 16×16 Overworld Sheets",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(249, PokemonSpriteEra.GEN2_CRYSTAL),
      fallbackImageUrl = resolveOfficialSpriteUrl(249, PokemonSpriteEra.GEN2_GOLD),
      sourcePageUrl = "https://www.spriters-resource.com/game_boy_gbc/pokemoncrystal/",
      eraTag = "GBC",
      variantTag = "16×16 / 56×56",
      categoryTag = "Overworld",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 16, gridH = 16, offsetX = 0, offsetY = 0, paddingX = 1, paddingY = 1),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_gba_emerald_pokemon",
      dexNumber = 384,
      displayName = "Pokémon Ruby / Sapphire / Emerald — 64×64 Battle Sprites",
      subtitle = "Game Boy Advance • 2-Frame Emerald Battle Sheet + Shiny Palettes",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(384, PokemonSpriteEra.GEN3_EMERALD),
      fallbackImageUrl = resolveOfficialSpriteUrl(384, PokemonSpriteEra.GEN5_BW),
      sourcePageUrl = "https://www.spriters-resource.com/game_boy_advance/pokemonemerald/",
      eraTag = "GBA",
      variantTag = "64×64 Sheet",
      categoryTag = "Battle",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64, offsetX = 0, offsetY = 0, paddingX = 2, paddingY = 2),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_gba_frlg_trainers_tiles",
      dexNumber = 6,
      displayName = "Pokémon FireRed / LeafGreen — Trainers, Overworld & Tilesets",
      subtitle = "Game Boy Advance • 16×16 Kanto Tilesets + 16×32 Overworld NPCs + Trainer Cards",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(6, PokemonSpriteEra.GEN3_FRLG),
      fallbackImageUrl = resolveOfficialSpriteUrl(6, PokemonSpriteEra.GEN5_BW),
      sourcePageUrl = "https://www.spriters-resource.com/game_boy_advance/pokemonfireredleafgreen/",
      eraTag = "GBA",
      variantTag = "16×16 / 16×32",
      categoryTag = "Tilesets",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 16, gridH = 16, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_nds_platinum_trainers",
      dexNumber = 445,
      displayName = "Pokémon Diamond / Pearl / Platinum — Battle & Trainer Sprites",
      subtitle = "Nintendo DS • 80×80 Battle Sprites + Champion/Gym Leader Trainer Sheets",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(445, PokemonSpriteEra.GEN4_PLATINUM),
      fallbackImageUrl = resolveOfficialSpriteUrl(445, PokemonSpriteEra.GEN5_BW),
      sourcePageUrl = "https://www.spriters-resource.com/ds_dsi/pokemonplatinum/",
      eraTag = "NDS",
      variantTag = "80×80 Sheet",
      categoryTag = "Trainers",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 80, gridH = 80, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_nds_hgss_overworld",
      dexNumber = 133,
      displayName = "Pokémon HeartGold / SoulSilver — 493 Follower Overworld Sheet",
      subtitle = "Nintendo DS • 32×32 4-Direction Walking Follower Sprites (All #001–#493)",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(133, PokemonSpriteEra.GEN4_HGSS),
      fallbackImageUrl = resolveOfficialSpriteUrl(133, PokemonSpriteEra.GEN5_BW),
      sourcePageUrl = "https://www.spriters-resource.com/ds_dsi/pokemonheartgoldsoulsilver/",
      eraTag = "NDS",
      variantTag = "32×32 Follower",
      categoryTag = "Overworld",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 32, gridH = 32, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_nds_bw2_animated",
      dexNumber = 643,
      displayName = "Pokémon Black / White / B2W2 — 96×96 Skeletal Battle & UI",
      subtitle = "Nintendo DS/DSi • 96×96 Front/Back Sprites, Trainer VS Mugs, Battle HUD & Items",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(643, PokemonSpriteEra.GEN5_BW),
      fallbackImageUrl = resolveOfficialSpriteUrl(643, PokemonSpriteEra.HOME_3D),
      sourcePageUrl = "https://www.spriters-resource.com/ds_dsi/pokemonblackwhite2/",
      eraTag = "NDS / DSi",
      variantTag = "96×96 Sheet",
      categoryTag = "UI",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 96, gridH = 96, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_spinoff_pmd_sky",
      dexNumber = 448,
      displayName = "Pokémon Mystery Dungeon: Explorers of Sky — Portraits & Sprites",
      subtitle = "NDS Spin-Off • 40×40 Emotion Portraits + 24×24 8-Direction Dungeon Sprites",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(448, PokemonSpriteEra.GEN4_PLATINUM),
      fallbackImageUrl = resolveOfficialSpriteUrl(448, PokemonSpriteEra.GEN5_BW),
      sourcePageUrl = "https://www.spriters-resource.com/ds_dsi/pokemonmysterydungeonexplorersofsky/",
      eraTag = "Spin-Off NDS",
      variantTag = "24×24 / 40×40",
      categoryTag = "Overworld",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 24, gridH = 24, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_spinoff_ranger_conquest",
      dexNumber = 282,
      displayName = "Pokémon Ranger & Pokémon Conquest — Sprites, Items & Icons",
      subtitle = "NDS Spin-Offs • Capture Styler Effects, Warlord Portraits & 32×32 Tactical Units",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(282, PokemonSpriteEra.GEN5_BW),
      fallbackImageUrl = resolveOfficialSpriteUrl(282, PokemonSpriteEra.HOME_3D),
      sourcePageUrl = "https://www.spriters-resource.com/ds_dsi/pokemonconquest/",
      eraTag = "Spin-Off NDS",
      variantTag = "32×32 Sheet",
      categoryTag = "Items",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 32, gridH = 32, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_off_switch_box_icons",
      dexNumber = 1007,
      displayName = "Pokémon 3DS / Switch — Menu Box Icons, Poké Balls & Tera Badges",
      subtitle = "3DS / Switch • 40×30 & 64×64 Menu Icons, Ribbons, Items & UI Elements",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(1007, PokemonSpriteEra.OFFICIAL_ARTWORK),
      fallbackImageUrl = resolveOfficialSpriteUrl(1007, PokemonSpriteEra.HOME_3D),
      sourcePageUrl = "https://www.spriters-resource.com/nintendo_switch/pokemonscarletviolet/",
      eraTag = "3DS / Switch",
      variantTag = "64×64 Icons",
      categoryTag = "Items",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64, offsetX = 0, offsetY = 0),
    ),
  )

  // ===============================================================================================
  // THE SPRITERS RESOURCE — CUSTOM / FAN-MADE POKÉMON SHEETS INDEX
  // ===============================================================================================

  val spritersResourceCustomCatalog: List<LinkedAssetCatalogEntry> = listOf(
    LinkedAssetCatalogEntry(
      id = "tsr_cust_gen6_9_gba_demake",
      dexNumber = 658,
      displayName = "Gen VI–IX GBA 64×64 Demake Sprites (Kalos → Paldea)",
      subtitle = "Custom / Fan-Made • 64×64 GBA Emerald-Style Backports + Shiny Palettes",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(658, PokemonSpriteEra.GEN6_8_SHOWDOWN),
      fallbackImageUrl = resolveOfficialSpriteUrl(658, PokemonSpriteEra.HOME_3D),
      sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom GBA Demake",
      variantTag = "64×64 Demake",
      categoryTag = "Demakes",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_cust_gen6_9_gbc_demake",
      dexNumber = 778,
      displayName = "Gen VI–IX GBC 4-Color Crystal Demake Pack",
      subtitle = "Custom / Fan-Made • Authentic 4-Shade GBC 56×56 Battle Sprites & 16×16 Icons",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(778, PokemonSpriteEra.GEN6_8_SHOWDOWN),
      fallbackImageUrl = resolveOfficialSpriteUrl(778, PokemonSpriteEra.HOME_3D),
      sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom GBC Demake",
      variantTag = "56×56 4-Color",
      categoryTag = "Demakes",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 56, gridH = 56, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_cust_gen6_9_ds_bw_demake",
      dexNumber = 887,
      displayName = "Gen VI–IX Nintendo DS B2W2 96×96 Animated Demake Sheet",
      subtitle = "Custom / Fan-Made • Smogon/DS 96×96 Front & Back Pixel Sprites",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(887, PokemonSpriteEra.GEN6_8_SHOWDOWN),
      fallbackImageUrl = resolveOfficialSpriteUrl(887, PokemonSpriteEra.HOME_3D),
      sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom DS Demake",
      variantTag = "96×96 DS Sheet",
      categoryTag = "Demakes",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 96, gridH = 96, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_cust_megas_fusions",
      dexNumber = 6,
      displayName = "Custom Mega Evolutions, Primal & Infinite Fusion Sprites",
      subtitle = "Custom / Fan-Made • Mega Charizard X/Y, Shadow Forms & Dual-Species Fusions",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(6, PokemonSpriteEra.GEN5_BW, formVariant = PokemonFormVariant.MEGA_X),
      fallbackImageUrl = resolveOfficialSpriteUrl(6, PokemonSpriteEra.HOME_3D, formVariant = PokemonFormVariant.MEGA_X),
      sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom Megas/Fusions",
      variantTag = "96×96 Custom",
      categoryTag = "Fusions",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 96, gridH = 96, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_cust_fakemon_paradox",
      dexNumber = 1008,
      displayName = "Fakemon, Fan Paradox & Regional Variant Sprite Pack",
      subtitle = "Custom / Fan-Made • Original Convergent Forms, Future/Ancient Paradoxes",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(1008, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(1008, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom Fakemon",
      variantTag = "64×64 Sheet",
      categoryTag = "Fakemon",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 64, gridH = 64, offsetX = 0, offsetY = 0),
    ),
    LinkedAssetCatalogEntry(
      id = "tsr_cust_trainers_tilesets",
      dexNumber = 25,
      displayName = "Custom Protagonist Trainers & HD-2D Fan Tilesets",
      subtitle = "Custom / Fan-Made • 16×16 / 32×32 Custom Regions, Gym Badges & Trainer Mugshots",
      assetType = LinkedAssetType.SPRITE_SHEET,
      source = LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(25, PokemonSpriteEra.GEN4_HGSS),
      fallbackImageUrl = resolveOfficialSpriteUrl(25, PokemonSpriteEra.GEN5_BW),
      sourcePageUrl = "https://www.spriters-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom Trainers/Tiles",
      variantTag = "16×16 / 32×32",
      categoryTag = "Trainers",
      isPixelArt = true,
      defaultSliceConfig = SpriteSheetSliceConfig(gridW = 32, gridH = 32, offsetX = 0, offsetY = 0),
    ),
  )

  // ===============================================================================================
  // THE MODELS RESOURCE — OFFICIAL & CUSTOM POKÉMON 3D MODELS INDEX
  // ===============================================================================================

  val modelsResourceCatalog: List<LinkedAssetCatalogEntry> = listOf(
    LinkedAssetCatalogEntry(
      id = "tmr_off_n64_stadium_1_2",
      dexNumber = 150,
      displayName = "Pokémon Stadium / Stadium 2 — Low-Poly N64 3D Models",
      subtitle = "Nintendo 64 • Classic Gouraud-Shaded Models (#001–#251) • The Models Resource",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(150, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(150, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/nintendo_64/pokemonstadium2/",
      eraTag = "N64 Stadium",
      variantTag = "N64 Low-Poly 3D",
      categoryTag = "N64",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_off_gc_colosseum_xd",
      dexNumber = 249,
      displayName = "Pokémon Colosseum / XD: Gale of Darkness — GameCube TEV 3D",
      subtitle = "GameCube • Orre Region 3D Rigs + Shadow Aura Shaders (#001–#386)",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(249, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(249, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/gamecube/pokemonxd/",
      eraTag = "GameCube Orre",
      variantTag = "GC TEV 3D",
      categoryTag = "GameCube",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_off_wii_battle_rev",
      dexNumber = 445,
      displayName = "Pokémon Battle Revolution — Wii Specular 3D Models",
      subtitle = "Nintendo Wii • Pokétopia Stadium Meshes (#001–#493) + Weather Shaders",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(445, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(445, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/wii/pokemonbattlerevolution/",
      eraTag = "Wii PBR",
      variantTag = "Wii 3D Mesh",
      categoryTag = "Wii",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_off_wiiu_pokken",
      dexNumber = 448,
      displayName = "Pokkén Tournament DX — High-Detail Arcade Fighter 3D",
      subtitle = "Wii U / Switch • Normal-Mapped Fur/Scale Fighter Rigs & Ferrum Arenas",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(448, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(448, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/nintendo_switch/pokkentournamentdx/",
      eraTag = "Pokkén Arcade",
      variantTag = "HD Fighter 3D",
      categoryTag = "Spin-Off 3D",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_off_3ds_xy_sm",
      dexNumber = 658,
      displayName = "Pokémon X/Y, OR/AS & Sun/Moon — 3DS PICA200 Cel-Outline 3D",
      subtitle = "Nintendo 3DS • Iconic Toon-Ink Outlined Creatures (#001–#807 + Megas)",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(658, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(658, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/3ds/pokemonxy/",
      eraTag = "3DS PICA200",
      variantTag = "Toon-Ink 3D",
      categoryTag = "3DS",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_off_switch_swsh_pla_sv",
      dexNumber = 1007,
      displayName = "Pokémon SwSh / Legends: Arceus / Scarlet & Violet — Switch PBR 3D",
      subtitle = "Nintendo Switch • Metallic/Scale PBR Textures, Tera Crystals & Hisui Rigs",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(1007, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(1007, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/nintendo_switch/pokemonscarletviolet/",
      eraTag = "Switch PBR",
      variantTag = "Switch 3D PBR",
      categoryTag = "Switch",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_off_home_master_3d",
      dexNumber = 384,
      displayName = "Pokémon HOME — Complete #0001–#1025 Master 3D Renders",
      subtitle = "Mobile / Switch • Unified Studio Lighting 3D Renders for All Species & Shiny Forms",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_OFFICIAL,
      imageUrlOrUri = resolveOfficialSpriteUrl(384, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(384, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/mobile/pokemonhome/",
      eraTag = "HOME 3D",
      variantTag = "All #0001–#1025",
      categoryTag = "HOME",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_cust_lowpoly_n64_ps1",
      dexNumber = 1008,
      displayName = "Custom Low-Poly N64 / PS1 Pokémon Demake 3D Models",
      subtitle = "Custom / Fan-Made • Gen III–IX Species Reimagined as 200-Tri N64/PS1 Meshes",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(1008, PokemonSpriteEra.HOME_3D),
      fallbackImageUrl = resolveOfficialSpriteUrl(1008, PokemonSpriteEra.OFFICIAL_ARTWORK),
      sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom Low-Poly",
      variantTag = "N64/PS1 Demake 3D",
      categoryTag = "Custom 3D",
      isPixelArt = false,
    ),
    LinkedAssetCatalogEntry(
      id = "tmr_cust_megas_fusions_3d",
      dexNumber = 94,
      displayName = "Custom Fan Mega, Armor & Fusion 3D Rigs",
      subtitle = "Custom / Fan-Made • Community Armored Mewtwo, Crystal Onix & Custom Megas",
      assetType = LinkedAssetType.MODEL_3D,
      source = LinkedAssetSource.MODELS_RESOURCE_CUSTOM,
      imageUrlOrUri = resolveOfficialSpriteUrl(94, PokemonSpriteEra.HOME_3D, formVariant = PokemonFormVariant.MEGA),
      fallbackImageUrl = resolveOfficialSpriteUrl(94, PokemonSpriteEra.OFFICIAL_ARTWORK, formVariant = PokemonFormVariant.MEGA),
      sourcePageUrl = "https://www.models-resource.com/custom_edited/pokemoncustoms/",
      eraTag = "Custom 3D Rigs",
      variantTag = "Custom Mega/Fusion",
      categoryTag = "Custom 3D",
      isPixelArt = false,
    ),
  )

  fun searchCatalog(
    entries: List<LinkedAssetCatalogEntry>,
    query: String,
    categoryFilter: String = "All",
  ): List<LinkedAssetCatalogEntry> {
    val q = query.trim().lowercase()
    return entries.filter { item ->
      val catMatch = categoryFilter == "All" ||
        item.categoryTag.equals(categoryFilter, ignoreCase = true) ||
        item.eraTag.contains(categoryFilter, ignoreCase = true)
      val qMatch = q.isEmpty() ||
        item.displayName.lowercase().contains(q) ||
        item.subtitle.lowercase().contains(q) ||
        item.eraTag.lowercase().contains(q) ||
        item.variantTag.lowercase().contains(q) ||
        item.dexNumber.toString() == q
      catMatch && qMatch
    }
  }
}

/**
 * Pure-Kotlin Sprite Sheet Slicer & lightweight `.obj` mesh summary inspector.
 * All coordinate math runs deterministically without Android framework dependencies so it is
 * directly unit-testable on the JVM, while Bitmap extraction produces software ARGB_8888 frames.
 */
object SpriteSheetSlicerEngine {

  /**
   * Computes the total number of columns and rows that fit inside a sheet of size
   * ([sheetWidth], [sheetHeight]) given [config].
   */
  fun computeGridDimensions(
    sheetWidth: Int,
    sheetHeight: Int,
    config: SpriteSheetSliceConfig,
  ): Pair<Int, Int> {
    val c = config.normalized()
    val availW = (sheetWidth - c.offsetX).coerceAtLeast(1)
    val availH = (sheetHeight - c.offsetY).coerceAtLeast(1)
    val strideX = (c.gridW + c.paddingX).coerceAtLeast(1)
    val strideY = (c.gridH + c.paddingY).coerceAtLeast(1)
    val cols = ((availW + c.paddingX) / strideX).coerceAtLeast(1)
    val rows = ((availH + c.paddingY) / strideY).coerceAtLeast(1)
    return cols to rows
  }

  /**
   * Deterministic pixel rectangle calculation for slicing a cell `(col, row)` from a sprite sheet.
   * Clamps column, row, and final rectangle bounds safely inside `[0, sheetWidth] x [0, sheetHeight]`.
   */
  fun computeSliceRect(
    sheetWidth: Int,
    sheetHeight: Int,
    config: SpriteSheetSliceConfig,
  ): SliceRectPx {
    val safeW = sheetWidth.coerceAtLeast(1)
    val safeH = sheetHeight.coerceAtLeast(1)
    val c = config.normalized()
    val (cols, rows) = computeGridDimensions(safeW, safeH, c)
    val clampedCol = c.col.coerceIn(0, cols - 1)
    val clampedRow = c.row.coerceIn(0, rows - 1)
    val strideX = c.gridW + c.paddingX
    val strideY = c.gridH + c.paddingY
    val rawLeft = (c.offsetX + clampedCol * strideX).coerceIn(0, safeW - 1)
    val rawTop = (c.offsetY + clampedRow * strideY).coerceIn(0, safeH - 1)
    val w = c.gridW.coerceAtMost(safeW - rawLeft).coerceAtLeast(1)
    val h = c.gridH.coerceAtMost(safeH - rawTop).coerceAtLeast(1)
    return SliceRectPx(
      left = rawLeft,
      top = rawTop,
      width = w,
      height = h,
      totalCols = cols,
      totalRows = rows,
      clampedCol = clampedCol,
      clampedRow = clampedRow,
    )
  }

  /**
   * Extracts a single cell as an independent software ARGB_8888 [Bitmap] using pixel-exact copying
   * so pixel art remains crisp with zero color-space premultiplication loss.
   */
  fun sliceCellBitmap(
    sheetBitmap: Bitmap,
    config: SpriteSheetSliceConfig,
  ): Bitmap {
    val rect = computeSliceRect(sheetBitmap.width, sheetBitmap.height, config)
    val readable = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
      sheetBitmap.config == Bitmap.Config.HARDWARE
    ) {
      sheetBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: sheetBitmap
    } else {
      sheetBitmap
    }
    val out = Bitmap.createBitmap(rect.width, rect.height, Bitmap.Config.ARGB_8888)
    val buffer = IntArray(rect.width * rect.height)
    readable.getPixels(buffer, 0, rect.width, rect.left, rect.top, rect.width, rect.height)
    out.setPixels(buffer, 0, rect.width, 0, 0, rect.width, rect.height)
    if (readable !== sheetBitmap) {
      readable.recycle()
    }
    return out
  }

  /**
   * Extracts up to [frameCount] consecutive cells starting at `(config.col, config.row)` advancing
   * left-to-right across rows so a multi-frame walk/idle animation strip can be imported directly
   * into the Sprite Editor.
   */
  fun sliceSequenceBitmaps(
    sheetBitmap: Bitmap,
    config: SpriteSheetSliceConfig,
    frameCount: Int = 4,
  ): List<Bitmap> {
    val safeCount = frameCount.coerceIn(1, 8)
    val (cols, rows) = computeGridDimensions(sheetBitmap.width, sheetBitmap.height, config)
    val totalCells = (cols * rows).coerceAtLeast(1)
    val startIndex = (config.row.coerceIn(0, rows - 1) * cols + config.col.coerceIn(0, cols - 1))
      .coerceIn(0, totalCells - 1)
    val result = mutableListOf<Bitmap>()
    for (i in 0 until safeCount) {
      val cellIdx = (startIndex + i).coerceAtMost(totalCells - 1)
      val r = cellIdx / cols
      val c = cellIdx % cols
      result += sliceCellBitmap(sheetBitmap, config.copy(col = c, row = r))
      if (cellIdx == totalCells - 1 && i < safeCount - 1) break
    }
    return result
  }

  /**
   * Builds a clean 4×2 procedural reference sprite sheet (128×64, 32×32 cells) for any species
   * so the Sprite Sheet Slicer remains 100% functional even completely offline!
   */
  fun buildOfflineProceduralSpriteSheet(dexNumber: Int): Bitmap {
    val cellSize = 32
    val cols = 4
    val rows = 2
    val sheet = Bitmap.createBitmap(cols * cellSize, rows * cellSize, Bitmap.Config.ARGB_8888)
    val cellPixels = IntArray(cellSize * cellSize)
    val forms = listOf(
      CreatureVariantForm.STANDARD,
      CreatureVariantForm.REGIONAL,
      CreatureVariantForm.MEGA_RESONANCE,
      CreatureVariantForm.PARADOX_ECHO,
    )
    for (row in 0 until rows) {
      for (col in 0 until cols) {
        val frameBmp = ProceduralCreatureRigEngine.renderSpriteBitmap32(
          dexNumber = dexNumber.coerceIn(1, 1025),
          form = forms[col % forms.size],
          frameIndex = row and 1,
          scale = 1,
        )
        val copyW = frameBmp.width.coerceAtMost(cellSize)
        val copyH = frameBmp.height.coerceAtMost(cellSize)
        frameBmp.getPixels(cellPixels, 0, cellSize, 0, 0, copyW, copyH)
        sheet.setPixels(cellPixels, 0, cellSize, col * cellSize, row * cellSize, copyW, copyH)
      }
    }
    return sheet
  }

  /**
   * Pure-Kotlin lightweight Wavefront `.obj` summary parser for SAF-imported 3D model references.
   */
  fun summarizeObjMeshText(rawObjText: String): ObjMeshSummary {
    var vertices = 0
    var texCoords = 0
    var normals = 0
    var faces = 0
    val objects = linkedSetOf<String>()
    rawObjText.lineSequence().forEach { rawLine ->
      val line = rawLine.trim()
      when {
        line.startsWith("v ") -> vertices++
        line.startsWith("vt ") -> texCoords++
        line.startsWith("vn ") -> normals++
        line.startsWith("f ") -> faces++
        line.startsWith("o ") -> {
          val name = line.removePrefix("o ").trim()
          if (name.isNotEmpty()) objects += name
        }
        line.startsWith("g ") -> {
          val name = line.removePrefix("g ").trim()
          if (name.isNotEmpty()) objects += name
        }
      }
    }
    return ObjMeshSummary(
      vertexCount = vertices,
      texCoordCount = texCoords,
      normalCount = normals,
      faceCount = faces,
      objectNames = objects.toList(),
    )
  }
}

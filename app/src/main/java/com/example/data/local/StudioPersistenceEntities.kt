package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.data.model.CustomDexEntry
import com.example.data.model.CustomStudioAsset
import com.example.data.model.FanGameProject
import com.example.engine.BattleGimmickMode
import com.example.engine.TrainerAiTactic
import com.example.engine.TrainerAppearanceConfig
import com.example.engine.TrainerCharacterSpec
import com.example.engine.TrainerHeadgear
import com.example.engine.TrainerOutfitStyle
import com.example.engine.TrainerRoleCategory
import com.example.engine.WeatherCondition
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "fan_game_projects")
data class FanGameProjectEntity(
  @PrimaryKey val id: String,
  val title: String,
  val regionName: String,
  val synopsis: String,
  val consoleMatrixPreset: String,
  val activeChipsCsv: String,
  val pixel3dBlendRatio: Long,
  val dexCount: Long,
  val mapCount: Long,
  val versionTag: String,
  val createdAtMs: Long,
  val updatedAtMs: Long,
) {
  fun toDomain(): FanGameProject = FanGameProject(
    id = id,
    title = title,
    regionName = regionName,
    synopsis = synopsis,
    consoleMatrixPreset = consoleMatrixPreset,
    activeChipsCsv = activeChipsCsv,
    pixel3dBlendRatio = pixel3dBlendRatio,
    dexCount = dexCount,
    mapCount = mapCount,
    versionTag = versionTag,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
  )

  companion object {
    fun fromDomain(project: FanGameProject): FanGameProjectEntity = FanGameProjectEntity(
      id = project.id,
      title = project.title,
      regionName = project.regionName,
      synopsis = project.synopsis,
      consoleMatrixPreset = project.consoleMatrixPreset,
      activeChipsCsv = project.activeChipsCsv,
      pixel3dBlendRatio = project.pixel3dBlendRatio,
      dexCount = project.dexCount,
      mapCount = project.mapCount,
      versionTag = project.versionTag,
      createdAtMs = project.createdAtMs,
      updatedAtMs = project.updatedAtMs,
    )
  }
}

@Entity(tableName = "custom_dex_entries")
data class CustomDexRoomEntity(
  @PrimaryKey val id: String,
  val projectId: String,
  val dexNumber: Long,
  val name: String,
  val category: String,
  val primaryType: String,
  val secondaryType: String,
  val abilityName: String,
  val signatureMove: String,
  val loreDescription: String,
  val baseHp: Long,
  val baseAttack: Long,
  val baseDefense: Long,
  val baseSpAtk: Long,
  val baseSpDef: Long,
  val baseSpeed: Long,
  val baseSpriteId: Long,
  val fusionStylePreset: String,
  val enhancementChip: String,
  val primaryHex: String,
  val secondaryHex: String,
  val createdAtMs: Long,
  val updatedAtMs: Long,
) {
  fun toDomain(): CustomDexEntry = CustomDexEntry(
    id = id,
    projectId = projectId,
    dexNumber = dexNumber,
    name = name,
    category = category,
    primaryType = primaryType,
    secondaryType = secondaryType,
    abilityName = abilityName,
    signatureMove = signatureMove,
    loreDescription = loreDescription,
    baseHp = baseHp,
    baseAttack = baseAttack,
    baseDefense = baseDefense,
    baseSpAtk = baseSpAtk,
    baseSpDef = baseSpDef,
    baseSpeed = baseSpeed,
    baseSpriteId = baseSpriteId,
    fusionStylePreset = fusionStylePreset,
    enhancementChip = enhancementChip,
    primaryHex = primaryHex,
    secondaryHex = secondaryHex,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
  )

  companion object {
    fun fromDomain(entry: CustomDexEntry): CustomDexRoomEntity = CustomDexRoomEntity(
      id = entry.id,
      projectId = entry.projectId,
      dexNumber = entry.dexNumber,
      name = entry.name,
      category = entry.category,
      primaryType = entry.primaryType,
      secondaryType = entry.secondaryType,
      abilityName = entry.abilityName,
      signatureMove = entry.signatureMove,
      loreDescription = entry.loreDescription,
      baseHp = entry.baseHp,
      baseAttack = entry.baseAttack,
      baseDefense = entry.baseDefense,
      baseSpAtk = entry.baseSpAtk,
      baseSpDef = entry.baseSpDef,
      baseSpeed = entry.baseSpeed,
      baseSpriteId = entry.baseSpriteId,
      fusionStylePreset = entry.fusionStylePreset,
      enhancementChip = entry.enhancementChip,
      primaryHex = entry.primaryHex,
      secondaryHex = entry.secondaryHex,
      createdAtMs = entry.createdAtMs,
      updatedAtMs = entry.updatedAtMs,
    )
  }
}

@Entity(tableName = "custom_studio_assets")
data class CustomAssetRoomEntity(
  @PrimaryKey val id: String,
  val projectId: String,
  val name: String,
  val category: String,
  val consoleLineage: String,
  val chipAddon: String,
  val spriteSeedId: Long,
  val shaderFormula: String,
  val createdAtMs: Long,
  val updatedAtMs: Long,
) {
  fun toDomain(): CustomStudioAsset = CustomStudioAsset(
    id = id,
    projectId = projectId,
    name = name,
    category = category,
    consoleLineage = consoleLineage,
    chipAddon = chipAddon,
    spriteSeedId = spriteSeedId,
    shaderFormula = shaderFormula,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
  )

  companion object {
    fun fromDomain(asset: CustomStudioAsset): CustomAssetRoomEntity = CustomAssetRoomEntity(
      id = asset.id,
      projectId = asset.projectId,
      name = asset.name,
      category = asset.category,
      consoleLineage = asset.consoleLineage,
      chipAddon = asset.chipAddon,
      spriteSeedId = asset.spriteSeedId,
      shaderFormula = asset.shaderFormula,
      createdAtMs = asset.createdAtMs,
      updatedAtMs = asset.updatedAtMs,
    )
  }
}

@Entity(tableName = "hardware_profiles")
data class HardwareProfileEntity(
  @PrimaryKey val id: String,
  val name: String,
  val manufacturer: String,
  val year: Int,
  val generation: String,
  val category: String,
  val gpuChip: String,
  val audioChip: String,
  val videoModes: String,
  val primaryDomain: String,
  val honoredSignature: String,
  val brokenLimitation: String,
  val graphicsJson: String,
  val audioJson: String,
)

@Entity(tableName = "saved_sprites")
data class SavedSpriteEntity(
  @PrimaryKey val id: String,
  val projectId: String = "",
  val name: String,
  val spriteSeedId: Int,
  val paletteJson: String,
  val framesRleJson: String,
  val frameCount: Int,
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_maps")
data class SavedMapEntity(
  @PrimaryKey val mapKey: String, // "$projectId:$regionId"
  val projectId: String,
  val regionId: String,
  val regionName: String,
  val gridSize: Int = 16,
  val tilesCsv: String,
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "studio_items")
data class StudioItemEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String, // POKE_BALL, MEDICINE, HOLD_ITEM, EVOLUTION, BERRY, TM, GIMMICK_CATALYST, KEY_ITEM
  val description: String,
  val effectTag: String,
  val effectPower: Float = 1.0f,
  val quantity: Int = 1,
  val accentHex: String = "#00F5D4",
  val regionOrigin: String = "All Regions",
)

@Entity(tableName = "atlas_progress")
data class AtlasProgressEntity(
  @PrimaryKey val dexNumber: Int,
  val seen: Boolean = false,
  val battled: Boolean = false,
  val captured: Boolean = false,
  val hardwareHarmonized: Boolean = false,
  val harmonizedHardwareId: String = "",
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "campaign_state")
data class CampaignStateEntity(
  @PrimaryKey val projectId: String,
  val activeRegionId: String = "kanto",
  val playerX: Int = 3,
  val playerY: Int = 13,
  val partyDexIdsCsv: String = "25,6,94,448,658,384",
  val heldItemsMapCsv: String = "25:life_orb,6:choice_specs,94:focus_sash,448:choice_band,658:choice_scarf,384:leftovers",
  val completedRegionIdsCsv: String = "",
  val harmonicShardsCsv: String = "",
  val activeHardwareIdsCsv: String = "",
  val disciplineModeToken: String = "SHOVEL_KNIGHT_CURATED",
  val extraPrettyMask: Int = 0,
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
  val partyLevelsCsv: String = "25:50,6:50,94:50,448:50,658:50,384:50",
  val taughtMovesCsv: String = "",
)

@Entity(tableName = "custom_trainers")
data class CustomTrainerEntity(
  @PrimaryKey val id: String,
  val projectId: String = "",
  val name: String,
  val title: String,
  val roleCategory: String = TrainerRoleCategory.PROTAGONIST.name,
  val regionId: String = "kanto",
  val skinHex: String = "#F6C8A5",
  val hairHex: String = "#1E293B",
  val outfitPrimaryHex: String = "#EF4444",
  val outfitSecondaryHex: String = "#F8FAFC",
  val accentHex: String = "#06B6D4",
  val headgearToken: String = TrainerHeadgear.CAP.name,
  val outfitStyleToken: String = TrainerOutfitStyle.ADVENTURER_JACKET.name,
  val hairStyleIndex: Int = 0,
  val companionPoseIndex: Int = 0,
  val teamDexIdsCsv: String = "25,6,94,448,658,384",
  val introQuote: String = "Our Prism Resonance is ready!",
  val defeatQuote: String = "What an unforgettable match!",
  val isPlayerAvatar: Boolean = false,
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
) {
  fun toTrainerSpec(): TrainerCharacterSpec {
    val team = teamDexIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(25, 6, 94) }
    val role = TrainerRoleCategory.entries.firstOrNull { it.name == roleCategory } ?: TrainerRoleCategory.PROTAGONIST
    val headgear = TrainerHeadgear.entries.firstOrNull { it.name == headgearToken } ?: TrainerHeadgear.CAP
    val outfit = TrainerOutfitStyle.entries.firstOrNull { it.name == outfitStyleToken } ?: TrainerOutfitStyle.ADVENTURER_JACKET
    return TrainerCharacterSpec(
      id = id,
      name = name,
      title = title,
      roleCategory = role,
      regionId = regionId,
      sourceInspiration = if (isPlayerAvatar) "Custom Protagonist" else "Custom Studio Trainer",
      teamDexIds = team,
      aiTactic = TrainerAiTactic.STATUS_TACTICIAN,
      preferredGimmick = BattleGimmickMode.TERASTALLIZATION,
      preferredWeather = WeatherCondition.CLEAR,
      introQuote = introQuote,
      switchQuote = "$name: Switching partners to keep control!",
      defeatQuote = defeatQuote,
      dialogueLines = listOf(introQuote),
      appearance = TrainerAppearanceConfig(
        skinHex = skinHex,
        hairHex = hairHex,
        outfitPrimaryHex = outfitPrimaryHex,
        outfitSecondaryHex = outfitSecondaryHex,
        accentHex = accentHex,
        headgear = headgear,
        outfitStyle = outfit,
        hairStyleIndex = hairStyleIndex,
        companionPoseIndex = companionPoseIndex,
      ),
    )
  }

  companion object {
    fun fromTrainerSpec(
      spec: TrainerCharacterSpec,
      projectId: String,
      isPlayerAvatar: Boolean = false,
    ): CustomTrainerEntity = CustomTrainerEntity(
      id = spec.id,
      projectId = projectId,
      name = spec.name,
      title = spec.title,
      roleCategory = spec.roleCategory.name,
      regionId = spec.regionId,
      skinHex = spec.appearance.skinHex,
      hairHex = spec.appearance.hairHex,
      outfitPrimaryHex = spec.appearance.outfitPrimaryHex,
      outfitSecondaryHex = spec.appearance.outfitSecondaryHex,
      accentHex = spec.appearance.accentHex,
      headgearToken = spec.appearance.headgear.name,
      outfitStyleToken = spec.appearance.outfitStyle.name,
      hairStyleIndex = spec.appearance.hairStyleIndex,
      companionPoseIndex = spec.appearance.companionPoseIndex,
      teamDexIdsCsv = spec.teamDexIds.joinToString(","),
      introQuote = spec.introQuote,
      defeatQuote = spec.defeatQuote,
      isPlayerAvatar = isPlayerAvatar,
      updatedAtEpochMs = System.currentTimeMillis(),
    )
  }
}

@Entity(tableName = "side_mode_records")
data class SideModeRecordEntity(
  @PrimaryKey val projectId: String,
  val battleTowerBestStreak: Int = 0,
  val battleTowerCurrentStreak: Int = 0,
  val battlePoints: Int = 0,
  val contestRibbonsWon: Int = 0,
  val contestBestScore: Int = 0,
  val bestSnapScore: Int = 0,
  val bestSnapStarRating: Int = 0,
  val bestSnapCaption: String = "",
  val deepestRiftFloor: Int = 0,
  val riftGuardiansDefeated: Int = 0,
  val rangerCapturesCompleted: Int = 0,
  val campMealsServed: Int = 0,
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Dao
interface CustomTrainerDao {
  @Query("SELECT * FROM custom_trainers ORDER BY isPlayerAvatar DESC, updatedAtEpochMs DESC")
  fun observeAllCustomTrainers(): Flow<List<CustomTrainerEntity>>

  @Query("SELECT * FROM custom_trainers WHERE projectId = :projectId ORDER BY isPlayerAvatar DESC, updatedAtEpochMs DESC")
  suspend fun getTrainersForProjectSnapshot(projectId: String): List<CustomTrainerEntity>

  @Query("SELECT * FROM custom_trainers WHERE isPlayerAvatar = 1 ORDER BY updatedAtEpochMs DESC LIMIT 1")
  suspend fun getSavedProtagonist(): CustomTrainerEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomTrainer(trainer: CustomTrainerEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomTrainers(trainers: List<CustomTrainerEntity>)

  @Query("DELETE FROM custom_trainers WHERE id = :id")
  suspend fun deleteCustomTrainer(id: String)

  @Query("DELETE FROM custom_trainers WHERE projectId = :projectId")
  suspend fun deleteTrainersForProject(projectId: String)
}

@Dao
interface FanGameProjectDao {
  @Query("SELECT * FROM fan_game_projects ORDER BY updatedAtMs DESC")
  fun observeAllProjects(): Flow<List<FanGameProjectEntity>>

  @Query("SELECT * FROM fan_game_projects ORDER BY updatedAtMs DESC")
  suspend fun getAllProjectsSnapshot(): List<FanGameProjectEntity>

  @Query("SELECT * FROM fan_game_projects WHERE id = :projectId LIMIT 1")
  suspend fun getProjectById(projectId: String): FanGameProjectEntity?

  @Query("SELECT COUNT(*) FROM fan_game_projects")
  suspend fun countProjects(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProject(project: FanGameProjectEntity)

  @Query("DELETE FROM fan_game_projects WHERE id = :projectId")
  suspend fun deleteProjectById(projectId: String)
}

@Dao
interface CustomDexDao {
  @Query("SELECT * FROM custom_dex_entries WHERE projectId = :projectId ORDER BY dexNumber ASC")
  fun observeDexEntries(projectId: String): Flow<List<CustomDexRoomEntity>>

  @Query("SELECT * FROM custom_dex_entries WHERE projectId = :projectId ORDER BY dexNumber ASC")
  suspend fun getDexEntriesSnapshot(projectId: String): List<CustomDexRoomEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDexEntry(entry: CustomDexRoomEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDexEntries(entries: List<CustomDexRoomEntity>)

  @Query("DELETE FROM custom_dex_entries WHERE id = :entryId")
  suspend fun deleteDexEntry(entryId: String)

  @Query("DELETE FROM custom_dex_entries WHERE projectId = :projectId")
  suspend fun deleteDexEntriesForProject(projectId: String)
}

@Dao
interface CustomAssetDao {
  @Query("SELECT * FROM custom_studio_assets WHERE projectId = :projectId ORDER BY updatedAtMs DESC")
  fun observeAssets(projectId: String): Flow<List<CustomAssetRoomEntity>>

  @Query("SELECT * FROM custom_studio_assets WHERE projectId = :projectId ORDER BY updatedAtMs DESC")
  suspend fun getAssetsSnapshot(projectId: String): List<CustomAssetRoomEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAsset(asset: CustomAssetRoomEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAssets(assets: List<CustomAssetRoomEntity>)

  @Query("DELETE FROM custom_studio_assets WHERE id = :assetId")
  suspend fun deleteAsset(assetId: String)

  @Query("DELETE FROM custom_studio_assets WHERE projectId = :projectId")
  suspend fun deleteAssetsForProject(projectId: String)
}

@Dao
interface StudioPersistenceDao {
  // Hardware profiles
  @Query("SELECT * FROM hardware_profiles ORDER BY year ASC, name ASC")
  fun observeHardwareProfiles(): Flow<List<HardwareProfileEntity>>

  @Query("SELECT COUNT(*) FROM hardware_profiles")
  suspend fun countHardwareProfiles(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHardwareProfiles(items: List<HardwareProfileEntity>)

  // Saved sprites
  @Query("SELECT * FROM saved_sprites ORDER BY updatedAtEpochMs DESC")
  fun observeAllSavedSprites(): Flow<List<SavedSpriteEntity>>

  @Query("SELECT * FROM saved_sprites WHERE projectId = :projectId ORDER BY updatedAtEpochMs DESC")
  suspend fun getSavedSpritesForProjectSnapshot(projectId: String): List<SavedSpriteEntity>

  @Query("SELECT * FROM saved_sprites ORDER BY updatedAtEpochMs DESC")
  suspend fun getAllSavedSpritesSnapshot(): List<SavedSpriteEntity>

  @Query("SELECT * FROM saved_sprites WHERE id = :id LIMIT 1")
  suspend fun getSavedSpriteById(id: String): SavedSpriteEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedSprite(sprite: SavedSpriteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedSprites(sprites: List<SavedSpriteEntity>)

  @Query("DELETE FROM saved_sprites WHERE id = :id")
  suspend fun deleteSavedSprite(id: String)

  @Query("DELETE FROM saved_sprites WHERE projectId = :projectId")
  suspend fun deleteSavedSpritesForProject(projectId: String)

  // Saved maps
  @Query("SELECT * FROM saved_maps WHERE projectId = :projectId ORDER BY regionId ASC")
  fun observeMapsForProject(projectId: String): Flow<List<SavedMapEntity>>

  @Query("SELECT * FROM saved_maps WHERE projectId = :projectId ORDER BY regionId ASC")
  suspend fun getMapsForProjectSnapshot(projectId: String): List<SavedMapEntity>

  @Query("SELECT * FROM saved_maps WHERE mapKey = :mapKey LIMIT 1")
  suspend fun getSavedMap(mapKey: String): SavedMapEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedMap(map: SavedMapEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedMaps(maps: List<SavedMapEntity>)

  @Query("DELETE FROM saved_maps WHERE projectId = :projectId")
  suspend fun deleteMapsForProject(projectId: String)

  // Studio items
  @Query("SELECT * FROM studio_items ORDER BY category ASC, name ASC")
  fun observeAllItems(): Flow<List<StudioItemEntity>>

  @Query("SELECT COUNT(*) FROM studio_items")
  suspend fun countItems(): Int

  @Query("SELECT * FROM studio_items WHERE id = :id LIMIT 1")
  suspend fun getItemById(id: String): StudioItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertItems(items: List<StudioItemEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertItem(item: StudioItemEntity)

  // Atlas progress
  @Query("SELECT * FROM atlas_progress ORDER BY dexNumber ASC")
  fun observeAtlasProgress(): Flow<List<AtlasProgressEntity>>

  @Query("SELECT * FROM atlas_progress WHERE dexNumber = :dexNumber LIMIT 1")
  suspend fun getAtlasProgress(dexNumber: Int): AtlasProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAtlasProgress(entry: AtlasProgressEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAtlasProgressList(entries: List<AtlasProgressEntity>)

  // Campaign state
  @Query("SELECT * FROM campaign_state WHERE projectId = :projectId LIMIT 1")
  fun observeCampaignState(projectId: String): Flow<CampaignStateEntity?>

  @Query("SELECT * FROM campaign_state WHERE projectId = :projectId LIMIT 1")
  suspend fun getCampaignState(projectId: String): CampaignStateEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCampaignState(state: CampaignStateEntity)

  @Query("DELETE FROM campaign_state WHERE projectId = :projectId")
  suspend fun deleteCampaignState(projectId: String)

  // Side Modes Records (Room v6)
  @Query("SELECT * FROM side_mode_records WHERE projectId = :projectId LIMIT 1")
  fun observeSideModeRecord(projectId: String): Flow<SideModeRecordEntity?>

  @Query("SELECT * FROM side_mode_records WHERE projectId = :projectId LIMIT 1")
  suspend fun getSideModeRecord(projectId: String): SideModeRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSideModeRecord(record: SideModeRecordEntity)

  @Query("DELETE FROM side_mode_records WHERE projectId = :projectId")
  suspend fun deleteSideModeRecord(projectId: String)
}

/**
 * Room v7 entity storing linked official/custom Pokémon sprites, sprite sheets, 3D model references,
 * and SAF-imported user sheets along with optional sprite-sheet slicer metadata.
 */
@Entity(tableName = "linked_asset_references")
data class LinkedAssetReferenceEntity(
  @PrimaryKey val id: String,
  val projectId: String,
  val dexNumber: Int,
  val displayName: String,
  /** One of: SPRITE_2D, SPRITE_SHEET, MODEL_3D, ARTWORK */
  val assetType: String,
  /**
   * One of: POKEAPI_OFFICIAL, SPRITERS_RESOURCE_OFFICIAL, SPRITERS_RESOURCE_CUSTOM,
   * MODELS_RESOURCE_OFFICIAL, MODELS_RESOURCE_CUSTOM, USER_SAF
   */
  val source: String,
  val urlOrUri: String,
  val sourcePageUrl: String = "",
  val eraTag: String = "",
  val variantTag: String = "",
  val gridW: Int = 32,
  val gridH: Int = 32,
  val offsetX: Int = 0,
  val offsetY: Int = 0,
  val paddingX: Int = 0,
  val paddingY: Int = 0,
  val sliceCol: Int = 0,
  val sliceRow: Int = 0,
  val notes: String = "",
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Dao
interface LinkedAssetDao {
  @Query("SELECT * FROM linked_asset_references WHERE projectId = :projectId ORDER BY updatedAtEpochMs DESC")
  fun observeLinkedAssetsForProject(projectId: String): Flow<List<LinkedAssetReferenceEntity>>

  @Query("SELECT * FROM linked_asset_references ORDER BY updatedAtEpochMs DESC")
  fun observeAllLinkedAssets(): Flow<List<LinkedAssetReferenceEntity>>

  @Query("SELECT * FROM linked_asset_references WHERE projectId = :projectId ORDER BY updatedAtEpochMs DESC")
  suspend fun getLinkedAssetsForProjectSnapshot(projectId: String): List<LinkedAssetReferenceEntity>

  @Query("SELECT * FROM linked_asset_references WHERE id = :id LIMIT 1")
  suspend fun getLinkedAssetById(id: String): LinkedAssetReferenceEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLinkedAsset(asset: LinkedAssetReferenceEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLinkedAssets(assets: List<LinkedAssetReferenceEntity>)

  @Query("DELETE FROM linked_asset_references WHERE id = :id")
  suspend fun deleteLinkedAssetById(id: String)

  @Query("DELETE FROM linked_asset_references WHERE projectId = :projectId")
  suspend fun deleteLinkedAssetsForProject(projectId: String)
}

/**
 * Room v8 entity storing opt-in Add-On Pack definitions for non-Pokémon customs made in the
 * Pokémon art style (GBC/GBA/DS/3DS/Switch sprites, 3D models, tilesets, or user SAF packs).
 * Packs are strictly disabled by default on all projects until explicitly enabled per-project.
 */
@Entity(tableName = "studio_addon_packs")
data class StudioAddonPackEntity(
  @PrimaryKey val packId: String,
  val name: String,
  /** Visual style era: GBC, GBA, DS, 3DS, Switch, Multi-Era */
  val styleEra: String,
  /** One of: SPRITERS_STYLE_CUSTOMS, MODELS_STYLE_CUSTOMS, USER_SAF_PACK */
  val sourceCategory: String,
  val description: String,
  val assetCount: Int,
  val isBuiltInCatalog: Boolean,
  val rootTreeUri: String = "",
  val manifestJson: String = "[]",
  val accentHex: String = "#A855F7",
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Room v8 per-project opt-in activation table linking a FanGameProject to enabled Add-On Packs.
 * Absent rows or enabled=false mean the Add-On Pack is strictly isolated from that project.
 */
@Entity(
  tableName = "project_enabled_addons",
  primaryKeys = ["projectId", "packId"],
)
data class ProjectEnabledAddonEntity(
  val projectId: String,
  val packId: String,
  val enabled: Boolean = false,
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Dao
interface StudioAddonPackDao {
  @Query("SELECT * FROM studio_addon_packs ORDER BY isBuiltInCatalog ASC, updatedAtEpochMs DESC, name ASC")
  fun observeAllAddonPacks(): Flow<List<StudioAddonPackEntity>>

  @Query("SELECT * FROM studio_addon_packs ORDER BY isBuiltInCatalog ASC, updatedAtEpochMs DESC, name ASC")
  suspend fun getAllAddonPacksSnapshot(): List<StudioAddonPackEntity>

  @Query("SELECT * FROM studio_addon_packs WHERE packId = :packId LIMIT 1")
  suspend fun getAddonPackById(packId: String): StudioAddonPackEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAddonPack(pack: StudioAddonPackEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAddonPacks(packs: List<StudioAddonPackEntity>)

  @Query("DELETE FROM studio_addon_packs WHERE packId = :packId AND isBuiltInCatalog = 0")
  suspend fun deleteCustomAddonPack(packId: String)

  @Query("SELECT * FROM project_enabled_addons WHERE projectId = :projectId AND enabled = 1 ORDER BY packId ASC")
  fun observeEnabledAddonsForProject(projectId: String): Flow<List<ProjectEnabledAddonEntity>>

  @Query("SELECT * FROM project_enabled_addons WHERE projectId = :projectId AND enabled = 1 ORDER BY packId ASC")
  suspend fun getEnabledAddonsForProjectSnapshot(projectId: String): List<ProjectEnabledAddonEntity>

  @Query("SELECT * FROM project_enabled_addons WHERE projectId = :projectId")
  suspend fun getAllAddonBindingsForProjectSnapshot(projectId: String): List<ProjectEnabledAddonEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjectEnabledAddon(binding: ProjectEnabledAddonEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjectEnabledAddons(bindings: List<ProjectEnabledAddonEntity>)

  @Query("DELETE FROM project_enabled_addons WHERE projectId = :projectId")
  suspend fun deleteProjectEnabledAddons(projectId: String)

  @Query("DELETE FROM project_enabled_addons WHERE packId = :packId")
  suspend fun deleteBindingsForPack(packId: String)
}

/**
 * Room v9 entity storing custom/SAF-imported or linked audio track references for a project
 * (official links, fan remixes, local SAF .mp3/.ogg/.wav/.m4a files, or opt-in Add-On music tracks).
 */
@Entity(tableName = "linked_audio_tracks")
data class LinkedAudioTrackEntity(
  @PrimaryKey val trackId: String,
  val projectId: String = "",
  val title: String,
  /** Era tag: Gen I .. Gen IX, Spin-Off, Anime, Fan Remix, Local SAF, Add-On Music */
  val eraTag: String,
  /** Context category token (e.g. TITLE, TOWN_LAB, ROUTE_OVERWORLD, WILD_BATTLE, CHAMPION) */
  val contextTag: String,
  /** Source category token: OFFICIAL_MAINLINE, OFFICIAL_SPINOFF, FAN_REMIX, USER_SAF_AUDIO, ADDON_MUSIC_PACK */
  val sourceCategory: String,
  val streamUrlOrUri: String = "",
  val sourcePageUrl: String = "",
  val fallbackDspThemeId: String = "prism_title",
  /** Non-blank ONLY when belonging to an opt-in Non-Pokémon Music Add-On Pack. */
  val addonPackId: String = "",
  val bpm: Int = 128,
  val accentHex: String = "#00F5D4",
  val notes: String = "",
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Room v9 entity persisting per-project audio track assignments to any of the 22 regions
 * (`region:<regionId>`) or 6 battle contexts (`battle:wild`, `battle:trainer`, `battle:rival`,
 * `battle:gym`, `battle:villain`, `battle:champion`).
 */
@Entity(
  tableName = "project_audio_assignments",
  primaryKeys = ["projectId", "slotKey"],
)
data class ProjectAudioAssignmentEntity(
  val projectId: String,
  val slotKey: String,
  val trackId: String,
  val trackTitle: String,
  /** Either LINKED_OFFICIAL_CUSTOM or DSP_OMNI_HARDWARE */
  val preferredEngineMode: String = "LINKED_OFFICIAL_CUSTOM",
  val fallbackDspThemeId: String = "prism_title",
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Dao
interface LinkedAudioDao {
  @Query("SELECT * FROM linked_audio_tracks ORDER BY updatedAtEpochMs DESC, title ASC")
  fun observeAllCustomAudioTracks(): Flow<List<LinkedAudioTrackEntity>>

  @Query("SELECT * FROM linked_audio_tracks WHERE projectId = :projectId OR projectId = '' ORDER BY updatedAtEpochMs DESC, title ASC")
  suspend fun getCustomAudioTracksForProjectSnapshot(projectId: String): List<LinkedAudioTrackEntity>

  @Query("SELECT * FROM linked_audio_tracks WHERE trackId = :trackId LIMIT 1")
  suspend fun getAudioTrackById(trackId: String): LinkedAudioTrackEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAudioTrack(track: LinkedAudioTrackEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAudioTracks(tracks: List<LinkedAudioTrackEntity>)

  @Query("DELETE FROM linked_audio_tracks WHERE trackId = :trackId")
  suspend fun deleteAudioTrackById(trackId: String)

  @Query("DELETE FROM linked_audio_tracks WHERE projectId = :projectId")
  suspend fun deleteAudioTracksForProject(projectId: String)

  @Query("SELECT * FROM project_audio_assignments WHERE projectId = :projectId ORDER BY slotKey ASC")
  fun observeAssignmentsForProject(projectId: String): Flow<List<ProjectAudioAssignmentEntity>>

  @Query("SELECT * FROM project_audio_assignments WHERE projectId = :projectId ORDER BY slotKey ASC")
  suspend fun getAssignmentsForProjectSnapshot(projectId: String): List<ProjectAudioAssignmentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAssignment(assignment: ProjectAudioAssignmentEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAssignments(assignments: List<ProjectAudioAssignmentEntity>)

  @Query("DELETE FROM project_audio_assignments WHERE projectId = :projectId AND slotKey = :slotKey")
  suspend fun deleteAssignment(projectId: String, slotKey: String)

  @Query("DELETE FROM project_audio_assignments WHERE projectId = :projectId")
  suspend fun deleteAssignmentsForProject(projectId: String)
}




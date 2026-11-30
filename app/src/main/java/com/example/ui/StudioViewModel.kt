package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AtlasProgressEntity
import com.example.data.local.AtlasSpeciesIndexItem
import com.example.data.local.CampaignStateEntity
import com.example.data.local.CustomTrainerDao
import com.example.data.local.CustomTrainerEntity
import com.example.data.local.EncyclopediaEntryEntity
import com.example.data.local.EncyclopediaSeedCatalog
import com.example.data.local.EncyclopediaSourceStatusEntity
import com.example.data.local.FranchiseEncyclopediaAndResourceRepository
import com.example.data.local.LinkedAssetDao
import com.example.data.local.LinkedAssetReferenceEntity
import com.example.data.local.LinkedAudioDao
import com.example.data.local.LinkedAudioTrackEntity
import com.example.data.local.NationalAtlasIndex
import com.example.data.local.NativeFranchiseCatalogRepository
import com.example.data.local.NativePokemonEntity
import com.example.data.local.ProjectAudioAssignmentEntity
import com.example.data.local.ProjectEnabledAddonEntity
import com.example.data.local.ResourceCategory
import com.example.data.local.SavedMapEntity
import com.example.data.local.SavedSpriteEntity
import com.example.data.local.SideModeRecordEntity
import com.example.data.local.StudioAddonPackDao
import com.example.data.local.StudioAddonPackEntity
import com.example.data.local.StudioItemCatalog
import com.example.data.local.StudioItemEntity
import com.example.data.local.StudioPersistenceDao
import com.example.data.local.StudioResourceEntity
import com.example.data.remote.StudioImageLoaderProvider
import com.example.data.model.AssetCategory
import com.example.data.model.CharacterMixMode
import com.example.data.model.ConsoleFusionConfig
import com.example.data.model.CustomDexEntry
import com.example.data.model.CustomStudioAsset
import com.example.data.model.ExtraVisualAudioSettings
import com.example.data.model.FanGameProject
import com.example.data.model.MasterDisciplineMode
import com.example.data.repository.LocalStudioProjectRepository
import com.example.engine.AmbientBedType
import com.example.engine.AudioConvergenceSolver
import com.example.engine.AudioPlaybackEngineMode
import com.example.engine.BattleGimmickMode
import com.example.engine.BattleMoveSpec
import com.example.engine.BattleTowerEngine
import com.example.engine.BattleTurnField
import com.example.engine.BgmThemeId
import com.example.engine.CampActivityType
import com.example.engine.CampaignProgressionState
import com.example.engine.BattleTowerState
import com.example.engine.CanonBattleResolver
import com.example.engine.CanonRegionChapter
import com.example.engine.ContestAppealSpec
import com.example.engine.ContestCategory
import com.example.engine.DynamicBattleAudioState
import com.example.engine.HardwareConvergenceSolver
import com.example.engine.HardwarePlatformSpec
import com.example.engine.HardwareRuntimePreset
import com.example.engine.HardwareRuntimePresetCatalog
import com.example.engine.HybridStudioAudioBridge
import com.example.engine.LentalSnapEngine
import com.example.engine.LinkedAssetCatalogEntry
import com.example.engine.LinkedAssetSource
import com.example.engine.LinkedAssetType
import com.example.engine.LinkedAudioTrackSpec
import com.example.engine.LinkedPokemonAssetCatalog
import com.example.engine.LinkedPokemonAudioCatalog
import com.example.engine.MasterCanonTemplateCatalog
import com.example.engine.MoveDirection
import com.example.engine.MysteryRiftEngine
import com.example.engine.MysteryRiftState
import com.example.engine.OmniHardwareAudioEngine
import com.example.engine.PoiInteractionKind
import com.example.engine.PokemonCryPlaybackMode
import com.example.engine.PokemonType
import com.example.engine.PrismContestEngine
import com.example.engine.PrismContestState
import com.example.engine.PrismRomCartridge
import com.example.engine.PrismRomPackageEngine
import com.example.engine.ProceduralCreatureRigEngine
import com.example.engine.RangerCampEngine
import com.example.engine.RegionPointOfInterest
import com.example.engine.SideModeType
import com.example.engine.SideModesSessionState
import com.example.engine.SpritePixelMatrixEngine
import com.example.engine.SpriteSheetSliceConfig
import com.example.engine.SpriteSheetSlicerEngine
import com.example.engine.StatStages
import com.example.engine.StatusCondition
import com.example.engine.StudioAddonAssetEntry
import com.example.engine.StudioAddonPackCatalog
import com.example.engine.StudioSfxType
import com.example.engine.TerrainCondition
import com.example.engine.TimeOfDayCycle
import com.example.engine.TowerBpReward
import com.example.engine.TrainerAiTactic
import com.example.engine.TrainerAppearanceConfig
import com.example.engine.TrainerArchetype
import com.example.engine.TrainerArchetypeCatalog
import com.example.engine.TrainerBattleAiEngine
import com.example.engine.TrainerCatalogAndRigEngine
import com.example.engine.TrainerCharacterSpec
import com.example.engine.TrainerPose
import com.example.engine.TrainerRoleCategory
import com.example.engine.UniversalGameFeelEngine
import com.example.engine.UniversalHardwareRegistry
import com.example.engine.WeatherCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class StudioWorkspaceTab(val id: String, val title: String) {
  FUSION_ENGINE("fusion_engine", "Omni-Fusion Engine"),
  SPRITE_EDITOR("sprite_editor", "Sprite Editor"),
  RESOURCE_MANAGER("resource_manager", "Resource Manager"),
  GAME_TEST("game_test", "Game Test"),
  BASE_TEMPLATE("base_template", "Canon Base Template"),
  PROJECT_DASHBOARD("project_dashboard", "Project Dashboard"),
  CLOUD_GAMES("cloud_games", "Local Vault Projects"),
  FRANCHISE_DEX("franchise_dex", "Resonance Atlas Dex"),
  WORLD_MAP_BUILDER("world_map", "HD-2D Map & Chip Lab"),
}

data class BuiltInAssetItem(
  val id: String,
  val name: String,
  val category: AssetCategory,
  val consoleLineage: String,
  val chipAddon: String,
  val spriteSeedId: Int,
  val shaderFormula: String,
  val isCustomCloud: Boolean = false,
  val cloudDocId: String = "",
  val projectId: String = "",
  val thumbnailUrl: String? = null,
  val databaseTag: String? = null,
)

data class ProjectOverviewStats(
  val projectId: String,
  val projectTitle: String,
  val versionTag: String,
  val regionName: String,
  val consoleMatrixPreset: String,
  val assetCount: Int,
  val pinnedCloudAssetsCount: Int,
  val customDexCount: Int,
  val activeChipsCount: Int,
  val dexTargetCount: Long,
  val mapCount: Long,
  val blendRatioPercent: Long,
  val lastModifiedMs: Long?,
  val createdAtMs: Long?,
  val globalSharedAssetsCount: Int = 0,
)

data class StudioSyncStatus(
  val isSyncing: Boolean = false,
  val lastSyncedAtMs: Long? = null,
  val statusLabel: String = "Pre-warming Offline Studio...",
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
  private val appContext: Context,
  private val localProjectRepository: LocalStudioProjectRepository,
  private val localDexRepository: NativeFranchiseCatalogRepository,
  private val encyclopediaAndResourceRepository: FranchiseEncyclopediaAndResourceRepository,
  private val persistenceDao: StudioPersistenceDao,
  private val customTrainerDao: CustomTrainerDao? = null,
  private val linkedAssetDao: LinkedAssetDao? = null,
  private val addonPackDao: StudioAddonPackDao? = null,
  private val linkedAudioDao: LinkedAudioDao? = null,
  private val audioEngine: OmniHardwareAudioEngine = OmniHardwareAudioEngine(),
) : ViewModel() {

  private val hybridAudioBridge = HybridStudioAudioBridge(audioEngine)

  private val _activeTab = MutableStateFlow(StudioWorkspaceTab.FUSION_ENGINE)
  val activeTab: StateFlow<StudioWorkspaceTab> = _activeTab.asStateFlow()

  // Hoisted Trainer & Protagonist Studio State (persisted to Room v6 custom_trainers)
  private val _playerTrainer = MutableStateFlow(TrainerCatalogAndRigEngine.defaultProtagonist)
  val playerTrainer: StateFlow<TrainerCharacterSpec> = _playerTrainer.asStateFlow()

  private val _selectedViewportTrainer = MutableStateFlow(TrainerCatalogAndRigEngine.defaultProtagonist)
  val selectedViewportTrainer: StateFlow<TrainerCharacterSpec> = _selectedViewportTrainer.asStateFlow()

  private val _viewportInspectsTrainer = MutableStateFlow(false)
  val viewportInspectsTrainer: StateFlow<Boolean> = _viewportInspectsTrainer.asStateFlow()

  private val _viewportCompareMode = MutableStateFlow(ViewportCompareMode.PROCEDURAL_ONLY)
  val viewportCompareMode: StateFlow<ViewportCompareMode> = _viewportCompareMode.asStateFlow()

  private val _splitOverlayFraction = MutableStateFlow(0.50f)
  val splitOverlayFraction: StateFlow<Float> = _splitOverlayFraction.asStateFlow()

  private val _activeLinkedReference = MutableStateFlow<LinkedAssetCatalogEntry?>(null)
  val activeLinkedReference: StateFlow<LinkedAssetCatalogEntry?> = _activeLinkedReference.asStateFlow()

  private val _activeLinkedReferenceBitmap = MutableStateFlow<Bitmap?>(null)
  val activeLinkedReferenceBitmap: StateFlow<Bitmap?> = _activeLinkedReferenceBitmap.asStateFlow()

  private val _compiledRoms = MutableStateFlow<List<PrismRomCartridge>>(emptyList())
  val compiledRoms: StateFlow<List<PrismRomCartridge>> = _compiledRoms.asStateFlow()

  val customTrainers: StateFlow<List<CustomTrainerEntity>> =
    (customTrainerDao?.observeAllCustomTrainers() ?: flowOf(emptyList()))
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val linkedAssets: StateFlow<List<LinkedAssetReferenceEntity>> =
    (linkedAssetDao?.observeAllLinkedAssets() ?: flowOf(emptyList()))
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  private val _selectedSidebarCategory = MutableStateFlow(AssetCategory.SPRITES)
  val selectedSidebarCategory: StateFlow<AssetCategory> = _selectedSidebarCategory.asStateFlow()

  private val _sidebarExpanded = MutableStateFlow(true)
  val sidebarExpanded: StateFlow<Boolean> = _sidebarExpanded.asStateFlow()

  private val _selectedPokemon = MutableStateFlow(
    NativeFranchiseCatalogRepository.builtInFranchiseDex.first { it.dexNumber == 384 }
  )
  val selectedPokemon: StateFlow<NativePokemonEntity> = _selectedPokemon.asStateFlow()

  private val _secondaryFusionPokemon = MutableStateFlow(
    NativeFranchiseCatalogRepository.builtInFranchiseDex.first { it.dexNumber == 6 }
  )
  val secondaryFusionPokemon: StateFlow<NativePokemonEntity> = _secondaryFusionPokemon.asStateFlow()

  private val _fusionConfig = MutableStateFlow(ConsoleFusionConfig())
  val fusionConfig: StateFlow<ConsoleFusionConfig> = _fusionConfig.asStateFlow()

  private val _dexSearchQuery = MutableStateFlow("")
  val dexSearchQuery: StateFlow<String> = _dexSearchQuery.asStateFlow()

  private val _selectedGenerationFilter = MutableStateFlow("All")
  val selectedGenerationFilter: StateFlow<String> = _selectedGenerationFilter.asStateFlow()

  private val _statusBannerMessage = MutableStateFlow<String?>(null)
  val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

  private val _isSyncingPokeApi = MutableStateFlow(false)
  val isSyncingPokeApi: StateFlow<Boolean> = _isSyncingPokeApi.asStateFlow()

  private val _activeProjectId = MutableStateFlow<String?>(null)
  val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

  private val _openResourceManagerToAddons = MutableStateFlow(false)
  val openResourceManagerToAddons: StateFlow<Boolean> = _openResourceManagerToAddons.asStateFlow()

  private val _openResourceManagerToAudioLibrary = MutableStateFlow(false)
  val openResourceManagerToAudioLibrary: StateFlow<Boolean> = _openResourceManagerToAudioLibrary.asStateFlow()

  val allAddonPacks: StateFlow<List<StudioAddonPackEntity>> =
    (addonPackDao?.observeAllAddonPacks() ?: flowOf(StudioAddonPackCatalog.builtInPackEntities))
      .map { stored -> stored.ifEmpty { StudioAddonPackCatalog.builtInPackEntities } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StudioAddonPackCatalog.builtInPackEntities,
      )

  val enabledAddonPackIds: StateFlow<Set<String>> =
    _activeProjectId
      .flatMapLatest { projId ->
        val key = projId?.takeIf { it.isNotBlank() } ?: DEFAULT_LOCAL_PROJECT_KEY
        addonPackDao?.observeEnabledAddonsForProject(key) ?: flowOf(emptyList())
      }
      .map { rows -> rows.filter { it.enabled }.map { it.packId }.toSet() }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptySet(),
      )

  val enabledAddonAssets: StateFlow<List<StudioAddonAssetEntry>> =
    combine(allAddonPacks, enabledAddonPackIds) { packs, enabledIds ->
      StudioAddonPackCatalog.resolveEnabledAddonAssets(packs, enabledIds)
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptyList(),
    )

  val customAudioTracks: StateFlow<List<LinkedAudioTrackEntity>> =
    (linkedAudioDao?.observeAllCustomAudioTracks() ?: flowOf(emptyList()))
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val projectAudioAssignments: StateFlow<List<ProjectAudioAssignmentEntity>> =
    _activeProjectId
      .flatMapLatest { projId ->
        val key = projId?.takeIf { it.isNotBlank() } ?: DEFAULT_LOCAL_PROJECT_KEY
        linkedAudioDao?.observeAssignmentsForProject(key) ?: flowOf(emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val visibleAudioLibraryTracks: StateFlow<List<LinkedAudioTrackSpec>> =
    combine(customAudioTracks, enabledAddonPackIds) { customTracks, enabledAddons ->
      LinkedPokemonAudioCatalog.resolveVisibleLibraryTracks(customTracks, enabledAddons)
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = LinkedPokemonAudioCatalog.corePokemonAudioTracks,
    )

  private val _hasUnsavedChanges = MutableStateFlow(false)
  val hasUnsavedChanges: StateFlow<Boolean> = _hasUnsavedChanges.asStateFlow()

  private val _isSavingProject = MutableStateFlow(false)
  val isSavingProject: StateFlow<Boolean> = _isSavingProject.asStateFlow()

  private val _projectSearchQuery = MutableStateFlow("")
  val projectSearchQuery: StateFlow<String> = _projectSearchQuery.asStateFlow()

  private val _sidebarFilterByActiveProject = MutableStateFlow(false)
  val sidebarFilterByActiveProject: StateFlow<Boolean> = _sidebarFilterByActiveProject.asStateFlow()

  private val _sidebarSearchQuery = MutableStateFlow("")
  val sidebarSearchQuery: StateFlow<String> = _sidebarSearchQuery.asStateFlow()

  private val _syncStatus = MutableStateFlow(StudioSyncStatus(isSyncing = true))
  val syncStatus: StateFlow<StudioSyncStatus> = _syncStatus.asStateFlow()

  private val _isSyncingSources = MutableStateFlow(false)
  val isSyncingSources: StateFlow<Boolean> = _isSyncingSources.asStateFlow()

  // Hoisted Hardware Registry & Convergence state (all 156 platforms)
  private val _hardwareRegistryState = MutableStateFlow(HardwareRegistryUiState())
  val hardwareRegistryState: StateFlow<HardwareRegistryUiState> = _hardwareRegistryState.asStateFlow()

  // Hoisted Audio Console state
  private val _audioConsoleState = MutableStateFlow(AudioConsoleUiState())
  val audioConsoleState: StateFlow<AudioConsoleUiState> = _audioConsoleState.asStateFlow()

  // Hoisted Sprite Editor state (survives tab switches & persists to Room saved_sprites)
  private val _spriteEditorState = MutableStateFlow(
    SpriteEditorUiState().let { initial ->
      initial.copy(
        renderedPreviewBitmap = SpritePixelMatrixEngine.renderFrameToBitmap(
          initial.currentFrame,
          initial.paletteArgb,
          scale = 4,
        )
      )
    }
  )
  val spriteEditorState: StateFlow<SpriteEditorUiState> = _spriteEditorState.asStateFlow()

  // Hoisted 16x16 Map Editor state (per project + per 14 regions, persisted to Room saved_maps)
  private val _activeMapRegionId = MutableStateFlow(MasterCanonTemplateCatalog.worldChapters.first().id)
  val activeMapRegionId: StateFlow<String> = _activeMapRegionId.asStateFlow()

  private val _mapGrid = MutableStateFlow(MasterCanonTemplateCatalog.worldChapters.first().defaultMapTiles)
  val mapGrid: StateFlow<List<Int>> = _mapGrid.asStateFlow()

  private val _selectedBrushTile = MutableStateFlow(1) // 1 = Tall Wild Grass
  val selectedBrushTile: StateFlow<Int> = _selectedBrushTile.asStateFlow()

  // Hoisted Game Test & Campaign state (survives tab switches & persists to Room campaign_state)
  private val _gameTestState = MutableStateFlow(GameTestUiState())
  val gameTestState: StateFlow<GameTestUiState> = _gameTestState.asStateFlow()

  private val _campaignState = MutableStateFlow(CampaignProgressionState())
  val campaignState: StateFlow<CampaignProgressionState> = _campaignState.asStateFlow()

  // Hoisted 5-Mode Side Modes Hub state (persisted to Room v6 side_mode_records)
  private val _sideModesState = MutableStateFlow(SideModesSessionState())
  val sideModesState: StateFlow<SideModesSessionState> = _sideModesState.asStateFlow()

  private var hasAutoLoadedInitialProject = false
  private var battleActionCounter = 0
  private var hardwareTourJob: Job? = null
  private val pendingHydrationDexIds: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())

  val nativePokemonList: StateFlow<List<NativePokemonEntity>> =
    localDexRepository.allNativePokemon.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = NativeFranchiseCatalogRepository.builtInFranchiseDex,
    )

  val roomResources: StateFlow<List<StudioResourceEntity>> =
    encyclopediaAndResourceRepository.allResources.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = EncyclopediaSeedCatalog.builtInResources,
    )

  val encyclopediaEntries: StateFlow<List<EncyclopediaEntryEntity>> =
    encyclopediaAndResourceRepository.allEncyclopediaEntries.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = EncyclopediaSeedCatalog.defaultEncyclopediaEntries,
    )

  val encyclopediaSourceStatuses: StateFlow<List<EncyclopediaSourceStatusEntity>> =
    encyclopediaAndResourceRepository.sourceStatuses.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = EncyclopediaSeedCatalog.defaultSourceStatuses,
    )

  val savedSprites: StateFlow<List<SavedSpriteEntity>> =
    persistenceDao.observeAllSavedSprites().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptyList(),
    )

  val studioItems: StateFlow<List<StudioItemEntity>> =
    persistenceDao.observeAllItems().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = StudioItemCatalog.defaultItems,
    )

  val atlasProgressMap: StateFlow<Map<Int, AtlasProgressEntity>> =
    persistenceDao.observeAtlasProgress()
      .map { list -> list.associateBy { it.dexNumber } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyMap(),
      )

  // 100% Offline Room v6 Single-Source-of-Truth Project Stream
  val cloudFanGamesState: StateFlow<UiState<List<FanGameProject>>> =
    localProjectRepository.observeProjects()
      .map<List<FanGameProject>, UiState<List<FanGameProject>>> { UiState.Success(it) }
      .catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load local studio projects"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val activeProject: StateFlow<FanGameProject?> =
    combine(cloudFanGamesState, _activeProjectId) { gamesState, activeId ->
      val projects = (gamesState as? UiState.Success)?.data ?: return@combine null
      if (activeId != null) projects.firstOrNull { it.id == activeId } ?: projects.firstOrNull()
      else projects.firstOrNull()
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = null,
    )

  val customDexState: StateFlow<UiState<List<CustomDexEntry>>> =
    _activeProjectId.flatMapLatest { projId ->
      localProjectRepository.observeCustomDex(projId ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID)
    }
      .map<List<CustomDexEntry>, UiState<List<CustomDexEntry>>> { UiState.Success(it) }
      .catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load custom Dex entries"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Success(emptyList()),
      )

  val customAssetsState: StateFlow<UiState<List<CustomStudioAsset>>> =
    _activeProjectId.flatMapLatest { projId ->
      localProjectRepository.observeStudioAssets(projId ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID)
    }
      .map<List<CustomStudioAsset>, UiState<List<CustomStudioAsset>>> { UiState.Success(it) }
      .catch { error ->
        emit(UiState.Error(error.message ?: "Failed to load custom studio assets"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Success(emptyList()),
      )

  val projectOverviewState: StateFlow<UiState<ProjectOverviewStats?>> =
    combine(
      activeProject,
      customAssetsState,
      customDexState,
      _hardwareRegistryState,
    ) { liveProject, assetsState, dexState, hwState ->
      val overview: ProjectOverviewStats? = if (liveProject == null) {
        null
      } else {
        val allAssets = (assetsState as? UiState.Success)?.data ?: emptyList()
        val allDex = (dexState as? UiState.Success)?.data ?: emptyList()
        val projectAssets = allAssets.filter { it.projectId == liveProject.id }
        val globalAssets = allAssets.filter { it.projectId.isBlank() }
        val projectDex = allDex.filter { it.projectId == liveProject.id || it.projectId.isBlank() }
        val catalogIds = hwState.allPlatforms.map { it.id }.toSet()
        val (_, decodedIds) = UniversalHardwareRegistry.decodeSelectionToken(liveProject.activeChipsCsv, catalogIds)
        val totalAssetCount = projectAssets.size + projectDex.size + decodedIds.size

        val candidateMs = buildList {
          add(liveProject.updatedAtMs)
          add(liveProject.createdAtMs)
          projectAssets.maxOfOrNull { maxOf(it.updatedAtMs, it.createdAtMs) }?.let { add(it) }
          projectDex.maxOfOrNull { maxOf(it.updatedAtMs, it.createdAtMs) }?.let { add(it) }
        }
        val latestModifiedMs = candidateMs.maxOrNull()

        ProjectOverviewStats(
          projectId = liveProject.id,
          projectTitle = liveProject.title.ifBlank { "Untitled Fan Game" },
          versionTag = liveProject.versionTag,
          regionName = liveProject.regionName,
          consoleMatrixPreset = liveProject.consoleMatrixPreset,
          assetCount = totalAssetCount,
          pinnedCloudAssetsCount = projectAssets.size,
          customDexCount = projectDex.size,
          activeChipsCount = decodedIds.size,
          dexTargetCount = liveProject.dexCount,
          mapCount = liveProject.mapCount,
          blendRatioPercent = liveProject.pixel3dBlendRatio,
          lastModifiedMs = latestModifiedMs,
          createdAtMs = liveProject.createdAtMs,
          globalSharedAssetsCount = globalAssets.size,
        )
      }
      UiState.Success(overview) as UiState<ProjectOverviewStats?>
    }.catch { error ->
      emit(UiState.Error(error.message ?: "Failed to load local project statistics"))
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  init {
    prewarmStudioStartup()
    syncStudioDataOnLoad(announceCompletion = false)

    viewModelScope.launch {
      nativePokemonList.collect { catalog ->
        val updatedPrimary = catalog.firstOrNull { it.dexNumber == _selectedPokemon.value.dexNumber }
        if (updatedPrimary != null && updatedPrimary != _selectedPokemon.value) {
          _selectedPokemon.value = updatedPrimary
        }
        val updatedSecondary = catalog.firstOrNull { it.dexNumber == _secondaryFusionPokemon.value.dexNumber }
        if (updatedSecondary != null && updatedSecondary != _secondaryFusionPokemon.value) {
          _secondaryFusionPokemon.value = updatedSecondary
        }
      }
    }

    viewModelScope.launch {
      cloudFanGamesState.collect { state ->
        if (!hasAutoLoadedInitialProject && state is UiState.Success && state.data.isNotEmpty() && _activeProjectId.value == null) {
          hasAutoLoadedInitialProject = true
          applyProjectToEngine(state.data.first(), announce = false)
        }
      }
    }
  }

  /**
   * Zero-Wait Offline Startup Pre-warming:
   * 1. Seeds default "Pokémon: Prism Resonance" master project in Room v4.
   * 2. Loads all 156 Hardware Platforms into Room & defaults to Ultimate Target Style (All 156 Hardware — Shovel Knight+ Curated).
   * 3. Seeds Items Catalog & 14 custom 16x16 Region Maps.
   * 4. Restores saved Campaign State (levels, taught TMs, position, shards).
   * 5. Pre-warms Coil singleton cache for starter party sprites.
   */
  private fun prewarmStudioStartup() {
    viewModelScope.launch(Dispatchers.IO) {
      // 0. Load compact offline 1,025-species (+ alternate forms) atlas manifest from assets
      NationalAtlasIndex.initializeFromAssets(appContext)

      // 1. Ensure default master project exists in Room v4
      val defaultProject = localProjectRepository.ensureDefaultMasterProjectSeeded()
      val projectKey = _activeProjectId.value?.takeIf { it.isNotBlank() } ?: defaultProject.id
      if (_activeProjectId.value == null) {
        _activeProjectId.value = projectKey
        hasAutoLoadedInitialProject = true
      }

      // 1b. Restore saved Protagonist customization from Room v6 custom_trainers
      customTrainerDao?.getSavedProtagonist()?.let { savedHero ->
        val spec = savedHero.toTrainerSpec()
        _playerTrainer.value = spec
        if (_selectedViewportTrainer.value.id == TrainerCatalogAndRigEngine.defaultProtagonist.id) {
          _selectedViewportTrainer.value = spec
        }
      }

      // 1c. Auto-restore saved hand-painted 16x16 Hero Avatar bitmap from Room saved_sprites
      restoreSavedHeroAvatarBitmapFromRoom(projectKey)

      // 1d. Hydrate compiled standalone `.prismrom` cartridge library
      _compiledRoms.value = PrismRomPackageEngine.listCompiledRoms(appContext)

      // 1e. Seed built-in Opt-In Add-On Pack catalog definitions (strictly DISABLED by default on all projects)
      addonPackDao?.let { dao ->
        val existingIds = dao.getAllAddonPacksSnapshot().map { it.packId }.toSet()
        val missingBuiltIns = StudioAddonPackCatalog.builtInPackEntities.filter { it.packId !in existingIds }
        if (missingBuiltIns.isNotEmpty()) {
          dao.upsertAddonPacks(missingBuiltIns)
        }
      }

      // 2. Load & persist all 156 hardware profiles
      val specs = UniversalHardwareRegistry.loadFromAssets(appContext)
      if (persistenceDao.countHardwareProfiles() < specs.size) {
        persistenceDao.upsertHardwareProfiles(specs.map { StudioViewModelHelpers.toHardwareProfileEntity(it) })
      }
      val allIds = specs.map { it.id }.toSet().ifEmpty { UniversalHardwareRegistry.defaultCuratedHardwareIds }
      val ultimateLabel = "Ultimate Target Style — All ${allIds.size} Hardware (Shovel Knight+ Curated)"

      withContext(Dispatchers.Main) {
        recomputeHardwareConvergence(
          allPlatforms = specs,
          activeIds = allIds,
          disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
          runtimePresetId = HardwareRuntimePresetCatalog.MODE_ULTIMATE_CURATED,
          runtimeLabel = ultimateLabel,
        )
      }

      // 3. Seed items catalog if empty
      if (persistenceDao.countItems() == 0) {
        persistenceDao.upsertItems(StudioItemCatalog.defaultItems)
      }

      // 4. Restore campaign state & active 16x16 regional map
      val savedCampaign = persistenceDao.getCampaignState(projectKey)
      if (savedCampaign != null) {
        withContext(Dispatchers.Main) {
          applyCampaignEntityToState(savedCampaign, specs)
        }
      } else {
        persistenceDao.upsertCampaignState(
          CampaignStateEntity(
            projectId = projectKey,
            playerX = MasterCanonTemplateCatalog.worldChapters.first().spawnCol,
            playerY = MasterCanonTemplateCatalog.worldChapters.first().spawnRow,
            activeHardwareIdsCsv = allIds.joinToString(","),
            disciplineModeToken = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED.token,
          )
        )
      }

      // 4b. Restore Room v6 Side Modes records for active project
      restoreSideModeRecordFromRoom(projectKey)

      // 5. Ensure all 14 custom 16x16 maps are saved (upgrading any legacy 8x8 maps seamlessly)
      val defaultMaps = MasterCanonTemplateCatalog.worldChapters.mapNotNull { ch ->
        val key = mapStorageKey(projectKey, ch.id)
        val existing = persistenceDao.getSavedMap(key)
        if (existing == null || existing.gridSize != MasterCanonTemplateCatalog.MAP_GRID_SIZE) {
          SavedMapEntity(
            mapKey = key,
            projectId = projectKey,
            regionId = ch.id,
            regionName = ch.regionName,
            gridSize = MasterCanonTemplateCatalog.MAP_GRID_SIZE,
            tilesCsv = ch.defaultMapTiles.joinToString(","),
          )
        } else {
          null
        }
      }
      if (defaultMaps.isNotEmpty()) {
        persistenceDao.upsertSavedMaps(defaultMaps)
      }
      loadMapForRegion(projectKey, _activeMapRegionId.value)

      // 6. Pre-warm offline ProceduralCreatureRigEngine 2D & 3D bitmap cache for core party & starters
      val warmDexIds = listOf(1, 4, 7, 25, 6, 94, 384, 448, 658)
      warmDexIds.forEach { dexId ->
        ProceduralCreatureRigEngine.renderSpriteBitmap32(dexNumber = dexId, frameIndex = 0, scale = 4)
        ProceduralCreatureRigEngine.renderCelVoxelModelBitmap(dexNumber = dexId, scale = 4)
      }
    }
  }

  private fun activePersistenceProjectKey(): String =
    _activeProjectId.value?.takeIf { it.isNotBlank() } ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID

  private fun mapStorageKey(projectKey: String, regionId: String): String = "$projectKey:$regionId"

  private suspend fun loadMapForRegion(projectKey: String, regionId: String) {
    val saved = persistenceDao.getSavedMap(mapStorageKey(projectKey, regionId))
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == regionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    val tiles = saved
      ?.takeIf { it.gridSize == MasterCanonTemplateCatalog.MAP_GRID_SIZE }
      ?.tilesCsv
      ?.split(",")
      ?.mapNotNull { it.trim().toIntOrNull() }
      ?.takeIf { it.size == MasterCanonTemplateCatalog.MAP_TILE_COUNT }
      ?: chapter.defaultMapTiles
    _mapGrid.value = tiles
  }

  private fun applyCampaignEntityToState(
    entity: CampaignStateEntity,
    allSpecs: List<HardwarePlatformSpec>,
  ) {
    val completed = entity.completedRegionIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    val party = entity.partyDexIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(25, 6, 94, 448, 658, 384) }
    val heldMap = StudioViewModelHelpers.parseHeldItemsCsv(entity.heldItemsMapCsv)
    val levelsMap = StudioViewModelHelpers.parsePartyLevelsCsv(entity.partyLevelsCsv)
    val taughtMap = StudioViewModelHelpers.parseTaughtMovesCsv(entity.taughtMovesCsv)
    val badges = MasterCanonTemplateCatalog.worldChapters.filter { it.id in completed }.sumOf { it.gymOrTrialCount }
    val contestRibbons = _sideModesState.value.record.contestRibbonsWon
    _campaignState.value = CampaignProgressionState(
      completedChapterIds = completed,
      badgesEarned = badges.coerceAtMost(176),
      animeRibbonsAndKeys = (completed.size * 2 + contestRibbons).coerceAtMost(99),
      worldCoronationRank = (10000 - completed.size * 450).coerceAtLeast(1),
      harmonicShardsCollected = completed.size,
      partyDexIds = party,
    )
    val regionId = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == entity.activeRegionId }?.id ?: "kanto"
    val chapter = MasterCanonTemplateCatalog.worldChapters.first { it.id == regionId }
    _activeMapRegionId.value = regionId
    val maxCoord = MasterCanonTemplateCatalog.MAP_GRID_SIZE - 1
    val safeCol = entity.playerX.coerceIn(0, maxCoord)
    val safeRow = entity.playerY.coerceIn(0, maxCoord)
    _gameTestState.update {
      it.copy(
        activeRegionId = regionId,
        playerCol = safeCol,
        playerRow = safeRow,
        activePartyDexIds = party,
        heldItemsMap = if (heldMap.isNotEmpty()) heldMap else it.heldItemsMap,
        partyLevelMap = if (levelsMap.isNotEmpty()) levelsMap else it.partyLevelMap,
        taughtMovesMap = taughtMap,
        weather = chapter.weatherPreset,
      )
    }

    val discipline = MasterDisciplineMode.entries.firstOrNull { it.token == entity.disciplineModeToken }
      ?: MasterDisciplineMode.SHOVEL_KNIGHT_CURATED
    val extraPretty = StudioViewModelHelpers.decodeExtraPrettyMask(entity.extraPrettyMask)
    val allIds = allSpecs.map { it.id }.toSet().ifEmpty { UniversalHardwareRegistry.defaultCuratedHardwareIds }
    val hwIds = entity.activeHardwareIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
      .ifEmpty { allIds }
    val presetLabel = deriveRuntimeLabel(hwIds, allSpecs, discipline)
    val presetId = deriveRuntimePresetId(hwIds, allSpecs, discipline)
    recomputeHardwareConvergence(
      allPlatforms = allSpecs,
      activeIds = hwIds,
      disciplineMode = discipline,
      extraPretty = extraPretty,
      runtimePresetId = presetId,
      runtimeLabel = presetLabel,
    )
  }

  private fun persistCampaignStateToRoom() {
    val projectKey = activePersistenceProjectKey()
    val gt = _gameTestState.value
    val camp = _campaignState.value
    val hw = _hardwareRegistryState.value
    val entity = CampaignStateEntity(
      projectId = projectKey,
      activeRegionId = gt.activeRegionId,
      playerX = gt.playerCol,
      playerY = gt.playerRow,
      partyDexIdsCsv = gt.activePartyDexIds.joinToString(","),
      heldItemsMapCsv = StudioViewModelHelpers.encodeHeldItemsCsv(gt.heldItemsMap),
      completedRegionIdsCsv = camp.completedChapterIds.joinToString(","),
      harmonicShardsCsv = camp.completedChapterIds.joinToString(","),
      activeHardwareIdsCsv = hw.activePlatformIds.joinToString(","),
      disciplineModeToken = hw.disciplineMode.token,
      extraPrettyMask = StudioViewModelHelpers.encodeExtraPrettyMask(hw.extraPretty),
      updatedAtEpochMs = System.currentTimeMillis(),
      partyLevelsCsv = StudioViewModelHelpers.encodePartyLevelsCsv(gt.partyLevelMap),
      taughtMovesCsv = StudioViewModelHelpers.encodeTaughtMovesCsv(gt.taughtMovesMap),
    )
    viewModelScope.launch(Dispatchers.IO) {
      persistenceDao.upsertCampaignState(entity)
    }
  }

  /**
   * Lifecycle hook: cleanly stops active BGM audio track on ON_STOP so sound never leaks in background.
   */
  fun onAppStopped() {
    hardwareTourJob?.cancel()
    hardwareTourJob = null
    _hardwareRegistryState.update { it.copy(isHardwareTourActive = false, hardwareTourStepLabel = "") }
    hybridAudioBridge.stopAllPlayback()
    _audioConsoleState.update { it.copy(isBgmPlaying = false) }
  }

  override fun onCleared() {
    super.onCleared()
    hardwareTourJob?.cancel()
    hardwareTourJob = null
    hybridAudioBridge.release()
  }

  fun refreshStudioNow() {
    syncStudioDataOnLoad(announceCompletion = true)
  }

  private fun syncStudioDataOnLoad(announceCompletion: Boolean) {
    viewModelScope.launch {
      _syncStatus.update { it.copy(isSyncing = true, statusLabel = "Refreshing local & PokéAPI data...") }
      _isSyncingSources.value = true

      val localDeferred = async { runCatching { localDexRepository.ensureSeeded() }.getOrDefault(0) }
      val encyclopediaDeferred = async {
        runCatching { encyclopediaAndResourceRepository.syncEncyclopediaSourcesOnOpen() }.getOrDefault(0)
      }
      val primaryRefreshDeferred = async {
        localDexRepository.refreshLivePokemonIfOnline(_selectedPokemon.value.dexNumber)
      }

      val updatedLocalCount = localDeferred.await()
      val webSourcesSynced = encyclopediaDeferred.await()
      val apiResult = primaryRefreshDeferred.await()
      _isSyncingSources.value = false

      val finishedAt = System.currentTimeMillis()
      val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(finishedAt))
      val statusText = when {
        webSourcesSynced > 0 -> "Offline Vault + $webSourcesSynced/3 DBs • $timeStr"
        apiResult.isSuccess -> "Offline Vault + PokéAPI • $timeStr"
        else -> "100% Offline Room Ready • $timeStr"
      }

      _syncStatus.value = StudioSyncStatus(
        isSyncing = false,
        lastSyncedAtMs = finishedAt,
        statusLabel = statusText,
      )

      if (announceCompletion) {
        _statusBannerMessage.value =
          "Refreshed ($timeStr): $webSourcesSynced/3 encyclopedia sources & $updatedLocalCount local Dex entries ready."
      }
    }
  }

  fun syncEncyclopediaSourcesNow() {
    viewModelScope.launch {
      _isSyncingSources.value = true
      val count = runCatching { encyclopediaAndResourceRepository.syncEncyclopediaSourcesOnOpen() }.getOrDefault(0)
      _isSyncingSources.value = false
      _statusBannerMessage.value = "Updated $count/3 canonical databases into local Room cache."
    }
  }

  // =========================================================================
  // UNIVERSAL HARDWARE REGISTRY + GAME TEST RUNTIME DROPDOWN + HARDWARE TOUR
  // =========================================================================

  private fun deriveRuntimeLabel(
    activeIds: Set<String>,
    allPlatforms: List<HardwarePlatformSpec>,
    disciplineMode: MasterDisciplineMode,
  ): String {
    val total = allPlatforms.size.coerceAtLeast(activeIds.size)
    return when {
      total > 0 && activeIds.size >= total && disciplineMode == MasterDisciplineMode.SHOVEL_KNIGHT_CURATED ->
        "Ultimate Target Style — All $total Hardware (Shovel Knight+ Curated)"
      total > 0 && activeIds.size >= total && disciplineMode == MasterDisciplineMode.MAXIMALIST_PRETTY ->
        "Ultimate Target Style — All $total Hardware (Maximalist Pretty)"
      activeIds.size == 1 -> {
        val spec = allPlatforms.firstOrNull { it.id == activeIds.first() }
        "${spec?.name ?: activeIds.first()} (${spec?.year ?: ""}) — ${disciplineMode.label}"
      }
      else -> "Custom Combo (${activeIds.size} Hardware) • ${disciplineMode.label}"
    }
  }

  private fun deriveRuntimePresetId(
    activeIds: Set<String>,
    allPlatforms: List<HardwarePlatformSpec>,
    disciplineMode: MasterDisciplineMode,
  ): String {
    val total = allPlatforms.size
    return when {
      total > 0 && activeIds.size >= total && disciplineMode == MasterDisciplineMode.SHOVEL_KNIGHT_CURATED ->
        HardwareRuntimePresetCatalog.MODE_ULTIMATE_CURATED
      total > 0 && activeIds.size >= total && disciplineMode == MasterDisciplineMode.MAXIMALIST_PRETTY ->
        HardwareRuntimePresetCatalog.MODE_ULTIMATE_MAXIMALIST
      activeIds.size == 1 -> "single_${activeIds.first()}"
      else -> "custom_combo"
    }
  }

  private fun cancelHardwareTourIfRunning() {
    if (hardwareTourJob?.isActive == true) {
      hardwareTourJob?.cancel()
      hardwareTourJob = null
      _hardwareRegistryState.update { it.copy(isHardwareTourActive = false, hardwareTourStepLabel = "") }
    }
  }

  private fun recomputeHardwareConvergence(
    allPlatforms: List<HardwarePlatformSpec> = _hardwareRegistryState.value.allPlatforms,
    activeIds: Set<String> = _hardwareRegistryState.value.activePlatformIds,
    disciplineMode: MasterDisciplineMode = _hardwareRegistryState.value.disciplineMode,
    characterMixMode: CharacterMixMode = _hardwareRegistryState.value.characterMixMode,
    extraPretty: ExtraVisualAudioSettings = _hardwareRegistryState.value.extraPretty,
    runtimePresetId: String = _hardwareRegistryState.value.activeRuntimePresetId,
    runtimeLabel: String = _hardwareRegistryState.value.activeRuntimeLabel,
    isTourActive: Boolean = _hardwareRegistryState.value.isHardwareTourActive,
    tourStepLabel: String = _hardwareRegistryState.value.hardwareTourStepLabel,
  ) {
    val cfg = _fusionConfig.value
    val activeSpecs = allPlatforms.filter { it.id in activeIds }
    val visuals = HardwareConvergenceSolver.solveVisuals(
      activePlatforms = activeSpecs,
      disciplineMode = disciplineMode,
      extraPretty = extraPretty,
      userSliderOutline = 0.72f,
      userSliderBloom = cfg.hd2dVolumetricBloom,
      userSliderScanline = cfg.crtScanlineIntensity,
      userSliderVoxel = cfg.voxelExtrusionDepth,
      userSliderAffine = cfg.mode7PerspectiveTilt,
    )
    val audio = AudioConvergenceSolver.solveAudio(
      activePlatforms = activeSpecs,
      disciplineMode = disciplineMode,
      extraPretty = extraPretty,
    )
    val allEnabled = allPlatforms.isNotEmpty() && activeIds.size >= allPlatforms.size

    _hardwareRegistryState.value = HardwareRegistryUiState(
      allPlatforms = allPlatforms,
      activePlatformIds = activeIds,
      allHardwareEnabled = allEnabled,
      disciplineMode = disciplineMode,
      characterMixMode = characterMixMode,
      extraPretty = extraPretty,
      activeRuntimePresetId = runtimePresetId,
      activeRuntimeLabel = runtimeLabel,
      isHardwareTourActive = isTourActive,
      hardwareTourStepLabel = tourStepLabel,
      convergedVisuals = visuals,
      convergedAudio = audio,
    )
    audioEngine.updateAudioParams(audio)
  }

  fun toggleHardwarePlatform(platformId: String) {
    cancelHardwareTourIfRunning()
    val current = _hardwareRegistryState.value
    val updated = if (platformId in current.activePlatformIds) {
      if (current.activePlatformIds.size > 1) current.activePlatformIds - platformId else current.activePlatformIds
    } else {
      current.activePlatformIds + platformId
    }
    recomputeHardwareConvergence(
      activeIds = updated,
      runtimePresetId = deriveRuntimePresetId(updated, current.allPlatforms, current.disciplineMode),
      runtimeLabel = deriveRuntimeLabel(updated, current.allPlatforms, current.disciplineMode),
    )
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
    if (_activeProjectId.value != null) _hasUnsavedChanges.value = true
    persistCampaignStateToRoom()
  }

  fun toggleAllHardwareOnRecord(enableAll: Boolean) {
    cancelHardwareTourIfRunning()
    val current = _hardwareRegistryState.value
    val targetIds = if (enableAll) {
      current.allPlatforms.map { it.id }.toSet().ifEmpty { UniversalHardwareRegistry.defaultCuratedHardwareIds }
    } else {
      UniversalHardwareRegistry.defaultCuratedHardwareIds
    }
    recomputeHardwareConvergence(
      activeIds = targetIds,
      runtimePresetId = deriveRuntimePresetId(targetIds, current.allPlatforms, current.disciplineMode),
      runtimeLabel = deriveRuntimeLabel(targetIds, current.allPlatforms, current.disciplineMode),
    )
    audioEngine.playSfx(if (enableAll) StudioSfxType.LEVEL_UP else StudioSfxType.UI_CONFIRM)
    if (_activeProjectId.value != null) _hasUnsavedChanges.value = true
    persistCampaignStateToRoom()
    _statusBannerMessage.value = if (enableAll) {
      "Enabled ALL ${targetIds.size} Gaming Hardware Platforms on Record via Peak-Preserving Convergence!"
    } else {
      "Switched to curated ${targetIds.size}-platform hardware showcase stack."
    }
  }

  fun setMasterDisciplineMode(mode: MasterDisciplineMode) {
    cancelHardwareTourIfRunning()
    val current = _hardwareRegistryState.value
    recomputeHardwareConvergence(
      disciplineMode = mode,
      runtimePresetId = deriveRuntimePresetId(current.activePlatformIds, current.allPlatforms, mode),
      runtimeLabel = deriveRuntimeLabel(current.activePlatformIds, current.allPlatforms, mode),
    )
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
    if (_activeProjectId.value != null) _hasUnsavedChanges.value = true
    persistCampaignStateToRoom()
  }

  /**
   * Game Test Hardware Runtime Mode selector:
   * Immediately updates AGSL shaders, stage VFX, live looping BGM synthesis, and all subsequent SFX/cries.
   */
  fun applyHardwareRuntimePreset(preset: HardwareRuntimePreset, fromTour: Boolean = false) {
    if (!fromTour) cancelHardwareTourIfRunning()
    val current = _hardwareRegistryState.value
    val nextExtra = if (preset.enableAllExtraPretty) {
      ExtraVisualAudioSettings(
        dynamicWeatherParticles = true,
        waterCausticsAndFoam = true,
        hd2dVolumetricRaysAndBokeh = true,
        ultraVoxelSlices = true,
        uncappedBloomAndRimFlares = true,
        analogCrtPhosphorAndCurvature = true,
        fluid60FpsCharacterMotion = true,
        foregroundParallaxFraming = true,
        extraLushAudioReverbAndChoir = true,
      )
    } else {
      current.extraPretty
    }
    recomputeHardwareConvergence(
      activeIds = preset.platformIds,
      disciplineMode = preset.disciplineMode,
      extraPretty = nextExtra,
      runtimePresetId = preset.id,
      runtimeLabel = preset.label,
      isTourActive = if (fromTour) current.isHardwareTourActive else false,
      tourStepLabel = if (fromTour) current.hardwareTourStepLabel else "",
    )
    audioEngine.playSfx(
      if (preset.id == HardwareRuntimePresetCatalog.MODE_ULTIMATE_CURATED ||
        preset.id == HardwareRuntimePresetCatalog.MODE_ULTIMATE_MAXIMALIST
      ) {
        StudioSfxType.LEVEL_UP
      } else {
        StudioSfxType.UI_CONFIRM
      }
    )
    if (!fromTour) {
      if (_activeProjectId.value != null) _hasUnsavedChanges.value = true
      persistCampaignStateToRoom()
      _gameTestState.update {
        it.copy(
          transitionPulseNonce = it.transitionPulseNonce + 1L,
          battleLog = (listOf("Hardware Runtime -> ${preset.label}") + it.battleLog).take(16),
        )
      }
    }
  }

  /**
   * Inline Custom Hardware Combo Builder from Game Test dropdown.
   */
  fun applyCustomHardwareCombo(
    selectedIds: Set<String>,
    disciplineMode: MasterDisciplineMode,
  ) {
    cancelHardwareTourIfRunning()
    val current = _hardwareRegistryState.value
    val nonEmpty = selectedIds.ifEmpty { current.allPlatforms.map { it.id }.toSet() }
    val label = deriveRuntimeLabel(nonEmpty, current.allPlatforms, disciplineMode)
    recomputeHardwareConvergence(
      activeIds = nonEmpty,
      disciplineMode = disciplineMode,
      runtimePresetId = "custom_combo",
      runtimeLabel = label,
    )
    audioEngine.playSfx(StudioSfxType.ITEM_USE)
    if (_activeProjectId.value != null) _hasUnsavedChanges.value = true
    persistCampaignStateToRoom()
    _gameTestState.update {
      it.copy(
        transitionPulseNonce = it.transitionPulseNonce + 1L,
        battleLog = (listOf("Applied Custom Combo: $label") + it.battleLog).take(16),
      )
    }
  }

  /**
   * 4-second per step live Hardware Tour:
   * Game Boy DMG -> NES -> SNES -> GBA -> PS1 -> GameCube -> 3DS -> Ultimate Target Style (All 156 Hardware).
   */
  fun toggleHardwareTour() {
    if (_hardwareRegistryState.value.isHardwareTourActive) {
      cancelHardwareTourIfRunning()
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      return
    }
    val specs = _hardwareRegistryState.value.allPlatforms
    val sequence = HardwareRuntimePresetCatalog.buildHardwareTourSequence(specs)
    if (sequence.isEmpty()) return

    hardwareTourJob?.cancel()
    hardwareTourJob = viewModelScope.launch {
      _hardwareRegistryState.update {
        it.copy(
          isHardwareTourActive = true,
          hardwareTourStepLabel = "Tour 1/${sequence.size}: ${sequence.first().label}",
        )
      }
      sequence.forEachIndexed { idx, preset ->
        _hardwareRegistryState.update {
          it.copy(
            isHardwareTourActive = true,
            hardwareTourStepLabel = "Tour ${idx + 1}/${sequence.size}: ${preset.label}",
          )
        }
        applyHardwareRuntimePreset(preset, fromTour = true)
        _gameTestState.update {
          it.copy(
            transitionPulseNonce = it.transitionPulseNonce + 1L,
            battleLog = (listOf("[Hardware Tour ${idx + 1}/${sequence.size}] ${preset.label}") + it.battleLog).take(16),
          )
        }
        if (idx < sequence.lastIndex) {
          delay(4000L)
        }
      }
      _hardwareRegistryState.update {
        it.copy(
          isHardwareTourActive = false,
          hardwareTourStepLabel = "",
        )
      }
      persistCampaignStateToRoom()
      _statusBannerMessage.value = "Hardware Tour converged onto Ultimate Target Style (All ${specs.size} Hardware)!"
    }
  }

  fun setCharacterMixMode(mode: CharacterMixMode) {
    recomputeHardwareConvergence(characterMixMode = mode)
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun updateExtraPrettySettings(transform: (ExtraVisualAudioSettings) -> ExtraVisualAudioSettings) {
    val updated = transform(_hardwareRegistryState.value.extraPretty)
    recomputeHardwareConvergence(extraPretty = updated)
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
    persistCampaignStateToRoom()
  }

  // =========================================================================
  // PURE-KOTLIN OMNI-HARDWARE AUDIO CONSOLE
  // =========================================================================

  fun toggleAudioMute() {
    val newMuted = !_audioConsoleState.value.isMuted
    hybridAudioBridge.setMuted(newMuted)
    _audioConsoleState.update { it.copy(isMuted = newMuted) }
  }

  fun setAudioMasterVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    hybridAudioBridge.setMasterVolume(clamped)
    _audioConsoleState.update { it.copy(masterVolume = clamped) }
  }

  fun setAudioPlaybackEngineMode(mode: AudioPlaybackEngineMode) {
    val prev = _audioConsoleState.value
    _audioConsoleState.update {
      it.copy(
        playbackEngineMode = mode,
        usedOfflineDspFallback = false,
        activeAudioStatusLabel = if (mode == AudioPlaybackEngineMode.DSP_OMNI_HARDWARE) {
          "Omni-Hardware 44.1kHz 64-Step DSP (${it.activeBgmTheme.displayName})"
        } else {
          "Linked Official / Custom A/B Mode"
        },
      )
    }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
    if (prev.isBgmPlaying) {
      val activeTrack = prev.activeLinkedTrackId?.let { id ->
        LinkedPokemonAudioCatalog.findTrackById(id, customAudioTracks.value, enabledAddonPackIds.value)
      }
      if (activeTrack != null) {
        playLinkedAudioTrack(activeTrack, overrideMode = mode)
      } else {
        playBgmTheme(prev.activeBgmTheme)
      }
    }
  }

  fun setCryPlaybackMode(mode: PokemonCryPlaybackMode) {
    _audioConsoleState.update { it.copy(cryPlaybackMode = mode) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun playBgmTheme(theme: BgmThemeId) {
    val dyn = computeDynamicAudioState()
    hybridAudioBridge.stopAllBgm()
    audioEngine.playBgm(theme, dyn)
    _audioConsoleState.update {
      it.copy(
        isBgmPlaying = true,
        activeBgmTheme = theme,
        activeLinkedTrackId = null,
        activeLinkedTrackTitle = "",
        activeAudioStatusLabel = "Omni-Hardware 44.1kHz DSP • ${theme.palette.label} (${theme.bpm.toInt()} BPM)",
        usedOfflineDspFallback = false,
        activeAmbientBed = dyn.ambientBed,
        lowHpUrgencyActive = dyn.lowHpUrgency,
        bossClimaxActive = dyn.bossFinalAceClimax,
      )
    }
  }

  fun playLinkedAudioTrack(
    track: LinkedAudioTrackSpec,
    overrideMode: AudioPlaybackEngineMode? = null,
  ) {
    val current = _audioConsoleState.value
    if (overrideMode == null && current.isBgmPlaying && current.activeLinkedTrackId == track.trackId) {
      stopBgm()
      return
    }
    val mode = overrideMode ?: current.playbackEngineMode
    val dyn = computeDynamicAudioState()
    _audioConsoleState.update {
      it.copy(
        isBgmPlaying = true,
        activeBgmTheme = track.fallbackBgmThemeId,
        activeLinkedTrackId = track.trackId,
        activeLinkedTrackTitle = track.title,
        activeAudioStatusLabel = "Loading ${track.title} (${mode.shortBadge})...",
        usedOfflineDspFallback = false,
        activeAmbientBed = dyn.ambientBed,
        lowHpUrgencyActive = dyn.lowHpUrgency,
        bossClimaxActive = dyn.bossFinalAceClimax,
      )
    }
    hybridAudioBridge.playBgmTrack(
      context = appContext,
      track = track,
      mode = mode,
      dynamicState = dyn,
    ) { outcome ->
      _audioConsoleState.update {
        it.copy(
          isBgmPlaying = true,
          activeBgmTheme = track.fallbackBgmThemeId,
          activeLinkedTrackId = track.trackId,
          activeLinkedTrackTitle = track.title,
          activeAudioStatusLabel = outcome.statusMessage,
          usedOfflineDspFallback = outcome.fellBackToDsp,
        )
      }
    }
  }

  private fun playResolvedSlotOrFallbackTheme(
    slotKey: String,
    defaultTheme: BgmThemeId,
  ) {
    val assignment = projectAudioAssignments.value.firstOrNull { it.slotKey == slotKey }
    if (assignment != null) {
      val resolvedTrack = LinkedPokemonAudioCatalog.findTrackById(
        trackId = assignment.trackId,
        customTracks = customAudioTracks.value,
        enabledAddonPackIds = enabledAddonPackIds.value,
      )
      if (resolvedTrack != null) {
        val preferredMode = _audioConsoleState.value.playbackEngineMode
        playLinkedAudioTrack(resolvedTrack, overrideMode = preferredMode)
        return
      }
    }
    playBgmTheme(defaultTheme)
  }

  fun toggleAmbientBed() {
    val nextEnabled = !_audioConsoleState.value.ambientBedEnabled
    _audioConsoleState.update { it.copy(ambientBedEnabled = nextEnabled) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
    syncDynamicAudioLayerForCurrentState()
  }

  private fun computeDynamicAudioState(): DynamicBattleAudioState {
    val gt = _gameTestState.value
    val audioUi = _audioConsoleState.value
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == gt.activeRegionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()

    val leadEntity = findPokemonByDex(gt.activeLeadDexId)
    val leadMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
      entity = leadEntity,
      level = gt.levelFor(leadEntity.dexNumber),
      gimmick = gt.activeGimmick,
      heldItemId = gt.heldItemsMap[leadEntity.dexNumber].orEmpty(),
    ).maxHp().coerceAtLeast(1)
    val leadCurHp = (gt.partyCurrentHpMap[leadEntity.dexNumber] ?: leadMaxHp).coerceIn(0, leadMaxHp)
    val lowHpUrgency = gt.inBattle && leadCurHp > 0 && leadCurHp * 4 < leadMaxHp

    val isMajorBossBattle = gt.inBattle && (
      gt.isBossEncounter ||
        gt.activeEnemyTrainer?.roleCategory == TrainerRoleCategory.GYM_LEADER_WARDEN ||
        gt.activeEnemyTrainer?.roleCategory == TrainerRoleCategory.CHAMPION_FRONTIER ||
        gt.activeEnemyTrainer?.roleCategory == TrainerRoleCategory.VILLAIN_SYNDICATE
      )
    val consciousEnemyCount = if (gt.enemyPartyDexIds.isEmpty()) {
      if (gt.enemyCurrentHp > 0) 1 else 0
    } else {
      gt.enemyPartyDexIds.count { dex -> (gt.enemyPartyCurrentHpMap[dex] ?: 1) > 0 }
    }
    val bossFinalAceClimax = isMajorBossBattle && consciousEnemyCount == 1

    val ambientBed = if (gt.inBattle) AmbientBedType.NONE else chapter.resolveAmbientBed()
    return DynamicBattleAudioState(
      lowHpUrgency = lowHpUrgency,
      bossFinalAceClimax = bossFinalAceClimax,
      ambientBed = ambientBed,
      ambientBedEnabled = audioUi.ambientBedEnabled,
    )
  }

  private fun syncDynamicAudioLayerForCurrentState() {
    val dyn = computeDynamicAudioState()
    _audioConsoleState.update {
      it.copy(
        activeAmbientBed = dyn.ambientBed,
        lowHpUrgencyActive = dyn.lowHpUrgency,
        bossClimaxActive = dyn.bossFinalAceClimax,
      )
    }
    audioEngine.updateDynamicAudioState(dyn)
  }

  private fun resolveBattleBgmTheme(
    chapter: CanonRegionChapter,
    isBoss: Boolean,
    trainerArchetype: TrainerArchetype?,
    enemyTrainer: TrainerCharacterSpec?,
  ): BgmThemeId = when {
    enemyTrainer?.id == "rival_kael" || enemyTrainer?.roleCategory == TrainerRoleCategory.RIVAL ->
      BgmThemeId.RIVAL_KAEL
    enemyTrainer?.roleCategory == TrainerRoleCategory.VILLAIN_SYNDICATE || chapter.id == "mystery_rift" ->
      BgmThemeId.TEAM_MONOCHROME
    enemyTrainer?.roleCategory == TrainerRoleCategory.CHAMPION_FRONTIER ||
      (enemyTrainer?.roleCategory == TrainerRoleCategory.GYM_LEADER_WARDEN &&
        (enemyTrainer.title.contains("Champion", ignoreCase = true) ||
          chapter.id in setOf("blueberry_summit", "pasio", "aeos"))) ->
      BgmThemeId.CHAMPION_CONVERGENCE
    isBoss || enemyTrainer?.roleCategory == TrainerRoleCategory.GYM_LEADER_WARDEN ->
      BgmThemeId.GYM_TRIAL
    enemyTrainer != null || trainerArchetype != null ->
      BgmThemeId.TRAINER_DUEL
    else ->
      BgmThemeId.WILD_ENCOUNTER
  }

  fun toggleBgmPlayback() {
    val current = _audioConsoleState.value
    if (current.isBgmPlaying) {
      stopBgm()
    } else {
      val activeTrack = current.activeLinkedTrackId?.let { id ->
        LinkedPokemonAudioCatalog.findTrackById(id, customAudioTracks.value, enabledAddonPackIds.value)
      }
      if (activeTrack != null) {
        playLinkedAudioTrack(activeTrack, overrideMode = current.playbackEngineMode)
      } else {
        val regionSlot = LinkedPokemonAudioCatalog.regionSlotKey(_gameTestState.value.activeRegionId)
        playResolvedSlotOrFallbackTheme(regionSlot, current.activeBgmTheme)
      }
    }
  }

  fun stopBgm() {
    hybridAudioBridge.stopAllBgm()
    _audioConsoleState.update { it.copy(isBgmPlaying = false) }
  }

  fun playSfx(type: StudioSfxType) {
    audioEngine.playSfx(type)
  }

  fun playPokemonCry(
    pokemon: NativePokemonEntity,
    overrideMode: PokemonCryPlaybackMode? = null,
  ) {
    val mode = overrideMode ?: _audioConsoleState.value.cryPlaybackMode
    hybridAudioBridge.playSpeciesCryAsync(
      context = appContext,
      dexNumber = pokemon.dexNumber,
      primaryType = pokemon.primaryType,
      secondaryType = pokemon.secondaryType,
      baseHp = pokemon.baseHp,
      baseAtk = pokemon.baseAttack,
      baseSpe = pokemon.baseSpeed,
      cryMode = mode,
    ) { outcome ->
      if (outcome.fellBackToDsp || mode != PokemonCryPlaybackMode.PROCEDURAL_DSP) {
        _audioConsoleState.update {
          it.copy(
            activeAudioStatusLabel = outcome.statusMessage,
            usedOfflineDspFallback = outcome.fellBackToDsp,
          )
        }
      }
    }
  }

  fun playAtlasSpeciesCry(
    item: AtlasSpeciesIndexItem,
    overrideMode: PokemonCryPlaybackMode? = null,
  ) {
    val mode = overrideMode ?: _audioConsoleState.value.cryPlaybackMode
    hybridAudioBridge.playSpeciesCryAsync(
      context = appContext,
      dexNumber = item.dexNumber,
      primaryType = item.primaryType,
      secondaryType = item.secondaryType,
      cryMode = mode,
    ) { outcome ->
      if (outcome.fellBackToDsp || mode != PokemonCryPlaybackMode.PROCEDURAL_DSP) {
        _audioConsoleState.update {
          it.copy(
            activeAudioStatusLabel = outcome.statusMessage,
            usedOfflineDspFallback = outcome.fellBackToDsp,
          )
        }
      }
    }
  }

  // =========================================================================
  // HOISTED SPRITE EDITOR + LOCAL ROOM PERSISTENCE
  // =========================================================================

  private fun updateSpriteStateWithBitmap(transform: (SpriteEditorUiState) -> SpriteEditorUiState) {
    _spriteEditorState.update { prev ->
      val next = transform(prev)
      val safeIdx = next.activeFrameIndex.coerceIn(0, (next.frames.size - 1).coerceAtLeast(0))
      val fixed = next.copy(activeFrameIndex = safeIdx)
      val rendered = SpritePixelMatrixEngine.renderFrameToBitmap(
        pixels = fixed.currentFrame,
        paletteArgb = fixed.paletteArgb,
        scale = 4,
      )
      if (fixed.editingTarget == SpriteEditTarget.PLAYER_AVATAR) {
        fixed.copy(
          renderedPreviewBitmap = rendered,
          playerCustomSpriteBitmap = rendered,
        )
      } else {
        fixed.copy(renderedPreviewBitmap = rendered)
      }
    }
  }

  fun selectSpriteTool(tool: SpriteToolMode) {
    _spriteEditorState.update { it.copy(activeTool = tool) }
  }

  fun selectSpriteColorSlot(slot: Int) {
    _spriteEditorState.update { it.copy(selectedColorSlot = slot.coerceIn(0, 7)) }
  }

  fun updateSpritePaletteSlot(slot: Int, argbLong: Long) {
    updateSpriteStateWithBitmap { s ->
      val updatedPal = s.paletteArgb.toMutableList()
      if (slot in updatedPal.indices) updatedPal[slot] = argbLong
      s.copy(paletteArgb = updatedPal)
    }
  }

  fun applySpritePresetPalette(presetName: String) {
    val preset = SpritePixelMatrixEngine.consolePresetPalettes[presetName] ?: return
    applySpritePresetPaletteValues(preset)
  }

  /**
   * Applies an 8-color ARGB palette directly in a single bitmap allocation.
   */
  fun applySpritePresetPaletteValues(palette: List<Long>) {
    if (palette.isEmpty()) return
    val normalized = List(8) { idx -> palette.getOrElse(idx) { 0xFF00F5D4L } }
    updateSpriteStateWithBitmap { it.copy(paletteArgb = normalized) }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun updateSpriteName(name: String) {
    _spriteEditorState.update { it.copy(spriteName = name) }
  }

  fun toggleSpriteMirrorX() {
    _spriteEditorState.update { it.copy(mirrorX = !it.mirrorX) }
  }

  fun toggleSpriteShowGrid() {
    _spriteEditorState.update { it.copy(showGrid = !it.showGrid) }
  }

  fun toggleSpritePlayPreview() {
    _spriteEditorState.update { it.copy(isPlayingPreview = !it.isPlayingPreview) }
  }

  fun setSpritePreviewFps(fps: Int) {
    _spriteEditorState.update { it.copy(previewFps = fps.coerceIn(2, 15)) }
  }

  fun selectSpriteFrame(index: Int) {
    updateSpriteStateWithBitmap { it.copy(activeFrameIndex = index.coerceIn(0, (it.frames.size - 1).coerceAtLeast(0))) }
  }

  fun addSpriteFrame() {
    updateSpriteStateWithBitmap { s ->
      if (s.frames.size >= 8) return@updateSpriteStateWithBitmap s
      val blank = List(SpritePixelMatrixEngine.PIXEL_COUNT) { -1 }
      s.copy(frames = s.frames + listOf(blank), activeFrameIndex = s.frames.size)
    }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun duplicateSpriteFrame() {
    updateSpriteStateWithBitmap { s ->
      if (s.frames.size >= 8) return@updateSpriteStateWithBitmap s
      val copy = s.currentFrame.toList()
      s.copy(frames = s.frames + listOf(copy), activeFrameIndex = s.frames.size)
    }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun deleteSpriteFrame() {
    updateSpriteStateWithBitmap { s ->
      if (s.frames.size <= 1) return@updateSpriteStateWithBitmap s
      val mutable = s.frames.toMutableList()
      mutable.removeAt(s.activeFrameIndex)
      s.copy(frames = mutable, activeFrameIndex = (s.activeFrameIndex - 1).coerceAtLeast(0))
    }
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
  }

  fun applySpritePixelStroke(pixelIndex: Int) {
    if (pixelIndex !in 0 until SpritePixelMatrixEngine.PIXEL_COUNT) return
    val current = _spriteEditorState.value
    val frame = current.currentFrame
    when (current.activeTool) {
      SpriteToolMode.EYEDROPPER -> {
        val picked = frame[pixelIndex]
        if (picked in 0..7) {
          _spriteEditorState.update { it.copy(selectedColorSlot = picked, activeTool = SpriteToolMode.PENCIL) }
        }
      }
      SpriteToolMode.FILL -> {
        val filled = SpritePixelMatrixEngine.floodFill(frame, pixelIndex, current.selectedColorSlot)
        if (filled != frame) {
          commitSpriteFrameEdit(filled)
        }
      }
      SpriteToolMode.PENCIL, SpriteToolMode.ERASER -> {
        val value = if (current.activeTool == SpriteToolMode.PENCIL) current.selectedColorSlot else -1
        val mutable = frame.toMutableList()
        mutable[pixelIndex] = value
        if (current.mirrorX) {
          val row = pixelIndex / SpritePixelMatrixEngine.GRID_SIZE
          val col = pixelIndex % SpritePixelMatrixEngine.GRID_SIZE
          val mirrorCol = SpritePixelMatrixEngine.GRID_SIZE - 1 - col
          mutable[row * SpritePixelMatrixEngine.GRID_SIZE + mirrorCol] = value
        }
        if (mutable != frame) {
          commitSpriteFrameEdit(mutable)
        }
      }
    }
  }

  private fun commitSpriteFrameEdit(updatedFrame: List<Int>) {
    updateSpriteStateWithBitmap { s ->
      val newUndo = (s.undoStack + listOf(s.currentFrame)).takeLast(24)
      val newFrames = s.frames.toMutableList().also { it[s.activeFrameIndex] = updatedFrame }
      if (s.editingTarget == SpriteEditTarget.PLAYER_AVATAR) {
        s.copy(frames = newFrames, undoStack = newUndo, useCustomPlayerAvatarBitmap = true)
      } else {
        s.copy(frames = newFrames, undoStack = newUndo, useCustomBitmapInViewport = true)
      }
    }
  }

  fun undoSpriteEdit() {
    val stack = _spriteEditorState.value.undoStack
    if (stack.isEmpty()) return
    updateSpriteStateWithBitmap { s ->
      val restored = s.undoStack.last()
      val newFrames = s.frames.toMutableList().also { it[s.activeFrameIndex] = restored }
      s.copy(frames = newFrames, undoStack = s.undoStack.dropLast(1))
    }
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
  }

  fun clearCurrentSpriteFrame() {
    commitSpriteFrameEdit(List(SpritePixelMatrixEngine.PIXEL_COUNT) { -1 })
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
  }

  /**
   * Quantizes an imported bitmap into BOTH Frame 1 (active) AND a gently 1px-bobbed Frame 2
   * so pressing Play animates the newly sampled sprite instead of flashing a stale monster!
   */
  fun importBitmapIntoSpriteEditor(bitmap: Bitmap, nameHint: String? = null) {
    val pkmn = _selectedPokemon.value
    val extractedPalette = SpritePixelMatrixEngine.extractPaletteFromBitmap(bitmap, pkmn.primaryHex, pkmn.secondaryHex)
    val quantizedF0 = SpritePixelMatrixEngine.quantizeBitmapToIndexedGrid(bitmap, extractedPalette)
    val bobbedF1 = buildBobbedSpriteFrame(quantizedF0)
    updateSpriteStateWithBitmap { s ->
      val newFrames = s.frames.toMutableList()
      if (newFrames.size < 2) {
        newFrames.clear()
        newFrames.add(quantizedF0)
        newFrames.add(bobbedF1)
      } else {
        newFrames[0] = quantizedF0
        newFrames[1] = bobbedF1
      }
      s.copy(
        seedDexNumber = pkmn.dexNumber,
        spriteName = nameHint ?: s.spriteName,
        paletteArgb = extractedPalette,
        frames = newFrames,
        activeFrameIndex = 0,
        undoStack = (s.undoStack + listOf(s.currentFrame)).takeLast(24),
        useCustomBitmapInViewport = true,
      )
    }
    audioEngine.playSfx(StudioSfxType.ITEM_USE)
    _statusBannerMessage.value = "Quantized asset into animated 2-frame 16x16 PPU sprite & 8-color palette!"
  }

  private fun buildBobbedSpriteFrame(baseFrame: List<Int>): List<Int> {
    val grid = SpritePixelMatrixEngine.GRID_SIZE
    val shifted = MutableList(SpritePixelMatrixEngine.PIXEL_COUNT) { -1 }
    for (r in 0 until grid) {
      val srcRow = (r + 1).coerceAtMost(grid - 1)
      for (c in 0 until grid) {
        shifted[r * grid + c] = baseFrame[srcRow * grid + c]
      }
    }
    return shifted
  }

  fun loadSeedIntoSpriteEditor(pokemon: NativePokemonEntity) {
    val overridePrimary = if (pokemon.isUserModified) pokemon.primaryHex else null
    val overrideSecondary = if (pokemon.isUserModified) pokemon.secondaryHex else null
    val (pal, sampledFrames) = ProceduralCreatureRigEngine.sampleToSpriteEditor16(
      dexNumber = pokemon.dexNumber,
      customPrimaryHex = overridePrimary,
      customSecondaryHex = overrideSecondary,
    )
    updateSpriteStateWithBitmap { s ->
      s.copy(
        seedDexNumber = pokemon.dexNumber,
        spriteName = "${pokemon.name} Procedural Rig",
        activeSavedSpriteId = null,
        editingTarget = SpriteEditTarget.CREATURE,
        paletteArgb = pal,
        frames = sampledFrames,
        activeFrameIndex = 0,
        undoStack = emptyList(),
      )
    }
    _statusBannerMessage.value = "Sampled #${pokemon.dexNumber.toString().padStart(4, '0')} ${pokemon.name} procedural rig into 2-frame editable Sprite Editor!"
  }

  /**
   * Samples the active Player Trainer into SpriteEditorSection in dedicated PLAYER_AVATAR mode
   * so user edits customize the Playable Hero Avatar without affecting creature rigs.
   */
  fun editHeroInSpriteEditor(openTab: Boolean = true) {
    val hero = _playerTrainer.value
    val (hexPalette, heroFrames) = TrainerCatalogAndRigEngine.sampleTrainerToSpriteEditor16(hero)
    val argbPalette = hexPalette.map { hex ->
      SpritePixelMatrixEngine.parseHexToArgbLong(hex, 0xFF00E5FFL)
    }
    updateSpriteStateWithBitmap { s ->
      s.copy(
        seedDexNumber = 0,
        spriteName = "${hero.name} Hero Avatar",
        activeSavedSpriteId = null,
        editingTarget = SpriteEditTarget.PLAYER_AVATAR,
        paletteArgb = argbPalette,
        frames = heroFrames,
        activeFrameIndex = 0,
        undoStack = emptyList(),
        useCustomPlayerAvatarBitmap = true,
      )
    }
    if (openTab) {
      _activeTab.value = StudioWorkspaceTab.SPRITE_EDITOR
    }
    audioEngine.playSfx(StudioSfxType.ITEM_USE)
    _statusBannerMessage.value = "Loaded '${hero.name}' into Sprite Editor (Player Hero Avatar mode)!"
  }

  fun toggleUseCustomSpriteInViewport() {
    _spriteEditorState.update { it.copy(useCustomBitmapInViewport = !it.useCustomBitmapInViewport) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun toggleUseCustomPlayerAvatarBitmap() {
    val current = _spriteEditorState.value
    if (!current.useCustomPlayerAvatarBitmap && current.playerCustomSpriteBitmap == null) {
      editHeroInSpriteEditor(openTab = false)
      return
    }
    _spriteEditorState.update { it.copy(useCustomPlayerAvatarBitmap = !it.useCustomPlayerAvatarBitmap) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun applyCurrentSpriteToPlayerAvatar() {
    val s = _spriteEditorState.value
    val bmp = s.renderedPreviewBitmap ?: SpritePixelMatrixEngine.renderFrameToBitmap(
      pixels = s.currentFrame,
      paletteArgb = s.paletteArgb,
      scale = 4,
    )
    _spriteEditorState.update {
      it.copy(
        editingTarget = SpriteEditTarget.PLAYER_AVATAR,
        playerCustomSpriteBitmap = bmp,
        useCustomPlayerAvatarBitmap = true,
      )
    }
    audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
    _statusBannerMessage.value = "Applied current 16x16 pixel art to Playable Hero Avatar!"
  }

  fun saveCurrentSpriteToRoomAndCloud() {
    val s = _spriteEditorState.value
    val spriteId = s.activeSavedSpriteId ?: "spr_${UUID.randomUUID().toString().take(10)}"
    val projectKey = activePersistenceProjectKey()
    val palJson = SpritePixelMatrixEngine.serializePaletteJson(s.paletteArgb)
    val framesJson = SpritePixelMatrixEngine.serializeFramesRleJson(s.frames)
    val isHeroAvatar = s.editingTarget == SpriteEditTarget.PLAYER_AVATAR
    val cleanName = s.spriteName.trim().ifBlank {
      if (isHeroAvatar) "${_playerTrainer.value.name} Hero Avatar" else "${_selectedPokemon.value.name} Custom Rig"
    }
    val primaryHex = SpritePixelMatrixEngine.argbLongToHex(s.paletteArgb.getOrElse(0) { 0xFF00E5FF })
    val secondaryHex = SpritePixelMatrixEngine.argbLongToHex(s.paletteArgb.getOrElse(1) { 0xFFFF2A85 })

    viewModelScope.launch {
      _isSavingProject.value = true
      val entity = SavedSpriteEntity(
        id = spriteId,
        projectId = projectKey,
        name = cleanName,
        spriteSeedId = if (isHeroAvatar) 0 else s.seedDexNumber,
        paletteJson = palJson,
        framesRleJson = framesJson,
        frameCount = s.frames.size,
        updatedAtEpochMs = System.currentTimeMillis(),
      )
      withContext(Dispatchers.IO) {
        persistenceDao.upsertSavedSprite(entity)
      }
      _spriteEditorState.update {
        if (isHeroAvatar) {
          it.copy(activeSavedSpriteId = spriteId, useCustomPlayerAvatarBitmap = true)
        } else {
          it.copy(activeSavedSpriteId = spriteId, useCustomBitmapInViewport = true)
        }
      }

      val compactPayload = "RLE_SPRITE|ID:$spriteId|PAL:$primaryHex,$secondaryHex|F:${s.frames.size}|${SpritePixelMatrixEngine.encodeFrameRle(s.currentFrame)}".take(200)
      val localAsset = CustomStudioAsset(
        name = cleanName,
        category = AssetCategory.SPRITES.label,
        consoleLineage = if (isHeroAvatar) "Player Hero Avatar PPU" else _selectedPokemon.value.consoleOriginSystem,
        chipAddon = "PPU 16x16 Voxel Rig",
        spriteSeedId = (if (isHeroAvatar) 25 else s.seedDexNumber).toLong(),
        shaderFormula = compactPayload,
        projectId = projectKey,
      )
      localProjectRepository.addStudioAsset(localAsset)
      _isSavingProject.value = false
      audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
      _statusBannerMessage.value = if (isHeroAvatar) {
        "Saved Hero Avatar '$cleanName' (${s.frames.size} frames) to Room v6! Active on Overworld & Trainer Stage."
      } else {
        "Saved Creature Rig '$cleanName' (${s.frames.size} frames) to Room v6! Active in Viewport & Game Test."
      }
    }
  }

  fun loadSavedSpriteFromRoom(entity: SavedSpriteEntity) {
    val palette = SpritePixelMatrixEngine.deserializePaletteJson(entity.paletteJson)
    val isHero = entity.spriteSeedId == 0
    val frames = SpritePixelMatrixEngine.deserializeFramesRleJson(entity.framesRleJson)
      .ifEmpty { listOf(SpritePixelMatrixEngine.generateSeededFrame(entity.spriteSeedId.coerceAtLeast(1), 0)) }
    updateSpriteStateWithBitmap { s ->
      s.copy(
        seedDexNumber = entity.spriteSeedId,
        spriteName = entity.name,
        activeSavedSpriteId = entity.id,
        editingTarget = if (isHero) SpriteEditTarget.PLAYER_AVATAR else SpriteEditTarget.CREATURE,
        paletteArgb = palette,
        frames = frames,
        activeFrameIndex = 0,
        undoStack = emptyList(),
        useCustomBitmapInViewport = if (isHero) s.useCustomBitmapInViewport else true,
        useCustomPlayerAvatarBitmap = if (isHero) true else s.useCustomPlayerAvatarBitmap,
      )
    }
    audioEngine.playSfx(StudioSfxType.ITEM_USE)
    _statusBannerMessage.value = "Loaded saved sprite '${entity.name}' (${frames.size} frames)!"
  }

  fun deleteSavedSpriteFromRoom(spriteId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      persistenceDao.deleteSavedSprite(spriteId)
    }
    if (_spriteEditorState.value.activeSavedSpriteId == spriteId) {
      _spriteEditorState.update { it.copy(activeSavedSpriteId = null) }
    }
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
  }

  // =========================================================================
  // 16x16 PER-PROJECT PER-REGION MAP EDITOR + OVERWORLD + NPC INTERACTIONS
  // =========================================================================

  fun selectMapRegion(regionId: String) {
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == regionId } ?: return
    _activeMapRegionId.value = chapter.id
    viewModelScope.launch(Dispatchers.IO) {
      loadMapForRegion(activePersistenceProjectKey(), chapter.id)
    }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun paintMapTile(index: Int) {
    if (index !in 0 until MasterCanonTemplateCatalog.MAP_TILE_COUNT) return
    val brush = _selectedBrushTile.value
    val current = _mapGrid.value
    if (current.size != MasterCanonTemplateCatalog.MAP_TILE_COUNT) return
    val updated = current.toMutableList().also { it[index] = brush }
    _mapGrid.value = updated
    persistActiveMapToRoom(updated)
  }

  fun resetActiveRegionMapToDefault() {
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == _activeMapRegionId.value }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    _mapGrid.value = chapter.defaultMapTiles
    persistActiveMapToRoom(chapter.defaultMapTiles)
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
    _statusBannerMessage.value = "Restored ${chapter.regionName} custom 16x16 tilemap."
  }

  private fun persistActiveMapToRoom(tiles: List<Int>) {
    val projectKey = activePersistenceProjectKey()
    val regionId = _activeMapRegionId.value
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == regionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    viewModelScope.launch(Dispatchers.IO) {
      persistenceDao.upsertSavedMap(
        SavedMapEntity(
          mapKey = mapStorageKey(projectKey, regionId),
          projectId = projectKey,
          regionId = regionId,
          regionName = chapter.regionName,
          gridSize = MasterCanonTemplateCatalog.MAP_GRID_SIZE,
          tilesCsv = tiles.joinToString(","),
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      )
    }
  }

  fun selectMapBrush(tileType: Int) {
    _selectedBrushTile.value = tileType.coerceIn(0, 11)
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun selectGameTestRegion(regionId: String) {
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == regionId } ?: return
    _activeMapRegionId.value = chapter.id
    viewModelScope.launch(Dispatchers.IO) {
      loadMapForRegion(activePersistenceProjectKey(), chapter.id)
    }
    _gameTestState.update { s ->
      s.copy(
        activeRegionId = chapter.id,
        playerRow = chapter.spawnRow,
        playerCol = chapter.spawnCol,
        inBattle = false,
        activeDialoguePoi = null,
        showWarpGatePicker = false,
        playerAtkStage = 0,
        playerSpAStage = 0,
        enemyAtkStage = 0,
        enemySpAStage = 0,
        weather = chapter.weatherPreset,
        transitionPulseNonce = s.transitionPulseNonce + 1L,
        battleLog = (listOf("Traveled to ${chapter.regionName} (${chapter.biomeStyle.label}): ${chapter.storyLogEntry}") + s.battleLog).take(16),
      )
    }
    val regionTheme = chapter.resolveBgmTheme()
    if (_audioConsoleState.value.isBgmPlaying) {
      playResolvedSlotOrFallbackTheme(
        slotKey = LinkedPokemonAudioCatalog.regionSlotKey(chapter.id),
        defaultTheme = regionTheme,
      )
    } else {
      _audioConsoleState.update {
        it.copy(
          activeBgmTheme = regionTheme,
          activeAmbientBed = chapter.resolveAmbientBed(),
          lowHpUrgencyActive = false,
          bossClimaxActive = false,
        )
      }
      audioEngine.updateDynamicAudioState(computeDynamicAudioState())
    }
    audioEngine.playSfx(StudioSfxType.DOOR_WARP_SWOOSH)
    persistCampaignStateToRoom()
  }

  fun warpToRegion(regionId: String) {
    _gameTestState.update { it.copy(showWarpGatePicker = false) }
    selectGameTestRegion(regionId)
  }

  fun dismissWarpGatePicker() {
    _gameTestState.update { it.copy(showWarpGatePicker = false) }
  }

  fun dismissDialogueBanner() {
    _gameTestState.update { it.copy(activeDialoguePoi = null) }
  }

  fun setTimeOfDayCycle(cycle: TimeOfDayCycle) {
    _gameTestState.update {
      it.copy(
        timeOfDay = cycle,
        battleLog = (listOf("Atmospheric lighting shifted to ${cycle.label} cycle.") + it.battleLog).take(16),
      )
    }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun toggleFullRegionView() {
    _gameTestState.update { it.copy(showFullRegionView = !it.showFullRegionView) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun toggleWorldAtlas() {
    _gameTestState.update { it.copy(showWorldAtlas = !it.showWorldAtlas) }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun toggleSubZoneLabels() {
    _gameTestState.update { it.copy(showSubZoneLabels = !it.showSubZoneLabels) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun toggleViewportTrainerMode(enabled: Boolean) {
    _viewportInspectsTrainer.value = enabled
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun selectTrainerForViewport(trainer: TrainerCharacterSpec, openViewportTab: Boolean = false) {
    _selectedViewportTrainer.value = trainer
    _viewportInspectsTrainer.value = true
    if (openViewportTab) {
      _activeTab.value = StudioWorkspaceTab.FUSION_ENGINE
    }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun openHeroCustomizerInViewport() {
    _selectedViewportTrainer.value = _playerTrainer.value
    _viewportInspectsTrainer.value = true
    _activeTab.value = StudioWorkspaceTab.FUSION_ENGINE
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun updateProtagonistAppearance(transform: (TrainerAppearanceConfig) -> TrainerAppearanceConfig) {
    val updated = _playerTrainer.value.copy(appearance = transform(_playerTrainer.value.appearance))
    _playerTrainer.value = updated
    if (_selectedViewportTrainer.value.id == updated.id || _selectedViewportTrainer.value.roleCategory == TrainerRoleCategory.PROTAGONIST) {
      _selectedViewportTrainer.value = updated
    }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
    viewModelScope.launch(Dispatchers.IO) {
      val projId = _activeProjectId.value ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID
      customTrainerDao?.upsertCustomTrainer(
        CustomTrainerEntity.fromTrainerSpec(updated, projectId = projId, isPlayerAvatar = true)
      )
    }
  }

  fun updateProtagonistIdentity(name: String, title: String) {
    val cleanName = name.take(32)
    val cleanTitle = title.take(40)
    val updated = _playerTrainer.value.copy(
      name = cleanName.ifBlank { _playerTrainer.value.name },
      title = cleanTitle.ifBlank { _playerTrainer.value.title },
    )
    _playerTrainer.value = updated
    if (_selectedViewportTrainer.value.id == updated.id || _selectedViewportTrainer.value.roleCategory == TrainerRoleCategory.PROTAGONIST) {
      _selectedViewportTrainer.value = updated
    }
    viewModelScope.launch(Dispatchers.IO) {
      val projId = _activeProjectId.value ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID
      customTrainerDao?.upsertCustomTrainer(
        CustomTrainerEntity.fromTrainerSpec(updated, projectId = projId, isPlayerAvatar = true)
      )
    }
  }

  fun selectProtagonistPreset(preset: TrainerCharacterSpec) {
    val updated = preset.copy(
      teamDexIds = _gameTestState.value.activePartyDexIds.ifEmpty { preset.teamDexIds },
    )
    _playerTrainer.value = updated
    if (_viewportInspectsTrainer.value) {
      _selectedViewportTrainer.value = updated
    }
    // Let the freshly selected 1-tap preset render immediately on the overworld
    _spriteEditorState.update { it.copy(useCustomPlayerAvatarBitmap = false) }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
    _statusBannerMessage.value = "Switched Hero Avatar preset to ${updated.name} (${updated.title})!"
    viewModelScope.launch(Dispatchers.IO) {
      val projId = _activeProjectId.value ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID
      customTrainerDao?.upsertCustomTrainer(
        CustomTrainerEntity.fromTrainerSpec(updated, projectId = projId, isPlayerAvatar = true)
      )
    }
  }

  fun saveCustomTrainerToRoom(spec: TrainerCharacterSpec) {
    val projId = _activeProjectId.value ?: LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID
    val isHero = spec.id == _playerTrainer.value.id
    val saveId = if (isHero) spec.id else "custom_${spec.id}_${System.currentTimeMillis() % 10000}"
    val entity = CustomTrainerEntity.fromTrainerSpec(
      spec = spec.copy(id = saveId),
      projectId = projId,
      isPlayerAvatar = isHero,
    )
    viewModelScope.launch(Dispatchers.IO) {
      customTrainerDao?.upsertCustomTrainer(entity)
    }
    audioEngine.playSfx(StudioSfxType.LEVEL_UP)
    _statusBannerMessage.value = "Saved Trainer '${spec.name}' (${spec.appearance.outfitStyle.label}) to Room v6!"
  }

  fun deleteCustomTrainerFromRoom(trainerId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      customTrainerDao?.deleteCustomTrainer(trainerId)
    }
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
    _statusBannerMessage.value = "Removed custom Trainer from Room v6 vault."
  }

  fun dismissTrainerVsBanner() {
    _gameTestState.update { it.copy(showTrainerVsBanner = false, enemyTrainerPose = TrainerPose.BATTLE_IDLE) }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun toggleTrailingPartner() {
    _gameTestState.update { it.copy(showTrailingPartner = !it.showTrailingPartner) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun challengeTrainerArchetype(archetype: TrainerArchetype) {
    val gt = _gameTestState.value
    val trainerSpec = TrainerCatalogAndRigEngine.resolveTrainerForArchetype(
      archetype = archetype,
      regionId = gt.activeRegionId,
      seedNonce = gt.stepsTaken + battleActionCounter++,
    )
    val enemyDex = trainerSpec.teamDexIds.firstOrNull() ?: TrainerArchetypeCatalog.resolveEnemyDexForTrainer(
      archetype = archetype,
      regionId = gt.activeRegionId,
      seedNonce = gt.stepsTaken + battleActionCounter++,
    )
    triggerEncounterWithSpecificDex(
      enemyDex = enemyDex,
      isBoss = archetype.levelOffset >= 4,
      titlePrefix = trainerSpec.name,
      trainerArchetype = archetype,
      enemyTrainer = trainerSpec,
    )
  }

  fun summonWildPokemonByDex(dexNumber: Int) {
    val safeDex = dexNumber.coerceIn(1, NationalAtlasIndex.TOTAL_NATIONAL_SPECIES)
    triggerEncounterWithSpecificDex(
      enemyDex = safeDex,
      isBoss = false,
      titlePrefix = "Wild",
      trainerArchetype = null,
    )
  }

  fun addPokemonToActiveParty(dexNumber: Int) {
    val safeDex = dexNumber.coerceIn(1, NationalAtlasIndex.TOTAL_NATIONAL_SPECIES)
    val gt = _gameTestState.value
    val entity = findPokemonByDex(safeDex)
    val existingIdx = gt.activePartyDexIds.indexOf(safeDex)
    if (existingIdx >= 0) {
      switchGameTestPartySlot(existingIdx)
      return
    }
    val updatedParty = if (gt.activePartyDexIds.size < 6) {
      gt.activePartyDexIds + safeDex
    } else {
      gt.activePartyDexIds.toMutableList().also { list ->
        val slot = gt.activePartyIndex.coerceIn(0, list.lastIndex)
        list[slot] = safeDex
      }
    }
    val newIdx = updatedParty.indexOf(safeDex).coerceAtLeast(0)
    val level = gt.partyLevelMap[safeDex] ?: 50
    val maxHp = StudioViewModelHelpers.buildCombatantFromEntity(entity, level = level).maxHp()
    audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
    playPokemonCry(entity)
    _gameTestState.update {
      it.copy(
        activePartyDexIds = updatedParty,
        activePartyIndex = newIdx,
        partyLevelMap = it.partyLevelMap + (safeDex to level),
        partyCurrentHpMap = it.partyCurrentHpMap + (safeDex to maxHp),
        activeGimmick = BattleGimmickMode.NONE,
        battleLog = (listOf("Recruited #${safeDex.toString().padStart(4, '0')} ${entity.name} (Lv.$level) into Active Party!") + it.battleLog).take(16),
      )
    }
    markAtlasSeenOrBattled(safeDex, seen = true, battled = false)
    persistCampaignStateToRoom()
  }

  fun movePlayerOnOverworld(dRow: Int, dCol: Int) {
    val gt = _gameTestState.value
    if (gt.inBattle) return
    val gridSize = MasterCanonTemplateCatalog.MAP_GRID_SIZE
    val tiles = _mapGrid.value
    val moveDir = when {
      dRow < 0 -> MoveDirection.UP
      dRow > 0 -> MoveDirection.DOWN
      dCol < 0 -> MoveDirection.LEFT
      else -> MoveDirection.RIGHT
    }
    val (newCol, newRow) = UniversalGameFeelEngine.resolveStepWithCornerCorrection(
      x = gt.playerCol,
      y = gt.playerRow,
      direction = moveDir,
      gridSize = gridSize,
      tiles = tiles,
    )
    if (newRow == gt.playerRow && newCol == gt.playerCol) {
      // Still rotate Trainer facing direction on bumped tile for crisp RPG feel
      _gameTestState.update { it.copy(playerFacing = moveDir) }
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      return
    }
    val landedTile = tiles.getOrElse(newRow * gridSize + newCol) { 0 }
    when (landedTile) {
      1, 9 -> audioEngine.playSfx(StudioSfxType.GRASS_RUSTLE)
      5, 11 -> audioEngine.playSfx(StudioSfxType.STEP_CRYSTAL)
      3, 7, 8 -> audioEngine.playSfx(StudioSfxType.STEP_STONE)
      else -> audioEngine.playSfx(StudioSfxType.STEP_GRASS)
    }

    val newSteps = gt.stepsTaken + 1
    _gameTestState.update {
      it.copy(
        prevPlayerRow = gt.playerRow,
        prevPlayerCol = gt.playerCol,
        playerRow = newRow,
        playerCol = newCol,
        playerFacing = moveDir,
        playerWalkStep = it.playerWalkStep + 1,
        stepsTaken = newSteps,
        activeDialoguePoi = null,
      )
    }
    persistCampaignStateToRoom()

    when (landedTile) {
      5 -> triggerManualEncounter(isBoss = true)
      8 -> healFullParty()
      11 -> {
        audioEngine.playSfx(StudioSfxType.DOOR_WARP_SWOOSH)
        _gameTestState.update {
          it.copy(
            showWarpGatePicker = true,
            battleLog = (listOf("Stepped onto Region Warp Gate! Choose a connected region to travel.") + it.battleLog).take(16),
          )
        }
      }
      1, 9 -> {
        if (newSteps % 3 == 0) {
          triggerManualEncounter(isBoss = false)
        }
      }
    }
  }

  /**
   * "A — Interact" action on the 16x16 Overworld:
   * Checks current & 4-cardinal adjacent tiles for NPCs / Landmarks, Healing Plazas,
   * Prism Sanctuaries, or Region Warp Gates.
   */
  fun interactAtCurrentPosition() {
    val gt = _gameTestState.value
    if (gt.inBattle) return
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == gt.activeRegionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    val gridSize = MasterCanonTemplateCatalog.MAP_GRID_SIZE
    val tiles = _mapGrid.value

    // 1. Check same tile or adjacent tile for an NPC / POI
    val nearbyPoi = chapter.pointsOfInterest.firstOrNull { poi ->
      abs(poi.col - gt.playerCol) + abs(poi.row - gt.playerRow) <= 1
    }
    if (nearbyPoi != null) {
      audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
      if (nearbyPoi.interactionKind == PoiInteractionKind.HEALER_OR_LORE) {
        healFullParty()
      }
      _gameTestState.update {
        it.copy(
          activeDialoguePoi = nearbyPoi,
          battleLog = (listOf("${nearbyPoi.name}: \"${nearbyPoi.dialogue}\"") + it.battleLog).take(16),
        )
      }
      return
    }

    // 2. Check current or adjacent special tiles (Healing Plaza=8, Prism Sanctuary=5, Warp Gate=11)
    val checkCoords = listOf(
      gt.playerCol to gt.playerRow,
      (gt.playerCol + 1).coerceAtMost(gridSize - 1) to gt.playerRow,
      (gt.playerCol - 1).coerceAtLeast(0) to gt.playerRow,
      gt.playerCol to (gt.playerRow + 1).coerceAtMost(gridSize - 1),
      gt.playerCol to (gt.playerRow - 1).coerceAtLeast(0),
    )
    val foundTile = checkCoords.map { (c, r) -> tiles.getOrElse(r * gridSize + c) { 0 } }
    when {
      8 in foundTile -> healFullParty()
      5 in foundTile -> triggerManualEncounter(isBoss = true)
      11 in foundTile -> {
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        _gameTestState.update { it.copy(showWarpGatePicker = true) }
      }
      else -> {
        val currentTile = tiles.getOrElse(gt.playerRow * gridSize + gt.playerCol) { 0 }
        val tileName = MasterCanonTemplateCatalog.tileLegendLabels.firstOrNull { it.first == currentTile }?.second ?: "Open Path"
        audioEngine.playSfx(StudioSfxType.UI_HOVER)
        _gameTestState.update {
          it.copy(
            battleLog = (listOf("Inspected ($tileName) at [${gt.playerCol}, ${gt.playerRow}] in ${chapter.regionName}. Step near an NPC marker or Sanctuary to interact!") + it.battleLog).take(16),
          )
        }
      }
    }
  }

  fun triggerPoiBattle(poi: RegionPointOfInterest) {
    val regionId = _gameTestState.value.activeRegionId
    val npcTrainer = TrainerCatalogAndRigEngine.resolveTrainerForPoi(poi, regionId)
    val archetype = poi.trainerArchetypeId?.let { TrainerArchetypeCatalog.findById(it) }
    _gameTestState.update { it.copy(activeDialoguePoi = null) }
    val isRival = poi.interactionKind == PoiInteractionKind.RIVAL_OR_CHALLENGER
    val leadDex = poi.battleDexSeed ?: npcTrainer.teamDexIds.firstOrNull() ?: 25
    val team = if (poi.battleDexSeed != null && !npcTrainer.teamDexIds.contains(poi.battleDexSeed)) {
      (listOf(poi.battleDexSeed) + npcTrainer.teamDexIds).take(6)
    } else {
      npcTrainer.teamDexIds.ifEmpty { listOf(leadDex) }
    }
    triggerEncounterWithSpecificDex(
      enemyDex = team.first(),
      isBoss = isRival,
      titlePrefix = npcTrainer.name,
      trainerArchetype = archetype,
      enemyTrainer = npcTrainer.copy(teamDexIds = team),
    )
  }

  fun triggerManualEncounter(isBoss: Boolean) {
    val gt = _gameTestState.value
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == gt.activeRegionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    if (isBoss) {
      val bossTrainer = TrainerCatalogAndRigEngine.resolveBossTrainerForRegion(chapter.id)
      val bossArchetype = chapter.regionalTrainerClassIds.lastOrNull()?.let { TrainerArchetypeCatalog.findById(it) }
      triggerEncounterWithSpecificDex(
        enemyDex = bossTrainer.teamDexIds.firstOrNull() ?: chapter.encounterPoolDexIds.lastOrNull() ?: 384,
        isBoss = true,
        titlePrefix = bossTrainer.name,
        trainerArchetype = bossArchetype,
        enemyTrainer = bossTrainer,
      )
      return
    }
    val fullRegionalPool = NationalAtlasIndex.dexPoolForRegion(chapter.id)
    val pool = (chapter.encounterPoolDexIds + fullRegionalPool).distinct().ifEmpty { listOf(25, 94, 384) }
    val enemyDex = pool[abs(gt.stepsTaken * 7 + battleActionCounter++ * 13) % pool.size]
    triggerEncounterWithSpecificDex(enemyDex, isBoss = false, titlePrefix = "Wild", trainerArchetype = null, enemyTrainer = null)
  }

  private fun triggerEncounterWithSpecificDex(
    enemyDex: Int,
    isBoss: Boolean,
    titlePrefix: String,
    trainerArchetype: TrainerArchetype? = null,
    enemyTrainer: TrainerCharacterSpec? = null,
  ) {
    val gt = _gameTestState.value
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == gt.activeRegionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    val enemyParty = enemyTrainer?.teamDexIds?.takeIf { it.isNotEmpty() } ?: listOf(enemyDex)
    val activeEnemyDex = enemyParty.first()
    val enemyEntity = findPokemonByDex(activeEnemyDex)
    val baseEnemyLevel = if (isBoss) 55 else 46
    val enemyLevel = (baseEnemyLevel + (trainerArchetype?.levelOffset ?: 0)).coerceIn(5, 100)
    val preferredGimmick = enemyTrainer?.preferredGimmick ?: trainerArchetype?.preferredGimmick ?: BattleGimmickMode.NONE
    val initialMaxHpMap = enemyParty.associateWith { dex ->
      val e = findPokemonByDex(dex)
      val isAceSlot = dex == enemyParty.last() && enemyParty.size == 1
      StudioViewModelHelpers.buildCombatantFromEntity(
        entity = e,
        level = enemyLevel,
        gimmick = if (isAceSlot) preferredGimmick else BattleGimmickMode.NONE,
      ).maxHp()
    }
    val initialCurHpMap = initialMaxHpMap.toMap()
    val activeSlotGimmick = TrainerBattleAiEngine.resolveGimmickForEnemySlot(
      preferredGimmick = preferredGimmick,
      partyDexIds = enemyParty,
      activeIndex = 0,
      hpMap = initialCurHpMap,
    )
    val activeMaxHp = initialMaxHpMap[activeEnemyDex] ?: 140

    val leadEntity = findPokemonByDex(gt.activeLeadDexId)
    val leadLevel = gt.levelFor(leadEntity.dexNumber)
    val leadSnap = StudioViewModelHelpers.buildCombatantFromEntity(
      entity = leadEntity,
      level = leadLevel,
      gimmick = BattleGimmickMode.NONE,
      heldItemId = gt.heldItemsMap[leadEntity.dexNumber].orEmpty(),
    )
    val existingLeadHp = gt.partyCurrentHpMap[leadEntity.dexNumber]?.takeIf { it > 0 } ?: leadSnap.maxHp()
    val updatedHpMap = gt.partyCurrentHpMap + (leadEntity.dexNumber to existingLeadHp.coerceAtMost(leadSnap.maxHp()))

    val resolvedWeather = enemyTrainer?.preferredWeather?.takeIf { it != WeatherCondition.CLEAR }
      ?: trainerArchetype?.preferredWeather?.takeIf { it != WeatherCondition.CLEAR }
      ?: chapter.weatherPreset

    val isTrainerOrBoss = isBoss || trainerArchetype != null || enemyTrainer != null
    audioEngine.playSfx(if (isTrainerOrBoss) StudioSfxType.TRAINER_EYE_CONTACT else StudioSfxType.ENCOUNTER_STING)
    playPokemonCry(enemyEntity)
    val battleTheme = resolveBattleBgmTheme(chapter, isBoss, trainerArchetype, enemyTrainer)

    markAtlasSeenOrBattled(activeEnemyDex, seen = true, battled = false)

    val introLogs = buildList {
      if (enemyTrainer != null) {
        add("${enemyTrainer.name} (${enemyTrainer.title}) [${enemyParty.size} Partners]: \"${enemyTrainer.introQuote}\"")
      } else if (trainerArchetype != null) {
        add("${trainerArchetype.className} [${trainerArchetype.aiTactic.label}]: \"${trainerArchetype.introQuote}\"")
      }
      add("$titlePrefix sent ${enemyEntity.name} (#${activeEnemyDex.toString().padStart(4, '0')} • Lv.$enemyLevel) in ${chapter.regionName}!")
    }

    _gameTestState.update {
      it.copy(
        inBattle = true,
        turnNumber = 1,
        partyCurrentHpMap = updatedHpMap,
        playerAtkStage = 0,
        playerSpAStage = 0,
        enemyAtkStage = 0,
        enemySpAStage = 0,
        enemyDexId = activeEnemyDex,
        enemyLevel = enemyLevel,
        enemyCurrentHp = activeMaxHp,
        enemyMaxHp = activeMaxHp,
        enemyStatus = StatusCondition.HEALTHY,
        isBossEncounter = isBoss,
        activeTrainerClass = enemyTrainer?.name ?: trainerArchetype?.className,
        activeTrainerAiTactic = enemyTrainer?.aiTactic ?: trainerArchetype?.aiTactic,
        activeTrainerGimmick = activeSlotGimmick,
        activeTrainerDefeatQuote = enemyTrainer?.defeatQuote ?: trainerArchetype?.defeatQuote,
        activeEnemyTrainer = enemyTrainer,
        enemyPartyDexIds = if (enemyTrainer != null) enemyParty else emptyList(),
        enemyPartyIndex = 0,
        enemyPartyCurrentHpMap = if (enemyTrainer != null) initialCurHpMap else emptyMap(),
        enemyPartyMaxHpMap = if (enemyTrainer != null) initialMaxHpMap else emptyMap(),
        showTrainerVsBanner = enemyTrainer != null,
        enemyTrainerPose = TrainerPose.CAPSULE_THROW,
        activeGimmick = BattleGimmickMode.NONE,
        activeDialoguePoi = null,
        showWarpGatePicker = false,
        weather = resolvedWeather,
        transitionPulseNonce = it.transitionPulseNonce + 1L,
        battleLog = (introLogs + it.battleLog).take(16),
      )
    }
    if (_audioConsoleState.value.isBgmPlaying) {
      val battleSlot = LinkedPokemonAudioCatalog.resolveBattleSlotKey(
        isChampion = battleTheme == BgmThemeId.CHAMPION_CONVERGENCE,
        isBossOrGym = isBoss || battleTheme == BgmThemeId.GYM_TRIAL,
        isVillain = battleTheme == BgmThemeId.TEAM_MONOCHROME,
        isRival = battleTheme == BgmThemeId.RIVAL_KAEL,
        isTrainer = isTrainerOrBoss,
      )
      playResolvedSlotOrFallbackTheme(slotKey = battleSlot, defaultTheme = battleTheme)
    } else {
      _audioConsoleState.update { it.copy(activeBgmTheme = battleTheme) }
      syncDynamicAudioLayerForCurrentState()
    }
  }

  /**
   * Scales current HP proportionally via CanonBattleResolver.scaleHpProportionally instead of resetting to full HP!
   */
  fun toggleGameTestGimmick(targetGimmick: BattleGimmickMode) {
    val gt = _gameTestState.value
    val nextGimmick = if (gt.activeGimmick == targetGimmick) BattleGimmickMode.NONE else targetGimmick
    val lead = findPokemonByDex(gt.activeLeadDexId)
    val leadLevel = gt.levelFor(lead.dexNumber)
    val held = gt.heldItemsMap[lead.dexNumber].orEmpty()
    val oldMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
      lead, level = leadLevel, gimmick = gt.activeGimmick, teraType = gt.teraType, heldItemId = held,
    ).maxHp()
    val newMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
      lead, level = leadLevel, gimmick = nextGimmick, teraType = gt.teraType, heldItemId = held,
    ).maxHp()
    val currentHp = gt.partyCurrentHpMap[lead.dexNumber] ?: oldMaxHp
    val scaledHp = CanonBattleResolver.scaleHpProportionally(currentHp, oldMaxHp, newMaxHp)

    audioEngine.playSfx(if (nextGimmick == BattleGimmickMode.NONE) StudioSfxType.UI_CANCEL else StudioSfxType.STAT_BOOST)
    _gameTestState.update {
      it.copy(
        activeGimmick = nextGimmick,
        partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to scaledHp),
        battleLog = (listOf("${lead.name} shifted resonance to ${nextGimmick.displayName} (HP scaled: $scaledHp/$newMaxHp).") + it.battleLog).take(16),
      )
    }
  }

  fun setGameTestTeraType(type: PokemonType) {
    _gameTestState.update { it.copy(teraType = type) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun setGameTestWeather(weather: WeatherCondition) {
    _gameTestState.update { it.copy(weather = weather) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun setGameTestTerrain(terrain: TerrainCondition) {
    _gameTestState.update { it.copy(terrain = terrain) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun toggleGameTestBag(open: Boolean? = null) {
    _gameTestState.update { it.copy(isBagOpen = open ?: !it.isBagOpen) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun selectBagCategory(category: String) {
    _gameTestState.update { it.copy(selectedBagCategory = category) }
  }

  fun switchGameTestPartySlot(index: Int) {
    val gt = _gameTestState.value
    if (index !in gt.activePartyDexIds.indices || index == gt.activePartyIndex) return
    val newLead = findPokemonByDex(gt.activePartyDexIds[index])
    val newLevel = gt.levelFor(newLead.dexNumber)
    val newMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(newLead, level = newLevel).maxHp()
    val existingHp = gt.partyCurrentHpMap[newLead.dexNumber] ?: newMaxHp
    if (existingHp <= 0) {
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      _statusBannerMessage.value = "${newLead.name} has fainted! Use a Revive or Healing Plaza first."
      return
    }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
    playPokemonCry(newLead)
    _gameTestState.update {
      it.copy(
        activePartyIndex = index,
        activeGimmick = BattleGimmickMode.NONE,
        playerAtkStage = 0,
        playerSpAStage = 0,
        partyCurrentHpMap = it.partyCurrentHpMap + (newLead.dexNumber to existingHp.coerceIn(1, newMaxHp)),
        battleLog = (listOf("Go! ${newLead.name} (Lv.$newLevel) entered the Resonance field!") + it.battleLog).take(16),
      )
    }
    syncDynamicAudioLayerForCurrentState()
  }

  /**
   * Bug-fixed Turn Resolver:
   * - Picks enemy move first and passes defenderMovePriority into CanonBattleResolver.resolveTurn().
   * - Honors attackerActsFirst (faster / higher priority combatant strikes first).
   * - Applies counterShieldChipRecoil and Weakness Policy (+2 Atk / +2 SpA stages persisted across turns).
   * - Auto-switches to next conscious party member on faint; only returns to Healing Bay when ALL party members faint.
   */
  fun executePlayerBattleMove(move: BattleMoveSpec) {
    val gt = _gameTestState.value
    if (!gt.inBattle) return

    val playerEntity = findPokemonByDex(gt.activeLeadDexId)
    val enemyEntity = findPokemonByDex(gt.enemyDexId)
    val playerLevel = gt.levelFor(playerEntity.dexNumber)
    val playerHeld = gt.heldItemsMap[playerEntity.dexNumber].orEmpty()
    val playerStatus = gt.partyStatusMap[playerEntity.dexNumber] ?: StatusCondition.HEALTHY

    var pAtkStage = gt.playerAtkStage
    var pSpAStage = gt.playerSpAStage
    var eAtkStage = gt.enemyAtkStage
    var eSpAStage = gt.enemySpAStage

    fun currentPlayerSnap(hp: Int, maxHp: Int) = StudioViewModelHelpers.buildCombatantFromEntity(
      entity = playerEntity,
      level = playerLevel,
      gimmick = gt.activeGimmick,
      teraType = gt.teraType,
      status = playerStatus,
      heldItemId = playerHeld,
      stages = StatStages(atk = pAtkStage, spA = pSpAStage),
      bondGauge = gt.bondGauge,
    ).copy(currentHpPercent = (hp * 100 / maxHp.coerceAtLeast(1)).coerceIn(1, 100))

    fun currentEnemySnap(hp: Int, maxHp: Int) = StudioViewModelHelpers.buildCombatantFromEntity(
      entity = enemyEntity,
      level = gt.enemyLevel,
      gimmick = gt.activeTrainerGimmick,
      status = gt.enemyStatus,
      stages = StatStages(atk = eAtkStage, spA = eSpAStage),
    ).copy(currentHpPercent = (hp * 100 / maxHp.coerceAtLeast(1)).coerceIn(1, 100))

    val basePlayerSnap = StudioViewModelHelpers.buildCombatantFromEntity(
      entity = playerEntity,
      level = playerLevel,
      gimmick = gt.activeGimmick,
      teraType = gt.teraType,
      status = playerStatus,
      heldItemId = playerHeld,
      stages = StatStages(atk = pAtkStage, spA = pSpAStage),
      bondGauge = gt.bondGauge,
    )
    val playerMaxHp = basePlayerSnap.maxHp()
    var playerHp = (gt.partyCurrentHpMap[playerEntity.dexNumber] ?: playerMaxHp).coerceIn(1, playerMaxHp)
    var enemyHp = gt.enemyCurrentHp.coerceIn(1, gt.enemyMaxHp)

    val enemyMoves = StudioViewModelHelpers.buildMovesetForPokemon(
      enemyEntity,
      StudioViewModelHelpers.parsePokemonType(enemyEntity.primaryType),
    )
    val enemyMove = when (gt.activeTrainerAiTactic) {
      TrainerAiTactic.AGGRESSIVE_SWEEPER, TrainerAiTactic.GIMMICK_ACE -> {
        enemyMoves.maxByOrNull { candidate ->
          CanonBattleResolver.resolveTurn(
            attacker = currentEnemySnap(enemyHp, gt.enemyMaxHp),
            defender = currentPlayerSnap(playerHp, playerMaxHp),
            move = candidate,
            field = BattleTurnField(weather = gt.weather, terrain = gt.terrain),
          ).maxDamage
        } ?: enemyMoves.first()
      }
      TrainerAiTactic.STATUS_TACTICIAN -> enemyMoves[(gt.turnNumber + 1) % enemyMoves.size]
      else -> enemyMoves[gt.turnNumber % enemyMoves.size]
    }

    val field = BattleTurnField(
      weather = gt.weather,
      terrain = gt.terrain,
      speedTieSeed = gt.turnNumber + battleActionCounter++,
    )

    val orderPreview = CanonBattleResolver.resolveTurn(
      attacker = currentPlayerSnap(playerHp, playerMaxHp),
      defender = currentEnemySnap(enemyHp, gt.enemyMaxHp),
      move = move,
      field = field,
      defenderMovePriority = enemyMove.priority,
    )
    val playerGoesFirst = orderPreview.attackerActsFirst

    val logs = mutableListOf<String>()
    var lastSeverity = 1
    var lastAttackerWasPlayer = true

    fun executePlayerStrike() {
      val result = CanonBattleResolver.resolveTurn(
        attacker = currentPlayerSnap(playerHp, playerMaxHp),
        defender = currentEnemySnap(enemyHp, gt.enemyMaxHp),
        move = move,
        field = field,
        defenderMovePriority = enemyMove.priority,
      )
      val dealt = if (result.isBlockedByTerrain || result.typeEffectiveness == 0f) {
        0
      } else {
        ((result.minDamage + result.maxDamage) / 2).coerceAtLeast(1)
      }
      enemyHp = (enemyHp - dealt).coerceAtLeast(if (result.focusSashTriggered) 1 else 0)
      if (result.lifeOrbRecoil > 0) {
        playerHp = (playerHp - result.lifeOrbRecoil).coerceAtLeast(0)
      }
      if (result.counterShieldChipRecoil > 0) {
        playerHp = (playerHp - result.counterShieldChipRecoil).coerceAtLeast(0)
      }
      if (result.weaknessPolicyTriggered && enemyHp > 0) {
        eAtkStage = (eAtkStage + 2).coerceAtMost(6)
        eSpAStage = (eSpAStage + 2).coerceAtMost(6)
        logs.add("Foe ${enemyEntity.name}'s Weakness Policy raised Atk & SpA (+2)!")
      }
      lastSeverity = when {
        result.typeEffectiveness >= 2f -> 2
        result.typeEffectiveness == 0f || result.typeEffectiveness < 1f -> 3
        else -> 1
      }
      lastAttackerWasPlayer = true
      audioEngine.playSfx(
        when (lastSeverity) {
          2 -> StudioSfxType.HIT_HEAVY_CRIT
          3 -> StudioSfxType.HIT_RESISTED
          else -> StudioSfxType.HIT_LIGHT
        }
      )
      val effTag = when {
        result.isBlockedByTerrain -> "Blocked by Psychic Terrain!"
        result.typeEffectiveness == 0f -> "No effect!"
        result.typeEffectiveness >= 2f -> "Super Effective (${result.typeEffectiveness}x)!"
        result.typeEffectiveness < 1f -> "Resisted (${result.typeEffectiveness}x)."
        else -> "Clean hit."
      }
      logs.add("${playerEntity.name} used ${move.name} [${result.resolvedMoveType.displayName}] for $dealt dmg! $effTag")
      if (result.lifeOrbRecoil > 0) logs.add("${playerEntity.name} took ${result.lifeOrbRecoil} Life Orb recoil.")
      if (result.counterShieldChipRecoil > 0) logs.add("Counter-Shield deflected ${result.counterShieldChipRecoil} chip recoil!")
    }

    fun executeEnemyStrike() {
      val enemyResult = CanonBattleResolver.resolveTurn(
        attacker = currentEnemySnap(enemyHp, gt.enemyMaxHp),
        defender = currentPlayerSnap(playerHp, playerMaxHp),
        move = enemyMove,
        field = field,
        defenderMovePriority = move.priority,
      )
      val enemyDealt = if (enemyResult.isBlockedByTerrain || enemyResult.typeEffectiveness == 0f) {
        0
      } else {
        ((enemyResult.minDamage + enemyResult.maxDamage) / 2).coerceAtLeast(1)
      }
      playerHp = (playerHp - enemyDealt).coerceAtLeast(if (enemyResult.focusSashTriggered) 1 else 0)
      if (enemyResult.counterShieldChipRecoil > 0) {
        enemyHp = (enemyHp - enemyResult.counterShieldChipRecoil).coerceAtLeast(0)
        logs.add("${playerEntity.name}'s Counter-Shield dealt ${enemyResult.counterShieldChipRecoil} chip recoil!")
      }
      logs.add("Foe ${enemyEntity.name} used ${enemyMove.name} for $enemyDealt dmg!")
      if (enemyResult.focusSashTriggered) {
        logs.add("${playerEntity.name} hung on with Focus Sash (1 HP)!")
      }
      if (enemyResult.weaknessPolicyTriggered && playerHp > 0) {
        pAtkStage = (pAtkStage + 2).coerceAtMost(6)
        pSpAStage = (pSpAStage + 2).coerceAtMost(6)
        audioEngine.playSfx(StudioSfxType.STAT_BOOST)
        logs.add("${playerEntity.name}'s Weakness Policy triggered! Atk +2, SpA +2!")
      }
      lastAttackerWasPlayer = false
    }

    if (playerGoesFirst) {
      executePlayerStrike()
      if (enemyHp > 0 && playerHp > 0) {
        executeEnemyStrike()
      }
    } else {
      logs.add("Foe ${enemyEntity.name} moved first!")
      executeEnemyStrike()
      if (playerHp > 0 && enemyHp > 0) {
        executePlayerStrike()
      }
    }

    markAtlasSeenOrBattled(enemyEntity.dexNumber, seen = true, battled = true)

    // Enemy faint -> Multi-Creature Trainer Next-Partner Send-Out OR Full Victory!
    if (enemyHp <= 0) {
      val updatedEnemyHpMap = if (gt.enemyPartyDexIds.isNotEmpty()) {
        gt.enemyPartyCurrentHpMap + (enemyEntity.dexNumber to 0)
      } else {
        gt.enemyPartyCurrentHpMap
      }
      val playerLeadType = StudioViewModelHelpers.parsePokemonType(playerEntity.primaryType)
      val nextEnemyIdx = if (gt.enemyPartyDexIds.size > 1) {
        TrainerBattleAiEngine.chooseNextConsciousIndex(
          partyDexIds = gt.enemyPartyDexIds,
          currentIndex = gt.enemyPartyIndex,
          hpMap = updatedEnemyHpMap,
          playerPrimaryType = playerLeadType,
          resolveTypes = { dex ->
            val e = findPokemonByDex(dex)
            StudioViewModelHelpers.parsePokemonType(e.primaryType) to
              e.secondaryType.takeIf { it.isNotBlank() }?.let { StudioViewModelHelpers.parsePokemonType(it) }
          },
        )
      } else {
        null
      }

      if (nextEnemyIdx != null) {
        val nextDex = gt.enemyPartyDexIds[nextEnemyIdx]
        val nextEnemyEntity = findPokemonByDex(nextDex)
        val nextMaxHp = gt.enemyPartyMaxHpMap[nextDex] ?: StudioViewModelHelpers.buildCombatantFromEntity(
          nextEnemyEntity, level = gt.enemyLevel,
        ).maxHp()
        val nextCurHp = (updatedEnemyHpMap[nextDex] ?: nextMaxHp).coerceIn(1, nextMaxHp)
        val nextGimmick = TrainerBattleAiEngine.resolveGimmickForEnemySlot(
          preferredGimmick = gt.activeEnemyTrainer?.preferredGimmick ?: gt.activeTrainerGimmick,
          partyDexIds = gt.enemyPartyDexIds,
          activeIndex = nextEnemyIdx,
          hpMap = updatedEnemyHpMap,
        )
        audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
        playPokemonCry(nextEnemyEntity)
        logs.add("Foe ${enemyEntity.name} fainted!")
        gt.activeEnemyTrainer?.let { trainer ->
          logs.add("${trainer.name}: \"${trainer.switchQuote}\"")
        }
        logs.add(
          "${gt.activeTrainerClass ?: "Trainer"} sent out ${nextEnemyEntity.name} (Lv.${gt.enemyLevel})" +
            if (nextGimmick != BattleGimmickMode.NONE) " with ${nextGimmick.displayName}!" else "!"
        )
        markAtlasSeenOrBattled(nextDex, seen = true, battled = false)
        _gameTestState.update {
          it.copy(
            turnNumber = it.turnNumber + 1,
            enemyDexId = nextDex,
            enemyCurrentHp = nextCurHp,
            enemyMaxHp = nextMaxHp,
            enemyStatus = StatusCondition.HEALTHY,
            enemyAtkStage = 0,
            enemySpAStage = 0,
            enemyPartyIndex = nextEnemyIdx,
            enemyPartyCurrentHpMap = updatedEnemyHpMap,
            activeTrainerGimmick = nextGimmick,
            showTrainerVsBanner = false,
            enemyTrainerPose = TrainerPose.CAPSULE_THROW,
            partyCurrentHpMap = it.partyCurrentHpMap + (playerEntity.dexNumber to playerHp.coerceAtLeast(1)),
            battleLog = (logs.reversed() + it.battleLog).take(16),
            lastEventNonce = it.lastEventNonce + 1L,
            lastHitSeverity = lastSeverity,
            lastAttackerWasPlayer = true,
          )
        }
        syncDynamicAudioLayerForCurrentState()
        return
      }

      audioEngine.playSfx(StudioSfxType.LEVEL_UP)
      logs.add("${enemyEntity.name} fainted! Victory in ${gt.turnNumber} turn(s)!")
      if (!gt.activeTrainerDefeatQuote.isNullOrBlank()) {
        logs.add("${gt.activeTrainerClass ?: "Trainer"}: \"${gt.activeTrainerDefeatQuote}\"")
      }
      if (gt.isBossEncounter) {
        val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == gt.activeRegionId }
        if (chapter != null) {
          completeCampaignChapter(chapter)
          logs.add("Recovered Harmonic Shard for ${chapter.regionName}!")
        }
      }
      if (_audioConsoleState.value.isBgmPlaying) {
        playBgmTheme(BgmThemeId.VICTORY_FANFARE)
      }
      _gameTestState.update {
        it.copy(
          inBattle = false,
          enemyCurrentHp = 0,
          activeTrainerClass = null,
          activeTrainerAiTactic = null,
          activeTrainerGimmick = BattleGimmickMode.NONE,
          activeTrainerDefeatQuote = null,
          activeEnemyTrainer = null,
          enemyPartyDexIds = emptyList(),
          enemyPartyIndex = 0,
          enemyPartyCurrentHpMap = emptyMap(),
          enemyPartyMaxHpMap = emptyMap(),
          showTrainerVsBanner = false,
          enemyTrainerPose = TrainerPose.BATTLE_IDLE,
          playerAtkStage = 0,
          playerSpAStage = 0,
          enemyAtkStage = 0,
          enemySpAStage = 0,
          partyCurrentHpMap = it.partyCurrentHpMap + (playerEntity.dexNumber to playerHp.coerceAtLeast(1)),
          battleLog = (logs.reversed() + it.battleLog).take(16),
          lastEventNonce = it.lastEventNonce + 1L,
          lastHitSeverity = lastSeverity,
          lastAttackerWasPlayer = true,
        )
      }
      syncDynamicAudioLayerForCurrentState()
      return
    }

    // Leftovers end-of-turn recovery if alive
    if (playerHp in 1 until playerMaxHp) {
      val leftoversHeal = CanonBattleResolver.computeEndOfTurnLeftoversHeal(basePlayerSnap)
      if (leftoversHeal > 0) {
        playerHp = (playerHp + leftoversHeal).coerceAtMost(playerMaxHp)
        logs.add("${playerEntity.name} restored $leftoversHeal HP via Leftovers.")
      }
    }

    var updatedHpMap = gt.partyCurrentHpMap + (playerEntity.dexNumber to playerHp)
    var nextPartyIndex = gt.activePartyIndex
    var nextGimmick = gt.activeGimmick
    var stillInBattle = true

    // Auto-switch to next conscious party member on faint; only blackout when entire party is at 0 HP
    if (playerHp <= 0) {
      logs.add("${playerEntity.name} fainted!")
      val nextConsciousIdx = gt.activePartyDexIds.indices.firstOrNull { idx ->
        if (idx == gt.activePartyIndex) return@firstOrNull false
        val dex = gt.activePartyDexIds[idx]
        val memberHp = updatedHpMap[dex]
        memberHp == null || memberHp > 0
      }
      if (nextConsciousIdx != null) {
        val replacement = findPokemonByDex(gt.activePartyDexIds[nextConsciousIdx])
        val repMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
          replacement, level = gt.levelFor(replacement.dexNumber),
        ).maxHp()
        val repHp = updatedHpMap[replacement.dexNumber] ?: repMaxHp
        updatedHpMap = updatedHpMap + (replacement.dexNumber to repHp.coerceIn(1, repMaxHp))
        nextPartyIndex = nextConsciousIdx
        nextGimmick = BattleGimmickMode.NONE
        pAtkStage = 0
        pSpAStage = 0
        playPokemonCry(replacement)
        logs.add("Auto-sent ${replacement.name} to continue the battle!")
      } else {
        logs.add("All party partners fainted! Returned to Prism Healing Plaza.")
        updatedHpMap = gt.activePartyDexIds.associateWith { dex ->
          val e = findPokemonByDex(dex)
          StudioViewModelHelpers.buildCombatantFromEntity(e, level = gt.levelFor(dex)).maxHp()
        }
        nextPartyIndex = 0
        nextGimmick = BattleGimmickMode.NONE
        pAtkStage = 0
        pSpAStage = 0
        eAtkStage = 0
        eSpAStage = 0
        stillInBattle = false
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
      }
    }

    // Tactical Mid-Battle AI Switching for Multi-Creature Trainers when heavily disadvantaged
    var finalEnemyDex = gt.enemyDexId
    var finalEnemyHp = enemyHp
    var finalEnemyMaxHp = gt.enemyMaxHp
    var finalEnemyPartyIdx = gt.enemyPartyIndex
    var finalEnemyPartyHpMap = if (gt.enemyPartyDexIds.isNotEmpty()) {
      gt.enemyPartyCurrentHpMap + (enemyEntity.dexNumber to enemyHp)
    } else {
      gt.enemyPartyCurrentHpMap
    }
    var finalEnemyPose = TrainerPose.BATTLE_IDLE
    if (stillInBattle && gt.enemyPartyDexIds.size > 1 && enemyHp > 0) {
      val leadType = StudioViewModelHelpers.parsePokemonType(playerEntity.primaryType)
      val tacticalSwitchIdx = TrainerBattleAiEngine.chooseTacticalMidBattleSwitchIndex(
        tactic = gt.activeTrainerAiTactic,
        partyDexIds = gt.enemyPartyDexIds,
        currentIndex = gt.enemyPartyIndex,
        hpMap = finalEnemyPartyHpMap,
        turnNumber = gt.turnNumber,
        playerPrimaryType = leadType,
        resolveTypes = { dex ->
          val e = findPokemonByDex(dex)
          StudioViewModelHelpers.parsePokemonType(e.primaryType) to
            e.secondaryType.takeIf { it.isNotBlank() }?.let { StudioViewModelHelpers.parsePokemonType(it) }
        },
      )
      if (tacticalSwitchIdx != null) {
        val swDex = gt.enemyPartyDexIds[tacticalSwitchIdx]
        val swEntity = findPokemonByDex(swDex)
        val swMax = gt.enemyPartyMaxHpMap[swDex] ?: StudioViewModelHelpers.buildCombatantFromEntity(
          swEntity, level = gt.enemyLevel,
        ).maxHp()
        val swCur = (finalEnemyPartyHpMap[swDex] ?: swMax).coerceIn(1, swMax)
        finalEnemyDex = swDex
        finalEnemyHp = swCur
        finalEnemyMaxHp = swMax
        finalEnemyPartyIdx = tacticalSwitchIdx
        finalEnemyPose = TrainerPose.CAPSULE_THROW
        eAtkStage = 0
        eSpAStage = 0
        playPokemonCry(swEntity)
        logs.add("${gt.activeTrainerClass ?: "Trainer"} tactically pivoted to ${swEntity.name}!")
      }
    }

    _gameTestState.update {
      it.copy(
        inBattle = stillInBattle,
        turnNumber = it.turnNumber + 1,
        activePartyIndex = nextPartyIndex,
        activeGimmick = nextGimmick,
        playerAtkStage = pAtkStage,
        playerSpAStage = pSpAStage,
        enemyAtkStage = eAtkStage,
        enemySpAStage = eSpAStage,
        enemyDexId = finalEnemyDex,
        enemyCurrentHp = finalEnemyHp,
        enemyMaxHp = finalEnemyMaxHp,
        enemyPartyIndex = finalEnemyPartyIdx,
        enemyPartyCurrentHpMap = finalEnemyPartyHpMap,
        showTrainerVsBanner = false,
        enemyTrainerPose = finalEnemyPose,
        partyCurrentHpMap = updatedHpMap,
        battleLog = (logs.reversed() + it.battleLog).take(16),
        lastEventNonce = it.lastEventNonce + 1L,
        lastHitSeverity = lastSeverity,
        lastAttackerWasPlayer = lastAttackerWasPlayer,
      )
    }
    syncDynamicAudioLayerForCurrentState()
  }

  fun throwPokeBall(ballItem: StudioItemEntity) {
    val gt = _gameTestState.value
    if (!gt.inBattle) {
      _statusBannerMessage.value = "Enter a wild encounter first to throw ${ballItem.name}!"
      return
    }
    if (ballItem.quantity <= 0) {
      _statusBannerMessage.value = "Out of ${ballItem.name}!"
      return
    }

    val enemyEntity = findPokemonByDex(gt.enemyDexId)
    val alreadyCaptured = atlasProgressMap.value[enemyEntity.dexNumber]?.captured == true
    val gridSize = MasterCanonTemplateCatalog.MAP_GRID_SIZE
    val landedTile = _mapGrid.value.getOrElse(gt.playerRow * gridSize + gt.playerCol) { 0 }
    val roll = ((abs((gt.turnNumber * 37 + gt.enemyCurrentHp * 13 + battleActionCounter++ * 29) % 100)) / 100f)

    val result = CanonBattleResolver.calculateCaptureResult(
      ballId = ballItem.id,
      ballName = ballItem.name,
      targetCurrentHp = gt.enemyCurrentHp,
      targetMaxHp = gt.enemyMaxHp,
      targetBaseStatTotal = enemyEntity.baseStatTotal,
      targetPrimaryType = StudioViewModelHelpers.parsePokemonType(enemyEntity.primaryType),
      targetSecondaryType = enemyEntity.secondaryType.takeIf { it.isNotBlank() }?.let { StudioViewModelHelpers.parsePokemonType(it) },
      targetStatus = gt.enemyStatus,
      turnNumber = gt.turnNumber,
      isWaterSector = landedTile == 2,
      isRiftOrShadow = gt.isBossEncounter || landedTile == 4 || landedTile == 5,
      alreadyCaptured = alreadyCaptured,
      deterministicRoll01 = roll,
    )

    viewModelScope.launch(Dispatchers.IO) {
      persistenceDao.upsertItem(ballItem.copy(quantity = (ballItem.quantity - 1).coerceAtLeast(0)))
    }

    audioEngine.playSfx(StudioSfxType.POKEBALL_THROW)
    if (result.captured) {
      audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
      markAtlasCaptured(enemyEntity.dexNumber)
      val newParty = if (gt.activePartyDexIds.size < 6 && enemyEntity.dexNumber !in gt.activePartyDexIds) {
        gt.activePartyDexIds + enemyEntity.dexNumber
      } else {
        gt.activePartyDexIds
      }
      _gameTestState.update {
        it.copy(
          inBattle = false,
          isBagOpen = false,
          activePartyDexIds = newParty,
          battleLog = (listOf("Gotcha! ${enemyEntity.name} was caught! ${result.summary}") + it.battleLog).take(16),
        )
      }
      persistCampaignStateToRoom()
    } else {
      audioEngine.playSfx(StudioSfxType.POKEBALL_SHAKE)
      _gameTestState.update {
        it.copy(
          turnNumber = it.turnNumber + 1,
          isBagOpen = false,
          battleLog = (listOf(result.summary) + it.battleLog).take(16),
        )
      }
    }
  }

  /**
   * 100% Functional Bag Item dispatcher honoring every single effectTag:
   * HEAL_HP, HEAL_PCT, HEAL_FULL_HP, HEAL_FULL_ALL, REVIVE_HALF, CURE_STATUS,
   * LEVEL_UP, BOOST_GAUGE, TM, EVO, HOLD_*, GIMMICK:*, KEY:*, SHARD:*.
   */
  fun useBagItem(item: StudioItemEntity) {
    val gt = _gameTestState.value
    val tag = item.effectTag.trim()
    val lead = findPokemonByDex(gt.activeLeadDexId)
    val leadLevel = gt.levelFor(lead.dexNumber)
    val held = gt.heldItemsMap[lead.dexNumber].orEmpty()
    val leadMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
      lead, level = leadLevel, gimmick = gt.activeGimmick, heldItemId = held,
    ).maxHp()

    fun consumeItem() {
      viewModelScope.launch(Dispatchers.IO) {
        persistenceDao.upsertItem(item.copy(quantity = (item.quantity - 1).coerceAtLeast(0)))
      }
    }

    when {
      item.category == StudioItemCatalog.CAT_POKE_BALL || tag.startsWith("CATCH") -> {
        throwPokeBall(item)
      }

      tag.startsWith("HEAL_HP:") -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        val amt = tag.removePrefix("HEAL_HP:").toIntOrNull() ?: item.effectPower.toInt().coerceAtLeast(1)
        val curHp = gt.partyCurrentHpMap[lead.dexNumber] ?: leadMaxHp
        val newHp = (curHp + amt).coerceAtMost(leadMaxHp)
        consumeItem()
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
        _gameTestState.update {
          it.copy(
            partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to newHp),
            isBagOpen = false,
            battleLog = (listOf("Used ${item.name} on ${lead.name} (+$amt HP -> $newHp/$leadMaxHp).") + it.battleLog).take(16),
          )
        }
      }

      tag.startsWith("HEAL_PCT:") -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        val pct = tag.removePrefix("HEAL_PCT:").toFloatOrNull() ?: item.effectPower
        val amt = (leadMaxHp * pct).roundToInt().coerceAtLeast(1)
        val curHp = gt.partyCurrentHpMap[lead.dexNumber] ?: leadMaxHp
        val newHp = (curHp + amt).coerceAtMost(leadMaxHp)
        consumeItem()
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
        _gameTestState.update {
          it.copy(
            partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to newHp),
            isBagOpen = false,
            battleLog = (listOf("Used ${item.name} on ${lead.name} (+${(pct * 100).roundToInt()}% = +$amt HP -> $newHp/$leadMaxHp).") + it.battleLog).take(16),
          )
        }
      }

      tag == "HEAL_FULL_HP" -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        consumeItem()
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
        _gameTestState.update {
          it.copy(
            partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to leadMaxHp),
            isBagOpen = false,
            battleLog = (listOf("Used ${item.name} on ${lead.name} -> Full HP ($leadMaxHp/$leadMaxHp)!") + it.battleLog).take(16),
          )
        }
      }

      tag == "HEAL_FULL_ALL" -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        consumeItem()
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
        _gameTestState.update {
          it.copy(
            partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to leadMaxHp),
            partyStatusMap = it.partyStatusMap + (lead.dexNumber to StatusCondition.HEALTHY),
            isBagOpen = false,
            battleLog = (listOf("Used ${item.name} on ${lead.name} -> Full HP ($leadMaxHp/$leadMaxHp) & cured all status!") + it.battleLog).take(16),
          )
        }
      }

      tag == "REVIVE_HALF" -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        val faintedDex = gt.activePartyDexIds.firstOrNull { dex ->
          (gt.partyCurrentHpMap[dex] ?: 1) <= 0
        }
        if (faintedDex == null) {
          audioEngine.playSfx(StudioSfxType.UI_CANCEL)
          _statusBannerMessage.value = "No fainted party partner needs a Revive right now."
          return
        }
        val faintedEntity = findPokemonByDex(faintedDex)
        val faintedMax = StudioViewModelHelpers.buildCombatantFromEntity(
          faintedEntity, level = gt.levelFor(faintedDex),
        ).maxHp()
        val halfHp = (faintedMax / 2).coerceAtLeast(1)
        consumeItem()
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
        _gameTestState.update {
          it.copy(
            partyCurrentHpMap = it.partyCurrentHpMap + (faintedDex to halfHp),
            partyStatusMap = it.partyStatusMap + (faintedDex to StatusCondition.HEALTHY),
            isBagOpen = false,
            battleLog = (listOf("Revived ${faintedEntity.name} to $halfHp/$faintedMax HP (50%)!") + it.battleLog).take(16),
          )
        }
      }

      tag == "CURE_STATUS" -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        consumeItem()
        audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
        _gameTestState.update {
          it.copy(
            partyStatusMap = it.partyStatusMap + (lead.dexNumber to StatusCondition.HEALTHY),
            isBagOpen = false,
            battleLog = (listOf("Used ${item.name} on ${lead.name} -> Status cured (HP unchanged)!") + it.battleLog).take(16),
          )
        }
      }

      tag.startsWith("LEVEL_UP:") -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        val delta = tag.removePrefix("LEVEL_UP:").toIntOrNull() ?: 5
        val newLevel = (leadLevel + delta).coerceIn(1, 100)
        val newMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
          lead, level = newLevel, gimmick = gt.activeGimmick, heldItemId = held,
        ).maxHp()
        val curHp = gt.partyCurrentHpMap[lead.dexNumber] ?: leadMaxHp
        val scaledHp = CanonBattleResolver.scaleHpProportionally(curHp, leadMaxHp, newMaxHp)
        consumeItem()
        audioEngine.playSfx(StudioSfxType.LEVEL_UP)
        _gameTestState.update {
          it.copy(
            partyLevelMap = it.partyLevelMap + (lead.dexNumber to newLevel),
            partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to scaledHp),
            isBagOpen = false,
            battleLog = (listOf("${item.name} boosted ${lead.name} to Lv.$newLevel (HP $scaledHp/$newMaxHp)!") + it.battleLog).take(16),
          )
        }
        persistCampaignStateToRoom()
      }

      tag.startsWith("BOOST_GAUGE:") -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        val boost = tag.removePrefix("BOOST_GAUGE:").toIntOrNull() ?: 20
        val newGauge = (gt.bondGauge + boost).coerceIn(0, 100)
        consumeItem()
        audioEngine.playSfx(StudioSfxType.STAT_BOOST)
        _gameTestState.update {
          it.copy(
            bondGauge = newGauge,
            isBagOpen = false,
            battleLog = (listOf("${item.name} recharged Resonance Bond Gauge to $newGauge/100!") + it.battleLog).take(16),
          )
        }
      }

      tag.startsWith("TM:") -> {
        val taught = StudioViewModelHelpers.parseTmEffectTag(tag)
        if (taught == null) {
          _statusBannerMessage.value = "Could not decode TM move data for ${item.name}."
          return
        }
        audioEngine.playSfx(StudioSfxType.ITEM_USE)
        _gameTestState.update {
          it.copy(
            taughtMovesMap = it.taughtMovesMap + (lead.dexNumber to taught),
            isBagOpen = false,
            battleLog = (listOf("${lead.name} learned ${taught.name} [${taught.type.displayName} • ${taught.basePower} BP] in Move Slot 4!") + it.battleLog).take(16),
          )
        }
        persistCampaignStateToRoom()
      }

      tag.startsWith("EVO:") -> {
        if (item.quantity <= 0) {
          _statusBannerMessage.value = "Out of ${item.name}!"
          return
        }
        val evoType = tag.removePrefix("EVO:")
        val targetDex = StudioViewModelHelpers.resolveStoneEvolutionTarget(lead.dexNumber, evoType)
        consumeItem()
        if (targetDex != null && targetDex != lead.dexNumber) {
          val evolved = findPokemonByDex(targetDex)
          val newParty = gt.activePartyDexIds.toMutableList().also {
            if (gt.activePartyIndex in it.indices) it[gt.activePartyIndex] = targetDex
          }
          val evolvedMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
            evolved, level = leadLevel, gimmick = gt.activeGimmick, heldItemId = held,
          ).maxHp()
          val curHp = gt.partyCurrentHpMap[lead.dexNumber] ?: leadMaxHp
          val scaledHp = CanonBattleResolver.scaleHpProportionally(curHp, leadMaxHp, evolvedMaxHp)
          markAtlasCaptured(targetDex)
          audioEngine.playSfx(StudioSfxType.EVOLUTION_CHIME)
          playPokemonCry(evolved)
          _gameTestState.update {
            it.copy(
              activePartyDexIds = newParty,
              partyLevelMap = it.partyLevelMap + (targetDex to leadLevel),
              partyCurrentHpMap = it.partyCurrentHpMap + (targetDex to scaledHp),
              heldItemsMap = if (held.isNotBlank()) it.heldItemsMap + (targetDex to held) else it.heldItemsMap,
              taughtMovesMap = it.taughtMovesMap[lead.dexNumber]?.let { mv -> it.taughtMovesMap + (targetDex to mv) } ?: it.taughtMovesMap,
              isBagOpen = false,
              transitionPulseNonce = it.transitionPulseNonce + 1L,
              battleLog = (listOf("What?! ${lead.name} reacted to ${item.name} and evolved into ${evolved.name} (#$targetDex)!") + it.battleLog).take(16),
            )
          }
          persistCampaignStateToRoom()
        } else {
          val boostedLevel = (leadLevel + 2).coerceIn(1, 100)
          val newMaxHp = StudioViewModelHelpers.buildCombatantFromEntity(
            lead, level = boostedLevel, gimmick = gt.activeGimmick, heldItemId = held,
          ).maxHp()
          audioEngine.playSfx(StudioSfxType.EVOLUTION_CHIME)
          _gameTestState.update {
            it.copy(
              partyLevelMap = it.partyLevelMap + (lead.dexNumber to boostedLevel),
              partyCurrentHpMap = it.partyCurrentHpMap + (lead.dexNumber to newMaxHp),
              playerAtkStage = (it.playerAtkStage + 1).coerceAtMost(6),
              playerSpAStage = (it.playerSpAStage + 1).coerceAtMost(6),
              isBagOpen = false,
              transitionPulseNonce = it.transitionPulseNonce + 1L,
              battleLog = (listOf("${item.name} triggered Resonance Evolution Surge on ${lead.name}! Lv.$boostedLevel, Atk/SpA +1!") + it.battleLog).take(16),
            )
          }
          persistCampaignStateToRoom()
        }
      }

      item.category == StudioItemCatalog.CAT_HOLD_ITEM || tag.startsWith("HOLD_") -> {
        audioEngine.playSfx(StudioSfxType.ITEM_USE)
        _gameTestState.update {
          it.copy(
            heldItemsMap = it.heldItemsMap + (lead.dexNumber to item.id),
            isBagOpen = false,
            battleLog = (listOf("Equipped ${item.name} onto ${lead.name}! Active in battle calculations.") + it.battleLog).take(16),
          )
        }
        persistCampaignStateToRoom()
      }

      item.category == StudioItemCatalog.CAT_GIMMICK_CATALYST || tag.startsWith("GIMMICK:") -> {
        val gimmick = when {
          tag.contains("MEGA", ignoreCase = true) || item.id.contains("mega") -> BattleGimmickMode.MEGA_EVOLUTION
          tag.contains("Z_MOVE", ignoreCase = true) || item.id.contains("z_ring") -> BattleGimmickMode.Z_MOVE
          tag.contains("DYNAMAX", ignoreCase = true) || item.id.contains("dynamax") -> BattleGimmickMode.DYNAMAX
          tag.contains("TERASTAL", ignoreCase = true) || item.id.contains("tera") -> BattleGimmickMode.TERASTALLIZATION
          else -> BattleGimmickMode.ANIME_BATTLE_BOND
        }
        toggleGameTestGimmick(gimmick)
        _gameTestState.update { it.copy(isBagOpen = false) }
      }

      tag == "KEY:COMPASS" -> {
        val camp = _campaignState.value
        val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == gt.activeRegionId }
        val totalRegions = MasterCanonTemplateCatalog.worldChapters.size
        val msg = "Prism Compass: ${camp.harmonicShardsCollected}/$totalRegions Shards collected • Active Region: ${chapter?.regionName ?: gt.activeRegionId} (${chapter?.keyLoreMilestone ?: "Sanctuary"})."
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        _gameTestState.update {
          it.copy(
            isBagOpen = false,
            battleLog = (listOf(msg) + it.battleLog).take(16),
          )
        }
        _statusBannerMessage.value = msg
      }

      else -> {
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        _gameTestState.update {
          it.copy(
            isBagOpen = false,
            battleLog = (listOf("${item.name}: ${item.description}") + it.battleLog).take(16),
          )
        }
        _statusBannerMessage.value = "${item.name}: ${item.description}"
      }
    }
    syncDynamicAudioLayerForCurrentState()
  }

  fun fleeBattle() {
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == _gameTestState.value.activeRegionId }
    _gameTestState.update {
      it.copy(
        inBattle = false,
        activeTrainerClass = null,
        activeTrainerAiTactic = null,
        activeTrainerGimmick = BattleGimmickMode.NONE,
        activeTrainerDefeatQuote = null,
        activeEnemyTrainer = null,
        enemyPartyDexIds = emptyList(),
        enemyPartyIndex = 0,
        enemyPartyCurrentHpMap = emptyMap(),
        enemyPartyMaxHpMap = emptyMap(),
        showTrainerVsBanner = false,
        enemyTrainerPose = TrainerPose.BATTLE_IDLE,
        activeGimmick = BattleGimmickMode.NONE,
        playerAtkStage = 0,
        playerSpAStage = 0,
        enemyAtkStage = 0,
        enemySpAStage = 0,
        battleLog = (listOf("Disengaged cleanly back to 16x16 overworld.") + it.battleLog).take(16),
      )
    }
    if (_audioConsoleState.value.isBgmPlaying && chapter != null) {
      playBgmTheme(chapter.resolveBgmTheme())
    } else {
      if (chapter != null) {
        _audioConsoleState.update { it.copy(activeBgmTheme = chapter.resolveBgmTheme()) }
      }
      syncDynamicAudioLayerForCurrentState()
    }
  }

  fun healFullParty() {
    audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
    val gt = _gameTestState.value
    val restored = gt.activePartyDexIds.associateWith { dex ->
      val entity = findPokemonByDex(dex)
      StudioViewModelHelpers.buildCombatantFromEntity(entity, level = gt.levelFor(dex)).maxHp()
    }
    _gameTestState.update {
      it.copy(
        partyCurrentHpMap = restored,
        partyStatusMap = emptyMap(),
        battleLog = (listOf("Prism Healing Plaza restored full HP & status for all ${gt.activePartyDexIds.size} partners!") + it.battleLog).take(16),
      )
    }
    syncDynamicAudioLayerForCurrentState()
  }

  fun completeCampaignChapter(chapter: CanonRegionChapter) {
    val updated = _campaignState.value.completeChapter(chapter)
    if (updated != _campaignState.value) {
      _campaignState.value = updated
      audioEngine.playSfx(StudioSfxType.LEVEL_UP)
      persistCampaignStateToRoom()
      _statusBannerMessage.value = "Completed ${chapter.regionName}! Harmonic Shards: ${updated.harmonicShardsCollected}/${MasterCanonTemplateCatalog.worldChapters.size}."
    }
  }

  fun resetCampaignProgression() {
    _campaignState.value = CampaignProgressionState()
    persistCampaignStateToRoom()
    audioEngine.playSfx(StudioSfxType.UI_CANCEL)
  }

  private fun markAtlasSeenOrBattled(dexNumber: Int, seen: Boolean, battled: Boolean) {
    viewModelScope.launch(Dispatchers.IO) {
      val existing = persistenceDao.getAtlasProgress(dexNumber) ?: AtlasProgressEntity(dexNumber = dexNumber)
      persistenceDao.upsertAtlasProgress(
        existing.copy(
          seen = existing.seen || seen,
          battled = existing.battled || battled,
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      )
    }
  }

  private fun markAtlasCaptured(dexNumber: Int) {
    viewModelScope.launch(Dispatchers.IO) {
      val existing = persistenceDao.getAtlasProgress(dexNumber) ?: AtlasProgressEntity(dexNumber = dexNumber)
      persistenceDao.upsertAtlasProgress(
        existing.copy(
          seen = true,
          battled = true,
          captured = true,
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      )
    }
  }

  fun harmonizeSpeciesWithHardware(dexNumber: Int) {
    val hwSignature = _hardwareRegistryState.value.convergedVisuals.signatureSummary.take(64)
    viewModelScope.launch(Dispatchers.IO) {
      val existing = persistenceDao.getAtlasProgress(dexNumber) ?: AtlasProgressEntity(dexNumber = dexNumber)
      persistenceDao.upsertAtlasProgress(
        existing.copy(
          seen = true,
          hardwareHarmonized = true,
          harmonizedHardwareId = hwSignature,
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      )
    }
    audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
    _statusBannerMessage.value = "Harmonized #$dexNumber with $hwSignature in Resonance Atlas Dex!"
  }

  /**
   * Bug-fixed National Dex resolver:
   * Checks Room cache -> built-in curated catalog -> instant clean-room synthesis from NationalAtlasIndex
   * (with deduplicated background PokéAPI hydration), so it NEVER falls back to Bulbasaur!
   */
  fun findPokemonByDex(dexNumber: Int): NativePokemonEntity {
    val cached = nativePokemonList.value.firstOrNull { it.dexNumber == dexNumber }
      ?: NativeFranchiseCatalogRepository.builtInFranchiseDex.firstOrNull { it.dexNumber == dexNumber }
    if (cached != null) return cached

    if (dexNumber in 1..1025 && pendingHydrationDexIds.add(dexNumber)) {
      viewModelScope.launch(Dispatchers.IO) {
        runCatching { localDexRepository.refreshLivePokemonIfOnline(dexNumber) }
      }
    }
    return StudioViewModelHelpers.synthesizePokemonFromAtlas(dexNumber)
  }

  // =========================================================================
  // RESOURCE MANAGER (EXACT AUDIO/TILE ROUTING + ROOM PROJECT LINKING)
  // =========================================================================

  fun addCustomRoomResource(
    name: String,
    category: ResourceCategory,
    formatTag: String,
    consoleChip: String,
    durationOrGrid: String,
    description: String,
  ) {
    viewModelScope.launch {
      val created = encyclopediaAndResourceRepository.addCustomResource(
        name = name,
        category = category,
        formatTag = formatTag,
        consoleChip = consoleChip,
        durationOrGrid = durationOrGrid,
        description = description,
        accentHex = when (category) {
          ResourceCategory.SFX -> "#00F5D4"
          ResourceCategory.BGM -> "#FF2A85"
          ResourceCategory.MAP_TILES -> "#10B981"
        },
      )
      audioEngine.playSfx(StudioSfxType.ITEM_USE)
      _statusBannerMessage.value = "Saved '${created.name}' [${category.shortBadge}] to Room Resource Manager!"
    }
  }

  fun deleteCustomRoomResource(resourceId: String) {
    viewModelScope.launch {
      encyclopediaAndResourceRepository.deleteCustomResource(resourceId)
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      _statusBannerMessage.value = "Removed custom resource from Room database."
    }
  }

  /**
   * Exact Resource Manager preview routing by resource ID & category (no generic fallback mismatch).
   */
  fun previewRoomResource(resource: StudioResourceEntity) {
    when {
      resource.categoryId == ResourceCategory.MAP_TILES.id -> {
        if (resource.tileTypeIndex in 0..11) {
          _selectedBrushTile.value = resource.tileTypeIndex
        }
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        _statusBannerMessage.value = "Loaded Map Tile '${resource.name}' (Tile #${resource.tileTypeIndex}) into 16x16 HD-2D Tile Brush!"
      }

      resource.id == "res_sfx_battle_cry_synth" -> {
        playPokemonCry(findPokemonByDex(384))
        _statusBannerMessage.value = "Synthesized Rayquaza (#384) FM+PSG Cry via Omni-Hardware DSP!"
      }

      resource.id == "res_sfx_super_effective_hit" -> {
        playSfx(StudioSfxType.HIT_HEAVY_CRIT)
        _statusBannerMessage.value = "Played Super-Effective Heavy Crit SFX (${resource.formatTag})."
      }

      resource.id == "res_sfx_pokeball_shake" -> {
        playSfx(StudioSfxType.POKEBALL_SHAKE)
        _statusBannerMessage.value = "Played Poké Ball Shake SFX (${resource.formatTag})."
      }

      resource.id == "res_sfx_level_up_fanfare" -> {
        playSfx(StudioSfxType.LEVEL_UP)
        _statusBannerMessage.value = "Played Level Up Fanfare SFX (${resource.formatTag})."
      }

      resource.id == "res_bgm_mt_silver_fusion" -> {
        playBgmTheme(BgmThemeId.CHAMPION_CONVERGENCE)
        _statusBannerMessage.value = "Streaming Champion Convergence 44.1kHz Omni-Hardware BGM!"
      }

      resource.id == "res_bgm_littleroot_hd2d" -> {
        playBgmTheme(BgmThemeId.HARMONIC_LAB)
        _statusBannerMessage.value = "Streaming Harmonic Lab 44.1kHz Omni-Hardware BGM!"
      }

      resource.id == "res_bgm_orre_mirorb_battle" -> {
        playBgmTheme(BgmThemeId.TEAM_MONOCHROME)
        _statusBannerMessage.value = "Streaming Team Monochrome Battle 44.1kHz Omni-Hardware BGM!"
      }

      resource.categoryId == ResourceCategory.BGM.id -> {
        val theme = when {
          resource.name.contains("Battle", ignoreCase = true) -> BgmThemeId.WILD_ENCOUNTER
          resource.name.contains("Champion", ignoreCase = true) || resource.name.contains("Silver", ignoreCase = true) -> BgmThemeId.CHAMPION_CONVERGENCE
          resource.name.contains("Route", ignoreCase = true) -> BgmThemeId.KANTO_SEVII_CHIPTUNE
          resource.name.contains("Lab", ignoreCase = true) || resource.name.contains("Town", ignoreCase = true) -> BgmThemeId.HARMONIC_LAB
          else -> BgmThemeId.PRISM_TITLE
        }
        playBgmTheme(theme)
        _statusBannerMessage.value = "Streaming 44.1kHz Omni-Hardware 64-Step BGM: ${theme.displayName}"
      }

      else -> {
        val sfx = when {
          resource.name.contains("Cry", ignoreCase = true) -> {
            playPokemonCry(_selectedPokemon.value)
            _statusBannerMessage.value = "Synthesized ${_selectedPokemon.value.name} Cry preview."
            return
          }
          resource.name.contains("Alert", ignoreCase = true) || resource.name.contains("Trainer", ignoreCase = true) -> StudioSfxType.TRAINER_EYE_CONTACT
          resource.name.contains("Warp", ignoreCase = true) || resource.name.contains("Door", ignoreCase = true) -> StudioSfxType.DOOR_WARP_SWOOSH
          resource.name.contains("Evolve", ignoreCase = true) || resource.name.contains("Evolution", ignoreCase = true) -> StudioSfxType.EVOLUTION_CHIME
          resource.name.contains("Crit", ignoreCase = true) || resource.name.contains("Hit", ignoreCase = true) -> StudioSfxType.HIT_HEAVY_CRIT
          resource.name.contains("Ball", ignoreCase = true) -> StudioSfxType.POKEBALL_SHAKE
          resource.name.contains("Heal", ignoreCase = true) -> StudioSfxType.HEAL_CHIME
          else -> StudioSfxType.LEVEL_UP
        }
        playSfx(sfx)
        _statusBannerMessage.value = "Synthesizing SFX preview: ${resource.name} (${resource.formatTag})"
      }
    }
  }

  fun assignResourceToGameProject(resource: StudioResourceEntity, project: FanGameProject) {
    viewModelScope.launch {
      val alreadyAssigned = resource.isAssignedToProject(project.id)
      encyclopediaAndResourceRepository.assignResourceToProject(resource.id, project.id)
      if (!alreadyAssigned && project.id.isNotBlank() && resource.categoryId == ResourceCategory.MAP_TILES.id) {
        localProjectRepository.updateProject(project.copy(mapCount = (project.mapCount + 1L).coerceAtMost(100L)))
      }
      audioEngine.playSfx(StudioSfxType.ITEM_USE)
      _statusBannerMessage.value = if (alreadyAssigned) {
        "'${resource.name}' is already linked to '${project.title.ifBlank { "Fan Game" }}'."
      } else {
        "Attached '${resource.name}' into '${project.title.ifBlank { "Fan Game" }}'!"
      }
    }
  }

  fun unassignResourceFromGameProject(resource: StudioResourceEntity, project: FanGameProject) {
    viewModelScope.launch {
      val wasAssigned = resource.isAssignedToProject(project.id)
      encyclopediaAndResourceRepository.unassignResourceFromProject(resource.id, project.id)
      if (wasAssigned && project.id.isNotBlank() && resource.categoryId == ResourceCategory.MAP_TILES.id) {
        localProjectRepository.updateProject(project.copy(mapCount = (project.mapCount - 1L).coerceAtLeast(1L)))
      }
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      _statusBannerMessage.value = "Detached '${resource.name}' from '${project.title}'."
    }
  }

  // =========================================================================
  // NAVIGATION, DEX, ENGINE CONFIG & 100% OFFLINE LOCAL PROJECT VAULT + SAF JSON
  // =========================================================================

  fun selectWorkspaceTab(tab: StudioWorkspaceTab) {
    if (tab != StudioWorkspaceTab.RESOURCE_MANAGER) {
      _openResourceManagerToAddons.value = false
      _openResourceManagerToAudioLibrary.value = false
    }
    _activeTab.value = tab
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun selectSidebarCategory(category: AssetCategory) {
    _selectedSidebarCategory.value = category
  }

  fun toggleSidebarExpanded() {
    _sidebarExpanded.update { !it }
  }

  fun selectPrimaryPokemon(pokemon: NativePokemonEntity) {
    _selectedPokemon.value = pokemon
    markAtlasSeenOrBattled(pokemon.dexNumber, seen = true, battled = false)
    _statusBannerMessage.value = "Loaded #${pokemon.dexNumber} ${pokemon.name} into Omni-Console Fusion Viewport"
  }

  fun selectSecondaryPokemon(pokemon: NativePokemonEntity) {
    _secondaryFusionPokemon.value = pokemon
    _statusBannerMessage.value = "Set #${pokemon.dexNumber} ${pokemon.name} as Secondary DNA / Palette Donor"
  }

  fun updateSearchQuery(query: String) {
    _dexSearchQuery.value = query
  }

  fun updateGenerationFilter(gen: String) {
    _selectedGenerationFilter.value = gen
  }

  fun updateProjectSearchQuery(query: String) {
    _projectSearchQuery.value = query
  }

  fun toggleSidebarActiveProjectFilter() {
    _sidebarFilterByActiveProject.update { !it }
  }

  fun updateSidebarSearchQuery(query: String) {
    _sidebarSearchQuery.value = query
  }

  fun dismissStatusBanner() {
    _statusBannerMessage.value = null
  }

  fun updateFusionConfig(transform: (ConsoleFusionConfig) -> ConsoleFusionConfig) {
    _fusionConfig.update(transform)
    recomputeHardwareConvergence()
    if (_activeProjectId.value != null) {
      _hasUnsavedChanges.value = true
    }
  }

  fun applySidebarAssetToEngine(asset: BuiltInAssetItem) {
    val match = findPokemonByDex(asset.spriteSeedId)
    _selectedPokemon.value = match
    _fusionConfig.update { current ->
      val updatedBlend = when {
        asset.id.startsWith("db_3d_") -> 0.85f
        asset.id.startsWith("db_spr_") -> 0.25f
        else -> current.pixelTo3dBlend
      }
      current.copy(
        presetName = "${asset.name} (${asset.chipAddon})",
        pixelTo3dBlend = updatedBlend,
      )
    }
    if (_activeProjectId.value != null) {
      _hasUnsavedChanges.value = true
    }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
    _statusBannerMessage.value = "Applied [${asset.category.label}] ${asset.name} (${asset.consoleLineage})"
  }

  fun importFromNationalPokeApi(query: String) {
    if (query.isBlank()) return
    viewModelScope.launch {
      _isSyncingPokeApi.value = true
      val result = localDexRepository.fetchAndImportFromPokeApi(query)
      _isSyncingPokeApi.value = false
      result.onSuccess { entity ->
        _selectedPokemon.value = entity
        markAtlasSeenOrBattled(entity.dexNumber, seen = true, battled = false)
        playPokemonCry(entity)
        _statusBannerMessage.value = "Hydrated #${entity.dexNumber} ${entity.name} from PokéAPI into Room!"
      }.onFailure { err ->
        _statusBannerMessage.value = "National Dex lookup notice: ${err.message}"
      }
    }
  }

  fun saveLocalCustomPokemon(entity: NativePokemonEntity, alsoPinToProjectVault: Boolean) {
    viewModelScope.launch {
      localDexRepository.upsertLocalPokemon(entity.copy(isUserModified = true))
      _selectedPokemon.value = entity
      if (alsoPinToProjectVault) {
        val vaultEntry = CustomDexEntry(
          dexNumber = entity.dexNumber.toLong(),
          name = entity.name,
          category = "${entity.region} Fusion Species",
          primaryType = entity.primaryType,
          secondaryType = entity.secondaryType,
          abilityName = entity.abilityPrimary,
          signatureMove = entity.signatureMove,
          loreDescription = entity.loreSummary,
          baseHp = entity.baseHp.toLong(),
          baseAttack = entity.baseAttack.toLong(),
          baseDefense = entity.baseDefense.toLong(),
          baseSpAtk = entity.baseSpAtk.toLong(),
          baseSpDef = entity.baseSpDef.toLong(),
          baseSpeed = entity.baseSpeed.toLong(),
          baseSpriteId = entity.dexNumber.coerceIn(1, 1025).toLong(),
          fusionStylePreset = entity.consoleOriginSystem,
          enhancementChip = entity.recommendedChipAddon,
          primaryHex = entity.primaryHex,
          secondaryHex = entity.secondaryHex,
          projectId = activePersistenceProjectKey(),
        )
        localProjectRepository.addCustomDexEntry(vaultEntry)
        audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
        _statusBannerMessage.value = "Saved ${entity.name} to Local Room Atlas & Project Dex Vault!"
      } else {
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        _statusBannerMessage.value = "Saved ${entity.name} to Resonance Atlas Database!"
      }
    }
  }

  fun switchActiveProject(project: FanGameProject, navigateToEngine: Boolean = false) {
    applyProjectToEngine(project, announce = true)
    if (navigateToEngine) {
      _activeTab.value = StudioWorkspaceTab.FUSION_ENGINE
    }
  }

  private fun applyProjectToEngine(project: FanGameProject, announce: Boolean) {
    _activeProjectId.value = project.id
    syncLocalHardwareFromProjectToken(project)
    // Reset in-progress Side-Mode sessions so runs from a prior project never bleed across switches
    _sideModesState.update {
      it.copy(
        tower = BattleTowerState(),
        contest = PrismContestState(),
        rift = MysteryRiftState(),
      )
    }
    viewModelScope.launch(Dispatchers.IO) {
      val saved = persistenceDao.getCampaignState(project.id)
      if (saved != null) {
        withContext(Dispatchers.Main) {
          applyCampaignEntityToState(saved, _hardwareRegistryState.value.allPlatforms)
        }
      }
      loadMapForRegion(project.id, _activeMapRegionId.value)
      restoreSideModeRecordFromRoom(project.id)
      restoreSavedHeroAvatarBitmapFromRoom(project.id)
    }
    _hasUnsavedChanges.value = false
    if (announce) {
      audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
      _statusBannerMessage.value = "Switched active project to '${project.title}' (${project.versionTag})"
    }
  }

  private fun syncLocalHardwareFromProjectToken(project: FanGameProject) {
    val hw = _hardwareRegistryState.value
    val catalogIds = hw.allPlatforms.map { it.id }.toSet()
    val (mode, decodedIds) = UniversalHardwareRegistry.decodeSelectionToken(project.activeChipsCsv, catalogIds)
    val remotePreset = project.consoleMatrixPreset.ifBlank { project.title }
    val remoteBlend = (project.pixel3dBlendRatio / 100f).coerceIn(0f, 1f)
    _fusionConfig.update {
      it.copy(
        presetName = remotePreset,
        pixelTo3dBlend = remoteBlend,
        activeChipIds = decodedIds,
      )
    }
    if (hw.allPlatforms.isNotEmpty()) {
      recomputeHardwareConvergence(
        activeIds = decodedIds,
        disciplineMode = mode,
        runtimePresetId = deriveRuntimePresetId(decodedIds, hw.allPlatforms, mode),
        runtimeLabel = deriveRuntimeLabel(decodedIds, hw.allPlatforms, mode),
      )
    }
  }

  private fun encodeCurrentHardwareToken(): String {
    val hw = _hardwareRegistryState.value
    return UniversalHardwareRegistry.encodeSelectionToken(
      activeIds = hw.activePlatformIds,
      allCatalogIds = hw.allPlatforms.map { it.id }.toSet(),
      disciplineMode = hw.disciplineMode,
    )
  }

  fun saveActiveProjectChanges() {
    val current = activeProject.value
    if (current == null || current.id.isBlank()) {
      _statusBannerMessage.value = "Create or select a local project first to save engine changes."
      return
    }
    viewModelScope.launch {
      _isSavingProject.value = true
      val cfg = _fusionConfig.value
      val updated = current.copy(
        consoleMatrixPreset = cfg.presetName.ifBlank { current.consoleMatrixPreset },
        activeChipsCsv = encodeCurrentHardwareToken(),
        pixel3dBlendRatio = (cfg.pixelTo3dBlend * 100).toInt().coerceIn(0, 100).toLong(),
      )
      localProjectRepository.updateProject(updated)
      _isSavingProject.value = false
      _hasUnsavedChanges.value = false
      persistCampaignStateToRoom()
      audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
      _statusBannerMessage.value = "Saved '${updated.title}' engine build to Local Room Vault!"
    }
  }

  /**
   * Generates a complete v5.0 portable JSON bundle (including custom Trainers & Protagonist avatar)
   * for SAF CreateDocument("application/json").
   */
  suspend fun exportActiveProjectJson(): Result<String> {
    val projectId = activeProject.value?.id ?: activePersistenceProjectKey()
    persistCampaignStateToRoom()
    return localProjectRepository.exportProjectToJson(projectId)
  }

  /**
   * Imports a portable v5.0 (or backward-compatible v4.0) JSON project bundle via SAF OpenDocument()
   * into Room SQLite and immediately activates it.
   */
  fun importProjectFromJson(jsonText: String) {
    viewModelScope.launch {
      _isSavingProject.value = true
      val res = localProjectRepository.importProjectFromJson(jsonText)
      _isSavingProject.value = false
      res.onSuccess { imported ->
        applyProjectToEngine(imported, announce = false)
        audioEngine.playSfx(StudioSfxType.LEVEL_UP)
        _statusBannerMessage.value = "Imported '${imported.title}' (${imported.versionTag}) into Local Room Vault!"
      }.onFailure { err ->
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "JSON import failed: ${err.localizedMessage ?: "Invalid project bundle"}"
      }
    }
  }

  fun updateCloudFanGameDetails(
    existing: FanGameProject,
    title: String,
    regionName: String,
    synopsis: String,
    consolePreset: String,
    dexCount: Int,
    mapCount: Int,
    versionTag: String,
    captureCurrentEngineSettings: Boolean,
  ) {
    if (existing.id.isBlank()) return
    viewModelScope.launch {
      _isSavingProject.value = true
      val cfg = _fusionConfig.value
      val updated = existing.copy(
        title = title.trim().ifEmpty { existing.title },
        regionName = regionName.trim().ifEmpty { existing.regionName },
        synopsis = synopsis.trim().ifEmpty { existing.synopsis },
        consoleMatrixPreset = if (captureCurrentEngineSettings) {
          cfg.presetName.ifBlank { consolePreset }
        } else {
          consolePreset.trim().ifEmpty { existing.consoleMatrixPreset }
        },
        activeChipsCsv = if (captureCurrentEngineSettings) {
          encodeCurrentHardwareToken()
        } else {
          existing.activeChipsCsv
        },
        pixel3dBlendRatio = if (captureCurrentEngineSettings) {
          (cfg.pixelTo3dBlend * 100).toInt().coerceIn(0, 100).toLong()
        } else {
          existing.pixel3dBlendRatio
        },
        dexCount = dexCount.coerceIn(1, 5000).toLong(),
        mapCount = mapCount.coerceIn(1, 100).toLong(),
        versionTag = versionTag.trim().ifEmpty { existing.versionTag },
      )
      val saved = localProjectRepository.updateProject(updated)
      _isSavingProject.value = false
      if (saved.id == _activeProjectId.value) {
        applyProjectToEngine(saved, announce = false)
      }
      audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
      _statusBannerMessage.value = "Updated '${saved.title}' in Local Room Vault!"
    }
  }

  fun createCloudFanGame(
    title: String,
    regionName: String,
    synopsis: String,
    consolePreset: String,
    dexCount: Int,
    mapCount: Int,
    versionTag: String,
    captureCurrentEngineSettings: Boolean = true,
  ) {
    viewModelScope.launch {
      _isSavingProject.value = true
      val cfg = _fusionConfig.value
      val resolvedPreset = if (captureCurrentEngineSettings) {
        consolePreset.ifBlank { cfg.presetName }
      } else {
        consolePreset.ifBlank { "Ultimate Target Style — All 156 Hardware" }
      }
      val project = FanGameProject(
        title = title,
        regionName = regionName,
        synopsis = synopsis,
        consoleMatrixPreset = resolvedPreset,
        activeChipsCsv = if (captureCurrentEngineSettings) {
          encodeCurrentHardwareToken()
        } else {
          MasterCanonTemplateCatalog.TEMPLATE_CHIPS_CSV
        },
        pixel3dBlendRatio = if (captureCurrentEngineSettings) {
          (cfg.pixelTo3dBlend * 100).toInt().coerceIn(0, 100).toLong()
        } else {
          65L
        },
        dexCount = dexCount.coerceIn(1, 5000).toLong(),
        mapCount = mapCount.coerceIn(1, 100).toLong(),
        versionTag = versionTag,
      )
      val created = localProjectRepository.createProject(project)
      _isSavingProject.value = false
      _activeProjectId.value = created.id
      _fusionConfig.update { it.copy(presetName = resolvedPreset) }
      _hasUnsavedChanges.value = false
      hasAutoLoadedInitialProject = true
      audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
      _statusBannerMessage.value = "Created & activated '${created.title}' in Local Room Vault!"
    }
  }

  fun duplicateCloudFanGame(source: FanGameProject) {
    viewModelScope.launch {
      _isSavingProject.value = true
      val copyTitle = "${source.title.take(70)} (Copy)"
      val duplicate = source.copy(id = "", title = copyTitle, createdAtMs = 0L, updatedAtMs = 0L)
      val created = localProjectRepository.createProject(duplicate)
      _isSavingProject.value = false
      applyProjectToEngine(created, announce = false)
      audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
      _statusBannerMessage.value = "Duplicated '${source.title}' as '${created.title}'!"
    }
  }

  fun provisionMasterCanonBaseProject() {
    viewModelScope.launch {
      _isSavingProject.value = true
      val templateProject = MasterCanonTemplateCatalog.createBaseProjectTemplate()
      val created = localProjectRepository.createProject(templateProject)
      _isSavingProject.value = false
      applyProjectToEngine(created, announce = false)
      hasAutoLoadedInitialProject = true
      audioEngine.playSfx(StudioSfxType.LEVEL_UP)
      _statusBannerMessage.value = "Provisioned '${created.title}' (${MasterCanonTemplateCatalog.worldChapters.size} Custom 16x16 Regions) to Local Room Vault!"
    }
  }

  fun seedStarterCloudFanGames() {
    viewModelScope.launch {
      _isSavingProject.value = true
      val starters = listOf(
        MasterCanonTemplateCatalog.createBaseProjectTemplate(),
        FanGameProject(
          title = "Pokémon Chrono Quartz",
          regionName = "Aethelgard 22-Region Sector",
          synopsis = "Time-rifting RPG fusing GBC Hi-Color sprites, GBA Mode-7 sky islands, N64 Stadium lighting, and Switch HD-2D bloom.",
          consoleMatrixPreset = "Ultimate Target Style — All 156 Hardware",
          activeChipsCsv = MasterCanonTemplateCatalog.TEMPLATE_CHIPS_CSV,
          pixel3dBlendRatio = 68L,
          dexCount = 1025L,
          mapCount = 22L,
          versionTag = "v5.0.0-PRISM",
        ),
      )
      var firstCreated: FanGameProject? = null
      starters.forEachIndexed { index, starter ->
        val res = localProjectRepository.createProject(starter)
        if (index == 0) firstCreated = res
      }
      _isSavingProject.value = false
      firstCreated?.let { applyProjectToEngine(it, announce = false) }
      audioEngine.playSfx(StudioSfxType.LEVEL_UP)
      _statusBannerMessage.value = "Provisioned 2 flagship multi-console fan game projects to Local Room Vault!"
    }
  }

  fun deleteCloudFanGame(gameId: String) {
    viewModelScope.launch {
      localProjectRepository.deleteProject(gameId)
      if (_activeProjectId.value == gameId) {
        _activeProjectId.value = null
        _hasUnsavedChanges.value = false
      }
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      _statusBannerMessage.value = "Removed project from Local Room Vault."
    }
  }

  fun deleteCustomDexEntry(entryId: String) {
    viewModelScope.launch {
      localProjectRepository.deleteCustomDexEntry(entryId)
      _statusBannerMessage.value = "Removed custom species from Local Room Vault."
    }
  }

  fun saveCurrentFusionAsSidebarAsset(customName: String, category: AssetCategory) {
    viewModelScope.launch {
      val pkmn = _selectedPokemon.value
      val cfg = _fusionConfig.value
      val asset = CustomStudioAsset(
        name = customName.ifBlank { "${pkmn.name} ${category.badge} Rig" },
        category = category.label,
        consoleLineage = pkmn.consoleOriginSystem,
        chipAddon = _hardwareRegistryState.value.convergedVisuals.signatureSummary.take(40),
        spriteSeedId = pkmn.dexNumber.toLong(),
        shaderFormula = "BLEND:${(cfg.pixelTo3dBlend * 100).toInt()}|VOX:${(cfg.voxelExtrusionDepth * 100).toInt()}|CRT:${(cfg.crtScanlineIntensity * 100).toInt()}",
        projectId = activePersistenceProjectKey(),
      )
      localProjectRepository.addStudioAsset(asset)
      _selectedSidebarCategory.value = category
      audioEngine.playSfx(StudioSfxType.ITEM_USE)
      _statusBannerMessage.value = "Pinned '${asset.name}' to [${category.label}] in Local Room Vault!"
    }
  }

  fun applyEditedPaletteToActivePokemon(primaryHex: String, secondaryHex: String) {
    viewModelScope.launch {
      val updated = _selectedPokemon.value.copy(
        primaryHex = primaryHex,
        secondaryHex = secondaryHex,
        isUserModified = true,
      )
      localDexRepository.upsertLocalPokemon(updated)
      _selectedPokemon.value = updated
      if (_activeProjectId.value != null) _hasUnsavedChanges.value = true
      audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
      _statusBannerMessage.value = "Applied PPU palette ($primaryHex / $secondaryHex) to #${updated.dexNumber} ${updated.name}!"
    }
  }

  fun deleteCustomSidebarAsset(assetId: String) {
    viewModelScope.launch {
      localProjectRepository.deleteStudioAsset(assetId)
    }
  }

  fun notifyStatusBanner(message: String) {
    _statusBannerMessage.value = message
  }

  // =========================================================================
  // 5 PLAYABLE SIDE MODES (Room v6 Persisted Records)
  // =========================================================================

  private suspend fun restoreSideModeRecordFromRoom(projectKey: String) {
    val saved = persistenceDao.getSideModeRecord(projectKey) ?: SideModeRecordEntity(projectId = projectKey)
    withContext(Dispatchers.Main) {
      _sideModesState.update { s ->
        s.copy(
          record = saved,
          tower = s.tower.copy(currentStreak = saved.battleTowerCurrentStreak),
          snap = LentalSnapEngine.createSession(_gameTestState.value.activeRegionId),
        )
      }
      _campaignState.update { c ->
        val syncedRibbons = (c.completedChapterIds.size * 2 + saved.contestRibbonsWon).coerceAtMost(99)
        c.copy(animeRibbonsAndKeys = maxOf(c.animeRibbonsAndKeys, syncedRibbons))
      }
    }
  }

  private fun persistSideModeRecord(transform: (SideModeRecordEntity) -> SideModeRecordEntity) {
    val projectKey = activePersistenceProjectKey()
    val base = _sideModesState.value.record.let {
      if (it.projectId == projectKey) it else it.copy(projectId = projectKey)
    }
    val updated = transform(base).copy(
      projectId = projectKey,
      updatedAtEpochMs = System.currentTimeMillis(),
    )
    _sideModesState.update { it.copy(record = updated) }
    viewModelScope.launch(Dispatchers.IO) {
      persistenceDao.upsertSideModeRecord(updated)
    }
  }

  fun selectSideMode(mode: SideModeType) {
    _sideModesState.update { s ->
      val syncedSnap = if (mode == SideModeType.LENTAL_SNAP && s.snap.regionId != _gameTestState.value.activeRegionId) {
        LentalSnapEngine.createSession(_gameTestState.value.activeRegionId)
      } else {
        s.snap
      }
      s.copy(activeMode = mode, snap = syncedSnap)
    }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  // Mode 1: Battle Tower / Frontier Streak
  fun startBattleTowerGauntlet() {
    val party = _gameTestState.value.activePartyDexIds
    val streak = _sideModesState.value.record.battleTowerCurrentStreak
    val started = BattleTowerEngine.startGauntlet(
      partyDexIds = party,
      resolveEntity = { findPokemonByDex(it) },
      startingStreak = streak,
    )
    _sideModesState.update { it.copy(tower = started) }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun executeBattleTowerMove(move: BattleMoveSpec) {
    val outcome = BattleTowerEngine.executeTurn(
      state = _sideModesState.value.tower,
      move = move,
      resolveEntity = { findPokemonByDex(it) },
    )
    _sideModesState.update { it.copy(tower = outcome.nextState) }
    audioEngine.playSfx(outcome.sfxCue)
    if (outcome.bpAwardedNow > 0 || outcome.newStreak != null) {
      persistSideModeRecord { rec ->
        val nextStreak = outcome.newStreak ?: rec.battleTowerCurrentStreak
        rec.copy(
          battleTowerCurrentStreak = nextStreak,
          battleTowerBestStreak = maxOf(rec.battleTowerBestStreak, nextStreak),
          battlePoints = rec.battlePoints + outcome.bpAwardedNow,
        )
      }
      if (outcome.nextState.gauntletCompleted) {
        _statusBannerMessage.value = "FRONTIER SYMBOL EARNED! Cleared all 7 Battle Tower rounds (+${outcome.bpAwardedNow} BP)!"
      }
    }
  }

  fun switchBattleTowerSlot(slotIndex: Int) {
    _sideModesState.update { it.copy(tower = BattleTowerEngine.switchPlayerSlot(it.tower, slotIndex)) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun advanceBattleTowerRound() {
    _sideModesState.update { s ->
      s.copy(tower = BattleTowerEngine.advanceToNextRound(s.tower) { findPokemonByDex(it) })
    }
    audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
  }

  fun redeemBattleTowerBpReward(reward: TowerBpReward) {
    val currentBp = _sideModesState.value.record.battlePoints
    if (currentBp < reward.bpCost) {
      _statusBannerMessage.value = "Need ${reward.bpCost} BP to redeem ${reward.label} (Wallet: $currentBp BP)."
      audioEngine.playSfx(StudioSfxType.UI_CANCEL)
      return
    }
    persistSideModeRecord { rec ->
      rec.copy(battlePoints = (rec.battlePoints - reward.bpCost).coerceAtLeast(0))
    }
    viewModelScope.launch(Dispatchers.IO) {
      val existing = persistenceDao.getItemById(reward.itemId)
      if (existing != null) {
        persistenceDao.upsertItem(existing.copy(quantity = existing.quantity + reward.grantQuantity))
      } else {
        val fallback = StudioItemCatalog.defaultItems.firstOrNull { it.id == reward.itemId }
          ?: StudioItemEntity(
            id = reward.itemId,
            name = reward.label,
            category = "HOLD_ITEM",
            description = reward.description,
            effectTag = "HOLD:${reward.itemId.uppercase()}",
            quantity = 0,
            accentHex = "#FFD166",
          )
        persistenceDao.upsertItem(fallback.copy(quantity = fallback.quantity + reward.grantQuantity))
      }
    }
    audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
    _statusBannerMessage.value = "Redeemed ${reward.label} for ${reward.bpCost} BP! Added directly to your Bag."
  }

  // Mode 2: Prism Contest & Showcase Appeal Stage
  fun startPrismContest(category: ContestCategory) {
    val lead = findPokemonByDex(_gameTestState.value.activeLeadDexId)
    val started = PrismContestEngine.startContest(
      category = category,
      playerName = _playerTrainer.value.name,
      leadPokemon = lead,
    )
    _sideModesState.update { it.copy(contest = started) }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun performPrismContestAppeal(appeal: ContestAppealSpec) {
    val outcome = PrismContestEngine.performAppealRound(_sideModesState.value.contest, appeal)
    _sideModesState.update { it.copy(contest = outcome.nextState) }
    audioEngine.playSfx(if (outcome.ribbonAwarded) StudioSfxType.LEVEL_UP else StudioSfxType.CAPTURE_SPARKLE)
    if (outcome.nextState.isFinished) {
      persistSideModeRecord { rec ->
        rec.copy(
          contestRibbonsWon = rec.contestRibbonsWon + if (outcome.ribbonAwarded) 1 else 0,
          contestBestScore = maxOf(rec.contestBestScore, outcome.finalPlayerScore),
        )
      }
      if (outcome.ribbonAwarded) {
        _campaignState.update { c ->
          c.copy(animeRibbonsAndKeys = (c.animeRibbonsAndKeys + 1).coerceAtMost(99))
        }
        _statusBannerMessage.value = "Won the ${outcome.nextState.category.label} Prism Ribbon (${outcome.finalPlayerScore}♥)! Added to Campaign Ribbons."
      }
    }
  }

  // Mode 3: Lental Photosphere Snap
  fun stepLentalSnapFrame() {
    _sideModesState.update { it.copy(snap = LentalSnapEngine.stepFrame(it.snap)) }
  }

  fun tossSnapIlluminaOrb() {
    val prev = _sideModesState.value.snap
    val next = LentalSnapEngine.tossIlluminaOrb(prev)
    if (next != prev) {
      _sideModesState.update { it.copy(snap = next) }
      audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
    }
  }

  fun tossSnapApple() {
    val prev = _sideModesState.value.snap
    val next = LentalSnapEngine.tossApple(prev)
    if (next != prev) {
      _sideModesState.update { it.copy(snap = next) }
      audioEngine.playSfx(StudioSfxType.ITEM_USE)
    }
  }

  fun nextSnapSubject() {
    _sideModesState.update { it.copy(snap = LentalSnapEngine.nextSubject(it.snap)) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun captureLentalSnapPhoto() {
    val snap = _sideModesState.value.snap
    val species = findPokemonByDex(snap.subjectDex)
    val (nextSnap, shot) = LentalSnapEngine.capturePhoto(
      state = snap,
      speciesName = species.name,
      timeOfDay = _gameTestState.value.timeOfDay,
    )
    _sideModesState.update { it.copy(snap = nextSnap) }
    audioEngine.playSfx(if (shot.starRating >= 4) StudioSfxType.LEVEL_UP else StudioSfxType.CAPTURE_SPARKLE)
    if (shot.totalScore > _sideModesState.value.record.bestSnapScore) {
      val caption = "${shot.speciesName} (${shot.tierLabel} • ${shot.pose.label})"
      persistSideModeRecord { rec ->
        rec.copy(
          bestSnapScore = shot.totalScore,
          bestSnapStarRating = shot.starRating,
          bestSnapCaption = caption,
        )
      }
      _statusBannerMessage.value = "NEW PHOTOSPHERE RECORD! $caption — ${shot.totalScore} pts!"
    }
  }

  // Mode 4: Mystery Rift Dungeon Crawl
  fun startMysteryRiftDungeon() {
    val seed = (System.currentTimeMillis() and 0x7FFF).toInt().coerceAtLeast(1)
    val started = MysteryRiftEngine.startDungeon(
      regionId = _gameTestState.value.activeRegionId,
      seed = seed,
      resolveName = { findPokemonByDex(it).name },
    )
    _sideModesState.update { it.copy(rift = started) }
    persistSideModeRecord { rec ->
      rec.copy(deepestRiftFloor = maxOf(rec.deepestRiftFloor, 1))
    }
    audioEngine.playSfx(StudioSfxType.DOOR_WARP_SWOOSH)
  }

  fun stepMysteryRift(dRow: Int, dCol: Int, useSignatureSkill: Boolean = false) {
    val outcome = MysteryRiftEngine.stepOrAttack(
      state = _sideModesState.value.rift,
      dRow = dRow,
      dCol = dCol,
      useSignatureSkill = useSignatureSkill,
      resolveName = { findPokemonByDex(it).name },
    )
    _sideModesState.update { it.copy(rift = outcome.nextState) }
    outcome.sfxCue?.let { audioEngine.playSfx(it) }
    if (outcome.reachedNewFloor != null || outcome.guardianDefeated) {
      persistSideModeRecord { rec ->
        rec.copy(
          deepestRiftFloor = maxOf(rec.deepestRiftFloor, outcome.reachedNewFloor ?: outcome.nextState.floorNumber),
          riftGuardiansDefeated = rec.riftGuardiansDefeated + if (outcome.guardianDefeated) 1 else 0,
        )
      }
      if (outcome.guardianDefeated) {
        _statusBannerMessage.value = "MYSTERY RIFT CLEARED! Defeated the Floor-5 Rift Guardian!"
      }
    }
  }

  fun useMysteryRiftOranBerry() {
    val outcome = MysteryRiftEngine.useOranBerry(_sideModesState.value.rift)
    _sideModesState.update { it.copy(rift = outcome.nextState) }
    outcome.sfxCue?.let { audioEngine.playSfx(it) }
  }

  // Mode 5: Ranger Capture Styler & Prism Camp Bonding
  fun stepRangerWildMovement() {
    _sideModesState.update { it.copy(ranger = RangerCampEngine.stepWildMovement(it.ranger)) }
  }

  fun beginRangerLoopDrag(normX: Float, normY: Float) {
    _sideModesState.update { it.copy(ranger = RangerCampEngine.beginDrag(it.ranger, normX, normY)) }
  }

  fun stepRangerLoopDrag(normX: Float, normY: Float) {
    val outcome = RangerCampEngine.stepLoopDrag(_sideModesState.value.ranger, normX, normY)
    _sideModesState.update { it.copy(ranger = outcome.nextState) }
    when {
      outcome.justCaptured -> {
        audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
        persistSideModeRecord { rec ->
          rec.copy(rangerCapturesCompleted = rec.rangerCapturesCompleted + 1)
        }
        _statusBannerMessage.value = "Ranger Capture Complete! ${outcome.nextState.targetName} is ready to recruit!"
      }
      outcome.justCompletedLoop -> audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
      outcome.lineBroken -> audioEngine.playSfx(StudioSfxType.UI_CANCEL)
    }
  }

  fun endRangerLoopDrag() {
    _sideModesState.update { it.copy(ranger = RangerCampEngine.endDrag(it.ranger)) }
  }

  fun selectNextRangerTarget() {
    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == _gameTestState.value.activeRegionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    val pool = (chapter.encounterPoolDexIds + listOf(448, 25, 133, 658, 384)).distinct()
    val currentIdx = pool.indexOf(_sideModesState.value.ranger.targetDex).coerceAtLeast(0)
    val nextDex = pool[(currentIdx + 1) % pool.size]
    val nextEnt = findPokemonByDex(nextDex)
    _sideModesState.update { it.copy(ranger = RangerCampEngine.createTrial(nextDex, nextEnt.name)) }
    audioEngine.playSfx(StudioSfxType.UI_HOVER)
  }

  fun recruitRangerTargetToParty() {
    val ranger = _sideModesState.value.ranger
    if (!ranger.isCaptured) return
    markAtlasCaptured(ranger.targetDex)
    addPokemonToActiveParty(ranger.targetDex)
    selectNextRangerTarget()
  }

  fun performPrismCampActivity(activity: CampActivityType) {
    val lead = findPokemonByDex(_gameTestState.value.activeLeadDexId)
    val (nextBond, nextCamp) = RangerCampEngine.performCampActivity(
      currentBondGauge = _gameTestState.value.bondGauge,
      activity = activity,
      partnerName = lead.name,
      campState = _sideModesState.value.camp,
    )
    if (activity.healAll) {
      healFullParty()
    }
    _gameTestState.update { it.copy(bondGauge = nextBond) }
    _sideModesState.update { it.copy(camp = nextCamp) }
    persistSideModeRecord { rec ->
      rec.copy(campMealsServed = rec.campMealsServed + 1)
    }
    audioEngine.playSfx(StudioSfxType.HEAL_CHIME)
    _statusBannerMessage.value = nextCamp.lastActivityLabel
  }

  // ===============================================================================================
  // SAVED HERO AVATAR COLD-START RESTORE & STANDALONE `.prismrom` COMPARISON CARTRIDGE HOOKS
  // ===============================================================================================

  private suspend fun restoreSavedHeroAvatarBitmapFromRoom(projectKey: String) {
    val savedHeroSprite = persistenceDao.getAllSavedSpritesSnapshot()
      .firstOrNull { it.spriteSeedId == 0 && it.projectId == projectKey }
    if (savedHeroSprite != null) {
      val palette = SpritePixelMatrixEngine.deserializePaletteJson(savedHeroSprite.paletteJson)
      val firstFrame = SpritePixelMatrixEngine.deserializeFramesRleJson(savedHeroSprite.framesRleJson).firstOrNull()
      if (firstFrame != null) {
        val heroBmp = SpritePixelMatrixEngine.renderFrameToBitmap(firstFrame, palette, scale = 4)
        withContext(Dispatchers.Main) {
          _spriteEditorState.update {
            it.copy(
              playerCustomSpriteBitmap = heroBmp,
              useCustomPlayerAvatarBitmap = true,
            )
          }
        }
      }
    }
  }

  private suspend fun collectCurrentRegionMapOverrides(projectKey: String): Map<String, List<Int>> {
    val overrides = linkedMapOf<String, List<Int>>()
    MasterCanonTemplateCatalog.worldChapters.forEach { chapter ->
      val saved = persistenceDao.getSavedMap(mapStorageKey(projectKey, chapter.id))
      val tiles = saved?.tilesCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
        ?.takeIf { it.size == MasterCanonTemplateCatalog.MAP_GRID_SIZE * MasterCanonTemplateCatalog.MAP_GRID_SIZE }
        ?: chapter.defaultMapTiles
      overrides[chapter.id] = tiles
    }
    return overrides
  }

  private suspend fun collectCurrentHeroAvatarPayload(projectKey: String): Triple<String, String, Boolean> {
    val editor = _spriteEditorState.value
    val savedHero = persistenceDao.getAllSavedSpritesSnapshot()
      .firstOrNull { it.spriteSeedId == 0 && it.projectId == projectKey }
    val rle = if (savedHero != null) {
      SpritePixelMatrixEngine.deserializeFramesRleJson(savedHero.framesRleJson)
        .firstOrNull()
        ?.let { SpritePixelMatrixEngine.encodeFrameRle(it) }
        .orEmpty()
    } else if (editor.editingTarget == SpriteEditTarget.PLAYER_AVATAR && editor.useCustomPlayerAvatarBitmap) {
      SpritePixelMatrixEngine.encodeFrameRle(editor.currentFrame)
    } else {
      ""
    }
    val palJson = savedHero?.paletteJson
      ?: if (rle.isNotEmpty()) SpritePixelMatrixEngine.serializePaletteJson(editor.paletteArgb) else ""
    return Triple(rle, palJson, editor.useCustomPlayerAvatarBitmap && rle.isNotEmpty())
  }

  fun refreshCompiledRoms() {
    viewModelScope.launch(Dispatchers.IO) {
      _compiledRoms.value = PrismRomPackageEngine.listCompiledRoms(appContext)
    }
  }

  fun generateAllTenComparisonRoms() {
    viewModelScope.launch(Dispatchers.IO) {
      val projectKey = activePersistenceProjectKey()
      val title = activeProject.value?.title?.ifBlank { "Pokémon: Prism Resonance" } ?: "Pokémon: Prism Resonance"
      val allIds = _hardwareRegistryState.value.allPlatforms.map { it.id }
      val gt = _gameTestState.value
      val maps = collectCurrentRegionMapOverrides(projectKey)
      val (heroRle, heroPal, useHeroBmp) = collectCurrentHeroAvatarPayload(projectKey)
      val linkedRefs = linkedAssetDao?.getLinkedAssetsForProjectSnapshot(projectKey).orEmpty()
      val enabledAddons = addonPackDao?.getEnabledAddonsForProjectSnapshot(projectKey)
        ?.filter { it.enabled }
        ?.map { it.packId }
        .orEmpty()
      val addonMeta = if (enabledAddons.isNotEmpty()) {
        val enabledSet = enabledAddons.toSet()
        addonPackDao?.getAllAddonPacksSnapshot()?.filter { it.packId in enabledSet }.orEmpty()
      } else {
        emptyList()
      }
      val customAudio = linkedAudioDao?.getCustomAudioTracksForProjectSnapshot(projectKey).orEmpty()
      val audioAssignments = linkedAudioDao?.getAssignmentsForProjectSnapshot(projectKey).orEmpty()
      val roms = PrismRomPackageEngine.compileAllTenComparisonRoms(
        romTitle = title,
        allCatalogIds = allIds,
        activeRegionId = gt.activeRegionId,
        playerRow = gt.playerRow,
        playerCol = gt.playerCol,
        regionMapOverrides = maps,
        playerTrainer = _playerTrainer.value,
        playerCustomAvatarRle = heroRle,
        playerCustomAvatarPaletteJson = heroPal,
        useCustomPlayerAvatarBitmap = useHeroBmp,
        partyDexIds = gt.activePartyDexIds,
        partyLevels = gt.partyLevelMap,
        heldItemsMap = gt.heldItemsMap,
        completedRegionIds = _campaignState.value.completedChapterIds,
        sideModeRecord = _sideModesState.value.record,
        linkedAssetReferences = linkedRefs,
        enabledAddonPackIds = enabledAddons,
        addonPackMetadata = addonMeta,
        customAudioTracks = customAudio,
        audioAssignments = audioAssignments,
      )
      roms.forEach { PrismRomPackageEngine.saveRomToLibrary(appContext, it) }
      _compiledRoms.value = PrismRomPackageEngine.listCompiledRoms(appContext)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.LEVEL_UP)
        _statusBannerMessage.value = "Compiled all 10 Comparison ROMs for '$title'! Ready to Launch Standalone or Install Home Icons."
      }
    }
  }

  fun compileCurrentStudioRom() {
    viewModelScope.launch(Dispatchers.IO) {
      val projectKey = activePersistenceProjectKey()
      val title = activeProject.value?.title?.ifBlank { "Pokémon: Prism Resonance" } ?: "Pokémon: Prism Resonance"
      val hw = _hardwareRegistryState.value
      val gt = _gameTestState.value
      val maps = collectCurrentRegionMapOverrides(projectKey)
      val (heroRle, heroPal, useHeroBmp) = collectCurrentHeroAvatarPayload(projectKey)
      val linkedRefs = linkedAssetDao?.getLinkedAssetsForProjectSnapshot(projectKey).orEmpty()
      val enabledAddons = addonPackDao?.getEnabledAddonsForProjectSnapshot(projectKey)
        ?.filter { it.enabled }
        ?.map { it.packId }
        .orEmpty()
      val addonMeta = if (enabledAddons.isNotEmpty()) {
        val enabledSet = enabledAddons.toSet()
        addonPackDao?.getAllAddonPacksSnapshot()?.filter { it.packId in enabledSet }.orEmpty()
      } else {
        emptyList()
      }
      val customAudio = linkedAudioDao?.getCustomAudioTracksForProjectSnapshot(projectKey).orEmpty()
      val audioAssignments = linkedAudioDao?.getAssignmentsForProjectSnapshot(projectKey).orEmpty()
      val rom = PrismRomPackageEngine.compileCurrentStudioRom(
        romTitle = title,
        activePlatformIds = hw.activePlatformIds,
        allCatalogIds = hw.allPlatforms.map { it.id },
        disciplineMode = hw.disciplineMode,
        characterMixMode = hw.characterMixMode,
        extraVisualAudio = hw.extraPretty,
        pixelTo3dBlend = _fusionConfig.value.pixelTo3dBlend,
        hardwareSummaryLabel = hw.activeRuntimeLabel,
        activeRegionId = gt.activeRegionId,
        playerRow = gt.playerRow,
        playerCol = gt.playerCol,
        regionMapOverrides = maps,
        playerTrainer = _playerTrainer.value,
        playerCustomAvatarRle = heroRle,
        playerCustomAvatarPaletteJson = heroPal,
        useCustomPlayerAvatarBitmap = useHeroBmp,
        partyDexIds = gt.activePartyDexIds,
        partyLevels = gt.partyLevelMap,
        heldItemsMap = gt.heldItemsMap,
        completedRegionIds = _campaignState.value.completedChapterIds,
        sideModeRecord = _sideModesState.value.record,
        linkedAssetReferences = linkedRefs,
        enabledAddonPackIds = enabledAddons,
        addonPackMetadata = addonMeta,
        customAudioTracks = customAudio,
        audioAssignments = audioAssignments,
      )
      PrismRomPackageEngine.saveRomToLibrary(appContext, rom)
      _compiledRoms.value = PrismRomPackageEngine.listCompiledRoms(appContext)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
        _statusBannerMessage.value = "Compiled custom Studio ROM '${rom.editionSubtitle}' (${hw.activePlatformIds.size} HW locked)!"
      }
    }
  }

  fun importPrismRomJson(rawJson: String) {
    viewModelScope.launch(Dispatchers.IO) {
      val parsed = PrismRomPackageEngine.parseRom(rawJson)
      parsed.onSuccess { rom ->
        PrismRomPackageEngine.saveRomToLibrary(appContext, rom)
        _compiledRoms.value = PrismRomPackageEngine.listCompiledRoms(appContext)
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.LEVEL_UP)
          _statusBannerMessage.value = "Imported '${rom.editionSubtitle}' (.prismrom) into ROM library!"
        }
      }.onFailure { err ->
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.UI_CANCEL)
          _statusBannerMessage.value = "Invalid .prismrom file: ${err.localizedMessage ?: "Parse error"}"
        }
      }
    }
  }

  suspend fun exportPrismRomJson(romId: String): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val rom = PrismRomPackageEngine.loadRomById(appContext, romId)
        ?: _compiledRoms.value.firstOrNull { it.romId == romId }
        ?: error("Compiled ROM '$romId' not found.")
      PrismRomPackageEngine.serializeRom(rom)
    }
  }

  fun deleteCompiledRom(romId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      PrismRomPackageEngine.deleteRomFromLibrary(appContext, romId)
      _compiledRoms.value = PrismRomPackageEngine.listCompiledRoms(appContext)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "Removed compiled ROM from library."
      }
    }
  }

  /**
   * Loads a compiled [PrismRomCartridge] inside the isolated standalone [com.example.PrismRomPlayerActivity],
   * locking hardware shaders, audio DSP traits, 22-region maps, Hero Avatar, 6-slot party, and Side Mode records.
   */
  fun loadStandaloneRomCartridge(cartridge: PrismRomCartridge) {
    val allSpecs = _hardwareRegistryState.value.allPlatforms
    val allIds = allSpecs.map { it.id }.toSet()
    val lockedIds = if (cartridge.useAllCatalogPlatforms || cartridge.activePlatformIds.isEmpty()) {
      allIds.ifEmpty { UniversalHardwareRegistry.defaultCuratedHardwareIds }
    } else {
      cartridge.activePlatformIds.toSet()
    }
    _fusionConfig.update {
      it.copy(
        presetName = cartridge.editionSubtitle,
        pixelTo3dBlend = cartridge.pixelTo3dBlend.coerceIn(0f, 1f),
        activeChipIds = lockedIds,
      )
    }
    recomputeHardwareConvergence(
      allPlatforms = allSpecs,
      activeIds = lockedIds,
      disciplineMode = cartridge.disciplineMode,
      characterMixMode = cartridge.characterMixMode,
      extraPretty = cartridge.extraVisualAudio,
      runtimePresetId = cartridge.comparisonTag,
      runtimeLabel = cartridge.editionSubtitle,
      isTourActive = false,
      tourStepLabel = "",
    )
    _playerTrainer.value = cartridge.playerTrainer
    _selectedViewportTrainer.value = cartridge.playerTrainer

    if (cartridge.useCustomPlayerAvatarBitmap && cartridge.playerCustomAvatarRle.isNotBlank()) {
      val palette = SpritePixelMatrixEngine.deserializePaletteJson(cartridge.playerCustomAvatarPaletteJson)
      val frame = SpritePixelMatrixEngine.decodeFrameRle(cartridge.playerCustomAvatarRle)
      val heroBmp = SpritePixelMatrixEngine.renderFrameToBitmap(frame, palette, scale = 4)
      _spriteEditorState.update {
        it.copy(playerCustomSpriteBitmap = heroBmp, useCustomPlayerAvatarBitmap = true)
      }
    } else {
      _spriteEditorState.update { it.copy(useCustomPlayerAvatarBitmap = false) }
    }

    val chapter = MasterCanonTemplateCatalog.worldChapters.firstOrNull { it.id == cartridge.activeRegionId }
      ?: MasterCanonTemplateCatalog.worldChapters.first()
    val regionTiles = cartridge.regionMapOverrides[chapter.id]
      ?.takeIf { it.size == MasterCanonTemplateCatalog.MAP_GRID_SIZE * MasterCanonTemplateCatalog.MAP_GRID_SIZE }
      ?: chapter.defaultMapTiles
    _activeMapRegionId.value = chapter.id
    _mapGrid.value = regionTiles

    val completedSet = cartridge.completedRegionIds.toSet()
    val badges = MasterCanonTemplateCatalog.worldChapters.filter { it.id in completedSet }.sumOf { it.gymOrTrialCount }
    _campaignState.value = CampaignProgressionState(
      completedChapterIds = completedSet,
      harmonicShardsCollected = completedSet.size,
      badgesEarned = badges,
      animeRibbonsAndKeys = cartridge.sideModeRecord.contestRibbonsWon,
      partyDexIds = cartridge.partyDexIds.ifEmpty { listOf(25, 6, 94, 448, 658, 384) },
    )

    val party = cartridge.partyDexIds.ifEmpty { listOf(25, 6, 94, 448, 658, 384) }
    _gameTestState.update { gt ->
      gt.copy(
        activeRegionId = chapter.id,
        playerRow = cartridge.playerRow.coerceIn(0, MasterCanonTemplateCatalog.MAP_GRID_SIZE - 1),
        playerCol = cartridge.playerCol.coerceIn(0, MasterCanonTemplateCatalog.MAP_GRID_SIZE - 1),
        activePartyDexIds = party,
        activePartyIndex = 0,
        partyLevelMap = cartridge.partyLevels.ifEmpty { gt.partyLevelMap },
        heldItemsMap = cartridge.heldItemsMap,
        battleLog = listOf("Booted ${cartridge.romTitle} — ${cartridge.editionSubtitle} (${lockedIds.size} HW locked).") + gt.battleLog.take(7),
      )
    }

    _sideModesState.update {
      it.copy(
        record = cartridge.sideModeRecord,
        tower = BattleTowerState(),
        contest = PrismContestState(),
        rift = MysteryRiftState(),
      )
    }
    _audioConsoleState.update { it.copy(activeBgmTheme = chapter.resolveBgmTheme()) }
  }

  // ===============================================================================================
  // PHASE 1: LINKED OFFICIAL/CUSTOM SPRITES & 3D MODELS + SIDE-BY-SIDE COMPARE + REFERENCE SAMPLER
  // ===============================================================================================

  fun selectViewportCompareMode(mode: ViewportCompareMode) {
    _viewportCompareMode.value = mode
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun updateSplitOverlayFraction(fraction: Float) {
    _splitOverlayFraction.value = fraction.coerceIn(0.05f, 0.95f)
  }

  fun selectLinkedReferenceForViewport(
    entry: LinkedAssetCatalogEntry,
    slicedBitmap: Bitmap? = null,
    openFusionTab: Boolean = true,
  ) {
    _activeLinkedReference.value = entry
    _activeLinkedReferenceBitmap.value = slicedBitmap
    _viewportInspectsTrainer.value = false
    if (_viewportCompareMode.value == ViewportCompareMode.PROCEDURAL_ONLY) {
      _viewportCompareMode.value = ViewportCompareMode.SIDE_BY_SIDE
    }
    if (entry.dexNumber in 1..1025) {
      _selectedPokemon.value = findPokemonByDex(entry.dexNumber)
    }
    if (openFusionTab) {
      _activeTab.value = StudioWorkspaceTab.FUSION_ENGINE
    }
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
    _statusBannerMessage.value = "Comparing '${entry.displayName}' in Viewport (${_viewportCompareMode.value.label})."
  }

  fun loadLinkedReferenceIntoSpriteEditor(
    entry: LinkedAssetCatalogEntry,
    preSlicedBitmap: Bitmap? = null,
    sliceConfig: SpriteSheetSliceConfig? = entry.defaultSliceConfig,
    openEditorTab: Boolean = true,
  ) {
    viewModelScope.launch {
      val bmp = preSlicedBitmap ?: withContext(Dispatchers.IO) {
        StudioImageLoaderProvider.loadSoftwareBitmap(appContext, entry.imageUrlOrUri, maxDimensionPx = 512)
          ?: ProceduralCreatureRigEngine.renderSpriteBitmap32(
            dexNumber = entry.dexNumber.coerceIn(1, 1025),
            scale = 2,
          )
      }
      _spriteEditorState.update { st ->
        st.copy(
          referenceBitmap = bmp,
          referenceLabel = entry.displayName,
          referenceUrlOrUri = entry.imageUrlOrUri,
          referenceSliceConfig = sliceConfig,
          onionSkinEnabled = true,
          onionSkinNudgeX = 0,
          onionSkinNudgeY = 0,
        )
      }
      if (openEditorTab) {
        _activeTab.value = StudioWorkspaceTab.SPRITE_EDITOR
      }
      audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
      _statusBannerMessage.value = "Loaded '${entry.displayName}' as Onion-Skin Reference (adjust opacity/nudge or 1-tap sample!)."
    }
  }

  fun loadSlicedSequenceIntoSpriteEditor(
    bitmaps: List<Bitmap>,
    entry: LinkedAssetCatalogEntry,
    sliceConfig: SpriteSheetSliceConfig,
  ) {
    if (bitmaps.isEmpty()) return
    val primaryBmp = bitmaps.first()
    val extractedPalette = SpritePixelMatrixEngine.extractPaletteFromBitmap(
      primaryBmp,
      _selectedPokemon.value.primaryHex,
      _selectedPokemon.value.secondaryHex,
    )
    val quantizedFrames = bitmaps.take(8).map { bmp ->
      SpritePixelMatrixEngine.quantizeBitmapToIndexedGrid(bmp, extractedPalette)
    }
    val previewBmp = SpritePixelMatrixEngine.renderFrameToBitmap(quantizedFrames.first(), extractedPalette, scale = 4)
    _spriteEditorState.update { st ->
      st.copy(
        seedDexNumber = entry.dexNumber.coerceIn(1, 1025),
        spriteName = "${entry.displayName.take(28)} (${quantizedFrames.size}f)",
        paletteArgb = extractedPalette,
        frames = quantizedFrames,
        activeFrameIndex = 0,
        undoStack = st.undoStack.takeLast(19) + listOf(st.currentFrame),
        useCustomBitmapInViewport = true,
        renderedPreviewBitmap = previewBmp,
        referenceBitmap = primaryBmp,
        referenceLabel = "${entry.displayName} (Col ${sliceConfig.col}, Row ${sliceConfig.row})",
        referenceUrlOrUri = entry.imageUrlOrUri,
        referenceSliceConfig = sliceConfig,
        onionSkinEnabled = true,
      )
    }
    _activeTab.value = StudioWorkspaceTab.SPRITE_EDITOR
    audioEngine.playSfx(StudioSfxType.LEVEL_UP)
    _statusBannerMessage.value = "Sliced ${quantizedFrames.size} frames from '${entry.displayName}' into the 16×16 Sprite Editor!"
  }

  fun toggleSpriteOnionSkin() {
    _spriteEditorState.update { it.copy(onionSkinEnabled = !it.onionSkinEnabled) }
  }

  fun updateSpriteOnionSkinOpacity(opacity: Float) {
    _spriteEditorState.update { it.copy(onionSkinOpacity = opacity.coerceIn(0f, 1f)) }
  }

  fun nudgeSpriteOnionSkin(dx: Int, dy: Int) {
    _spriteEditorState.update {
      it.copy(
        onionSkinNudgeX = (it.onionSkinNudgeX + dx).coerceIn(-6, 6),
        onionSkinNudgeY = (it.onionSkinNudgeY + dy).coerceIn(-6, 6),
      )
    }
  }

  fun resetSpriteOnionSkinNudge() {
    _spriteEditorState.update { it.copy(onionSkinNudgeX = 0, onionSkinNudgeY = 0) }
  }

  fun clearSpriteReference() {
    _spriteEditorState.update {
      it.copy(
        referenceBitmap = null,
        referenceLabel = "",
        referenceUrlOrUri = "",
        referenceSliceConfig = null,
      )
    }
  }

  fun toggleSpriteSideBySidePreview() {
    _spriteEditorState.update { it.copy(showSideBySidePreview = !it.showSideBySidePreview) }
  }

  fun sampleReferencePaletteOnly() {
    val ref = _spriteEditorState.value.referenceBitmap ?: return
    val sampledPalette = SpritePixelMatrixEngine.extractPaletteFromBitmap(
      ref,
      _selectedPokemon.value.primaryHex,
      _selectedPokemon.value.secondaryHex,
    )
    _spriteEditorState.update { st ->
      val preview = SpritePixelMatrixEngine.renderFrameToBitmap(st.currentFrame, sampledPalette, scale = 4)
      st.copy(
        paletteArgb = sampledPalette,
        renderedPreviewBitmap = preview,
      )
    }
    audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
    _statusBannerMessage.value = "Sampled 8-color PPU palette from '${_spriteEditorState.value.referenceLabel}'!"
  }

  fun sampleReferencePaletteAndPixels() {
    val ref = _spriteEditorState.value.referenceBitmap ?: return
    val sampledPalette = SpritePixelMatrixEngine.extractPaletteFromBitmap(
      ref,
      _selectedPokemon.value.primaryHex,
      _selectedPokemon.value.secondaryHex,
    )
    val quantizedGrid = SpritePixelMatrixEngine.quantizeBitmapToIndexedGrid(ref, sampledPalette)
    _spriteEditorState.update { st ->
      val updatedFrames = st.frames.toMutableList()
      val idx = st.activeFrameIndex.coerceIn(0, updatedFrames.lastIndex.coerceAtLeast(0))
      if (updatedFrames.isEmpty()) updatedFrames += quantizedGrid else updatedFrames[idx] = quantizedGrid
      val preview = SpritePixelMatrixEngine.renderFrameToBitmap(quantizedGrid, sampledPalette, scale = 4)
      st.copy(
        paletteArgb = sampledPalette,
        frames = updatedFrames,
        undoStack = st.undoStack.takeLast(19) + listOf(st.currentFrame),
        useCustomBitmapInViewport = true,
        renderedPreviewBitmap = preview,
      )
    }
    audioEngine.playSfx(StudioSfxType.LEVEL_UP)
    _statusBannerMessage.value = "Quantized palette + 16×16 pixels from '${_spriteEditorState.value.referenceLabel}' into active frame!"
  }

  fun saveLinkedAssetToRoom(
    entry: LinkedAssetCatalogEntry,
    sliceConfig: SpriteSheetSliceConfig? = entry.defaultSliceConfig,
  ) {
    val dao = linkedAssetDao ?: return
    viewModelScope.launch(Dispatchers.IO) {
      val projectKey = activePersistenceProjectKey()
      val entity = entry.toRoomEntity(projectId = projectKey, sliceOverride = sliceConfig)
      dao.upsertLinkedAsset(entity)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        _statusBannerMessage.value = "Pinned '${entry.displayName}' to Project Linked Vault (Room v7)."
      }
    }
  }

  fun deleteLinkedAssetFromRoom(assetId: String) {
    val dao = linkedAssetDao ?: return
    viewModelScope.launch(Dispatchers.IO) {
      dao.deleteLinkedAssetById(assetId)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "Removed linked reference from Project Vault."
      }
    }
  }

  fun importSafSpriteSheetUri(
    uri: android.net.Uri,
    displayName: String,
    onReadyForSlicer: (LinkedAssetCatalogEntry, Bitmap) -> Unit,
  ) {
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        runCatching {
          appContext.contentResolver.takePersistableUriPermission(
            uri,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        val bmp = StudioImageLoaderProvider.decodeLocalUriBitmap(appContext, uri, maxDimensionPx = 2048)
          ?: return@withContext null
        val defaultTile = when {
          bmp.width >= 256 -> 64
          bmp.width >= 128 -> 32
          else -> 16
        }
        val entry = LinkedAssetCatalogEntry(
          id = "saf_sheet_${System.currentTimeMillis()}",
          dexNumber = _selectedPokemon.value.dexNumber,
          displayName = displayName.ifBlank { "Imported Sprite Sheet" },
          subtitle = "Local Device Import (${bmp.width}×${bmp.height} px) • SAF",
          assetType = LinkedAssetType.SPRITE_SHEET,
          source = LinkedAssetSource.USER_SAF,
          imageUrlOrUri = uri.toString(),
          eraTag = "Local PNG",
          variantTag = "${bmp.width}×${bmp.height}",
          categoryTag = "Local SAF",
          isPixelArt = true,
          defaultSliceConfig = SpriteSheetSliceConfig(gridW = defaultTile, gridH = defaultTile),
        )
        linkedAssetDao?.upsertLinkedAsset(entry.toRoomEntity(activePersistenceProjectKey()))
        entry to bmp
      }
      if (result != null) {
        audioEngine.playSfx(StudioSfxType.CAPTURE_SPARKLE)
        _statusBannerMessage.value = "Imported local sprite sheet '${result.first.displayName}' into Room v7 Vault!"
        onReadyForSlicer(result.first, result.second)
      } else {
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "Unable to decode selected image file."
      }
    }
  }

  fun importSaf3dModelUri(
    uri: android.net.Uri,
    displayName: String,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      runCatching {
        appContext.contentResolver.takePersistableUriPermission(
          uri,
          android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      val cleanName = displayName.ifBlank { "Imported 3D Model" }
      val isObj = cleanName.endsWith(".obj", ignoreCase = true)
      val meshNotes = if (isObj) {
        val text = runCatching {
          appContext.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText().take(512_000)
          }.orEmpty()
        }.getOrDefault("")
        val summary = SpriteSheetSlicerEngine.summarizeObjMeshText(text)
        if (summary.isValidObj) {
          "OBJ Mesh • ${summary.vertexCount} verts • ${summary.faceCount} faces • ${summary.texCoordCount} UVs"
        } else {
          "OBJ 3D Model Reference (SAF Linked)"
        }
      } else {
        "3D Asset / Texture Reference (SAF Linked)"
      }
      val entry = LinkedAssetCatalogEntry(
        id = "saf_3d_${System.currentTimeMillis()}",
        dexNumber = _selectedPokemon.value.dexNumber,
        displayName = cleanName,
        subtitle = meshNotes,
        assetType = LinkedAssetType.MODEL_3D,
        source = LinkedAssetSource.USER_SAF,
        imageUrlOrUri = uri.toString(),
        eraTag = if (isObj) "OBJ 3D" else "GLB/3D",
        variantTag = "SAF 3D",
        categoryTag = "Local SAF",
        isPixelArt = false,
      )
      linkedAssetDao?.upsertLinkedAsset(entry.toRoomEntity(activePersistenceProjectKey(), notes = meshNotes))
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.LEVEL_UP)
        _statusBannerMessage.value = "Linked '$cleanName' ($meshNotes) to Project Vault!"
      }
    }
  }

  // ===============================================================================================
  // PHASE 2: OPT-IN ADD-ON PACKS FOR NON-POKÉMON CUSTOMS IN THE POKÉMON STYLE (PER-PROJECT ISOLATED)
  // ===============================================================================================

  fun openAddonPacksManager() {
    _openResourceManagerToAudioLibrary.value = false
    _openResourceManagerToAddons.value = true
    _activeTab.value = StudioWorkspaceTab.RESOURCE_MANAGER
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun setAddonPackEnabledForActiveProject(packId: String, enabled: Boolean) {
    val dao = addonPackDao ?: return
    val projectKey = activePersistenceProjectKey()
    val projectTitle = activeProject.value?.title ?: "Pokémon: Prism Resonance"
    viewModelScope.launch(Dispatchers.IO) {
      val pack = dao.getAddonPackById(packId)
        ?: StudioAddonPackCatalog.builtInPackEntities.firstOrNull { it.packId == packId }
      if (pack != null && dao.getAddonPackById(packId) == null) {
        dao.upsertAddonPack(pack)
      }
      dao.upsertProjectEnabledAddon(
        ProjectEnabledAddonEntity(
          projectId = projectKey,
          packId = packId,
          enabled = enabled,
          updatedAtEpochMs = System.currentTimeMillis(),
        ),
      )
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(if (enabled) StudioSfxType.UI_CONFIRM else StudioSfxType.UI_CANCEL)
        val packName = pack?.name ?: packId
        _statusBannerMessage.value = if (enabled) {
          "Enabled Add-On Pack '$packName' ONLY for '$projectTitle' (isolated in Add-Ons category)."
        } else {
          "Disabled Add-On Pack '$packName' on '$projectTitle'."
        }
      }
    }
  }

  fun importSafFolderAddonPack(treeUri: android.net.Uri) {
    val dao = addonPackDao ?: return
    viewModelScope.launch(Dispatchers.IO) {
      val result = StudioAddonPackCatalog.importFromSafTreeUri(appContext, treeUri)
      result.onSuccess { packEntity ->
        dao.upsertAddonPack(packEntity)
        // Strict isolation: newly imported SAF packs remain DISABLED by default until opted-in per project.
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.LEVEL_UP)
          _statusBannerMessage.value =
            "Imported SAF Folder Add-On Pack '${packEntity.name}' (${packEntity.assetCount} assets). Toggle ON per project to activate!"
        }
      }.onFailure { err ->
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.UI_CANCEL)
          _statusBannerMessage.value = "SAF Folder Pack import failed: ${err.localizedMessage ?: "No supported assets found"}"
        }
      }
    }
  }

  fun importSafZipAddonPack(zipUri: android.net.Uri, displayName: String) {
    val dao = addonPackDao ?: return
    viewModelScope.launch(Dispatchers.IO) {
      val result = StudioAddonPackCatalog.importFromSafZipUri(appContext, zipUri, displayName)
      result.onSuccess { packEntity ->
        dao.upsertAddonPack(packEntity)
        // Strict isolation: newly imported ZIP packs remain DISABLED by default until opted-in per project.
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.LEVEL_UP)
          _statusBannerMessage.value =
            "Imported ZIP Add-On Pack '${packEntity.name}' (${packEntity.assetCount} assets). Toggle ON per project to activate!"
        }
      }.onFailure { err ->
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.UI_CANCEL)
          _statusBannerMessage.value = "SAF ZIP Pack import failed: ${err.localizedMessage ?: "Invalid archive"}"
        }
      }
    }
  }

  fun deleteCustomAddonPack(packId: String) {
    val dao = addonPackDao ?: return
    viewModelScope.launch(Dispatchers.IO) {
      dao.deleteBindingsForPack(packId)
      dao.deleteCustomAddonPack(packId)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "Removed custom SAF Add-On Pack from local Room v8 catalog."
      }
    }
  }

  private suspend fun resolveAddonAssetSoftwareBitmap(asset: StudioAddonAssetEntry): Bitmap {
    val loaded = if (asset.imageUrlOrUri.isNotBlank()) {
      StudioImageLoaderProvider.loadSoftwareBitmap(appContext, asset.imageUrlOrUri, maxDimensionPx = 512)
    } else {
      null
    }
    return loaded ?: StudioAddonPackCatalog.renderOfflineAddonPlaceholderBitmap(asset, sizePx = 64)
  }

  fun compareAddonAssetInViewport(asset: StudioAddonAssetEntry) {
    viewModelScope.launch {
      val bmp = withContext(Dispatchers.IO) { resolveAddonAssetSoftwareBitmap(asset) }
      selectLinkedReferenceForViewport(
        entry = asset.toLinkedCatalogEntry(),
        slicedBitmap = bmp,
        openFusionTab = true,
      )
    }
  }

  fun traceAddonAssetInSpriteEditor(asset: StudioAddonAssetEntry) {
    viewModelScope.launch {
      val bmp = withContext(Dispatchers.IO) { resolveAddonAssetSoftwareBitmap(asset) }
      loadLinkedReferenceIntoSpriteEditor(
        entry = asset.toLinkedCatalogEntry(),
        preSlicedBitmap = bmp,
        sliceConfig = asset.defaultSliceConfig,
        openEditorTab = true,
      )
    }
  }

  fun prepareAddonAssetForSlicer(
    asset: StudioAddonAssetEntry,
    onReady: (LinkedAssetCatalogEntry, Bitmap) -> Unit,
  ) {
    viewModelScope.launch {
      val bmp = withContext(Dispatchers.IO) { resolveAddonAssetSoftwareBitmap(asset) }
      onReady(asset.toLinkedCatalogEntry(), bmp)
    }
  }

  // ===============================================================================================
  // PHASE 3: POKÉMON MUSIC LIBRARY, OFFICIAL CRIES A/B, SAF AUDIO IMPORT & REGION/BATTLE ASSIGNMENTS
  // ===============================================================================================

  fun openAudioLibraryManager() {
    _openResourceManagerToAddons.value = false
    _openResourceManagerToAudioLibrary.value = true
    _activeTab.value = StudioWorkspaceTab.RESOURCE_MANAGER
    audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
  }

  fun assignAudioTrackToSlot(
    slotKey: String,
    track: LinkedAudioTrackSpec,
  ) {
    val dao = linkedAudioDao ?: return
    val projectKey = activePersistenceProjectKey()
    val preferredMode = _audioConsoleState.value.playbackEngineMode.token
    viewModelScope.launch(Dispatchers.IO) {
      dao.upsertAssignment(
        ProjectAudioAssignmentEntity(
          projectId = projectKey,
          slotKey = slotKey,
          trackId = track.trackId,
          trackTitle = track.title,
          preferredEngineMode = preferredMode,
          fallbackDspThemeId = track.fallbackBgmThemeId.id,
          updatedAtEpochMs = System.currentTimeMillis(),
        ),
      )
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CONFIRM)
        val slotLabel = LinkedPokemonAudioCatalog.allAssignmentSlots.firstOrNull { it.slotKey == slotKey }?.label ?: slotKey
        _statusBannerMessage.value = "Assigned '${track.title}' to $slotLabel (saved to Room v9)!"
      }
    }
  }

  fun clearAudioAssignmentForSlot(slotKey: String) {
    val dao = linkedAudioDao ?: return
    val projectKey = activePersistenceProjectKey()
    viewModelScope.launch(Dispatchers.IO) {
      dao.deleteAssignment(projectKey, slotKey)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "Restored default Omni-Hardware DSP theme for slot '$slotKey'."
      }
    }
  }

  fun importSafAudioFile(
    fileUri: android.net.Uri,
    displayName: String,
  ) {
    val dao = linkedAudioDao ?: return
    val projectKey = activePersistenceProjectKey()
    viewModelScope.launch(Dispatchers.IO) {
      val result = LinkedPokemonAudioCatalog.importSafAudioFileUri(appContext, fileUri, displayName, projectKey)
      result.onSuccess { entity ->
        dao.upsertAudioTrack(entity)
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.LEVEL_UP)
          _statusBannerMessage.value = "Imported local SAF audio '${entity.title}' into Audio Library!"
        }
      }.onFailure { err ->
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.UI_CANCEL)
          _statusBannerMessage.value = "SAF audio import failed: ${err.localizedMessage ?: "Unsupported file"}"
        }
      }
    }
  }

  fun importSafAudioFolder(treeUri: android.net.Uri) {
    val dao = linkedAudioDao ?: return
    val projectKey = activePersistenceProjectKey()
    viewModelScope.launch(Dispatchers.IO) {
      val result = LinkedPokemonAudioCatalog.importSafAudioFolderUri(appContext, treeUri, projectKey)
      result.onSuccess { entities ->
        dao.upsertAudioTracks(entities)
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.LEVEL_UP)
          _statusBannerMessage.value = "Imported ${entities.size} local SAF audio track(s) into Audio Library!"
        }
      }.onFailure { err ->
        withContext(Dispatchers.Main) {
          audioEngine.playSfx(StudioSfxType.UI_CANCEL)
          _statusBannerMessage.value = "SAF audio folder import failed: ${err.localizedMessage ?: "No audio files found"}"
        }
      }
    }
  }

  fun deleteCustomAudioTrack(trackId: String) {
    val dao = linkedAudioDao ?: return
    viewModelScope.launch(Dispatchers.IO) {
      dao.deleteAudioTrackById(trackId)
      withContext(Dispatchers.Main) {
        audioEngine.playSfx(StudioSfxType.UI_CANCEL)
        _statusBannerMessage.value = "Removed custom SAF audio track from Room v9 library."
      }
    }
  }

  companion object {
    const val DEFAULT_LOCAL_PROJECT_KEY = LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID
    val builtInSidebarAssets: List<BuiltInAssetItem> = StudioViewModelHelpers.builtInSidebarAssets
  }
}

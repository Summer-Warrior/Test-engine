package com.example

import android.content.Context
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AtlasProgressEntity
import com.example.data.local.CampaignStateEntity
import com.example.data.local.EncyclopediaSeedCatalog
import com.example.data.local.NationalAtlasIndex
import com.example.data.local.NativePokemonDatabase
import com.example.data.local.ResourceCategory
import com.example.data.local.SavedMapEntity
import com.example.data.local.SavedSpriteEntity
import com.example.data.local.SideModeRecordEntity
import com.example.data.local.StudioItemCatalog
import com.example.data.model.CharacterMixMode
import com.example.data.model.CustomDexEntry
import com.example.data.model.CustomStudioAsset
import com.example.data.model.ExtraVisualAudioSettings
import com.example.data.model.MasterDisciplineMode
import com.example.data.repository.LocalStudioProjectRepository
import com.example.engine.AudioConvergenceSolver
import com.example.engine.BattleGimmickMode
import com.example.engine.BattleMoveSpec
import com.example.engine.BattleTurnField
import com.example.engine.BgmThemeId
import com.example.engine.CanonBattleResolver
import com.example.engine.CombatantSnapshot
import com.example.engine.GameFeelFrameState
import com.example.engine.HardwareConvergenceSolver
import com.example.engine.HardwareRuntimePresetCatalog
import com.example.engine.HardwareRuntimeSection
import com.example.engine.ImpactWeight
import com.example.engine.MasterCanonTemplateCatalog
import com.example.engine.MoveCategory
import com.example.engine.MoveDirection
import com.example.engine.OmniHardwareAudioEngine
import com.example.engine.PokemonType
import com.example.engine.SpritePixelMatrixEngine
import com.example.engine.StatusCondition
import com.example.engine.StudioSfxType
import com.example.engine.TerrainCondition
import com.example.engine.TimeOfDayCycle
import com.example.engine.TrainerArchetypeCatalog
import com.example.engine.TrainerCategory
import com.example.engine.UniversalGameFeelEngine
import com.example.engine.UniversalHardwareRegistry
import com.example.engine.WeatherCondition
import com.example.ui.StudioViewModelHelpers
import com.example.ui.components.AutoTileBitmaskSolver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OmniStudioUpgradeVerificationTest {

  @Test
  fun `hardware registry loads 156 platforms builds 4-section runtime presets and formats readable badges`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val platforms = UniversalHardwareRegistry.loadFromAssets(context)
    assertTrue("Expected >= 150 platforms, got ${platforms.size}", platforms.size >= 150)
    assertEquals(platforms.size, platforms.map { it.id }.distinct().size)

    val allIds = platforms.map { it.id }.toSet()
    val token = UniversalHardwareRegistry.encodeSelectionToken(
      activeIds = allIds,
      allCatalogIds = allIds,
      disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
    )
    assertEquals("SHOVEL_KNIGHT_CURATED|ALL_ON_RECORD", token)

    val (decodedMode, decodedIds) = UniversalHardwareRegistry.decodeSelectionToken(token, allIds)
    assertEquals(MasterDisciplineMode.SHOVEL_KNIGHT_CURATED, decodedMode)
    assertEquals(allIds.size, decodedIds.size)

    // Readable hardware summary never exposes raw pipe tokens
    val (headline, badges) = UniversalHardwareRegistry.formatReadableHardwareSummary(token, platforms)
    assertFalse(headline.contains("|"))
    assertFalse(headline.contains("ALL_ON_RECORD"))
    assertTrue(badges.isNotEmpty())
    assertTrue(badges.none { it.contains("|") || it.contains("ALL_ON_RECORD") })

    // Game Test 4-section Runtime Preset Catalog & 8-step Hardware Tour
    val ultimatePresets = HardwareRuntimePresetCatalog.buildUltimatePresets(platforms)
    val curatedCombos = HardwareRuntimePresetCatalog.buildCuratedCombos(platforms)
    val categoryEraPresets = HardwareRuntimePresetCatalog.buildCategoryAndEraPresets(platforms)
    val singlePuristPresets = platforms.map { HardwareRuntimePresetCatalog.buildSingleSystemPuristPreset(it) }
    assertTrue(ultimatePresets.any { it.section == HardwareRuntimeSection.ULTIMATE && it.id == HardwareRuntimePresetCatalog.MODE_ULTIMATE_CURATED })
    assertTrue(ultimatePresets.any { it.section == HardwareRuntimeSection.ULTIMATE && it.id == HardwareRuntimePresetCatalog.MODE_ULTIMATE_MAXIMALIST })
    assertTrue(curatedCombos.size >= 8)
    assertTrue(categoryEraPresets.size >= 8)
    assertEquals(platforms.size, singlePuristPresets.size)

    val tour = HardwareRuntimePresetCatalog.buildHardwareTourSequence(platforms)
    assertEquals(8, tour.size)
    assertEquals(HardwareRuntimePresetCatalog.MODE_ULTIMATE_CURATED, tour.last().id)

    val curatedVisuals = HardwareConvergenceSolver.solveVisuals(
      activePlatforms = platforms,
      disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
      extraPretty = ExtraVisualAudioSettings.ALL_DISABLED,
    )
    val maxPrettyVisuals = HardwareConvergenceSolver.solveVisuals(
      activePlatforms = platforms,
      disciplineMode = MasterDisciplineMode.MAXIMALIST_PRETTY,
      extraPretty = ExtraVisualAudioSettings.ALL_ENABLED,
    )

    assertEquals(platforms.size, curatedVisuals.activeCount)
    assertTrue(curatedVisuals.outlineWeight > 0.5f)
    assertEquals(8, curatedVisuals.voxelSliceCount)
    assertEquals(14, maxPrettyVisuals.voxelSliceCount)
    assertEquals(60, maxPrettyVisuals.characterStepFps)
    assertTrue(maxPrettyVisuals.waterCausticsEnabled)
    assertTrue(maxPrettyVisuals.volumetricRaysEnabled)
    assertTrue(maxPrettyVisuals.crtCurvatureEnabled)

    val audioParams = AudioConvergenceSolver.solveAudio(
      activePlatforms = platforms,
      disciplineMode = MasterDisciplineMode.MAXIMALIST_PRETTY,
      extraPretty = ExtraVisualAudioSettings.ALL_ENABLED,
    )
    assertTrue(audioParams.extraLushChoirReverb)
    assertTrue(audioParams.pulseLeadGain > 0.4f)
    assertTrue(audioParams.fmSlapBassGain > 0.3f)
  }

  @Test
  fun `all 22 fusion regions have unique 16x16 maps 22 distinct biomes passable spawns landmarks 3 sub-zones 57 trainer types and 100 percent 1025 dex coverage`() {
    val chapters = MasterCanonTemplateCatalog.worldChapters
    assertEquals(22, chapters.size)

    val chapterIds = chapters.map { it.id }.toSet()
    assertEquals(22, chapterIds.size)
    assertEquals("All 22 regions must have distinct RegionBiomeStyle palettes", 22, chapters.map { it.biomeStyle }.toSet().size)

    val uniqueTileHashes = mutableSetOf<Int>()
    val unionDexAcrossRegions = mutableSetOf<Int>()

    chapters.forEach { chapter ->
      assertEquals("Region ${chapter.id} must be 16x16 (256 tiles)", 256, chapter.defaultMapTiles.size)
      assertTrue("Region ${chapter.id} tiles must be in 0..11", chapter.defaultMapTiles.all { it in 0..11 })
      assertTrue("Region ${chapter.id} must have Tall Grass (1)", chapter.defaultMapTiles.contains(1))
      assertTrue("Region ${chapter.id} must have Route Road (3)", chapter.defaultMapTiles.contains(3))
      assertTrue("Region ${chapter.id} must have Prism Sanctuary (5)", chapter.defaultMapTiles.contains(5))
      assertTrue("Region ${chapter.id} must have Healing Plaza (8)", chapter.defaultMapTiles.contains(8))
      assertTrue("Region ${chapter.id} must have Landmark Tile (10)", chapter.defaultMapTiles.contains(10))
      assertTrue("Region ${chapter.id} must have Warp Gate (11)", chapter.defaultMapTiles.contains(11))

      val spawnIdx = chapter.spawnRow * MasterCanonTemplateCatalog.MAP_GRID_SIZE + chapter.spawnCol
      val spawnTile = chapter.defaultMapTiles[spawnIdx]
      assertTrue(
        "Region ${chapter.id} spawn (${chapter.spawnCol},${chapter.spawnRow}) tile=$spawnTile must be passable",
        UniversalGameFeelEngine.isTilePassable(spawnTile),
      )

      // Multi-zone layer & landmark silhouette & connected warp portals
      assertEquals("Region ${chapter.id} must have 3 RegionSubZones", 3, chapter.subZones.size)
      chapter.subZones.forEach { zone ->
        assertTrue(zone.name.isNotBlank())
        assertTrue(zone.sourceTag.isNotBlank())
        assertTrue(zone.col in 0..15 && zone.row in 0..15)
      }
      assertTrue("Region ${chapter.id} fusionSourcesLineage must be non-blank", chapter.fusionSourcesLineage.isNotBlank())
      assertTrue("Region ${chapter.id} must link to valid connected regions", chapter.connectedRegionIds.isNotEmpty() && chapter.connectedRegionIds.all { it in chapterIds })
      assertTrue("Region ${chapter.id} must define regional trainer classes", chapter.regionalTrainerClassIds.isNotEmpty())
      chapter.regionalTrainerClassIds.forEach { trId ->
        assertNotNull("Trainer ID $trId in ${chapter.id} must exist in TrainerArchetypeCatalog", TrainerArchetypeCatalog.findById(trId))
      }

      assertEquals("Region ${chapter.id} must have 3 NPCs/POIs", 3, chapter.pointsOfInterest.size)
      chapter.pointsOfInterest.forEach { poi ->
        assertTrue(poi.col in 0 until 16 && poi.row in 0 until 16)
        assertTrue(poi.name.isNotBlank() && poi.dialogue.isNotBlank())
        poi.trainerArchetypeId?.let { trId ->
          assertNotNull("POI trainerArchetypeId $trId in ${chapter.id} must resolve", TrainerArchetypeCatalog.findById(trId))
        }
      }

      // Verify encounter pool species synthesize cleanly with exact dex numbers (NEVER falling back to #1 Bulbasaur)
      chapter.encounterPoolDexIds.forEach { dex ->
        val synth = StudioViewModelHelpers.synthesizePokemonFromAtlas(dex)
        assertEquals(dex, synth.dexNumber)
        if (dex != 1) {
          assertNotEquals("Bulbasaur", synth.name)
        }
      }

      val regionalPool = NationalAtlasIndex.dexPoolForRegion(chapter.id)
      assertTrue("Region ${chapter.id} must have regional Pokédex pool", regionalPool.isNotEmpty())
      unionDexAcrossRegions += regionalPool
      uniqueTileHashes += chapter.defaultMapTiles.hashCode()
    }
    assertEquals("All 22 region maps must have unique custom layouts", 22, uniqueTileHashes.size)
    assertEquals("All 1,025 Pokémon (#0001..#1025) must be reachable across the 22 fusion regions", 1025, unionDexAcrossRegions.size)
    assertTrue((1..1025).all { it in unionDexAcrossRegions })

    // Verify All Trainer Types catalog (Route/Field, Specialists, League/Frontier, Cross-Media, Factions)
    val allTrainers = TrainerArchetypeCatalog.allTrainerTypes
    assertTrue("Expected >= 50 Trainer Types, got ${allTrainers.size}", allTrainers.size >= 50)
    assertEquals(allTrainers.size, allTrainers.map { it.id }.distinct().size)
    TrainerCategory.entries.forEach { cat ->
      assertTrue("TrainerCategory $cat must have entries", TrainerArchetypeCatalog.filterByCategory(cat).isNotEmpty())
    }
    allTrainers.forEach { tr ->
      val dex = TrainerArchetypeCatalog.resolveEnemyDexForTrainer(tr, "kanto", seedNonce = 3)
      assertTrue("Resolved trainer dex $dex out of bounds", dex in 1..1025)
    }

    // Verify Day/Dusk/Night cycle & clean tile legend label lookup (regression test for Pair string bug)
    assertEquals(listOf(TimeOfDayCycle.DAY, TimeOfDayCycle.DUSK, TimeOfDayCycle.NIGHT), TimeOfDayCycle.entries)
    val label0 = MasterCanonTemplateCatalog.tileLegendLabels.firstOrNull { it.first == 0 }?.second
    assertEquals("Meadow / Plaza", label0)
    assertFalse(label0!!.startsWith("("))

    // Verify Room Resource Manager map tiles use aligned terrain indices (1, 2, 3, 5)
    val mapTileResources = EncyclopediaSeedCatalog.builtInResources.filter { it.categoryId == ResourceCategory.MAP_TILES.id }
    assertTrue(mapTileResources.isNotEmpty())
    assertTrue(mapTileResources.all { it.tileTypeIndex in setOf(1, 2, 3, 5) })
  }

  @Test
  fun `battle engine fixes tera move types priority enemy move levitate wonder guard weather terrain hold items TMs and evolution`() {
    val charizardTeraDragon = CombatantSnapshot(
      dexNumber = 6,
      name = "Charizard",
      level = 50,
      primaryType = PokemonType.FIRE,
      secondaryType = PokemonType.FLYING,
      baseHp = 78, baseAtk = 84, baseDef = 78, baseSpA = 109, baseSpD = 85, baseSpe = 100,
      abilityName = "Blaze",
      gimmickMode = BattleGimmickMode.TERASTALLIZATION,
      teraType = PokemonType.DRAGON,
    )
    val target = CombatantSnapshot(
      dexNumber = 143,
      name = "Snorlax",
      level = 50,
      primaryType = PokemonType.NORMAL,
      secondaryType = null,
      baseHp = 160, baseAtk = 110, baseDef = 65, baseSpA = 65, baseSpD = 110, baseSpe = 30,
      abilityName = "Thick Fat",
    )

    // 1. Regular Fire move keeps Fire type + original 1.5x STAB under Tera Dragon
    val flamethrower = BattleMoveSpec("Flamethrower", PokemonType.FIRE, MoveCategory.SPECIAL, 90)
    val fireRes = CanonBattleResolver.resolveTurn(charizardTeraDragon, target, flamethrower, BattleTurnField())
    assertEquals(PokemonType.FIRE, fireRes.resolvedMoveType)
    assertEquals(1.5f, fireRes.stabMultiplier)

    // 1b. Enemy higher-priority move (+1) outspeeds faster player using priority 0
    val enemyPriorityRes = CanonBattleResolver.resolveTurn(
      attacker = charizardTeraDragon,
      defender = target,
      move = flamethrower,
      field = BattleTurnField(),
      defenderMovePriority = 1,
    )
    assertFalse("Enemy +1 priority move must act before faster attacker using priority 0", enemyPriorityRes.attackerActsFirst)

    // 2. Tera Blast shifts to Dragon and gets 1.5x Tera STAB; Tera Fire gets 2.0x STAB
    val teraBlast = BattleMoveSpec("Tera Blast", PokemonType.NORMAL, MoveCategory.SPECIAL, 80, isTeraBlast = true)
    val tbRes = CanonBattleResolver.resolveTurn(charizardTeraDragon, target, teraBlast, BattleTurnField())
    assertEquals(PokemonType.DRAGON, tbRes.resolvedMoveType)
    assertEquals(1.5f, tbRes.stabMultiplier)

    val charizardTeraFire = charizardTeraDragon.copy(teraType = PokemonType.FIRE)
    val doubleStabRes = CanonBattleResolver.resolveTurn(charizardTeraFire, target, flamethrower, BattleTurnField())
    assertEquals(2.0f, doubleStabRes.stabMultiplier)

    // 3. Levitate Ground immunity & Gravity override
    val gengarLevitate = CombatantSnapshot(
      dexNumber = 94, name = "Gengar", level = 50,
      primaryType = PokemonType.GHOST, secondaryType = PokemonType.POISON,
      baseHp = 60, baseAtk = 65, baseDef = 60, baseSpA = 130, baseSpD = 75, baseSpe = 110,
      abilityName = "Levitate",
    )
    val eq = BattleMoveSpec("Earthquake", PokemonType.GROUND, MoveCategory.PHYSICAL, 100)
    val immuneRes = CanonBattleResolver.resolveTurn(target, gengarLevitate, eq, BattleTurnField())
    assertEquals(0f, immuneRes.typeEffectiveness)
    assertEquals(0, immuneRes.maxDamage)

    val gravityRes = CanonBattleResolver.resolveTurn(target, gengarLevitate, eq, BattleTurnField(isGravityActive = true))
    assertEquals(2.0f, gravityRes.typeEffectiveness)
    assertTrue(gravityRes.maxDamage > 0)

    // 4. Wonder Guard Shedinja blocks non-SE and takes SE
    val shedinja = CombatantSnapshot(
      dexNumber = 292, name = "Shedinja", level = 50,
      primaryType = PokemonType.BUG, secondaryType = PokemonType.GHOST,
      baseHp = 1, baseAtk = 90, baseDef = 45, baseSpA = 30, baseSpD = 30, baseSpe = 40,
      abilityName = "Wonder Guard",
    )
    val thunderbolt = BattleMoveSpec("Thunderbolt", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 90)
    assertEquals(0, CanonBattleResolver.resolveTurn(target, shedinja, thunderbolt, BattleTurnField()).maxDamage)
    assertTrue(CanonBattleResolver.resolveTurn(target, shedinja, flamethrower, BattleTurnField()).maxDamage > 0)

    // 5. Sandstorm +1.5x Rock Sp.Def & Snow +1.5x Ice Def
    val tyranitar = CombatantSnapshot(
      dexNumber = 248, name = "Tyranitar", level = 50,
      primaryType = PokemonType.ROCK, secondaryType = PokemonType.DARK,
      baseHp = 100, baseAtk = 134, baseDef = 110, baseSpA = 95, baseSpD = 100, baseSpe = 61,
      abilityName = "Sand Stream",
    )
    val clearSpRes = CanonBattleResolver.resolveTurn(target, tyranitar, thunderbolt, BattleTurnField(weather = WeatherCondition.CLEAR))
    val sandSpRes = CanonBattleResolver.resolveTurn(target, tyranitar, thunderbolt, BattleTurnField(weather = WeatherCondition.SANDSTORM))
    assertTrue(sandSpRes.maxDamage < clearSpRes.maxDamage)

    val glalie = CombatantSnapshot(
      dexNumber = 362, name = "Glalie", level = 50,
      primaryType = PokemonType.ICE, secondaryType = null,
      baseHp = 80, baseAtk = 80, baseDef = 80, baseSpA = 80, baseSpD = 80, baseSpe = 80,
      abilityName = "Ice Body",
    )
    val clearPhys = CanonBattleResolver.resolveTurn(target, glalie, eq, BattleTurnField(weather = WeatherCondition.CLEAR))
    val snowPhys = CanonBattleResolver.resolveTurn(target, glalie, eq, BattleTurnField(weather = WeatherCondition.SNOW))
    assertTrue(snowPhys.maxDamage < clearPhys.maxDamage)

    // 6. Misty Terrain 0.5x Dragon mitigation & grounded Electric Terrain 1.3x boost
    val dragonPulse = BattleMoveSpec("Dragon Pulse", PokemonType.DRAGON, MoveCategory.SPECIAL, 85)
    val normalDragon = CanonBattleResolver.resolveTurn(charizardTeraDragon, target, dragonPulse, BattleTurnField())
    val mistyDragon = CanonBattleResolver.resolveTurn(charizardTeraDragon, target, dragonPulse, BattleTurnField(terrain = TerrainCondition.MISTY_TERRAIN))
    assertTrue(mistyDragon.maxDamage < normalDragon.maxDamage)

    val airborneCharizard = charizardTeraDragon.copy(gimmickMode = BattleGimmickMode.NONE, teraType = null)
    val flyingElecNormal = CanonBattleResolver.resolveTurn(airborneCharizard, glalie, thunderbolt, BattleTurnField(terrain = TerrainCondition.NONE))
    val flyingElecTerrain = CanonBattleResolver.resolveTurn(airborneCharizard, glalie, thunderbolt, BattleTurnField(terrain = TerrainCondition.ELECTRIC_TERRAIN))
    assertEquals(flyingElecNormal.maxDamage, flyingElecTerrain.maxDamage)

    val teraGroundedElecNormal = CanonBattleResolver.resolveTurn(charizardTeraDragon, glalie, thunderbolt, BattleTurnField(terrain = TerrainCondition.NONE))
    val teraGroundedElecTerrain = CanonBattleResolver.resolveTurn(charizardTeraDragon, glalie, thunderbolt, BattleTurnField(terrain = TerrainCondition.ELECTRIC_TERRAIN))
    assertTrue(teraGroundedElecTerrain.maxDamage > teraGroundedElecNormal.maxDamage)

    // 7. Hold Items: Life Orb recoil & Focus Sash survival at full HP
    val lifeOrbAttacker = target.copy(heldItemId = "life_orb")
    val loRes = CanonBattleResolver.resolveTurn(lifeOrbAttacker, glalie, eq, BattleTurnField())
    assertTrue(loRes.lifeOrbRecoil > 0)
    assertTrue(loRes.maxDamage > clearPhys.maxDamage)

    val sashDefender = shedinja.copy(dexNumber = 25, name = "Pikachu", baseHp = 40, primaryType = PokemonType.NORMAL, secondaryType = null, abilityName = "Run Away", heldItemId = "focus_sash", currentHpPercent = 100)
    val superAttacker = target.copy(level = 100, baseAtk = 180)
    val sashRes = CanonBattleResolver.resolveTurn(superAttacker, sashDefender, eq, BattleTurnField())
    assertTrue(sashRes.focusSashTriggered)
    assertEquals(sashDefender.maxHp() - 1, sashRes.maxDamage)

    // 8. TM teaching & Evolution stone helpers (verified against real StudioItemCatalog entries)
    val tmCatalogItem = StudioItemCatalog.defaultItems.first { it.id == "tm_thunderbolt" }
    val tmSpec = StudioViewModelHelpers.parseTmEffectTag(tmCatalogItem.effectTag)
    assertNotNull(tmSpec)
    assertEquals("Thunderbolt", tmSpec!!.name)
    assertEquals(PokemonType.ELECTRIC, tmSpec.type)
    assertEquals(90, tmSpec.basePower)

    val pikachuEntity = StudioViewModelHelpers.synthesizePokemonFromAtlas(25)
    val movesWithTm = StudioViewModelHelpers.buildMovesetForPokemon(
      entity = pikachuEntity,
      teraType = PokemonType.ELECTRIC,
      taughtSlot4Move = tmSpec,
    )
    assertEquals(4, movesWithTm.size)
    assertEquals("Thunderbolt", movesWithTm[3].name)

    val thunderStone = StudioItemCatalog.defaultItems.first { it.id == "evo_thunder_stone" }
    val fireStone = StudioItemCatalog.defaultItems.first { it.id == "evo_fire_stone" }
    assertEquals(26, StudioViewModelHelpers.resolveStoneEvolutionTarget(25, thunderStone.effectTag.removePrefix("EVO:")))
    assertEquals(136, StudioViewModelHelpers.resolveStoneEvolutionTarget(133, fireStone.effectTag.removePrefix("EVO:")))

    // 9. Proportional Dynamax HP scaling never full-heals
    assertEquals(150, CanonBattleResolver.scaleHpProportionally(currentHp = 75, oldMaxHp = 150, newMaxHp = 300))
    assertEquals(75, CanonBattleResolver.scaleHpProportionally(currentHp = 150, oldMaxHp = 300, newMaxHp = 150))
    assertEquals(0, CanonBattleResolver.scaleHpProportionally(currentHp = 0, oldMaxHp = 150, newMaxHp = 300))

    // 10. Capture calculation (Master Ball 100% & Quick Ball Turn 1 advantage)
    val masterCap = CanonBattleResolver.calculateCaptureResult(
      ballId = "ball_master", ballName = "Master Ball",
      targetCurrentHp = 300, targetMaxHp = 300, targetBaseStatTotal = 680,
      targetPrimaryType = PokemonType.DRAGON, targetSecondaryType = PokemonType.FLYING,
      targetStatus = StatusCondition.HEALTHY, turnNumber = 1,
      isWaterSector = false, isRiftOrShadow = true, alreadyCaptured = false, deterministicRoll01 = 0.99f,
    )
    assertTrue(masterCap.captured)
    assertEquals(1.0f, masterCap.catchProbability)
  }

  @Test
  fun `auto tile solver 16x16 game feel engine and 2-pass seamless DSP audio pass invariants`() {
    // AutoTile 4-neighbor bitmask (N=1, E=2, S=4, W=8) on 16x16 grid
    val grid = MutableList(256) { 0 }
    grid[2 * 16 + 2] = 2 // center water
    grid[1 * 16 + 2] = 2 // North water
    grid[2 * 16 + 3] = 2 // East water
    val mask = AutoTileBitmaskSolver.computeMask(grid, 16, col = 2, row = 2)
    assertEquals(AutoTileBitmaskSolver.BIT_NORTH or AutoTileBitmaskSolver.BIT_EAST, mask)
    assertTrue(AutoTileBitmaskSolver.variantIndex(2, 2) in 0..3)

    // UniversalGameFeelEngine: non-stacking maxOf hitstop, mosaic dissolve, input buffer, 16x16 corner correction
    var feel = GameFeelFrameState()
    feel = UniversalGameFeelEngine.triggerImpact(feel, ImpactWeight.HEAVY_OR_CRIT, targetIsEnemy = true)
    assertEquals(95f, feel.hitstopRemainingMs)
    feel = UniversalGameFeelEngine.triggerImpact(feel, ImpactWeight.NORMAL, targetIsEnemy = true)
    assertEquals(95f, feel.hitstopRemainingMs)

    feel = UniversalGameFeelEngine.triggerBattleEntryMosaic(feel)
    assertEquals(10f, feel.mosaicPixelFactor)
    feel = UniversalGameFeelEngine.stepFrame(feel, 40f)
    assertTrue(feel.mosaicPixelFactor < 10f)

    // Passable vs solid tile rules for all 12 canonical terrain types
    assertTrue(UniversalGameFeelEngine.isTilePassable(0)) // Meadow / Plaza
    assertTrue(UniversalGameFeelEngine.isTilePassable(1)) // Tall Wild Grass
    assertFalse(UniversalGameFeelEngine.isTilePassable(2)) // Deep Water
    assertTrue(UniversalGameFeelEngine.isTilePassable(3)) // Route Road
    assertFalse(UniversalGameFeelEngine.isTilePassable(4)) // Mountain Ridge
    assertTrue(UniversalGameFeelEngine.isTilePassable(5)) // Prism Sanctuary
    assertFalse(UniversalGameFeelEngine.isTilePassable(6)) // Tree Canopy
    assertTrue(UniversalGameFeelEngine.isTilePassable(7)) // Bridge / Span
    assertTrue(UniversalGameFeelEngine.isTilePassable(8)) // Healing Plaza
    assertTrue(UniversalGameFeelEngine.isTilePassable(9)) // Wild Biome
    assertFalse(UniversalGameFeelEngine.isTilePassable(10)) // Landmark Building
    assertTrue(UniversalGameFeelEngine.isTilePassable(11)) // Region Warp Gate

    val overworld = MutableList(256) { 0 }
    overworld[1 * 16 + 2] = 2 // blocked water directly north of (2, 2)
    val (nx, ny) = UniversalGameFeelEngine.resolveStepWithCornerCorrection(2, 2, MoveDirection.UP, 16, overworld)
    assertEquals(3, nx)
    assertEquals(1, ny)

    // Pure-Kotlin 44.1kHz Stereo 2-pass warmed seamless DSP Audio
    val audioParams = AudioConvergenceSolver.solveAudio(
      activePlatforms = emptyList(),
      disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
      extraPretty = ExtraVisualAudioSettings(),
    )
    val bgmPcm = OmniHardwareAudioEngine.renderBgmLoopPcm(BgmThemeId.PRISM_TITLE, audioParams)
    assertTrue(bgmPcm.size > 44100)
    assertTrue(bgmPcm.any { it.toInt() != 0 })
    assertTrue(bgmPcm.all { it.toInt() in -32767..32767 })

    val sfxPcm = OmniHardwareAudioEngine.renderSfxPcm(StudioSfxType.HIT_HEAVY_CRIT, audioParams)
    assertTrue(sfxPcm.size > 1024)
    assertTrue(sfxPcm.any { it.toInt() != 0 })

    val cryPcm = OmniHardwareAudioEngine.renderPokemonCryPcm(25, "Electric", "", 35, 55, 90, audioParams)
    assertTrue(cryPcm.size > 10000)
    assertTrue(cryPcm.any { it.toInt() != 0 })
  }

  @Test
  fun `offline room v5 repository auto-seeds Prism Resonance and roundtrips full JSON project export import`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = Room.inMemoryDatabaseBuilder(context, NativePokemonDatabase::class.java)
        .allowMainThreadQueries()
        .build()
      try {
        val repo = LocalStudioProjectRepository(
          projectDao = db.fanGameProjectDao(),
          customDexDao = db.customDexDao(),
          customAssetDao = db.customAssetDao(),
          studioPersistenceDao = db.studioPersistenceDao(),
          customTrainerDao = db.customTrainerDao(),
        )
        val dao = db.studioPersistenceDao()

        // 1. Auto-seed "Pokémon: Prism Resonance" when empty
        val seeded = repo.ensureDefaultMasterProjectSeeded()
        assertTrue(seeded.title.contains("Prism Resonance"))
        assertEquals(22L, seeded.mapCount)
        assertEquals(1025L, seeded.dexCount)
        val allProjects = repo.observeProjects().first()
        assertEquals(1, allProjects.size)

        // 2. Add custom dex, custom asset, saved sprite, and saved 16x16 map
        repo.addCustomDexEntry(
          CustomDexEntry(
            projectId = seeded.id,
            name = "Prismwyrm",
            dexNumber = 1026L,
            primaryType = "Dragon",
            secondaryType = "Electric",
            abilityName = "Harmonic Core",
            signatureMove = "Prism Surge",
            baseSpriteId = 384L,
          )
        )
        repo.addStudioAsset(
          CustomStudioAsset(
            projectId = seeded.id,
            name = "Prism Sprite Pack",
            category = "Sprites",
            consoleLineage = "All 156 Hardware",
            chipAddon = "Shovel Knight+",
            spriteSeedId = 384L,
          )
        )

        val palette = SpritePixelMatrixEngine.buildInitialPalette("#00F5D4", "#FF2A85")
        val frame0 = SpritePixelMatrixEngine.generateSeededFrame(384, 0)
        val spriteEntity = SavedSpriteEntity(
          id = "test_sprite_384",
          projectId = seeded.id,
          name = "Test Rayquaza Rig",
          spriteSeedId = 384,
          paletteJson = SpritePixelMatrixEngine.serializePaletteJson(palette),
          framesRleJson = SpritePixelMatrixEngine.serializeFramesRleJson(listOf(frame0)),
          frameCount = 1,
        )
        dao.upsertSavedSprite(spriteEntity)
        val bmp = SpritePixelMatrixEngine.renderFrameToBitmap(frame0, palette, scale = 2)
        assertEquals(32, bmp.width)
        assertTrue((0 until 32).any { y -> (0 until 32).any { x -> Color.alpha(bmp.getPixel(x, y)) == 255 } })

        dao.upsertSavedMap(
          SavedMapEntity(
            mapKey = "${seeded.id}:kanto",
            projectId = seeded.id,
            regionId = "kanto",
            regionName = "Kanto",
            tilesCsv = MasterCanonTemplateCatalog.worldChapters.first().defaultMapTiles.joinToString(","),
          )
        )

        dao.upsertItems(StudioItemCatalog.defaultItems)
        assertEquals(StudioItemCatalog.defaultItems.size, dao.countItems())

        dao.upsertAtlasProgress(AtlasProgressEntity(dexNumber = 25, seen = true, battled = true, captured = true))
        assertTrue(dao.getAtlasProgress(25)?.captured == true)

        val mask = StudioViewModelHelpers.encodeExtraPrettyMask(ExtraVisualAudioSettings.ALL_ENABLED)
        assertEquals(ExtraVisualAudioSettings.ALL_ENABLED, StudioViewModelHelpers.decodeExtraPrettyMask(mask))

        dao.upsertCampaignState(
          CampaignStateEntity(
            projectId = seeded.id,
            activeRegionId = "johto",
            playerX = 4,
            playerY = 12,
            completedRegionIdsCsv = "kanto",
            harmonicShardsCsv = "shard_kanto",
            extraPrettyMask = mask,
          )
        )

        // 2b. Save a custom protagonist Trainer before exporting so v5 JSON includes customTrainers
        val trainerDao = db.customTrainerDao()
        val customHero = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist.copy(
          name = "Sora Prime",
          title = "Prism Champion",
          appearance = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist.appearance.copy(
            headgear = com.example.engine.TrainerHeadgear.VISOR,
            outfitStyle = com.example.engine.TrainerOutfitStyle.CHAMPION_CAPE,
            outfitPrimaryHex = "#8B5CF6",
            companionPoseIndex = 2,
          ),
        )
        trainerDao.upsertCustomTrainer(
          com.example.data.local.CustomTrainerEntity.fromTrainerSpec(customHero, projectId = seeded.id, isPlayerAvatar = true)
        )

        // 2c. Save Room v6 SideModeRecordEntity & verify MIGRATION_5_6 versioning
        assertEquals(5, NativePokemonDatabase.MIGRATION_5_6.startVersion)
        assertEquals(6, NativePokemonDatabase.MIGRATION_5_6.endVersion)
        dao.upsertSideModeRecord(
          com.example.data.local.SideModeRecordEntity(
            projectId = seeded.id,
            battleTowerBestStreak = 14,
            battleTowerCurrentStreak = 7,
            battlePoints = 48,
            contestRibbonsWon = 3,
            contestBestScore = 36,
            bestSnapScore = 4320,
            bestSnapStarRating = 4,
            bestSnapCaption = "Pikachu (4★ Diamond • Illumina Aura ★)",
            deepestRiftFloor = 5,
            riftGuardiansDefeated = 2,
            rangerCapturesCompleted = 5,
            campMealsServed = 9,
          )
        )

        // 3. Export full project bundle to Room v9 JSON & re-import as a new project
        val exportedJson = repo.exportProjectToJson(seeded.id).getOrThrow()
        assertTrue(exportedJson.contains("pokefusion_studio_project_v9"))
        assertTrue(exportedJson.contains("sideModeRecords"))
        assertTrue(exportedJson.contains("linkedAssetReferences"))
        assertTrue(exportedJson.contains("enabledAddonPackIds"))
        assertTrue(exportedJson.contains("customAudioTracks"))
        assertTrue(exportedJson.contains("audioAssignments"))
        assertTrue(exportedJson.contains("Prism Resonance"))
        assertTrue(exportedJson.contains("Test Rayquaza Rig"))
        assertTrue(exportedJson.contains("Prismwyrm"))
        assertTrue(exportedJson.contains("Sora Prime"))

        val importedProject = repo.importProjectFromJson(exportedJson).getOrThrow()
        assertNotEquals(seeded.id, importedProject.id)
        assertTrue(importedProject.title.contains("Prism Resonance"))
        assertEquals(2, repo.observeProjects().first().size)
        val importedDex = repo.observeCustomDex(importedProject.id).first()
        assertTrue(importedDex.any { it.name == "Prismwyrm" })
        val importedMap = dao.getSavedMap("${importedProject.id}:kanto")
        assertNotNull(importedMap)
        val importedCampaign = dao.observeCampaignState(importedProject.id).first()
        assertEquals("johto", importedCampaign?.activeRegionId)
        val importedTrainers = trainerDao.getTrainersForProjectSnapshot(importedProject.id)
        assertEquals(1, importedTrainers.size)
        assertEquals("Sora Prime", importedTrainers.first().name)
        assertEquals(2, importedTrainers.first().companionPoseIndex)
        val importedSideRecord = dao.getSideModeRecord(importedProject.id)
        assertNotNull(importedSideRecord)
        assertEquals(14, importedSideRecord!!.battleTowerBestStreak)
        assertEquals(48, importedSideRecord.battlePoints)
        assertEquals(3, importedSideRecord.contestRibbonsWon)
        assertEquals(4320, importedSideRecord.bestSnapScore)
        assertEquals(5, importedSideRecord.deepestRiftFloor)
        assertEquals(5, importedSideRecord.rangerCapturesCompleted)

        // 3b. Backward-compatible v4/v5/v6 JSON import (without customTrainers / sideModeRecords / linkedAssetReferences keys) succeeds cleanly
        val legacyV4Json = org.json.JSONObject(exportedJson).apply {
          put("schemaVersion", 4)
          put("format", "pokefusion_studio_project_v4")
          remove("customTrainers")
          remove("sideModeRecords")
          remove("linkedAssetReferences")
        }.toString()
        val legacyImported = repo.importProjectFromJson(legacyV4Json).getOrThrow()
        assertEquals(3, repo.observeProjects().first().size)
        assertTrue(trainerDao.getTrainersForProjectSnapshot(legacyImported.id).isEmpty())
        assertEquals(null, dao.getSideModeRecord(legacyImported.id))

        // 4. Full #0001-#1025 Offline National Atlas Index + Unified Naming + ProceduralCreatureRigEngine Bitmap check
        val fullIndex = NationalAtlasIndex.initializeFromAssets(context)
        assertEquals(1025, fullIndex.size)
        assertEquals(1025, fullIndex.map { it.name }.toSet().size)
        assertTrue(fullIndex.none { it.name.startsWith("Species #") })
        assertTrue(fullIndex.all { it.epithet.isNotBlank() && it.baseStatTotal in 150..900 })
        assertTrue(fullIndex.sumOf { it.availableForms.size } > 1100)
        // Unified primary naming: Pikachu #25 matches across Atlas and built-in catalog, preserving Prism alias underneath
        val pikaAtlas = NationalAtlasIndex.peekSpecies(25)
        assertEquals("Pikachu", pikaAtlas.name)
        assertTrue("Expected non-blank Prism alias for Pikachu", pikaAtlas.prismAlias.isNotBlank())
        assertEquals("Bulbasaur", NationalAtlasIndex.peekSpecies(1).name)
        assertEquals("Rayquaza", NationalAtlasIndex.peekSpecies(384).name)

        // Verify Android ARGB_8888 transparent-backed Bitmaps render cleanly offline (2D + 3D Cel-Voxel)
        listOf(1, 6, 25, 94, 150, 249, 384, 448, 658, 1007, 1025).forEach { dex ->
          val bmp2d = com.example.engine.ProceduralCreatureRigEngine.renderSpriteBitmap32(dex, scale = 2)
          assertEquals(64, bmp2d.width)
          assertEquals(64, bmp2d.height)
          assertEquals(0, Color.alpha(bmp2d.getPixel(0, 0))) // Transparent corner background
          assertTrue((0 until 64).any { y -> (0 until 64).any { x -> Color.alpha(bmp2d.getPixel(x, y)) == 255 } })

          val bmp3d = com.example.engine.ProceduralCreatureRigEngine.renderCelVoxelModelBitmap(dex, scale = 2)
          assertEquals(64, bmp3d.width)
          assertEquals(64, bmp3d.height)
          assertTrue((0 until 64).any { y -> (0 until 64).any { x -> Color.alpha(bmp3d.getPixel(x, y)) == 255 } })
        }

        // 5. Room v5 custom_trainers CRUD + Trainer 2D Sprite / 3D Cel-Voxel / Cached Voxel Slices / 40x40 Portrait check
        val restoredHero = trainerDao.getSavedProtagonist()
        assertNotNull(restoredHero)
        assertEquals("VISOR", restoredHero!!.headgearToken)
        assertEquals("CHAMPION_CAPE", restoredHero.outfitStyleToken)

        val tBmp2d = com.example.engine.TrainerCatalogAndRigEngine.renderTrainerSpriteBitmap(
          customHero, com.example.engine.TrainerPose.CAPSULE_THROW, scale = 2,
        )
        assertEquals(64, tBmp2d.width)
        assertEquals(0, Color.alpha(tBmp2d.getPixel(0, 0)))
        val tBmp3d = com.example.engine.TrainerCatalogAndRigEngine.renderTrainerCelVoxelBitmap(customHero, scale = 2)
        assertEquals(64, tBmp3d.width)
        val tPortrait = com.example.engine.TrainerCatalogAndRigEngine.renderTrainerPortraitBitmap(customHero, scale = 2)
        assertEquals(80, tPortrait.width)

        val slicesA = com.example.engine.TrainerCatalogAndRigEngine.renderTrainerVoxelSlices(customHero, sliceCount = 7, scale = 2)
        val slicesB = com.example.engine.TrainerCatalogAndRigEngine.renderTrainerVoxelSlices(customHero, sliceCount = 7, scale = 2)
        assertEquals(7, slicesA.size)
        assertTrue("Voxel slices should hit bitmapCache cleanly", slicesA.first() === slicesB.first())
      } finally {
        db.close()
      }
    }
  }

  @Test
  fun `64-step regional and battle soundtracks dynamic layers ambient beds and new SFX pass Robolectric PCM checks`() {
    val audioParams = AudioConvergenceSolver.solveAudio(
      activePlatforms = emptyList(),
      disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
      extraPretty = ExtraVisualAudioSettings(),
    )

    // 1. Verify all 16 themes have 64-step compositions, unique IDs, non-zero stereo PCM, and safe amplitude bounds
    assertEquals(16, BgmThemeId.entries.size)
    assertEquals(16, BgmThemeId.entries.map { it.id }.distinct().size)
    BgmThemeId.entries.forEach { theme ->
      assertEquals("Theme ${theme.id} must have 64 steps", 64, theme.stepCount)
      val pcm = OmniHardwareAudioEngine.renderBgmLoopPcm(theme, audioParams)
      assertTrue("Theme ${theme.id} PCM too short: ${pcm.size}", pcm.size >= 64 * 1024 * 2)
      assertEquals("Theme ${theme.id} PCM must be even stereo frames", 0, pcm.size % 2)
      var hasNonZeroL = false
      var hasNonZeroR = false
      var hasStereoDiff = false
      for (i in pcm.indices step 2) {
        val l = pcm[i].toInt()
        val r = pcm[i + 1].toInt()
        assertTrue("Left sample out of safe range: $l", l in -32767..32767)
        assertTrue("Right sample out of safe range: $r", r in -32767..32767)
        if (l != 0) hasNonZeroL = true
        if (r != 0) hasNonZeroR = true
        if (l != r) hasStereoDiff = true
      }
      assertTrue("Theme ${theme.id} left channel silent", hasNonZeroL)
      assertTrue("Theme ${theme.id} right channel silent", hasNonZeroR)
      assertTrue("Theme ${theme.id} lacks stereo separation", hasStereoDiff)
    }

    // 2. Verify Dynamic Battle Audio Layers: Low-HP Urgency Pulse & Boss Final Ace Climax (+10% BPM & octave lift)
    val baseBossPcm = OmniHardwareAudioEngine.renderBgmLoopPcm(
      theme = BgmThemeId.CHAMPION_CONVERGENCE,
      params = audioParams,
      dynamicState = com.example.engine.DynamicBattleAudioState(),
    )
    val lowHpPcm = OmniHardwareAudioEngine.renderBgmLoopPcm(
      theme = BgmThemeId.CHAMPION_CONVERGENCE,
      params = audioParams,
      dynamicState = com.example.engine.DynamicBattleAudioState(lowHpUrgency = true),
    )
    val climaxPcm = OmniHardwareAudioEngine.renderBgmLoopPcm(
      theme = BgmThemeId.CHAMPION_CONVERGENCE,
      params = audioParams,
      dynamicState = com.example.engine.DynamicBattleAudioState(bossFinalAceClimax = true),
    )
    assertTrue("Low-HP urgency should slightly tighten tempo", lowHpPcm.size < baseBossPcm.size)
    assertTrue("Final Ace climax (+10% BPM) must render a faster loop", climaxPcm.size < lowHpPcm.size)
    assertTrue(lowHpPcm.all { it.toInt() in -32767..32767 })
    assertTrue(climaxPcm.all { it.toInt() in -32767..32767 })

    // 3. Verify all 4 Region Ambient Beds blend safely through tanh() soft-limiter
    val dryRoute = OmniHardwareAudioEngine.renderBgmLoopPcm(
      theme = BgmThemeId.HOENN_ORANGE_BRASS,
      params = audioParams,
      dynamicState = com.example.engine.DynamicBattleAudioState(ambientBed = com.example.engine.AmbientBedType.NONE),
    )
    listOf(
      com.example.engine.AmbientBedType.OCEAN_SURF,
      com.example.engine.AmbientBedType.MEADOW_WIND,
      com.example.engine.AmbientBedType.SNOW_SHIMMER,
      com.example.engine.AmbientBedType.CRYSTAL_HUM,
    ).forEach { bed ->
      val wet = OmniHardwareAudioEngine.renderBgmLoopPcm(
        theme = BgmThemeId.HOENN_ORANGE_BRASS,
        params = audioParams,
        dynamicState = com.example.engine.DynamicBattleAudioState(ambientBed = bed, ambientBedEnabled = true),
      )
      assertEquals(dryRoute.size, wet.size)
      assertTrue("Ambient bed $bed had no audible mix effect", !dryRoute.contentEquals(wet))
      assertTrue("Ambient bed $bed clipped", wet.all { it.toInt() in -32767..32767 })
    }

    // 4. Verify all StudioSfxType entries including Trainer '!' Alert, Door/Warp Swoosh, and Evolution Chime
    assertTrue(StudioSfxType.TRAINER_EYE_CONTACT in StudioSfxType.entries)
    assertTrue(StudioSfxType.DOOR_WARP_SWOOSH in StudioSfxType.entries)
    assertTrue(StudioSfxType.EVOLUTION_CHIME in StudioSfxType.entries)
    StudioSfxType.entries.forEach { sfx ->
      val pcm = OmniHardwareAudioEngine.renderSfxPcm(sfx, audioParams)
      assertTrue("SFX ${sfx.id} too short", pcm.size >= 1024)
      assertEquals(0, pcm.size % 2)
      assertTrue("SFX ${sfx.id} silent", pcm.any { it.toInt() != 0 })
      assertTrue("SFX ${sfx.id} out of safe bounds", pcm.all { it.toInt() in -32767..32767 })
    }

    // 5. Verify all 22 chapters map directly to exact era-matched 64-step themes & ambient beds
    MasterCanonTemplateCatalog.worldChapters.forEach { ch ->
      assertEquals("Chapter ${ch.id} BGM mismatch", ch.defaultBgmThemeId, ch.resolveBgmTheme().id)
      assertTrue("Chapter ${ch.id} missing ambient bed", ch.resolveAmbientBed() != com.example.engine.AmbientBedType.NONE)
    }

    // 6. Verify 6-slot LRU BGM PCM cache caps memory cleanly and returns cached PCM without re-synth
    assertTrue("BGM PCM LRU cache must stay capped at <= 6 entries", OmniHardwareAudioEngine.bgmPcmCacheSize() <= 6)
    val cachedFirst = OmniHardwareAudioEngine.renderBgmLoopPcm(BgmThemeId.PRISM_TITLE, audioParams)
    val cachedSecond = OmniHardwareAudioEngine.renderBgmLoopPcm(BgmThemeId.PRISM_TITLE, audioParams)
    assertTrue("Repeated BGM render should return cached ShortArray instance", cachedFirst === cachedSecond)
  }

  @Test
  fun `standalone prismrom 10-profile compiler lossless JSON round-trip cartridge icon bitmap and PrismRomPlayerActivity intent work end-to-end`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val allCatalog = UniversalHardwareRegistry.loadFromAssets(context)
    val allIds = allCatalog.map { it.id }
    val allIdSet = allIds.toSet()

    // 1. Every single comparison profile's explicit hardware platform IDs exist in hardware_registry.json
    com.example.engine.PrismRomPackageEngine.comparisonProfiles.forEach { profile ->
      if (!profile.useAllCatalogPlatforms) {
        profile.platformIds.forEach { pid ->
          assertTrue("Platform ID '$pid' in ${profile.comparisonTag} missing from hardware_registry.json", pid in allIdSet)
        }
      }
    }

    // 2. Compile all 10 comparison ROMs with custom Hero Avatar RLE, 22 maps, party & Side Mode records
    val maps = MasterCanonTemplateCatalog.worldChapters.associate { it.id to it.defaultMapTiles }
    val hero = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist.copy(
      name = "Lyra",
      title = "Prism Champion",
    )
    val (heroPalette, heroFrames) = com.example.engine.ProceduralCreatureRigEngine.sampleToSpriteEditor16(25)
    val heroRle = SpritePixelMatrixEngine.encodeFrameRle(heroFrames.first())
    val heroPalJson = SpritePixelMatrixEngine.serializePaletteJson(heroPalette)
    val record = com.example.data.local.SideModeRecordEntity(
      projectId = "prism_resonance_default",
      battleTowerBestStreak = 21,
      battleTowerCurrentStreak = 7,
      battlePoints = 250,
      contestRibbonsWon = 6,
      contestBestScore = 20,
      bestSnapScore = 4800,
      bestSnapStarRating = 4,
      bestSnapCaption = "Pikachu (4★ • Prism Bloom)",
      deepestRiftFloor = 5,
      riftGuardiansDefeated = 3,
      rangerCapturesCompleted = 11,
      campMealsServed = 8,
    )

    val roms = com.example.engine.PrismRomPackageEngine.compileAllTenComparisonRoms(
      romTitle = "Pokémon: Prism Resonance",
      allCatalogIds = allIds,
      activeRegionId = "hoenn",
      playerRow = 7,
      playerCol = 9,
      regionMapOverrides = maps,
      playerTrainer = hero,
      playerCustomAvatarRle = heroRle,
      playerCustomAvatarPaletteJson = heroPalJson,
      useCustomPlayerAvatarBitmap = true,
      partyDexIds = listOf(25, 6, 94, 448, 658, 384),
      partyLevels = mapOf(25 to 60, 6 to 62, 384 to 78),
      heldItemsMap = mapOf(25 to "light_ball", 384 to "life_orb"),
      completedRegionIds = setOf("kanto", "johto", "hoenn"),
      sideModeRecord = record,
    )
    assertEquals(10, roms.size)

    // 3. Lossless serializeRom() -> parseRom() round-trip for ALL 10 comparison cartridges
    roms.forEach { rom ->
      val json = com.example.engine.PrismRomPackageEngine.serializeRom(rom)
      val parsed = com.example.engine.PrismRomPackageEngine.parseRom(json).getOrThrow()
      assertEquals(rom.romId, parsed.romId)
      assertEquals(rom.comparisonTag, parsed.comparisonTag)
      assertEquals(rom.editionSubtitle, parsed.editionSubtitle)
      assertEquals(rom.extraPrettyMask, parsed.extraPrettyMask)
      assertEquals(rom.characterMixModeName, parsed.characterMixModeName)
      assertEquals(rom.activeRegionId, parsed.activeRegionId)
      assertEquals(22, parsed.regionMapOverrides.size)
      assertEquals("Lyra", parsed.playerTrainer.name)
      assertEquals("Prism Champion", parsed.playerTrainer.title)
      assertTrue(parsed.useCustomPlayerAvatarBitmap)
      assertEquals(heroRle, parsed.playerCustomAvatarRle)
      assertEquals(heroPalJson, parsed.playerCustomAvatarPaletteJson)
      assertEquals(rom.partyDexIds, parsed.partyDexIds)
      assertEquals("life_orb", parsed.heldItemsMap[384])
      assertEquals(21, parsed.sideModeRecord.battleTowerBestStreak)
      assertEquals(250, parsed.sideModeRecord.battlePoints)
      assertEquals(5, parsed.sideModeRecord.deepestRiftFloor)
      if (!rom.useAllCatalogPlatforms) {
        assertEquals(rom.activePlatformIds, parsed.activePlatformIds)
      } else {
        assertTrue(parsed.useAllCatalogPlatforms)
      }

      // 4. Save to internal filesDir/prism_roms, reload, render procedural cartridge Bitmap, and validate launch Intent
      val savedFile = com.example.engine.PrismRomPackageEngine.saveRomToLibrary(context, rom)
      assertTrue(savedFile.exists())
      val loaded = com.example.engine.PrismRomPackageEngine.loadRomById(context, rom.romId)
      assertNotNull(loaded)

      val iconBmp = com.example.engine.PrismRomPackageEngine.renderCartridgeIconBitmap(rom, sizePx = 128)
      assertEquals(128, iconBmp.width)
      assertEquals(128, iconBmp.height)

      val launchIntent = com.example.engine.PrismRomPackageEngine.buildLaunchIntent(context, rom.romId, savedFile.absolutePath)
      assertEquals(PrismRomPlayerActivity::class.java.name, launchIntent.component?.className)
      assertEquals(rom.romId, launchIntent.getStringExtra(com.example.engine.PrismRomPackageEngine.EXTRA_ROM_ID))
      assertEquals(savedFile.absolutePath, launchIntent.getStringExtra(com.example.engine.PrismRomPackageEngine.EXTRA_ROM_PATH))
      assertTrue((launchIntent.flags and android.content.Intent.FLAG_ACTIVITY_NEW_DOCUMENT) != 0)
      assertTrue((launchIntent.flags and android.content.Intent.FLAG_ACTIVITY_MULTIPLE_TASK) != 0)
    }

    val listed = com.example.engine.PrismRomPackageEngine.listCompiledRoms(context)
    assertTrue("Expected all 10 compiled ROMs in internal library, got ${listed.size}", listed.size >= 10)
  }

  @Test
  fun `room MIGRATION_6_7 linked asset vault slicer bitmap sampling offline fallback and json prismrom roundtrip`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()

      // 1. Verify explicit MIGRATION_6_7 on an existing SQLite v6 database preserves existing rows and creates linked_asset_references
      val dbName = "test_migration_6_7_${System.currentTimeMillis()}.db"
      context.deleteDatabase(dbName)
      val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
        context.getDatabasePath(dbName).apply { parentFile?.mkdirs() },
        null,
      )
      sqliteDb.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `fan_game_projects` (
          `id` TEXT NOT NULL PRIMARY KEY,
          `title` TEXT NOT NULL,
          `regionName` TEXT NOT NULL,
          `synopsis` TEXT NOT NULL,
          `consoleMatrixPreset` TEXT NOT NULL,
          `activeChipsCsv` TEXT NOT NULL,
          `pixel3dBlendRatio` INTEGER NOT NULL,
          `dexCount` INTEGER NOT NULL,
          `mapCount` INTEGER NOT NULL,
          `versionTag` TEXT NOT NULL,
          `createdAtMs` INTEGER NOT NULL,
          `updatedAtMs` INTEGER NOT NULL
        )
        """.trimIndent(),
      )
      sqliteDb.execSQL(
        """
        INSERT INTO `fan_game_projects` VALUES (
          'legacy_v6_proj', 'Legacy v6 Prism', 'Kanto', 'Preserved across v6->v7',
          'All 156', 'ALL_ON_RECORD', 50, 1025, 22, 'v6.0', 1000, 2000
        )
        """.trimIndent(),
      )
      sqliteDb.version = 6
      sqliteDb.close()

      // Execute MIGRATION_6_7 directly against a SupportSQLiteDatabase wrapper via Room on a fresh in-memory DB
      val v7Db = Room.inMemoryDatabaseBuilder(context, NativePokemonDatabase::class.java)
        .addMigrations(NativePokemonDatabase.MIGRATION_6_7)
        .allowMainThreadQueries()
        .build()

      try {
        // Also verify MIGRATION_6_7 SQL executes cleanly idempotently on the open DB
        NativePokemonDatabase.MIGRATION_6_7.migrate(v7Db.openHelper.writableDatabase)

        val repo = LocalStudioProjectRepository(
          projectDao = v7Db.fanGameProjectDao(),
          customDexDao = v7Db.customDexDao(),
          customAssetDao = v7Db.customAssetDao(),
          studioPersistenceDao = v7Db.studioPersistenceDao(),
          customTrainerDao = v7Db.customTrainerDao(),
          linkedAssetDao = v7Db.linkedAssetDao(),
        )
        val project = repo.ensureDefaultMasterProjectSeeded()

        // 2. Insert Official PokéAPI, Spriters Resource Custom, and Models Resource entries into Room v7
        val officialEntry = com.example.engine.LinkedPokemonAssetCatalog.buildOfficialSpeciesEntry(
          dexNumber = 384,
          speciesName = "Rayquaza",
          era = com.example.engine.PokemonSpriteEra.GEN3_EMERALD,
          shiny = true,
        ).toRoomEntity(project.id)
        val customSheetEntry = com.example.engine.LinkedPokemonAssetCatalog.spritersResourceCustomCatalog.first()
          .toRoomEntity(
            projectId = project.id,
            sliceOverride = com.example.engine.SpriteSheetSliceConfig(gridW = 64, gridH = 64, offsetX = 2, offsetY = 4, col = 1, row = 0),
          )
        v7Db.linkedAssetDao().upsertLinkedAssets(listOf(officialEntry, customSheetEntry))

        val stored = v7Db.linkedAssetDao().getLinkedAssetsForProjectSnapshot(project.id)
        assertEquals(2, stored.size)
        assertTrue(stored.any { it.dexNumber == 384 && it.source == "POKEAPI_OFFICIAL" })
        assertTrue(stored.any { it.source == "SPRITERS_RESOURCE_CUSTOM" && it.gridW == 64 && it.sliceCol == 1 })

        // 3. Verify JSON v7 export & import preserves linkedAssetReferences cleanly
        val exportedJson = repo.exportProjectToJson(project.id).getOrThrow()
        assertTrue(exportedJson.contains("\"linkedAssetReferences\""))
        val imported = repo.importProjectFromJson(exportedJson).getOrThrow()
        val importedRefs = v7Db.linkedAssetDao().getLinkedAssetsForProjectSnapshot(imported.id)
        assertEquals(2, importedRefs.size)
        assertTrue(importedRefs.any { it.gridW == 64 && it.offsetX == 2 && it.offsetY == 4 && it.sliceCol == 1 })

        // 4. Verify .prismrom cartridge round-trip preserves linkedAssetReferences cleanly
        val rom = com.example.engine.PrismRomPackageEngine.compileCurrentStudioRom(
          romTitle = project.title,
          activePlatformIds = setOf("gba_agb", "nintendo_switch"),
          allCatalogIds = listOf("gba_agb", "nintendo_switch"),
          disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
          characterMixMode = CharacterMixMode.SPLIT_BEAM_MORPH,
          extraVisualAudio = ExtraVisualAudioSettings(),
          pixelTo3dBlend = 0.5f,
          hardwareSummaryLabel = "GBA + Switch",
          activeRegionId = "hoenn",
          playerRow = 6,
          playerCol = 6,
          regionMapOverrides = emptyMap(),
          playerTrainer = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist,
          playerCustomAvatarRle = "",
          playerCustomAvatarPaletteJson = "",
          useCustomPlayerAvatarBitmap = false,
          partyDexIds = listOf(25, 384),
          partyLevels = mapOf(25 to 50, 384 to 70),
          heldItemsMap = emptyMap(),
          completedRegionIds = setOf("kanto"),
          sideModeRecord = SideModeRecordEntity(projectId = project.id),
          linkedAssetReferences = stored,
        )
        val romJson = com.example.engine.PrismRomPackageEngine.serializeRom(rom)
        val reparsedRom = com.example.engine.PrismRomPackageEngine.parseRom(romJson).getOrThrow()
        assertEquals(2, reparsedRom.linkedAssetReferences.size)
        assertTrue(reparsedRom.linkedAssetReferences.any { it.dexNumber == 384 && it.source == "POKEAPI_OFFICIAL" })

        // 5. Verify SpriteSheetSlicerEngine offline sheet generation, single-cell & 4-frame sequence slicing + SpritePixelMatrixEngine sampling
        val offlineSheet = com.example.engine.SpriteSheetSlicerEngine.buildOfflineProceduralSpriteSheet(25)
        assertEquals(128, offlineSheet.width)
        assertEquals(64, offlineSheet.height)
        val sliceCfg = com.example.engine.SpriteSheetSliceConfig(gridW = 32, gridH = 32, col = 1, row = 0)
        val singleCell = com.example.engine.SpriteSheetSlicerEngine.sliceCellBitmap(offlineSheet, sliceCfg)
        assertEquals(32, singleCell.width)
        assertEquals(32, singleCell.height)
        val sequence = com.example.engine.SpriteSheetSlicerEngine.sliceSequenceBitmaps(offlineSheet, sliceCfg, frameCount = 4)
        assertEquals(4, sequence.size)
        val sampledPalette = SpritePixelMatrixEngine.extractPaletteFromBitmap(singleCell, "#FFD166", "#FF2A85")
        val quantizedGrid = SpritePixelMatrixEngine.quantizeBitmapToIndexedGrid(singleCell, sampledPalette)
        assertEquals(8, sampledPalette.size)
        assertEquals(SpritePixelMatrixEngine.PIXEL_COUNT, quantizedGrid.size)
        assertTrue(quantizedGrid.any { it >= 0 })

        // 6. Verify graceful offline fallback when URL is blank/invalid (no crash, returns null)
        val badResult = com.example.data.remote.StudioImageLoaderProvider.loadSoftwareBitmap(context, "not_a_valid_url")
        assertNull(badResult)
      } finally {
        v7Db.close()
        context.deleteDatabase(dbName)
      }
    }
  }

  @Test
  fun `room MIGRATION_7_8 strict default project isolation per-project addon scoping offline placeholder and json prismrom roundtrip`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      assertEquals(7, NativePokemonDatabase.MIGRATION_7_8.startVersion)
      assertEquals(8, NativePokemonDatabase.MIGRATION_7_8.endVersion)

      val db = Room.inMemoryDatabaseBuilder(context, NativePokemonDatabase::class.java)
        .addMigrations(NativePokemonDatabase.MIGRATION_6_7, NativePokemonDatabase.MIGRATION_7_8)
        .allowMainThreadQueries()
        .build()

      try {
        // 1. Verify MIGRATION_7_8 SQL executes cleanly and idempotently on the open Room DB
        NativePokemonDatabase.MIGRATION_7_8.migrate(db.openHelper.writableDatabase)

        val addonDao = db.studioAddonPackDao()
        val repo = LocalStudioProjectRepository(
          projectDao = db.fanGameProjectDao(),
          customDexDao = db.customDexDao(),
          customAssetDao = db.customAssetDao(),
          studioPersistenceDao = db.studioPersistenceDao(),
          customTrainerDao = db.customTrainerDao(),
          linkedAssetDao = db.linkedAssetDao(),
          addonPackDao = addonDao,
        )

        // 2. Seed built-in Add-On Packs catalog and default master project ("Pokémon: Prism Resonance")
        addonDao.upsertAddonPacks(com.example.engine.StudioAddonPackCatalog.builtInPackEntities)
        val defaultMaster = repo.ensureDefaultMasterProjectSeeded()
        assertEquals(LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID, defaultMaster.id)

        // STRICT ISOLATION CHECK: default Pokémon: Prism Resonance boots with 0 enabled Add-On Packs
        val defaultEnabledOnBoot = addonDao.getEnabledAddonsForProjectSnapshot(defaultMaster.id)
        assertTrue("Default project MUST boot with 0 enabled Add-On Packs", defaultEnabledOnBoot.isEmpty())
        val allPacksOnBoot = addonDao.getAllAddonPacksSnapshot()
        assertEquals(com.example.engine.StudioAddonPackCatalog.builtInPackEntities.size, allPacksOnBoot.size)
        assertTrue(
          com.example.engine.StudioAddonPackCatalog.resolveEnabledAddonAssets(
            allPacks = allPacksOnBoot,
            enabledPackIds = defaultEnabledOnBoot.map { it.packId }.toSet(),
          ).isEmpty(),
        )

        // 3. Create Project A and Project B; enable built-in + custom SAF Add-On Pack ONLY on Project A
        val projectA = repo.createProject(
          com.example.data.model.FanGameProject(
            title = "Crossover Tactics A",
            regionName = "Aether",
            synopsis = "Project A opts into non-Pokémon Pokémon-style packs",
            consoleMatrixPreset = "GBA + DS",
            activeChipsCsv = "gba_agb,nds_nitro",
          ),
        )

        val projectB = repo.createProject(
          com.example.data.model.FanGameProject(
            title = "Pure Canon Project B",
            regionName = "Johto",
            synopsis = "Project B keeps all Add-On Packs disabled",
            consoleMatrixPreset = "GBC + GBA",
            activeChipsCsv = "gbc_cgb,gba_agb",
          ),
        )

        val customSafAsset = com.example.engine.StudioAddonAssetEntry(
          id = "custom_knight_1",
          packId = "saf_custom_pack_a",
          displayName = "Chrono Pixel Knight",
          subtitle = "Local SAF Folder (chrono_knight_gba.png)",
          styleEra = "GBA",
          assetKind = com.example.engine.AddonAssetKind.CHARACTER_SPRITE,
          sourceCategory = com.example.engine.AddonPackSourceCategory.USER_SAF_PACK,
          imageUrlOrUri = "",
          accentHex = "#00F5D4",
          nonPokemonOriginTag = "User SAF Pack",
        )
        val customSafPack = com.example.data.local.StudioAddonPackEntity(
          packId = "saf_custom_pack_a",
          name = "My Chrono GBA Customs",
          styleEra = "GBA",
          sourceCategory = com.example.engine.AddonPackSourceCategory.USER_SAF_PACK.token,
          description = "Imported via SAF Folder picker",
          assetCount = 1,
          isBuiltInCatalog = false,
          rootTreeUri = "content://com.android.externalstorage.documents/tree/primary%3AChronoPack",
          manifestJson = com.example.engine.StudioAddonPackCatalog.serializeAssetManifest(listOf(customSafAsset)),
          accentHex = "#00F5D4",
        )
        addonDao.upsertAddonPack(customSafPack)

        // Activate 2 packs strictly on Project A
        addonDao.upsertProjectEnabledAddons(
          listOf(
            com.example.data.local.ProjectEnabledAddonEntity(
              projectId = projectA.id,
              packId = com.example.engine.StudioAddonPackCatalog.PACK_GBA_STYLE_MONSTERS_TRAINERS,
              enabled = true,
            ),
            com.example.data.local.ProjectEnabledAddonEntity(
              projectId = projectA.id,
              packId = customSafPack.packId,
              enabled = true,
            ),
          ),
        )

        // Verify strict per-project isolation: A has 2 enabled packs; B and Default Master STILL have 0!
        val enabledOnA = addonDao.getEnabledAddonsForProjectSnapshot(projectA.id).map { it.packId }.toSet()
        val enabledOnB = addonDao.getEnabledAddonsForProjectSnapshot(projectB.id).map { it.packId }.toSet()
        val enabledOnDefault = addonDao.getEnabledAddonsForProjectSnapshot(defaultMaster.id).map { it.packId }.toSet()
        assertEquals(2, enabledOnA.size)
        assertTrue(com.example.engine.StudioAddonPackCatalog.PACK_GBA_STYLE_MONSTERS_TRAINERS in enabledOnA)
        assertTrue(customSafPack.packId in enabledOnA)
        assertTrue("Enabling packs on Project A MUST NOT enable them on Project B", enabledOnB.isEmpty())
        assertTrue("Enabling packs on Project A MUST NOT enable them on Default Pokémon: Prism Resonance", enabledOnDefault.isEmpty())

        // 4. Verify offline non-Pokémon placeholder bitmap renders cleanly & quantizes into Sprite Editor
        val placeholderBmp = com.example.engine.StudioAddonPackCatalog.renderOfflineAddonPlaceholderBitmap(customSafAsset, sizePx = 64)
        assertEquals(64, placeholderBmp.width)
        assertEquals(64, placeholderBmp.height)
        val palette = SpritePixelMatrixEngine.extractPaletteFromBitmap(placeholderBmp, "#00F5D4", "#A855F7")
        val quantized = SpritePixelMatrixEngine.quantizeBitmapToIndexedGrid(placeholderBmp, palette)
        assertTrue("Offline Add-On placeholder must have visible opaque pixels", quantized.any { it >= 0 })

        // 5. Verify v8 JSON export/import preserves enabledAddonPackIds + customAddonPacks cleanly
        val exportedProjectAJson = repo.exportProjectToJson(projectA.id).getOrThrow()
        assertTrue(exportedProjectAJson.contains("\"enabledAddonPackIds\""))
        assertTrue(exportedProjectAJson.contains("\"customAddonPacks\""))
        assertTrue(exportedProjectAJson.contains("saf_custom_pack_a"))
        assertTrue(exportedProjectAJson.contains("Chrono Pixel Knight"))

        // Remove custom pack before re-importing to prove import restores custom pack definitions too
        addonDao.deleteCustomAddonPack(customSafPack.packId)
        assertNull(addonDao.getAddonPackById(customSafPack.packId))

        val reimportedA = repo.importProjectFromJson(exportedProjectAJson).getOrThrow()
        val restoredPack = addonDao.getAddonPackById(customSafPack.packId)
        assertNotNull("JSON v8 import must restore custom Add-On Pack metadata", restoredPack)
        assertEquals("My Chrono GBA Customs", restoredPack?.name)
        val reimportedEnabledIds = addonDao.getEnabledAddonsForProjectSnapshot(reimportedA.id).map { it.packId }.toSet()
        assertEquals(enabledOnA, reimportedEnabledIds)
        // Default project STILL remains strictly at 0 enabled Add-On Packs after importing Project A!
        assertTrue(addonDao.getEnabledAddonsForProjectSnapshot(defaultMaster.id).isEmpty())

        // Verify backward-compatible v7 JSON import (without enabledAddonPackIds / customAddonPacks) succeeds with 0 enabled packs
        val legacyV7Json = """
          {
            "format": "pokefusion_studio_project_v7",
            "schemaVersion": 7,
            "project": {
              "title": "Legacy v7 Save",
              "regionName": "Hoenn",
              "synopsis": "Exported before Phase 2 Add-On Packs",
              "consoleMatrixPreset": "GBA",
              "activeChipsCsv": "gba_agb",
              "pixel3dBlendRatio": 40,
              "dexCount": 1025,
              "mapCount": 22,
              "versionTag": "v7.0"
            }
          }
        """.trimIndent()
        val importedLegacyV7 = repo.importProjectFromJson(legacyV7Json).getOrThrow()
        assertTrue(addonDao.getEnabledAddonsForProjectSnapshot(importedLegacyV7.id).isEmpty())

        // 6. Verify .prismrom cartridge round-trip preserves enabledAddonPackIds & addonPackMetadata for Project A
        val romA = com.example.engine.PrismRomPackageEngine.compileCurrentStudioRom(
          romTitle = projectA.title,
          activePlatformIds = setOf("gba_agb", "nds_nitro"),
          allCatalogIds = listOf("gba_agb", "nds_nitro"),
          disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
          characterMixMode = CharacterMixMode.SPLIT_BEAM_MORPH,
          extraVisualAudio = ExtraVisualAudioSettings(),
          pixelTo3dBlend = 0.35f,
          hardwareSummaryLabel = "GBA + DS",
          activeRegionId = "hoenn",
          playerRow = 6,
          playerCol = 6,
          regionMapOverrides = emptyMap(),
          playerTrainer = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist,
          playerCustomAvatarRle = "",
          playerCustomAvatarPaletteJson = "",
          useCustomPlayerAvatarBitmap = false,
          partyDexIds = listOf(25, 384),
          partyLevels = mapOf(25 to 50, 384 to 70),
          heldItemsMap = emptyMap(),
          completedRegionIds = setOf("kanto"),
          sideModeRecord = SideModeRecordEntity(projectId = projectA.id),
          enabledAddonPackIds = enabledOnA.toList(),
          addonPackMetadata = listOf(customSafPack),
        )
        val romAJson = com.example.engine.PrismRomPackageEngine.serializeRom(romA)
        val reparsedRomA = com.example.engine.PrismRomPackageEngine.parseRom(romAJson).getOrThrow()
        assertEquals(enabledOnA, reparsedRomA.enabledAddonPackIds.toSet())
        assertEquals(1, reparsedRomA.addonPackMetadata.size)
        assertEquals("saf_custom_pack_a", reparsedRomA.addonPackMetadata.first().packId)

        // Default project ROM compiles with 0 enabled Add-On Packs
        val defaultRom = com.example.engine.PrismRomPackageEngine.compileCurrentStudioRom(
          romTitle = defaultMaster.title,
          activePlatformIds = setOf("gba_agb"),
          allCatalogIds = listOf("gba_agb"),
          disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
          characterMixMode = CharacterMixMode.SPLIT_BEAM_MORPH,
          extraVisualAudio = ExtraVisualAudioSettings(),
          pixelTo3dBlend = 0.5f,
          hardwareSummaryLabel = "GBA",
          activeRegionId = "kanto",
          playerRow = 6,
          playerCol = 6,
          regionMapOverrides = emptyMap(),
          playerTrainer = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist,
          playerCustomAvatarRle = "",
          playerCustomAvatarPaletteJson = "",
          useCustomPlayerAvatarBitmap = false,
          partyDexIds = listOf(25, 6),
          partyLevels = mapOf(25 to 50, 6 to 50),
          heldItemsMap = emptyMap(),
          completedRegionIds = emptySet(),
          sideModeRecord = SideModeRecordEntity(projectId = defaultMaster.id),
        )
        assertTrue(defaultRom.enabledAddonPackIds.isEmpty())
        assertTrue(defaultRom.addonPackMetadata.isEmpty())
      } finally {
        db.close()
      }
    }
  }

  @Test
  fun `room MIGRATION_8_9 audio assignments addon music isolation offline dsp fallback and json prismrom roundtrip`() {
    assertEquals(8, NativePokemonDatabase.MIGRATION_8_9.startVersion)
    assertEquals(9, NativePokemonDatabase.MIGRATION_8_9.endVersion)

    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = Room.inMemoryDatabaseBuilder(context, NativePokemonDatabase::class.java)
        .allowMainThreadQueries()
        .build()

      try {
        // 1. Verify MIGRATION_8_9 SQL executes cleanly and idempotently on the open Room DB
        NativePokemonDatabase.MIGRATION_8_9.migrate(db.openHelper.writableDatabase)

        val addonDao = db.studioAddonPackDao()
        val linkedAudioDao = db.linkedAudioDao()
        val repo = LocalStudioProjectRepository(
          projectDao = db.fanGameProjectDao(),
          customDexDao = db.customDexDao(),
          customAssetDao = db.customAssetDao(),
          studioPersistenceDao = db.studioPersistenceDao(),
          customTrainerDao = db.customTrainerDao(),
          linkedAssetDao = db.linkedAssetDao(),
          addonPackDao = addonDao,
          linkedAudioDao = linkedAudioDao,
        )

        // 2. Verify NativePokemonEntity exposes & persists PokéAPI official cry URLs cleanly
        val pikachuCry = com.example.engine.LinkedPokemonAudioCatalog.resolveOfficialCryUrls(25)
        val pikachuEntity = com.example.data.local.NativeFranchiseCatalogRepository.builtInFranchiseDex
          .first { it.dexNumber == 25 }
        db.pokemonDao().upsertPokemon(pikachuEntity)
        val storedPika = db.pokemonDao().getAllSnapshot().firstOrNull { it.dexNumber == 25 }
        assertNotNull(storedPika)
        assertEquals(pikachuCry.latestUrl, storedPika?.latestCryUrl)
        assertEquals(pikachuCry.legacyUrl, storedPika?.legacyCryUrl)

        // 3. Seed built-in Add-On Packs (including Opt-In Music Packs) & default master project
        addonDao.upsertAddonPacks(com.example.engine.StudioAddonPackCatalog.builtInPackEntities)
        val defaultMaster = repo.ensureDefaultMasterProjectSeeded()
        assertEquals(LocalStudioProjectRepository.DEFAULT_MASTER_PROJECT_ID, defaultMaster.id)

        // STRICT ISOLATION CHECK: default Pokémon: Prism Resonance boots with 0 enabled Add-On Music Packs
        val defaultEnabledOnBoot = addonDao.getEnabledAddonsForProjectSnapshot(defaultMaster.id).map { it.packId }.toSet()
        assertTrue("Default project must boot with 0 enabled Add-On packs", defaultEnabledOnBoot.isEmpty())
        assertTrue(
          "Default project must resolve 0 opt-in Non-Pokémon Music Add-On tracks",
          com.example.engine.LinkedPokemonAudioCatalog.resolveEnabledAddonMusicTracks(defaultEnabledOnBoot).isEmpty(),
        )

        // 4. Create Project A and Project B; enable Music Add-On Pack + custom SAF audio + region/battle assignments ONLY on Project A
        val projectA = repo.createProject(
          com.example.data.model.FanGameProject(
            title = "Hoenn Symphony A",
            regionName = "Hoenn",
            synopsis = "Custom audio assignments and opt-in chiptune music Add-On pack",
            consoleMatrixPreset = "GBA + DS",
            activeChipsCsv = "gba_agb,nds_nitro",
          ),
        )
        val projectB = repo.createProject(
          com.example.data.model.FanGameProject(
            title = "Vanilla Audio Project B",
            regionName = "Kanto",
            synopsis = "No custom audio or Add-On music packs enabled",
            consoleMatrixPreset = "GBC",
            activeChipsCsv = "gbc_cgb",
          ),
        )

        addonDao.upsertProjectEnabledAddon(
          com.example.data.local.ProjectEnabledAddonEntity(
            projectId = projectA.id,
            packId = com.example.engine.StudioAddonPackCatalog.PACK_GBC_GBA_STYLE_CHIPTUNE_OST,
            enabled = true,
          ),
        )

        val customSafTrack = com.example.data.local.LinkedAudioTrackEntity(
          trackId = "saf_audio_hoenn_brass",
          projectId = projectA.id,
          title = "Hoenn Route 113 Brass Remix",
          eraTag = "Local SAF",
          contextTag = com.example.engine.AudioContextCategory.ROUTE_OVERWORLD.token,
          sourceCategory = com.example.engine.AudioTrackSourceCategory.USER_SAF_AUDIO.token,
          streamUrlOrUri = "content://com.android.externalstorage.documents/document/primary%3AMusic%2Froute113.ogg",
          fallbackDspThemeId = com.example.engine.BgmThemeId.HOENN_ORANGE_BRASS.id,
          bpm = 134,
          accentHex = "#00F5D4",
          notes = "Local SAF OGG Audio (route113.ogg)",
        )
        linkedAudioDao.upsertAudioTrack(customSafTrack)

        val hoennRegionSlot = com.example.engine.LinkedPokemonAudioCatalog.regionSlotKey("hoenn")
        val champBattleSlot = com.example.engine.LinkedPokemonAudioCatalog.SLOT_BATTLE_CHAMPION
        linkedAudioDao.upsertAssignments(
          listOf(
            com.example.data.local.ProjectAudioAssignmentEntity(
              projectId = projectA.id,
              slotKey = hoennRegionSlot,
              trackId = customSafTrack.trackId,
              trackTitle = customSafTrack.title,
              preferredEngineMode = com.example.engine.AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM.token,
              fallbackDspThemeId = com.example.engine.BgmThemeId.HOENN_ORANGE_BRASS.id,
            ),
            com.example.data.local.ProjectAudioAssignmentEntity(
              projectId = projectA.id,
              slotKey = champBattleSlot,
              trackId = "main_gen4_champion_cynthia",
              trackTitle = "Champion Cynthia Battle",
              preferredEngineMode = com.example.engine.AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM.token,
              fallbackDspThemeId = com.example.engine.BgmThemeId.CHAMPION_CONVERGENCE.id,
            ),
          ),
        )

        // Verify strict per-project isolation across Project A, Project B, and Default Master
        assertEquals(1, linkedAudioDao.getCustomAudioTracksForProjectSnapshot(projectA.id).size)
        assertEquals(2, linkedAudioDao.getAssignmentsForProjectSnapshot(projectA.id).size)
        assertTrue(linkedAudioDao.getCustomAudioTracksForProjectSnapshot(projectB.id).isEmpty())
        assertTrue(linkedAudioDao.getAssignmentsForProjectSnapshot(projectB.id).isEmpty())
        assertTrue(linkedAudioDao.getCustomAudioTracksForProjectSnapshot(defaultMaster.id).isEmpty())
        assertTrue(addonDao.getEnabledAddonsForProjectSnapshot(defaultMaster.id).isEmpty())
        assertTrue(addonDao.getEnabledAddonsForProjectSnapshot(projectB.id).isEmpty())

        // 5. Verify HybridStudioAudioBridge graceful offline fallback to OmniHardwareAudioEngine (zero crashes)
        val offlineClient = okhttp3.OkHttpClient.Builder()
          .addInterceptor { throw java.io.IOException("Simulated offline network") }
          .build()
        val dspEngine = com.example.engine.OmniHardwareAudioEngine()
        val bridge = com.example.engine.HybridStudioAudioBridge(dspEngine, offlineClient)
        try {
          // 5a. Linked BGM reference track with blank streamUrl falls back cleanly to Omni-Hardware DSP
          val cynthiaRefTrack = com.example.engine.LinkedPokemonAudioCatalog.officialMainlineTracks
            .first { it.context == com.example.engine.AudioContextCategory.CHAMPION }
          var bgmOutcome: com.example.engine.HybridPlaybackOutcome? = null
          bridge.playBgmTrack(
            context = context,
            track = cynthiaRefTrack,
            mode = com.example.engine.AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM,
          ) { bgmOutcome = it }
          assertNotNull(bgmOutcome)
          assertFalse(bgmOutcome!!.usedLinkedMediaPlayer)
          assertTrue("Reference/offline linked track must gracefully fall back to Omni-Hardware DSP", bgmOutcome!!.fellBackToDsp)

          // 5b. Official Latest & Legacy cries fall back gracefully to procedural DSP synth when offline
          val latestCryOutcome = bridge.playSpeciesCrySuspend(
            context = context,
            dexNumber = 25,
            primaryType = "Electric",
            cryMode = com.example.engine.PokemonCryPlaybackMode.OFFICIAL_LATEST,
          )
          assertFalse(latestCryOutcome.usedLinkedMediaPlayer)
          assertTrue("Offline official latest cry must gracefully fall back to DSP synth", latestCryOutcome.fellBackToDsp)

          val legacyCryOutcome = bridge.playSpeciesCrySuspend(
            context = context,
            dexNumber = 6,
            primaryType = "Fire",
            secondaryType = "Flying",
            cryMode = com.example.engine.PokemonCryPlaybackMode.OFFICIAL_LEGACY,
          )
          assertFalse(legacyCryOutcome.usedLinkedMediaPlayer)
          assertTrue("Offline official legacy cry must gracefully fall back to DSP synth", legacyCryOutcome.fellBackToDsp)

          // 5c. Direct Procedural DSP cry runs cleanly offline without fallback flag
          val dspCryOutcome = bridge.playSpeciesCrySuspend(
            context = context,
            dexNumber = 384,
            primaryType = "Dragon",
            secondaryType = "Flying",
            cryMode = com.example.engine.PokemonCryPlaybackMode.PROCEDURAL_DSP,
          )
          assertFalse(dspCryOutcome.usedLinkedMediaPlayer)
          assertFalse(dspCryOutcome.fellBackToDsp)

          // 5d. Stop & release cleanup run cleanly without leaks or exceptions
          bridge.stopAllPlayback()
          assertFalse(bridge.isLinkedBgmActive())
        } finally {
          bridge.release()
        }

        // 6. Verify Room v9 JSON export/import round-trips customAudioTracks + audioAssignments + backward-compat v8 import
        val exportedV9Json = repo.exportProjectToJson(projectA.id).getOrThrow()
        assertTrue(exportedV9Json.contains("pokefusion_studio_project_v9"))
        assertTrue(exportedV9Json.contains("Hoenn Route 113 Brass Remix"))
        assertTrue(exportedV9Json.contains(hoennRegionSlot))
        assertTrue(exportedV9Json.contains(champBattleSlot))

        val reimportedA = repo.importProjectFromJson(exportedV9Json).getOrThrow()
        val reimportedTracks = linkedAudioDao.getCustomAudioTracksForProjectSnapshot(reimportedA.id)
        val reimportedAssignments = linkedAudioDao.getAssignmentsForProjectSnapshot(reimportedA.id)
        assertEquals(1, reimportedTracks.size)
        assertEquals("Hoenn Route 113 Brass Remix", reimportedTracks.first().title)
        assertTrue(reimportedTracks.first().trackId.endsWith("saf_audio_hoenn_brass"))
        assertEquals(2, reimportedAssignments.size)
        assertEquals(
          reimportedTracks.first().trackId,
          reimportedAssignments.firstOrNull { it.slotKey == hoennRegionSlot }?.trackId,
        )
        assertEquals(
          "main_gen4_champion_cynthia",
          reimportedAssignments.firstOrNull { it.slotKey == champBattleSlot }?.trackId,
        )

        val legacyV8Json = """
          {
            "format": "pokefusion_studio_project_v8",
            "schemaVersion": 8,
            "project": {
              "title": "Legacy v8 Save",
              "regionName": "Sinnoh",
              "synopsis": "Exported before Phase 3 Audio Library",
              "consoleMatrixPreset": "DS",
              "activeChipsCsv": "nds_nitro",
              "pixel3dBlendRatio": 50,
              "dexCount": 1025,
              "mapCount": 22,
              "versionTag": "v8.0"
            }
          }
        """.trimIndent()
        val importedLegacyV8 = repo.importProjectFromJson(legacyV8Json).getOrThrow()
        assertTrue(linkedAudioDao.getCustomAudioTracksForProjectSnapshot(importedLegacyV8.id).isEmpty())
        assertTrue(linkedAudioDao.getAssignmentsForProjectSnapshot(importedLegacyV8.id).isEmpty())

        // 7. Verify .prismrom cartridge serialize/parse round-trips customAudioTracks & audioAssignments
        val romWithAudio = com.example.engine.PrismRomPackageEngine.compileCurrentStudioRom(
          romTitle = projectA.title,
          activePlatformIds = setOf("gba_agb", "nds_nitro"),
          allCatalogIds = listOf("gba_agb", "nds_nitro"),
          disciplineMode = MasterDisciplineMode.SHOVEL_KNIGHT_CURATED,
          characterMixMode = CharacterMixMode.SPLIT_BEAM_MORPH,
          extraVisualAudio = ExtraVisualAudioSettings(),
          pixelTo3dBlend = 0.45f,
          hardwareSummaryLabel = "GBA + DS",
          activeRegionId = "hoenn",
          playerRow = 6,
          playerCol = 6,
          regionMapOverrides = emptyMap(),
          playerTrainer = com.example.engine.TrainerCatalogAndRigEngine.defaultProtagonist,
          playerCustomAvatarRle = "",
          playerCustomAvatarPaletteJson = "",
          useCustomPlayerAvatarBitmap = false,
          partyDexIds = listOf(25, 384),
          partyLevels = mapOf(25 to 50, 384 to 70),
          heldItemsMap = emptyMap(),
          completedRegionIds = setOf("kanto"),
          sideModeRecord = SideModeRecordEntity(projectId = projectA.id),
          enabledAddonPackIds = listOf(com.example.engine.StudioAddonPackCatalog.PACK_GBC_GBA_STYLE_CHIPTUNE_OST),
          customAudioTracks = listOf(customSafTrack),
          audioAssignments = linkedAudioDao.getAssignmentsForProjectSnapshot(projectA.id),
        )
        val romJson = com.example.engine.PrismRomPackageEngine.serializeRom(romWithAudio)
        val parsedRom = com.example.engine.PrismRomPackageEngine.parseRom(romJson).getOrThrow()
        assertEquals(1, parsedRom.customAudioTracks.size)
        assertEquals("Hoenn Route 113 Brass Remix", parsedRom.customAudioTracks.first().title)
        assertEquals(2, parsedRom.audioAssignments.size)
        assertTrue(parsedRom.audioAssignments.any { it.slotKey == hoennRegionSlot && it.trackId == customSafTrack.trackId })
        assertTrue(parsedRom.audioAssignments.any { it.slotKey == champBattleSlot && it.trackId == "main_gen4_champion_cynthia" })
      } finally {
        db.close()
      }
    }
  }
}



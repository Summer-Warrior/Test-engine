package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.LinkedAssetReferenceEntity
import com.example.data.local.NationalAtlasIndex
import com.example.data.remote.StudioImageLoaderProvider
import com.example.engine.LinkedAssetCatalogEntry
import com.example.engine.LinkedAssetSource
import com.example.engine.LinkedAssetType
import com.example.engine.LinkedPokemonAssetCatalog
import com.example.engine.PokemonFormVariant
import com.example.engine.PokemonSpriteEra
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.VoxelViolet
import com.example.ui.theme.SgbEmerald
import com.example.ui.theme.StudioBorderDark
import com.example.ui.theme.StudioCardDark
import com.example.ui.theme.StudioDeepNavy
import com.example.ui.theme.StudioSurfaceDark
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.SuperFxGold

enum class LinkedBrowserTab(val label: String) {
  OFFICIAL_MULTIGEN("Official #0001–#1025"),
  SPRITERS_OFFICIAL("Spriters (Official)"),
  SPRITERS_CUSTOM("Spriters (Custom)"),
  MODELS_3D("Models 3D"),
  VAULT_SAF("Project Vault & SAF"),
}

/**
 * Reusable Coil-backed Linked Asset thumbnail that uses [StudioImageLoaderProvider] with disk/memory
 * caching and ALWAYS falls back cleanly to [ProceduralCreatureThumbnail] when offline or on error.
 */
@Composable
fun LinkedAssetCachedThumbnail(
  urlOrUri: String,
  fallbackDexNumber: Int,
  contentDescription: String,
  isPixelArt: Boolean,
  is3dModel: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val imageLoader = remember(context) { StudioImageLoaderProvider.get(context) }
  val safeDex = fallbackDexNumber.coerceIn(1, 1025)

  if (urlOrUri.isBlank() || urlOrUri.endsWith(".obj", ignoreCase = true) || urlOrUri.endsWith(".glb", ignoreCase = true)) {
    ProceduralCreatureThumbnail(
      dexNumber = safeDex,
      contentDescription = contentDescription,
      is3dModel = is3dModel || !isPixelArt,
      modifier = modifier,
    )
    return
  }

  val request = remember(context, urlOrUri) {
    ImageRequest.Builder(context)
      .data(urlOrUri)
      .allowHardware(false)
      .build()
  }

  SubcomposeAsyncImage(
    model = request,
    imageLoader = imageLoader,
    contentDescription = contentDescription,
    contentScale = ContentScale.Fit,
    filterQuality = if (isPixelArt) FilterQuality.None else FilterQuality.Medium,
    modifier = modifier,
    loading = {
      ProceduralCreatureThumbnail(
        dexNumber = safeDex,
        contentDescription = "$contentDescription (offline preview)",
        is3dModel = is3dModel || !isPixelArt,
        modifier = Modifier.fillMaxSize(),
      )
    },
    error = {
      ProceduralCreatureThumbnail(
        dexNumber = safeDex,
        contentDescription = "$contentDescription (offline procedural fallback)",
        is3dModel = is3dModel || !isPixelArt,
        modifier = Modifier.fillMaxSize(),
      )
    },
  )
}

/**
 * Unified Searchable Linked Pokémon Asset Browser covering:
 * - Official Multi-Gen PokéAPI / GitHub Sprites & HOME 3D Renders (#0001–#1025 + Regional/Mega/Gmax/Paradox)
 * - The Spriters Resource (Official & Custom / Fan-Made Pokémon Sprite Sheets)
 * - The Models Resource (Official & Custom 3D Models)
 * - Project Linked Vault (Room v7) + SAF Local File Import (`.png/.jpg/.webp` & `.obj/.glb`)
 */
@Composable
fun LinkedAssetBrowserDialog(
  initialDexNumber: Int,
  savedLinkedAssets: List<LinkedAssetReferenceEntity>,
  onDismiss: () -> Unit,
  onCompareInViewport: (LinkedAssetCatalogEntry) -> Unit,
  onLoadAsSpriteReference: (LinkedAssetCatalogEntry) -> Unit,
  onOpenInSheetSlicer: (LinkedAssetCatalogEntry) -> Unit,
  onSaveToProjectVault: (LinkedAssetCatalogEntry) -> Unit,
  onDeleteFromVault: (String) -> Unit,
  onImportSafSpriteSheet: () -> Unit,
  onImportSaf3dModel: () -> Unit,
) {
  val context = LocalContext.current
  var activeTab by remember { mutableStateOf(LinkedBrowserTab.OFFICIAL_MULTIGEN) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedDex by remember(initialDexNumber) { mutableIntStateOf(initialDexNumber.coerceIn(1, 1025)) }
  var selectedEra by remember { mutableStateOf(PokemonSpriteEra.GEN5_BW) }
  var selectedForm by remember { mutableStateOf(PokemonFormVariant.DEFAULT) }
  var isShiny by remember { mutableStateOf(false) }
  var isBack by remember { mutableStateOf(false) }
  var categoryFilter by remember { mutableStateOf("All") }

  val availableForms = remember(selectedDex) {
    LinkedPokemonAssetCatalog.availableFormVariants(selectedDex)
  }
  val effectiveForm = if (selectedForm in availableForms) selectedForm else PokemonFormVariant.DEFAULT

  val speciesSearchMatches = remember(searchQuery, activeTab) {
    if (activeTab != LinkedBrowserTab.OFFICIAL_MULTIGEN) return@remember emptyList()
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) {
      // Show active species + iconic multi-gen spotlight roster (fast & browsable)
      val spotlight = listOf(
        selectedDex, 1, 4, 6, 7, 25, 94, 133, 150, 249, 257, 282, 384,
        445, 448, 643, 658, 778, 887, 1007, 1008, 1025,
      ).distinct()
      spotlight.map { NationalAtlasIndex.peekSpecies(it) }
    } else {
      val exactDex = q.removePrefix("#").toIntOrNull()
      buildList {
        if (exactDex != null && exactDex in 1..1025) {
          add(NationalAtlasIndex.peekSpecies(exactDex))
        }
        for (dex in 1..1025) {
          if (size >= 40) break
          if (dex == exactDex) continue
          val sp = NationalAtlasIndex.peekSpecies(dex)
          if (
            sp.name.lowercase().contains(q) ||
            sp.primaryType.lowercase().contains(q) ||
            sp.regionName.lowercase().contains(q) ||
            sp.dexNumber.toString().contains(q)
          ) {
            add(sp)
          }
        }
      }
    }
  }

  val multiGenComparisonStrip = remember(selectedDex, isShiny, isBack, effectiveForm) {
    LinkedPokemonAssetCatalog.getAllMultiGenEntriesForSpecies(
      dexNumber = selectedDex,
      shiny = isShiny,
      back = isBack,
      formVariant = effectiveForm,
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = StudioDeepNavy,
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier
        .fillMaxWidth(0.96f)
        .fillMaxHeight(0.90f)
        .border(1.5.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        .testTag("linked_asset_browser_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "LINKED POKÉMON ASSETS & 3D REFERENCES",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = CyberCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "All #0001–#1025 Multi-Gen Sprites • Spriters/Models Resource • Offline Cached Fallback",
              style = MaterialTheme.typography.labelSmall,
              color = StudioTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("linked_browser_close_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close Linked Asset Browser", tint = StudioTextPrimary)
          }
        }

        // Source Tabs
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LinkedBrowserTab.entries.forEach { tab ->
            val selected = activeTab == tab
            FilterChip(
              selected = selected,
              onClick = {
                activeTab = tab
                categoryFilter = "All"
              },
              label = {
                Text(
                  text = if (tab == LinkedBrowserTab.VAULT_SAF) "${tab.label} (${savedLinkedAssets.size})" else tab.label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyberCyan.copy(alpha = 0.22f),
                selectedLabelColor = CyberCyan,
              ),
              modifier = Modifier.testTag("linked_tab_${tab.name.lowercase()}"),
            )
          }
        }

        // Search Bar
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          singleLine = true,
          placeholder = {
            Text(
              text = when (activeTab) {
                LinkedBrowserTab.OFFICIAL_MULTIGEN -> "Search #0001–#1025 by Dex #, name, type, or region..."
                LinkedBrowserTab.VAULT_SAF -> "Filter saved Room v7 linked references..."
                else -> "Search sprite sheets, demakes, 3D models, systems..."
              },
              style = MaterialTheme.typography.bodySmall,
              color = StudioTextSecondary,
            )
          },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyberCyan) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = StudioTextSecondary)
              }
            }
          },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberCyan,
            unfocusedBorderColor = StudioBorderDark,
            focusedTextColor = StudioTextPrimary,
            unfocusedTextColor = StudioTextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("linked_browser_search_input"),
        )

        // Tab Body
        when (activeTab) {
          LinkedBrowserTab.OFFICIAL_MULTIGEN -> {
            // Selected Species Multi-Gen Controls (Era, Shiny, Back, Forms)
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioSurfaceDark)
                .border(1.dp, StudioBorderDark, RoundedCornerShape(12.dp))
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val sp = remember(selectedDex) { NationalAtlasIndex.peekSpecies(selectedDex) }
                Text(
                  text = "#${sp.dexNumber.toString().padStart(4, '0')} ${sp.name} — Era & Variant Selector",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = SuperFxGold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  FilterChip(
                    selected = isShiny,
                    onClick = { isShiny = !isShiny },
                    label = { Text("Shiny", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    modifier = Modifier.testTag("linked_toggle_shiny"),
                  )
                  FilterChip(
                    selected = isBack,
                    onClick = { isBack = !isBack },
                    label = { Text("Back", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("linked_toggle_back"),
                  )
                }
              }

              // Era chips
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                PokemonSpriteEra.entries.forEach { era ->
                  FilterChip(
                    selected = selectedEra == era,
                    onClick = { selectedEra = era },
                    label = { Text(era.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = SgbEmerald.copy(alpha = 0.22f),
                      selectedLabelColor = SgbEmerald,
                    ),
                  )
                }
              }

              // Alternate Form chips (if species has Mega/Regional/Gmax/Paradox)
              if (availableForms.size > 1) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  availableForms.forEach { form ->
                    FilterChip(
                      selected = effectiveForm == form,
                      onClick = { selectedForm = form },
                      label = { Text(form.label, style = MaterialTheme.typography.labelSmall) },
                      colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoxelViolet.copy(alpha = 0.22f),
                        selectedLabelColor = VoxelViolet,
                      ),
                    )
                  }
                }
              }

              // Multi-Gen quick preview strip for selectedDex
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                multiGenComparisonStrip.forEach { eraEntry ->
                  val isCurrent = eraEntry.eraTag == selectedEra.label
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                      .width(74.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isCurrent) CyberCyan.copy(alpha = 0.16f) else StudioCardDark)
                      .border(
                        1.dp,
                        if (isCurrent) CyberCyan else StudioBorderDark,
                        RoundedCornerShape(8.dp),
                      )
                      .clickable {
                        val matchingEra = PokemonSpriteEra.entries.firstOrNull { it.label == eraEntry.eraTag }
                        if (matchingEra != null) selectedEra = matchingEra
                      }
                      .padding(6.dp),
                  ) {
                    LinkedAssetCachedThumbnail(
                      urlOrUri = eraEntry.imageUrlOrUri,
                      fallbackDexNumber = eraEntry.dexNumber,
                      contentDescription = eraEntry.displayName,
                      isPixelArt = eraEntry.isPixelArt,
                      is3dModel = eraEntry.assetType == LinkedAssetType.MODEL_3D,
                      modifier = Modifier.size(48.dp),
                    )
                    Text(
                      text = eraEntry.eraTag.replace("Gen ", "G"),
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isCurrent) CyberCyan else StudioTextSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }

            // Species list with instant Compare / Editor Ref / Save actions
            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(speciesSearchMatches, key = { it.dexNumber }) { sp ->
                val formForItem = if (sp.dexNumber == selectedDex) effectiveForm else PokemonFormVariant.DEFAULT
                val entry = remember(sp.dexNumber, selectedEra, isShiny, isBack, formForItem) {
                  LinkedPokemonAssetCatalog.buildOfficialSpeciesEntry(
                    dexNumber = sp.dexNumber,
                    speciesName = sp.name,
                    era = selectedEra,
                    shiny = isShiny && selectedEra.supportsShiny,
                    back = isBack && selectedEra.supportsBack,
                    formVariant = formForItem,
                  )
                }
                LinkedAssetEntryCard(
                  entry = entry,
                  isHighlighted = sp.dexNumber == selectedDex,
                  onSelectCard = { selectedDex = sp.dexNumber },
                  onCompareInViewport = {
                    onCompareInViewport(entry)
                    onDismiss()
                  },
                  onLoadAsSpriteReference = {
                    onLoadAsSpriteReference(entry)
                    onDismiss()
                  },
                  onOpenInSheetSlicer = { onOpenInSheetSlicer(entry) },
                  onSaveToProjectVault = { onSaveToProjectVault(entry) },
                  onOpenSourcePage = null,
                )
              }
            }
          }

          LinkedBrowserTab.SPRITERS_OFFICIAL,
          LinkedBrowserTab.SPRITERS_CUSTOM,
          LinkedBrowserTab.MODELS_3D,
          -> {
            val baseCatalog = remember(activeTab) {
              when (activeTab) {
                LinkedBrowserTab.SPRITERS_OFFICIAL -> LinkedPokemonAssetCatalog.spritersResourceOfficialCatalog
                LinkedBrowserTab.SPRITERS_CUSTOM -> LinkedPokemonAssetCatalog.spritersResourceCustomCatalog
                else -> LinkedPokemonAssetCatalog.modelsResourceCatalog
              }
            }
            val categories = remember(baseCatalog) {
              listOf("All") + baseCatalog.map { it.categoryTag }.distinct()
            }
            val filtered = remember(baseCatalog, searchQuery, categoryFilter) {
              LinkedPokemonAssetCatalog.searchCatalog(baseCatalog, searchQuery, categoryFilter)
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              categories.forEach { cat ->
                FilterChip(
                  selected = categoryFilter == cat,
                  onClick = { categoryFilter = cat },
                  label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

            // Quick SAF import hint banner for downloaded sheets/models
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioCardDark)
                .border(1.dp, StudioBorderDark, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (activeTab == LinkedBrowserTab.MODELS_3D) {
                  "Downloaded a .obj / .glb / texture from Models Resource?"
                } else {
                  "Downloaded a PNG sprite sheet from Spriters Resource?"
                },
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              OutlinedButton(
                onClick = {
                  if (activeTab == LinkedBrowserTab.MODELS_3D) onImportSaf3dModel()
                  else onImportSafSpriteSheet()
                },
                modifier = Modifier.testTag("linked_quick_saf_import_button"),
              ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Import File", style = MaterialTheme.typography.labelSmall)
              }
            }

            LazyColumn(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(filtered, key = { it.id }) { entry ->
                LinkedAssetEntryCard(
                  entry = entry,
                  isHighlighted = false,
                  onSelectCard = {},
                  onCompareInViewport = {
                    onCompareInViewport(entry)
                    onDismiss()
                  },
                  onLoadAsSpriteReference = {
                    onLoadAsSpriteReference(entry)
                    onDismiss()
                  },
                  onOpenInSheetSlicer = if (entry.assetType == LinkedAssetType.SPRITE_SHEET) {
                    { onOpenInSheetSlicer(entry) }
                  } else {
                    null
                  },
                  onSaveToProjectVault = { onSaveToProjectVault(entry) },
                  onOpenSourcePage = entry.sourcePageUrl.takeIf { it.isNotBlank() }?.let { url ->
                    {
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                      }
                    }
                  },
                )
              }
            }
          }

          LinkedBrowserTab.VAULT_SAF -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = onImportSafSpriteSheet,
                colors = ButtonDefaults.buttonColors(
                  containerColor = CyberCyan,
                  contentColor = StudioDeepNavy,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("vault_import_saf_sheet_button"),
              ) {
                Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import Sprite Sheet", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              }
              OutlinedButton(
                onClick = onImportSaf3dModel,
                modifier = Modifier
                  .weight(1f)
                  .testTag("vault_import_saf_3d_button"),
              ) {
                Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import .OBJ / .GLB", style = MaterialTheme.typography.labelMedium)
              }
            }

            val filteredVault = remember(savedLinkedAssets, searchQuery) {
              val q = searchQuery.trim().lowercase()
              savedLinkedAssets.filter { item ->
                q.isEmpty() ||
                  item.displayName.lowercase().contains(q) ||
                  item.source.lowercase().contains(q) ||
                  item.eraTag.lowercase().contains(q) ||
                  item.notes.lowercase().contains(q)
              }
            }

            if (filteredVault.isEmpty()) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(StudioSurfaceDark)
                  .border(1.dp, StudioBorderDark, RoundedCornerShape(12.dp))
                  .padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "No linked references pinned to this project yet.\nPin any Official Sprite, Spriters/Models Resource entry, or import a local PNG/OBJ file above.",
                  style = MaterialTheme.typography.bodySmall,
                  color = StudioTextSecondary,
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(filteredVault, key = { it.id }) { entity ->
                  val entry = remember(entity) { LinkedAssetCatalogEntry.fromRoomEntity(entity) }
                  LinkedAssetEntryCard(
                    entry = entry,
                    isHighlighted = false,
                    onSelectCard = {},
                    onCompareInViewport = {
                      onCompareInViewport(entry)
                      onDismiss()
                    },
                    onLoadAsSpriteReference = {
                      onLoadAsSpriteReference(entry)
                      onDismiss()
                    },
                    onOpenInSheetSlicer = { onOpenInSheetSlicer(entry) },
                    onSaveToProjectVault = null,
                    onOpenSourcePage = entity.sourcePageUrl.takeIf { it.isNotBlank() }?.let { url ->
                      {
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                      }
                    },
                    onDeleteFromVault = { onDeleteFromVault(entity.id) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LinkedAssetEntryCard(
  entry: LinkedAssetCatalogEntry,
  isHighlighted: Boolean,
  onSelectCard: () -> Unit,
  onCompareInViewport: () -> Unit,
  onLoadAsSpriteReference: () -> Unit,
  onOpenInSheetSlicer: (() -> Unit)?,
  onSaveToProjectVault: (() -> Unit)?,
  onOpenSourcePage: (() -> Unit)?,
  onDeleteFromVault: (() -> Unit)? = null,
) {
  val borderColor = if (isHighlighted) CyberCyan else StudioBorderDark
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(StudioCardDark)
      .border(1.dp, borderColor, RoundedCornerShape(12.dp))
      .clickable { onSelectCard() }
      .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(62.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(StudioDeepNavy)
          .border(1.dp, StudioBorderDark, RoundedCornerShape(10.dp))
          .padding(4.dp),
        contentAlignment = Alignment.Center,
      ) {
        LinkedAssetCachedThumbnail(
          urlOrUri = entry.imageUrlOrUri,
          fallbackDexNumber = entry.dexNumber,
          contentDescription = entry.displayName,
          isPixelArt = entry.isPixelArt,
          is3dModel = entry.assetType == LinkedAssetType.MODEL_3D,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = entry.source.shortBadge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = when (entry.source) {
              LinkedAssetSource.POKEAPI_OFFICIAL -> CyberCyan
              LinkedAssetSource.SPRITERS_RESOURCE_OFFICIAL -> SgbEmerald
              LinkedAssetSource.SPRITERS_RESOURCE_CUSTOM -> VoxelViolet
              LinkedAssetSource.MODELS_RESOURCE_OFFICIAL -> SuperFxGold
              LinkedAssetSource.MODELS_RESOURCE_CUSTOM -> Color(0xFFF97316)
              LinkedAssetSource.USER_SAF -> Color(0xFF38BDF8)
            },
          )
          if (entry.eraTag.isNotBlank()) {
            Text(
              text = "• ${entry.eraTag}",
              style = MaterialTheme.typography.labelSmall,
              color = StudioTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Text(
          text = entry.displayName,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = StudioTextPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = entry.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = StudioTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (onDeleteFromVault != null) {
        IconButton(
          onClick = onDeleteFromVault,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Remove from Project Vault", tint = Color(0xFFEF4444))
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Button(
        onClick = onCompareInViewport,
        colors = ButtonDefaults.buttonColors(
          containerColor = CyberCyan,
          contentColor = StudioDeepNavy,
        ),
        shape = RoundedCornerShape(8.dp),
      ) {
        Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Compare", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
      }

      OutlinedButton(
        onClick = onLoadAsSpriteReference,
        shape = RoundedCornerShape(8.dp),
      ) {
        Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Editor Ref", style = MaterialTheme.typography.labelSmall)
      }

      if (onOpenInSheetSlicer != null) {
        OutlinedButton(
          onClick = onOpenInSheetSlicer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Slice Sheet", style = MaterialTheme.typography.labelSmall)
        }
      }

      if (onSaveToProjectVault != null) {
        TextButton(onClick = onSaveToProjectVault) {
          Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp), tint = SuperFxGold)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Pin Vault", style = MaterialTheme.typography.labelSmall, color = SuperFxGold)
        }
      }

      if (onOpenSourcePage != null) {
        TextButton(onClick = onOpenSourcePage) {
          Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp), tint = StudioTextSecondary)
          Spacer(modifier = Modifier.width(4.dp))
          Text("Source", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
        }
      }
    }
  }
}

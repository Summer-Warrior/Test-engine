package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.StudioAddonPackEntity
import com.example.data.model.FanGameProject
import com.example.data.remote.StudioImageLoaderProvider
import com.example.engine.AddonPackSourceCategory
import com.example.engine.StudioAddonAssetEntry
import com.example.engine.StudioAddonPackCatalog
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricCrimson
import com.example.ui.theme.Mode7Sky
import com.example.ui.theme.SgbEmerald
import com.example.ui.theme.StudioBorderDark
import com.example.ui.theme.StudioCardDark
import com.example.ui.theme.StudioDeepNavy
import com.example.ui.theme.StudioSurfaceDark
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.SuperFxGold
import com.example.ui.theme.VoxelViolet

/**
 * Opt-In Add-On Packs Manager panel embedded inside [ResourceManagerSection].
 * Strictly enforces per-project opt-in activation so non-Pokémon customs in the Pokémon art style
 * NEVER pollute "Pokémon: Prism Resonance" unless explicitly toggled ON by the user.
 */
@Composable
fun StudioAddonPacksPanel(
  allAddonPacks: List<StudioAddonPackEntity>,
  enabledPackIds: Set<String>,
  activeProject: FanGameProject?,
  onTogglePackEnabled: (packId: String, enabled: Boolean) -> Unit,
  onImportSafFolderPack: () -> Unit,
  onImportSafZipPack: () -> Unit,
  onDeleteCustomPack: (packId: String) -> Unit,
  onCompareAddonAsset: (StudioAddonAssetEntry) -> Unit,
  onSliceAddonAsset: (StudioAddonAssetEntry) -> Unit,
  onTraceAddonAsset: (StudioAddonAssetEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedEraFilter by remember { mutableStateOf("All") }
  val expandedPackIds = remember { mutableStateMapOf<String, Boolean>() }

  val eraFilters = remember { listOf("All", "GBC", "GBA", "DS", "3DS", "Switch", "Multi-Era", "Local SAF") }

  val filteredPacks = remember(allAddonPacks, selectedEraFilter) {
    allAddonPacks.filter { pack ->
      when (selectedEraFilter) {
        "All" -> true
        "Local SAF" -> pack.sourceCategory == AddonPackSourceCategory.USER_SAF_PACK.token
        else -> pack.styleEra.equals(selectedEraFilter, ignoreCase = true)
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("studio_addon_packs_panel"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Strict Isolation Header & SAF Pack Import Banner
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, VoxelViolet.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = StudioCardDark),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Extension,
                contentDescription = "Opt-In Add-On Packs",
                tint = VoxelViolet,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "OPT-IN ADD-ON PACKS (POKÉMON STYLE CUSTOMS)",
                style = MaterialTheme.typography.labelSmall,
                color = VoxelViolet,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = "${enabledPackIds.size} of ${allAddonPacks.size} Packs Active on ${activeProject?.title ?: "Active Project"}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = StudioTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Strict Isolation Guarantee Pill
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDeepNavy)
            .border(1.dp, SgbEmerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = "Strict Default Project Isolation",
            tint = SgbEmerald,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Strictly isolated & OFF by default. Non-Pokémon customs never enter Prism Resonance's 1,025 Dex, 22-region encounters, or Trainer roster unless toggled ON per project.",
            style = MaterialTheme.typography.labelSmall,
            color = StudioTextSecondary,
          )
        }

        // Zero-Permission SAF Folder & ZIP Pack Importers
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onImportSafFolderPack,
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioDeepNavy),
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("addon_import_folder_button"),
          ) {
            Icon(
              imageVector = Icons.Default.CreateNewFolder,
              contentDescription = "Import Custom Add-On Folder via SAF",
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Mount Folder", fontWeight = FontWeight.Bold, maxLines = 1)
          }

          OutlinedButton(
            onClick = onImportSafZipPack,
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("addon_import_zip_button"),
          ) {
            Icon(
              imageVector = Icons.Default.FolderZip,
              contentDescription = "Import Custom Add-On ZIP via SAF",
              tint = SuperFxGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import ZIP", color = SuperFxGold, fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }

        // Style Era / Source Filter Chips
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          eraFilters.forEach { era ->
            FilterChip(
              selected = selectedEraFilter == era,
              onClick = { selectedEraFilter = era },
              label = { Text(era) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = VoxelViolet.copy(alpha = 0.25f),
                selectedLabelColor = VoxelViolet,
              ),
              modifier = Modifier.testTag("addon_filter_${era.lowercase().replace(" ", "_")}"),
            )
          }
        }
      }
    }

    // Add-On Pack Cards
    if (filteredPacks.isEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceDark),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "No Add-On Packs match '$selectedEraFilter'",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = StudioTextPrimary,
          )
          Text(
            text = "Use Mount Folder or Import ZIP above to register your own local Pokémon-style sprite sheets, tilesets, or 3D models.",
            style = MaterialTheme.typography.bodySmall,
            color = StudioTextSecondary,
          )
        }
      }
    } else {
      filteredPacks.forEach { pack ->
        val isEnabled = pack.packId in enabledPackIds
        val sourceCat = AddonPackSourceCategory.fromToken(pack.sourceCategory)
        val accent = parseHexColorSafe(pack.accentHex, VoxelViolet)
        val assets = remember(pack) { StudioAddonPackCatalog.resolveAssetsForPack(pack) }
        val isExpanded = expandedPackIds[pack.packId] ?: isEnabled

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(
              width = if (isEnabled) 1.5.dp else 1.dp,
              color = if (isEnabled) SgbEmerald else accent.copy(alpha = 0.45f),
              shape = RoundedCornerShape(16.dp),
            )
            .testTag("addon_pack_card_${pack.packId}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = StudioCardDark),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(accent.copy(alpha = 0.2f))
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  ) {
                    Text(
                      text = pack.styleEra.uppercase(),
                      style = MaterialTheme.typography.labelSmall,
                      color = accent,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(StudioDeepNavy)
                      .border(1.dp, StudioBorderDark, RoundedCornerShape(6.dp))
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  ) {
                    Text(
                      text = sourceCat.shortBadge,
                      style = MaterialTheme.typography.labelSmall,
                      color = Mode7Sky,
                    )
                  }
                  Text(
                    text = "${assets.size} assets",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuperFxGold,
                  )
                }

                Text(
                  text = pack.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = StudioTextPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              // Per-Project Opt-In Activation Switch
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                  checked = isEnabled,
                  onCheckedChange = { checked -> onTogglePackEnabled(pack.packId, checked) },
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = StudioDeepNavy,
                    checkedTrackColor = SgbEmerald,
                    uncheckedThumbColor = StudioTextSecondary,
                    uncheckedTrackColor = StudioDeepNavy,
                  ),
                  modifier = Modifier.testTag("addon_toggle_${pack.packId}"),
                )
                Text(
                  text = if (isEnabled) "ON" else "OFF",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isEnabled) SgbEmerald else StudioTextSecondary,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Text(
              text = pack.description,
              style = MaterialTheme.typography.bodySmall,
              color = StudioTextSecondary,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { expandedPackIds[pack.packId] = !isExpanded }
                  .padding(horizontal = 6.dp, vertical = 6.dp)
                  .defaultMinSize(minHeight = 36.dp)
                  .testTag("addon_expand_${pack.packId}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                  contentDescription = if (isExpanded) "Collapse pack assets" else "Expand pack assets",
                  tint = CyberCyan,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = if (isExpanded) "Hide Pack Assets" else "Preview ${assets.size} Assets",
                  style = MaterialTheme.typography.labelMedium,
                  color = CyberCyan,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = if (isEnabled) "Active in Sidebar Add-Ons" else "Isolated (Disabled)",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isEnabled) SgbEmerald else StudioTextSecondary,
                )
                if (!pack.isBuiltInCatalog) {
                  IconButton(
                    onClick = { onDeleteCustomPack(pack.packId) },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("addon_delete_${pack.packId}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.DeleteOutline,
                      contentDescription = "Delete imported Add-On Pack",
                      tint = ElectricCrimson,
                    )
                  }
                }
              }
            }

            if (isExpanded && assets.isNotEmpty()) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                assets.forEach { asset ->
                  AddonAssetRowCard(
                    asset = asset,
                    isPackEnabled = isEnabled,
                    onCompare = { onCompareAddonAsset(asset) },
                    onSlice = { onSliceAddonAsset(asset) },
                    onTrace = { onTraceAddonAsset(asset) },
                    onOpenSourcePage = asset.sourcePageUrl.takeIf { it.isNotBlank() }?.let { url ->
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
          }
        }
      }
    }
  }
}

@Composable
private fun AddonAssetRowCard(
  asset: StudioAddonAssetEntry,
  isPackEnabled: Boolean,
  onCompare: () -> Unit,
  onSlice: () -> Unit,
  onTrace: () -> Unit,
  onOpenSourcePage: (() -> Unit)?,
) {
  val accent = parseHexColorSafe(asset.accentHex, VoxelViolet)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(StudioDeepNavy)
      .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
      .padding(10.dp)
      .testTag("addon_asset_row_${asset.id}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AddonAssetThumbnail(
        asset = asset,
        modifier = Modifier.size(48.dp),
      )

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = asset.displayName,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = StudioTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${asset.styleEra} • ${asset.assetKind.label} • ${asset.nonPokemonOriginTag}",
          style = MaterialTheme.typography.labelSmall,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = asset.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = StudioTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (onOpenSourcePage != null) {
        IconButton(
          onClick = onOpenSourcePage,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = "Open external source page for ${asset.displayName}",
            tint = Mode7Sky,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    if (isPackEnabled) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AddonMiniActionButton(
          icon = Icons.Default.Compare,
          label = "Compare",
          tint = CyberCyan,
          onClick = onCompare,
          modifier = Modifier
            .weight(1f)
            .testTag("addon_compare_${asset.id}"),
        )
        AddonMiniActionButton(
          icon = Icons.Default.GridOn,
          label = "Slice",
          tint = SuperFxGold,
          onClick = onSlice,
          modifier = Modifier
            .weight(1f)
            .testTag("addon_slice_${asset.id}"),
        )
        AddonMiniActionButton(
          icon = Icons.Default.Brush,
          label = "Trace",
          tint = SgbEmerald,
          onClick = onTrace,
          modifier = Modifier
            .weight(1f)
            .testTag("addon_trace_${asset.id}"),
        )
      }
    } else {
      Text(
        text = "Enable this Add-On Pack above to send assets to Viewport Compare, Slicer, or Sprite Editor.",
        style = MaterialTheme.typography.labelSmall,
        color = StudioTextSecondary,
      )
    }
  }
}

@Composable
private fun AddonMiniActionButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .defaultMinSize(minHeight = 40.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(tint.copy(alpha = 0.14f))
      .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = tint,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}

/**
 * Reusable cached thumbnail for any Add-On Pack asset.
 * Loads local SAF files or remote URLs via the shared Coil ImageLoader, falling back cleanly to
 * [StudioAddonPackCatalog.renderOfflineAddonPlaceholderBitmap] (100% offline, non-Pokémon).
 */
@Composable
fun AddonAssetThumbnail(
  asset: StudioAddonAssetEntry,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val accent = parseHexColorSafe(asset.accentHex, VoxelViolet)
  val fallbackBitmap = remember(asset.id, asset.packId, asset.accentHex, asset.assetKind) {
    StudioAddonPackCatalog.renderOfflineAddonPlaceholderBitmap(asset, sizePx = 64)
  }
  val hasLoadableImage = asset.imageUrlOrUri.isNotBlank() && asset.isPixelArt

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(StudioCardDark)
      .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center,
  ) {
    if (hasLoadableImage) {
      val imageLoader = remember(context) { StudioImageLoaderProvider.get(context) }
      val request = remember(asset.imageUrlOrUri) {
        ImageRequest.Builder(context)
          .data(asset.imageUrlOrUri)
          .crossfade(false)
          .build()
      }
      SubcomposeAsyncImage(
        model = request,
        imageLoader = imageLoader,
        contentDescription = "${asset.displayName} Add-On thumbnail",
        contentScale = ContentScale.Fit,
        filterQuality = FilterQuality.None,
        modifier = Modifier
          .fillMaxSize()
          .padding(3.dp),
        loading = {
          Image(
            bitmap = fallbackBitmap.asImageBitmap(),
            contentDescription = "${asset.displayName} offline preview",
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize(),
          )
        },
        error = {
          Image(
            bitmap = fallbackBitmap.asImageBitmap(),
            contentDescription = "${asset.displayName} offline preview",
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize(),
          )
        },
      )
    } else {
      Image(
        bitmap = fallbackBitmap.asImageBitmap(),
        contentDescription = "${asset.displayName} Add-On preview",
        contentScale = ContentScale.Fit,
        filterQuality = FilterQuality.None,
        modifier = Modifier
          .fillMaxSize()
          .padding(3.dp),
      )
    }
  }
}

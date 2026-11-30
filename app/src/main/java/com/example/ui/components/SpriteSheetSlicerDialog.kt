package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.StudioImageLoaderProvider
import com.example.engine.LinkedAssetCatalogEntry
import com.example.engine.SpriteSheetSliceConfig
import com.example.engine.SpriteSheetSlicerEngine
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.SgbEmerald
import com.example.ui.theme.StudioBorderDark
import com.example.ui.theme.StudioCardDark
import com.example.ui.theme.StudioDeepNavy
import com.example.ui.theme.StudioSurfaceDark
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.SuperFxGold

/**
 * Interactive Sprite Sheet Slicer Modal:
 * - Loads any remote URL or local SAF sprite sheet into a software ARGB_8888 Bitmap (with an automatic
 *   4×2 procedural offline sample sheet fallback when offline/uncached).
 * - Displays live grid overlay with tap-to-pick cell selection `(col, row)`.
 * - Adjustable tile width/height (`gridW`, `gridH`), X/Y offset, and X/Y padding + quick size presets.
 * - Live zoomed preview of the sliced frame plus 1-tap actions to send the single cell or a 4-frame
 *   animation sequence straight to the Sprite Editor, Viewport Compare stage, or Room v7 Project Vault.
 */
@Composable
fun SpriteSheetSlicerDialog(
  entry: LinkedAssetCatalogEntry,
  initialSheetBitmap: Bitmap? = null,
  onDismiss: () -> Unit,
  onImportLocalSheet: () -> Unit,
  onUseSingleFrameAsReference: (Bitmap, SpriteSheetSliceConfig, LinkedAssetCatalogEntry) -> Unit,
  onUseSingleFrameInViewport: (Bitmap, SpriteSheetSliceConfig, LinkedAssetCatalogEntry) -> Unit,
  onSliceSequenceToEditor: (List<Bitmap>, SpriteSheetSliceConfig, LinkedAssetCatalogEntry) -> Unit,
  onSaveSliceToVault: (SpriteSheetSliceConfig, LinkedAssetCatalogEntry) -> Unit,
) {
  val context = LocalContext.current
  var sheetBitmap by remember(entry.id, initialSheetBitmap) { mutableStateOf(initialSheetBitmap) }
  var isLoading by remember(entry.id, initialSheetBitmap) { mutableStateOf(initialSheetBitmap == null) }
  var usingOfflineFallback by remember(entry.id) { mutableStateOf(false) }

  var config by remember(entry.id) {
    mutableStateOf((entry.defaultSliceConfig ?: SpriteSheetSliceConfig(gridW = 32, gridH = 32)).normalized())
  }

  LaunchedEffect(entry.id, entry.imageUrlOrUri, initialSheetBitmap) {
    if (initialSheetBitmap != null) {
      sheetBitmap = initialSheetBitmap
      isLoading = false
      usingOfflineFallback = false
      return@LaunchedEffect
    }
    isLoading = true
    val loaded = StudioImageLoaderProvider.loadSoftwareBitmap(context, entry.imageUrlOrUri, maxDimensionPx = 1536)
    if (loaded != null) {
      sheetBitmap = loaded
      usingOfflineFallback = false
      // Auto-fit grid if loaded sprite is smaller than preset (e.g., 96x96 single sprite preview)
      if (loaded.width <= config.gridW && loaded.height <= config.gridH) {
        config = config.copy(
          gridW = loaded.width.coerceIn(16, 128),
          gridH = loaded.height.coerceIn(16, 128),
          offsetX = 0,
          offsetY = 0,
          col = 0,
          row = 0,
        )
      }
    } else {
      sheetBitmap = SpriteSheetSlicerEngine.buildOfflineProceduralSpriteSheet(entry.dexNumber.coerceIn(1, 1025))
      usingOfflineFallback = true
      config = SpriteSheetSliceConfig(gridW = 32, gridH = 32, offsetX = 0, offsetY = 0, col = 0, row = 0)
    }
    isLoading = false
  }

  val activeSheet = sheetBitmap
  val sliceRect = remember(activeSheet, config) {
    activeSheet?.let { SpriteSheetSlicerEngine.computeSliceRect(it.width, it.height, config) }
  }
  val slicedPreviewBitmap = remember(activeSheet, config) {
    activeSheet?.let { SpriteSheetSlicerEngine.sliceCellBitmap(it, config) }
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
        .border(1.5.dp, SuperFxGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        .testTag("sprite_sheet_slicer_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(14.dp)
          .verticalScroll(rememberScrollState()),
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
              text = "SPRITE SHEET SLICER",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SuperFxGold,
            )
            Text(
              text = entry.displayName,
              style = MaterialTheme.typography.labelSmall,
              color = StudioTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          OutlinedButton(
            onClick = onImportLocalSheet,
            modifier = Modifier.testTag("slicer_import_local_sheet_button"),
          ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Local PNG", style = MaterialTheme.typography.labelSmall)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close Sprite Sheet Slicer", tint = StudioTextPrimary)
          }
        }

        if (usingOfflineFallback) {
          Text(
            text = "Offline mode: displaying a 4×2 procedural reference sheet (128×64, 32×32 cells). Tap 'Local PNG' to slice any downloaded Spriters Resource sheet.",
            style = MaterialTheme.typography.labelSmall,
            color = SuperFxGold,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(StudioCardDark)
              .padding(8.dp),
          )
        }

        // Interactive Sheet Grid Canvas + Zoomed Preview
        if (isLoading || activeSheet == null || sliceRect == null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(200.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = CyberCyan)
          }
        } else {
          val sheetImg = remember(activeSheet) { activeSheet.asImageBitmap() }
          val aspect = (activeSheet.width.toFloat() / activeSheet.height.coerceAtLeast(1).toFloat())
            .coerceIn(0.6f, 2.2f)

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF0A1020))
              .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
              .padding(6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(
              modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(aspect)
                .pointerInput(activeSheet, config) {
                  detectTapGestures { tap ->
                    if (size.width <= 0 || size.height <= 0) return@detectTapGestures
                    val pxX = (tap.x / size.width * activeSheet.width).toInt()
                    val pxY = (tap.y / size.height * activeSheet.height).toInt()
                    val strideX = (config.gridW + config.paddingX).coerceAtLeast(1)
                    val strideY = (config.gridH + config.paddingY).coerceAtLeast(1)
                    val pickedCol = ((pxX - config.offsetX).coerceAtLeast(0)) / strideX
                    val pickedRow = ((pxY - config.offsetY).coerceAtLeast(0)) / strideY
                    config = config.copy(
                      col = pickedCol.coerceIn(0, (sliceRect.totalCols - 1).coerceAtLeast(0)),
                      row = pickedRow.coerceIn(0, (sliceRect.totalRows - 1).coerceAtLeast(0)),
                    )
                  }
                }
                .testTag("slicer_sheet_canvas"),
            ) {
              drawImage(
                image = sheetImg,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.None,
              )

              val scaleX = size.width / activeSheet.width.coerceAtLeast(1).toFloat()
              val scaleY = size.height / activeSheet.height.coerceAtLeast(1).toFloat()
              val strideX = config.gridW + config.paddingX
              val strideY = config.gridH + config.paddingY

              // Draw grid cell outlines (capped for performance on huge sheets)
              val drawCols = sliceRect.totalCols.coerceAtMost(24)
              val drawRows = sliceRect.totalRows.coerceAtMost(24)
              for (r in 0 until drawRows) {
                for (c in 0 until drawCols) {
                  val x = (config.offsetX + c * strideX) * scaleX
                  val y = (config.offsetY + r * strideY) * scaleY
                  val w = config.gridW * scaleX
                  val h = config.gridH * scaleY
                  drawRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(x, y),
                    size = Size(w, h),
                    style = Stroke(width = 1f),
                  )
                }
              }

              // Highlight active sliced cell
              drawRect(
                color = SuperFxGold,
                topLeft = Offset(sliceRect.left * scaleX, sliceRect.top * scaleY),
                size = Size(sliceRect.width * scaleX, sliceRect.height * scaleY),
                style = Stroke(width = 3.dp.toPx()),
              )
            }
          }

          // Info + Zoomed Sliced Frame Preview
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(StudioCardDark)
              .border(1.dp, StudioBorderDark, RoundedCornerShape(12.dp))
              .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioDeepNavy)
                .border(1.dp, SuperFxGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(4.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (slicedPreviewBitmap != null) {
                val previewImg = remember(slicedPreviewBitmap) { slicedPreviewBitmap.asImageBitmap() }
                Image(
                  bitmap = previewImg,
                  contentDescription = "Sliced frame preview",
                  filterQuality = FilterQuality.None,
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = "Sheet: ${activeSheet.width}×${activeSheet.height} px • Grid: ${sliceRect.totalCols} cols × ${sliceRect.totalRows} rows",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CyberCyan,
              )
              Text(
                text = "Selected Cell: Col ${sliceRect.clampedCol}, Row ${sliceRect.clampedRow}  (${sliceRect.width}×${sliceRect.height} px at ${sliceRect.left},${sliceRect.top})",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextPrimary,
              )
              Text(
                text = "Tap any grid cell above or adjust dimensions below.",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
              )
            }
          }

          // Quick tile presets
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(16, 24, 32, 48, 56, 64, 80, 96).forEach { sz ->
              FilterChip(
                selected = config.gridW == sz && config.gridH == sz,
                onClick = { config = config.copy(gridW = sz, gridH = sz, col = 0, row = 0) },
                label = { Text("${sz}×${sz}", style = MaterialTheme.typography.labelSmall) },
              )
            }
          }

          // Numeric Steppers (Grid W/H, Offset X/Y, Padding X/Y, Col/Row)
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(StudioSurfaceDark)
              .border(1.dp, StudioBorderDark, RoundedCornerShape(12.dp))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SlicerStepper("Tile W", config.gridW, Modifier.weight(1f)) { d ->
                config = config.copy(gridW = (config.gridW + d * 4).coerceIn(8, 256))
              }
              SlicerStepper("Tile H", config.gridH, Modifier.weight(1f)) { d ->
                config = config.copy(gridH = (config.gridH + d * 4).coerceIn(8, 256))
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SlicerStepper("Offset X", config.offsetX, Modifier.weight(1f)) { d ->
                config = config.copy(offsetX = (config.offsetX + d).coerceAtLeast(0))
              }
              SlicerStepper("Offset Y", config.offsetY, Modifier.weight(1f)) { d ->
                config = config.copy(offsetY = (config.offsetY + d).coerceAtLeast(0))
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SlicerStepper("Pad X", config.paddingX, Modifier.weight(1f)) { d ->
                config = config.copy(paddingX = (config.paddingX + d).coerceIn(0, 64))
              }
              SlicerStepper("Pad Y", config.paddingY, Modifier.weight(1f)) { d ->
                config = config.copy(paddingY = (config.paddingY + d).coerceIn(0, 64))
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              SlicerStepper("Col", sliceRect.clampedCol, Modifier.weight(1f)) { d ->
                config = config.copy(col = (sliceRect.clampedCol + d).coerceIn(0, (sliceRect.totalCols - 1).coerceAtLeast(0)))
              }
              SlicerStepper("Row", sliceRect.clampedRow, Modifier.weight(1f)) { d ->
                config = config.copy(row = (sliceRect.clampedRow + d).coerceIn(0, (sliceRect.totalRows - 1).coerceAtLeast(0)))
              }
            }
          }

          // Primary Actions
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                slicedPreviewBitmap?.let { bmp ->
                  onUseSingleFrameAsReference(bmp, config, entry)
                  onDismiss()
                }
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = CyberCyan,
                contentColor = StudioDeepNavy,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("slicer_use_frame_ref_button"),
            ) {
              Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Load Frame Ref", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }

            Button(
              onClick = {
                val frames = SpriteSheetSlicerEngine.sliceSequenceBitmaps(activeSheet, config, frameCount = 4)
                if (frames.isNotEmpty()) {
                  onSliceSequenceToEditor(frames, config, entry)
                  onDismiss()
                }
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = SgbEmerald,
                contentColor = StudioDeepNavy,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("slicer_slice_sequence_button"),
            ) {
              Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Slice 4 Frames", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                slicedPreviewBitmap?.let { bmp ->
                  onUseSingleFrameInViewport(bmp, config, entry)
                  onDismiss()
                }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Compare Viewport", style = MaterialTheme.typography.labelSmall)
            }

            OutlinedButton(
              onClick = { onSaveSliceToVault(config, entry) },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = SuperFxGold)
              Spacer(modifier = Modifier.width(4.dp))
              Text("Pin Slice Vault", style = MaterialTheme.typography.labelSmall, color = SuperFxGold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SlicerStepper(
  label: String,
  value: Int,
  modifier: Modifier = Modifier,
  onStep: (Int) -> Unit,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(StudioCardDark)
      .border(1.dp, StudioBorderDark, RoundedCornerShape(8.dp))
      .padding(horizontal = 6.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "$label: $value",
      style = MaterialTheme.typography.labelSmall,
      color = StudioTextPrimary,
      fontWeight = FontWeight.SemiBold,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = { onStep(-1) }, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = CyberCyan, modifier = Modifier.size(16.dp))
      }
      IconButton(onClick = { onStep(1) }, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = CyberCyan, modifier = Modifier.size(16.dp))
      }
    }
  }
}

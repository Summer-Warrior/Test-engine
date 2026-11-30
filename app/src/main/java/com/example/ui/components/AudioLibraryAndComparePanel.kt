package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NativePokemonEntity
import com.example.data.local.ProjectAudioAssignmentEntity
import com.example.data.model.FanGameProject
import com.example.engine.AudioContextCategory
import com.example.engine.AudioPlaybackEngineMode
import com.example.engine.AudioTrackSourceCategory
import com.example.engine.LinkedAudioTrackSpec
import com.example.engine.LinkedPokemonAudioCatalog
import com.example.engine.PokemonCryPlaybackMode
import com.example.engine.StudioAddonPackCatalog
import com.example.ui.AudioConsoleUiState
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
 * Complete Pokémon Music, Official Cries (#0001–#1025), Fan/SAF Audio Library, and
 * 1-Tap A/B Comparison Console (Linked Official / Custom Track vs Omni-Hardware 44.1kHz DSP).
 */
@Composable
fun AudioLibraryAndComparePanel(
  visibleTracks: List<LinkedAudioTrackSpec>,
  audioAssignments: List<ProjectAudioAssignmentEntity>,
  audioState: AudioConsoleUiState,
  activeProject: FanGameProject?,
  featuredPokemon: NativePokemonEntity?,
  enabledAddonPackIds: Set<String>,
  onSetPlaybackEngineMode: (AudioPlaybackEngineMode) -> Unit,
  onSetCryPlaybackMode: (PokemonCryPlaybackMode) -> Unit,
  onPlayTrack: (LinkedAudioTrackSpec) -> Unit,
  onToggleBgm: () -> Unit,
  onToggleMute: () -> Unit,
  onAuditionFeaturedCry: (PokemonCryPlaybackMode) -> Unit,
  onAssignTrackToSlot: (slotKey: String, track: LinkedAudioTrackSpec) -> Unit,
  onClearSlotAssignment: (slotKey: String) -> Unit,
  onImportSafAudioFile: () -> Unit,
  onImportSafAudioFolder: () -> Unit,
  onDeleteCustomTrack: (trackId: String) -> Unit,
  onOpenAddonPacksTab: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedSource by remember { mutableStateOf<AudioTrackSourceCategory?>(null) }
  var selectedEra by remember { mutableStateOf("All") }
  var selectedContext by remember { mutableStateOf<AudioContextCategory?>(null) }
  var trackPendingAssignment by remember { mutableStateOf<LinkedAudioTrackSpec?>(null) }

  val assignmentsBySlot = remember(audioAssignments) {
    LinkedPokemonAudioCatalog.summarizeAssignmentsForDisplay(audioAssignments)
  }
  val assignedSlotCountByTrack = remember(audioAssignments) {
    audioAssignments.groupingBy { it.trackId }.eachCount()
  }
  val enabledMusicAddonCount = remember(enabledAddonPackIds) {
    StudioAddonPackCatalog.builtInPackEntities.count { pack ->
      pack.packId in enabledAddonPackIds &&
        pack.sourceCategory == com.example.engine.AddonPackSourceCategory.MUSIC_STYLE_CUSTOMS.token
    }
  }
  val filteredTracks = remember(visibleTracks, searchQuery, selectedSource, selectedEra, selectedContext) {
    LinkedPokemonAudioCatalog.searchAndFilter(
      tracks = visibleTracks,
      query = searchQuery,
      sourceFilter = selectedSource,
      eraFilter = selectedEra,
      contextFilter = selectedContext,
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Live A/B Audio Compare Control Deck
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, SuperFxGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        .testTag("audio_library_ab_compare_card"),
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
            Text(
              text = "A/B AUDIO ENGINE COMPARE • ${activeProject?.title ?: "Pokémon: Prism Resonance"}",
              style = MaterialTheme.typography.labelSmall,
              color = SuperFxGold,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = audioState.activeLinkedTrackTitle.ifBlank { audioState.activeBgmTheme.displayName },
              style = MaterialTheme.typography.titleMedium,
              color = StudioTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = audioState.activeAudioStatusLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (audioState.usedOfflineDspFallback) SuperFxGold else CyberCyan,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onToggleBgm,
              modifier = Modifier.testTag("audio_library_play_pause_button"),
            ) {
              Icon(
                imageVector = if (audioState.isBgmPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (audioState.isBgmPlaying) "Stop Playback" else "Start Playback",
                tint = SgbEmerald,
              )
            }
            IconButton(
              onClick = onToggleMute,
              modifier = Modifier.testTag("audio_library_mute_button"),
            ) {
              Icon(
                imageVector = if (audioState.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                contentDescription = if (audioState.isMuted) "Unmute Audio" else "Mute Audio",
                tint = if (audioState.isMuted) ElectricCrimson else CyberCyan,
              )
            }
          }
        }

        // 1-Tap A/B Engine Switcher
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val linkedActive = audioState.playbackEngineMode == AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM
          FilterChip(
            selected = linkedActive,
            onClick = { onSetPlaybackEngineMode(AudioPlaybackEngineMode.LINKED_OFFICIAL_CUSTOM) },
            leadingIcon = { Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("A: Linked Official / Custom", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = CyberCyan.copy(alpha = 0.24f),
              selectedLabelColor = CyberCyan,
              selectedLeadingIconColor = CyberCyan,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("audio_ab_mode_linked"),
          )
          FilterChip(
            selected = !linkedActive,
            onClick = { onSetPlaybackEngineMode(AudioPlaybackEngineMode.DSP_OMNI_HARDWARE) },
            leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(15.dp)) },
            label = { Text("B: Omni-HW 44.1kHz DSP", style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = SuperFxGold.copy(alpha = 0.24f),
              selectedLabelColor = SuperFxGold,
              selectedLeadingIconColor = SuperFxGold,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("audio_ab_mode_dsp"),
          )
        }

        // Official Cries A/B Strip (#0001–#1025)
        val dexNum = featuredPokemon?.dexNumber ?: 25
        val speciesName = featuredPokemon?.name ?: "Pikachu"
        val crySpec = remember(dexNum) { LinkedPokemonAudioCatalog.resolveOfficialCryUrls(dexNum) }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = StudioDeepNavy,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorderDark, RoundedCornerShape(12.dp)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "OFFICIAL POKÉMON CRIES A/B (#${dexNum.toString().padStart(4, '0')} $speciesName • Cached Offline)",
              style = MaterialTheme.typography.labelSmall,
              color = Mode7Sky,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PokemonCryPlaybackMode.entries.forEach { mode ->
                val disabledLegacy = mode == PokemonCryPlaybackMode.OFFICIAL_LEGACY && !crySpec.hasLegacyCry
                val selected = audioState.cryPlaybackMode == mode
                FilterChip(
                  selected = selected,
                  enabled = !disabledLegacy,
                  onClick = {
                    onSetCryPlaybackMode(mode)
                    onAuditionFeaturedCry(mode)
                  },
                  leadingIcon = {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                  label = {
                    Text(
                      text = if (disabledLegacy) "Legacy (#1–#649)" else mode.label,
                      style = MaterialTheme.typography.labelSmall,
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SgbEmerald.copy(alpha = 0.24f),
                    selectedLabelColor = SgbEmerald,
                    selectedLeadingIconColor = SgbEmerald,
                  ),
                  modifier = Modifier.testTag("audio_library_cry_mode_${mode.token.lowercase()}"),
                )
              }
            }
          }
        }
      }
    }

    // 2. SAF Local Audio Import + Opt-In Music Add-On Pack Isolation Notice
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, StudioBorderDark, RoundedCornerShape(16.dp)),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = StudioSurfaceDark),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onImportSafAudioFile,
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = StudioDeepNavy),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("audio_import_saf_file_button"),
          ) {
            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import Audio File", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onImportSafAudioFolder,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("audio_import_saf_folder_button"),
          ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = SuperFxGold)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import Folder", style = MaterialTheme.typography.labelSmall, color = SuperFxGold)
          }
        }

        // Strict Isolation Banner for Non-Pokémon Music Add-On Packs
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(VoxelViolet.copy(alpha = 0.14f))
            .border(1.dp, VoxelViolet.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Default.Extension, contentDescription = null, tint = VoxelViolet, modifier = Modifier.size(16.dp))
            Text(
              text = if (enabledMusicAddonCount == 0) {
                "Non-Pokémon Music Add-Ons isolated (0 enabled on this project)."
              } else {
                "$enabledMusicAddonCount Music Add-On Pack(s) enabled on this project."
              },
              style = MaterialTheme.typography.labelSmall,
              color = StudioTextPrimary,
            )
          }
          TextButton(
            onClick = onOpenAddonPacksTab,
            modifier = Modifier.testTag("audio_open_addon_packs_button"),
          ) {
            Text("Manage", color = VoxelViolet, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // 3. Search + Source / Era / Context Filters
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      label = { Text("Search Gen I–IX, Spin-Offs, Anime, Remixes, or SAF tracks...") },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyberCyan) },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("audio_library_search_input"),
    )

    // Source Filter Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = selectedSource == null,
        onClick = { selectedSource = null },
        label = { Text("All (${visibleTracks.size})", style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.testTag("audio_source_all"),
      )
      AudioTrackSourceCategory.entries.forEach { cat ->
        val count = visibleTracks.count { it.sourceCategory == cat }
        FilterChip(
          selected = selectedSource == cat,
          onClick = { selectedSource = if (selectedSource == cat) null else cat },
          label = { Text("${cat.label} ($count)", style = MaterialTheme.typography.labelSmall) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CyberCyan.copy(alpha = 0.22f),
            selectedLabelColor = CyberCyan,
          ),
          modifier = Modifier.testTag("audio_source_${cat.token.lowercase()}"),
        )
      }
    }

    // Era Filter Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LinkedPokemonAudioCatalog.eraFilterOptions.forEach { era ->
        FilterChip(
          selected = selectedEra == era,
          onClick = { selectedEra = era },
          label = { Text(era, style = MaterialTheme.typography.labelSmall) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SuperFxGold.copy(alpha = 0.22f),
            selectedLabelColor = SuperFxGold,
          ),
          modifier = Modifier.testTag("audio_era_${era.lowercase().replace(' ', '_')}"),
        )
      }
    }

    // Context Filter Row (all 13 mainline/spin-off contexts)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = selectedContext == null,
        onClick = { selectedContext = null },
        label = { Text("Any Context", style = MaterialTheme.typography.labelSmall) },
      )
      AudioContextCategory.entries.forEach { ctx ->
        FilterChip(
          selected = selectedContext == ctx,
          onClick = { selectedContext = if (selectedContext == ctx) null else ctx },
          label = { Text(ctx.label, style = MaterialTheme.typography.labelSmall) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SgbEmerald.copy(alpha = 0.22f),
            selectedLabelColor = SgbEmerald,
          ),
          modifier = Modifier.testTag("audio_ctx_${ctx.token.lowercase()}"),
        )
      }
    }

    // 4. Track Catalog List
    Text(
      text = "AUDIO LIBRARY (${filteredTracks.size} TRACKS • ${audioAssignments.size} ACTIVE REGION/BATTLE ASSIGNMENTS)",
      style = MaterialTheme.typography.labelSmall,
      color = StudioTextSecondary,
      fontWeight = FontWeight.Bold,
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 460.dp)
        .testTag("audio_library_track_list"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(filteredTracks, key = { it.trackId }) { track ->
        val isActiveTrack = audioState.activeLinkedTrackId == track.trackId && audioState.isBgmPlaying
        val assignedCount = assignedSlotCountByTrack[track.trackId] ?: 0
        val accent = parseHexColorSafe(track.accentHex, CyberCyan)
        val isUserSaf = track.sourceCategory == AudioTrackSourceCategory.USER_SAF_AUDIO

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(
              width = if (isActiveTrack) 1.5.dp else 1.dp,
              color = if (isActiveTrack) accent else StudioBorderDark,
              shape = RoundedCornerShape(14.dp),
            )
            .testTag("audio_track_card_${track.trackId}"),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = StudioCardDark),
        ) {
          Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(accent.copy(alpha = 0.20f))
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  ) {
                    Text(
                      text = "${track.eraTag} • ${track.sourceCategory.shortBadge}",
                      style = MaterialTheme.typography.labelSmall,
                      color = accent,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = "${track.context.label} • ${track.bpm} BPM",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = track.title,
                  style = MaterialTheme.typography.titleSmall,
                  color = StudioTextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${track.gameOrigin} • DSP Fallback: ${track.fallbackBgmThemeId.displayName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = StudioTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { onPlayTrack(track) },
                  modifier = Modifier.testTag("audio_track_play_${track.trackId}"),
                ) {
                  Icon(
                    imageVector = if (isActiveTrack) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Audition ${track.title}",
                    tint = if (isActiveTrack) SgbEmerald else accent,
                  )
                }
                if (isUserSaf) {
                  IconButton(
                    onClick = { onDeleteCustomTrack(track.trackId) },
                    modifier = Modifier.testTag("audio_track_delete_${track.trackId}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.DeleteOutline,
                      contentDescription = "Remove ${track.title}",
                      tint = ElectricCrimson,
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = track.description.ifBlank { "100% offline DSP fallback ready." },
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              OutlinedButton(
                onClick = { trackPendingAssignment = track },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("audio_track_assign_${track.trackId}"),
              ) {
                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp), tint = SuperFxGold)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (assignedCount > 0) "Assigned ($assignedCount)" else "Assign Slot",
                  style = MaterialTheme.typography.labelSmall,
                  color = SuperFxGold,
                )
              }
            }
          }
        }
      }
    }
  }

  // Per-Region (22) & Per-Battle (6) Slot Assignment Dialog
  val pendingTrack = trackPendingAssignment
  if (pendingTrack != null) {
    AlertDialog(
      onDismissRequest = { trackPendingAssignment = null },
      containerColor = StudioCardDark,
      title = {
        Column {
          Text(
            text = "Assign Track to Region / Battle",
            style = MaterialTheme.typography.titleMedium,
            color = StudioTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${pendingTrack.title} (${pendingTrack.eraTag})",
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      },
      text = {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(LinkedPokemonAudioCatalog.allAssignmentSlots, key = { it.slotKey }) { slot ->
            val currentAssign = assignmentsBySlot[slot.slotKey]
            val isThisTrack = currentAssign?.trackId == pendingTrack.trackId
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (isThisTrack) SgbEmerald.copy(alpha = 0.16f) else StudioSurfaceDark,
              modifier = Modifier
                .fillMaxWidth()
                .border(
                  width = 1.dp,
                  color = if (isThisTrack) SgbEmerald else StudioBorderDark,
                  shape = RoundedCornerShape(10.dp),
                ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${slot.groupLabel} • ${slot.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = currentAssign?.let { "Active: ${it.trackTitle}" }
                      ?: "Default DSP: ${slot.defaultDspThemeId.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentAssign != null) SuperFxGold else StudioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (isThisTrack) {
                  TextButton(
                    onClick = { onClearSlotAssignment(slot.slotKey) },
                    modifier = Modifier.testTag("audio_slot_clear_${slot.slotKey}"),
                  ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SgbEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear", color = ElectricCrimson, style = MaterialTheme.typography.labelSmall)
                  }
                } else {
                  TextButton(
                    onClick = { onAssignTrackToSlot(slot.slotKey, pendingTrack) },
                    modifier = Modifier.testTag("audio_slot_assign_${slot.slotKey}"),
                  ) {
                    Text("Assign", color = CyberCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { trackPendingAssignment = null }) {
          Text("Done", color = CyberCyan)
        }
      },
    )
  }
}

package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceHardwareProfile
import com.example.data.DeviceTier
import com.example.data.GraphicsSettings
import com.example.data.ImportedGame
import com.example.data.SavedataEntry
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentPrimary
import com.example.ui.theme.ParchmentSecondary
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBorder
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TempleGoldContainer
import com.example.ui.theme.TempleObsidian
import com.example.ui.theme.TempleOnAccent
import com.example.ui.theme.TempleOutline
import com.example.ui.theme.TempleSurface
import com.example.ui.theme.TempleSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GamesTab(
    uiState: LauncherUiState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onAddGame: () -> Unit,
    onImportSaveFile: () -> Unit,
    onImportSaveFolder: () -> Unit,
    onSearchChange: (String) -> Unit,
    onPlay: (ImportedGame) -> Unit,
    onDelete: (ImportedGame) -> Unit,
    onMigrateGame: (ImportedGame) -> Unit,
    onPreviewPad: () -> Unit
) {
    var gameToDelete by remember { mutableStateOf<ImportedGame?>(null) }
    var showSaveImportChoice by remember { mutableStateOf(false) }

    val filteredGames = remember(uiState.games, uiState.searchQuery) {
        if (uiState.searchQuery.isBlank()) uiState.games
        else uiState.games.filter {
            it.displayTitle.contains(uiState.searchQuery, ignoreCase = true) ||
                it.name.contains(uiState.searchQuery, ignoreCase = true) ||
                it.discId.contains(uiState.searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExpeditionHeroCard(
                primaryGame = uiState.games.firstOrNull(),
                onPlay = onPlay,
                onAddGame = onAddGame
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpeditionActionTile(
                    title = if (uiState.savedataList.isEmpty()) "Save Data" else "Save (${uiState.savedataList.size})",
                    subtitle = "IJ1 & IJ2 • .zip / Folder",
                    icon = Icons.Rounded.Save,
                    accent = TempleGold,
                    onClick = { showSaveImportChoice = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_save_shortcut_button")
                )
                ExpeditionActionTile(
                    title = "Uji Gamepad",
                    subtitle = "Layar & Controller",
                    icon = Icons.Rounded.Gamepad,
                    accent = JungleEmerald,
                    onClick = onPreviewPad,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_emulation_button")
                )
            }
        }

        item {
            EngineStatusBanner(status = uiState.engineStatus)
        }

        if (uiState.importProgress != null) {
            item {
                TemplePanel(borderColor = TempleGoldBorder, accentBarColor = TempleGold) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.importLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.importProgress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGoldBright
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (uiState.importProgress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(TemplePillShape),
                        color = TempleGold,
                        trackColor = TempleOutline.copy(alpha = 0.5f)
                    )
                }
            }
        }

        if (uiState.games.size >= 2) {
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari file Indiana Jones...", color = ParchmentMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TempleGold) },
                    singleLine = true,
                    shape = TempleCardShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TempleGold,
                        unfocusedBorderColor = TempleOutline,
                        focusedContainerColor = TempleSurface.copy(alpha = 0.92f),
                        unfocusedContainerColor = TempleSurface.copy(alpha = 0.80f),
                        focusedTextColor = ParchmentPrimary,
                        unfocusedTextColor = ParchmentPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_games_input")
                )
            }
        }

        if (filteredGames.isEmpty()) {
            item {
                TemplePanel(borderColor = TempleGoldBorder, accentBarColor = TempleGold) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_game_cover),
                            contentDescription = stringResource(R.string.cd_game_cover),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 76.dp, height = 104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, TempleGold.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = TempleGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.empty_games_title).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TempleGoldBright
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = stringResource(R.string.empty_games_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(label = "ULUS-10365", color = TempleGold)
                                    StatusPill(label = "ULES-01086", color = TempleGoldBright)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(label = "ULUS-10487", color = JungleEmerald)
                                    StatusPill(label = "ULES-01370", color = JungleEmerald)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredGames, key = { it.path }) { game ->
                ExpeditionGameCard(
                    game = game,
                    onPlay = { onPlay(game) },
                    onDeleteRequest = { gameToDelete = game },
                    onMigrate = { onMigrateGame(game) }
                )
            }
        }

        item {
            TemplePanel(
                borderColor = JungleEmerald.copy(alpha = 0.34f),
                backgroundColor = TempleObsidian.copy(alpha = 0.78f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = JungleEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Audio Nol Delay • 30 FPS Asli • Lock 1.00×",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentSecondary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(label = "30 FPS", color = JungleEmerald)
                }
            }
        }
    }

    gameToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { gameToDelete = null },
            containerColor = TempleSurfaceElevated,
            shape = TempleShape,
            title = { Text("Hapus File Game?", color = TempleGoldBright, style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "File '${target.name}' dan save state terkait akan dihapus dari penyimpanan aplikasi.",
                    color = ParchmentSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target)
                        gameToDelete = null
                    },
                    shape = TempleBadgeShape,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError, contentColor = TempleObsidian)
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { gameToDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = ParchmentSecondary)
                }
            }
        )
    }

    if (showSaveImportChoice) {
        AlertDialog(
            onDismissRequest = { showSaveImportChoice = false },
            containerColor = TempleSurfaceElevated,
            shape = TempleShape,
            title = { Text("Tambah Save Data Indiana Jones", color = TempleGoldBright, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Mendukung file save LEGO Indiana Jones 1 & 2 PSP (.zip / folder ULUS10365, ULES01086, ULUS10487, ULES01370) maupun save state (.state / .ppst).",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentSecondary
                    )
                    Button(
                        onClick = {
                            showSaveImportChoice = false
                            onImportSaveFile()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = TempleOnAccent),
                        shape = TempleCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_save_zip_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih File Save (.zip / .state)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showSaveImportChoice = false
                            onImportSaveFolder()
                        },
                        border = BorderStroke(1.dp, TempleGoldBorder),
                        shape = TempleCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_save_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = TempleGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih Folder Save (SAVEDATA)", color = TempleGoldBright, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSaveImportChoice = false }) {
                    Text(stringResource(R.string.action_cancel), color = ParchmentSecondary)
                }
            }
        )
    }
}

@Composable
private fun ExpeditionHeroCard(
    primaryGame: ImportedGame?,
    onPlay: (ImportedGame) -> Unit,
    onAddGame: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = TempleShape,
        color = TempleObsidian,
        border = BorderStroke(1.5.dp, TempleGold.copy(alpha = 0.65f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            // Wide attached artwork fills the hero card
            Image(
                painter = painterResource(R.drawable.img_bg_launcher),
                contentDescription = stringResource(R.string.cd_game_cover),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.40f to TempleObsidian.copy(alpha = 0.22f),
                                0.72f to TempleObsidian.copy(alpha = 0.80f),
                                1.0f to TempleObsidian.copy(alpha = 0.96f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(label = "LOCKED • IJ1 & IJ2", color = TempleGoldBright)
                StatusPill(label = "30 FPS • 1.00×", color = JungleEmerald)
            }

            // Bottom overlay: overlapping cover thumbnail + title + primary CTA
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_game_cover),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 48.dp, height = 64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.5.dp, TempleGoldBright, RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (primaryGame != null) primaryGame.displayTitle.uppercase()
                            else "LEGO INDIANA JONES",
                            style = MaterialTheme.typography.titleSmall,
                            color = ParchmentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (primaryGame != null && primaryGame.discId.isNotBlank()) {
                                "${primaryGame.edition} • ${primaryGame.discId}"
                            } else {
                                "The Original Adventures & 2 • PSP"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TempleGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (primaryGame != null) {
                        Button(
                            onClick = { onPlay(primaryGame) },
                            shape = TemplePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JungleEmerald,
                                contentColor = TempleOnAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("MULAI PETUALANGAN", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onAddGame,
                            shape = TemplePillShape,
                            border = BorderStroke(1.dp, TempleGold.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_game_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah File", tint = TempleGoldBright)
                        }
                    } else {
                        Button(
                            onClick = onAddGame,
                            shape = TemplePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TempleGold,
                                contentColor = TempleOnAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_game_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_add_game),
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpeditionActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(60.dp),
        shape = TempleCardShape,
        color = TempleSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = ParchmentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExpeditionGameCard(
    game: ImportedGame,
    onPlay: () -> Unit,
    onDeleteRequest: () -> Unit,
    onMigrate: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    TemplePanel(
        borderColor = JungleEmerald.copy(alpha = 0.50f),
        accentBarColor = JungleEmerald,
        modifier = Modifier.testTag("game_item_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.img_game_cover),
                contentDescription = stringResource(R.string.cd_game_cover),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 58.dp, height = 78.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, TempleGoldBorder, RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (game.edition.isNotBlank()) {
                    Text(
                        text = game.edition,
                        style = MaterialTheme.typography.labelSmall,
                        color = TempleGoldBright,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    StatusPill(label = game.extension, color = TempleGold)
                    StatusPill(label = "${game.sizeMb} MB", color = StatusInfo)
                    if (game.discId.isNotBlank()) {
                        StatusPill(label = game.discId, color = JungleEmerald)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (game.hasSaveState) {
                        StatusPill(label = "STATE", color = StatusSuccess)
                    }
                    if (game.isSlowStorage) {
                        StatusPill(label = "SLOW", color = StatusWarning)
                    }
                }
                if (game.lastPlayedMs > 0L) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Terakhir: ${dateFormat.format(Date(game.lastPlayedMs))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted
                    )
                }
                if (game.isSlowStorage) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onMigrate,
                        shape = TemplePillShape,
                        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("migrate_game_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Percepat Baca File",
                            color = StatusWarning,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Button(
                    onClick = onPlay,
                    shape = TemplePillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = JungleEmerald, contentColor = TempleOnAccent),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("play_game_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(stringResource(R.string.action_play), fontWeight = FontWeight.ExtraBold)
                }
                IconButton(
                    onClick = onDeleteRequest,
                    modifier = Modifier.testTag("delete_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = StatusError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphicsTab(
    settings: GraphicsSettings,
    deviceProfile: DeviceHardwareProfile,
    savedataList: List<SavedataEntry>,
    savesUsageKb: Long,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onSave: (GraphicsSettings) -> Unit,
    onApplyPreset: (String) -> Unit,
    onAutoOptimize: () -> Unit,
    onImportSaveFile: () -> Unit,
    onImportSaveFolder: () -> Unit,
    onDeleteSavedata: (SavedataEntry) -> Unit,
    onClearSaveStates: () -> Unit
) {
    var saveToDelete by remember { mutableStateOf<SavedataEntry?>(null) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = TempleGoldContainer,
        selectedLabelColor = TempleGoldBright,
        containerColor = TempleSurfaceElevated,
        labelColor = ParchmentSecondary
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TemplePanel(borderColor = TempleGoldBorder, accentBarColor = TempleGold) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ANALISIS PERANGKAT",
                        style = MaterialTheme.typography.titleSmall,
                        color = TempleGoldBright
                    )
                    StatusPill(
                        label = deviceProfile.tier.badge,
                        color = when (deviceProfile.tier) {
                            DeviceTier.LOW -> StatusInfo
                            DeviceTier.BALANCED -> TempleGold
                            DeviceTier.HIGH -> JungleEmerald
                        }
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "${deviceProfile.tier.label} • %.1f GB RAM • %d Core • %s • %s • GLES %s".format(
                        deviceProfile.totalRamGb,
                        deviceProfile.cpuCores,
                        if (deviceProfile.is64Bit) "64-bit" else "32-bit",
                        deviceProfile.gpuName,
                        deviceProfile.glesVersion
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = deviceProfile.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentSecondary
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onAutoOptimize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auto_optimize_button"),
                    shape = TemplePillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TempleGold,
                        contentColor = TempleOnAccent
                    )
                ) {
                    Text("Auto-Optimalkan Sesuai HP Ini", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        item {
            SettingSectionCard(
                title = "Preset Performa",
                subtitle = "Hemat (HP ringan) • Optimal (stabil & low-delay) • Tajam (2x HD / flagship)."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetButton(
                        title = "Hemat",
                        sub = "1x Skip FX",
                        icon = Icons.Rounded.BatteryChargingFull,
                        active = settings.resolution == "480x272" && settings.renderingMode == "Skip buffer effects",
                        onClick = { onApplyPreset("battery") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_battery")
                    )
                    PresetButton(
                        title = "Optimal",
                        sub = "1x Lancar",
                        icon = Icons.Rounded.Speed,
                        active = settings.resolution == "480x272" && settings.renderingMode != "Skip buffer effects",
                        onClick = { onApplyPreset("balanced") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_balanced")
                    )
                    PresetButton(
                        title = "Tajam",
                        sub = "2x HD",
                        icon = Icons.Rounded.Hd,
                        active = settings.resolution == "960x544" || settings.resolution == "1440x816",
                        onClick = { onApplyPreset("sharp") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_sharp")
                    )
                }
            }
        }

        item {
            SettingSectionCard(
                title = "FPS Sistem Game (30 FPS Asli PSP)",
                subtitle = "LEGO Indiana Jones 1 & 2 PSP berjalan native di 30 FPS (29.970 Hz). Mode ini mengunci clock game berbasis audio agar pergerakan normal 1.00× (tidak terasa 2×) dan suara bebas gremesek.",
                accentColor = JungleEmerald
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        30 to "30 FPS Asli (Rekomendasi)",
                        0 to "Auto Audio-Clock 1.00×"
                    ).forEach { (fps, label) ->
                        FilterChip(
                            selected = settings.targetFps == fps,
                            onClick = { onSave(settings.copy(targetFps = fps)) },
                            label = { Text(label) },
                            shape = TemplePillShape,
                            colors = chipColors,
                            modifier = Modifier.testTag("fps_mode_chip_$fps")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(label = "NATIVE 29.97 FPS", color = JungleEmerald)
                    StatusPill(label = "ANTI-2× SPEED", color = TempleGold)
                    StatusPill(label = "ANTI-GREMESEK", color = StatusInfo)
                }
            }
        }

        item {
            SettingSectionCard(
                title = "Audio & Sinkronisasi (Nol Delay)",
                subtitle = "Default memakai mode Nol Delay (AAudio Exclusive 2× burst + limiter halus). Naikkan ke Seimbang/Anti-Gremesek bila memakai headset Bluetooth.",
                accentColor = TempleGold
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        GraphicsSettings.AUDIO_MODE_ULTRA_LOW to "Nol Delay (Default)",
                        GraphicsSettings.AUDIO_MODE_BALANCED to "Seimbang",
                        GraphicsSettings.AUDIO_MODE_SAFE to "Anti-Gremesek"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.audioMode == mode,
                            onClick = { onSave(settings.copy(audioMode = mode)) },
                            label = { Text(label) },
                            shape = TemplePillShape,
                            colors = chipColors,
                            modifier = Modifier.testTag("audio_mode_chip_$mode")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SettingSwitchRow(
                    title = "Bisukan Suara (Mute)",
                    subtitle = if (settings.audioMuted) "Audio sedang dibisukan tanpa memutus clock 1.00×" else "Audio aktif normal",
                    checked = settings.audioMuted,
                    onCheckedChange = { onSave(settings.copy(audioMuted = it)) }
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Volume Master",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentSecondary
                    )
                    Text(
                        text = if (settings.audioMuted) "0%" else "${(settings.audioVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TempleGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = settings.audioVolume,
                    onValueChange = { onSave(settings.copy(audioVolume = it)) },
                    valueRange = 0.0f..1.5f,
                    enabled = !settings.audioMuted,
                    colors = SliderDefaults.colors(
                        thumbColor = TempleGold,
                        activeTrackColor = TempleGold,
                        inactiveTrackColor = TempleOutline
                    ),
                    modifier = Modifier.testTag("audio_volume_slider")
                )
            }
        }

        item {
            SettingSectionCard(
                title = "Resolusi Render Internal",
                subtitle = "1x PSP paling stabil & dingin di ${deviceProfile.gpuName}; pilih 2x HD jika FPS sudah aman."
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("480x272" to "1x (PSP)", "960x544" to "2x HD", "1440x816" to "3x FHD").forEach { (res, label) ->
                        FilterChip(
                            selected = settings.resolution == res,
                            onClick = { onSave(settings.copy(resolution = res)) },
                            label = { Text(label) },
                            shape = TemplePillShape,
                            colors = chipColors
                        )
                    }
                }
            }
        }

        item {
            SettingSectionCard(title = "Rasio Layar") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "16:9 PSP", 1 to "4:3 Klasik", 2 to "Penuh").forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.aspectMode == mode,
                            onClick = { onSave(settings.copy(aspectMode = mode)) },
                            label = { Text(label) },
                            shape = TemplePillShape,
                            colors = chipColors
                        )
                    }
                }
            }
        }

        item {
            SettingSectionCard(title = "Frameskip") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("0" to "Off", "1" to "1 Frame", "2" to "2 Frame", "auto" to "Auto").forEach { (fs, label) ->
                        FilterChip(
                            selected = settings.frameskip == fs,
                            onClick = { onSave(settings.copy(frameskip = fs)) },
                            label = { Text(label) },
                            shape = TemplePillShape,
                            colors = chipColors
                        )
                    }
                }
            }
        }

        item {
            SettingSectionCard(title = "Mode Rendering") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Buffered rendering" to "Buffered (Akurat)", "Skip buffer effects" to "Skip Effects (Cepat)").forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.renderingMode == mode,
                            onClick = { onSave(settings.copy(renderingMode = mode)) },
                            label = { Text(label) },
                            shape = TemplePillShape,
                            colors = chipColors
                        )
                    }
                }
            }
        }

        item {
            SettingSectionCard(title = "Optimasi Hardware & Tampilan") {
                SettingSwitchRow(
                    title = "Filter Tekstur Bilinear",
                    subtitle = "Haluskan tampilan tekstur saat di-upscale ke 2x/3x.",
                    checked = settings.linearFilter,
                    onCheckedChange = { onSave(settings.copy(linearFilter = it)) }
                )
                SettingSwitchRow(
                    title = "Hardware Transform",
                    subtitle = "Pindahkan kalkulasi geometri 3D ke GPU ${deviceProfile.gpuName}.",
                    checked = settings.hardwareTransform,
                    onCheckedChange = { onSave(settings.copy(hardwareTransform = it)) }
                )
                SettingSwitchRow(
                    title = "Vertex Cache",
                    subtitle = "Mengurangi beban draw-call saat banyak objek LEGO pecah.",
                    checked = settings.vertexCache,
                    onCheckedChange = { onSave(settings.copy(vertexCache = it)) }
                )
                SettingSwitchRow(
                    title = "Fast Memory (JIT)",
                    subtitle = "Akses memori lebih cepat untuk CPU ARM64.",
                    checked = settings.fastMemory,
                    onCheckedChange = { onSave(settings.copy(fastMemory = it)) }
                )
                SettingSwitchRow(
                    title = "Matikan Efek Berat (Boost FPS)",
                    subtitle = "Lewati efek framebuffer lambat yang bikin delay & drop.",
                    checked = settings.disableSlowEffects,
                    onCheckedChange = { onSave(settings.copy(disableSlowEffects = it)) }
                )
                SettingSwitchRow(
                    title = "Lazy Texture Caching",
                    subtitle = "Hemat bandwidth GPU saat memuat tekstur berulang.",
                    checked = settings.lazyTextureCaching,
                    onCheckedChange = { onSave(settings.copy(lazyTextureCaching = it)) }
                )
                SettingSwitchRow(
                    title = "Software Skinning (LEGO)",
                    subtitle = "Optimasi khusus animasi karakter LEGO agar lebih ringan.",
                    checked = settings.softwareSkinning,
                    onCheckedChange = { onSave(settings.copy(softwareSkinning = it)) }
                )
                SettingSwitchRow(
                    title = "Cache ISO di RAM (RAM ≥ 5 GB)",
                    subtitle = "Kurangi lag loading & audio putus saat baca file game.",
                    checked = settings.cacheIsoInRam,
                    onCheckedChange = { onSave(settings.copy(cacheIsoInRam = it)) }
                )
            }
        }

        item {
            SettingSectionCard(
                title = "Save Data LEGO Indiana Jones (PSP)",
                subtitle = "Total terpakai: $savesUsageKb KB • IJ1 (ULUS10365/ULES01086) & IJ2 (ULUS10487/ULES01370)"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onImportSaveFile,
                        colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = TempleOnAccent),
                        shape = TemplePillShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_save_file_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import .zip", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onImportSaveFolder,
                        border = BorderStroke(1.dp, TempleGoldBorder),
                        shape = TemplePillShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_save_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = TempleGoldBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Folder", color = TempleGoldBright, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (savedataList.isEmpty()) {
                    Text(
                        text = "Belum ada save data terpasang. Save otomatis dari dalam game juga akan muncul di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedataList.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TempleSurfaceElevated)
                                    .border(1.dp, TempleOutline, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.folderName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchmentPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(label = entry.regionLabel, color = TempleGold)
                                        Text(
                                            text = "${entry.fileCount} file • ${entry.sizeKb} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ParchmentMuted
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { saveToDelete = entry },
                                    modifier = Modifier.testTag("delete_savedata_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = StatusError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearSaveStates,
                    shape = TemplePillShape,
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("clear_states_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bersihkan Semua Save State", color = StatusError)
                }
            }
        }
    }

    saveToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { saveToDelete = null },
            containerColor = TempleSurfaceElevated,
            shape = TempleShape,
            title = { Text("Hapus Save Data?", color = TempleGoldBright, style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "Folder save '${target.folderName}' (${target.sizeKb} KB) akan dihapus permanen.",
                    color = ParchmentSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSavedata(target)
                        saveToDelete = null
                    },
                    shape = TempleBadgeShape,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError, contentColor = TempleObsidian)
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { saveToDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = ParchmentSecondary)
                }
            }
        )
    }
}

@Composable
private fun PresetButton(
    title: String,
    sub: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = TempleCardShape,
        color = if (active) TempleGoldContainer else TempleSurfaceElevated,
        border = BorderStroke(1.dp, if (active) TempleGold else TempleOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) TempleGoldBright else ParchmentSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) TempleGoldBright else ParchmentPrimary
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentMuted
            )
        }
    }
}

package com.example.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DriverEntry
import com.example.data.GamepadDeviceInfo
import com.example.data.GamepadLiveState
import com.example.data.GraphicsSettings
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentPrimary
import com.example.ui.theme.ParchmentSecondary
import com.example.ui.theme.StatusError
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBorder
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TempleGoldContainer
import com.example.ui.theme.TempleObsidian
import com.example.ui.theme.TempleOnAccent
import com.example.ui.theme.TempleOutline
import com.example.ui.theme.TempleSurface
import com.example.ui.theme.TempleSurfaceElevated

@Composable
fun DriversTab(
    uiState: LauncherUiState,
    activeDriver: String,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onImportDriver: () -> Unit,
    onSelectDriver: (String) -> Unit,
    onDeleteDriver: (DriverEntry) -> Unit
) {
    var driverToDelete by remember { mutableStateOf<DriverEntry?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GpuCompatibilityCard(
                gpuName = uiState.engineStatus.gpuName,
                gpuVendor = uiState.engineStatus.gpuVendor,
                isAdreno = uiState.engineStatus.isAdreno,
                glesVersion = uiState.engineStatus.glesVersion
            )
        }

        item {
            SettingSectionCard(title = "Telemetri Hardware Perangkat") {
                SpecRow("Model", "${Build.MANUFACTURER} ${Build.MODEL}", ParchmentPrimary)
                SpecRow("GPU Asli", uiState.engineStatus.gpuName, TempleGoldBright)
                if (uiState.engineStatus.gpuVendor.isNotBlank()) {
                    SpecRow("Vendor GPU", uiState.engineStatus.gpuVendor, ParchmentPrimary)
                }
                SpecRow("Chipset / Board", "${Build.HARDWARE} / ${Build.BOARD}", ParchmentPrimary)
                SpecRow("ABI", uiState.engineStatus.supportedAbis, TempleGold)
                SpecRow("OpenGL ES", uiState.engineStatus.glesVersion, JungleEmerald)
            }
        }

        item {
            Button(
                onClick = onImportDriver,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("import_driver_button"),
                shape = TemplePillShape,
                colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = TempleOnAccent)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_import_driver), fontWeight = FontWeight.ExtraBold)
            }
        }

        items(uiState.drivers, key = { it.name }) { driver ->
            val selected = if (driver.isBuiltIn) {
                GraphicsSettings.isBuiltInDriverName(activeDriver)
            } else {
                driver.name == activeDriver
            }
            val builtInDesc = buildString {
                append("Driver bawaan sistem")
                if (uiState.engineStatus.gpuVendor.isNotBlank()) {
                    append(" (${uiState.engineStatus.gpuVendor})")
                }
                append(" — stabil untuk OpenGL ES ${uiState.engineStatus.glesVersion}")
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDriver(driver.name) },
                shape = TempleCardShape,
                color = if (selected) TempleGoldContainer.copy(alpha = 0.90f) else TempleSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, if (selected) TempleGold else TempleOutline)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectDriver(driver.name) },
                        colors = RadioButtonDefaults.colors(selectedColor = TempleGold, unselectedColor = ParchmentMuted)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = driver.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (driver.isBuiltIn) builtInDesc
                            else "Custom driver • ${driver.sizeBytes / 1024L} KB",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentMuted
                        )
                    }
                    if (!driver.isBuiltIn) {
                        IconButton(onClick = { driverToDelete = driver }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = StatusError,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = TempleGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    driverToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { driverToDelete = null },
            containerColor = TempleSurfaceElevated,
            shape = TempleShape,
            title = { Text("Hapus Driver?", color = TempleGoldBright, style = MaterialTheme.typography.titleMedium) },
            text = { Text("Hapus file driver '${target.name}'?", color = ParchmentSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDriver(target)
                        driverToDelete = null
                    },
                    shape = TempleBadgeShape,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError, contentColor = TempleObsidian)
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { driverToDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = ParchmentSecondary)
                }
            }
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ParchmentMuted)
        Text(value, style = MaterialTheme.typography.labelSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GamepadTab(
    connectedPads: List<GamepadDeviceInfo>,
    liveState: GamepadLiveState,
    settings: GraphicsSettings,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onSave: (GraphicsSettings) -> Unit,
    onResetPad: () -> Unit,
    onPreviewPad: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingSectionCard(
                title = "Status Gamepad Bluetooth / USB",
                accentColor = if (connectedPads.isEmpty()) TempleGold else JungleEmerald
            ) {
                if (connectedPads.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Gamepad,
                            contentDescription = null,
                            tint = ParchmentMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Belum ada gamepad terhubung. Pasangkan controller Bluetooth (Xbox / PS4 / PS5 / Ipega / DualSense) atau USB OTG — otomatis terbaca tanpa izin tambahan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        connectedPads.forEach { pad ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(JungleEmerald.copy(alpha = 0.12f))
                                    .border(1.dp, JungleEmerald.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(label = "TERHUBUNG", color = JungleEmerald)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = pad.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ParchmentPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "VID:%04X PID:%04X".format(pad.vendorId, pad.productId),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LiveGamepadTesterCard(liveState = liveState)
        }

        item {
            SettingSectionCard(title = "Pengaturan Gamepad Virtual di Layar") {
                SettingSwitchRow(
                    title = "Tampilkan Virtual Gamepad",
                    subtitle = if (settings.showVirtualPad) "Aktif saat bermain" else "Disembunyikan (mode controller fisik)",
                    checked = settings.showVirtualPad,
                    onCheckedChange = { onSave(settings.copy(showVirtualPad = it)) }
                )
                SettingSwitchRow(
                    title = "Getaran Sentuh (Haptic)",
                    subtitle = "Getaran halus responsif saat tombol disentuh.",
                    checked = settings.hapticFeedback,
                    onCheckedChange = { onSave(settings.copy(hapticFeedback = it)) }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Transparansi Tombol: ${(settings.padOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentSecondary
                )
                Slider(
                    value = settings.padOpacity,
                    onValueChange = { onSave(settings.copy(padOpacity = it)) },
                    valueRange = 0.25f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = TempleGold,
                        activeTrackColor = TempleGold,
                        inactiveTrackColor = TempleOutline
                    )
                )
                Text(
                    text = "Ukuran Tombol: ${(settings.padScale * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentSecondary
                )
                Slider(
                    value = settings.padScale,
                    onValueChange = { onSave(settings.copy(padScale = it)) },
                    valueRange = 0.75f..1.25f,
                    colors = SliderDefaults.colors(
                        thumbColor = JungleEmerald,
                        activeTrackColor = JungleEmerald,
                        inactiveTrackColor = TempleOutline
                    )
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPreviewPad,
                        shape = TemplePillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = JungleEmerald, contentColor = TempleOnAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("gamepad_preview_launch_button")
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Uji Di Layar", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onResetPad,
                        shape = TemplePillShape,
                        border = BorderStroke(1.dp, TempleGoldBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gamepad_reset_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", tint = TempleGoldBright)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = TempleGoldBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            SettingSectionCard(title = "Mapping Tombol LEGO Indiana Jones") {
                val mappings = listOf(
                    "Analog Kiri / D-Pad" to "Gerak Karakter",
                    "A / Cross (✕)" to "Lompat / Double Jump",
                    "B / Circle (○)" to "Bangun / Gunakan Item",
                    "X / Square (□)" to "Serang / Cambuk",
                    "Y / Triangle (△)" to "Ganti Karakter",
                    "L1 / R1" to "Tukar Karakter Kiri / Kanan",
                    "L2 / R2" to "Trigger L2 / R2",
                    "Select / Start" to "Peta Kamp / Pause",
                    "Home / Mode" to "Menu Emulator"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    mappings.forEach { (hw, psp) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(hw, style = MaterialTheme.typography.labelSmall, color = TempleGoldBright)
                            Text(psp, style = MaterialTheme.typography.bodySmall, color = ParchmentSecondary)
                        }
                    }
                }
            }
        }
    }
}

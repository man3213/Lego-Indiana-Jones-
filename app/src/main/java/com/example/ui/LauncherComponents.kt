package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EngineStatus
import com.example.data.GamepadLiveState
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentPrimary
import com.example.ui.theme.ParchmentSecondary
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBorder
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TempleObsidian
import com.example.ui.theme.TempleOnAccent
import com.example.ui.theme.TempleOutline
import com.example.ui.theme.TempleSurface
import com.example.ui.theme.TempleSurfaceElevated

/** Signature warm rounded expedition shapes for Golden Temple UI. */
val TempleShape = RoundedCornerShape(18.dp)
val TempleCardShape = RoundedCornerShape(16.dp)
val TempleBadgeShape = RoundedCornerShape(8.dp)
val TemplePillShape = RoundedCornerShape(50)

@Composable
fun TemplePanel(
    modifier: Modifier = Modifier,
    borderColor: Color = TempleGoldBorder.copy(alpha = 0.45f),
    backgroundColor: Color = TempleSurface.copy(alpha = 0.90f),
    accentBarColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = TempleCardShape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (accentBarColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    accentBarColor.copy(alpha = 0.85f),
                                    accentBarColor.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(TemplePillShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.52f), TemplePillShape)
            .padding(horizontal = 9.dp, vertical = 3.5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SettingSectionCard(
    title: String,
    subtitle: String? = null,
    accentColor: Color = TempleGold,
    content: @Composable ColumnScope.() -> Unit
) {
    TemplePanel(
        borderColor = accentColor.copy(alpha = 0.34f),
        accentBarColor = accentColor
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = accentColor
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentMuted
            )
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = ParchmentPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentMuted
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TempleOnAccent,
                checkedTrackColor = JungleEmerald,
                uncheckedThumbColor = ParchmentMuted,
                uncheckedTrackColor = TempleObsidian,
                uncheckedBorderColor = TempleOutline
            )
        )
    }
}

@Composable
fun EngineStatusBanner(status: EngineStatus) {
    val isReady = status.isPlayable
    val accent = if (isReady) JungleEmerald else StatusWarning
    TemplePanel(
        borderColor = accent.copy(alpha = 0.42f),
        backgroundColor = if (isReady) TempleSurface.copy(alpha = 0.90f) else TempleSurfaceElevated.copy(alpha = 0.92f),
        accentBarColor = accent
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isReady) "CORE PPSSPP ARM64 AKTIF" else "MODE PREVIEW KAMP — SIAP BUILD GITHUB",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (isReady) {
                        "Engine PPSSPP (%.1f MB) siap • %s • GLES %s • 1.00× Lock".format(
                            status.coreSizeMb,
                            status.gpuName,
                            status.glesVersion
                        )
                    } else {
                        "UI, kunci file Indiana Jones 1 & 2, grafik, driver & gamepad aktif. Push repo ke GitHub agar Actions otomatis merakit core ARM64 & audio low-delay ke APK."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = if (status.bridgeLoaded) "Bridge OK" else "Bridge CI",
                        color = if (status.bridgeLoaded) StatusSuccess else StatusWarning
                    )
                    StatusPill(
                        label = if (status.corePresent) "Core OK" else "Core CI",
                        color = if (status.corePresent) StatusSuccess else StatusInfo
                    )
                    StatusPill(
                        label = if (status.assetsReady) "Assets OK" else "Assets CI",
                        color = if (status.assetsReady) StatusSuccess else StatusInfo
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveGamepadTesterCard(liveState: GamepadLiveState) {
    TemplePanel(
        borderColor = TempleGoldBorder,
        accentBarColor = TempleGold
    ) {
        Text(
            text = "KOMPAS & TESTER GAMEPAD LIVE",
            style = MaterialTheme.typography.titleSmall,
            color = TempleGoldBright
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Tekan tombol, gerakkan analog, atau tarik trigger L2/R2 pada controller Bluetooth / USB untuk menguji respons secara langsung.",
            style = MaterialTheme.typography.bodySmall,
            color = ParchmentMuted
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Golden Expedition Compass Analog Visualizer
            Box(
                modifier = Modifier.size(94.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(94.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f - 4f
                    drawCircle(color = TempleObsidian, radius = r, center = c)
                    drawCircle(color = TempleGold.copy(alpha = 0.55f), radius = r, center = c, style = Stroke(width = 2.5f))
                    drawCircle(color = TempleOutline.copy(alpha = 0.85f), radius = r * 0.56f, center = c, style = Stroke(width = 1.5f))
                    drawLine(
                        color = TempleGold.copy(alpha = 0.30f),
                        start = Offset(c.x - r, c.y),
                        end = Offset(c.x + r, c.y),
                        strokeWidth = 1.5f
                    )
                    drawLine(
                        color = TempleGold.copy(alpha = 0.30f),
                        start = Offset(c.x, c.y - r),
                        end = Offset(c.x, c.y + r),
                        strokeWidth = 1.5f
                    )
                    val dot = Offset(
                        c.x + liveState.analogX.coerceIn(-1f, 1f) * (r - 12f),
                        c.y + liveState.analogY.coerceIn(-1f, 1f) * (r - 12f)
                    )
                    drawCircle(color = JungleEmerald.copy(alpha = 0.32f), radius = 15f, center = dot)
                    drawCircle(color = JungleEmerald, radius = 8.5f, center = dot)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "ANALOG  X=%+.2f  Y=%+.2f".format(liveState.analogX, liveState.analogY),
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentPrimary
                )
                Text(
                    text = "D-PAD   X=%+.1f  Y=%+.1f".format(liveState.hatX, liveState.hatY),
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("L2 ${(liveState.lTrigger * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        LinearProgressIndicator(
                            progress = { liveState.lTrigger.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(TemplePillShape),
                            color = TempleGold,
                            trackColor = TempleOutline.copy(alpha = 0.45f)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("R2 ${(liveState.rTrigger * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        LinearProgressIndicator(
                            progress = { liveState.rTrigger.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(TemplePillShape),
                            color = JungleEmerald,
                            trackColor = TempleOutline.copy(alpha = 0.45f)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                if (liveState.pressedButtons.isEmpty()) {
                    Text(
                        text = "Menunggu input tombol...",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        liveState.pressedButtons.forEach { btn ->
                            Box(
                                modifier = Modifier
                                    .clip(TempleBadgeShape)
                                    .background(TempleGold)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = btn,
                                    color = TempleOnAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GpuCompatibilityCard(
    gpuName: String,
    gpuVendor: String,
    isAdreno: Boolean,
    glesVersion: String
) {
    val accent = if (isAdreno) JungleEmerald else StatusWarning
    val vendorPart = if (gpuVendor.isNotBlank()) " ($gpuVendor)" else ""
    val message = if (isAdreno) {
        "GPU terdeteksi: $gpuName$vendorPart. Perangkat Snapdragon Adreno mendukung driver custom Turnip (.zip/.adpkg), atau tetap gunakan 'System $gpuName (Default)' untuk kestabilan OpenGL ES $glesVersion."
    } else {
        "GPU terdeteksi: $gpuName$vendorPart. Gunakan 'System $gpuName (Default)' agar OpenGL ES $glesVersion stabil dan anti-delay. Driver custom Turnip hanya untuk Snapdragon Adreno."
    }
    TemplePanel(
        borderColor = accent.copy(alpha = 0.48f),
        backgroundColor = TempleSurfaceElevated.copy(alpha = 0.92f),
        accentBarColor = accent
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = if (isAdreno) Icons.Rounded.Info else Icons.Rounded.Warning,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentSecondary
            )
        }
    }
}

package com.example

import android.hardware.display.DisplayManager
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.view.Display
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.AudioOutputRoute
import com.example.data.AudioRouteMonitor
import com.example.data.DeviceHardwareProfile
import com.example.data.DeviceProfileDetector
import com.example.data.GraphicsSettings
import com.example.data.LauncherRepository
import com.example.data.LegoIndianaJonesCheck
import com.example.data.SaveDataManager
import com.example.data.SaveSlotInfo
import com.example.nativebridge.LibretroNative
import com.example.ui.InGameMenuDialog
import com.example.ui.StatusPill
import com.example.ui.TemplePillShape
import com.example.ui.TempleShape
import com.example.ui.VirtualPadOverlay
import com.example.ui.theme.IndianaJonesPspTheme
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.ParchmentSecondary
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBorder
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TempleObsidian
import java.io.File
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.roundToInt

class EmulationActivity : ComponentActivity() {

    companion object {
        const val EXTRA_GAME_PATH = "game_path"
        const val EXTRA_GAME_NAME = "game_name"
        const val EXTRA_GAME_TITLE = "game_title"
        const val EXTRA_RESOLUTION = "resolution"
        const val EXTRA_FRAMESKIP = "frameskip"
        const val EXTRA_TARGET_FPS = "target_fps"
        const val EXTRA_ASPECT_MODE = "aspect_mode"
        const val EXTRA_RENDERING_MODE = "rendering_mode"
        const val EXTRA_LINEAR_FILTER = "linear_filter"
        const val EXTRA_HW_TRANSFORM = "hw_transform"
        const val EXTRA_VERTEX_CACHE = "vertex_cache"
        const val EXTRA_FAST_MEMORY = "fast_memory"
        const val EXTRA_DISABLE_SLOW_EFFECTS = "disable_slow_effects"
        const val EXTRA_LAZY_TEX_CACHE = "lazy_tex_cache"
        const val EXTRA_SW_SKINNING = "sw_skinning"
        const val EXTRA_CACHE_ISO = "cache_iso"
        const val EXTRA_DEVICE_TIER = "device_tier"
        const val EXTRA_SHOW_FPS = "show_fps"
        const val EXTRA_VIRTUAL_PAD = "virtual_pad"
        const val EXTRA_PAD_OPACITY = "pad_opacity"
        const val EXTRA_PAD_SCALE = "pad_scale"
        const val EXTRA_HAPTIC = "haptic_feedback"
        const val EXTRA_AUDIO_MODE = "audio_mode"
        const val EXTRA_AUDIO_VOLUME = "audio_volume"
        const val EXTRA_AUDIO_MUTED = "audio_muted"
        const val EXTRA_PREVIEW_MODE = "preview_mode"
    }

    private var glView: GLSurfaceView? = null
    @Volatile private var engineRunning = false
    private lateinit var repo: LauncherRepository
    private var audioRouteMonitor: AudioRouteMonitor? = null
    @Volatile private var latestAudioRoute: AudioOutputRoute = AudioOutputRoute.SPEAKER
    private var activeGameName: String = "game.iso"
    private var activeTargetFps: Int = GraphicsSettings.NATIVE_SYSTEM_FPS
    @Volatile private var coreReadyForSaves = false
    @Volatile private var framesRendered = 0
    @Volatile private var pendingAutoLoadDone = false
    @Volatile private var savedThisPause = false
    private var onMenuToggleRequested: (() -> Unit)? = null
    private var onInputPreviewUpdate: ((String) -> Unit)? = null
    private var onAudioRouteUiUpdate: ((AudioOutputRoute) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()
        lockDisplayTo60Hz()

        val previewMode = intent.getBooleanExtra(EXTRA_PREVIEW_MODE, false)
        val gamePath = intent.getStringExtra(EXTRA_GAME_PATH) ?: ""
        val gameName = intent.getStringExtra(EXTRA_GAME_NAME) ?: "game.iso"
        val gameTitle = intent.getStringExtra(EXTRA_GAME_TITLE) ?: "PSP Game"
        val resolution = intent.getStringExtra(EXTRA_RESOLUTION) ?: "480x272"
        val frameskip = intent.getStringExtra(EXTRA_FRAMESKIP) ?: "0"
        val targetFps = intent.getIntExtra(EXTRA_TARGET_FPS, GraphicsSettings.NATIVE_SYSTEM_FPS)
            .let { if (it == 0 || it == 30) it else GraphicsSettings.NATIVE_SYSTEM_FPS }
        activeTargetFps = targetFps
        val aspectMode = intent.getIntExtra(EXTRA_ASPECT_MODE, 0)
        val renderingMode = intent.getStringExtra(EXTRA_RENDERING_MODE) ?: "Buffered rendering"
        val linearFilter = intent.getBooleanExtra(EXTRA_LINEAR_FILTER, true)
        val hwTransform = intent.getBooleanExtra(EXTRA_HW_TRANSFORM, true)
        val vertexCache = intent.getBooleanExtra(EXTRA_VERTEX_CACHE, true)
        val fastMemory = intent.getBooleanExtra(EXTRA_FAST_MEMORY, true)
        val disableSlowEffects = intent.getBooleanExtra(EXTRA_DISABLE_SLOW_EFFECTS, true)
        val lazyTexCache = intent.getBooleanExtra(EXTRA_LAZY_TEX_CACHE, true)
        val swSkinning = intent.getBooleanExtra(EXTRA_SW_SKINNING, true)
        val cacheIsoInRam = intent.getBooleanExtra(EXTRA_CACHE_ISO, false)
        val initialVirtualPad = intent.getBooleanExtra(EXTRA_VIRTUAL_PAD, true)
        val padOpacity = intent.getFloatExtra(EXTRA_PAD_OPACITY, 0.72f)
        val padScale = intent.getFloatExtra(EXTRA_PAD_SCALE, 1.0f)
        val hapticEnabled = intent.getBooleanExtra(EXTRA_HAPTIC, true)
        val initialAudioMode = GraphicsSettings.sanitizeAudioMode(intent.getStringExtra(EXTRA_AUDIO_MODE))
        val initialAudioVolume = intent.getFloatExtra(EXTRA_AUDIO_VOLUME, 1.0f).coerceIn(0f, 1.5f)
        val initialAudioMuted = intent.getBooleanExtra(EXTRA_AUDIO_MUTED, false)
        val initialAudioSettings = GraphicsSettings(
            audioMode = initialAudioMode,
            audioVolume = initialAudioVolume,
            audioMuted = initialAudioMuted
        )

        repo = LauncherRepository(applicationContext)
        activeGameName = gameName
        val coreFile = File(applicationInfo.nativeLibraryDir, "libppsspp_libretro.so")
        val initialDeviceTierExtra = intent.getStringExtra(EXTRA_DEVICE_TIER)

        audioRouteMonitor = AudioRouteMonitor(applicationContext) { route ->
            latestAudioRoute = route
            if (engineRunning) {
                LibretroNative.setAudioRoute(route.nativeCode)
            }
            onAudioRouteUiUpdate?.invoke(route)
        }
        latestAudioRoute = audioRouteMonitor?.currentRoute() ?: AudioOutputRoute.SPEAKER

        val canAttemptNative = !previewMode &&
            LibretroNative.isBridgeAvailable &&
            coreFile.exists() &&
            gamePath.isNotBlank() &&
            File(gamePath).exists()

        setContent {
            IndianaJonesPspTheme {
                var showPad by remember { mutableStateOf(initialVirtualPad) }
                var showMenu by remember { mutableStateOf(false) }
                var audioMode by remember { mutableStateOf(initialAudioMode) }
                var audioVolume by remember { mutableStateOf(initialAudioVolume) }
                var audioMuted by remember { mutableStateOf(initialAudioMuted) }
                var activeAudioRoute by remember { mutableStateOf(latestAudioRoute) }
                var lastInputLabel by remember { mutableStateOf("Sentuh tombol, analog, atau tekan tombol gamepad") }
                var saveSlots by remember { mutableStateOf<List<SaveSlotInfo>>(emptyList()) }
                var selectedSlot by remember { mutableIntStateOf(repo.getActiveSaveSlot()) }
                var autoSaveOnExit by remember { mutableStateOf(repo.getAutoSaveOnExit()) }
                var autoLoadOnStart by remember { mutableStateOf(repo.getAutoLoadOnStart()) }
                var memcardSummary by remember { mutableStateOf("Memory Card PSP: Memuat...") }

                // Async startup & Golden Temple loading state
                var isPreparingEngine by remember { mutableStateOf(canAttemptNative) }
                var loadingOverlayVisible by remember { mutableStateOf(canAttemptNative) }
                var loadingStageRes by remember { mutableIntStateOf(R.string.loading_stage_validate) }
                var readyToMountGl by remember { mutableStateOf(false) }
                var resolvedGlesMajor by remember { mutableIntStateOf(3) }
                var resolvedDeviceTier by remember { mutableStateOf(initialDeviceTierExtra ?: "BALANCED") }
                var hasAutoLoadTarget by remember { mutableStateOf(false) }

                onAudioRouteUiUpdate = { route -> activeAudioRoute = route }

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    val loadedSlots = withContext(Dispatchers.IO) { repo.listSaveSlots(gameName) }
                    val loadedMemcard = withContext(Dispatchers.IO) { buildMemcardSummary() }
                    saveSlots = loadedSlots
                    memcardSummary = loadedMemcard

                    if (!canAttemptNative) {
                        isPreparingEngine = false
                        loadingOverlayVisible = false
                        return@LaunchedEffect
                    }

                    val autoLoadEnabled = withContext(Dispatchers.IO) { repo.getAutoLoadOnStart() }
                    hasAutoLoadTarget = autoLoadEnabled && loadedSlots.any { it.exists }

                    val prepResult = withContext(Dispatchers.IO) {
                        SaveDataManager.getPspSavedataDir(repo.getSavesDir())
                        val gameFile = File(gamePath)
                        val check = repo.validateGameFileCached(gameFile, gameName)
                        if (check !is LegoIndianaJonesCheck.Valid) {
                            val msg = (check as? LegoIndianaJonesCheck.Rejected)?.reason
                                ?: "Diblokir: Kamp ini khusus LEGO Indiana Jones 1 & 2 (ULUS-10365 / ULES-01086 / ULUS-10487 / ULES-01370)."
                            return@withContext Result.failure<DeviceHardwareProfile>(IllegalArgumentException(msg))
                        }
                        val profile = DeviceProfileDetector.detect(applicationContext)
                        Result.success(profile)
                    }

                    val deviceProfile = prepResult.getOrElse { err ->
                        isPreparingEngine = false
                        loadingOverlayVisible = false
                        Toast.makeText(
                            this@EmulationActivity,
                            err.localizedMessage ?: "File game tidak valid.",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                        return@LaunchedEffect
                    }

                    val deviceTier = initialDeviceTierExtra ?: deviceProfile.tier.name
                    resolvedGlesMajor = deviceProfile.glesMajor
                    resolvedDeviceTier = deviceTier
                    loadingStageRes = R.string.loading_stage_engine

                    try {
                        engineRunning = true
                        val (resW, resH) = parseResolution(resolution)
                        val fboW = resW.coerceAtMost(deviceProfile.recommendedFboWidth)
                        val fboH = resH.coerceAtMost(deviceProfile.recommendedFboHeight)
                        LibretroNative.setMaxFboSize(fboW, fboH)
                        LibretroNative.configure(
                            corePath = coreFile.absolutePath,
                            gamePath = gamePath,
                            systemDir = repo.getSystemDir().absolutePath,
                            saveDir = repo.getSavesDir().absolutePath,
                            aspectMode = aspectMode,
                            linearFilter = linearFilter
                        )
                        val isAutoFs = frameskip == "auto"
                        val parsedBaseFs = if (isAutoFs) 0 else (frameskip.toIntOrNull() ?: 0).coerceIn(0, 4)
                        val gameSizeBytes = withContext(Dispatchers.IO) { File(gamePath).length() }
                        val safeCacheIso = cacheIsoInRam &&
                            deviceProfile.totalRamGb >= 6.0f &&
                            gameSizeBytes in 1L..(1400L * 1024L * 1024L)

                        // Lock system game FPS to LEGO Indiana Jones 1 & 2 PSP native 30 FPS (29.970 Hz)
                        LibretroNative.setTargetFps(targetFps)
                        LibretroNative.setAutoFrameskipConfig(parsedBaseFs, isAutoFs)
                        LibretroNative.setCoreVar("ppsspp_cpu_core", "jit")
                        LibretroNative.setCoreVar("ppsspp_locked_cpu_speed", "off")
                        LibretroNative.setCoreVar("ppsspp_software_rendering", "disabled")
                        LibretroNative.setCoreVar("ppsspp_hardware_tessellation", "disabled")
                        LibretroNative.setCoreVar("ppsspp_texture_deposterize", "disabled")
                        LibretroNative.setCoreVar("ppsspp_force_lag_sync", "disabled")
                        LibretroNative.setCoreVar("ppsspp_force_max_fps", "disabled")
                        LibretroNative.setCoreVar("ppsspp_frame_duplication", "disabled")
                        LibretroNative.setCoreVar("ppsspp_disable_range_culling", "disabled")
                        LibretroNative.setCoreVar("ppsspp_inflight_frames", "up to 1")
                        LibretroNative.setAudioRoute(latestAudioRoute.nativeCode)
                        LibretroNative.setAudioConfig(
                            mode = initialAudioSettings.audioModeInt(),
                            volume = initialAudioVolume,
                            muted = initialAudioMuted
                        )
                        LibretroNative.setCoreVar("ppsspp_audio_latency", initialAudioSettings.ppssppAudioLatencyValue())
                        LibretroNative.setCoreVar(
                            "ppsspp_rendering_mode",
                            if (renderingMode.contains("skip", ignoreCase = true)) "nonbuffered" else "buffered"
                        )
                        LibretroNative.setCoreVar("ppsspp_internal_resolution", resolution)
                        LibretroNative.setCoreVar("ppsspp_frameskiptype", "number of frames")
                        LibretroNative.setCoreVar("ppsspp_frameskip", if (parsedBaseFs == 0) "off" else parsedBaseFs.toString())
                        LibretroNative.setCoreVar("ppsspp_auto_frameskip", if (isAutoFs) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_io_timing_method", "fast")
                        LibretroNative.setCoreVar("ppsspp_separate_io_thread", "enabled")
                        LibretroNative.setCoreVar("ppsspp_cache_iso", if (safeCacheIso) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_lazy_texture_caching", if (lazyTexCache) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_retain_changed_textures", "disabled")
                        LibretroNative.setCoreVar("ppsspp_skip_gpu_readbacks", "skip")
                        LibretroNative.setCoreVar("ppsspp_disable_slow_framebuffer_effects", if (disableSlowEffects) "enabled" else "disabled")
                        LibretroNative.setCoreVar(
                            "ppsspp_lower_resolution_for_effects",
                            when {
                                disableSlowEffects -> "aggressive"
                                deviceTier == "BALANCED" -> "balanced"
                                else -> "off"
                            }
                        )
                        LibretroNative.setCoreVar("ppsspp_block_transfer_gpu", "enabled")
                        LibretroNative.setCoreVar("ppsspp_unsafe_func_replacements", "enabled")
                        LibretroNative.setCoreVar("ppsspp_software_skinning", if (swSkinning) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_gpu_hardware_transform", if (hwTransform) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_vertex_cache", if (vertexCache) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_fast_memory", if (fastMemory) "enabled" else "disabled")
                        LibretroNative.setCoreVar("ppsspp_ignore_bad_memory_access", "enabled")
                        LibretroNative.setCoreVar("ppsspp_spline_quality", if (deviceTier == "HIGH") "medium" else "low")
                        LibretroNative.setCoreVar("ppsspp_texture_filtering", if (linearFilter) "auto" else "nearest")
                        LibretroNative.setCoreVar("ppsspp_texture_scaling_level", "off")
                        LibretroNative.setCoreVar("ppsspp_texture_anisotropic_filtering", if (deviceTier == "HIGH") "4x" else "off")
                        LibretroNative.setCoreVar("ppsspp_button_preference", "cross")
                        isPreparingEngine = false
                        readyToMountGl = true
                    } catch (t: Throwable) {
                        engineRunning = false
                        isPreparingEngine = false
                        loadingOverlayVisible = false
                        Toast.makeText(
                            this@EmulationActivity,
                            "Gagal menyiapkan engine native: ${t.localizedMessage ?: "error"}",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                }

                fun applyAndPersistAudio(newMode: String, newVol: Float, newMuted: Boolean) {
                    val safeMode = GraphicsSettings.sanitizeAudioMode(newMode)
                    val safeVol = newVol.coerceIn(0f, 1.5f)
                    audioMode = safeMode
                    audioVolume = safeVol
                    audioMuted = newMuted
                    val helper = GraphicsSettings(audioMode = safeMode, audioVolume = safeVol, audioMuted = newMuted)
                    if (engineRunning) {
                        LibretroNative.setAudioConfig(helper.audioModeInt(), safeVol, newMuted)
                        LibretroNative.setCoreVar("ppsspp_audio_latency", helper.ppssppAudioLatencyValue())
                    }
                    lifecycleScope.launch {
                        val current = repo.settingsFlow.first()
                        repo.saveSettings(
                            current.copy(
                                audioMode = safeMode,
                                audioVolume = safeVol,
                                audioMuted = newMuted
                            )
                        )
                    }
                }

                fun refreshSaveUi() {
                    lifecycleScope.launch(Dispatchers.IO) {
                        val slots = repo.listSaveSlots(gameName)
                        val summary = buildMemcardSummary()
                        withContext(Dispatchers.Main) {
                            saveSlots = slots
                            memcardSummary = summary
                        }
                    }
                }

                BackHandler {
                    if (previewMode || loadingOverlayVisible) {
                        finish()
                    } else if (!showMenu) {
                        pendingAutoLoadDone = true
                        if (engineRunning) LibretroNative.setPaused(true)
                        refreshSaveUi()
                        showMenu = true
                    } else {
                        showMenu = false
                        if (engineRunning) LibretroNative.setPaused(false)
                    }
                }

                onMenuToggleRequested = {
                    val opening = !showMenu
                    if (opening) {
                        pendingAutoLoadDone = true
                        if (engineRunning) LibretroNative.setPaused(true)
                        refreshSaveUi()
                    } else if (engineRunning) {
                        LibretroNative.setPaused(false)
                    }
                    showMenu = opening
                }
                onInputPreviewUpdate = { label -> lastInputLabel = label }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    if (canAttemptNative && readyToMountGl && engineRunning) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(resolvedGlesMajor)
                                    preserveEGLContextOnPause = true
                                    // Hardware DPU upscales 720p backbuffer for free — slashes Mali bandwidth by ~60%
                                    val useScaledSurface = resolution == "480x272" || resolvedDeviceTier != "HIGH"
                                    if (useScaledSurface) {
                                        val dm = ctx.resources.displayMetrics
                                        val longSide = maxOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(1)
                                        val shortSide = minOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(1)
                                        if (shortSide > 720) {
                                            val targetH = 720
                                            val targetW = ((longSide.toFloat() / shortSide.toFloat()) * targetH)
                                                .roundToInt()
                                                .let { if (it % 2 != 0) it + 1 else it }
                                                .coerceIn(960, 1920)
                                            holder.setFixedSize(targetW, targetH)
                                        }
                                    }
                                    holder.addCallback(object : SurfaceHolder.Callback {
                                        override fun surfaceCreated(h: SurfaceHolder) {
                                            applySurfaceFrameRate(h)
                                        }

                                        override fun surfaceChanged(h: SurfaceHolder, format: Int, width: Int, height: Int) {}
                                        override fun surfaceDestroyed(h: SurfaceHolder) {}
                                    })
                                    setRenderer(object : GLSurfaceView.Renderer {
                                        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                                            // Keep PPSSPP JIT & GL thread on big performance cores (Cortex-A76)
                                            try {
                                                Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_DISPLAY)
                                            } catch (_: Throwable) {}
                                            val ok = LibretroNative.onSurfaceCreated()
                                            if (ok) {
                                                coreReadyForSaves = true
                                                framesRendered = 0
                                                runOnUiThread {
                                                    loadingStageRes = if (hasAutoLoadTarget) {
                                                        R.string.loading_stage_autoload
                                                    } else {
                                                        R.string.loading_stage_first_frame
                                                    }
                                                }
                                            } else {
                                                val err = LibretroNative.getLastError()
                                                runOnUiThread {
                                                    loadingOverlayVisible = false
                                                    Toast.makeText(
                                                        ctx,
                                                        if (err.isNotBlank()) err else "Gagal memuat game PSP!",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    finish()
                                                }
                                            }
                                        }

                                        override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
                                            LibretroNative.onSurfaceChanged(w, h)
                                        }

                                        override fun onDrawFrame(gl: GL10?) {
                                            LibretroNative.onDrawFrame()
                                            if (coreReadyForSaves) {
                                                framesRendered++
                                                if (!hasAutoLoadTarget && framesRendered == 2) {
                                                    runOnUiThread { loadingOverlayVisible = false }
                                                }
                                                if (!pendingAutoLoadDone && framesRendered >= 15) {
                                                    pendingAutoLoadDone = true
                                                    if (repo.getAutoLoadOnStart()) {
                                                        val latest = repo.getLatestSaveSlot(activeGameName)
                                                        if (latest != null && latest.exists) {
                                                            val loaded = LibretroNative.loadState(latest.path)
                                                            if (loaded) {
                                                                runOnUiThread {
                                                                    Toast.makeText(
                                                                        ctx,
                                                                        "Progres dimuat otomatis (${latest.label})",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                            }
                                                        }
                                                    }
                                                    runOnUiThread { loadingOverlayVisible = false }
                                                }
                                            }
                                        }
                                    })
                                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                                    glView = this
                                }
                            }
                        )
                    } else if (!canAttemptNative) {
                        // Safe Diagnostic / Interactive Controller Preview Mode
                        Image(
                            painter = painterResource(R.drawable.img_bg_launcher),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.32f)
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 48.dp)
                                .background(TempleObsidian.copy(alpha = 0.88f), TempleShape)
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StatusPill(
                                label = if (previewMode) "PREVIEW KONTROL" else "CORE BELUM DIRAKIT",
                                color = if (previewMode) StatusInfo else StatusWarning
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = gameTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TempleGold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.engine_missing_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = lastInputLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusSuccess,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { finish() },
                                border = BorderStroke(1.dp, TempleGoldBorder),
                                shape = TempleShape,
                                modifier = Modifier.testTag("back_to_launcher_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = TempleGold)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_exit_launcher), color = TempleGold)
                            }
                        }
                    }

                    if (showPad) {
                        VirtualPadOverlay(
                            opacity = padOpacity,
                            scale = padScale,
                            hapticEnabled = hapticEnabled,
                            onButton = { id, pressed ->
                                if (engineRunning) {
                                    LibretroNative.setButton(id, pressed)
                                } else {
                                    onInputPreviewUpdate?.invoke("Tombol ID $id: ${if (pressed) "DITEKAN" else "DILEPAS"}")
                                }
                            },
                            onAnalog = { x, y ->
                                if (engineRunning) {
                                    LibretroNative.setAnalog(x, y)
                                } else if (x != 0 || y != 0) {
                                    onInputPreviewUpdate?.invoke("Analog: X=$x, Y=$y")
                                }
                            }
                        )
                    }

                    // Top bar overlay: Menu button only (FPS overlay removed)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = {
                                pendingAutoLoadDone = true
                                if (engineRunning) LibretroNative.setPaused(true)
                                refreshSaveUi()
                                showMenu = true
                            },
                            modifier = Modifier
                                .background(TempleObsidian.copy(alpha = 0.80f), RoundedCornerShape(50))
                                .testTag("emulation_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.cd_menu),
                                tint = TempleGold
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = loadingOverlayVisible || isPreparingEngine,
                        exit = fadeOut(animationSpec = tween(durationMillis = 320))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(TempleObsidian)
                                .testTag("emulation_loading_overlay")
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_bg_launcher),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.28f)
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 32.dp)
                                    .background(TempleObsidian.copy(alpha = 0.86f), TempleShape)
                                    .border(1.dp, TempleGoldBorder, TempleShape)
                                    .padding(horizontal = 28.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_app_logo),
                                    contentDescription = stringResource(R.string.cd_app_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.5.dp, TempleGold, RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.loading_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TempleGoldBright,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(loadingStageRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                CircularProgressIndicator(
                                    color = TempleGold,
                                    trackColor = TempleGoldBorder.copy(alpha = 0.25f),
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.loading_tip),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JungleEmerald,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .background(JungleEmerald.copy(alpha = 0.14f), TemplePillShape)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (showMenu) {
                        InGameMenuDialog(
                            gameTitle = gameTitle,
                            engineRunning = engineRunning,
                            showPad = showPad,
                            onShowPadChange = { showPad = it },
                            audioMode = audioMode,
                            onAudioModeChange = { applyAndPersistAudio(it, audioVolume, audioMuted) },
                            audioVolume = audioVolume,
                            onAudioVolumeChange = { applyAndPersistAudio(audioMode, it, audioMuted) },
                            audioMuted = audioMuted,
                            onAudioMutedChange = { applyAndPersistAudio(audioMode, audioVolume, it) },
                            audioRoute = activeAudioRoute,
                            saveSlots = saveSlots,
                            selectedSlot = selectedSlot,
                            onSelectSlot = { slot ->
                                selectedSlot = slot
                                repo.setActiveSaveSlot(slot)
                            },
                            autoSaveOnExit = autoSaveOnExit,
                            onAutoSaveOnExitChange = { enabled ->
                                autoSaveOnExit = enabled
                                repo.setAutoSaveOnExit(enabled)
                            },
                            autoLoadOnStart = autoLoadOnStart,
                            onAutoLoadOnStartChange = { enabled ->
                                autoLoadOnStart = enabled
                                repo.setAutoLoadOnStart(enabled)
                            },
                            memcardSummary = memcardSummary,
                            onSaveToSlot = { slotInfo ->
                                pendingAutoLoadDone = true
                                val ok = LibretroNative.saveState(slotInfo.path)
                                if (ok) {
                                    refreshSaveUi()
                                }
                                Toast.makeText(
                                    this@EmulationActivity,
                                    if (ok) "Progres disimpan ke ${slotInfo.label}!" else "Gagal menyimpan ke ${slotInfo.label}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onLoadFromSlot = { slotInfo ->
                                pendingAutoLoadDone = true
                                val ok = LibretroNative.loadState(slotInfo.path)
                                Toast.makeText(
                                    this@EmulationActivity,
                                    if (ok) "Progres dimuat dari ${slotInfo.label}!" else "Slot ${slotInfo.label} kosong atau gagal dimuat",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (ok) {
                                    showMenu = false
                                    LibretroNative.setPaused(false)
                                }
                            },
                            onDeleteSlot = { slotInfo ->
                                val ok = repo.deleteSaveSlot(gameName, slotInfo.slot)
                                refreshSaveUi()
                                Toast.makeText(
                                    this@EmulationActivity,
                                    if (ok) "${slotInfo.label} dihapus" else "Gagal menghapus ${slotInfo.label}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onResetGame = {
                                pendingAutoLoadDone = true
                                LibretroNative.resetGame()
                                showMenu = false
                                LibretroNative.setPaused(false)
                                Toast.makeText(
                                    this@EmulationActivity,
                                    "Game di-reset ke awal (slot save tetap aman)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onResume = {
                                showMenu = false
                                if (engineRunning) LibretroNative.setPaused(false)
                            },
                            onSaveAndExit = {
                                if (performAutoSaveIfNeeded(showToast = true)) {
                                    savedThisPause = true
                                }
                                showMenu = false
                                finish()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_MODE) {
            onMenuToggleRequested?.invoke()
            return true
        }
        val retroId = mapKeyToRetroId(keyCode)
        if (retroId >= 0) {
            if (engineRunning) LibretroNative.setButton(retroId, true)
            else onInputPreviewUpdate?.invoke("Gamepad tombol ID $retroId: DITEKAN")
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val retroId = mapKeyToRetroId(keyCode)
        if (retroId >= 0) {
            if (engineRunning) LibretroNative.setButton(retroId, false)
            else onInputPreviewUpdate?.invoke("Gamepad tombol ID $retroId: DILEPAS")
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (isJoystick && event.action == MotionEvent.ACTION_MOVE) {
            val lx = deadzone(event.getAxisValue(MotionEvent.AXIS_X))
            val ly = deadzone(event.getAxisValue(MotionEvent.AXIS_Y))
            val ax = (lx * 32767f).roundToInt()
            val ay = (ly * 32767f).roundToInt()

            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val lt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_BRAKE)
            )
            val rt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_GAS)
            )

            if (engineRunning) {
                LibretroNative.setAnalog(ax, ay)
                LibretroNative.setButton(LibretroNative.BTN_LEFT, hatX < -0.5f)
                LibretroNative.setButton(LibretroNative.BTN_RIGHT, hatX > 0.5f)
                LibretroNative.setButton(LibretroNative.BTN_UP, hatY < -0.5f)
                LibretroNative.setButton(LibretroNative.BTN_DOWN, hatY > 0.5f)
                LibretroNative.setButton(LibretroNative.BTN_L2, lt > 0.45f)
                LibretroNative.setButton(LibretroNative.BTN_R2, rt > 0.45f)
            } else {
                onInputPreviewUpdate?.invoke(
                    "Gamepad Analog: X=%.2f Y=%.2f | L2=%.0f%% R2=%.0f%%".format(lx, ly, lt * 100f, rt * 100f)
                )
            }
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun parseResolution(resolution: String): Pair<Int, Int> {
        val parts = resolution.lowercase().split('x')
        val w = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 480
        val h = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 272
        return w.coerceIn(480, 1920) to h.coerceIn(272, 1088)
    }

    private fun deadzone(v: Float): Float = if (abs(v) < 0.08f) 0f else v.coerceIn(-1f, 1f)

    private fun mapKeyToRetroId(keyCode: Int): Int = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> LibretroNative.BTN_CROSS
        KeyEvent.KEYCODE_BUTTON_X -> LibretroNative.BTN_SQUARE
        KeyEvent.KEYCODE_BUTTON_SELECT -> LibretroNative.BTN_SELECT
        KeyEvent.KEYCODE_BUTTON_START -> LibretroNative.BTN_START
        KeyEvent.KEYCODE_DPAD_UP -> LibretroNative.BTN_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> LibretroNative.BTN_DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> LibretroNative.BTN_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> LibretroNative.BTN_RIGHT
        KeyEvent.KEYCODE_BUTTON_B -> LibretroNative.BTN_CIRCLE
        KeyEvent.KEYCODE_BUTTON_Y -> LibretroNative.BTN_TRIANGLE
        KeyEvent.KEYCODE_BUTTON_L1 -> LibretroNative.BTN_L
        KeyEvent.KEYCODE_BUTTON_R1 -> LibretroNative.BTN_R
        KeyEvent.KEYCODE_BUTTON_L2 -> LibretroNative.BTN_L2
        KeyEvent.KEYCODE_BUTTON_R2 -> LibretroNative.BTN_R2
        else -> -1
    }

    private fun buildMemcardSummary(): String {
        val entries = SaveDataManager.listSavedata(repo.getSavesDir())
        return if (entries.isEmpty()) {
            "Memory Card PSP: Belum ada save bawaan"
        } else {
            val names = entries.joinToString(", ") { it.folderName }
            "Memory Card PSP: $names (${entries.size} data)"
        }
    }

    private fun performAutoSaveIfNeeded(showToast: Boolean): Boolean {
        if (!engineRunning || !coreReadyForSaves || framesRendered < 30) return false
        if (!repo.getAutoSaveOnExit()) return false
        val autoFile = repo.getSaveStateFile(activeGameName, LauncherRepository.AUTO_SAVE_SLOT)
        val ok = LibretroNative.saveState(autoFile.absolutePath)
        if (ok && showToast) {
            Toast.makeText(this, "Progres tersimpan otomatis (Auto-Save)", Toast.LENGTH_SHORT).show()
        }
        return ok
    }

    override fun onPause() {
        super.onPause()
        audioRouteMonitor?.stop()
        if (engineRunning) {
            LibretroNative.setPaused(true)
            if (!savedThisPause) {
                performAutoSaveIfNeeded(showToast = false)
                savedThisPause = true
            }
        }
        glView?.onPause()
    }

    private fun applySurfaceFrameRate(holder: SurfaceHolder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                // Report LEGO Indiana Jones' true native 30 FPS source rate to SurfaceFlinger
                // so 60 Hz / 120 Hz LTPO panels pace frames as exact integer multiples without 2x judder.
                val sourceFps = if (activeTargetFps == 30) 30f else 60f
                holder.surface.setFrameRate(
                    sourceFps,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                )
            } catch (_: Throwable) {}
        }
    }

    private fun lockDisplayTo60Hz() {
        try {
            val lp = window.attributes
            val dm = getSystemService(DisplayManager::class.java)
            val disp = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (disp != null) {
                val curMode = disp.mode
                val sameRes60 = disp.supportedModes
                    .filter { it.physicalWidth == curMode.physicalWidth && it.physicalHeight == curMode.physicalHeight }
                    .minByOrNull { abs(it.refreshRate - 60f) }
                if (sameRes60 != null) {
                    lp.preferredDisplayModeId = sameRes60.modeId
                }
            }
            lp.preferredRefreshRate = 60f
            window.attributes = lp
        } catch (_: Throwable) {}
    }

    override fun onResume() {
        super.onResume()
        savedThisPause = false
        hideSystemBars()
        lockDisplayTo60Hz()
        audioRouteMonitor?.start()
        glView?.onResume()
        if (engineRunning) LibretroNative.setPaused(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        audioRouteMonitor?.stop()
        if (engineRunning) {
            LibretroNative.shutdown()
            engineRunning = false
        }
    }
}

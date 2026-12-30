package com.example

import android.content.Intent
import android.hardware.input.InputManager
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GamepadDeviceInfo
import com.example.data.GamepadLiveState
import com.example.data.LauncherRepository
import com.example.ui.DriversTab
import com.example.ui.GamepadTab
import com.example.ui.GamesTab
import com.example.ui.GraphicsTab
import com.example.ui.LauncherViewModel
import com.example.ui.StatusPill
import com.example.ui.TemplePillShape
import com.example.ui.theme.IndianaJonesPspTheme
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ParchmentSecondary
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBorder
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TempleGoldContainer
import com.example.ui.theme.TempleObsidian
import com.example.ui.theme.TempleOnAccent
import com.example.ui.theme.TempleSurface
import com.example.ui.theme.TempleSurfaceElevated
import com.example.ui.theme.TempleUmber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val repo by lazy { LauncherRepository(applicationContext) }
    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(repo) }

    private val _livePadState = MutableStateFlow(GamepadLiveState())
    val livePadState: StateFlow<GamepadLiveState> = _livePadState.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            IndianaJonesPspTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val padState by livePadState.collectAsStateWithLifecycle()

                LauncherScreen(
                    viewModel = viewModel,
                    uiState = uiState,
                    settings = settings,
                    livePadState = padState
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
        viewModel.updateConnectedPads(scanGamepads())
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val label = keyLabel(keyCode)
        if (label != null && viewModel.uiState.value.selectedTab == 3) {
            _livePadState.update { it.copy(pressedButtons = it.pressedButtons + label) }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val label = keyLabel(keyCode)
        if (label != null && viewModel.uiState.value.selectedTab == 3) {
            _livePadState.update { it.copy(pressedButtons = it.pressedButtons - label) }
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (viewModel.uiState.value.selectedTab == 3 &&
            isJoystick &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val lx = deadzone(event.getAxisValue(MotionEvent.AXIS_X))
            val ly = deadzone(event.getAxisValue(MotionEvent.AXIS_Y))
            val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hy = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val lt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_BRAKE)
            ).coerceIn(0f, 1f)
            val rt = maxOf(
                event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                event.getAxisValue(MotionEvent.AXIS_GAS)
            ).coerceIn(0f, 1f)
            _livePadState.update {
                it.copy(
                    analogX = lx,
                    analogY = ly,
                    hatX = hx,
                    hatY = hy,
                    lTrigger = lt,
                    rTrigger = rt
                )
            }
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun deadzone(v: Float): Float = if (abs(v) < 0.10f) 0f else v.coerceIn(-1f, 1f)

    private fun keyLabel(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "A / ✕"
        KeyEvent.KEYCODE_BUTTON_B -> "B / ○"
        KeyEvent.KEYCODE_BUTTON_X -> "X / □"
        KeyEvent.KEYCODE_BUTTON_Y -> "Y / △"
        KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
        KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
        KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
        KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
        KeyEvent.KEYCODE_BUTTON_START -> "START"
        KeyEvent.KEYCODE_BUTTON_MODE -> "MODE"
        KeyEvent.KEYCODE_DPAD_UP -> "UP"
        KeyEvent.KEYCODE_DPAD_DOWN -> "DOWN"
        KeyEvent.KEYCODE_DPAD_LEFT -> "LEFT"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "RIGHT"
        else -> null
    }
}

private data class NavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun LauncherScreen(
    viewModel: LauncherViewModel,
    uiState: com.example.ui.LauncherUiState,
    settings: com.example.data.GraphicsSettings,
    livePadState: GamepadLiveState
) {
    val ctx = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    DisposableEffect(ctx) {
        val im = ctx.getSystemService(InputManager::class.java)
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(id: Int) {
                viewModel.updateConnectedPads(scanGamepads())
            }

            override fun onInputDeviceRemoved(id: Int) {
                viewModel.updateConnectedPads(scanGamepads())
            }

            override fun onInputDeviceChanged(id: Int) {
                viewModel.updateConnectedPads(scanGamepads())
            }
        }
        im?.registerInputDeviceListener(listener, null)
        onDispose { im?.unregisterInputDeviceListener(listener) }
    }

    val gamePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importGame(uri)
    }

    val driverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importDriver(uri)
    }

    val saveFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importSaveFile(uri)
    }

    val saveFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.importSaveFolder(uri)
    }

    val launchPadPreview: () -> Unit = {
        val intent = Intent(ctx, EmulationActivity::class.java).apply {
            putExtra(EmulationActivity.EXTRA_PREVIEW_MODE, true)
            putExtra(EmulationActivity.EXTRA_GAME_TITLE, "Uji Gamepad & Kontrol")
            putExtra(EmulationActivity.EXTRA_SHOW_FPS, false)
            putExtra(EmulationActivity.EXTRA_VIRTUAL_PAD, true)
            putExtra(EmulationActivity.EXTRA_PAD_OPACITY, settings.padOpacity)
            putExtra(EmulationActivity.EXTRA_PAD_SCALE, settings.padScale)
            putExtra(EmulationActivity.EXTRA_HAPTIC, settings.hapticFeedback)
        }
        ctx.startActivity(intent)
    }

    val tabs = listOf(
        NavTab(stringResource(R.string.tab_games), Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_games"),
        NavTab(stringResource(R.string.tab_graphics), Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_graphics"),
        NavTab(stringResource(R.string.tab_drivers), Icons.Rounded.Memory, Icons.Outlined.Memory, "nav_drivers"),
        NavTab(stringResource(R.string.tab_gamepad), Icons.Rounded.Gamepad, Icons.Outlined.Gamepad, "nav_gamepad")
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Wide Indiana Jones expedition artwork softly blurred as atmospheric backdrop
        Image(
            painter = painterResource(R.drawable.img_bg_launcher),
            contentDescription = stringResource(R.string.cd_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(10.dp) else Modifier)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to TempleObsidian.copy(alpha = 0.62f),
                            0.35f to TempleUmber.copy(alpha = 0.80f),
                            0.72f to TempleObsidian.copy(alpha = 0.92f),
                            1.0f to TempleObsidian.copy(alpha = 0.97f)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 84.dp)
                )
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .padding(horizontal = 16.dp)
                            .padding(top = 10.dp)
                    ) {
                        CompactExpeditionHeader(
                            connectedPadName = uiState.connectedPads.firstOrNull()?.name,
                            gameCount = uiState.games.size
                        )

                        Spacer(Modifier.height(10.dp))

                        val bottomDockPadding = PaddingValues(bottom = 104.dp)

                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                0 -> GamesTab(
                                    uiState = uiState,
                                    contentPadding = bottomDockPadding,
                                    onAddGame = { gamePicker.launch(arrayOf("*/*")) },
                                    onImportSaveFile = { saveFilePicker.launch(arrayOf("*/*")) },
                                    onImportSaveFolder = { saveFolderPicker.launch(null) },
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onPlay = { game ->
                                        viewModel.markGamePlayed(game.name)
                                        val intent = Intent(ctx, EmulationActivity::class.java).apply {
                                            putExtra(EmulationActivity.EXTRA_GAME_PATH, game.path)
                                            putExtra(EmulationActivity.EXTRA_GAME_NAME, game.name)
                                            putExtra(EmulationActivity.EXTRA_GAME_TITLE, game.displayTitle)
                                            putExtra(EmulationActivity.EXTRA_RESOLUTION, settings.resolution)
                                            putExtra(EmulationActivity.EXTRA_FRAMESKIP, settings.frameskip)
                                            putExtra(EmulationActivity.EXTRA_TARGET_FPS, settings.targetFps)
                                            putExtra(EmulationActivity.EXTRA_ASPECT_MODE, settings.aspectMode)
                                            putExtra(EmulationActivity.EXTRA_RENDERING_MODE, settings.renderingMode)
                                            putExtra(EmulationActivity.EXTRA_LINEAR_FILTER, settings.linearFilter)
                                            putExtra(EmulationActivity.EXTRA_HW_TRANSFORM, settings.hardwareTransform)
                                            putExtra(EmulationActivity.EXTRA_VERTEX_CACHE, settings.vertexCache)
                                            putExtra(EmulationActivity.EXTRA_FAST_MEMORY, settings.fastMemory)
                                            putExtra(EmulationActivity.EXTRA_DISABLE_SLOW_EFFECTS, settings.disableSlowEffects)
                                            putExtra(EmulationActivity.EXTRA_LAZY_TEX_CACHE, settings.lazyTextureCaching)
                                            putExtra(EmulationActivity.EXTRA_SW_SKINNING, settings.softwareSkinning)
                                            putExtra(EmulationActivity.EXTRA_CACHE_ISO, settings.cacheIsoInRam)
                                            putExtra(EmulationActivity.EXTRA_DEVICE_TIER, uiState.deviceProfile.tier.name)
                                            putExtra(EmulationActivity.EXTRA_SHOW_FPS, false)
                                            putExtra(EmulationActivity.EXTRA_VIRTUAL_PAD, settings.showVirtualPad)
                                            putExtra(EmulationActivity.EXTRA_PAD_OPACITY, settings.padOpacity)
                                            putExtra(EmulationActivity.EXTRA_PAD_SCALE, settings.padScale)
                                            putExtra(EmulationActivity.EXTRA_HAPTIC, settings.hapticFeedback)
                                            putExtra(EmulationActivity.EXTRA_AUDIO_MODE, settings.audioMode)
                                            putExtra(EmulationActivity.EXTRA_AUDIO_VOLUME, settings.audioVolume)
                                            putExtra(EmulationActivity.EXTRA_AUDIO_MUTED, settings.audioMuted)
                                        }
                                        ctx.startActivity(intent)
                                    },
                                    onDelete = viewModel::deleteGame,
                                    onMigrateGame = viewModel::migrateGame,
                                    onPreviewPad = launchPadPreview
                                )
                                1 -> GraphicsTab(
                                    settings = settings,
                                    deviceProfile = uiState.deviceProfile,
                                    savedataList = uiState.savedataList,
                                    savesUsageKb = uiState.savesUsageKb,
                                    contentPadding = bottomDockPadding,
                                    onSave = viewModel::saveSettings,
                                    onApplyPreset = viewModel::applyGraphicsPreset,
                                    onAutoOptimize = viewModel::autoOptimizeForDevice,
                                    onImportSaveFile = { saveFilePicker.launch(arrayOf("*/*")) },
                                    onImportSaveFolder = { saveFolderPicker.launch(null) },
                                    onDeleteSavedata = viewModel::deleteSavedata,
                                    onClearSaveStates = viewModel::clearAllSaveStates
                                )
                                2 -> DriversTab(
                                    uiState = uiState,
                                    activeDriver = settings.activeDriverName,
                                    contentPadding = bottomDockPadding,
                                    onImportDriver = { driverPicker.launch(arrayOf("*/*")) },
                                    onSelectDriver = viewModel::selectDriver,
                                    onDeleteDriver = viewModel::deleteDriver
                                )
                                3 -> GamepadTab(
                                    connectedPads = uiState.connectedPads,
                                    liveState = livePadState,
                                    settings = settings,
                                    contentPadding = bottomDockPadding,
                                    onSave = viewModel::saveSettings,
                                    onResetPad = viewModel::resetPadSettings,
                                    onPreviewPad = launchPadPreview
                                )
                            }
                        }
                    }
                }

                // Floating Pill Bottom Navigation Dock
                FloatingPillNavBar(
                    tabs = tabs,
                    selectedTab = uiState.selectedTab,
                    onSelectTab = viewModel::selectTab,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactExpeditionHeader(
    connectedPadName: String?,
    gameCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TempleSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, TempleGoldBorder.copy(alpha = 0.55f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_app_logo),
                contentDescription = stringResource(R.string.cd_app_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, TempleGold, RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LEGO INDIANA JONES",
                    style = MaterialTheme.typography.titleLarge,
                    color = TempleGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                StatusPill(
                    label = if (gameCount > 0) "$gameCount SIAP" else "LOCKED",
                    color = if (gameCount > 0) JungleEmerald else TempleGold
                )
                StatusPill(
                    label = if (connectedPadName != null) "PAD ON" else "TOUCH",
                    color = if (connectedPadName != null) JungleEmerald else ParchmentMuted
                )
            }
        }
    }
}

@Composable
private fun FloatingPillNavBar(
    tabs: List<NavTab>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .shadow(16.dp, TemplePillShape, ambientColor = Color.Black, spotColor = TempleGold.copy(alpha = 0.25f)),
        shape = TemplePillShape,
        color = TempleSurfaceElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, TempleGoldBorder.copy(alpha = 0.55f)),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedTab == index
                val interaction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(TemplePillShape)
                        .background(
                            if (selected) TempleGold else Color.Transparent
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(color = if (selected) TempleOnAccent else TempleGold),
                            onClick = { onSelectTab(index) }
                        )
                        .testTag(tab.testTag)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.title,
                            tint = if (selected) TempleOnAccent else ParchmentSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (selected) TempleOnAccent else ParchmentMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun scanGamepads(): List<GamepadDeviceInfo> = buildList {
    for (id in InputDevice.getDeviceIds()) {
        val dev = InputDevice.getDevice(id) ?: continue
        val sources = dev.sources
        val isPad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isPad && !dev.isVirtual) {
            add(
                GamepadDeviceInfo(
                    id = dev.id,
                    name = dev.name ?: "Bluetooth Gamepad",
                    vendorId = dev.vendorId,
                    productId = dev.productId
                )
            )
        }
    }
}

package com.example

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.util.LocationTimeZoneHelper
import kotlinx.coroutines.launch
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.LiveMatch
import com.example.data.model.XtreamAccount
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import com.example.ui.components.FocusableIconButton
import com.example.ui.components.universalClickable
import com.example.ui.player.BeinMiniPlayerBar
import com.example.ui.player.BeinVideoPlayer
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.TvControlsAuthorizationDialog
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinBackground
import com.example.ui.theme.BeinBorder
import com.example.ui.theme.BeinCrimson
import com.example.ui.theme.BeinEmeraldLive
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary
import com.example.ui.theme.BeinSurface
import com.example.ui.theme.BeinSurfaceCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.viewmodel.AppLanguage
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.PlayerUiState
import com.example.ui.viewmodel.SportsViewModel

class MainActivity : ComponentActivity() {

    private val sportsViewModel: SportsViewModel by viewModels()
    private var lastScrollTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                MainAppContent(sportsViewModel = sportsViewModel)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val isDown = event.action == KeyEvent.ACTION_DOWN

        // Let numeric keys reach focused text inputs (credentials, search, server URLs) first
        if (keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9) {
            if (super.dispatchKeyEvent(event)) {
                return true
            }
            if (isDown && sportsViewModel.isAuthenticated.value) {
                val num = keyCode - KeyEvent.KEYCODE_0
                val deviceType = detectDeviceType(event)
                val devName = event.device?.name ?: "Hardware Input"
                sportsViewModel.recordInputEvent(deviceType, devName, "KEY_$num", "Tune Channel #$num")
                sportsViewModel.tuneToChannelNumber(num)
                return true
            }
            return false
        }

        // Map Gamepad Button A / Select to DPAD_CENTER so it activates focused Compose buttons & cards
        if (keyCode == KeyEvent.KEYCODE_BUTTON_A || keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) {
            if (isDown) {
                val deviceType = detectDeviceType(event)
                val devName = event.device?.name ?: "Hardware Input"
                sportsViewModel.recordInputEvent(deviceType, devName, "BUTTON_A", "Select / Activate")
            }
            val dpadCenterEvent = KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                KeyEvent.KEYCODE_DPAD_CENTER,
                event.repeatCount,
                event.metaState,
                event.deviceId,
                event.scanCode,
                event.flags,
                InputDevice.SOURCE_DPAD or InputDevice.SOURCE_KEYBOARD
            )
            return super.dispatchKeyEvent(dpadCenterEvent)
        }

        // Never swallow TV OK / Select / Enter / Space / D-pad keys! Pass directly to Compose focus/click system
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
            keyCode == KeyEvent.KEYCODE_SPACE
        ) {
            if (isDown && keyCode != KeyEvent.KEYCODE_SPACE) {
                val deviceType = detectDeviceType(event)
                val devName = event.device?.name ?: "Hardware Input"
                sportsViewModel.recordInputEvent(deviceType, devName, "OK / SELECT", "Activate Focused Control")
            }
            return super.dispatchKeyEvent(event)
        }

        if (keyCode == KeyEvent.KEYCODE_DPAD_UP ||
            keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
            keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
            keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
        ) {
            if (isDown) {
                val deviceType = detectDeviceType(event)
                val devName = event.device?.name ?: "Hardware Input"
                val dir = when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> "DPAD_UP"
                    KeyEvent.KEYCODE_DPAD_DOWN -> "DPAD_DOWN"
                    KeyEvent.KEYCODE_DPAD_LEFT -> "DPAD_LEFT"
                    else -> "DPAD_RIGHT"
                }
                sportsViewModel.recordInputEvent(deviceType, devName, dir, "Navigate Focus")
            }
            return super.dispatchKeyEvent(event)
        }

        if (isDown) {
            val handled = handleHardwareKeyEvent(event)
            if (handled) return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val handled = handleHardwareMotionEvent(event)
        if (handled) return true
        return super.onGenericMotionEvent(event)
    }

    private fun detectDeviceType(event: KeyEvent): String {
        val device = event.device
        val source = event.source
        val isGamepad = (source and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD) ||
                (source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK)
        val isDpad = (source and InputDevice.SOURCE_DPAD == InputDevice.SOURCE_DPAD)
        return when {
            isGamepad -> "🎮 Gamepad"
            device?.name?.contains("Remote", ignoreCase = true) == true ||
                    device?.name?.contains("BT", ignoreCase = true) == true ||
                    device?.name?.contains("BLE", ignoreCase = true) == true -> "📱 BT Remote"
            isDpad -> "📺 TV Remote"
            else -> "📺 TV Remote"
        }
    }

    private fun handleHardwareKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val deviceType = detectDeviceType(event)
        val devName = event.device?.name ?: "Hardware Input"

        when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "BACK / B", "Back Navigation")
                if (sportsViewModel.showControlsDialog.value) {
                    sportsViewModel.setControlsDialogVisible(false)
                    return true
                }
                if (sportsViewModel.playerState.value.showQualityDialog) {
                    sportsViewModel.setQualityDialogVisible(false)
                    return true
                }
                if (sportsViewModel.playerState.value.isFullscreen) {
                    sportsViewModel.setFullscreen(false)
                    return true
                }
                if (sportsViewModel.activeTab.value != MainTab.CHANNELS) {
                    sportsViewModel.setActiveTab(MainTab.CHANNELS)
                    return true
                }
                return false
            }
            KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_PROG_GREEN -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "ASPECT_RATIO", "Cycle Aspect Ratio")
                sportsViewModel.cycleAspectRatio()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_PROG_YELLOW -> {
                val chId = sportsViewModel.playerState.value.currentChannel?.id
                if (chId != null) {
                    sportsViewModel.recordInputEvent(deviceType, devName, "FAVORITE", "Toggle Favorite")
                    sportsViewModel.toggleFavorite(chId)
                    return true
                }
            }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "PREV_CHANNEL", "Tune Previous Channel")
                sportsViewModel.previousChannel()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_MEDIA_NEXT -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "NEXT_CHANNEL", "Tune Next Channel")
                sportsViewModel.nextChannel()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L2 -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "PREV_SERVER", "Previous Streaming Server")
                sportsViewModel.previousServer()
                return true
            }
            KeyEvent.KEYCODE_PROG_RED, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "NEXT_SERVER", "Switch Streaming Server")
                sportsViewModel.nextServer()
                return true
            }
            KeyEvent.KEYCODE_PROG_BLUE, KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "CONTROLS_CENTER", "Open Controls Hub")
                sportsViewModel.toggleControlsDialog()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "PLAY_PAUSE", "Toggle Play / Pause")
                val isPlaying = sportsViewModel.playerState.value.isPlaying
                sportsViewModel.setPlaying(!isPlaying)
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "MEDIA_PLAY", "Resume Stream")
                sportsViewModel.setPlaying(true)
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                sportsViewModel.recordInputEvent(deviceType, devName, "MEDIA_PAUSE", "Pause Stream")
                sportsViewModel.setPlaying(false)
                return true
            }
        }
        return false
    }

    private fun dispatchSyntheticDpad(keyCode: Int, label: String) {
        val now = android.os.SystemClock.uptimeMillis()
        val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, 0, -1, 0, 0, InputDevice.SOURCE_DPAD)
        val up = KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, 0, -1, 0, 0, InputDevice.SOURCE_DPAD)
        sportsViewModel.recordInputEvent("🎮 Gamepad", "Stick / D-Pad", label, "Navigate Buttons")
        super.dispatchKeyEvent(down)
        super.dispatchKeyEvent(up)
    }

    private fun handleHardwareMotionEvent(event: MotionEvent): Boolean {
        val source = event.source

        // Allow Mouse scroll wheel to pass through cleanly so lists/pages scroll normally
        if (event.action == MotionEvent.ACTION_SCROLL) {
            val now = System.currentTimeMillis()
            if (now - lastScrollTime > 200) {
                lastScrollTime = now
                val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                if (vScroll != 0f) {
                    val dir = if (vScroll > 0) "SCROLL_UP" else "SCROLL_DOWN"
                    sportsViewModel.recordInputEvent("🖱️ Mouse", "Scroll Wheel", dir, "Scroll List")
                }
            }
            return false
        }

        // Convert Gamepad D-pad (HAT) & Left Analog Stick into standard DPAD focus navigation
        // so the user can move between and click EVERY button with a controller!
        val isJoystick = (source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK) ||
                (source and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD)
        if (isJoystick && event.action == MotionEvent.ACTION_MOVE) {
            val now = System.currentTimeMillis()
            if (now - lastScrollTime > 220) {
                val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
                val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
                val joyY = event.getAxisValue(MotionEvent.AXIS_Y)
                val joyX = event.getAxisValue(MotionEvent.AXIS_X)

                when {
                    hatY < -0.5f || joyY < -0.5f -> {
                        lastScrollTime = now
                        dispatchSyntheticDpad(KeyEvent.KEYCODE_DPAD_UP, "ANALOG_UP")
                        return true
                    }
                    hatY > 0.5f || joyY > 0.5f -> {
                        lastScrollTime = now
                        dispatchSyntheticDpad(KeyEvent.KEYCODE_DPAD_DOWN, "ANALOG_DOWN")
                        return true
                    }
                    hatX > 0.5f || joyX > 0.5f -> {
                        lastScrollTime = now
                        dispatchSyntheticDpad(KeyEvent.KEYCODE_DPAD_RIGHT, "ANALOG_RIGHT")
                        return true
                    }
                    hatX < -0.5f || joyX < -0.5f -> {
                        lastScrollTime = now
                        dispatchSyntheticDpad(KeyEvent.KEYCODE_DPAD_LEFT, "ANALOG_LEFT")
                        return true
                    }
                }
            }
        }
        return false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(sportsViewModel: SportsViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity

    val playerState by sportsViewModel.playerState.collectAsStateWithLifecycle()
    val isAuthenticated by sportsViewModel.isAuthenticated.collectAsStateWithLifecycle()
    val appLanguage by sportsViewModel.appLanguage.collectAsStateWithLifecycle()
    val activeTab by sportsViewModel.activeTab.collectAsStateWithLifecycle()
    val channels by sportsViewModel.filteredChannels.collectAsStateWithLifecycle()
    val allChannels by sportsViewModel.allChannels.collectAsStateWithLifecycle()
    val matches by sportsViewModel.matches.collectAsStateWithLifecycle()
    val isTestingServers by sportsViewModel.isTestingServers.collectAsStateWithLifecycle()
    val selectedCategory by sportsViewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by sportsViewModel.searchQuery.collectAsStateWithLifecycle()
    val showControlsDialog by sportsViewModel.showControlsDialog.collectAsStateWithLifecycle()
    val lastInputEvent by sportsViewModel.lastInputEvent.collectAsStateWithLifecycle()
    val inputHistory by sportsViewModel.inputHistory.collectAsStateWithLifecycle()
    val isTvMode by sportsViewModel.isTvModeEnabled.collectAsStateWithLifecycle()
    val account by sportsViewModel.account.collectAsStateWithLifecycle()
    val isRefreshingFromXtream by sportsViewModel.isRefreshingFromXtream.collectAsStateWithLifecycle()
    val isRefreshingMatches by sportsViewModel.isRefreshingMatches.collectAsStateWithLifecycle()
    val matchesLastUpdatedMs by sportsViewModel.matchesLastUpdatedMs.collectAsStateWithLifecycle()
    val matchesError by sportsViewModel.matchesError.collectAsStateWithLifecycle()

    // Request Nearby Devices (BLUETOOTH_CONNECT) & Location permissions immediately on app open
    val coroutineScope = rememberCoroutineScope()
    var hasRequestedStartupPermissions by rememberSaveable { mutableStateOf(false) }
    val startupPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            LocationTimeZoneHelper.hasLocationPermission(context)
        if (locationGranted) {
            coroutineScope.launch {
                LocationTimeZoneHelper.resolveFromDeviceLocation(context)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasRequestedStartupPermissions) {
            hasRequestedStartupPermissions = true
            val permissionsToRequest = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                }
                if (!LocationTimeZoneHelper.hasLocationPermission(context)) {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            }
            if (permissionsToRequest.isNotEmpty()) {
                startupPermissionsLauncher.launch(permissionsToRequest.toTypedArray())
            } else if (LocationTimeZoneHelper.hasLocationPermission(context)) {
                LocationTimeZoneHelper.resolveFromDeviceLocation(context)
            }
        }
    }

    // Fullscreen system bars management
    LaunchedEffect(playerState.isFullscreen) {
        if (activity != null) {
            val window = activity.window
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (playerState.isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Reset orientation on dispose
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // BackHandler: exit fullscreen if active, close controls dialog, or return to Channels tab
    BackHandler(enabled = playerState.isFullscreen || showControlsDialog || activeTab != MainTab.CHANNELS) {
        if (showControlsDialog) {
            sportsViewModel.setControlsDialogVisible(false)
        } else if (playerState.isFullscreen) {
            sportsViewModel.setFullscreen(false)
        } else if (activeTab != MainTab.CHANNELS) {
            sportsViewModel.setActiveTab(MainTab.CHANNELS)
        }
    }

    val isArabic = appLanguage == AppLanguage.ARABIC
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        if (!isAuthenticated) {
            LoginScreen(
                initialUsername = sportsViewModel.savedUsername,
                initialPassword = sportsViewModel.savedPassword,
                isArabic = isArabic,
                onToggleLanguage = { sportsViewModel.toggleLanguage() },
                onSignIn = { u, p, cb -> sportsViewModel.authenticateUser(u, p, cb) },
                modifier = Modifier.fillMaxSize()
            )
        } else if (playerState.isFullscreen) {
            // Pure Fullscreen Player
            BeinVideoPlayer(
                channel = playerState.currentChannel,
                currentServer = playerState.currentServer,
                isPlaying = playerState.isPlaying,
                isFullscreen = true,
                aspectRatioMode = playerState.aspectRatio,
                audioTrack = playerState.selectedAudioTrack,
                streamQuality = playerState.streamQuality,
                autoAdaptedQuality = playerState.autoAdaptedQuality,
                onTogglePlay = { sportsViewModel.setPlaying(it) },
                onToggleFullscreen = { sportsViewModel.toggleFullscreen() },
                onSelectServer = { sportsViewModel.selectServer(it) },
                onCycleAspectRatio = { sportsViewModel.cycleAspectRatio() },
                onFailover = { sportsViewModel.failoverToNextServer() },
                onOpenQualitySelector = { sportsViewModel.setQualityDialogVisible(true) },
                isTvMode = isTvMode,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 560.dp

                Scaffold(
                    topBar = {
                        TopBeinHeader(
                            compact = isLandscapeSplit,
                            appLanguage = appLanguage,
                            onToggleLanguage = { sportsViewModel.toggleLanguage() },
                            onOpenControlsHub = { sportsViewModel.setControlsDialogVisible(true) }
                        )
                    },
                    bottomBar = {
                        if (!isLandscapeSplit) {
                            BottomBeinNavBar(
                                activeTab = activeTab,
                                appLanguage = appLanguage,
                                onTabSelected = { sportsViewModel.setActiveTab(it) }
                            )
                        }
                    },
                    containerColor = BeinBackground,
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    if (isLandscapeSplit) {
                        // Landscape Split Layout (Tablet, Android TV, Chromebook):
                        // NavigationRail on far left + Categories & Channels on Left + Video Player on Right
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .testTag("landscape_split_layout")
                        ) {
                            BeinNavigationRail(
                                activeTab = activeTab,
                                appLanguage = appLanguage,
                                onTabSelected = { sportsViewModel.setActiveTab(it) }
                            )

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(BeinBorder)
                        )

                        // LEFT PANE: Channels + Categories (or active tab content)
                        Box(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight()
                                .testTag("landscape_channels_categories_pane")
                        ) {
                            MainTabContent(
                                activeTab = activeTab,
                                channels = channels,
                                allChannels = allChannels,
                                matches = matches,
                                playerState = playerState,
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                account = account,
                                isTestingServers = isTestingServers,
                                isRefreshingFromXtream = isRefreshingFromXtream,
                                isRefreshingMatches = isRefreshingMatches,
                                matchesLastUpdatedMs = matchesLastUpdatedMs,
                                matchesError = matchesError,
                                sportsViewModel = sportsViewModel
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(BeinBorder)
                        )

                        // RIGHT PANE: Video Player Screen + Quick Stream Controls
                        LandscapeRightPlayerPane(
                            sportsViewModel = sportsViewModel,
                            playerState = playerState,
                            account = account,
                            isTvMode = isTvMode,
                            appLanguage = appLanguage,
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                                .testTag("landscape_player_pane")
                        )
                    }
                } else {
                    // Portrait / Compact Vertical Stacked Layout
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .testTag("portrait_stacked_layout")
                    ) {
                        // Top Live Video Player (shown when expanded and channel selected)
                        if (!playerState.isPlayerMinimized && playerState.currentChannel != null) {
                            BeinVideoPlayer(
                                channel = playerState.currentChannel,
                                currentServer = playerState.currentServer,
                                isPlaying = playerState.isPlaying,
                                isFullscreen = false,
                                aspectRatioMode = playerState.aspectRatio,
                                audioTrack = playerState.selectedAudioTrack,
                                streamQuality = playerState.streamQuality,
                                autoAdaptedQuality = playerState.autoAdaptedQuality,
                                onTogglePlay = { sportsViewModel.setPlaying(it) },
                                onToggleFullscreen = { sportsViewModel.toggleFullscreen() },
                                onSelectServer = { sportsViewModel.selectServer(it) },
                                onCycleAspectRatio = { sportsViewModel.cycleAspectRatio() },
                                onFailover = { sportsViewModel.failoverToNextServer() },
                                onOpenQualitySelector = { sportsViewModel.setQualityDialogVisible(true) },
                                onToggleMinimize = { sportsViewModel.setPlayerMinimized(true) },
                                isTvMode = isTvMode
                            )
                        }

                        // Main Tab Content (takes remaining space)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            MainTabContent(
                                activeTab = activeTab,
                                channels = channels,
                                allChannels = allChannels,
                                matches = matches,
                                playerState = playerState,
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                account = account,
                                isTestingServers = isTestingServers,
                                isRefreshingFromXtream = isRefreshingFromXtream,
                                isRefreshingMatches = isRefreshingMatches,
                                matchesLastUpdatedMs = matchesLastUpdatedMs,
                                matchesError = matchesError,
                                sportsViewModel = sportsViewModel
                            )
                        }

                        // Docked Mini-Player Bar when minimized and channel is selected
                        if (playerState.isPlayerMinimized && playerState.currentChannel != null) {
                            BeinMiniPlayerBar(
                                channel = playerState.currentChannel,
                                currentServer = playerState.currentServer,
                                isPlaying = playerState.isPlaying,
                                streamQuality = playerState.streamQuality,
                                autoAdaptedQuality = playerState.autoAdaptedQuality,
                                onTogglePlay = { sportsViewModel.setPlaying(it) },
                                onExpand = { sportsViewModel.setPlayerMinimized(false) },
                                onClose = {
                                    sportsViewModel.setPlaying(false)
                                    sportsViewModel.setPlayerMinimized(false)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

        // TV & Controls Authorization Dialog
        if (showControlsDialog) {
            TvControlsAuthorizationDialog(
                lastInputEvent = lastInputEvent,
                inputHistory = inputHistory,
                isTvMode = isTvMode,
                appLanguage = appLanguage,
                onToggleLanguage = { sportsViewModel.toggleLanguage() },
                onToggleTvMode = { sportsViewModel.toggleTvMode() },
                onSimulateInput = { dt, dn, k, a -> sportsViewModel.recordInputEvent(dt, dn, k, a) },
                onDismiss = { sportsViewModel.setControlsDialogVisible(false) }
            )
        }

        // Stream Quality & Internet Strength Dialog
        if (playerState.showQualityDialog) {
            com.example.ui.player.StreamQualityDialog(
                selectedQuality = playerState.streamQuality,
                autoAdaptedQuality = playerState.autoAdaptedQuality,
                networkSpeedInfo = playerState.networkSpeedInfo,
                onSelectQuality = { sportsViewModel.setStreamQuality(it) },
                onDismiss = { sportsViewModel.setQualityDialogVisible(false) }
            )
        }
    }
}

@Composable
fun MainTabContent(
    activeTab: MainTab,
    channels: List<Channel>,
    allChannels: List<Channel>,
    matches: List<LiveMatch>,
    playerState: PlayerUiState,
    selectedCategory: ChannelCategory,
    searchQuery: String,
    account: XtreamAccount,
    isTestingServers: Boolean,
    isRefreshingFromXtream: Boolean,
    isRefreshingMatches: Boolean,
    matchesLastUpdatedMs: Long = 0L,
    matchesError: String? = null,
    sportsViewModel: SportsViewModel
) {
    when (activeTab) {
        MainTab.CHANNELS, MainTab.FAVORITES -> {
            ChannelsScreen(
                channels = channels,
                selectedChannel = playerState.currentChannel,
                selectedServer = playerState.currentServer,
                selectedCategory = selectedCategory,
                searchQuery = searchQuery,
                account = account,
                isRefreshing = isRefreshingFromXtream,
                onRefreshXtream = { sportsViewModel.refreshChannelsFromXtream() },
                onCategorySelected = { sportsViewModel.setCategory(it) },
                onSearchChanged = { sportsViewModel.setSearchQuery(it) },
                onSelectChannel = { ch, srv -> sportsViewModel.selectChannel(ch, srv) },
                onToggleFavorite = { sportsViewModel.toggleFavorite(it) }
            )
        }
        MainTab.MATCHES -> {
            MatchesScreen(
                matches = matches,
                isRefreshing = isRefreshingMatches,
                lastUpdatedMs = matchesLastUpdatedMs,
                errorMessage = matchesError,
                onRefreshKooora = { sportsViewModel.refreshKoooraMatches() },
                onCheckAutoRefresh = { sportsViewModel.checkAndAutoRefreshMatches() },
                onWatchMatch = { targetChannelId ->
                    val ch = allChannels.find { it.id == targetChannelId }
                    if (ch != null) {
                        sportsViewModel.selectChannel(ch)
                        sportsViewModel.setActiveTab(MainTab.CHANNELS)
                    }
                }
            )
        }
    }
}

@Composable
fun LandscapeRightPlayerPane(
    sportsViewModel: SportsViewModel,
    playerState: PlayerUiState,
    account: XtreamAccount,
    isTvMode: Boolean = false,
    appLanguage: AppLanguage = AppLanguage.ARABIC,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentChannel = playerState.currentChannel

    BoxWithConstraints(
        modifier = modifier.background(BeinBackground)
    ) {
        val paneWidth = maxWidth
        val paneHeight = maxHeight
        val ideal16by9Height = (paneWidth - 24.dp) * 9f / 16f
        val maxAllowedHeight = (paneHeight * 0.76f).coerceAtLeast(160.dp)
        val playerHeight = ideal16by9Height.coerceAtMost(maxAllowedHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!playerState.isPlayerMinimized && currentChannel != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(playerHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, BeinBorder, RoundedCornerShape(16.dp))
                ) {
                    BeinVideoPlayer(
                        channel = currentChannel,
                        currentServer = playerState.currentServer,
                        isPlaying = playerState.isPlaying,
                        isFullscreen = false,
                        aspectRatioMode = playerState.aspectRatio,
                        audioTrack = playerState.selectedAudioTrack,
                        streamQuality = playerState.streamQuality,
                        autoAdaptedQuality = playerState.autoAdaptedQuality,
                        onTogglePlay = { sportsViewModel.setPlaying(it) },
                        onToggleFullscreen = { sportsViewModel.toggleFullscreen() },
                        onSelectServer = { sportsViewModel.selectServer(it) },
                        onCycleAspectRatio = { sportsViewModel.cycleAspectRatio() },
                        onFailover = { sportsViewModel.failoverToNextServer() },
                        onOpenQualitySelector = { sportsViewModel.setQualityDialogVisible(true) },
                        onToggleMinimize = { sportsViewModel.setPlayerMinimized(true) },
                        useParentSize = true,
                        isTvMode = isTvMode
                    )
                }

                // Active Channel Info & Quick TV/Tablet Controls below right-side player
                Surface(
                    color = BeinSurfaceCard,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (currentChannel.streamIcon.isNotBlank()) {
                                    AsyncImage(
                                        model = currentChannel.streamIcon,
                                        contentDescription = currentChannel.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BeinPurpleDark)
                                            .padding(3.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = BeinCrimson,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "LIVE",
                                                color = Color.White,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = currentChannel.name,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${currentChannel.nameAr} • ${playerState.currentServer?.name ?: "Server"} (${playerState.currentServer?.latencyMs ?: 32}ms)",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Copy M3U Link Button (48dp touch target + TV focus highlight)
                                var isCopyFocused by remember { mutableStateOf(false) }
                                Surface(
                                    color = if (isCopyFocused) BeinPurplePrimary else BeinPurpleDark,
                                    shape = RoundedCornerShape(10.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        if (isCopyFocused) 2.5.dp else 1.dp,
                                        if (isCopyFocused) BeinAmberVip else BeinAmberVip.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .onFocusChanged { isCopyFocused = it.isFocused }
                                        .clickable {
                                            val activeServer = playerState.currentServer ?: currentChannel.servers.firstOrNull()
                                            val m3uUrl = currentChannel.getWorkingM3uLink(
                                                serverUrl = account.serverUrl,
                                                user = account.username,
                                                pass = account.password,
                                                selectedServer = activeServer
                                            )
                                            val srvName = activeServer?.name ?: "Server 1"
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Channel M3U Link", m3uUrl))
                                            Toast.makeText(context, "Copied $srvName M3U link to clipboard", Toast.LENGTH_SHORT).show()
                                        }
                                        .testTag("landscape_player_copy_link")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Link",
                                            tint = if (isCopyFocused) Color.White else BeinAmberVip,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "copy link",
                                            color = if (isCopyFocused) Color.White else BeinAmberVip,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Play/Pause Quick Button (remote, controller & mouse friendly)
                                FocusableIconButton(
                                    onClick = { sportsViewModel.setPlaying(!playerState.isPlaying) },
                                    modifier = Modifier.testTag("landscape_play_pause_btn")
                                ) { isActive ->
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(BeinPurplePrimary)
                                            .border(
                                                width = if (isActive) 2.dp else 1.dp,
                                                color = if (isActive) BeinAmberVip else Color.White.copy(alpha = 0.3f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // Quality Quick Button (remote, controller & mouse friendly)
                                FocusableIconButton(
                                    onClick = { sportsViewModel.setQualityDialogVisible(true) },
                                    modifier = Modifier.testTag("landscape_quality_btn")
                                ) { isActive ->
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (isActive) BeinPurplePrimary else BeinPurpleDark)
                                            .border(
                                                width = if (isActive) 2.dp else 1.dp,
                                                color = if (isActive) BeinAmberVip else BeinBorder,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = "Stream Quality",
                                            tint = if (isActive) Color.White else BeinEmeraldLive,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Fullscreen Quick Button (remote, controller & mouse friendly)
                                FocusableIconButton(
                                    onClick = { sportsViewModel.toggleFullscreen() },
                                    modifier = Modifier.testTag("landscape_fullscreen_btn")
                                ) { isActive ->
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (isActive) BeinPurplePrimary else BeinPurpleDark)
                                            .border(
                                                width = if (isActive) 2.dp else 1.dp,
                                                color = if (isActive) BeinAmberVip else BeinBorder,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fullscreen,
                                            contentDescription = "Fullscreen",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Server Selector Row
                        if (currentChannel.servers.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(currentChannel.servers, key = { it.id }) { server ->
                                    val isSelected = server.id == playerState.currentServer?.id
                                    Surface(
                                        color = if (isSelected) BeinPurplePrimary else BeinPurpleDark,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .universalClickable(
                                                shape = RoundedCornerShape(12.dp),
                                                focusedBorderColor = BeinAmberVip,
                                                baseBorderColor = if (isSelected) Color.White.copy(alpha = 0.8f) else BeinBorder,
                                                baseBorderWidth = 1.dp,
                                                focusedBorderWidth = 2.5.dp,
                                                onClick = { sportsViewModel.selectServer(server) }
                                            )
                                            .testTag("landscape_server_chip_${server.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) Color.White else Color(server.status.colorHex)
                                                    )
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${server.name} • ${server.latencyMs}ms",
                                                color = if (isSelected) Color.White else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (currentChannel != null) {
                // Minimized state inside right pane
                BeinMiniPlayerBar(
                    channel = currentChannel,
                    currentServer = playerState.currentServer,
                    isPlaying = playerState.isPlaying,
                    streamQuality = playerState.streamQuality,
                    autoAdaptedQuality = playerState.autoAdaptedQuality,
                    onTogglePlay = { sportsViewModel.setPlaying(it) },
                    onExpand = { sportsViewModel.setPlayerMinimized(false) },
                    onClose = {
                        sportsViewModel.setPlaying(false)
                        sportsViewModel.setPlayerMinimized(false)
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(playerHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BeinSurfaceCard)
                        .border(1.dp, BeinBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (appLanguage == AppLanguage.ARABIC) "اختر قناة من القائمة لبدء المشاهدة" else "Select a channel on the left to start watching",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun TopBeinHeader(
    compact: Boolean = false,
    appLanguage: AppLanguage = AppLanguage.ARABIC,
    onToggleLanguage: () -> Unit = {},
    onOpenControlsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BeinBackground,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Brand Logo & Title (clickable with mouse/remote/controller to open controls dialog)
            val brandShape = RoundedCornerShape(10.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .universalClickable(
                        shape = brandShape,
                        focusedBorderColor = BeinAmberVip,
                        focusedBorderWidth = 1.5.dp,
                        onClick = onOpenControlsHub
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("top_brand_controls_btn")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier
                        .size(if (compact) 32.dp else 38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, BeinAmberVip.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ChannelSINO",
                            color = TextPrimary,
                            fontSize = if (compact) 14.sp else 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(BeinEmeraldLive.copy(alpha = 0.2f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (appLanguage == AppLanguage.ARABIC) "نشط" else "ACTIVE",
                                color = BeinEmeraldLive,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (!compact) {
                        Text(
                            text = if (appLanguage == AppLanguage.ARABIC) "شبكة بث رياضية فائقة السرعة • سيرفرات VIP" else "High-Speed Live Networks • VIP Multi-Server",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Right side: Language Pill + Authorized Controls Pill + Sign Out
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Language Switcher Pill (Arabic / English)
                var isLangPillFocused by remember { mutableStateOf(false) }
                val langInteraction = remember { MutableInteractionSource() }
                val isLangHovered by langInteraction.collectIsHoveredAsState()
                val langActive = isLangPillFocused || isLangHovered
                Surface(
                    color = if (langActive) BeinPurplePrimary else BeinPurpleDark,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .universalClickable(
                            shape = RoundedCornerShape(12.dp),
                            focusedBorderColor = BeinAmberVip,
                            baseBorderColor = BeinAmberVip.copy(alpha = 0.5f),
                            baseBorderWidth = 1.dp,
                            interactionSource = langInteraction,
                            onClick = onToggleLanguage
                        )
                        .onFocusChanged { isLangPillFocused = it.isFocused }
                        .testTag("top_language_toggle_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (appLanguage == AppLanguage.ARABIC) "🌐 EN" else "🌐 عربي",
                            color = if (langActive) Color.White else BeinAmberVip,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // TV • BT Remote • Gamepad • Mouse Authorized badge
                var isAuthPillFocused by remember { mutableStateOf(false) }
                val authInteraction = remember { MutableInteractionSource() }
                val isAuthHovered by authInteraction.collectIsHoveredAsState()
                val authActive = isAuthPillFocused || isAuthHovered
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .background(if (authActive) BeinPurplePrimary else BeinPurpleDark, RoundedCornerShape(12.dp))
                        .universalClickable(
                            shape = RoundedCornerShape(12.dp),
                            focusedBorderColor = BeinAmberVip,
                            baseBorderColor = BeinAmberVip.copy(alpha = 0.45f),
                            baseBorderWidth = 1.dp,
                            interactionSource = authInteraction,
                            onClick = onOpenControlsHub
                        )
                        .onFocusChanged { isAuthPillFocused = it.isFocused }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("top_controls_status_pill")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📺🎮🖱️", fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "AUTH",
                            color = if (authActive) Color.White else BeinEmeraldLive,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BeinNavigationRail(
    activeTab: MainTab,
    appLanguage: AppLanguage = AppLanguage.ARABIC,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        containerColor = BeinSurface,
        contentColor = TextPrimary,
        modifier = modifier
            .fillMaxHeight()
            .width(74.dp)
            .testTag("landscape_navigation_rail")
    ) {
        val items = listOf(
            Triple(MainTab.CHANNELS, Icons.Default.Tv, Icons.Outlined.Tv),
            Triple(MainTab.MATCHES, Icons.Default.SportsSoccer, Icons.Outlined.SportsSoccer),
            Triple(MainTab.FAVORITES, Icons.Default.Favorite, Icons.Outlined.FavoriteBorder)
        )

        Spacer(modifier = Modifier.height(8.dp))
        items.forEach { (tab, filledIcon, outlinedIcon) ->
            val isSelected = tab == activeTab
            NavigationRailItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlinedIcon,
                        contentDescription = if (appLanguage == AppLanguage.ARABIC) tab.titleAr else tab.title
                    )
                },
                label = {
                    Text(
                        text = if (appLanguage == AppLanguage.ARABIC) tab.titleAr else tab.title.substringBefore(" "),
                        fontSize = 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = BeinPurplePrimary,
                    indicatorColor = BeinPurplePrimary,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
fun BottomBeinNavBar(
    activeTab: MainTab,
    appLanguage: AppLanguage = AppLanguage.ARABIC,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        containerColor = BeinSurface,
        tonalElevation = 8.dp,
        modifier = modifier
            .navigationBarsPadding()
            .testTag("bottom_navigation_bar")
    ) {
        val items = listOf(
            Triple(MainTab.CHANNELS, Icons.Default.Tv, Icons.Outlined.Tv),
            Triple(MainTab.MATCHES, Icons.Default.SportsSoccer, Icons.Outlined.SportsSoccer),
            Triple(MainTab.FAVORITES, Icons.Default.Favorite, Icons.Outlined.FavoriteBorder)
        )

        items.forEach { (tab, filledIcon, outlinedIcon) ->
            val isSelected = tab == activeTab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlinedIcon,
                        contentDescription = if (appLanguage == AppLanguage.ARABIC) tab.titleAr else tab.title
                    )
                },
                label = {
                    Text(
                        text = if (appLanguage == AppLanguage.ARABIC) tab.titleAr else tab.title,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = BeinPurplePrimary,
                    indicatorColor = BeinPurplePrimary,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

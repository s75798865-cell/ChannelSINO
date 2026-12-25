package com.example.ui.viewmodel

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.InputEventLog
import com.example.data.model.LiveMatch
import com.example.data.model.NetworkQualityTier
import com.example.data.model.NetworkSpeedInfo
import com.example.data.model.ServerSource
import com.example.data.model.StreamQuality
import com.example.data.model.XtreamAccount
import com.example.data.repository.SportsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppLanguage(val code: String, val label: String, val labelAr: String) {
    ARABIC("ar", "العربية", "عربي"),
    ENGLISH("en", "English", "EN")
}

enum class MainTab(val title: String, val titleAr: String) {
    CHANNELS("Channels", "القنوات"),
    MATCHES("Live Matches", "المباريات"),
    FAVORITES("Favorites", "المفضلة")
}

enum class AspectRatioMode(val label: String) {
    FIT("16:9 Fit"),
    ZOOM("Zoomed"),
    FILL("Full Fill")
}

data class PlayerUiState(
    val currentChannel: Channel? = null,
    val currentServer: ServerSource? = null,
    val isPlaying: Boolean = true,
    val isBuffering: Boolean = false,
    val errorMessage: String? = null,
    val isFullscreen: Boolean = false,
    val isPlayerMinimized: Boolean = false,
    val aspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val streamQuality: StreamQuality = StreamQuality.AUTO,
    val autoAdaptedQuality: StreamQuality = StreamQuality.FHD_1080P,
    val networkSpeedInfo: NetworkSpeedInfo = NetworkSpeedInfo(),
    val showQualityDialog: Boolean = false,
    val selectedAudioTrack: String = "Arabic (عصام الشوالي)",
    val showControls: Boolean = true
)

class SportsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository: SportsRepository = SportsRepository(application.applicationContext)

    val account: StateFlow<XtreamAccount> = repository.account
    val allChannels: StateFlow<List<Channel>> = repository.channels
    val matches: StateFlow<List<LiveMatch>> = repository.matches
    val isTestingServers: StateFlow<Boolean> = repository.isTestingServers
    val isRefreshingFromXtream: StateFlow<Boolean> = repository.isRefreshingFromXtream
    val isRefreshingMatches: StateFlow<Boolean> = repository.isRefreshingMatches
    val matchesLastUpdatedMs: StateFlow<Long> = repository.matchesLastUpdatedMs
    val matchesError: StateFlow<String?> = repository.matchesError

    fun refreshKoooraMatches() {
        viewModelScope.launch {
            repository.fetchKoooraMatches()
        }
    }

    fun checkAndAutoRefreshMatches() {
        if (repository.shouldAutoRefreshMatches()) {
            viewModelScope.launch {
                repository.fetchKoooraMatches()
            }
        }
    }

    private val _selectedCategory = MutableStateFlow(ChannelCategory.ALL)
    val selectedCategory: StateFlow<ChannelCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.CHANNELS)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _showControlsDialog = MutableStateFlow(false)
    val showControlsDialog: StateFlow<Boolean> = _showControlsDialog.asStateFlow()

    private val isRunningOnTvHardware: Boolean = run {
        val uiModeManager = application.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTvUiMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = application.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        isTvUiMode || hasLeanback
    }

    private val _isTvModeEnabled = MutableStateFlow(isRunningOnTvHardware)
    val isTvModeEnabled: StateFlow<Boolean> = _isTvModeEnabled.asStateFlow()

    private val authPrefs: SharedPreferences = application.getSharedPreferences("auth_credentials_prefs", Context.MODE_PRIVATE)

    companion object {
        const val PREF_KEY_IS_LOGGED_IN = "is_logged_in"
        const val PREF_KEY_SAVED_USERNAME = "saved_username"
        const val PREF_KEY_SAVED_PASSWORD = "saved_password"
        const val PREF_KEY_AUTH_METHOD = "auth_method"
        const val PREF_KEY_USER_TITLE = "user_title"
        const val PREF_KEY_APP_LANGUAGE = "app_language"
        const val REQUIRED_USERNAME = "3143964631211525"
        const val REQUIRED_PASSWORD = "8147257234"
        const val SECOND_SERVER_URL = "http://sans7.org:88"
        const val SECOND_SERVER_USER = "02000837902790"
        const val SECOND_SERVER_PASS = "Pte2H1nnfQdOCJ9"
        const val SECOND_SERVER_USER_ALT = "4880131147"
        const val SECOND_SERVER_PASS_ALT = "8510425718"
    }

    val savedUsername: String
        get() = authPrefs.getString(PREF_KEY_SAVED_USERNAME, "") ?: ""

    val savedPassword: String
        get() = authPrefs.getString(PREF_KEY_SAVED_PASSWORD, "") ?: ""

    private val _authenticatedUserTitle = MutableStateFlow(
        authPrefs.getString(PREF_KEY_USER_TITLE, "VIP Member") ?: "VIP Member"
    )
    val authenticatedUserTitle: StateFlow<String> = _authenticatedUserTitle.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        if (authPrefs.getString(PREF_KEY_APP_LANGUAGE, "ar") == "en") AppLanguage.ENGLISH else AppLanguage.ARABIC
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        _appLanguage.value = language
        authPrefs.edit().putString(PREF_KEY_APP_LANGUAGE, language.code).apply()
    }

    fun toggleLanguage() {
        val next = if (_appLanguage.value == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
        setLanguage(next)
    }

    private val hasSavedLogin: Boolean =
        authPrefs.getBoolean(PREF_KEY_IS_LOGGED_IN, false) &&
            isValidXtreamCredentials(savedUsername, savedPassword)

    private val _isAuthenticated = MutableStateFlow(hasSavedLogin)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private fun isValidXtreamCredentials(user: String, pass: String): Boolean {
        val u = user.trim()
        val p = pass.trim()
        return (u == REQUIRED_USERNAME && p == REQUIRED_PASSWORD) ||
            (u == SECOND_SERVER_USER && p == SECOND_SERVER_PASS)
    }

    private fun serverUrlForCredentials(user: String): String =
        if (user.trim() == REQUIRED_USERNAME) "http://99gopro.org:8080" else SECOND_SERVER_URL

    private val _lastInputEvent = MutableStateFlow<InputEventLog?>(null)
    val lastInputEvent: StateFlow<InputEventLog?> = _lastInputEvent.asStateFlow()

    private val _inputHistory = MutableStateFlow<List<InputEventLog>>(emptyList())
    val inputHistory: StateFlow<List<InputEventLog>> = _inputHistory.asStateFlow()

    // Filtered channels based on category, search query, and tab
    val filteredChannels: StateFlow<List<Channel>> = combine(
        allChannels,
        _selectedCategory,
        _searchQuery,
        _activeTab
    ) { channels, category, query, tab ->
        var list = channels
        if (tab == MainTab.FAVORITES) {
            list = list.filter { it.isFavorite }
        }
        if (category != ChannelCategory.ALL) {
            list = list.filter { it.category == category }
        }
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter {
                it.name.lowercase().contains(q) ||
                it.nameAr.contains(q) ||
                it.currentShow.lowercase().contains(q) ||
                it.currentShowAr.contains(q) ||
                it.number.toString() == q
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Auto-select beIN SPORTS 1 HD by default
        viewModelScope.launch {
            allChannels.collect { channels ->
                if (_playerState.value.currentChannel == null && channels.isNotEmpty()) {
                    val defaultChannel = channels.find {
                        it.name.contains("beIN SPORTS 1", ignoreCase = true) ||
                        it.name.contains("beIN 1", ignoreCase = true) ||
                        it.id == "thmanyah_sports_1"
                    } ?: channels.first()
                    _playerState.value = _playerState.value.copy(
                        currentChannel = defaultChannel,
                        currentServer = defaultChannel.servers.firstOrNull(),
                        isPlaying = _isAuthenticated.value
                    )
                }
            }
        }

        // Silently restore saved Xtream server session if user already logged in before
        if (hasSavedLogin) {
            val u = savedUsername
            val p = savedPassword
            viewModelScope.launch {
                signInWithXtream(serverUrlForCredentials(u), u, p)
            }
        }

        // Automatically fetch Today & Tomorrow matches on launch and refresh on day rollover
        viewModelScope.launch {
            repository.fetchKoooraMatches()
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                if (repository.shouldAutoRefreshMatches()) {
                    repository.fetchKoooraMatches()
                }
            }
        }
    }

    fun selectChannel(channel: Channel, server: ServerSource? = null) {
        val targetServer = server ?: channel.servers.firstOrNull()
        _playerState.value = _playerState.value.copy(
            currentChannel = channel,
            currentServer = targetServer,
            isPlaying = true,
            isBuffering = false,
            errorMessage = null,
            isPlayerMinimized = false
        )
    }

    fun setPlayerMinimized(minimized: Boolean) {
        _playerState.value = _playerState.value.copy(isPlayerMinimized = minimized)
    }

    fun togglePlayerMinimized() {
        _playerState.value = _playerState.value.copy(isPlayerMinimized = !_playerState.value.isPlayerMinimized)
    }

    fun selectServer(server: ServerSource) {
        _playerState.value = _playerState.value.copy(
            currentServer = server,
            isPlaying = true,
            isBuffering = false,
            errorMessage = null
        )
    }

    fun setPlaying(playing: Boolean) {
        _playerState.value = _playerState.value.copy(isPlaying = playing)
    }

    fun setBuffering(buffering: Boolean) {
        _playerState.value = _playerState.value.copy(isBuffering = buffering)
    }

    fun setPlayerError(message: String?) {
        _playerState.value = _playerState.value.copy(errorMessage = message)
    }

    fun toggleFullscreen() {
        _playerState.value = _playerState.value.copy(
            isFullscreen = !_playerState.value.isFullscreen
        )
    }

    fun setFullscreen(fullscreen: Boolean) {
        _playerState.value = _playerState.value.copy(isFullscreen = fullscreen)
    }

    fun cycleAspectRatio() {
        val current = _playerState.value.aspectRatio
        val next = when (current) {
            AspectRatioMode.FIT -> AspectRatioMode.ZOOM
            AspectRatioMode.ZOOM -> AspectRatioMode.FILL
            AspectRatioMode.FILL -> AspectRatioMode.FIT
        }
        _playerState.value = _playerState.value.copy(aspectRatio = next)
    }

    fun setAudioTrack(track: String) {
        _playerState.value = _playerState.value.copy(selectedAudioTrack = track)
    }

    fun measureNetworkStrength(): NetworkSpeedInfo {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNetwork)

        val connType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi (High Speed)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Gigabit Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular (5G/LTE)"
            else -> "Active Network"
        }

        val downstreamKbps = caps?.linkDownstreamBandwidthKbps ?: 48000
        val speedMbps = (downstreamKbps / 1000.0).coerceIn(2.0, 150.0)
        val activeLatency = _playerState.value.currentServer?.latencyMs ?: 32

        val tier = when {
            caps == null -> NetworkQualityTier.WEAK
            speedMbps >= 25.0 && activeLatency <= 65 -> NetworkQualityTier.EXCELLENT
            speedMbps >= 10.0 && activeLatency <= 120 -> NetworkQualityTier.GOOD
            speedMbps >= 4.0 && activeLatency <= 250 -> NetworkQualityTier.MODERATE
            else -> NetworkQualityTier.WEAK
        }

        val recommended = when (tier) {
            NetworkQualityTier.EXCELLENT -> {
                if (_playerState.value.currentChannel?.resolutionBadge?.contains("4K", ignoreCase = true) == true) {
                    StreamQuality.UHD_4K
                } else {
                    StreamQuality.FHD_1080P
                }
            }
            NetworkQualityTier.GOOD -> StreamQuality.FHD_1080P
            NetworkQualityTier.MODERATE -> StreamQuality.HD_720P
            NetworkQualityTier.WEAK -> StreamQuality.SD_480P
        }

        return NetworkSpeedInfo(
            connectionType = connType,
            estimatedSpeedMbps = speedMbps,
            tier = tier,
            recommendedQuality = recommended,
            latencyMs = activeLatency
        )
    }

    fun setQualityDialogVisible(visible: Boolean) {
        if (visible) {
            val net = measureNetworkStrength()
            _playerState.value = _playerState.value.copy(
                showQualityDialog = true,
                networkSpeedInfo = net,
                autoAdaptedQuality = net.recommendedQuality
            )
        } else {
            _playerState.value = _playerState.value.copy(showQualityDialog = false)
        }
    }

    fun setStreamQuality(quality: StreamQuality) {
        val net = measureNetworkStrength()
        val adapted = net.recommendedQuality
        val effective = if (quality == StreamQuality.AUTO) adapted else quality

        // Match optimal server for current channel based on quality if possible
        val currentChannel = _playerState.value.currentChannel
        var targetServer = _playerState.value.currentServer
        if (currentChannel != null && currentChannel.servers.isNotEmpty()) {
            when (effective) {
                StreamQuality.UHD_4K -> {
                    targetServer = currentChannel.servers.find { it.quality.contains("4K", ignoreCase = true) }
                        ?: currentChannel.servers.firstOrNull()
                }
                StreamQuality.FHD_1080P -> {
                    targetServer = currentChannel.servers.find {
                        it.quality.contains("FHD", ignoreCase = true) || it.quality.contains("1080", ignoreCase = true)
                    } ?: currentChannel.servers.firstOrNull()
                }
                StreamQuality.HD_720P -> {
                    targetServer = currentChannel.servers.find {
                        it.quality.contains("HD", ignoreCase = true) && !it.quality.contains("FHD", ignoreCase = true)
                    } ?: currentChannel.servers.getOrNull(1)
                      ?: currentChannel.servers.firstOrNull()
                }
                StreamQuality.SD_480P -> {
                    targetServer = currentChannel.servers.find {
                        it.quality.contains("Edge", ignoreCase = true) || it.quality.contains("SD", ignoreCase = true)
                    } ?: currentChannel.servers.lastOrNull()
                }
                else -> {}
            }
        }

        _playerState.value = _playerState.value.copy(
            streamQuality = quality,
            autoAdaptedQuality = adapted,
            networkSpeedInfo = net,
            currentServer = targetServer ?: _playerState.value.currentServer,
            showQualityDialog = false
        )
    }

    private val _detectedInput = MutableStateFlow("📺 TV • 📱 BT Remote • 🎮 Gamepad Authorized")
    val detectedInput: StateFlow<String> = _detectedInput.asStateFlow()

    fun setDetectedInput(name: String) {
        _detectedInput.value = name
    }

    fun recordInputEvent(deviceType: String, deviceName: String, keyName: String, action: String) {
        val event = InputEventLog(
            deviceType = deviceType,
            deviceName = deviceName,
            keyName = keyName,
            actionDescription = action
        )
        _lastInputEvent.value = event
        _detectedInput.value = "$deviceType: $keyName ($action)"
        val currentList = _inputHistory.value.toMutableList()
        currentList.add(0, event)
        if (currentList.size > 20) {
            _inputHistory.value = currentList.take(20)
        } else {
            _inputHistory.value = currentList
        }
    }

    fun setControlsDialogVisible(visible: Boolean) {
        _showControlsDialog.value = visible
    }

    fun toggleControlsDialog() {
        _showControlsDialog.value = !_showControlsDialog.value
    }

    fun toggleTvMode() {
        _isTvModeEnabled.value = !_isTvModeEnabled.value
    }

    fun authenticateUser(username: String, pass: String, onResult: (Boolean, String) -> Unit) {
        val trimmedUser = username.trim()
        val trimmedPass = pass.trim()

        if (isValidXtreamCredentials(trimmedUser, trimmedPass)) {
            val accountTitle = "VIP Member: $trimmedUser"
            // Permanently persist login state & chosen Xtream credentials on this device
            authPrefs.edit()
                .putBoolean(PREF_KEY_IS_LOGGED_IN, true)
                .putString(PREF_KEY_SAVED_USERNAME, trimmedUser)
                .putString(PREF_KEY_SAVED_PASSWORD, trimmedPass)
                .putString(PREF_KEY_USER_TITLE, accountTitle)
                .commit()

            _authenticatedUserTitle.value = accountTitle
            _isAuthenticated.value = true
            _playerState.value = _playerState.value.copy(isPlaying = _playerState.value.currentChannel != null)

            val srvUrl = serverUrlForCredentials(trimmedUser)
            viewModelScope.launch {
                signInWithXtream(srvUrl, trimmedUser, trimmedPass)
            }
            val successMsg = if (_appLanguage.value == AppLanguage.ARABIC) {
                "تم تسجيل الدخول وحفظ بياناتك بنجاح"
            } else {
                "Sign in successful!"
            }
            onResult(true, successMsg)
        } else {
            val errorMsg = if (_appLanguage.value == AppLanguage.ARABIC) {
                "اسم المستخدم أو كلمة المرور غير صحيحة"
            } else {
                "Invalid username or password. Please try again."
            }
            onResult(false, errorMsg)
        }
    }

    fun signOut() {
        authPrefs.edit()
            .putBoolean(PREF_KEY_IS_LOGGED_IN, false)
            .remove(PREF_KEY_SAVED_USERNAME)
            .remove(PREF_KEY_SAVED_PASSWORD)
            .remove(PREF_KEY_AUTH_METHOD)
            .remove(PREF_KEY_USER_TITLE)
            .apply()
        _isAuthenticated.value = false
        _playerState.value = _playerState.value.copy(isPlaying = false)
    }

    /**
     * Generates a guaranteed working M3U link for any channel using channel information (streamId, account credentials)
     * Supports both Server 1 (99gopro.org) and Server 2 (amigo8k.org).
     */
    fun getChannelM3uLink(channel: Channel, server: ServerSource? = null): String {
        if (server != null) {
            return channel.getWorkingM3uLink(selectedServer = server)
        }
        val acc = account.value
        return channel.getWorkingM3uLink(acc.serverUrl, acc.username, acc.password)
    }

    fun getChannelSecondServerM3uLink(channel: Channel): String {
        return channel.getWorkingM3uLink(serverIndex = 1)
    }

    fun tuneToChannelNumber(num: Int) {
        val list = allChannels.value
        val channel = list.find { it.number == num } ?: if (num in 1..list.size) list[num - 1] else null
        if (channel != null) {
            selectChannel(channel)
        }
    }

    fun nextChannel() {
        val current = _playerState.value.currentChannel ?: return
        val list = filteredChannels.value.ifEmpty { allChannels.value }
        val index = list.indexOfFirst { it.id == current.id }
        if (index != -1 && index + 1 < list.size) {
            selectChannel(list[index + 1])
        } else if (list.isNotEmpty()) {
            selectChannel(list.first())
        }
    }

    fun previousChannel() {
        val current = _playerState.value.currentChannel ?: return
        val list = filteredChannels.value.ifEmpty { allChannels.value }
        val index = list.indexOfFirst { it.id == current.id }
        if (index > 0) {
            selectChannel(list[index - 1])
        } else if (list.isNotEmpty()) {
            selectChannel(list.last())
        }
    }

    fun nextServer() {
        failoverToNextServer()
    }

    fun previousServer() {
        val currentChannel = _playerState.value.currentChannel ?: return
        val currentServer = _playerState.value.currentServer ?: return
        val currentIndex = currentChannel.servers.indexOfFirst { it.id == currentServer.id }
        val prevServer = if (currentIndex > 0) {
            currentChannel.servers[currentIndex - 1]
        } else {
            currentChannel.servers.lastOrNull()
        }
        if (prevServer != null) {
            selectServer(prevServer)
        }
    }

    fun failoverToNextServer() {
        val currentChannel = _playerState.value.currentChannel ?: return
        val currentServer = _playerState.value.currentServer ?: return
        val currentIndex = currentChannel.servers.indexOfFirst { it.id == currentServer.id }
        val nextServer = if (currentIndex != -1 && currentIndex + 1 < currentChannel.servers.size) {
            currentChannel.servers[currentIndex + 1]
        } else {
            currentChannel.servers.firstOrNull()
        }

        if (nextServer != null && nextServer.id != currentServer.id) {
            selectServer(nextServer)
        }
    }

    fun setCategory(category: ChannelCategory) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setActiveTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun toggleFavorite(channelId: String) {
        repository.toggleFavorite(channelId)
    }

    fun testAllServers() {
        viewModelScope.launch {
            repository.testServerPings()
        }
    }

    fun refreshChannelsFromXtream(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val success = repository.refreshFromXtreamServer()
            if (success) {
                val currentCh = _playerState.value.currentChannel
                if (currentCh != null) {
                    val refreshed = allChannels.value.find { it.id == currentCh.id }
                    if (refreshed != null) {
                        _playerState.value = _playerState.value.copy(
                            currentChannel = refreshed,
                            currentServer = refreshed.servers.firstOrNull(),
                            isPlaying = true,
                            errorMessage = null
                        )
                    }
                }
                onResult(true, "Refreshed ${allChannels.value.size} channels & servers from Xtream.")
            } else {
                onResult(false, "Failed to refresh from Xtream server. Please check connection.")
            }
        }
    }

    fun signInWithXtream(serverUrl: String, user: String, pass: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val result = repository.signInAndSyncXtream(serverUrl, user, pass)
            result.fold(
                onSuccess = { count ->
                    val currentCh = _playerState.value.currentChannel
                    val refreshed = if (currentCh != null) {
                        allChannels.value.find { it.id == currentCh.id }
                    } else null

                    val activeChannel = refreshed ?: allChannels.value.find {
                        it.name.contains("beIN SPORTS 1", ignoreCase = true) ||
                        it.id == "thmanyah_sports_1"
                    } ?: allChannels.value.firstOrNull()

                    if (activeChannel != null) {
                        _playerState.value = _playerState.value.copy(
                            currentChannel = activeChannel,
                            currentServer = activeChannel.servers.firstOrNull(),
                            isPlaying = true,
                            errorMessage = null
                        )
                    }
                    onResult(true, "Connected successfully! Loaded $count channels with multi-servers.")
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "Sign-in error: Unable to connect to Xtream server")
                }
            )
        }
    }

    fun removeCustomServer(channelId: String, serverId: String) {
        repository.removeCustomServer(channelId, serverId)
    }
}

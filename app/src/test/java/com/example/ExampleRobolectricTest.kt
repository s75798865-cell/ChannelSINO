package com.example

import android.content.Context
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SportsRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SportsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ChannelSINO", appName)
  }

  @Test
  fun `verify xtream channels and servers loaded`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val channels = repository.channels.value
    assertTrue("Xtream channels list should not be empty", channels.isNotEmpty())

    val xtreamChannel = channels.find { it.id.startsWith("xtream_") } ?: channels.first()
    assertEquals("Channel should have exactly 2 servers", 2, xtreamChannel.servers.size)
    assertNotNull(xtreamChannel.servers.first().streamUrl)
    assertEquals("Server 1", xtreamChannel.servers[0].name)
    assertEquals("Server 2", xtreamChannel.servers[1].name)
    assertFalse("Server 1 name must not expose hostname", xtreamChannel.servers[0].name.contains("99gopro"))
    assertFalse("Server 2 name must not expose hostname", xtreamChannel.servers[1].name.contains("sans7"))
    assertTrue("Server 1 should point to 99gopro.org", xtreamChannel.servers[0].streamUrl.contains("99gopro.org"))
    assertTrue("Server 2 should point to sans7.org:88", xtreamChannel.servers[1].streamUrl.contains("sans7.org:88"))
    assertTrue("Server 2 should contain username 02000837902790", xtreamChannel.servers[1].streamUrl.contains("02000837902790"))
    assertTrue("Server 2 should contain password Pte2H1nnfQdOCJ9", xtreamChannel.servers[1].streamUrl.contains("Pte2H1nnfQdOCJ9"))
  }

  @Test
  fun `verify xtream account configuration`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val account = repository.account.value
    assertEquals("3143964631211525", account.username)
    assertEquals("8147257234", account.password)
    assertEquals("http://99gopro.org", account.serverUrl)
    assertEquals("ZOHIR HAMAZO", account.accountName)
  }

  @Test
  fun `verify custom server can be added`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val firstChannel = repository.channels.value.firstOrNull()
    if (firstChannel != null) {
      val added = repository.addCustomServer(
        targetChannelId = firstChannel.id,
        serverName = "My Test IPTV Server",
        streamUrl = "http://99gopro.org/live/3143964631211525/8147257234/24416.ts",
        quality = "1080p FHD"
      )
      assertTrue("Adding custom server should succeed", added)
    }
  }

  @Test
  fun `verify hardware remote control authorization and input logging`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val app = context as android.app.Application
    val viewModel = SportsViewModel(app)

    viewModel.recordInputEvent(
      deviceType = "📱 BT Remote",
      deviceName = "Bluetooth LE Remote",
      keyName = "KEY_CH_UP",
      action = "Next Channel"
    )

    val lastEvent = viewModel.lastInputEvent.value
    assertNotNull(lastEvent)
    assertEquals("📱 BT Remote", lastEvent?.deviceType)
    assertEquals("KEY_CH_UP", lastEvent?.keyName)
    assertEquals("Next Channel", lastEvent?.actionDescription)
    assertTrue(viewModel.inputHistory.value.isNotEmpty())
  }

  @Test
  fun `verify kids and thmanyah channels are loaded`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val channels = repository.channels.value

    val categoryNames = com.example.data.model.ChannelCategory.values().map { it.name }.toSet()
    assertTrue("ARABIC_SPORTS must be present", "ARABIC_SPORTS" in categoryNames)
    assertFalse("BEIN_4K must be removed", "BEIN_4K" in categoryNames)
    assertFalse("BEIN_HD must be removed", "BEIN_HD" in categoryNames)
    assertTrue("BEIN_FR_EN must remain", "BEIN_FR_EN" in categoryNames)
    assertTrue("BEIN_FHD must remain", "BEIN_FHD" in categoryNames)
    assertTrue("MBC must be added", "MBC" in categoryNames)

    val kidsChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.KIDS }
    assertEquals("KIDS must contain strictly 6 channels", 6, kidsChannels.size)
    val cnAr = kidsChannels.firstOrNull { it.id == "kids_cn_arabic" }
    assertNotNull("Should have Cartoon Network Arabic", cnAr)
    assertEquals("CN Arabic should have 2 servers", 2, cnAr?.servers?.size)
    assertEquals("Server 1 - كرتون نتورك مينا", cnAr?.servers?.get(0)?.name)
    assertEquals("Server 2 - كرتون نتورك بالعربية", cnAr?.servers?.get(1)?.name)
    assertTrue("CN Arabic Server 2 should map to 126298", cnAr?.servers?.get(1)?.streamUrl?.endsWith("/126298.m3u8") == true)
    assertFalse("Cartoon Network MENA must be removed", kidsChannels.any { it.id == "kids_cn_mena" })
    assertTrue("Should have Cartoonito", kidsChannels.any { it.id == "kids_cartoonito" && it.servers.size == 2 && it.servers[1].streamUrl.endsWith("/1699313.m3u8") })
    assertTrue("Should have Spacetoon", kidsChannels.any { it.name.contains("Spacetoon", ignoreCase = true) })
    assertTrue("Should have Baraem", kidsChannels.any { it.name.contains("Baraem", ignoreCase = true) })
    assertTrue("Should have Majid", kidsChannels.any { it.name.contains("Majid", ignoreCase = true) })
    assertTrue("Should have Jeem", kidsChannels.any { it.name.contains("Jeem", ignoreCase = true) })

    val mbcChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.MBC }
    assertEquals("MBC must contain strictly 10 channels", 10, mbcChannels.size)
    listOf("MBC 1", "MBC 2", "MBC 3", "MBC 4", "MBC 5", "Action", "Bollywood", "Drama", "Drama+", "Max").forEach { expected ->
      assertTrue("MBC should include $expected", mbcChannels.any { it.name.contains(expected, ignoreCase = true) })
    }

    val arabicSportsChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.ARABIC_SPORTS }
    assertEquals("ARABIC_SPORTS must contain the 11 requested channels", 11, arabicSportsChannels.size)
    val sportsNames = arabicSportsChannels.map { it.name }
    listOf("Oman TV Sport", "KSA Sports 1", "KSA Sports 2", "KSA Sports 3", "Abu Dhabi Sports 1", "Abu Dhabi Sports 2", "ON Sport HD", "ON Sport Plus", "Algeria 1", "Arryadia", "Al Iraqia Sport").forEach { expected ->
      assertTrue("Arabic sports list should include $expected", sportsNames.any { it.contains(expected, ignoreCase = true) })
    }
    assertFalse("Algeria 2 must not be included", channels.any { it.name.contains("Algeria 2", ignoreCase = true) || it.name.contains("Canal Algerie", ignoreCase = true) })

    val curatedChannels = channels.filter { !it.id.startsWith("xtream_") && !it.id.startsWith("arab_") }
    assertTrue("Every curated channel must have an online logo URL", curatedChannels.all { it.streamIcon.startsWith("http") })

    val thmanyahChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.THMANYAH }
    assertTrue("Should have thmanyah channels", thmanyahChannels.isNotEmpty())
    assertTrue("Should have Thmanyah Sports 1", thmanyahChannels.any { it.name.contains("Thmanyah Sports 1", ignoreCase = true) })
    assertTrue("Should have Thmanyah Sports 2", thmanyahChannels.any { it.name.contains("Thmanyah Sports 2", ignoreCase = true) })
    assertTrue("Should have Thmanyah Sports 3", thmanyahChannels.any { it.name.contains("Thmanyah Sports 3", ignoreCase = true) })

    val beinForeignChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.BEIN_FR_EN }
    assertEquals("BEIN_FR_EN must contain strictly 13 channels (MAX 1-3 FR removed)", 13, beinForeignChannels.size)
    listOf(
      "beIN SPORTS 1 French", "beIN SPORTS 2 French", "beIN SPORTS 3 French",
      "beIN SPORTS 1 English", "beIN SPORTS 2 English", "beIN SPORTS 3 English",
      "beIN SPORTS MAX 4 French", "beIN SPORTS MAX 5 French", "beIN SPORTS MAX 6 French",
      "beIN SPORTS MAX 7 French", "beIN SPORTS MAX 8 French", "beIN SPORTS MAX 9 French",
      "beIN SPORTS MAX 10 French"
    ).forEach { expected ->
      assertTrue("BEIN_FR_EN should include $expected", beinForeignChannels.any { it.name == expected })
    }
    listOf("bein_max_1_fr", "bein_max_2_fr", "bein_max_3_fr").forEach { removedId ->
      assertFalse("$removedId must be removed", channels.any { it.id == removedId })
    }
    assertTrue("All 13 BEIN_FR_EN channels must have blur enabled", beinForeignChannels.all { it.isBeinSports() })
    assertTrue("All 13 BEIN_FR_EN channels must have dual servers", beinForeignChannels.all { it.servers.size == 2 })
    assertEquals("Server 2 for FR 1 should map to 63499", true, beinForeignChannels.first { it.id == "bein_fr_1" }.servers[1].streamUrl.endsWith("/63499.m3u8"))
    assertEquals("Server 2 for MAX 4 should map to 126938", true, beinForeignChannels.first { it.id == "bein_max_4_fr" }.servers[1].streamUrl.endsWith("/126938.m3u8"))
    assertEquals("Server 2 for MAX 10 should map to 126944", true, beinForeignChannels.first { it.id == "bein_max_10_fr" }.servers[1].streamUrl.endsWith("/126944.m3u8"))

    val beinEntChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.BEIN_ENT }
    assertTrue("BEIN_ENT must be added and populated", beinEntChannels.size >= 20)
    assertTrue("BEIN_ENT must have Movies 1 HD", beinEntChannels.any { it.name.contains("beIN Movies 1", ignoreCase = true) })
    assertFalse("bein_ent_boomerang (Cartoonito) must be removed from BEIN_ENT", beinEntChannels.any { it.id == "bein_ent_boomerang" })
    assertTrue("BEIN_ENT must have dual servers", beinEntChannels.all { it.servers.size == 2 })
    assertFalse("BEIN_ENT movies must not trigger sports blur", beinEntChannels.any { it.isBeinSports() })

    val osnChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.OSN }
    assertTrue("OSN must be added and populated", osnChannels.size >= 50)
    assertTrue("OSN must include YaHala HD", osnChannels.any { it.name.contains("OSN YaHala HD", ignoreCase = true) })
    assertTrue("OSN must have dual servers", osnChannels.all { it.servers.size == 2 })
    assertFalse("OSN channels must not trigger sports blur", osnChannels.any { it.isBeinSports() })

    val rotanaChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.ROTANA }
    assertEquals("Rotana must include all 12 curated channels", 12, rotanaChannels.size)
    assertTrue("Rotana must have dual servers", rotanaChannels.all { it.servers.size == 2 })
    assertFalse("Rotana channels must not trigger sports blur", rotanaChannels.any { it.isBeinSports() })

    val arabCountries = listOf(
      com.example.data.model.ChannelCategory.ALGERIA,
      com.example.data.model.ChannelCategory.MOROCCO,
      com.example.data.model.ChannelCategory.LIBYA,
      com.example.data.model.ChannelCategory.MAURITANIA,
      com.example.data.model.ChannelCategory.EGYPT,
      com.example.data.model.ChannelCategory.SUDAN,
      com.example.data.model.ChannelCategory.SAUDI,
      com.example.data.model.ChannelCategory.UAE,
      com.example.data.model.ChannelCategory.QATAR,
      com.example.data.model.ChannelCategory.KUWAIT,
      com.example.data.model.ChannelCategory.BAHRAIN,
      com.example.data.model.ChannelCategory.OMAN,
      com.example.data.model.ChannelCategory.YEMEN,
      com.example.data.model.ChannelCategory.IRAQ,
      com.example.data.model.ChannelCategory.JORDAN,
      com.example.data.model.ChannelCategory.PALESTINE,
      com.example.data.model.ChannelCategory.SYRIA,
      com.example.data.model.ChannelCategory.LEBANON,
      com.example.data.model.ChannelCategory.SOMALIA
    )
    arabCountries.forEach { cat ->
      assertTrue("${cat.name} must contain channels", channels.any { it.category == cat })
    }

    // Verify strict deduplication (unique IDs and normalized names)
    assertEquals("All channel IDs must be unique", channels.size, channels.map { it.id }.toSet().size)
    val normNames = channels.map { com.example.data.repository.ChannelCatalogExtras.normalizeChannelKey(it.name) }.filter { it.length >= 3 }
    assertEquals("No duplicate normalized channel names allowed", normNames.size, normNames.toSet().size)

    val beinArChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.BEIN_FHD }
    for (i in 1..9) {
      val ch = beinArChannels.firstOrNull { it.id == "bein_${i}_fhd" }
      assertNotNull("beIN SPORTS $i FHD must exist", ch)
      assertEquals("beIN SPORTS $i must use matching numbered logo", "http://91.208.162.66/bsnew/bs${i}fhd.png", ch?.streamIcon)
    }
    assertTrue("BEIN_FHD must include beIN SPORTS Global", beinArChannels.any { it.id == "bein_global_fhd" && it.servers[1].streamUrl.endsWith("/5235.m3u8") })
    assertTrue("BEIN_FHD must include XTRA 1", beinArChannels.any { it.id == "bein_xtra_1" && it.servers[1].streamUrl.endsWith("/2772987.m3u8") })
    assertTrue("BEIN_FHD must include XTRA 2", beinArChannels.any { it.id == "bein_xtra_2" && it.servers[1].streamUrl.endsWith("/2772991.m3u8") })
    assertTrue("BEIN_FHD must include XTRA 3", beinArChannels.any { it.id == "bein_xtra_3" && it.servers[1].streamUrl.endsWith("/2772995.m3u8") })
    assertTrue("All BEIN_FHD channels must have blur enabled", beinArChannels.all { it.isBeinSports() })

    val tunisiaChannels = channels.filter { it.category == com.example.data.model.ChannelCategory.TUNISIA }
    assertTrue("Should have tunisia channels", tunisiaChannels.isNotEmpty())
    assertTrue("Should have Wataniya", tunisiaChannels.any { it.name.contains("Wataniya", ignoreCase = true) })
  }

  @Test
  fun `verify kooora match infos loaded`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)

    assertTrue("Should trigger automatic daily refresh before first fetch", repository.shouldAutoRefreshMatches())
    val todayKey = com.example.data.repository.DailyMatchesService.currentLocalDateKey()
    assertTrue("Date key must match yyyy-MM-dd format", todayKey.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    assertTrue("Fake hardcoded matches should be removed prior to live fetch", repository.matches.value.isEmpty())
  }

  @Test
  fun `verify universal display density support for all dpis`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val resources = context.resources
    val metrics = resources.displayMetrics
    assertNotNull("Display metrics should be available", metrics)
    assertTrue("Density should be positive", metrics.density > 0)
    assertTrue("Density DPI should be valid", metrics.densityDpi > 0)
  }

  @Test
  fun `verify credential guessing and sign in session persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val app = context as android.app.Application
    val viewModel = SportsViewModel(app)

    assertTrue("Initial username should be blank to allow guessing", viewModel.savedUsername.isEmpty())
    assertTrue("Initial password should be blank to allow guessing", viewModel.savedPassword.isEmpty())

    var failedAttempt = false
    viewModel.authenticateUser("12345", "wrong") { success, _ ->
      failedAttempt = !success
    }
    assertTrue("Incorrect guess should be rejected", failedAttempt)

    var loginSuccess = false
    viewModel.authenticateUser("3143964631211525", "8147257234") { success, _ ->
      loginSuccess = success
    }
    assertTrue("Correct Server 1 credentials should succeed", loginSuccess)
    assertTrue("User should be authenticated after Server 1 login", viewModel.isAuthenticated.value)
    assertTrue("Fresh ViewModel should remember Server 1 login forever", SportsViewModel(app).isAuthenticated.value)

    viewModel.signOut()
    assertFalse("User should be logged out after signOut", viewModel.isAuthenticated.value)

    var s2Success = false
    viewModel.authenticateUser("02000837902790", "Pte2H1nnfQdOCJ9") { success, _ ->
      s2Success = success
    }
    assertTrue("Correct Server 2 credentials should succeed", s2Success)
    assertTrue("Fresh ViewModel should remember Server 2 login forever", SportsViewModel(app).isAuthenticated.value)
  }

  @Test
  fun `verify channel working m3u link generation for both servers`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val channel = repository.channels.value.first()

    // Test Server 1 (99gopro.org)
    val m3uLinkS1 = channel.getWorkingM3uLink(
      serverUrl = "http://99gopro.org",
      user = "3143964631211525",
      pass = "8147257234"
    )
    assertNotNull(m3uLinkS1)
    assertTrue("M3U link S1 should point to 99gopro.org", m3uLinkS1.contains("99gopro.org"))
    assertTrue("M3U link S1 should contain credentials", m3uLinkS1.contains("3143964631211525") && m3uLinkS1.contains("8147257234"))

    // Test Server 2 (sans7.org:88)
    val m3uLinkS2 = channel.getWorkingM3uLink(serverIndex = 1)
    assertNotNull(m3uLinkS2)
    assertTrue("M3U link S2 should point to sans7.org:88", m3uLinkS2.contains("sans7.org:88"))
    assertTrue("M3U link S2 should contain sans7 credentials", m3uLinkS2.contains("02000837902790") && m3uLinkS2.contains("Pte2H1nnfQdOCJ9"))

    // Test Server 2 with explicit parameters
    val m3uLinkS2Explicit = channel.getWorkingM3uLink(
      serverUrl = "http://sans7.org:88",
      user = "02000837902790",
      pass = "Pte2H1nnfQdOCJ9"
    )
    assertTrue("Explicit Server 2 M3U link should point to sans7.org:88", m3uLinkS2Explicit.contains("sans7.org:88"))
  }

  @Test
  @Config(qualifiers = "w411dp-h891dp")
  fun `verify direct login screen without google or samsung and tv ok activation`() {
    composeTestRule.onNodeWithTag("login_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_google_oauth_signin").assertDoesNotExist()
    composeTestRule.onNodeWithTag("btn_samsung_oauth_signin").assertDoesNotExist()

    composeTestRule.onNodeWithTag("sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
      .requestFocus()
    composeTestRule.waitForIdle()

    // Dispatch real hardware TV OK (DPAD_CENTER) down + up through MainActivity.dispatchKeyEvent
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
      activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Please enter both username and password.").assertIsDisplayed()

    // Verify Activity dispatchKeyEvent does not unconditionally swallow DPAD_CENTER when no focusable consumes it
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        Box(modifier = Modifier.size(100.dp))
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.activityRule.scenario.onActivity { activity ->
      val eventDown = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)
      val handled = activity.dispatchKeyEvent(eventDown)
      assertFalse("MainActivity must not force-swallow DPAD_CENTER globally", handled)
    }
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land")
  fun `verify landscape split layout without fab or server hub`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = SportsViewModel(app)
    vm.authenticateUser("3143964631211525", "8147257234") { _, _ -> }

    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          Box(modifier = Modifier.size(960.dp, 540.dp)) {
            MainAppContent(sportsViewModel = vm)
          }
        }
      }
    }

    composeTestRule.onNodeWithTag("landscape_split_layout").assertIsDisplayed()
    composeTestRule.onNodeWithTag("landscape_navigation_rail").assertIsDisplayed()
    composeTestRule.onNodeWithTag("landscape_channels_categories_pane").assertIsDisplayed()
    composeTestRule.onNodeWithTag("landscape_player_pane").assertIsDisplayed()

    // Verify deleted + button and Server Hub buttons do not exist
    composeTestRule.onNodeWithTag("fab_add_server").assertDoesNotExist()
    composeTestRule.onNodeWithTag("rail_tab_servers").assertDoesNotExist()
    composeTestRule.onNodeWithTag("nav_tab_servers").assertDoesNotExist()
    composeTestRule.onNodeWithTag("top_server_status_pill").assertDoesNotExist()

    val leftBounds = composeTestRule.onNodeWithTag("landscape_channels_categories_pane").fetchSemanticsNode().boundsInRoot
    val rightBounds = composeTestRule.onNodeWithTag("landscape_player_pane").fetchSemanticsNode().boundsInRoot
    assertTrue("Channels + Categories pane must be on the left of the Video Player pane", leftBounds.left < rightBounds.left)
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land")
  fun `verify player buttons are touchable and tv dpad ok activatable`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = SportsViewModel(app)
    vm.authenticateUser("3143964631211525", "8147257234") { _, _ -> }

    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          Box(modifier = Modifier.size(960.dp, 540.dp)) {
            MainAppContent(sportsViewModel = vm)
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    // Touch / click inside-player Play/Pause button
    val wasPlaying = vm.playerState.value.isPlaying
    composeTestRule.onNodeWithTag("play_pause_button")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals("Touch on player play_pause_button should toggle playback", !wasPlaying, vm.playerState.value.isPlaying)

    // Activate Play/Pause button with TV OK (DPAD_CENTER)
    composeTestRule.onNodeWithTag("play_pause_button").requestFocus()
    composeTestRule.waitForIdle()
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
      activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
    }
    composeTestRule.waitForIdle()
    assertEquals("TV OK on player play_pause_button should toggle playback", wasPlaying, vm.playerState.value.isPlaying)

    // Touch / activate player Quality Selector button & Landscape Quick Quality button
    composeTestRule.onNodeWithTag("quality_selector_button")
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue("Quality dialog should open when player quality button is touched", vm.playerState.value.showQualityDialog)
    vm.setQualityDialogVisible(false)
    composeTestRule.waitForIdle()

    // TV OK on Landscape Fullscreen quick button
    composeTestRule.onNodeWithTag("landscape_fullscreen_btn")
      .assertIsDisplayed()
      .requestFocus()
    composeTestRule.waitForIdle()
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
      activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
    }
    composeTestRule.waitForIdle()
    assertTrue("TV OK on landscape_fullscreen_btn should enter fullscreen", vm.playerState.value.isFullscreen)
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land")
  fun `verify player overlay buttons disappear automatically after inactivity`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = SportsViewModel(app)
    vm.authenticateUser("3143964631211525", "8147257234") { _, _ -> }

    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          Box(modifier = Modifier.size(960.dp, 540.dp)) {
            MainAppContent(sportsViewModel = vm)
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    // Initially visible
    composeTestRule.onNodeWithTag("play_pause_button").assertIsDisplayed()

    // Advance virtual clock beyond 4s auto-hide timeout
    composeTestRule.mainClock.advanceTimeBy(4500L)
    composeTestRule.waitForIdle()

    // Buttons must have disappeared automatically
    composeTestRule.onNodeWithTag("play_pause_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("player_reveal_controls_surface").assertIsDisplayed()

    // Tapping / pressing OK on player brings buttons back
    composeTestRule.onNodeWithTag("player_reveal_controls_surface").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("play_pause_button").assertIsDisplayed()
  }

  @Test
  fun `verify copy channel link dialog displays server 1 and server 2 options`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val channel = repository.channels.value.first()

    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          com.example.ui.screens.CopyChannelLinkDialog(
            channel = channel,
            onDismiss = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("copy_channel_link_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_copy_server_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_copy_server_2").assertIsDisplayed()

    // Test clicking Server 1 button copies Server 1 M3U link
    composeTestRule.onNodeWithTag("btn_copy_server_1").performClick()
    composeTestRule.waitForIdle()

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clipTextS1 = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
    assertTrue("Clipboard must contain 99gopro.org", clipTextS1.contains("99gopro.org"))
    assertTrue("Clipboard must contain credentials 3143964631211525", clipTextS1.contains("3143964631211525"))
    assertTrue("Clipboard must contain credentials 8147257234", clipTextS1.contains("8147257234"))

    // Test clicking Server 2 button copies Server 2 M3U link
    composeTestRule.onNodeWithTag("btn_copy_server_2").performClick()
    composeTestRule.waitForIdle()

    val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
    assertTrue("Clipboard must contain sans7.org:88", clipText.contains("sans7.org:88"))
    assertTrue("Clipboard must contain credentials 02000837902790", clipText.contains("02000837902790"))
    assertTrue("Clipboard must contain credentials Pte2H1nnfQdOCJ9", clipText.contains("Pte2H1nnfQdOCJ9"))
  }

  @Test
  fun `verify bein sports top left blur overlay in normal and fullscreen modes`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = SportsRepository(context)
    val beinChannel = repository.channels.value.first { it.isBeinSports() }
    val nonBeinChannel = repository.channels.value.first { !it.isBeinSports() }

    // Inline normal mode on beIN Sports -> blur overlay visible
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          com.example.ui.player.BeinVideoPlayer(
            channel = beinChannel,
            currentServer = beinChannel.servers.firstOrNull(),
            isPlaying = false,
            isFullscreen = false,
            aspectRatioMode = com.example.ui.viewmodel.AspectRatioMode.FIT,
            audioTrack = "Arabic",
            onTogglePlay = {},
            onToggleFullscreen = {},
            onSelectServer = {},
            onCycleAspectRatio = {},
            onFailover = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bein_top_left_blur_overlay").assertIsDisplayed()

    // Fullscreen mode on beIN Sports -> blur overlay STILL visible
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          com.example.ui.player.BeinVideoPlayer(
            channel = beinChannel,
            currentServer = beinChannel.servers.firstOrNull(),
            isPlaying = false,
            isFullscreen = true,
            aspectRatioMode = com.example.ui.viewmodel.AspectRatioMode.FIT,
            audioTrack = "Arabic",
            onTogglePlay = {},
            onToggleFullscreen = {},
            onSelectServer = {},
            onCycleAspectRatio = {},
            onFailover = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    val overlayBounds = composeTestRule.onNodeWithTag("bein_top_left_blur_overlay")
      .assertIsDisplayed()
      .fetchSemanticsNode().boundsInRoot
    val dm = context.resources.displayMetrics
    assertTrue("Blur overlay must be on the left side (left=${overlayBounds.left}, screenW=${dm.widthPixels})", overlayBounds.left < dm.widthPixels / 2f)
    assertTrue("Blur overlay must be in the top half (top=${overlayBounds.top}, screenH=${dm.heightPixels})", overlayBounds.top < dm.heightPixels / 2f)

    // Non-beIN channel -> blur overlay NOT shown
    composeTestRule.activityRule.scenario.onActivity { activity ->
      activity.setContent {
        MyApplicationTheme {
          com.example.ui.player.BeinVideoPlayer(
            channel = nonBeinChannel,
            currentServer = nonBeinChannel.servers.firstOrNull(),
            isPlaying = false,
            isFullscreen = true,
            aspectRatioMode = com.example.ui.viewmodel.AspectRatioMode.FIT,
            audioTrack = "Arabic",
            onTogglePlay = {},
            onToggleFullscreen = {},
            onSelectServer = {},
            onCycleAspectRatio = {},
            onFailover = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bein_top_left_blur_overlay").assertDoesNotExist()
  }

  @Test
  fun `verify arabic language support and toggle`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val app = context as android.app.Application
    val viewModel = SportsViewModel(app)

    viewModel.setLanguage(com.example.ui.viewmodel.AppLanguage.ARABIC)
    assertEquals(com.example.ui.viewmodel.AppLanguage.ARABIC, viewModel.appLanguage.value)

    viewModel.toggleLanguage()
    assertEquals(com.example.ui.viewmodel.AppLanguage.ENGLISH, viewModel.appLanguage.value)

    viewModel.toggleLanguage()
    assertEquals(com.example.ui.viewmodel.AppLanguage.ARABIC, viewModel.appLanguage.value)
  }
}


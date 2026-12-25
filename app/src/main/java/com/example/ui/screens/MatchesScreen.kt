package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.model.LiveMatch
import com.example.data.model.MatchStatus
import com.example.data.repository.LeagueLocalizer
import com.example.ui.components.FocusableIconButton
import com.example.ui.components.universalClickable
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinBackground
import com.example.ui.theme.BeinBorder
import com.example.ui.theme.BeinCrimson
import com.example.ui.theme.BeinEmeraldLive
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary
import com.example.ui.theme.BeinSurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LocationTimeZoneHelper
import com.example.util.ResolvedLocationTimeZone
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun formatDeviceClockTime(
    epochMs: Long,
    is24Hour: Boolean,
    isRtl: Boolean,
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val pattern = if (is24Hour) "HH:mm" else "h:mm a"
    val locale = if (!is24Hour && isRtl) Locale("ar") else Locale.US
    return SimpleDateFormat(pattern, locale).apply {
        this.timeZone = timeZone
    }.format(Date(epochMs))
}

private fun dayOffsetInTimeZone(epochMs: Long, timeZone: TimeZone): Int? {
    if (epochMs <= 0L) return null
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
    val todayCal = Calendar.getInstance(timeZone)
    val yesterdayCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val matchKey = fmt.format(Date(epochMs))
    return when (matchKey) {
        fmt.format(yesterdayCal.time) -> -1
        fmt.format(todayCal.time) -> 0
        fmt.format(tomorrowCal.time) -> 1
        else -> null
    }
}

private enum class MatchesTab(val dayOffset: Int) {
    YESTERDAY(-1),
    TODAY(0),
    TOMORROW(1)
}

/**
 * MatchesScreen showing real daily-updated fixtures for Yesterday, Today, and Tomorrow.
 */
@Composable
fun MatchesScreen(
    matches: List<LiveMatch> = emptyList(),
    isRefreshing: Boolean = false,
    lastUpdatedMs: Long = 0L,
    errorMessage: String? = null,
    onRefreshKooora: () -> Unit = {},
    onCheckAutoRefresh: () -> Unit = {},
    onWatchMatch: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    var activeTabName by rememberSaveable { mutableStateOf(MatchesTab.TODAY.name) }
    val activeTab = remember(activeTabName) {
        MatchesTab.values().firstOrNull { it.name == activeTabName } ?: MatchesTab.TODAY
    }

    var hasLocationPermission by remember {
        mutableStateOf(LocationTimeZoneHelper.hasLocationPermission(context))
    }
    var resolvedLocationTz by remember {
        mutableStateOf<ResolvedLocationTimeZone?>(LocationTimeZoneHelper.getCachedLocationTimeZone(context))
    }
    var isResolvingLocation by remember { mutableStateOf(false) }
    var locationDeniedOnce by remember { mutableStateOf(false) }

    val refreshLocation: () -> Unit = {
        coroutineScope.launch {
            isResolvingLocation = true
            val resolved = LocationTimeZoneHelper.resolveFromDeviceLocation(context)
            if (resolved != null) {
                resolvedLocationTz = resolved
                locationDeniedOnce = false
            }
            isResolvingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            locationDeniedOnce = false
            refreshLocation()
        } else {
            locationDeniedOnce = true
        }
    }

    LaunchedEffect(Unit) {
        onCheckAutoRefresh()
        if (hasLocationPermission) {
            refreshLocation()
        }
    }

    val activeTimeZone = remember(resolvedLocationTz) {
        resolvedLocationTz?.toTimeZone() ?: TimeZone.getDefault()
    }
    val offsetLabel = remember(activeTimeZone, lastUpdatedMs) {
        LocationTimeZoneHelper.formatUtcOffset(activeTimeZone)
    }

    val yesterdayMatches = remember(matches, activeTimeZone) {
        matches.filter { (dayOffsetInTimeZone(it.kickoffEpochMs, activeTimeZone) ?: it.dayOffset) == -1 }
    }
    val todayMatches = remember(matches, activeTimeZone) {
        matches.filter { (dayOffsetInTimeZone(it.kickoffEpochMs, activeTimeZone) ?: it.dayOffset) == 0 }
    }
    val tomorrowMatches = remember(matches, activeTimeZone) {
        matches.filter { (dayOffsetInTimeZone(it.kickoffEpochMs, activeTimeZone) ?: it.dayOffset) == 1 }
    }

    val shortDateLabels = remember(lastUpdatedMs, activeTimeZone) {
        val fmt = SimpleDateFormat("dd/MM", Locale.US).apply { timeZone = activeTimeZone }
        val base = Calendar.getInstance(activeTimeZone)
        val y = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val t = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        Triple(fmt.format(y.time), fmt.format(base.time), fmt.format(t.time))
    }

    val lastUpdatedLabel = remember(lastUpdatedMs, isRtl, is24Hour, activeTimeZone) {
        if (lastUpdatedMs > 0L) {
            val time = formatDeviceClockTime(lastUpdatedMs, is24Hour, isRtl, activeTimeZone)
            if (isRtl) "آخر تحديث: $time" else "Updated: $time"
        } else {
            if (isRtl) "تحديث تلقائي يومياً" else "Auto-updated daily"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BeinBackground)
            .testTag("matches_screen")
    ) {
        // Header + 3-Day Tab Switcher (Yesterday | Today | Tomorrow)
        Surface(
            color = BeinSurfaceCard,
            border = BorderStroke(1.dp, BeinBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MatchTabPill(
                        label = if (isRtl) "أمس" else "Yesterday",
                        subDate = shortDateLabels.first,
                        count = yesterdayMatches.size,
                        selected = activeTab == MatchesTab.YESTERDAY,
                        accent = BeinPurplePrimary,
                        onClick = { activeTabName = MatchesTab.YESTERDAY.name },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("matches_tab_yesterday")
                    )
                    MatchTabPill(
                        label = if (isRtl) "اليوم" else "Today",
                        subDate = shortDateLabels.second,
                        count = todayMatches.size,
                        selected = activeTab == MatchesTab.TODAY,
                        accent = BeinEmeraldLive,
                        onClick = { activeTabName = MatchesTab.TODAY.name },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("matches_tab_today")
                    )
                    MatchTabPill(
                        label = if (isRtl) "غداً" else "Tomorrow",
                        subDate = shortDateLabels.third,
                        count = tomorrowMatches.size,
                        selected = activeTab == MatchesTab.TOMORROW,
                        accent = BeinAmberVip,
                        onClick = { activeTabName = MatchesTab.TOMORROW.name },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("matches_tab_tomorrow")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Location timezone pill (requests runtime location permission when tapped)
                    Surface(
                        color = if (hasLocationPermission && resolvedLocationTz != null) {
                            BeinEmeraldLive.copy(alpha = 0.14f)
                        } else {
                            BeinPurpleDark.copy(alpha = 0.65f)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasLocationPermission && resolvedLocationTz != null) {
                                BeinEmeraldLive.copy(alpha = 0.5f)
                            } else {
                                BeinAmberVip.copy(alpha = 0.5f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .universalClickable(
                                shape = RoundedCornerShape(10.dp),
                                baseBorderColor = if (hasLocationPermission && resolvedLocationTz != null) {
                                    BeinEmeraldLive.copy(alpha = 0.5f)
                                } else {
                                    BeinAmberVip.copy(alpha = 0.5f)
                                },
                                baseBorderWidth = 1.dp,
                                onClick = {
                                    if (hasLocationPermission) {
                                        refreshLocation()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            )
                            .testTag("matches_location_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isResolvingLocation) {
                                CircularProgressIndicator(
                                    color = BeinEmeraldLive,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = if (isRtl) "تحديد الموقع للتوقيت الدقيق" else "Location for exact match time",
                                    tint = if (hasLocationPermission && resolvedLocationTz != null) BeinEmeraldLive else BeinAmberVip,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val locText = when {
                                    isResolvingLocation && isRtl -> "جاري تحديد الموقع..."
                                    isResolvingLocation -> "Detecting location..."
                                    hasLocationPermission && resolvedLocationTz != null -> {
                                        "${resolvedLocationTz!!.placeLabel} (${resolvedLocationTz!!.utcOffsetLabel})"
                                    }
                                    locationDeniedOnce && isRtl -> "توقيت الجهاز ($offsetLabel) • اضغط لتفعيل الموقع"
                                    locationDeniedOnce -> "Device time ($offsetLabel) • Tap for GPS"
                                    isRtl -> "تفعيل الموقع لتوقيت دقيق ($offsetLabel)"
                                    else -> "Enable location for exact time ($offsetLabel)"
                                }
                                Text(
                                    text = locText,
                                    color = TextPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = lastUpdatedLabel,
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    FocusableIconButton(
                        onClick = onRefreshKooora,
                        enabled = !isRefreshing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("matches_refresh_btn")
                    ) { isActive ->
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = BeinEmeraldLive,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = if (isRtl) "تحديث المباريات" else "Refresh fixtures",
                                tint = if (isActive) BeinAmberVip else BeinEmeraldLive,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        val currentFixtures = when (activeTab) {
            MatchesTab.YESTERDAY -> yesterdayMatches
            MatchesTab.TODAY -> todayMatches
            MatchesTab.TOMORROW -> tomorrowMatches
        }

        val currentDateLabel = when (activeTab) {
            MatchesTab.YESTERDAY -> shortDateLabels.first
            MatchesTab.TODAY -> shortDateLabels.second
            MatchesTab.TOMORROW -> shortDateLabels.third
        }

        FixturesDayList(
            fixtures = currentFixtures,
            tab = activeTab,
            dateLabel = currentDateLabel,
            activeTimeZone = activeTimeZone,
            isRefreshing = isRefreshing,
            errorMessage = errorMessage,
            isRtl = isRtl,
            onRefresh = onRefreshKooora,
            onWatchMatch = onWatchMatch,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MatchTabPill(
    label: String,
    subDate: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.2f) else BeinPurpleDark.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .universalClickable(
                shape = RoundedCornerShape(12.dp),
                focusedBorderColor = BeinAmberVip,
                baseBorderColor = if (selected) accent else BeinBorder,
                baseBorderWidth = if (selected) 1.5.dp else 1.dp,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) TextPrimary else TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent else BeinBorder)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        color = if (selected) Color.Black else TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = subDate,
                color = if (selected) accent else TextMuted,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FixturesDayList(
    fixtures: List<LiveMatch>,
    tab: MatchesTab,
    dateLabel: String,
    activeTimeZone: TimeZone,
    isRefreshing: Boolean,
    errorMessage: String?,
    isRtl: Boolean,
    onRefresh: () -> Unit,
    onWatchMatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        isRefreshing && fixtures.isEmpty() -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = BeinEmeraldLive,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isRtl) "جاري تحديث مباريات أمس واليوم والغد..." else "Loading yesterday, today & tomorrow fixtures...",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }
        fixtures.isEmpty() -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = BeinSurfaceCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BeinBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = if (errorMessage != null) BeinCrimson else BeinAmberVip,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val title = when {
                            errorMessage != null && isRtl -> "تعذر جلب المباريات حالياً"
                            errorMessage != null -> "Unable to load fixtures"
                            tab == MatchesTab.YESTERDAY && isRtl -> "لا توجد مباريات مسجلة ليوم أمس ($dateLabel)"
                            tab == MatchesTab.YESTERDAY -> "No major-league fixtures on yesterday ($dateLabel)"
                            tab == MatchesTab.TODAY && isRtl -> "لا توجد مباريات مجدولة اليوم ($dateLabel)"
                            tab == MatchesTab.TODAY -> "No major-league fixtures scheduled today ($dateLabel)"
                            isRtl -> "لا توجد مباريات مجدولة غداً ($dateLabel)"
                            else -> "No major-league fixtures scheduled tomorrow ($dateLabel)"
                        }
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isRtl) {
                                "يتم التحديث تلقائياً كل يوم عند منتصف الليل لعرض مباريات أمس واليوم والغد."
                            } else {
                                "Fixtures update automatically every day at midnight for Yesterday, Today, and Tomorrow."
                            },
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = BeinEmeraldLive),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("matches_empty_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRtl) "إعادة المحاولة" else "Retry",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
        else -> {
            val grouped = remember(fixtures, isRtl) {
                fixtures.groupBy { LeagueLocalizer.getDisplayLeagueTitle(it, isRtl) }
            }
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { (leagueTitle, leagueMatches) ->
                    item(key = "league_$leagueTitle") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsSoccer,
                                contentDescription = null,
                                tint = BeinAmberVip,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = leagueTitle,
                                color = BeinAmberVip,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    items(leagueMatches, key = { it.id }) { match ->
                        DailyMatchCard(
                            match = match,
                            activeTimeZone = activeTimeZone,
                            isRtl = isRtl,
                            onWatch = { onWatchMatch(match.channelId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMatchCard(
    match: LiveMatch,
    activeTimeZone: TimeZone,
    isRtl: Boolean,
    onWatch: () -> Unit
) {
    val context = LocalContext.current
    val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    val statusColor = when (match.status) {
        MatchStatus.LIVE -> BeinEmeraldLive
        MatchStatus.HT -> BeinAmberVip
        MatchStatus.UPCOMING -> BeinPurplePrimary
        MatchStatus.FT -> TextMuted
    }
    val statusText = when (match.status) {
        MatchStatus.LIVE -> match.matchMinute?.ifBlank { if (isRtl) "مباشر" else "LIVE" } ?: "LIVE"
        MatchStatus.HT -> if (isRtl) "استراحة" else "HT"
        MatchStatus.UPCOMING -> if (match.kickoffEpochMs > 0L) {
            formatDeviceClockTime(match.kickoffEpochMs, is24Hour, isRtl, activeTimeZone)
        } else {
            match.matchTime
        }
        MatchStatus.FT -> if (isRtl) "انتهت" else "FT"
    }

    Surface(
        color = BeinSurfaceCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .universalClickable(
                shape = RoundedCornerShape(14.dp),
                baseBorderColor = if (match.status == MatchStatus.LIVE) BeinEmeraldLive.copy(alpha = 0.65f) else BeinBorder,
                baseBorderWidth = if (match.status == MatchStatus.LIVE) 1.5.dp else 1.dp,
                onClick = onWatch
            )
            .testTag("match_card_${match.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Home team
                TeamBadgeColumn(
                    name = match.homeTeam,
                    logoUrl = match.homeLogo,
                    modifier = Modifier.weight(1f)
                )

                // Center Score / Kickoff pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    if (match.status != MatchStatus.UPCOMING && match.homeScore != null && match.awayScore != null) {
                        Text(
                            text = "${match.homeScore}  -  ${match.awayScore}",
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (match.status == MatchStatus.LIVE) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(BeinEmeraldLive)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = statusText,
                                color = if (match.status == MatchStatus.FT) TextSecondary else statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Away team
                TeamBadgeColumn(
                    name = match.awayTeam,
                    logoUrl = match.awayLogo,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (match.stadium.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Default.Stadium,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = match.stadium,
                            color = TextMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = BeinPurplePrimary.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BeinPurplePrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.heightIn(min = 28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = match.channelName,
                            color = TextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamBadgeColumn(
    name: String,
    logoUrl: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(BeinPurpleDark.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            if (logoUrl.isNotBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
            } else {
                Text(
                    text = name.take(2).uppercase(),
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = name,
            color = TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Embedded Small Web Browser running https://www.kooora.com
 * Includes back/forward navigation, reload, home, secure URL indicator,
 * loading progress bar, and keep-in-app page browsing.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KoooraSmallBrowser(
    initialUrl: String = "https://www.kooora.com",
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var progress by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    // Intercept hardware/system back button to navigate browser history
    BackHandler(enabled = canGoBack || onClose != null) {
        if (webViewInstance?.canGoBack() == true) {
            webViewInstance?.goBack()
        } else if (onClose != null) {
            onClose()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BeinBackground)
            .testTag("kooora_small_browser")
    ) {
        // Browser Navigation Toolbar
        Surface(
            color = BeinSurfaceCard,
            border = BorderStroke(1.dp, BeinBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Kooora Brand Emblem
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF007A33), Color(0xFF0D5C2E))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "K",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // Back button
                    IconButton(
                        onClick = {
                            if (webViewInstance?.canGoBack() == true) {
                                webViewInstance?.goBack()
                            } else if (onClose != null) {
                                onClose()
                            }
                        },
                        modifier = Modifier.testTag("browser_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (canGoBack || onClose != null) TextPrimary else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Forward button
                    IconButton(
                        onClick = { webViewInstance?.goForward() },
                        enabled = canGoForward,
                        modifier = Modifier.testTag("browser_forward_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Forward",
                            tint = if (canGoForward) TextPrimary else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Refresh / Stop button
                    IconButton(
                        onClick = {
                            if (isLoading) {
                                webViewInstance?.stopLoading()
                                isLoading = false
                            } else {
                                webViewInstance?.reload()
                            }
                        },
                        modifier = Modifier.testTag("browser_refresh_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = BeinEmeraldLive,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = BeinEmeraldLive,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Home button (reloads kooora.com)
                    IconButton(
                        onClick = {
                            currentUrl = "https://www.kooora.com"
                            webViewInstance?.loadUrl("https://www.kooora.com")
                        },
                        modifier = Modifier.testTag("browser_home_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Kooora Home",
                            tint = BeinAmberVip,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // URL / Security Address Pill
                    Surface(
                        color = BeinPurpleDark.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BeinBorder),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "SSL Secure",
                                tint = BeinEmeraldLive,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = currentUrl.removePrefix("https://").removePrefix("http://"),
                                color = TextPrimary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Open in External App
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        modifier = Modifier.testTag("browser_open_external_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = "Open in external browser",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Loading Progress Bar
                if (isLoading && progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        color = BeinEmeraldLive,
                        trackColor = BeinPurpleDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }
            }
        }

        // Embedded WebView Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            setSupportZoom(true)
                            cacheMode = WebSettings.LOAD_DEFAULT
                            userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36 ChannelSINO/1.0"
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                url?.let { currentUrl = it }
                                canGoBack = canGoBack()
                                canGoForward = canGoForward()
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                url?.let { currentUrl = it }
                                canGoBack = canGoBack()
                                canGoForward = canGoForward()
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val urlStr = request?.url?.toString() ?: return false
                                if (urlStr.startsWith("http://") || urlStr.startsWith("https://")) {
                                    currentUrl = urlStr
                                    return false
                                }
                                return try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlStr))
                                    ctx.startActivity(intent)
                                    true
                                } catch (e: Exception) {
                                    true
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                if (newProgress >= 100) {
                                    isLoading = false
                                }
                            }
                        }
                        loadUrl(initialUrl)
                        webViewInstance = this
                    }
                },
                update = { wv ->
                    webViewInstance = wv
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

package com.example.data.repository

import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.LiveMatch
import com.example.data.model.MatchStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class DailyMatchesResult(
    val matches: List<LiveMatch>,
    val dateKey: String,
    val fetchedAtMs: Long,
    val error: String? = null
)

/**
 * Fetches real live, finished, and upcoming football matches worldwide (including full Arab
 * leagues such as Algeria, Morocco, Egypt, Iraq, Jordan, Libya, Bahrain, Tunisia, Saudi Arabia,
 * plus European & UEFA/CAF/AFC competitions) strictly for Yesterday, Today, and Tomorrow in the
 * user's device timezone via LiveScore's public JSON feed.
 * No API key required, no mock/fake matches.
 */
object DailyMatchesService {

    private const val LOGO_BASE = "https://lsm-static-prod.livescore.com/medium/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val arabCountries = setOf(
        "algeria", "morocco", "tunisia", "egypt", "libya", "saudi arabia",
        "uae", "united arab emirates", "qatar", "kuwait", "bahrain", "oman",
        "iraq", "jordan", "palestine", "syria", "lebanon", "yemen", "sudan",
        "mauritania", "somalia", "djibouti", "comoros"
    )

    private val topEuropeanCountries = setOf(
        "england", "spain", "italy", "germany", "france", "portugal",
        "netherlands", "turkey", "turkiye", "belgium", "scotland"
    )

    fun currentLocalDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    suspend fun fetchTodayAndTomorrowMatches(channels: List<Channel>): DailyMatchesResult =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val localDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val apiDateFmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val localTimeFmt = SimpleDateFormat("HH:mm", Locale.US)
            val esdParser = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }

            val todayCal = Calendar.getInstance()
            val yesterdayCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

            val yesterdayKey = synchronized(localDateFmt) { localDateFmt.format(yesterdayCal.time) }
            val todayKey = synchronized(localDateFmt) { localDateFmt.format(todayCal.time) }
            val tomorrowKey = synchronized(localDateFmt) { localDateFmt.format(tomorrowCal.time) }

            val dayOffsetByKey = mapOf(
                yesterdayKey to -1,
                todayKey to 0,
                tomorrowKey to 1
            )

            // Exact UTC date span covering local yesterday 00:00 through local tomorrow 23:59:59
            val startLocal = (yesterdayCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val endLocal = (tomorrowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }
            val utcDates = mutableListOf<String>()
            val cursorUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = startLocal.timeInMillis
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val endUtcDay = synchronized(apiDateFmt) { apiDateFmt.format(Date(endLocal.timeInMillis)) }
            repeat(5) {
                val d = synchronized(apiDateFmt) { apiDateFmt.format(cursorUtc.time) }
                utcDates.add(d)
                if (d == endUtcDay) return@repeat
                cursorUtc.add(Calendar.DAY_OF_YEAR, 1)
            }
            val uniqueUtcDates = utcDates.distinct()

            val results = coroutineScope {
                uniqueUtcDates.map { dateStr ->
                    async {
                        fetchDateFromLiveScore(
                            apiDate = dateStr,
                            dayOffsetByKey = dayOffsetByKey,
                            localDateFmt = localDateFmt,
                            localTimeFmt = localTimeFmt,
                            esdParser = esdParser,
                            channels = channels
                        )
                    }
                }.awaitAll()
            }

            val successfulRequests = results.count { it.first }
            val unique = results
                .flatMap { it.second }
                .distinctBy { it.id }
                .sortedWith(
                    compareBy<LiveMatch> { it.dayOffset }
                        .thenBy { competitionPriority(it.leagueKey) }
                        .thenBy { statusSortOrder(it.status) }
                        .thenBy { it.kickoffEpochMs }
                )

            val errorMsg = if (successfulRequests == 0) {
                "Unable to load live fixtures. Check your internet connection."
            } else null

            DailyMatchesResult(
                matches = unique,
                dateKey = todayKey,
                fetchedAtMs = nowMs,
                error = errorMsg
            )
        }

    private fun statusSortOrder(status: MatchStatus): Int = when (status) {
        MatchStatus.LIVE -> 0
        MatchStatus.HT -> 1
        MatchStatus.UPCOMING -> 2
        MatchStatus.FT -> 3
    }

    private fun competitionPriority(leagueKey: String): Int {
        val k = leagueKey.lowercase()
        return when {
            "champions league" in k -> 0
            "europa league" in k || "conference league" in k -> 1
            "world cup" in k || "africa cup" in k || "asian cup" in k || "arab cup" in k -> 2
            "premier league" in k && k.startsWith("england") -> 3
            "laliga" in k || "la liga" in k -> 3
            "serie a" in k && k.startsWith("italy") -> 3
            "bundesliga" in k && k.startsWith("germany") -> 3
            "ligue 1" in k && k.startsWith("france") -> 3
            "saudi" in k && ("pro" in k || "roshn" in k) -> 4
            arabCountries.any { k.startsWith(it) } -> 5
            topEuropeanCountries.any { k.startsWith(it) } -> 6
            else -> 10
        }
    }

    private fun formatArabicLeagueTitle(country: String, stageName: String): String =
        LeagueLocalizer.formatArabicLeagueTitle(country, stageName)

    private fun fetchDateFromLiveScore(
        apiDate: String,
        dayOffsetByKey: Map<String, Int>,
        localDateFmt: SimpleDateFormat,
        localTimeFmt: SimpleDateFormat,
        esdParser: SimpleDateFormat,
        channels: List<Channel>
    ): Pair<Boolean, List<LiveMatch>> {
        val url = "https://prod-public-api.livescore.com/v1/api/app/date/soccer/$apiDate/0?MD=1"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/124.0.0.0")
                .header("Accept", "application/json")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return Pair(false, emptyList())
                val body = resp.body?.string() ?: return Pair(false, emptyList())
                val root = JSONObject(body)
                val stages = root.optJSONArray("Stages") ?: return Pair(true, emptyList())

                val list = mutableListOf<LiveMatch>()
                for (sIdx in 0 until stages.length()) {
                    val stage = stages.optJSONObject(sIdx) ?: continue
                    val country = stage.optString("Cnm", "").trim()
                    val stageName = stage.optString("Snm", "").trim()
                    if (country.isBlank() && stageName.isBlank()) continue

                    val leagueEn = if (country.isNotBlank()) "$country • $stageName" else stageName
                    val leagueAr = formatArabicLeagueTitle(country, stageName)
                    val leagueKey = "${country.lowercase()}|${stageName.lowercase()}"

                    val events = stage.optJSONArray("Events") ?: continue
                    for (eIdx in 0 until events.length()) {
                        val ev = events.optJSONObject(eIdx) ?: continue
                        val eid = ev.optString("Eid", "").ifBlank { continue }
                        val esd = ev.optString("Esd", "")
                        if (esd.length < 14) continue

                        val kickoffDate = try {
                            synchronized(esdParser) { esdParser.parse(esd.take(14)) }
                        } catch (_: Exception) {
                            null
                        } ?: continue

                        val localDateKey = synchronized(localDateFmt) { localDateFmt.format(kickoffDate) }
                        val dayOffset = dayOffsetByKey[localDateKey] ?: continue

                        val t1 = ev.optJSONArray("T1")?.optJSONObject(0) ?: continue
                        val t2 = ev.optJSONArray("T2")?.optJSONObject(0) ?: continue
                        val homeName = t1.optString("Nm", "").ifBlank { continue }
                        val awayName = t2.optString("Nm", "").ifBlank { continue }
                        val homeImg = t1.optString("Img", "").let { if (it.isNotBlank()) LOGO_BASE + it else "" }
                        val awayImg = t2.optString("Img", "").let { if (it.isNotBlank()) LOGO_BASE + it else "" }

                        val eps = ev.optString("Eps", "NS").trim()
                        val epsUpper = eps.uppercase(Locale.US)
                        val matchStatus = when {
                            epsUpper == "NS" || epsUpper == "SCHED" || epsUpper.isEmpty() -> MatchStatus.UPCOMING
                            epsUpper == "HT" -> MatchStatus.HT
                            epsUpper == "FT" || epsUpper == "AET" || epsUpper == "AP" ||
                                epsUpper.startsWith("POSTP") || epsUpper.startsWith("CANC") ||
                                epsUpper.startsWith("ABAND") || epsUpper == "AWD" -> MatchStatus.FT
                            eps.contains("'") || epsUpper == "LIVE" || epsUpper == "ET" || epsUpper == "P" -> MatchStatus.LIVE
                            else -> MatchStatus.UPCOMING
                        }

                        val rawScore1 = ev.optString("Tr1", "")
                        val rawScore2 = ev.optString("Tr2", "")
                        val homeScore = if (matchStatus == MatchStatus.UPCOMING) null else rawScore1.toIntOrNull()
                        val awayScore = if (matchStatus == MatchStatus.UPCOMING) null else rawScore2.toIntOrNull()

                        val localTimeStr = synchronized(localTimeFmt) { localTimeFmt.format(kickoffDate) }
                        val minuteLabel = when (matchStatus) {
                            MatchStatus.LIVE -> eps.ifBlank { "LIVE" }
                            MatchStatus.HT -> "HT"
                            MatchStatus.FT -> if (epsUpper in setOf("FT", "AET", "AP")) epsUpper else eps
                            MatchStatus.UPCOMING -> localTimeStr
                        }

                        val assignedChannel = pickChannelForCountry(country, stageName, eIdx, channels)

                        list.add(
                            LiveMatch(
                                id = "ls_$eid",
                                league = leagueEn,
                                homeTeam = homeName,
                                awayTeam = awayName,
                                homeScore = homeScore,
                                awayScore = awayScore,
                                status = matchStatus,
                                matchTime = localTimeStr,
                                matchMinute = minuteLabel,
                                channelId = assignedChannel?.id ?: "bein_1_fhd",
                                channelName = assignedChannel?.name ?: "beIN SPORTS 1 FHD",
                                commentator = "",
                                stadium = "",
                                sourceUrl = "https://www.livescore.com",
                                tournamentNameAr = leagueAr,
                                round = "",
                                homeLogo = homeImg,
                                awayLogo = awayImg,
                                kickoffEpochMs = kickoffDate.time,
                                localDateKey = localDateKey,
                                isToday = dayOffset == 0,
                                dayOffset = dayOffset,
                                leagueKey = leagueKey
                            )
                        )
                    }
                }
                Pair(true, list)
            }
        } catch (_: Exception) {
            Pair(false, emptyList())
        }
    }

    private fun pickChannelForCountry(
        country: String,
        stageName: String,
        index: Int,
        channels: List<Channel>
    ): Channel? {
        if (channels.isEmpty()) return null
        val cLow = country.lowercase()
        val sLow = stageName.lowercase()
        val targetCategory = when {
            "algeria" in cLow -> ChannelCategory.ALGERIA
            "morocco" in cLow -> ChannelCategory.MOROCCO
            "tunisia" in cLow -> ChannelCategory.TUNISIA
            "egypt" in cLow -> ChannelCategory.EGYPT
            "libya" in cLow -> ChannelCategory.LIBYA
            "iraq" in cLow -> ChannelCategory.IRAQ
            "jordan" in cLow -> ChannelCategory.JORDAN
            "bahrain" in cLow -> ChannelCategory.BAHRAIN
            "saudi" in cLow -> ChannelCategory.THMANYAH
            "uae" in cLow || "emirates" in cLow -> ChannelCategory.UAE
            "qatar" in cLow -> ChannelCategory.QATAR
            "kuwait" in cLow -> ChannelCategory.KUWAIT
            "oman" in cLow -> ChannelCategory.OMAN
            "sudan" in cLow -> ChannelCategory.SUDAN
            "palestine" in cLow -> ChannelCategory.PALESTINE
            "yemen" in cLow -> ChannelCategory.YEMEN
            "syria" in cLow -> ChannelCategory.SYRIA
            "lebanon" in cLow -> ChannelCategory.LEBANON
            "champions" in sLow || "europa" in sLow || "conference" in sLow ||
                "england" in cLow || "spain" in cLow || "italy" in cLow ||
                "germany" in cLow || "france" in cLow -> ChannelCategory.BEIN_FHD
            else -> ChannelCategory.BEIN_FHD
        }
        val pool = channels.filter { it.category == targetCategory }
        if (pool.isNotEmpty()) {
            val preferredSports = pool.filter {
                it.name.contains("sport", ignoreCase = true) ||
                    it.name.contains("riyadia", ignoreCase = true) ||
                    it.name.contains("arryadia", ignoreCase = true) ||
                    it.name.contains("on time", ignoreCase = true) ||
                    it.name.contains("alkass", ignoreCase = true) ||
                    it.name.contains("bein", ignoreCase = true)
            }
            val pickFrom = if (preferredSports.isNotEmpty()) preferredSports else pool
            return pickFrom[index % pickFrom.size]
        }
        return channels.firstOrNull { it.category == ChannelCategory.BEIN_FHD }
            ?: channels.firstOrNull { it.category == ChannelCategory.ARABIC_SPORTS }
            ?: channels.firstOrNull()
    }
}

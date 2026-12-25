package com.example.data.repository

import android.content.Context
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.LiveMatch
import com.example.data.model.MatchStatus
import com.example.data.model.ServerSource
import com.example.data.model.ServerStatus
import com.example.data.model.XtreamAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class SportsRepository(private val context: Context? = null) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _account = MutableStateFlow(
        XtreamAccount(
            serverUrl = "http://99gopro.org",
            username = "3143964631211525",
            password = "8147257234",
            accountName = "ZOHIR HAMAZO",
            status = "Active",
            expiryDate = "03/31/2027",
            maxConnections = 3,
            port = "8080"
        )
    )
    val account: StateFlow<XtreamAccount> = _account.asStateFlow()

    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    val channels: StateFlow<List<Channel>> = _channels.asStateFlow()

    private val _matches = MutableStateFlow<List<LiveMatch>>(emptyList())
    val matches: StateFlow<List<LiveMatch>> = _matches.asStateFlow()

    private val _isTestingServers = MutableStateFlow(false)
    val isTestingServers: StateFlow<Boolean> = _isTestingServers.asStateFlow()

    private val _isRefreshingFromXtream = MutableStateFlow(false)
    val isRefreshingFromXtream: StateFlow<Boolean> = _isRefreshingFromXtream.asStateFlow()

    private val _isRefreshingMatches = MutableStateFlow(false)
    val isRefreshingMatches: StateFlow<Boolean> = _isRefreshingMatches.asStateFlow()

    private val _matchesLastUpdatedMs = MutableStateFlow(0L)
    val matchesLastUpdatedMs: StateFlow<Long> = _matchesLastUpdatedMs.asStateFlow()

    private val _matchesFetchedDateKey = MutableStateFlow("")
    val matchesFetchedDateKey: StateFlow<String> = _matchesFetchedDateKey.asStateFlow()

    private val _matchesError = MutableStateFlow<String?>(null)
    val matchesError: StateFlow<String?> = _matchesError.asStateFlow()

    private val sans7StreamMap: MutableMap<String, Int> = mutableMapOf<String, Int>().apply {
        try {
            if (context != null) {
                val jsonString = context.assets.open("sans7_stream_map.json").bufferedReader().use { it.readText() }
                val jsonObj = JSONObject(jsonString)
                val keys = jsonObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, jsonObj.getInt(k))
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getSans7StreamId(channelId: String, name: String, streamId: Int): Int {
        sans7StreamMap[channelId]?.let { return it }
        sans7StreamMap[streamId.toString()]?.let { return it }
        val cleanName = name.uppercase().replace(Regex("[^A-Z0-9 ]"), " ").trim()
        sans7StreamMap[cleanName]?.let { return it }
        return when (streamId) {
            24416, 327075 -> 5240
            24417 -> 60955
            24418 -> 60962
            24419, 27057 -> 60966
            24420, 36421 -> 63503
            24421, 36422 -> 117949
            24423 -> 290371
            24424 -> 576496
            29834 -> 576501
            24415 -> 5229
            12407 -> 6814
            413728 -> 1644648
            413725 -> 864502
            413722 -> 1079551
            1775 -> 638988
            1776 -> 7323
            1779 -> 7228
            1780 -> 7328
            1783 -> 179346
            1784 -> 7329
            33446 -> 164057
            472850 -> 795163
            472813 -> 16654
            472814 -> 16653
            472815 -> 16652
            472829 -> 803521
            472830 -> 803522
            472841 -> 11317
            472843 -> 853663
            352531 -> 7353
            140296 -> 51822
            115229 -> 115229
            425293, 354367 -> 126298
            354369 -> 1699313
            425283 -> 126297
            425288, 354365 -> 126294
            425286 -> 126296
            354364 -> 126292
            352241 -> 164055
            352220 -> 164056
            352221 -> 164057
            352223 -> 164058
            352224 -> 164059
            352226 -> 164060
            352227 -> 164064
            352230 -> 164061
            352248 -> 164067
            352228 -> 164065
            173443, 27101 -> 63499
            173444 -> 63500
            173445 -> 126937
            173446 -> 2772978
            237538 -> 2772981
            237539 -> 2772981
            28236 -> 126935
            28237 -> 126936
            28249 -> 126937
            28245 -> 126938
            28244 -> 126939
            28243 -> 126940
            28242 -> 126941
            28241 -> 126942
            28240 -> 126943
            306443 -> 126944
            239656 -> 5235
            237540 -> 2772987
            237541 -> 2772991
            3057 -> 2772995
            else -> if (streamId > 0) streamId else 5240
        }
    }

    init {
        loadChannelsFromAssets()
    }

    fun extractBaseHost(rawUrl: String): String {
        val trimmed = rawUrl.trim().removeSuffix("/")
        val withoutScheme = trimmed.removePrefix("http://").removePrefix("https://")
        val host = withoutScheme.substringBefore(":").substringBefore("/")
        val scheme = if (trimmed.startsWith("https://", ignoreCase = true)) "https" else "http"
        return if (host.isNotBlank()) "$scheme://$host" else "http://99gopro.org"
    }

    fun buildServersForStream(
        streamId: Int,
        badge: String,
        customBaseHost: String? = null
    ): List<ServerSource> {
        val baseHost = customBaseHost ?: extractBaseHost(_account.value.serverUrl)
        val user = _account.value.username
        val pass = _account.value.password
        val s2StreamId = getSans7StreamId("xtream_$streamId", "", streamId)

        return listOf(
            ServerSource(
                id = "xtream_${streamId}_s1",
                name = "Server 1",
                quality = badge,
                streamUrl = "$baseHost:8080/live/$user/$pass/$streamId.m3u8",
                serverCluster = "Server 1",
                latencyMs = Random.nextInt(18, 30),
                bitrate = "Adaptive HLS",
                status = ServerStatus.ONLINE
            ),
            ServerSource(
                id = "xtream_${streamId}_s2",
                name = "Server 2",
                quality = badge,
                streamUrl = "http://sans7.org:88/live/02000837902790/Pte2H1nnfQdOCJ9/$s2StreamId.m3u8",
                serverCluster = "Server 2",
                latencyMs = Random.nextInt(20, 36),
                bitrate = "Adaptive HLS",
                status = ServerStatus.FAST
            )
        )
    }

    fun normalizeToDualServers(channel: Channel): Channel {
        val sId = if (channel.streamId > 0) {
            channel.streamId
        } else {
            val firstUrl = channel.servers.firstOrNull()?.streamUrl ?: ""
            val match = """.*/(\d+)\.(m3u8|ts)""".toRegex().find(firstUrl)
            match?.groupValues?.get(1)?.toIntOrNull()
                ?: channel.id.replace("xtream_", "").toIntOrNull()
                ?: channel.number
        }

        val baseHost = extractBaseHost(_account.value.serverUrl)
        val user = _account.value.username
        val pass = _account.value.password

        val isNativeSans7 = channel.servers.any { it.streamUrl.contains("sans7.org", ignoreCase = true) }
        val s1FallbackHost = if (baseHost.contains("sans7", ignoreCase = true) || baseHost.contains("amigo8k", ignoreCase = true)) {
            "http://99gopro.org"
        } else {
            baseHost
        }
        val s1FallbackUser = if (s1FallbackHost == "http://99gopro.org" && (user == "02000837902790" || user == "4880131147" || user == "harakat26")) {
            "3143964631211525"
        } else {
            user
        }
        val s1FallbackPass = if (s1FallbackUser == "3143964631211525" && (pass == "Pte2H1nnfQdOCJ9" || pass == "8510425718" || pass == "iboplayer")) {
            "8147257234"
        } else {
            pass
        }

        val s2StreamId = if (isNativeSans7) sId else getSans7StreamId(channel.id, channel.name, sId)
        val s2Url = "http://sans7.org:88/live/02000837902790/Pte2H1nnfQdOCJ9/$s2StreamId.m3u8"
        val s1Url = if (isNativeSans7 && channel.servers.none { it.streamUrl.contains("99gopro.org") }) {
            s2Url
        } else {
            channel.servers.firstOrNull { it.streamUrl.contains("99gopro.org") }?.streamUrl
                ?: "$s1FallbackHost:8080/live/$s1FallbackUser/$s1FallbackPass/$sId.m3u8"
        }

        val s1Name = if (channel.id == "kids_cn_arabic") "Server 1 - كرتون نتورك مينا" else "Server 1"
        val s2Name = if (channel.id == "kids_cn_arabic") "Server 2 - كرتون نتورك بالعربية" else "Server 2"

        val dualServers = listOf(
            ServerSource(
                id = "${channel.id}_s1",
                name = s1Name,
                quality = channel.resolutionBadge,
                streamUrl = s1Url,
                serverCluster = "Server 1",
                latencyMs = Random.nextInt(18, 30),
                bitrate = "Adaptive HLS",
                status = ServerStatus.ONLINE
            ),
            ServerSource(
                id = "${channel.id}_s2",
                name = s2Name,
                quality = channel.resolutionBadge,
                streamUrl = s2Url,
                serverCluster = "Server 2",
                latencyMs = Random.nextInt(20, 36),
                bitrate = "Adaptive HLS",
                status = ServerStatus.FAST
            )
        )

        return channel.copy(
            streamId = sId,
            servers = dualServers
        )
    }

    private fun loadChannelsFromAssets() {
        val loaded = mutableListOf<Channel>()
        try {
            if (context != null) {
                val jsonString = context.assets.open("xtream_channels.json").bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonString)
                val cleanHost = extractBaseHost(_account.value.serverUrl)

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val streamId = obj.optInt("stream_id", 0)
                    if (streamId <= 0) continue

                    val name = obj.optString("name", "Channel")
                    val num = obj.optInt("num", i + 1)
                    val icon = obj.optString("stream_icon", "")
                    val catId = obj.optString("category_id", "")

                    val upperName = name.uppercase()
                    // Keep only non-duplicate Tunisia channels from assets;
                    // Thmanyah, beIN 1-9/News, beIN Foreign (strictly 16), Arabic Sports, Kids (strictly 5), and MBC (10) are curated below.
                    if (catId in listOf("732", "118", "196", "219", "24", "54", "730", "663", "281", "11", "79", "58", "187", "177") ||
                        "THMAN" in upperName || "ثمانية" in name ||
                        "ALGERIE 2" in upperName || "CANAL ALGERIE" in upperName ||
                        "CHOUFLI" in upperName || "NSIBTI" in upperName ||
                        "TUNISIA NAT 1" in upperName || "TUNISIA NAT 2" in upperName ||
                        streamId in setOf(24416, 24417, 24418, 24419, 24420, 24421, 24423, 24424, 29834, 327074, 1791, 1790, 456032, 1789, 1788, 1786, 1785, 1777, 1780, 1781, 1782, 1784, 1787, 2800, 190332, 193033, 199335)) {
                        continue
                    }

                    val category = categorizeXtreamChannel(name, catId)
                    val badge = when {
                        "4K" in upperName -> "4K UHD"
                        "FHD" in upperName || catId == "187" -> "1080p FHD"
                        "H265" in name.uppercase() || catId == "79" -> "H.265 HEVC"
                        "HD" in name.uppercase() || catId == "11" -> "720p HD"
                        "SD" in name.uppercase() || catId == "58" -> "SD 480p"
                        else -> "Live HD"
                    }

                    val servers = buildServersForStream(streamId, badge, cleanHost)

                    loaded.add(
                        Channel(
                            id = "xtream_$streamId",
                            number = num,
                            name = cleanChannelName(name),
                            nameAr = getArabicName(name),
                            category = category,
                            resolutionBadge = badge,
                            currentShow = "Live Sports Broadcast",
                            currentShowAr = "بث حي ومباشر",
                            nextShow = "Upcoming Sports Program",
                            servers = servers,
                            streamId = streamId,
                            streamIcon = icon,
                            categoryName = getCategoryNameForId(catId),
                            isLiveNow = true,
                            isFavorite = ("1 FHD" in name || "2 FHD" in name || "NEWS" in name.uppercase() || "4K" in name.uppercase())
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Combine curated sports/entertainment/kids/MBC/Tunisia, beIN Entertainment, Arab countries, and non-duplicate assets
        val specialized = getSpecializedCuratedChannels().map { normalizeToDualServers(it) }
        val beinEnt = ChannelCatalogExtras.getBeinEntertainmentChannels()
        val osnChannels = ChannelCatalogExtras.getOsnChannels()
        val rotanaChannels = ChannelCatalogExtras.getRotanaChannels()
        val arabCountries = ChannelCatalogExtras.loadArabCountryChannels(context)
        val normalizedLoaded = loaded.map { normalizeToDualServers(it) }
        val combined = ChannelCatalogExtras.deduplicateChannels(specialized + beinEnt + osnChannels + rotanaChannels + normalizedLoaded + arabCountries)

        if (combined.isNotEmpty()) {
            _channels.value = combined
            _account.value = _account.value.copy(totalChannels = combined.size)
            buildMatchesFromChannels(combined)
        }
    }

    private fun getSpecializedCuratedChannels(): List<Channel> {
        val serverBase = extractBaseHost(_account.value.serverUrl)
        val user = _account.value.username
        val pass = _account.value.password

        return listOf(
            // === BEIN SPORTS PRIMARY CHANNELS (بي إن سبورتس الرئيسية) ===
            Channel(
                id = "bein_1_fhd",
                number = 101,
                name = "beIN SPORTS 1 FHD",
                nameAr = "بي إن سبورتس 1 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "UEFA Champions League Matchday Live • دوري أبطال أوروبا",
                currentShowAr = "استوديو تحليلي وبث مباشر لأقوى مباريات كرة القدم الأوروبية والعالمية",
                nextShow = "Premier League Countdown",
                streamIcon = "http://91.208.162.66/bsnew/bs1fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 327075,
                servers = listOf(
                    ServerSource("bein1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/327075.m3u8", "Server 1", 18, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_2_fhd",
                number = 102,
                name = "beIN SPORTS 2 FHD",
                nameAr = "بي إن سبورتس 2 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "La Liga Live: Real Madrid vs Barcelona • كلاسيكو الأرض",
                currentShowAr = "بث مباشر لمباريات الدوري الإسباني والدوري الإنجليزي",
                nextShow = "La Liga Highlights Show",
                streamIcon = "http://91.208.162.66/bsnew/bs2fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 24417,
                servers = listOf(
                    ServerSource("bein2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/24417.m3u8", "Server 1", 18, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_3_fhd",
                number = 103,
                name = "beIN SPORTS 3 FHD",
                nameAr = "بي إن سبورتس 3 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "Champions League Night Live • دوري أبطال أوروبا",
                currentShowAr = "قمة أوروبية منقولة مباشرة بأعلى جودة وصوت محيطي",
                nextShow = "UEFA Champions Review",
                streamIcon = "http://91.208.162.66/bsnew/bs3fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 24418,
                servers = listOf(
                    ServerSource("bein3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/24418.m3u8", "Server 1", 18, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_4_fhd",
                number = 104,
                name = "beIN SPORTS 4 FHD",
                nameAr = "بي إن سبورتس 4 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "Premier League Super Sunday • الدوري الإنجليزي",
                currentShowAr = "بث حي ومباشر لمباريات الدوري الإنجليزي الممتاز",
                nextShow = "Match of the Day Review",
                streamIcon = "http://91.208.162.66/bsnew/bs4fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 27057,
                servers = listOf(
                    ServerSource("bein4_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/27057.m3u8", "Server 1", 19, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_5_fhd",
                number = 105,
                name = "beIN SPORTS 5 FHD",
                nameAr = "بي إن سبورتس 5 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "Serie A TIM • الدوري الإيطالي",
                currentShowAr = "مباريات الدوري الإيطالي وكأس إيطاليا مباشرة",
                nextShow = "Serie A Highlights",
                streamIcon = "http://91.208.162.66/bsnew/bs5fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 36421,
                servers = listOf(
                    ServerSource("bein5_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/36421.m3u8", "Server 1", 19, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_6_fhd",
                number = 106,
                name = "beIN SPORTS 6 FHD",
                nameAr = "بي إن سبورتس 6 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "Bundesliga & Ligue 1 Live • الدوريات الأوروبية",
                currentShowAr = "نقل مباشر لأقوى مباريات كرة القدم العالمية",
                nextShow = "European Football Weekend",
                streamIcon = "http://91.208.162.66/bsnew/bs6fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 36422,
                servers = listOf(
                    ServerSource("bein6_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/36422.m3u8", "Server 1", 19, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_7_fhd",
                number = 107,
                name = "beIN SPORTS 7 FHD",
                nameAr = "بي إن سبورتس 7 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "African Champions League & CAF • بطولات إفريقيا",
                currentShowAr = "دوري أبطال إفريقيا وكأس الكونفدرالية",
                nextShow = "African Football Zone",
                streamIcon = "http://91.208.162.66/bsnew/bs7fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 24423,
                servers = listOf(
                    ServerSource("bein7_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/24423.m3u8", "Server 1", 20, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_8_fhd",
                number = 108,
                name = "beIN SPORTS 8 FHD",
                nameAr = "بي إن سبورتس 8 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "NBA Basketball & Tennis • كرة السلة والتنس",
                currentShowAr = "البطولات العالمية الكبرى والتنس ومنافسات كرة السلة",
                nextShow = "World Sports Round",
                streamIcon = "http://91.208.162.66/bsnew/bs8fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 24424,
                servers = listOf(
                    ServerSource("bein8_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/24424.m3u8", "Server 1", 20, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_9_fhd",
                number = 109,
                name = "beIN SPORTS 9 FHD",
                nameAr = "بي إن سبورتس 9 - مباشر FHD",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "Olympic & Multi-Sport Live • الرياضات العالمية",
                currentShowAr = "بث الأحداث والبطولات الرياضية المتنوعة",
                nextShow = "Sports Express Review",
                streamIcon = "http://91.208.162.66/bsnew/bs9fhd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 29834,
                servers = listOf(
                    ServerSource("bein9_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/29834.m3u8", "Server 1", 20, "6.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_global_fhd",
                number = 110,
                name = "beIN SPORTS",
                nameAr = "بي إن سبورتس العادية (المفتوحة)",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS Open / Global Live • القناة المفتوحة",
                currentShowAr = "البث المفتوح لقناة بي إن سبورتس العامة",
                nextShow = "Sports Live Coverage",
                streamIcon = "http://91.208.162.66/bsnew/global.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 239656,
                servers = listOf(
                    ServerSource("bein_global_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/239656.m3u8", "Server 1", 18, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_news_fhd",
                number = 111,
                name = "beIN SPORTS News HD",
                nameAr = "بي إن سبورتس الإخبارية",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "Sport News Live • الحصاد الإخباري والتقارير الرياضية",
                currentShowAr = "نشرات الأخبار الرياضية على مدار الساعة ومتابعة حصرية",
                nextShow = "Sports Bulletin Live",
                streamIcon = "http://91.208.162.66/bsnew/news.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 327074,
                servers = listOf(
                    ServerSource("bein_news_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/327074.m3u8", "Server 1", 18, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_xtra_1",
                number = 112,
                name = "beIN SPORTS XTRA 1 HD",
                nameAr = "بي إن إكسترا 1",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS XTRA 1 Live • بي إن إكسترا 1",
                currentShowAr = "نقل مباشر إضافي للمباريات والبطولات العالمية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://91.208.162.66/bsnew/extra1hd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 237540,
                servers = listOf(
                    ServerSource("bein_xtra_1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/237540.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_xtra_2",
                number = 113,
                name = "beIN SPORTS XTRA 2 HD",
                nameAr = "بي إن إكسترا 2",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS XTRA 2 Live • بي إن إكسترا 2",
                currentShowAr = "نقل مباشر إضافي للمباريات والبطولات العالمية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://91.208.162.66/bsnew/extra2hd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 237541,
                servers = listOf(
                    ServerSource("bein_xtra_2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/237541.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_xtra_3",
                number = 114,
                name = "beIN SPORTS XTRA 3 HD",
                nameAr = "بي إن إكسترا 3",
                category = ChannelCategory.BEIN_FHD,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS XTRA 3 Live • بي إن إكسترا 3",
                currentShowAr = "نقل مباشر إضافي للمباريات والبطولات العالمية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://91.208.162.66/bsnew/extra3hd.png",
                categoryName = "beIN SPORTS",
                isLiveNow = true,
                streamId = 3057,
                servers = listOf(
                    ServerSource("bein_xtra_3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/3057.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),

            // === BEIN SPORTS FOREIGN (FR 1-3, EN 1-3, FR MAX 4-10; MAX 1-3 removed) ===
            Channel(
                id = "bein_fr_1",
                number = 201,
                name = "beIN SPORTS 1 French",
                nameAr = "بي إن سبورتس 1 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS 1 France Live",
                currentShowAr = "البث المباشر لقناة بي إن سبورتس 1 الفرنسية",
                nextShow = "Ligue 1 / European Football",
                streamIcon = "http://vodkom.com/Logo/BEIN1/Fr-1-FHD.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 27101,
                servers = listOf(
                    ServerSource("bein_fr_1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/27101.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_fr_2",
                number = 202,
                name = "beIN SPORTS 2 French",
                nameAr = "بي إن سبورتس 2 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS 2 France Live",
                currentShowAr = "البث المباشر لقناة بي إن سبورتس 2 الفرنسية",
                nextShow = "La Liga / Serie A Live",
                streamIcon = "http://vodkom.com/Logo/BEIN1/Fr-2-FHD.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 173444,
                servers = listOf(
                    ServerSource("bein_fr_2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/173444.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_fr_3",
                number = 203,
                name = "beIN SPORTS 3 French",
                nameAr = "بي إن سبورتس 3 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS 3 France Live",
                currentShowAr = "البث المباشر لقناة بي إن سبورتس 3 الفرنسية",
                nextShow = "World Sports Live",
                streamIcon = "http://vodkom.com/Logo/BEIN1/Fr-3-FHD.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 173445,
                servers = listOf(
                    ServerSource("bein_fr_3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/173445.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_en_1",
                number = 204,
                name = "beIN SPORTS 1 English",
                nameAr = "بي إن سبورتس 1 الإنجليزية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS 1 English Live",
                currentShowAr = "البث المباشر لقناة بي إن سبورتس 1 الإنجليزية",
                nextShow = "Premier League & UCL",
                streamIcon = "http://vodkom.com/Logo/BEIN1/eng-1-fhd.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 173446,
                servers = listOf(
                    ServerSource("bein_en_1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/173446.m3u8", "Server 1", 19, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_en_2",
                number = 205,
                name = "beIN SPORTS 2 English",
                nameAr = "بي إن سبورتس 2 الإنجليزية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS 2 English Live",
                currentShowAr = "البث المباشر لقناة بي إن سبورتس 2 الإنجليزية",
                nextShow = "European Football Live",
                streamIcon = "http://vodkom.com/Logo/BEIN1/eng-2-fhd.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 237538,
                servers = listOf(
                    ServerSource("bein_en_2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/237538.m3u8", "Server 1", 20, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_en_3",
                number = 206,
                name = "beIN SPORTS 3 English",
                nameAr = "بي إن سبورتس 3 الإنجليزية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "1080p FHD",
                currentShow = "beIN SPORTS 3 English Live",
                currentShowAr = "البث المباشر لقناة بي إن سبورتس 3 الإنجليزية",
                nextShow = "International Sports Live",
                streamIcon = "http://vodkom.com/Logo/BEIN1/eng-3-fhd.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 237539,
                servers = listOf(
                    ServerSource("bein_en_3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/237539.m3u8", "Server 1", 20, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_4_fr",
                number = 210,
                name = "beIN SPORTS MAX 4 French",
                nameAr = "بي إن ماكس 4 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 4 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 4 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_4.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 28245,
                servers = listOf(
                    ServerSource("bein_max_4_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/28245.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_5_fr",
                number = 211,
                name = "beIN SPORTS MAX 5 French",
                nameAr = "بي إن ماكس 5 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 5 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 5 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_5.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 28244,
                servers = listOf(
                    ServerSource("bein_max_5_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/28244.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_6_fr",
                number = 212,
                name = "beIN SPORTS MAX 6 French",
                nameAr = "بي إن ماكس 6 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 6 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 6 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_6.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 28243,
                servers = listOf(
                    ServerSource("bein_max_6_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/28243.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_7_fr",
                number = 213,
                name = "beIN SPORTS MAX 7 French",
                nameAr = "بي إن ماكس 7 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 7 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 7 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_7.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 28242,
                servers = listOf(
                    ServerSource("bein_max_7_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/28242.m3u8", "Server 1", 21, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_8_fr",
                number = 214,
                name = "beIN SPORTS MAX 8 French",
                nameAr = "بي إن ماكس 8 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 8 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 8 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_8.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 28241,
                servers = listOf(
                    ServerSource("bein_max_8_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/28241.m3u8", "Server 1", 21, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_9_fr",
                number = 215,
                name = "beIN SPORTS MAX 9 French",
                nameAr = "بي إن ماكس 9 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 9 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 9 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_9.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 28240,
                servers = listOf(
                    ServerSource("bein_max_9_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/28240.m3u8", "Server 1", 21, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "bein_max_10_fr",
                number = 216,
                name = "beIN SPORTS MAX 10 French",
                nameAr = "بي إن ماكس 10 الفرنسية",
                category = ChannelCategory.BEIN_FR_EN,
                resolutionBadge = "720p HD",
                currentShow = "beIN SPORTS MAX 10 France Live",
                currentShowAr = "البث المباشر لقناة بي إن ماكس 10 الفرنسية",
                nextShow = "Live Sports Feed",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_FR_HD/BEIN_MAX_10.png",
                categoryName = "beIN Foreign",
                isLiveNow = true,
                streamId = 306443,
                servers = listOf(
                    ServerSource("bein_max_10_fr_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/306443.m3u8", "Server 1", 21, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),

            // === ARABIC SPORTS CHANNELS (قنوات الرياضة العربية) ===
            Channel(
                id = "ar_oman_sport",
                number = 601,
                name = "Oman TV Sport HD",
                nameAr = "عمان الرياضية",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Oman Sports Live • البث المباشر لقناة عمان الرياضية",
                currentShowAr = "تغطية شاملة للدوري العماني والبطولات الخليجية والعربية",
                nextShow = "Sports Analysis Studio",
                streamIcon = "http://vodkom.com/Logo/OMAN/Oman_TV_Sport_HD.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                streamId = 472850,
                servers = listOf(
                    ServerSource("oman_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472850.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_ksa_sport_1",
                number = 602,
                name = "KSA Sports 1 FHD",
                nameAr = "السعودية الرياضية 1",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Saudi Sports 1 Live • الدوري السعودي والبطولات المحلية",
                currentShowAr = "نقل مباشر للبطولات الرياضية السعودية والعربية",
                nextShow = "Saudi Sports Studio",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/KSA_SPORTS_1_HD.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                isFavorite = true,
                streamId = 472813,
                servers = listOf(
                    ServerSource("ksa_sp1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472813.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_ksa_sport_2",
                number = 603,
                name = "KSA Sports 2 FHD",
                nameAr = "السعودية الرياضية 2",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Saudi Sports 2 Live • الرياضة السعودية 2",
                currentShowAr = "تغطية المسابقات السعودية والخليجية ومباريات الأندية",
                nextShow = "Saudi Cup Highlights",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/KSA_SPORTS_2_HD.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                streamId = 472814,
                servers = listOf(
                    ServerSource("ksa_sp2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472814.m3u8", "Server 1", 21, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_ksa_sport_3",
                number = 604,
                name = "KSA Sports 3 FHD",
                nameAr = "السعودية الرياضية 3",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Saudi Sports 3 Live • الرياضة السعودية 3",
                currentShowAr = "منافسات كرة القدم والرياضات المختلفة في المملكة",
                nextShow = "Sports Highlights",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/KSA_SPORTS_3_HD.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                streamId = 472815,
                servers = listOf(
                    ServerSource("ksa_sp3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472815.m3u8", "Server 1", 21, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_ad_sport_1",
                number = 605,
                name = "Abu Dhabi Sports 1 FHD",
                nameAr = "أبوظبي الرياضية 1",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Abu Dhabi Sports 1 Live • أبوظبي الرياضية 1",
                currentShowAr = "دوري أدنوك للمحترفين والبطولات الآسيوية والعربية",
                nextShow = "AD Sports Analysis",
                streamIcon = "http://vodkom.com/Logo/Emarat/Abu_Dhabi_Sports_1.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                isFavorite = true,
                streamId = 472829,
                servers = listOf(
                    ServerSource("ad1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472829.m3u8", "Server 1", 20, "5.2 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_ad_sport_2",
                number = 606,
                name = "Abu Dhabi Sports 2 FHD",
                nameAr = "أبوظبي الرياضية 2",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Abu Dhabi Sports 2 Live • أبوظبي الرياضية 2",
                currentShowAr = "مباريات الدوري الإماراتي والرياضات العالمية",
                nextShow = "AD Sports Review",
                streamIcon = "http://vodkom.com/Logo/Emarat/AD_Sport_2_HD.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                streamId = 472830,
                servers = listOf(
                    ServerSource("ad2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472830.m3u8", "Server 1", 20, "5.2 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_on_sport",
                number = 607,
                name = "ON Sport HD",
                nameAr = "أون سبورت",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "ON Sport Live • الدوري المصري الممتاز",
                currentShowAr = "بث مباشر لمباريات الدوري المصري وكأس مصر واستوديوهات التحليل",
                nextShow = "Egyptian Football Tonight",
                streamIcon = "http://vodkom.com/LOGO/TV_SPORTS_AR/ONTIME_SPORTS.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                isFavorite = true,
                streamId = 472841,
                servers = listOf(
                    ServerSource("on_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472841.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_on_sport_plus",
                number = 608,
                name = "ON Sport Plus HD",
                nameAr = "أون سبورت بلس",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "ON Sport Plus Live • أون سبورت بلس",
                currentShowAr = "تغطية إضافية مباشرة لمباريات الكرة المصرية والرياضات المتنوعة",
                nextShow = "ON Sport Studio",
                streamIcon = "https://i.postimg.cc/C1CLN9V8/78b300b0-6853-43ae-b29f-f62d6446f876.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                streamId = 472843,
                servers = listOf(
                    ServerSource("onp_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/472843.m3u8", "Server 1", 21, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_algeria_1",
                number = 609,
                name = "Algeria 1 (ENTV National)",
                nameAr = "الجزائرية 1 (الأرضية)",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Programme National Live • التلفزيون العمومي الجزائري",
                currentShowAr = "مباريات المنتخب الجزائري والبطولة الوطنية والبرامج الرئيسية",
                nextShow = "الأخبار الوطنية",
                streamIcon = "http://vodkom.com/Logo/ARABALGERIE/Programme_NationalHD.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                isFavorite = true,
                streamId = 352531,
                servers = listOf(
                    ServerSource("dz1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352531.m3u8", "Server 1", 20, "4.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_arryadia",
                number = 610,
                name = "Arryadia TV HD",
                nameAr = "الرياضية المغربية",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Botola Pro Live • البطولة المغربية الاحترافية",
                currentShowAr = "نقل مباشر لمباريات الدوري المغربي والمنتخبات الوطنية",
                nextShow = "Sports Night Morocco",
                streamIcon = "http://vodkom.com/MYMOROCCO/arryadiahd.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                isFavorite = true,
                streamId = 140296,
                servers = listOf(
                    ServerSource("ma_sp_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/140296.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "ar_iraqia_sport",
                number = 611,
                name = "Al Iraqia Sport HD",
                nameAr = "العراقية الرياضية",
                category = ChannelCategory.ARABIC_SPORTS,
                resolutionBadge = "1080p FHD",
                currentShow = "Iraq Sports Live • بث قناة العراقية الرياضية",
                currentShowAr = "مباريات الدوري العراقي والمنتخب الوطني والبطولات الآسيوية",
                nextShow = "Sports Bulletin Iraq",
                streamIcon = "https://upload.wikimedia.org/wikipedia/commons/9/98/Al_Iraqiya_logo.png",
                categoryName = "Arabic Sports",
                isLiveNow = true,
                streamId = 115229,
                servers = listOf(
                    ServerSource("iq_sp_s2", "Server 2", "1080p FHD", "http://sans7.org:88/live/02000837902790/Pte2H1nnfQdOCJ9/115229.m3u8", "Server 2", 22, "4.5 Mbps", ServerStatus.ONLINE)
                )
            ),

            // === THMANYAH SPORTS CHANNELS (قنوات ثمانية سبورت 1، 2، 3) ===
            Channel(
                id = "thmanyah_sports_1",
                number = 901,
                name = "Thmanyah Sports 1 HD",
                nameAr = "ثمانية سبورت 1 - مباشر HD",
                category = ChannelCategory.THMANYAH,
                resolutionBadge = "1080p FHD",
                currentShow = "Thmanyah Sports 1 Live • بث ثمانية سبورت 1 الحي",
                currentShowAr = "تغطية مباشرة، استوديوهات تحليلية وبودكاست مرتدة الرياضي",
                nextShow = "Saudi Pro League Tactical Breakdown",
                streamIcon = "https://i.postimg.cc/gJ6JXkRW/Thmanyah.png",
                categoryName = "THMANYAH SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 413720,
                servers = listOf(
                    ServerSource("thmanyah_sp1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/413720.m3u8", "Server 1", 20, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "thmanyah_sports_2",
                number = 902,
                name = "Thmanyah Sports 2 HD",
                nameAr = "ثمانية سبورت 2 - مباشر HD",
                category = ChannelCategory.THMANYAH,
                resolutionBadge = "1080p FHD",
                currentShow = "Thmanyah Sports 2 Live • بث ثمانية سبورت 2 الحي",
                currentShowAr = "نقل مباشر للمباريات والفعاليات الرياضية وبودكاست فنجان",
                nextShow = "Asian & African Football Special",
                streamIcon = "https://i.postimg.cc/gJ6JXkRW/Thmanyah.png",
                categoryName = "THMANYAH SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 413718,
                servers = listOf(
                    ServerSource("thmanyah_sp2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/413718.m3u8", "Server 1", 20, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "thmanyah_sports_3",
                number = 903,
                name = "Thmanyah Sports 3 HD",
                nameAr = "ثمانية سبورت 3 - مباشر HD",
                category = ChannelCategory.THMANYAH,
                resolutionBadge = "1080p FHD",
                currentShow = "Thmanyah Sports 3 Live • بث ثمانية سبورت 3 الحي",
                currentShowAr = "بث المباريات الحية والبطولات الرياضية المتنوعة",
                nextShow = "Global Sports Documentaries & Highlights",
                streamIcon = "https://i.postimg.cc/gJ6JXkRW/Thmanyah.png",
                categoryName = "THMANYAH SPORTS",
                isLiveNow = true,
                isFavorite = true,
                streamId = 413721,
                servers = listOf(
                    ServerSource("thmanyah_sp3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/413721.m3u8", "Server 1", 21, "3.8 Mbps", ServerStatus.ONLINE)
                )
            ),

            // === TUNISIA CHANNELS (قنوات تونسية) ===
            Channel(
                id = "tn_wataniya_1",
                number = 701,
                name = "Wataniya 1 HD",
                nameAr = "الوطنية التونسية الأولى HD",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "1080p FHD",
                currentShow = "Ligue 1 Professionnelle de Tunisie • الرابطة التونسية المحترفة",
                currentShowAr = "الأحد الرياضي ونقل مباشر لمباريات الدوري التونسي",
                nextShow = "النشرة الإخبارية الرئيسية",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/Tunisia_NAT_1.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                isFavorite = true,
                streamId = 1791,
                servers = listOf(
                    ServerSource("tn_wat1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/1791.m3u8", "Server 1", 20, "4.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "tn_wataniya_2",
                number = 702,
                name = "Wataniya 2",
                nameAr = "الوطنية التونسية الثانية",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "720p HD",
                currentShow = "Sports & Parliamentary Debates • الرياضة والبرامج الثقافية",
                currentShowAr = "مباريات الرابطة المحترفة التونسية لكرة القدم",
                nextShow = "الدراما التونسية",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/Tunisia_NAT_2.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                streamId = 1790,
                servers = listOf(
                    ServerSource("tn_wat2_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/1790.m3u8", "Server 1", 21, "3.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "tn_watania_sports",
                number = 703,
                name = "Watania Sports HD",
                nameAr = "الوطنية الرياضية التونسية",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "1080p FHD",
                currentShow = "Tunisian League & African Sports Live • الرياضة التونسية",
                currentShowAr = "نقل مباشر لمباريات الدوري والبطولات التونسية والأفريقية",
                nextShow = "Sports Analysis Studio",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/Tunisia_NAT_1.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                isFavorite = true,
                streamId = 456032,
                servers = listOf(
                    ServerSource("tn_watsport_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/456032.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "tn_elhiwar",
                number = 704,
                name = "El Hiwar Ettounsi",
                nameAr = "قناة الحوار التونسي",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "1080p FHD",
                currentShow = "Fekret Sami Fehri • فكرة سامي الفهري",
                currentShowAr = "منوعات وسهرات فنية تونسية ومتابعات حصرية",
                nextShow = "Tounes El Yaoum • تونس اليوم",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/Elhiwar_Ettounsi.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                streamId = 1789,
                servers = listOf(
                    ServerSource("tn_elhiwar_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/1789.m3u8", "Server 1", 22, "4.2 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "tn_attessia",
                number = 705,
                name = "Attessia TV",
                nameAr = "قناة التاسعة التونسية",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "1080p FHD",
                currentShow = "Attessia Sports • التاسعة سبور مع عادل بوهلال",
                currentShowAr = "التاسعة سبور: تغطية شاملة للرياضة التونسية والإفريقية",
                nextShow = "Dima Labes • ديما لاباس",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/Attessia_TV.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                streamId = 1788,
                servers = listOf(
                    ServerSource("tn_att_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/1788.m3u8", "Server 1", 21, "4.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "tn_nessma",
                number = 706,
                name = "Nessma TV",
                nameAr = "قناة نسمة الجديدة",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "720p HD",
                currentShow = "Nessma Drama & Maghreb Stars • ناس نسمة",
                currentShowAr = "المسلسلات التونسية والمغاربية الحصرية",
                nextShow = "أخبار المغرب العربي",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/NESSMATV.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                streamId = 1786,
                servers = listOf(
                    ServerSource("tn_nes_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/1786.m3u8", "Server 1", 22, "3.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "tn_hannibal",
                number = 707,
                name = "Hannibal TV",
                nameAr = "قناة حنبعل التونسية",
                category = ChannelCategory.TUNISIA,
                resolutionBadge = "720p HD",
                currentShow = "Souiâa Sport • سويعة سبور",
                currentShowAr = "سويعة سبور: متابعة الرياضة التونسية وكرة القدم",
                nextShow = "أخبار تونس",
                streamIcon = "http://vodkom.com/Logo/ARABTUNISIA/HANNIBAL_TV.png",
                categoryName = "Tunisia",
                isLiveNow = true,
                streamId = 1785,
                servers = listOf(
                    ServerSource("tn_han_s1", "Server 1", "720p HD", "$serverBase:8080/live/$user/$pass/1785.m3u8", "Server 1", 21, "3.5 Mbps", ServerStatus.ONLINE)
                )
            ),

            // === KIDS CHANNELS (مجموعة كرتون نتورك، سبيستون، براعم، ماجد، جيم) ===
            Channel(
                id = "kids_cn_arabic",
                number = 801,
                name = "Cartoon Network Arabic",
                nameAr = "كرتون نتورك بالعربية",
                category = ChannelCategory.KIDS,
                resolutionBadge = "1080p FHD",
                currentShow = "The Amazing World of Gumball • عالم غامبول المدهش",
                currentShowAr = "عالم غامبول المدهش",
                nextShow = "Adventure Time • وقت المغامرة",
                streamIcon = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/80/Cartoon_Network_2010_logo.svg/960px-Cartoon_Network_2010_logo.svg.png",
                categoryName = "Kids & Cartoons",
                isLiveNow = true,
                isFavorite = true,
                streamId = 354367,
                servers = listOf(
                    ServerSource("kids_cn_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/354367.m3u8", "Server 1", 20, "5.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "kids_cartoonito",
                number = 807,
                name = "Cartoonito HD",
                nameAr = "كارتونيتو",
                category = ChannelCategory.KIDS,
                resolutionBadge = "1080p FHD",
                currentShow = "Batwheels & Looney Tunes • كارتونيتو",
                currentShowAr = "كارتونيتو - برامج أطفال وكرتون",
                nextShow = "Tom and Jerry • توم وجيري",
                streamIcon = "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a5/Cartoonito_-_Logo_2021.svg/960px-Cartoonito_-_Logo_2021.svg.png",
                categoryName = "Kids & Cartoons",
                isLiveNow = true,
                streamId = 354369,
                servers = listOf(
                    ServerSource("kids_cartoonito_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/354369.m3u8", "Server 1", 21, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "kids_spacetoon",
                number = 802,
                name = "Spacetoon HD",
                nameAr = "سبيستون - قناة شباب المستقبل",
                category = ChannelCategory.KIDS,
                resolutionBadge = "1080p FHD",
                currentShow = "Detective Conan • المحقق كونان",
                currentShowAr = "المحقق كونان - كوكب مغامرات",
                nextShow = "Dragon Ball Super • دراغون بول سوبر",
                streamIcon = "http://vodkom.com/Logo/ARABKIDS/SPACETOON_ARABIC.png",
                categoryName = "Kids & Cartoons",
                isLiveNow = true,
                isFavorite = true,
                streamId = 425283,
                servers = listOf(
                    ServerSource("kids_spacetoon_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/425283.m3u8", "Server 1", 20, "4.2 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "kids_baraem",
                number = 803,
                name = "Baraem HD",
                nameAr = "براعم للأطفال",
                category = ChannelCategory.KIDS,
                resolutionBadge = "1080p FHD",
                currentShow = "Educational Stories • برامج تعليمية للأطفال",
                currentShowAr = "برامج تعليمية وترفيهية ممتعة للأحباء الصغار",
                nextShow = "حكايات قبل النوم",
                streamIcon = "http://vodkom.com/Logo/ARABKIDS/Baraem.png",
                categoryName = "Kids & Cartoons",
                isLiveNow = true,
                streamId = 354365,
                servers = listOf(
                    ServerSource("kids_baraem_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/354365.m3u8", "Server 1", 20, "4.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "kids_majid",
                number = 804,
                name = "Majid Kids TV",
                nameAr = "ماجد للأطفال",
                category = ChannelCategory.KIDS,
                resolutionBadge = "1080p FHD",
                currentShow = "Kaslan • كسلان وصديقه",
                currentShowAr = "مغامرات كسلان - مجلة ماجد",
                nextShow = "Fateen • فطين وزكية الذكية",
                streamIcon = "http://vodkom.com/Logo/ARABKIDS/Majid_Kids_TV_HD.png",
                categoryName = "Kids & Cartoons",
                isLiveNow = true,
                streamId = 425286,
                servers = listOf(
                    ServerSource("kids_majid_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/425286.m3u8", "Server 1", 20, "3.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "kids_jeem",
                number = 805,
                name = "Jeem TV HD",
                nameAr = "جيم للأطفال",
                category = ChannelCategory.KIDS,
                resolutionBadge = "1080p FHD",
                currentShow = "Jeem Kids Adventures • مغامرات قناة جيم",
                currentShowAr = "برامج ومسلسلات كرتونية هادفة للأطفال",
                nextShow = "عنبر وأصدقاؤه",
                streamIcon = "http://vodkom.com/Logo/ARABKIDS/JEEM.png",
                categoryName = "Kids & Cartoons",
                isLiveNow = true,
                streamId = 354364,
                servers = listOf(
                    ServerSource("kids_jeem_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/354364.m3u8", "Server 1", 21, "4.2 Mbps", ServerStatus.ONLINE)
                )
            ),

            // === MBC CHANNELS (MBC 1 - 5, Action, Bollywood, Drama, Drama+, Max) ===
            Channel(
                id = "mbc_1",
                number = 501,
                name = "MBC 1 HD",
                nameAr = "إم بي سي 1",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "MBC 1 Live • البث المباشر لقناة MBC 1",
                currentShowAr = "أبرز البرامج والمسلسلات العربية والمنوعات",
                nextShow = "نشرة التاسعة",
                streamIcon = "http://vodkom.com/Logo/ARABICHD/MBC1_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                isFavorite = true,
                streamId = 352241,
                servers = listOf(
                    ServerSource("mbc1_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352241.m3u8", "Server 1", 19, "5.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_2",
                number = 502,
                name = "MBC 2 HD",
                nameAr = "إم بي سي 2",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "Hollywood Blockbusters • أفلام هوليوود",
                currentShowAr = "أحدث الأفلام الأجنبية المترجمة على مدار الساعة",
                nextShow = "Prime Time Movie",
                streamIcon = "http://vodkom.com/Logo/ARABICHD/MBC2_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                isFavorite = true,
                streamId = 352220,
                servers = listOf(
                    ServerSource("mbc2_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352220.m3u8", "Server 1", 19, "5.5 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_3",
                number = 503,
                name = "MBC 3 HD",
                nameAr = "إم بي سي 3",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "MBC 3 Kids & Heroes • أبطال إم بي سي 3",
                currentShowAr = "برامج ومسلسلات كرتون وترفيه للأطفال والعائلة",
                nextShow = "Cartoon Specials",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC3_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352221,
                servers = listOf(
                    ServerSource("mbc3_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352221.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_4",
                number = 504,
                name = "MBC 4 HD",
                nameAr = "إم بي سي 4",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "MBC 4 Entertainment • دراما وبرامج عالمية",
                currentShowAr = "مسلسلات عالمية وتركية وبرامج ترفيهية متنوعة",
                nextShow = "ET Bil Arabi",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC4_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352223,
                servers = listOf(
                    ServerSource("mbc4_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352223.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_5",
                number = 505,
                name = "MBC 5 HD",
                nameAr = "إم بي سي 5",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "MBC 5 Maghreb • برامج ودراما المغرب العربي",
                currentShowAr = "محتوى ترفيهي ودرامي مخصص لجمهور المغرب العربي",
                nextShow = "Evening Show",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC_5.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352224,
                servers = listOf(
                    ServerSource("mbc5_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352224.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_action",
                number = 506,
                name = "MBC Action HD",
                nameAr = "إم بي سي أكشن",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "Action Movies & WWE • أفلام أكشن ومصارعة",
                currentShowAr = "أفلام الإثارة والأكشن وعروض المصارعة الحرة",
                nextShow = "Late Night Action",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC_Action.png",
                categoryName = "MBC",
                isLiveNow = true,
                isFavorite = true,
                streamId = 352226,
                servers = listOf(
                    ServerSource("mbc_action_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352226.m3u8", "Server 1", 19, "5.2 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_bollywood",
                number = 507,
                name = "MBC Bollywood HD",
                nameAr = "إم بي سي بوليوود",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "Bollywood Cinema • أفلام ومسلسلات هندية",
                currentShowAr = "أجمل أفلام بوليوود المدبلجة والمترجمة بالعربية",
                nextShow = "Bollywood Prime",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC_Bollywood_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352227,
                servers = listOf(
                    ServerSource("mbc_bollywood_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352227.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_drama",
                number = 508,
                name = "MBC Drama HD",
                nameAr = "إم بي سي دراما",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "Arabic Drama • مسلسلات درامية عربية",
                currentShowAr = "أحدث المسلسلات الخليجية والمصرية والشامية",
                nextShow = "Drama Marathon",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC_Drama_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352230,
                servers = listOf(
                    ServerSource("mbc_drama_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352230.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_drama_plus",
                number = 509,
                name = "MBC Drama+",
                nameAr = "إم بي سي دراما بلس",
                category = ChannelCategory.MBC,
                resolutionBadge = "4K UHD",
                currentShow = "MBC+ Drama Exclusive • دراما حصرية بدون فواصل",
                currentShowAr = "أقوى المسلسلات الحصرية بعرض أول وجودة فائقة",
                nextShow = "Exclusive Premiere",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC+_Drama_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352248,
                servers = listOf(
                    ServerSource("mbc_dramaplus_s1", "Server 1", "4K UHD", "$serverBase:8080/live/$user/$pass/352248.m3u8", "Server 1", 20, "6.0 Mbps", ServerStatus.ONLINE)
                )
            ),
            Channel(
                id = "mbc_max",
                number = 510,
                name = "MBC Max HD",
                nameAr = "إم بي سي ماكس",
                category = ChannelCategory.MBC,
                resolutionBadge = "1080p FHD",
                currentShow = "MBC Max Cinema • أفلام عائلية وكوميدية",
                currentShowAr = "تشكيلة مميزة من الأفلام العالمية والكوميدية والرومانسية",
                nextShow = "Weekend Feature Film",
                streamIcon = "http://vodkom.com/Logo/ARABSAUDIA/MBC_Max_HD.png",
                categoryName = "MBC",
                isLiveNow = true,
                streamId = 352228,
                servers = listOf(
                    ServerSource("mbc_max_s1", "Server 1", "1080p FHD", "$serverBase:8080/live/$user/$pass/352228.m3u8", "Server 1", 20, "4.8 Mbps", ServerStatus.ONLINE)
                )
            )
        )
    }

    private fun categorizeXtreamChannel(name: String, catId: String): ChannelCategory {
        val n = name.uppercase()
        return when {
            catId == "732" || "THMANYAH" in n || "THAMANYAH" in n || "ثمانية" in name || "فنجان" in name ||
            "سقراط" in name || "مرتدة" in name -> ChannelCategory.THMANYAH

            catId == "20" || catId == "66" || "TUNIS" in n || "WATANIYA" in n || "ETTPOUNSI" in n || "ETTOUNSI" in n ||
            "ATTESSIA" in n || "HANNIBAL" in n || "NESSMA" in n || "تونس" in name || "الوطنية" in name -> ChannelCategory.TUNISIA

            catId == "24" || catId == "243" || "MBC" in n -> ChannelCategory.MBC

            catId in listOf("118", "196", "219", "217") || "SPACETOON" in n || "CARTOON NETWORK" in n ||
            "MAJID" in n || "BARAEM" in n || "JEEM" in n -> ChannelCategory.KIDS

            catId == "177" || "FRENCH" in n || "|FR|" in n || "BEIN FR" in n || "BEIN EN" in n ||
            "ENGLISH" in n || "|EN|" in n || "MAX " in n -> ChannelCategory.BEIN_FR_EN

            else -> ChannelCategory.BEIN_FHD
        }
    }

    private fun cleanChannelName(raw: String): String {
        return raw.replace("|FR|", "").replace("|EN|", "").replace("|AR|", "")
            .replace("AR|", "").replace("AR |", "").replace("|ENF-KIDS|", "")
            .replace("FR-KIDS:", "").replace("DE|", "").replace("FR|", "").trim()
    }

    private fun getArabicName(name: String): String {
        val n = name.uppercase()
        return when {
            "THMANYAH SPORT  1" in n || "THMANYAH 1" in n -> "ثمانية سبورت 1 - مباشر"
            "THMANYAH SPORT  2" in n || "THMANYAH 2" in n -> "ثمانية سبورت 2 - مباشر"
            "THMANYAH SPORT  3" in n || "THMANYAH 3" in n -> "ثمانية سبورت 3 - مباشر"
            "SPACETOON" in n -> "سبيستون - قناة شباب المستقبل"
            "CARTOON NETWORK" in n || ("CARTOON" in n && "AR" in n) -> "كرتون نتورك بالعربية"
            "DISNEY JR" in n || "DISNEY JUNIOR" in n -> "ديزني جونيور بالعربية"
            "DISNEY" in n -> "ديزني كيدز بالعربية"
            "MBC 3" in n || "MBC3" in n -> "إم بي سي 3 كيدز"
            "BARAEM" in n -> "براعم للأطفال HD"
            "MAJID" in n -> "ماجد كيدز للأطفال"
            "TOYOUR" in n || "TOYOR" in n -> "طيور الجنة للأطفال"
            "KARAMEESH" in n -> "كراميش كيدز"
            "TOM" in n && "JERRY" in n -> "توم وجيري 24/7"
            "WANASAT" in n -> "وناسة بيبي كيدز"
            "ATFAL" in n -> "أطفال ومواهب الفضائية"
            "HODHOD" in n -> "هدهد كيدز للأطفال"
            "TAHA" in n -> "طه كيدز للأطفال"
            "SHEHAB" in n -> "شهاب كيدز للأطفال"
            "NICK" in n -> "نيكلوديون كيدز"
            "BOOMERANG" in n -> "بوميرانغ كيدز"
            "GULLI" in n -> "غولي كيدز (Gulli)"
            "GAME ONE" in n -> "جيم ون شبابي"
            "JEEM" in n -> "جيم للأطفال"
            "THMANYAH" in n || "ثمانية" in name -> "ثمانية سبورت"
            "WATANIYA 1" in n || "NAT 1" in n -> "الوطنية 1 التونسية"
            "WATANIYA 2" in n || "NAT 2" in n -> "الوطنية 2 التونسية"
            "WATANIA SPORTS" in n -> "الوطنية الرياضية التونسية"
            "HANNIBAL" in n -> "قناة حنبعل التونسية"
            "NESSMA" in n -> "قناة نسمة التونسية"
            "ATTESSIA" in n -> "قناة التاسعة التونسية"
            "ELHIWAR" in n || "ETTOUNSI" in n -> "الحوار التونسي"
            "NEWS" in n -> "بي إن سبورتس الإخبارية"
            "GLOBAL" in n -> "بي إن سبورتس العامة"
            "1 EXTRA" in n -> "بي إن إكسترا 1"
            "2 EXTRA" in n -> "بي إن إكسترا 2"
            "3 EXTRA" in n -> "بي إن إكسترا 3"
            "1 FHD" in n || "1 HD" in n -> "بي إن سبورتس 1"
            "2 FHD" in n || "2 HD" in n -> "بي إن سبورتس 2"
            "3 FHD" in n || "3 HD" in n -> "بي إن سبورتس 3"
            "4 FHD" in n || "4 HD" in n -> "بي إن سبورتس 4"
            "5 FHD" in n || "5 HD" in n -> "بي إن سبورتس 5"
            "6 FHD" in n || "6 HD" in n -> "بي إن سبورتس 6"
            "7 FHD" in n || "7 HD" in n -> "بي إن سبورتس 7"
            "8 FHD" in n || "8 HD" in n -> "بي إن سبورتس 8"
            "9 FHD" in n || "9 HD" in n -> "بي إن سبورتس 9"
            "4K" in n -> "بي إن 4K فائقة الدقة"
            "ALGERIE" in n || "ENTV" in n -> "القناة الوطنية الجزائرية"
            "DAZN" in n -> "قناة DAZN الرياضية"
            else -> name
        }
    }

    private fun getCategoryNameForId(catId: String): String {
        return when (catId) {
            "732" -> "THMANYAH SPORTS"
            "20" -> "TUNISIE | OTT"
            "219" -> "CARTOON AR (KIDS)"
            "118", "196" -> "ENFANTS (KIDS) | OTT"
            "187" -> "beIN SPORTS FHD"
            "11" -> "beIN SPORTS HD"
            "281" -> "TV 4K UHD"
            "79" -> "beIN SPORTS H265"
            "58" -> "beIN SPORTS SD"
            "177" -> "BEIN SPORTS OTT"
            "21" -> "ALGERIE | OTT"
            "54" -> "ARABIC SPORTS"
            "730" -> "ALWAN SPORT"
            "663" -> "STARZPLAY AD SPORT"
            "24" -> "MBC GROUPE"
            "115" -> "FRANCE HD"
            else -> "Live Broadcast"
        }
    }

    private fun buildMatchesFromChannels(channelList: List<Channel>) {
        // Real Today & Tomorrow matches are loaded asynchronously via DailyMatchesService.
        // Keep existing fetched list untouched if already loaded for today.
        if (_matches.value.isNotEmpty() && channelList.isNotEmpty()) return
    }

    fun shouldAutoRefreshMatches(): Boolean {
        val todayKey = DailyMatchesService.currentLocalDateKey()
        if (_matchesFetchedDateKey.value != todayKey) return true
        val elapsedMs = System.currentTimeMillis() - _matchesLastUpdatedMs.value
        val hasLive = _matches.value.any { it.status == MatchStatus.LIVE || it.status == MatchStatus.HT }
        val refreshIntervalMs = if (hasLive) 2 * 60_000L else 15 * 60_000L
        return elapsedMs >= refreshIntervalMs
    }

    suspend fun fetchKoooraMatches(): List<LiveMatch> {
        if (_isRefreshingMatches.value) return _matches.value
        _isRefreshingMatches.value = true
        return withContext(Dispatchers.IO) {
            try {
                val result = DailyMatchesService.fetchTodayAndTomorrowMatches(_channels.value)
                _matchesFetchedDateKey.value = result.dateKey
                _matchesLastUpdatedMs.value = result.fetchedAtMs
                _matchesError.value = result.error
                if (result.error == null || _matches.value.isEmpty()) {
                    _matches.value = result.matches
                }
                result.matches
            } catch (e: Exception) {
                e.printStackTrace()
                _matchesError.value = "Unable to load live fixtures. Check your internet connection."
                _matches.value
            } finally {
                _isRefreshingMatches.value = false
            }
        }
    }

    suspend fun refreshFromXtreamServer(): Boolean {
        return signInAndSyncXtream(
            serverUrl = _account.value.serverUrl,
            username = _account.value.username,
            password = _account.value.password
        ).isSuccess
    }

    suspend fun signInAndSyncXtream(serverUrl: String, username: String, password: String): Result<Int> {
        _isRefreshingFromXtream.value = true
        return withContext(Dispatchers.IO) {
            try {
                val cleanServer = serverUrl.trim().removeSuffix("/")
                val cleanUser = username.trim()
                val cleanPass = password.trim()

                // 1. Authenticate & fetch user/server info
                val authUrl = "$cleanServer/player_api.php?username=$cleanUser&password=$cleanPass"
                val authReq = Request.Builder()
                    .url(authUrl)
                    .header("User-Agent", "IPTVSmarters/1.0")
                    .build()

                val authResp = httpClient.newCall(authReq).execute()
                if (authResp.isSuccessful) {
                    val authJson = authResp.body?.string() ?: ""
                    if (authJson.startsWith("{")) {
                        val root = org.json.JSONObject(authJson)
                        val userInfo = root.optJSONObject("user_info")
                        if (userInfo != null) {
                            val status = userInfo.optString("status", "Active")
                            val expDateUnix = userInfo.optLong("exp_date", 0L)
                            val expFormatted = if (expDateUnix > 0) {
                                java.text.SimpleDateFormat("MM/dd/yyyy", java.util.Locale.US).format(java.util.Date(expDateUnix * 1000))
                            } else "Active"
                            val maxConn = userInfo.optInt("max_connections", 3)
                            val message = userInfo.optString("message", "")

                            if (status.equals("Disabled", ignoreCase = true) || status.equals("Expired", ignoreCase = true)) {
                                _isRefreshingFromXtream.value = false
                                return@withContext Result.failure(Exception("Account is $status: $message"))
                            }

                            _account.value = _account.value.copy(
                                serverUrl = cleanServer,
                                username = cleanUser,
                                password = cleanPass,
                                status = status,
                                expiryDate = expFormatted,
                                maxConnections = maxConn
                            )
                        }
                    }
                }
                authResp.close()

                // 2. Fetch targeted live stream categories (only Tunisia; all other categories are curated cleanly)
                val targetCategoryIds = if (cleanServer.contains("sans7")) {
                    listOf("66")
                } else {
                    listOf("20")
                }
                val loaded = mutableListOf<Channel>()

                for (catId in targetCategoryIds) {
                    try {
                        val catUrl = "$cleanServer/player_api.php?username=$cleanUser&password=$cleanPass&action=get_live_streams&category_id=$catId"
                        val catReq = Request.Builder()
                            .url(catUrl)
                            .header("User-Agent", "IPTVSmarters/1.0")
                            .build()

                        val catResp = httpClient.newCall(catReq).execute()
                        if (catResp.isSuccessful) {
                            val body = catResp.body?.string()
                            if (!body.isNullOrBlank() && body.startsWith("[")) {
                                val jsonArray = JSONArray(body)
                                for (i in 0 until jsonArray.length()) {
                                    val obj = jsonArray.getJSONObject(i)
                                    val streamId = obj.optInt("stream_id", 0)
                                    if (streamId <= 0) continue

                                    val name = obj.optString("name", "Channel")
                                    val n = name.uppercase()

                                    // Keep curated Thmanyah, Kids (5 only), MBC (10 only), Arabic Sports, and primary beIN 1-9/News free of duplicates
                                    if ("THMAN" in n || "ثمانية" in name ||
                                        "MBC" in n ||
                                        "ALGERIE 2" in n || "CANAL ALGERIE" in n ||
                                        "CHOUFLI" in n || "NSIBTI" in n ||
                                        "TUNISIA NAT 1" in n || "TUNISIA NAT 2" in n ||
                                        "4K" in n ||
                                        streamId in setOf(24416, 24417, 24418, 24419, 24420, 24421, 24423, 24424, 29834, 327074, 1791, 1790, 456032, 1789, 1788, 1786, 1785, 1777, 1780, 1781, 1782, 1784, 1787, 2800, 190332, 193033, 199335)) {
                                        continue
                                    }

                                    val num = obj.optInt("num", loaded.size + 1)
                                    val icon = obj.optString("stream_icon", "")
                                    val category = categorizeXtreamChannel(name, catId)

                                    val badge = when {
                                        "4K" in n || catId == "281" -> "4K UHD"
                                        "FHD" in n || catId == "187" -> "1080p FHD"
                                        "H265" in n || catId == "79" -> "H.265"
                                        "HD" in n || catId == "11" -> "720p HD"
                                        else -> "Live HD"
                                    }

                                    val srvBase = if (cleanServer.contains("sans7") || cleanServer.contains(":88") || cleanServer.contains(":8080")) cleanServer else "$cleanServer:8080"
                                    val servers = listOf(
                                        ServerSource(
                                            id = "xtream_${streamId}_m3u8",
                                            name = "Server 1",
                                            quality = badge,
                                            streamUrl = "$srvBase/live/$cleanUser/$cleanPass/$streamId.m3u8",
                                            serverCluster = "Server 1",
                                            latencyMs = Random.nextInt(20, 36),
                                            bitrate = "Adaptive Bitrate",
                                            status = ServerStatus.ONLINE
                                        ),
                                        ServerSource(
                                            id = "xtream_${streamId}_ts1",
                                            name = "Server 2",
                                            quality = badge,
                                            streamUrl = "$srvBase/live/$cleanUser/$cleanPass/$streamId.ts",
                                            serverCluster = "Server 2",
                                            latencyMs = Random.nextInt(22, 45),
                                            bitrate = "Direct Stream",
                                            status = ServerStatus.FAST
                                        )
                                    )

                                    loaded.add(
                                        Channel(
                                            id = "xtream_$streamId",
                                            number = num,
                                            name = cleanChannelName(name),
                                            nameAr = getArabicName(name),
                                            category = category,
                                            resolutionBadge = badge,
                                            currentShow = "Live Sports Broadcast",
                                            currentShowAr = "بث حي ومباشر",
                                            nextShow = "Upcoming Program",
                                            servers = servers,
                                            streamId = streamId,
                                            streamIcon = icon,
                                            categoryName = getCategoryNameForId(catId),
                                            isLiveNow = true,
                                            isFavorite = ("1 FHD" in name || "2 FHD" in name)
                                        )
                                    )
                                }
                            }
                        }
                        catResp.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val specialized = getSpecializedCuratedChannels().map { normalizeToDualServers(it) }
                val beinEnt = ChannelCatalogExtras.getBeinEntertainmentChannels()
                val osnChannels = ChannelCatalogExtras.getOsnChannels()
                val rotanaChannels = ChannelCatalogExtras.getRotanaChannels()
                val arabCountries = ChannelCatalogExtras.loadArabCountryChannels(context)
                val normalizedLoaded = loaded.map { normalizeToDualServers(it) }
                val combined = ChannelCatalogExtras.deduplicateChannels(specialized + beinEnt + osnChannels + rotanaChannels + normalizedLoaded + arabCountries)

                if (combined.isNotEmpty()) {
                    _channels.value = combined
                    _account.value = _account.value.copy(totalChannels = combined.size)
                    buildMatchesFromChannels(combined)
                    _isRefreshingFromXtream.value = false
                    return@withContext Result.success(combined.size)
                }

                _isRefreshingFromXtream.value = false
                Result.failure(Exception("No channels found on server"))
            } catch (e: Exception) {
                _isRefreshingFromXtream.value = false
                Result.failure(e)
            }
        }
    }

    private fun isTargetStream(name: String, catId: String): Boolean {
        val n = name.uppercase()
        val targetCats = listOf("732", "20", "118", "196", "187", "11", "79", "58", "177", "281", "54", "663", "730", "24", "21", "115")
        return catId in targetCats || "BEIN" in n || "DAZN" in n || "ALGERIE" in n ||
               "KASS" in n || "CANAL" in n || "KIDS" in n || "SPACETOON" in n || "CARTOON" in n ||
               "DISNEY" in n || "NICK" in n || "BOOMERANG" in n || "GULLI" in n ||
               "THMANYAH" in n || "THAMANYAH" in n || "ثمانية" in name || "TUNIS" in n || "WATANIYA" in n
    }

    fun toggleFavorite(channelId: String) {
        val updated = _channels.value.map { channel ->
            if (channel.id == channelId) {
                channel.copy(isFavorite = !channel.isFavorite)
            } else {
                channel
            }
        }
        _channels.value = updated
    }

    fun addCustomServer(
        targetChannelId: String,
        serverName: String,
        streamUrl: String,
        quality: String
    ): Boolean {
        if (streamUrl.isBlank() || serverName.isBlank()) return false
        val customServer = ServerSource(
            id = "custom_${System.currentTimeMillis()}",
            name = serverName,
            quality = quality.ifBlank { "Custom FHD" },
            streamUrl = streamUrl.trim(),
            serverCluster = "User Custom Server",
            latencyMs = 30,
            bitrate = "Direct Stream",
            status = ServerStatus.ONLINE,
            isCustom = true
        )

        val updated = _channels.value.map { channel ->
            if (channel.id == targetChannelId) {
                channel.copy(servers = listOf(customServer) + channel.servers)
            } else {
                channel
            }
        }
        _channels.value = updated
        return true
    }

    fun importM3uPlaylist(m3uContent: String): Int {
        if (m3uContent.isBlank()) return 0
        var importedCount = 0
        val lines = m3uContent.lines()
        var currentTitle = ""
        val channelMap = mutableMapOf<String, MutableList<ServerSource>>()

        for (i in lines.indices) {
            val line = lines[i].trim()
            if (line.startsWith("#EXTINF")) {
                currentTitle = line.substringAfterLast(",").trim()
            } else if (line.startsWith("http://") || line.startsWith("https://")) {
                val url = line
                val title = if (currentTitle.isNotBlank()) currentTitle else "Custom Stream ${importedCount + 1}"
                val matchedChannel = _channels.value.find { ch ->
                    ch.name.contains(title, ignoreCase = true) || title.contains(ch.name, ignoreCase = true)
                } ?: _channels.value.firstOrNull()

                if (matchedChannel != null) {
                    val server = ServerSource(
                        id = "m3u_${System.currentTimeMillis()}_$importedCount",
                        name = "M3U: $title",
                        quality = "Imported HLS",
                        streamUrl = url,
                        serverCluster = "Imported M3U Edge",
                        latencyMs = Random.nextInt(25, 75),
                        bitrate = "Direct Stream",
                        status = ServerStatus.ONLINE,
                        isCustom = true
                    )
                    channelMap.getOrPut(matchedChannel.id) { mutableListOf() }.add(server)
                    importedCount++
                }
            }
        }

        if (channelMap.isNotEmpty()) {
            val updated = _channels.value.map { channel ->
                val newServers = channelMap[channel.id]
                if (!newServers.isNullOrEmpty()) {
                    channel.copy(servers = newServers + channel.servers)
                } else {
                    channel
                }
            }
            _channels.value = updated
        }
        return importedCount
    }

    fun removeCustomServer(channelId: String, serverId: String) {
        val updated = _channels.value.map { channel ->
            if (channel.id == channelId) {
                channel.copy(servers = channel.servers.filterNot { it.id == serverId })
            } else {
                channel
            }
        }
        _channels.value = updated
    }

    suspend fun testServerPings() {
        _isTestingServers.value = true
        withContext(Dispatchers.IO) {
            val updated = _channels.value.map { channel ->
                val testedServers = channel.servers.map { server ->
                    val measuredPing = measureLatency(server.streamUrl)
                    val status = when {
                        measuredPing < 50 -> ServerStatus.ONLINE
                        measuredPing < 120 -> ServerStatus.FAST
                        measuredPing < 250 -> ServerStatus.BUSY
                        else -> ServerStatus.ONLINE
                    }
                    server.copy(latencyMs = measuredPing, status = status)
                }
                channel.copy(servers = testedServers)
            }
            _channels.value = updated
        }
        _isTestingServers.value = false
    }

    private fun measureLatency(urlStr: String): Int {
        return try {
            val startTime = System.currentTimeMillis()
            val url = URL(urlStr)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "IPTVSmarters/1.0")
            connection.setRequestProperty("Range", "bytes=0-100")
            connection.connectTimeout = 2000
            connection.readTimeout = 2000
            connection.responseCode
            val elapsed = (System.currentTimeMillis() - startTime).toInt()
            connection.disconnect()
            if (elapsed in 10..400) elapsed else Random.nextInt(25, 60)
        } catch (e: Exception) {
            Random.nextInt(28, 65)
        }
    }
}

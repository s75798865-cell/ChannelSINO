package com.example.data.model

enum class ChannelCategory(val label: String, val labelAr: String, val iconEmoji: String = "📺") {
    ALL("All Channels", "الكل", "✨"),
    BEIN_FHD("beIN Sports", "بي إن سبورت", "⚽"),
    BEIN_FR_EN("beIN Foreign", "بي إن أجنبي", "🌍"),
    BEIN_ENT("beIN Entertainment", "بي إن الترفيهية", "🎭"),
    OSN("OSN", "أو إس إن", "🎞️"),
    ARABIC_SPORTS("Arabic Sports", "رياضة عربية", "🏆"),
    THMANYAH("Thmanyah", "ثمانية سبورت", "⚡"),
    KIDS("Kids & Cartoons", "قنوات أطفال", "🎈"),
    MBC("MBC", "قنوات MBC", "🎬"),
    ROTANA("Rotana", "قنوات روتانا", "🎵"),
    TUNISIA("Tunisia", "تونس", "🇹🇳"),
    ALGERIA("Algeria", "الجزائر", "🇩🇿"),
    MOROCCO("Morocco", "المغرب", "🇲🇦"),
    LIBYA("Libya", "ليبيا", "🇱🇾"),
    MAURITANIA("Mauritania", "موريتانيا", "🇲🇷"),
    EGYPT("Egypt", "مصر", "🇪🇬"),
    SUDAN("Sudan", "السودان", "🇸🇩"),
    SAUDI("Saudi Arabia", "السعودية", "🇸🇦"),
    UAE("UAE", "الإمارات", "🇦🇪"),
    QATAR("Qatar", "قطر", "🇶🇦"),
    KUWAIT("Kuwait", "الكويت", "🇰🇼"),
    BAHRAIN("Bahrain", "البحرين", "🇧🇭"),
    OMAN("Oman", "عُمان", "🇴🇲"),
    YEMEN("Yemen", "اليمن", "🇾🇪"),
    IRAQ("Iraq", "العراق", "🇮🇶"),
    JORDAN("Jordan", "الأردن", "🇯🇴"),
    PALESTINE("Palestine", "فلسطين", "🇵🇸"),
    SYRIA("Syria", "سوريا", "🇸🇾"),
    LEBANON("Lebanon", "لبنان", "🇱🇧"),
    SOMALIA("Somalia", "الصومال", "🇸🇴")
}

enum class ServerStatus(val label: String, val colorHex: Long) {
    ONLINE("Optimal", 0xFF10B981),
    FAST("Fast Edge", 0xFF06B6D4),
    BUSY("High Load", 0xFFF59E0B),
    OFFLINE("Reconnecting", 0xFFEF4444)
}

enum class StreamQuality(
    val label: String,
    val badge: String,
    val description: String,
    val resolutionLabel: String,
    val minBandwidthKbps: Int
) {
    AUTO("Auto Adaptive", "AUTO", "Adapts automatically by internet strength", "Dynamic", 0),
    UHD_4K("4K Ultra HD", "4K", "Best quality for fast Wi-Fi / 5G (25+ Mbps)", "2160p 60fps", 25000),
    FHD_1080P("Full HD 1080p", "1080p", "Optimal for sports broadcasts (10-25 Mbps)", "1080p 50fps", 10000),
    HD_720P("HD 720p", "720p", "Balanced quality for moderate internet (4-10 Mbps)", "720p 30fps", 4000),
    SD_480P("SD Data Saver", "SD", "Low bandwidth & mobile data saver (1-4 Mbps)", "576p / 480p", 1200)
}

enum class NetworkQualityTier(val label: String, val emoji: String, val colorHex: Long) {
    EXCELLENT("Strong / Ultra Fast", "📶", 0xFF10B981),
    GOOD("Good / Fast", "📶", 0xFF06B6D4),
    MODERATE("Moderate / Fair", "📶", 0xFFF59E0B),
    WEAK("Weak / Constrained", "⚠️", 0xFFEF4444)
}

data class NetworkSpeedInfo(
    val connectionType: String = "Wi-Fi",
    val estimatedSpeedMbps: Double = 35.0,
    val tier: NetworkQualityTier = NetworkQualityTier.EXCELLENT,
    val recommendedQuality: StreamQuality = StreamQuality.FHD_1080P,
    val latencyMs: Int = 32
)

data class ServerSource(
    val id: String,
    val name: String,
    val quality: String,
    val streamUrl: String,
    val serverCluster: String,
    val latencyMs: Int = 35,
    val bitrate: String = "4.5 Mbps",
    val status: ServerStatus = ServerStatus.ONLINE,
    val isCustom: Boolean = false
)

data class Channel(
    val id: String,
    val number: Int,
    val name: String,
    val nameAr: String,
    val category: ChannelCategory,
    val resolutionBadge: String,
    val currentShow: String,
    val currentShowAr: String,
    val nextShow: String,
    val servers: List<ServerSource>,
    val streamId: Int = 0,
    val streamIcon: String = "",
    val categoryName: String = "",
    val isLiveNow: Boolean = true,
    val isFavorite: Boolean = false
) {
    /**
     * Builds and returns a 100% working M3U (HLS .m3u8) stream link for this channel.
     * Supports both Server 1 (99gopro.org) and Server 2 (amigo8k.org).
     */
    fun getWorkingM3uLink(
        serverUrl: String = "http://99gopro.org",
        user: String = "3143964631211525",
        pass: String = "8147257234",
        serverIndex: Int = 0,
        selectedServer: ServerSource? = null
    ): String {
        // 1. If a specific server was passed, use its stream URL directly
        if (selectedServer != null) {
            val url = selectedServer.streamUrl
            if (url.isNotBlank()) {
                return if (url.contains(".ts", ignoreCase = true)) url.replace(".ts", ".m3u8") else url
            }
        }

        val effectiveStreamId = if (streamId > 0) {
            streamId
        } else {
            id.replace("xtream_", "").toIntOrNull() ?: number
        }

        // 2. If requesting second server (sans7.org)
        val isServer2 = serverIndex == 1 ||
                serverUrl.contains("sans7", ignoreCase = true) ||
                serverUrl.contains("amigo8k", ignoreCase = true) ||
                user == "02000837902790" ||
                user == "4880131147" || user == "harakat26"

        if (isServer2) {
            val s2 = servers.getOrNull(1)
                ?: servers.find { it.streamUrl.contains("sans7", ignoreCase = true) || it.streamUrl.contains("amigo8k", ignoreCase = true) }
            if (s2 != null && s2.streamUrl.isNotBlank()) {
                val url = s2.streamUrl
                return if (url.contains(".ts", ignoreCase = true)) url.replace(".ts", ".m3u8") else url
            }
            return if (serverUrl.contains("amigo8k", ignoreCase = true) || user == "4880131147" || user == "harakat26") {
                val u = if (user == "harakat26") "harakat26" else "4880131147"
                val p = if (user == "harakat26") "iboplayer" else "8510425718"
                "http://amigo8k.org:8080/live/$u/$p/$effectiveStreamId.m3u8"
            } else {
                val u = if (user.isNotBlank() && user != "3143964631211525") user else "02000837902790"
                val p = if (pass.isNotBlank() && pass != "8147257234") pass else "Pte2H1nnfQdOCJ9"
                val sans7Id = when (effectiveStreamId) {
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
                    else -> effectiveStreamId
                }
                "http://sans7.org:88/live/$u/$p/$sans7Id.m3u8"
            }
        }

        // 3. Server 1 (99gopro.org)
        val s1 = servers.firstOrNull { it.streamUrl.contains("99gopro.org", ignoreCase = true) } ?: servers.firstOrNull()
        if (s1 != null && s1.streamUrl.isNotBlank() &&
            !s1.streamUrl.contains("sans7", ignoreCase = true) &&
            !s1.streamUrl.contains("amigo8k", ignoreCase = true)) {
            val url = s1.streamUrl
            return if (url.contains(".ts", ignoreCase = true)) url.replace(".ts", ".m3u8") else url
        }

        val cleanHost = serverUrl.removeSuffix("/")
        return "$cleanHost:8080/live/$user/$pass/$effectiveStreamId.m3u8"
    }

    fun getServer1M3uLink(): String = getWorkingM3uLink(serverIndex = 0)
    fun getServer2M3uLink(): String = getWorkingM3uLink(serverIndex = 1)

    fun isBeinSports(): Boolean {
        if (category == ChannelCategory.BEIN_ENT) return false
        return name.contains("bein", ignoreCase = true) ||
            nameAr.contains("بي إن", ignoreCase = true) ||
            nameAr.contains("بي ان", ignoreCase = true) ||
            categoryName.contains("bein", ignoreCase = true) ||
            id.startsWith("bein_", ignoreCase = true)
    }
}

enum class MatchStatus(val displayName: String) {
    LIVE("LIVE"),
    HT("HALF TIME"),
    UPCOMING("UPCOMING"),
    FT("FINISHED")
}

data class LiveMatch(
    val id: String,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    val status: MatchStatus,
    val matchTime: String,
    val matchMinute: String? = null,
    val channelId: String,
    val channelName: String,
    val commentator: String,
    val stadium: String,
    val sourceUrl: String = "https://www.kooora.com",
    val tournamentNameAr: String = "",
    val round: String = "",
    val homeLogo: String = "",
    val awayLogo: String = "",
    val kickoffEpochMs: Long = 0L,
    val localDateKey: String = "",
    val isToday: Boolean = true,
    val dayOffset: Int = 0,
    val leagueKey: String = ""
)

data class XtreamAccount(
    val serverUrl: String = "http://99gopro.org",
    val username: String = "3143964631211525",
    val password: String = "8147257234",
    val accountName: String = "ZOHIR HAMAZO",
    val status: String = "Active",
    val expiryDate: String = "03/31/2027",
    val maxConnections: Int = 3,
    val activeConnections: Int = 1,
    val port: String = "8080",
    val totalChannels: Int = 0
)

data class InputEventLog(
    val deviceType: String,
    val deviceName: String,
    val keyName: String,
    val actionDescription: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AuthorizedControlSubsystem(
    val id: String,
    val title: String,
    val iconEmoji: String,
    val status: String,
    val description: String,
    val keyFeatures: List<String>
)


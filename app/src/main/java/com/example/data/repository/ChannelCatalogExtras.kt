package com.example.data.repository

import android.content.Context
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ServerSource
import com.example.data.model.ServerStatus
import org.json.JSONArray

object ChannelCatalogExtras {

    private const val S1_BASE = "http://99gopro.org:8080/live/3143964631211525/8147257234"
    private const val S2_BASE = "http://sans7.org:88/live/02000837902790/Pte2H1nnfQdOCJ9"
    private const val DEFAULT_BEIN_ENT_ICON = "http://91.208.162.66/PICONS-SHOTT/PICONS-BOUQUET-BEIN-ENT/BEINE.png"

    private fun entChannel(
        id: String,
        number: Int,
        name: String,
        nameAr: String,
        show: String,
        showAr: String,
        s1Id: Int,
        s2Id: Int? = null,
        badge: String = "720p HD",
        icon: String = DEFAULT_BEIN_ENT_ICON
    ): Channel {
        val servers = if (s2Id != null) {
            listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S1_BASE/$s1Id.m3u8", "Server 1", 20, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S2_BASE/$s2Id.m3u8", "Server 2", 26, "5.5 Mbps", ServerStatus.FAST)
            )
        } else {
            listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S1_BASE/$s1Id.m3u8", "Server 1", 20, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S1_BASE/$s1Id.ts", "Server 2", 26, "5.5 Mbps", ServerStatus.FAST)
            )
        }
        return Channel(
            id = id,
            number = number,
            name = name,
            nameAr = nameAr,
            category = ChannelCategory.BEIN_ENT,
            resolutionBadge = badge,
            currentShow = show,
            currentShowAr = showAr,
            nextShow = "beIN Entertainment Broadcast",
            servers = servers,
            streamId = s1Id,
            streamIcon = icon,
            categoryName = "beIN Entertainment",
            isLiveNow = true
        )
    }

    /**
     * Curated beIN Entertainment channels (cat 59 on Server 1 / cat 12103 on Server 2).
     * Excludes HEVC duplicates and Jeem/Baraem/Cartoon Network (already in KIDS) so there are zero duplicates.
     */
    fun getBeinEntertainmentChannels(): List<Channel> = listOf(
        entChannel("bein_ent_movies_1", 301, "beIN Movies 1 HD", "بي إن موفيز 1 HD", "Hollywood Blockbusters", "أحدث أفلام هوليوود", 354333, 59077, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_MOVIES_HD_1.png"),
        entChannel("bein_ent_movies_2", 302, "beIN Movies 2 HD", "بي إن موفيز 2 HD", "Action & Adventure", "أفلام الأكشن والمغامرة", 354335, 59078, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_MOVIES_HD_2.png"),
        entChannel("bein_ent_movies_3", 303, "beIN Movies 3 HD", "بي إن موفيز 3 HD", "Drama & Cinema", "أفلام الدراما والسينما", 354337, 59079, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_MOVIES_HD_3.png"),
        entChannel("bein_ent_movies_4", 304, "beIN Movies 4 HD", "بي إن موفيز 4 HD", "Family & Comedy", "أفلام العائلة والكوميديا", 354339, 59080, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_MOVIES_HD_4.png"),
        entChannel("bein_ent_series_1", 305, "beIN Series 1 HD", "بي إن سيريز 1 HD", "Top International Series", "أفضل المسلسلات العالمية", 354341, 59082, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_SERIES.png"),
        entChannel("bein_ent_series_2", 306, "beIN Series 2 HD", "بي إن سيريز 2 HD", "Exclusive TV Shows", "مسلسلات حصرية", 354343, 59083, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_SERIES_HD_3.png"),
        entChannel("bein_ent_drama", 307, "beIN Drama HD", "بي إن دراما HD", "Arabic & Turkish Drama", "دراما عربية وتركية", 354344, 59084, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_DRAMA_HD_1.png"),
        entChannel("bein_ent_fox_action", 308, "beIN Fox Action Movies", "بي إن فوكس أكشن موفيز", "Non-stop Action Movies", "أفلام أكشن متواصلة", 354346, 59086, "720p HD", "http://vodkom.com/MYBEIN/FOX_ACTION_MOVIES.png"),
        entChannel("bein_ent_fox_family", 309, "beIN Fox Family Movies", "بي إن فوكس فاميلي موفيز", "Family Cinema", "أفلام عائلية", 354347),
        entChannel("bein_ent_box_office_1", 310, "beIN Box Office 1 HD", "بي إن بوكس أوفيس 1 HD", "Cinema Premiere", "عرض سينمائي أول", 354351, null, "1080p FHD"),
        entChannel("bein_ent_box_office_2", 311, "beIN Box Office 2 HD", "بي إن بوكس أوفيس 2 HD", "Cinema Premiere", "عرض سينمائي أول", 354355, null, "1080p FHD"),
        entChannel("bein_ent_discovery", 312, "beIN Discovery HD", "بي إن ديسكفري HD", "Science & Documentaries", "علوم ووثائقيات", 354356, 115293, "1080p FHD", "http://vodkom.com/Logo/OSN/Discovery_HD.png"),
        entChannel("bein_ent_discovery_idx", 313, "beIN Discovery IDX", "بي إن ديسكفري IDX", "Investigation Documentaries", "وثائقيات وتحقيقات", 354357, 115294, "1080p FHD", "http://vodkom.com/Logo/OSN/Discovery_IDX_HD.png"),
        entChannel("bein_ent_discovery_family", 314, "beIN Discovery Family HD", "بي إن ديسكفري فاميلي HD", "Family Knowledge", "برامج عائلية ومعرفية", 354359),
        entChannel("bein_ent_nat_geo_wild", 315, "beIN Nat Geo Wild", "بي إن ناشيونال جيوغرافيك وايلد", "Wildlife & Nature", "الحياة البرية والطبيعة", 354360, 59099, "720p HD", "http://vodkom.com/MYBEIN/Nat_Geo_WILD.png"),
        entChannel("bein_ent_nat_geo", 316, "beIN Nat Geo HD", "بي إن ناشيونال جيوغرافيك HD", "Explore The World", "استكشف العالم", 354361, 59097, "1080p FHD", "http://vodkom.com/MYBEIN/NAT_geo.png"),
        entChannel("bein_ent_travel", 317, "beIN Travel Channel", "بي إن ترافل تشانل", "Global Travel Guides", "برامج السفر والسياحة", 354362),
        entChannel("bein_ent_hgtv", 318, "beIN HGTV", "بي إن HGTV", "Home & Design", "المنزل والتصميم", 354363),
        entChannel("bein_ent_junior", 319, "beIN Junior HD", "بي إن جونيور HD", "Kids Entertainment", "برامج أطفال ترفيهية", 354366),
        entChannel("bein_ent_dreamworks", 320, "beIN DreamWorks", "بي إن دريم ووركس", "Animated Shows", "رسوم متحركة عالمية", 354368),
        entChannel("bein_ent_fatafeat", 322, "beIN Fatafeat", "بي إن فتافيت", "Arabic Cooking Shows", "برامج الطبخ العربية", 354371, 59093, "720p HD", "http://vodkom.com/MYBEIN/FATAFEAT.png"),
        entChannel("bein_ent_gourmet", 323, "beIN Gourmet HD", "بي إن جورميه HD", "Fine Dining & Recipes", "فنون الطهي والوصفات", 354372, 59089, "1080p FHD", "http://vodkom.com/MYBEIN/BEIN_GURME_HD.png"),
        entChannel("bein_ent_food_network", 324, "beIN Food Network HD", "بي إن فود نتورك HD", "International Cuisine", "المطبخ العالمي", 354373)
    )

    private const val DEFAULT_OSN_ICON = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/47/OSN_2020_logo.svg/1280px-OSN_2020_logo.svg.png"

    private fun osnChannel(
        id: String,
        number: Int,
        name: String,
        nameAr: String,
        show: String,
        showAr: String,
        s1Id: Int? = null,
        s2Id: Int? = null,
        badge: String = "1080p FHD",
        icon: String = DEFAULT_OSN_ICON
    ): Channel {
        val servers = when {
            s1Id != null && s2Id != null -> listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S1_BASE/$s1Id.m3u8", "Server 1", 22, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S2_BASE/$s2Id.m3u8", "Server 2", 28, "5.5 Mbps", ServerStatus.FAST)
            )
            s1Id != null -> listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S1_BASE/$s1Id.m3u8", "Server 1", 22, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S1_BASE/$s1Id.ts", "Server 2", 28, "5.5 Mbps", ServerStatus.FAST)
            )
            else -> listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S2_BASE/${s2Id!!}.m3u8", "Server 1", 26, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S2_BASE/${s2Id}.ts", "Server 2", 32, "5.5 Mbps", ServerStatus.FAST)
            )
        }
        return Channel(
            id = id,
            number = number,
            name = name,
            nameAr = nameAr,
            category = ChannelCategory.OSN,
            resolutionBadge = badge,
            currentShow = show,
            currentShowAr = showAr,
            nextShow = "OSN Live Broadcast",
            servers = servers,
            streamId = s1Id ?: s2Id ?: 0,
            streamIcon = icon,
            categoryName = "OSN",
            isLiveNow = true
        )
    }

    /**
     * Complete OSN package mapped from Server 1 (cat 93: OSN | OTT) and Server 2 (cat 76: ARABIC OSN HD).
     */
    fun getOsnChannels(): List<Channel> = listOf(
        // Arabic Movies & Drama
        osnChannel("osn_yahala_hd", 351, "OSN YaHala HD", "أو إس إن يا هلا HD", "Exclusive Arabic Series & Shows", "مسلسلات وبرامج عربية حصرية", 352805, 115312, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_YaHala.png"),
        osnChannel("osn_yahala_bil_arabi", 352, "OSN YaHala Bil Arabi", "أو إس إن يا هلا بالعربي", "Arabic Drama & Entertainment", "دراما وترفيه عربي", 352806, 471106, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_YaHala.png"),
        osnChannel("osn_yahala_aflam", 353, "OSN YaHala Aflam", "أو إس إن يا هلا أفلام", "Arabic Blockbuster Films", "أحدث الأفلام العربية", 352807, 471107, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_YaHala.png"),
        osnChannel("osn_yahala_cinema", 354, "OSN YaHala Cinema HD", "أو إس إن يا هلا سينما HD", "Premier Arabic Cinema", "عرض أول للأفلام العربية", null, 115311, "1080p FHD"),
        osnChannel("osn_art_aflam_1", 355, "OSN ART Aflam 1", "أو إس إن ART أفلام 1", "Classic & Modern Arabic Films", "أفلام عربية كلاسيكية وحديثة", 352801, 115278, "720p HD", "http://vodkom.com/Logo/OSN/Aflam_1.png"),
        osnChannel("osn_art_aflam_2", 356, "OSN ART Aflam 2", "أو إس إن ART أفلام 2", "Arabic Cinema Non-Stop", "أفلام عربية متواصلة", 352802, 115279, "720p HD", "http://vodkom.com/Logo/OSN/Aflam_2.png"),
        osnChannel("osn_art_cinema", 357, "OSN ART Cinema", "أو إس إن ART سينما", "Arabic Movie Classics", "روائع السينما العربية", 352808, 115280, "720p HD"),
        osnChannel("osn_art_hekayat_1", 358, "OSN ART Hekayat 1", "أو إس إن ART حكايات 1", "Top Arabic Drama Series", "أفضل المسلسلات العربية", 352803, 115281, "720p HD", "http://vodkom.com/Logo/OSN/Hekayat.png"),
        osnChannel("osn_art_hekayat_2", 359, "OSN ART Hekayat 2", "أو إس إن ART حكايات 2", "Arabic Serials & Stories", "مسلسلات وحكايات عربية", 352804, 115282, "720p HD", "http://vodkom.com/Logo/OSN/Hekayat2.png"),
        osnChannel("osn_cinema_1", 360, "OSN Cinema 1 HD", "أو إس إن سينما 1 HD", "Exclusive Movie Premieres", "عروض سينمائية حصرية", 352827, 115316, "1080p FHD", "http://vodkom.com/Logo/OSN/CINEMA_1.png"),
        osnChannel("osn_cinema_2", 361, "OSN Cinema 2 HD", "أو إس إن سينما 2 HD", "Arab & World Cinema", "سينما عربية وعالمية", 352826, 115317, "1080p FHD", "http://vodkom.com/Logo/OSN/CINEMA_2.png"),
        osnChannel("osn_alpha_alyawm", 362, "OSN Alpha Al Yawm HD", "أو إس إن ألفا اليوم HD", "Daily Talk & Arabic Shows", "برامج حوارية ومنوعات عربية", 352828, 115291, "1080p FHD", "http://vodkom.com/Logo/PICONS/AL_YAWM.png"),
        osnChannel("osn_musalsalat_1", 363, "OSN Series Channel HD", "أو إس إن مسلسلات 1 HD", "Hit Arabic & Regional Drama", "مسلسلات عربية حصرية", 352830, 115314, "1080p FHD", "http://vodkom.com/Logo/PICONS/SERIES_CHANNEL_HD.png"),
        osnChannel("osn_musalsalat_2", 364, "OSN Series +2 HD", "أو إس إن مسلسلات 2 HD", "Encore Arabic Series", "إعادة المسلسلات العربية", 352829, 115315, "1080p FHD", "http://vodkom.com/Logo/PICONS/SERIES_+2_HD.png"),
        osnChannel("osn_safwah", 365, "OSN Al Safwah", "أو إس إن الصفوة", "Arabic Variety & Culture", "منوعات وثقافة عربية", 352824, 115319, "720p HD", "http://vodkom.com/Logo/PICONS/AL_SAFWA.png"),
        osnChannel("osn_fann", 366, "OSN Fann", "أو إس إن فن", "Arabic Music & Arts", "طرب وفنون عربية", 352825, 115318, "720p HD", "http://vodkom.com/Logo/PICONS/fann.png"),

        // International Movies & Series
        osnChannel("osn_movies_hd", 367, "OSN Movies HD", "أو إس إن موفيز HD", "Hollywood Hits", "أفلام هوليوود", null, 115304, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Movies.png"),
        osnChannel("osn_movies_premiere", 368, "OSN Movies Premiere", "أو إس إن موفيز بريمير", "Premiere Cinema Hits", "عروض أولى للأفلام العالمية", 352812, null, "1080p FHD"),
        osnChannel("osn_movies_first", 369, "OSN Movies First HD", "أو إس إن موفيز فيرست HD", "First-Run Blockbusters", "أول عرض سينمائي عالمي", null, 115306, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Movies_First.png"),
        osnChannel("osn_movies_action", 370, "OSN Movies Action HD", "أو إس إن موفيز أكشن HD", "Non-Stop Action Films", "أفلام أكشن وإثارة", 352813, 115305, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Movies_Action.png"),
        osnChannel("osn_movies_family", 371, "OSN Movies Family HD", "أو إس إن موفيز فاميلي HD", "Family Movie Nights", "أفلام عائلية مميزة", null, 394059, "1080p FHD"),
        osnChannel("osn_star_movies", 372, "OSN Star Movies HD", "أو إس إن ستار موفيز HD", "Top Box Office Movies", "أقوى أفلام شباك التذاكر", null, 115321, "1080p FHD", "http://vodkom.com/Logo/OSN/Star_Movies_HD.png"),
        osnChannel("osn_star_action", 373, "OSN Star Action HD", "أو إس إن ستار أكشن HD", "Action & Thriller Movies", "أفلام أكشن وتشويق", null, 672331, "1080p FHD"),
        osnChannel("osn_star_world", 374, "OSN Star World HD", "أو إس إن ستار وورلد HD", "Global Entertainment Shows", "برامج ومسلسلات عالمية", null, 672335, "1080p FHD"),
        osnChannel("osn_series_first", 375, "OSN Series First HD", "أو إس إن سيريز فيرست HD", "Global TV Series Premieres", "عرض أول للمسلسلات العالمية", null, 115310, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Series_First.png"),
        osnChannel("osn_series_comedy", 376, "OSN Series Comedy HD", "أو إس إن سيريز كوميدي HD", "Sitcoms & Comedy Hits", "مسلسلات كوميدية عالمية", null, 115309, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Series_Com.png"),
        osnChannel("osn_comedy_central", 377, "OSN Comedy Central HD", "أو إس إن كوميدي سنترال HD", "Stand-Up & Comedy Shows", "كوميديا وبرامج ساخرة", 352810, 115292, "1080p FHD", "http://vodkom.com/Logo/OSN/Comedy_Central_HD.png"),
        osnChannel("osn_showcase", 378, "OSN Showcase", "أو إس إن شوكيس", "Curated Cinema Showcase", "مختارات سينمائية", 352851, null, "1080p FHD"),
        osnChannel("osn_binge", 379, "OSN Binge HD", "أو إس إن بينج HD", "Binge-Worthy Drama", "ماراثون مسلسلات متواصل", null, 115300, "1080p FHD"),
        osnChannel("osn_now", 380, "OSN Now", "أو إس إن ناو", "General Entertainment", "ترفيه عام ومتنوع", 352849, null, "720p HD"),
        osnChannel("osn_one", 381, "OSN One", "أو إس إن ون", "OSN Flagship Entertainment", "القناة الرئيسية للترفيه", 352850, null, "720p HD"),

        // Lifestyle, Music & Documentary
        osnChannel("osn_e_hd", 382, "OSN E! HD", "أو إس إن E! HD", "Celebrity News & Reality", "أخبار المشاهير وتلفزيون الواقع", 352831, 115283, "1080p FHD", "http://vodkom.com/Logo/OSN/E!_HD.png"),
        osnChannel("osn_tlc_hd", 383, "OSN TLC HD", "أو إس إن TLC HD", "Lifestyle & Reality TV", "لايف ستايل وتلفزيون الواقع", 352832, 115323, "1080p FHD", "http://vodkom.com/Logo/OSN/TLC_HD.png"),
        osnChannel("osn_living_hd", 384, "OSN Living HD", "أو إس إن ليفينج HD", "Home, Food & Style", "المنزل والطبخ والموضة", null, 115302, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Living_HD.png"),
        osnChannel("osn_mezze_hd", 385, "OSN Mezze HD", "أو إس إن ميزي HD", "Culinary & Arabic Taste", "مطبخ ومذاق عربي", 352833, 115303, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Mezze.png"),
        osnChannel("osn_history", 386, "OSN History HD", "أو إس إن هيستوري HD", "World History Documentaries", "وثائقيات التاريخ العالمي", 352835, 115286, "1080p FHD", "http://vodkom.com/Logo/OSN/History_HD.png"),
        osnChannel("osn_history_2", 387, "OSN History 2 HD", "أو إس إن هيستوري 2 HD", "Deep History & Mysteries", "تاريخ وأسرار الحضارات", 352834, 115285, "1080p FHD", "http://vodkom.com/Logo/OSN/H2_HD.png"),
        osnChannel("osn_crime_inv", 388, "OSN Crime & Investigation", "أو إس إن كرايم آند إنفستيغيشن", "True Crime Documentaries", "وثائقيات الجريمة والتحقيق", 352852, 115296, "720p HD", "http://vodkom.com/Logo/OSN/C_I.png"),
        osnChannel("osn_discovery_hd", 389, "OSN Discovery HD", "أو إس إن ديسكفري HD", "Science & Adventure Docs", "علوم ومغامرات ووثائقيات", null, 115293, "1080p FHD", "http://vodkom.com/Logo/OSN/Discovery_HD.png"),
        osnChannel("osn_discovery_idx", 390, "OSN Discovery IDX HD", "أو إس إن ديسكفري IDX HD", "Investigation & Discovery", "تحقيقات ووثائقيات ديسكفري", null, 115294, "1080p FHD", "http://vodkom.com/Logo/OSN/Discovery_IDX_HD.png"),
        osnChannel("osn_discovery_science", 391, "OSN Discovery Science HD", "أو إس إن ديسكفري ساينس HD", "Tech & Innovation Shows", "العلوم والتكنولوجيا", 352837, null, "1080p FHD"),
        osnChannel("osn_fashion_tv", 392, "OSN FashionTV", "أو إس إن فاشن تي في", "Runway & Global Fashion", "عالم الأزياء والموضة", 352816, null, "720p HD"),
        osnChannel("osn_mtv_live", 393, "OSN MTV Live", "أو إس إن MTV لايف", "Live Concerts & Music", "حفلات وموسيقى حية", 352817, null, "1080p FHD"),
        osnChannel("osn_mtv_00s", 394, "OSN MTV 00s", "أو إس إن MTV 00s", "2000s Music Hits", "أغاني الألفينات", 352818, null, "720p HD"),
        osnChannel("osn_ginx_esports", 395, "OSN Ginx eSports", "أو إس إن جينكس إيسبورتس", "Gaming & eSports Live", "الألعاب والرياضات الإلكترونية", 352822, null, "720p HD"),
        osnChannel("osn_tfc", 396, "OSN TFC", "أو إس إن TFC", "International Variety", "منوعات دولية", 352815, null, "720p HD"),

        // News & Business
        osnChannel("osn_news_hd", 397, "OSN News HD", "أو إس إن نيوز HD", "International News", "أخبار دولية مباشرة", 352819, 115322, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_News.png"),
        osnChannel("osn_fox_news", 398, "OSN Fox News", "أو إس إن فوكس نيوز", "US & World News", "أخبار العالم والسياسة", 352814, null, "720p HD"),
        osnChannel("osn_bloomberg", 399, "OSN Bloomberg", "أو إس إن بلومبرغ", "Markets & Business News", "أخبار المال والأعمال", 352821, null, "720p HD"),

        // Kids & Family
        osnChannel("osn_movies_kids", 400, "OSN Kids HD", "أو إس إن كيدز HD", "Animated Movies & Kids", "أفلام وبرامج للأطفال", 352854, 115308, "1080p FHD", "http://vodkom.com/Logo/OSN/OSN_Movies_Kids.png"),
        osnChannel("osn_disney_hd", 401, "OSN Disney HD", "أو إس إن ديزني HD", "Disney Shows & Classics", "برامج وأفلام ديزني", null, 115297, "1080p FHD", "http://vodkom.com/Logo/PICONS/disney.png"),
        osnChannel("osn_disney_junior", 402, "OSN Disney Junior HD", "أو إس إن ديزني جونيور HD", "Preschool Kids Shows", "برامج أطفال وصغار", 352847, 115284, "1080p FHD", "http://vodkom.com/Logo/OSN/Disney_Junior_HD.png"),
        osnChannel("osn_nickelodeon", 403, "OSN Nickelodeon HD", "أو إس إن نيكلوديون HD", "Kids Cartoons & Fun", "كرتون وبرامج نيكلوديون", 352842, 115301, "1080p FHD", "http://vodkom.com/Logo/OSN/Nickelodeon_HD.png"),
        osnChannel("osn_nick_jr", 404, "OSN Nick Jr HD", "أو إس إن نيك جونيور HD", "Early Learning Kids", "برامج تعليمية للأطفال", null, 115290, "1080p FHD", "http://vodkom.com/Logo/OSN/Nick_Jr_HD.png"),
        osnChannel("osn_nicktoons", 405, "OSN Nicktoons", "أو إس إن نيكتونز", "Classic Animated Series", "رسوم متحركة وكرتون", 352845, null, "720p HD"),
        osnChannel("osn_moonbug_kids", 406, "OSN Moonbug Kids", "أو إس إن مون باج كيدز", "Kids Songs & Cartoons", "أغاني وكرتون للأطفال", 352841, null, "720p HD"),
        osnChannel("osn_kid_zone", 407, "OSN Kid Zone TV", "أو إس إن كيد زون", "Family Animated Fun", "برامج كرتون عائلية", 352844, null, "720p HD")
    )

    private const val DEFAULT_ROTANA_ICON = "http://vodkom.com/Logo/ARABSAUDIA/ROTANA.png"

    private fun rotanaChannel(
        id: String,
        number: Int,
        name: String,
        nameAr: String,
        show: String,
        showAr: String,
        s1Id: Int,
        s2Id: Int? = null,
        badge: String = "1080p FHD",
        icon: String = DEFAULT_ROTANA_ICON
    ): Channel {
        val servers = if (s2Id != null) {
            listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S1_BASE/$s1Id.m3u8", "Server 1", 22, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S2_BASE/$s2Id.m3u8", "Server 2", 26, "5.5 Mbps", ServerStatus.FAST)
            )
        } else {
            listOf(
                ServerSource("${id}_s1", "Server 1", badge, "$S1_BASE/$s1Id.m3u8", "Server 1", 22, "5.5 Mbps", ServerStatus.ONLINE),
                ServerSource("${id}_s2", "Server 2", badge, "$S1_BASE/$s1Id.ts", "Server 2", 28, "5.5 Mbps", ServerStatus.FAST)
            )
        }
        return Channel(
            id = id,
            number = number,
            name = name,
            nameAr = nameAr,
            category = ChannelCategory.ROTANA,
            resolutionBadge = badge,
            currentShow = show,
            currentShowAr = showAr,
            nextShow = "Rotana Live Broadcast",
            servers = servers,
            streamId = s1Id,
            streamIcon = icon,
            categoryName = "Rotana",
            isLiveNow = true
        )
    }

    /**
     * Curated dual-server Rotana package mapped from Server 1 (cat 132) and Server 2 (cat 67).
     */
    fun getRotanaChannels(): List<Channel> = listOf(
        rotanaChannel("rotana_cinema_ksa", 421, "Rotana Cinema KSA FHD", "روتانا سينما السعودية", "Arabic Cinema Premieres", "أحدث الأفلام العربية", 462608, 7296, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Cinema_HD.png"),
        rotanaChannel("rotana_cinema_egy", 422, "Rotana Cinema Egypt HD", "روتانا سينما مصر", "Egyptian & Arab Films", "أفلام عربية ومصرية", 462607, 7297, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Cinema_EGY_HD.png"),
        rotanaChannel("rotana_khalijiah", 423, "Rotana Khalijiah HD", "روتانا خليجية", "Gulf Shows & Drama", "برامج ودراما خليجية", 462605, 7293, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Khalijeah_HD.png"),
        rotanaChannel("rotana_drama", 424, "Rotana Drama HD", "روتانا دراما", "Arabic Drama Series", "مسلسلات درامية عربية", 462604, 38412, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Drama.png"),
        rotanaChannel("rotana_comedy", 425, "Rotana Comedy FHD", "روتانا كوميدي", "Arabic Comedy Hits", "أفلام ومسرحيات كوميدية", 462609, 90754, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Comedy_HD.png"),
        rotanaChannel("rotana_classic", 426, "Rotana Classic FHD", "روتانا كلاسيك", "Golden Era Cinema", "روائع الزمن الجميل", 462610, 7295, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Classic_HD.png"),
        rotanaChannel("rotana_music", 427, "Rotana Music HD", "روتانا موسيقى", "Arabic Music Videos", "أغاني وكليبات عربية", 462602, 7299, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/ROTANA.png"),
        rotanaChannel("rotana_clip", 428, "Rotana Clip HD", "روتانا كليب", "Non-Stop Music Clips", "كليبات وأغانٍ متواصلة", 462601, 7298, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Clip.png"),
        rotanaChannel("rotana_plus", 429, "Rotana + HD", "روتانا بلس", "Rotana General Entertainment", "ترفيه وبرامج روتانا", 462598, 121215, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_HD+.png"),
        rotanaChannel("rotana_m_plus", 430, "Rotana M+ HD", "روتانا M+", "Music & Entertainment", "موسيقى وترفيه", 462599, null, "1080p FHD", "https://i.imgur.com/dXwdT3u.png"),
        rotanaChannel("rotana_aflam_plus", 431, "Rotana Aflam+ HD", "روتانا أفلام بلس", "Premium Arabic Movies", "أفلام عربية مميزة", 462600, null, "1080p FHD", "https://i.imgur.com/GxnMuPR.png"),
        rotanaChannel("rotana_kids", 432, "Rotana Kids FHD", "روتانا كيدز", "Kids Cartoons & Fun", "برامج وكرتون للأطفال", 462611, 121214, "1080p FHD", "http://vodkom.com/Logo/ARABSAUDIA/Rotana_Kids_HD.png")
    )

    fun loadArabCountryChannels(context: Context?): List<Channel> {
        if (context == null) return emptyList()
        val list = mutableListOf<Channel>()
        try {
            val json = context.assets.open("arab_channels.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val catName = o.optString("category", "")
                val category = ChannelCategory.values().firstOrNull { it.name == catName } ?: continue
                val id = o.optString("id", "arab_$i")
                val name = o.optString("name", "Channel")
                val nameAr = o.optString("name_ar", name)
                val badge = o.optString("badge", "Live HD")
                val streamId = o.optInt("stream_id", 0)
                val icon = o.optString("stream_icon", "")
                val s1 = o.optString("s1_url", "")
                val s2 = o.optString("s2_url", s1)
                if (s1.isBlank()) continue

                val servers = listOf(
                    ServerSource("${id}_s1", "Server 1", badge, s1, "Server 1", 24, "4.5 Mbps", ServerStatus.ONLINE),
                    ServerSource("${id}_s2", "Server 2", badge, s2.ifBlank { s1 }, "Server 2", 30, "4.5 Mbps", ServerStatus.FAST)
                )
                list.add(
                    Channel(
                        id = id,
                        number = o.optInt("num", 500 + i),
                        name = name,
                        nameAr = nameAr,
                        category = category,
                        resolutionBadge = badge,
                        currentShow = "Live Broadcast",
                        currentShowAr = "بث حي ومباشر",
                        nextShow = "${category.label} Live",
                        servers = servers,
                        streamId = streamId,
                        streamIcon = icon,
                        categoryName = category.label,
                        isLiveNow = true
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    /**
     * Normalizes a channel name for strict duplicate detection across the full catalog.
     */
    fun normalizeChannelKey(name: String): String {
        val cleaned = name
            .uppercase()
            .replace(Regex("\\[.*?\\]|\\(.*?\\)"), " ")
            .replace(Regex("\\b(FHD|UHD|4K|HD|SD|HEVC|H265|H\\.265|TNT|TV|LIVE|CHANNEL|AR|ARABIC)\\b"), " ")
            .replace(Regex("\\bKTV\\b"), "KUWAIT")
            .replace(Regex("\\bSPORTS\\b"), "SPORT")
            .replace(Regex("\\bNATIONAL\\b"), "NAT")
            .replace(Regex("[^A-Z0-9\\u0600-\\u06FF+]+"), "")
        return cleaned
    }

    /**
     * Keeps the first (highest-priority curated) entry for every unique ID and normalized name.
     */
    fun deduplicateChannels(channels: List<Channel>): List<Channel> {
        val seenIds = mutableSetOf<String>()
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<Channel>()
        for (ch in channels) {
            if (!seenIds.add(ch.id)) continue
            val key = normalizeChannelKey(ch.name)
            // Always keep distinct numbered beIN Sports / Foreign / Xtra / MBC / Thmanyah entries
            if (key.length >= 3 && !seenKeys.add(key)) {
                continue
            }
            result.add(ch)
        }
        return result
    }
}

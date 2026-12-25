package com.example.data.repository

import com.example.data.model.LiveMatch

/**
 * Localizes LiveScore competition and country names into natural Arabic for RTL mode,
 * while preserving original English titles for LTR / English mode.
 */
object LeagueLocalizer {

    private val countryArNames = mapOf(
        // Arab world
        "algeria" to "الجزائر",
        "morocco" to "المغرب",
        "tunisia" to "تونس",
        "egypt" to "مصر",
        "libya" to "ليبيا",
        "saudi arabia" to "السعودية",
        "uae" to "الإمارات",
        "united arab emirates" to "الإمارات",
        "qatar" to "قطر",
        "kuwait" to "الكويت",
        "bahrain" to "البحرين",
        "oman" to "عُمان",
        "iraq" to "العراق",
        "jordan" to "الأردن",
        "palestine" to "فلسطين",
        "syria" to "سوريا",
        "lebanon" to "لبنان",
        "yemen" to "اليمن",
        "sudan" to "السودان",
        "mauritania" to "موريتانيا",
        "somalia" to "الصومال",
        "djibouti" to "جيبوتي",
        "comoros" to "جزر القمر",
        // Europe
        "england" to "إنجلترا",
        "spain" to "إسبانيا",
        "italy" to "إيطاليا",
        "germany" to "ألمانيا",
        "france" to "فرنسا",
        "portugal" to "البرتغال",
        "netherlands" to "هولندا",
        "turkey" to "تركيا",
        "turkiye" to "تركيا",
        "belgium" to "بلجيكا",
        "scotland" to "إسكتلندا",
        "wales" to "ويلز",
        "northern ireland" to "أيرلندا الشمالية",
        "ireland" to "أيرلندا",
        "albania" to "ألبانيا",
        "austria" to "النمسا",
        "switzerland" to "سويسرا",
        "greece" to "اليونان",
        "poland" to "بولندا",
        "russia" to "روسيا",
        "ukraine" to "أوكرانيا",
        "denmark" to "الدنمارك",
        "sweden" to "السويد",
        "norway" to "النرويج",
        "croatia" to "كرواتيا",
        "serbia" to "صربيا",
        "czech republic" to "التشيك",
        "czechia" to "التشيك",
        "romania" to "رومانيا",
        "hungary" to "المجر",
        "bulgaria" to "بلغاريا",
        "cyprus" to "قبرص",
        "israel" to "دوري أجنبي",
        // Africa
        "benin" to "بنين",
        "burkina faso" to "بوركينا فاسو",
        "cameroon" to "الكاميرون",
        "gabon" to "الغابون",
        "ghana" to "غانا",
        "nigeria" to "نيجيريا",
        "senegal" to "السنغال",
        "ivory coast" to "ساحل العاج",
        "cote d'ivoire" to "ساحل العاج",
        "south africa" to "جنوب أفريقيا",
        "tanzania" to "تنزانيا",
        "kenya" to "كينيا",
        "uganda" to "أوغندا",
        "zambia" to "زامبيا",
        "zimbabwe" to "زيمبابوي",
        "angola" to "أنغولا",
        "dr congo" to "الكونغو الديمقراطية",
        "mali" to "مالي",
        "guinea" to "غينيا",
        "ethiopia" to "إثيوبيا",
        // Asia & Oceania
        "iran" to "إيران",
        "japan" to "اليابان",
        "south korea" to "كوريا الجنوبية",
        "china" to "الصين",
        "australia" to "أستراليا",
        "indonesia" to "إندونيسيا",
        "malaysia" to "ماليزيا",
        "thailand" to "تايلاند",
        "vietnam" to "فيتنام",
        "india" to "الهند",
        "uzbekistan" to "أوزبكستان",
        // Americas
        "brazil" to "البرازيل",
        "argentina" to "الأرجنتين",
        "usa" to "الولايات المتحدة",
        "united states" to "الولايات المتحدة",
        "mexico" to "المكسيك",
        "costa rica" to "كوستاريكا",
        "jamaica" to "جامايكا",
        "colombia" to "كولومبيا",
        "chile" to "تشيلي",
        "uruguay" to "أوروغواي",
        "peru" to "بيرو",
        "ecuador" to "الإكوادور",
        "paraguay" to "باراغواي",
        // Confederations / Global
        "international" to "دولي",
        "world" to "العالم",
        "europe" to "أوروبا",
        "africa" to "أفريقيا",
        "asia" to "آسيا",
        "south america" to "أمريكا الجنوبية",
        "north & central america" to "أمريكا الشمالية والوسطى"
    )

    private val exactLeagueAr = mapOf(
        // Continental & International
        "europe|champions league" to "دوري أبطال أوروبا",
        "europe|europa league" to "الدوري الأوروبي",
        "europe|conference league" to "دوري المؤتمر الأوروبي",
        "europe|nations league" to "دوري الأمم الأوروبية",
        "africa|champions league" to "دوري أبطال أفريقيا",
        "africa|caf champions league" to "دوري أبطال أفريقيا",
        "africa|confederation cup" to "كأس الكونفدرالية الأفريقية",
        "africa|caf confederation cup" to "كأس الكونفدرالية الأفريقية",
        "africa|africa cup of nations" to "كأس الأمم الأفريقية",
        "asia|afc champions league elite: west" to "دوري أبطال آسيا للنخبة - الغرب",
        "asia|afc champions league elite: east" to "دوري أبطال آسيا للنخبة - الشرق",
        "asia|afc champions league" to "دوري أبطال آسيا",
        "asia|afc cup" to "كأس الاتحاد الآسيوي",
        "international|world cup" to "كأس العالم",
        "international|arab cup" to "كأس العرب",
        // Arab leagues
        "algeria|ligue 1" to "الرابطة الجزائرية المحترفة الأولى",
        "algeria|ligue 2" to "الرابطة الجزائرية الثانية",
        "morocco|botola pro" to "البطولة المغربية الاحترافية",
        "tunisia|ligue i" to "الرابطة التونسية المحترفة الأولى",
        "tunisia|ligue 1" to "الرابطة التونسية المحترفة الأولى",
        "egypt|premier league" to "الدوري المصري الممتاز",
        "egypt|2. division a" to "دوري المحترفين المصري (القسم الثاني أ)",
        "iraq|iraq stars league" to "دوري نجوم العراق",
        "iraq|stars league" to "دوري نجوم العراق",
        "saudi arabia|pro league" to "دوري روشن السعودي",
        "saudi arabia|king's cup" to "كأس خادم الحرمين الشريفين",
        "united arab emirates|pro league" to "دوري أدنوك الإماراتي للمحترفين",
        "uae|pro league" to "دوري أدنوك الإماراتي للمحترفين",
        "qatar|stars league" to "دوري نجوم قطر",
        "jordan|pro league" to "الدوري الأردني للمحترفين",
        "bahrain|premier league" to "الدوري البحريني الممتاز",
        "kuwait|premier league" to "الدوري الكويتي الممتاز",
        "oman|professional league" to "دوري عمانتل للمحترفين",
        "libya|premier league: group a" to "الدوري الليبي الممتاز - المجموعة أ",
        "libya|premier league: group b" to "الدوري الليبي الممتاز - المجموعة ب",
        "libya|premier league: group c" to "الدوري الليبي الممتاز - المجموعة ج",
        "libya|premier league: group d" to "الدوري الليبي الممتاز - المجموعة د",
        // England
        "england|premier league" to "الدوري الإنجليزي الممتاز",
        "england|championship" to "دوري البطولة الإنجليزية (التشامبيونشيب)",
        "england|league 1" to "دوري الدرجة الأولى الإنجليزي",
        "england|league 2" to "دوري الدرجة الثانية الإنجليزي",
        "england|national league" to "الدوري الوطني الإنجليزي",
        "england|national league: north" to "الدوري الوطني الإنجليزي - الشمال",
        "england|national league: south" to "الدوري الوطني الإنجليزي - الجنوب",
        "england|northern premier league" to "الدوري الشمالي الممتاز الإنجليزي",
        "england|northern premier league: east division" to "الدوري الشمالي الممتاز - الشرق",
        "england|northern premier league: midlands division" to "الدوري الشمالي الممتاز - ميدلاندز",
        "england|northern premier league: west division" to "الدوري الشمالي الممتاز - الغرب",
        "england|southern league premier: central" to "الدوري الجنوبي الممتاز - الوسط",
        "england|southern league premier: south" to "الدوري الجنوبي الممتاز - الجنوب",
        "england|southern league: central divison" to "الدوري الجنوبي الإنجليزي - الوسط",
        "england|southern league: central division" to "الدوري الجنوبي الإنجليزي - الوسط",
        "england|fa cup" to "كأس الاتحاد الإنجليزي",
        "england|efl cup" to "كأس الرابطة الإنجليزية",
        // Major Europe
        "spain|laliga" to "الدوري الإسباني",
        "spain|laliga 2" to "الدوري الإسباني الدرجة الثانية",
        "spain|copa del rey" to "كأس ملك إسبانيا",
        "italy|serie a" to "الدوري الإيطالي",
        "italy|serie b" to "الدوري الإيطالي الدرجة الثانية",
        "italy|coppa italia" to "كأس إيطاليا",
        "germany|bundesliga" to "الدوري الألماني",
        "germany|2. bundesliga" to "الدوري الألماني الدرجة الثانية",
        "germany|dfb-pokal" to "كأس ألمانيا",
        "france|ligue 1" to "الدوري الفرنسي",
        "france|ligue 2" to "الدوري الفرنسي الدرجة الثانية",
        "france|coupe de france" to "كأس فرنسا",
        "portugal|primeira liga" to "الدوري البرتغالي الممتاز",
        "portugal|liga portugal 2" to "الدوري البرتغالي الدرجة الثانية",
        "netherlands|eredivisie" to "الدوري الهولندي الممتاز",
        "belgium|belgian pro league" to "الدوري البلجيكي الممتاز",
        "turkiye|super lig" to "الدوري التركي الممتاز",
        "turkey|super lig" to "الدوري التركي الممتاز",
        "turkiye|turkiye cup: qualification" to "كأس تركيا - التصفيات",
        "turkiye|turkiye cup" to "كأس تركيا",
        // Scotland, Wales, Northern Ireland, Albania
        "scotland|premiership" to "الدوري الإسكتلندي الممتاز",
        "scotland|championship" to "دوري البطولة الإسكتلندي",
        "scotland|league 1" to "دوري الدرجة الأولى الإسكتلندي",
        "scotland|league 2" to "دوري الدرجة الثانية الإسكتلندي",
        "wales|jd cymru premier" to "الدوري الويلزي الممتاز",
        "northern ireland|premiership" to "دوري أيرلندا الشمالية الممتاز",
        "northern ireland|championship" to "دوري البطولة في أيرلندا الشمالية",
        "albania|kategoria superiore" to "الدوري الألباني الممتاز",
        "albania|super cup" to "كأس السوبر الألباني",
        // Africa
        "benin|ligue 1" to "الدوري البنيني الممتاز",
        "burkina faso|ligue 1" to "دوري بوركينا فاسو الممتاز",
        "cameroon|elite 1" to "الدوري الكاميروني الممتاز",
        "gabon|championnat: division 1" to "الدوري الغابوني الممتاز",
        "ghana|premier league" to "الدوري الغاني الممتاز",
        "tanzania|premier league" to "الدوري التنزاني الممتاز",
        // Asia, Oceania, Americas
        "australia|a-league" to "الدوري الأسترالي الممتاز",
        "australia|a-league women" to "الدوري الأسترالي للسيدات",
        "iran|persian gulf pro league" to "الدوري الإيراني الممتاز",
        "iran|azadegan league" to "الدوري الإيراني الدرجة الأولى",
        "indonesia|super league" to "الدوري الإندونيسي الممتاز",
        "malaysia|super league" to "الدوري الماليزي الممتاز",
        "thailand|thai league" to "الدوري التايلاندي الممتاز",
        "vietnam|v-league" to "الدوري الفيتنامي الممتاز",
        "japan|emperor's cup" to "كأس الإمبراطور الياباني",
        "japan|j1 league" to "الدوري الياباني الممتاز",
        "costa rica|primera division apertura: final stage" to "الدوري الكوستاريكي (المرحلة النهائية)",
        "jamaica|premier league" to "الدوري الجامايكي الممتاز",
        "israel|state cup" to "كأس الدولة"
    )

    fun formatArabicLeagueTitle(country: String, stageName: String): String {
        val cLow = country.lowercase().trim()
        val sLow = stageName.lowercase().trim()

        // 1. Exact country + stage match
        exactLeagueAr["$cLow|$sLow"]?.let { return it }

        // 2. Smart generic Arabic phrasing for any future/unlisted league
        val countryAr = countryArNames[cLow]
        val translatedStage = translateStageGeneric(sLow)
        return when {
            countryAr != null && translatedStage != null -> "$countryAr • $translatedStage"
            translatedStage != null && country.isBlank() -> translatedStage
            countryAr != null -> "$countryAr • ${translateCommonWords(stageName)}"
            else -> translateCommonWords(if (country.isNotBlank()) "$country • $stageName" else stageName)
        }
    }

    /**
     * Returns localized league label based on active UI direction:
     * Arabic (RTL) -> full Arabic title; English (LTR) -> original English title.
     */
    fun getDisplayLeagueTitle(match: LiveMatch, isRtl: Boolean): String {
        if (!isRtl) return match.league
        val key = match.leagueKey
        if (key.contains("|")) {
            val parts = key.split("|", limit = 2)
            return formatArabicLeagueTitle(parts[0], parts[1])
        }
        return match.tournamentNameAr.ifBlank { match.league }
    }

    private fun translateStageGeneric(sLow: String): String? = when {
        "champions league" in sLow -> "دوري الأبطال"
        "europa league" in sLow -> "الدوري الأوروبي"
        "conference league" in sLow -> "دوري المؤتمر"
        "confederation cup" in sLow -> "كأس الكونفدرالية"
        "africa cup" in sLow -> "كأس الأمم الأفريقية"
        "super cup" in sLow -> "كأس السوبر"
        "premier league" in sLow -> "الدوري الممتاز"
        "pro league" in sLow -> "دوري المحترفين"
        "super league" in sLow -> "الدوري الممتاز"
        "first division" in sLow || "division 1" in sLow || "ligue 1" in sLow || "ligue i" in sLow -> "الدوري الأول"
        "second division" in sLow || "division 2" in sLow || "ligue 2" in sLow -> "الدرجة الثانية"
        "championship" in sLow -> "دوري البطولة"
        "national league" in sLow -> "الدوري الوطني"
        "women" in sLow -> "بطولة السيدات"
        "qualification" in sLow -> "التصفيات"
        "final stage" in sLow -> "المرحلة النهائية"
        "cup" in sLow -> "بطولة الكأس"
        "friendly" in sLow || "friendlies" in sLow -> "مباريات ودية"
        else -> null
    }

    private fun translateCommonWords(raw: String): String {
        return raw
            .replace(Regex("\\bGroup A\\b", RegexOption.IGNORE_CASE), "المجموعة أ")
            .replace(Regex("\\bGroup B\\b", RegexOption.IGNORE_CASE), "المجموعة ب")
            .replace(Regex("\\bGroup C\\b", RegexOption.IGNORE_CASE), "المجموعة ج")
            .replace(Regex("\\bGroup D\\b", RegexOption.IGNORE_CASE), "المجموعة د")
            .replace(Regex("\\bGroup E\\b", RegexOption.IGNORE_CASE), "المجموعة هـ")
            .replace(Regex("\\bGroup F\\b", RegexOption.IGNORE_CASE), "المجموعة و")
            .replace(Regex("\\bNorth\\b", RegexOption.IGNORE_CASE), "الشمال")
            .replace(Regex("\\bSouth\\b", RegexOption.IGNORE_CASE), "الجنوب")
            .replace(Regex("\\bEast\\b", RegexOption.IGNORE_CASE), "الشرق")
            .replace(Regex("\\bWest\\b", RegexOption.IGNORE_CASE), "الغرب")
            .replace(Regex("\\bCentral\\b", RegexOption.IGNORE_CASE), "الوسط")
            .replace(Regex("\\bQualification\\b", RegexOption.IGNORE_CASE), "التصفيات")
            .replace(Regex("\\bFinal Stage\\b", RegexOption.IGNORE_CASE), "المرحلة النهائية")
            .replace(Regex("\\bSemi-Final\\b", RegexOption.IGNORE_CASE), "نصف النهائي")
            .replace(Regex("\\bQuarter-Final\\b", RegexOption.IGNORE_CASE), "ربع النهائي")
            .replace(Regex("\\bPlay-Off\\b|\\bPlayoff\\b", RegexOption.IGNORE_CASE), "الملحق")
            .replace(Regex("\\bWomen\\b", RegexOption.IGNORE_CASE), "السيدات")
            .replace(Regex("\\bCup\\b", RegexOption.IGNORE_CASE), "الكأس")
            .replace(Regex("\\bLeague\\b", RegexOption.IGNORE_CASE), "الدوري")
    }
}

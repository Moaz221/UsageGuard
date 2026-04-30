package com.example.usageguard.utils

import com.example.usageguard.data.model.AppCategory

object CategoryClassifier {

    /**
     * تصنيف ذكي للتطبيقات على أساس الـ package name
     */
    fun classify(packageName: String): AppCategory {
        val pkg = packageName.lowercase()

        return when {
            // ─── Social Media ───
            isMatch(pkg, listOf(
                "instagram", "facebook", "twitter", "x.android",
                "tiktok", "musically", "snapchat", "pinterest",
                "linkedin", "tumblr", "reddit", "threads",
                "bereal", "vk.com", "weibo"
            )) -> AppCategory.SOCIAL_MEDIA

            // ─── Video & Streaming ───
            isMatch(pkg, listOf(
                "youtube", "netflix", "disney", "primevideo",
                "hulu", "hbomax", "shahid", "watchit",
                "starzplay", "twitch", "vimeo", "dailymotion",
                "anghami.tv", "paramount", "peacocktv"
            )) -> AppCategory.VIDEO_STREAMING

            // ─── Games ───
            isMatch(pkg, listOf(
                "pubg", "freefire", "garena", "callofduty",
                "minecraft", "roblox", "amongus", "fortnite",
                "clash", "candycrush", "subwaysurf", "ludo",
                "chess", "8ball", "carrom", ".game", "games.",
                "miniclip", "supercell", "gameloft", "ea.",
                "ubisoft", "rockstargames"
            )) -> AppCategory.GAMES

            // ─── Communication ───
            isMatch(pkg, listOf(
                "whatsapp", "telegram", "messenger", "viber",
                "signal", "skype", "discord", "wechat",
                "line.android", "kakao", "imo.android",
                "messaging", "messages", "googlevoice",
                ".sms", ".mms"
            )) -> AppCategory.COMMUNICATION

            // ─── Work & Productivity ───
            isMatch(pkg, listOf(
                "microsoft.teams", "slack", "zoom",
                "office", "word", "excel", "powerpoint",
                "outlook", "onenote", "onedrive",
                "googlemail", "gmail", "googledrive",
                "googledocs", "googlesheets", "googleslides",
                "notion", "evernote", "trello", "asana",
                "monday", "clickup", "todoist", "anydo"
            )) -> AppCategory.WORK

            // ─── Shopping ───
            isMatch(pkg, listOf(
                "amazon", "noon", "aliexpress", "alibaba",
                "ebay", "shopify", "souq", "jumia",
                "namshi", "carrefour", "lulu", "spinneys",
                "talabat", "elmenus", "otlob", "hungerstation"
            )) -> AppCategory.SHOPPING

            // ─── Browsers ───
            isMatch(pkg, listOf(
                "chrome", "firefox", "opera", "brave",
                "edge", "samsung.android.app.sbrowser",
                "uc.browser", "duckduckgo", "vivaldi",
                "tor.android", "yandex.browser"
            )) -> AppCategory.BROWSER

            // ─── Music ───
            isMatch(pkg, listOf(
                "spotify", "anghami", "soundcloud",
                "applemusic", "deezer", "tidal", "pandora",
                "shazam", "youtubemusic", "audible",
                "podcast", "tunein", "audiomack"
            )) -> AppCategory.MUSIC

            // ─── News ───
            isMatch(pkg, listOf(
                "news", "cnn", "bbc", "reuters", "bloomberg",
                "youm7", "almasryalyoum", "aljazeera",
                "skynews", "alarabiya", "feedly", "flipboard",
                "googlenews", "smartnews"
            )) -> AppCategory.NEWS

            // ─── Education ───
            isMatch(pkg, listOf(
                "duolingo", "khanacademy", "coursera",
                "udemy", "edx", "byjus", "brilliant",
                "memrise", "babbel", "rosetta",
                "googleclassroom", "kahoot", "quizlet",
                "wikipedia", "ted.android"
            )) -> AppCategory.EDUCATION

            // ─── Finance ───
            isMatch(pkg, listOf(
                "bank", "paypal", "wise.android", "revolut",
                "fawry", "cibmobile", "qnb", "alahli",
                "binance", "coinbase", "metamask", "trustwallet",
                "wallet", "mintapp", "bnymellon"
            )) -> AppCategory.FINANCE

            // ─── Maps & Navigation ───
            isMatch(pkg, listOf(
                "maps", "googlemaps", "waze", "uber",
                "careem", "lyft", "indriver", "bolt",
                "didiglobal", "swvl", "yandexmaps",
                "tomtom", "here.app"
            )) -> AppCategory.NAVIGATION

            // ─── Photo & Video ───
            isMatch(pkg, listOf(
                "camera", "gallery", "googlephotos",
                "snapseed", "vsco", "lightroom", "picsart",
                "canva", "capcut", "kinemaster", "vivavideo",
                "inshot", "photoshop", "afterlight"
            )) -> AppCategory.PHOTO_VIDEO

            // ─── Health & Fitness ───
            isMatch(pkg, listOf(
                "fitness", "health", "googlefit", "samsunghealth",
                "myfitnesspal", "strava", "nikerunclub",
                "headspace", "calm", "fitbit", "garmin",
                "stepcounter", "yoga", "workout"
            )) -> AppCategory.HEALTH

            // ─── System ───
            isMatch(pkg, listOf(
                "android.systemui", "com.android.settings",
                "com.google.android.gms", "com.android.vending",
                "com.android.providers", "com.qualcomm",
                "com.samsung.android.system", "com.huawei.systemmanager",
                "com.miui.system", "com.oppo.system"
            )) -> AppCategory.SYSTEM

            else -> AppCategory.OTHER
        }
    }

    private fun isMatch(pkg: String, patterns: List<String>): Boolean {
        return patterns.any { pkg.contains(it) }
    }

    /**
     * تجميع تطبيقات على أساس الـ category
     */
    fun groupByCategory(apps: List<Pair<String, String>>): Map<AppCategory, List<Pair<String, String>>> {
        return apps.groupBy { (_, packageName) -> classify(packageName) }
    }
}

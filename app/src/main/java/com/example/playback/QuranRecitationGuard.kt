package com.example.playback

import androidx.media3.common.MediaItem
import com.example.data.Song

/**
 * HARD RED-LINE SAFEGUARD — CARVED IN PLAYBACK ENGINE.
 *
 * Quran recitations (القرآن الكريم / التلاوة) MUST NEVER be faded out early, overlapped,
 * or crossfaded into/from another track. Any track identified as Quran, Surah, Tilawa,
 * Adhan, Ruqyah, Dua, Adhkar, or recited by a Qari bypasses Crossfade 100% of the time,
 * regardless of user settings.
 */
object QuranRecitationGuard {
    const val EXTRA_FILE_PATH = "com.example.auxio.EXTRA_FILE_PATH"
    const val EXTRA_GENRE = "com.example.auxio.EXTRA_GENRE"

    private val TASHKEEL_AND_TATWEEL = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
    private val NON_WORD_SEPARATORS = Regex("[_\\-./\\\\|,;:()\\[\\]{}]+")
    private val MULTI_SPACE = Regex("\\s+")

    private val CORE_KEYWORDS =
        listOf(
            // Arabic keywords (normalized)
            "قران",
            "القران",
            "تلاوه",
            "تلاوات",
            "مرتل",
            "مجود",
            "مصحف",
            "المصحف",
            "سوره",
            "ترتيل",
            "تجويد",
            "قارئ",
            "القارئ",
            "قراءات",
            "ختمه",
            "اذان",
            "الاذان",
            "رقيه",
            "الرقيه",
            "اذكار",
            "الاذكار",
            "دعاء",
            "ادعيه",
            "جزء عم",
            "الذكر الحكيم",
            // English / transliterated keywords
            "quran",
            "qur'an",
            "koran",
            "tilawa",
            "tilawat",
            "mushaf",
            "recitation",
            "reciter",
            "qari",
            "tajweed",
            "tajwid",
            "tartil",
            "murattal",
            "mujawwad",
            "surah",
            "ruqyah",
            "adhkar",
            "azkar",
            "adhan",
            "azan",
        )

    private val DISTINCTIVE_SURAHS_AR =
        listOf(
            "الفاتحه", "البقره", "ال عمران", "النساء", "المائده", "الانعام", "الاعراف",
            "الانفال", "التوبه", "الاسراء", "الكهف", "الانبياء", "المؤمنون", "الفرقان",
            "الشعراء", "النمل", "القصص", "العنكبوت", "لقمان", "السجده", "الاحزاب",
            "الصافات", "غافر", "فصلت", "الشوري", "الزخرف", "الدخان", "الجاثيه",
            "الاحقاف", "الحجرات", "الذاريات", "الرحمن", "الواقعه", "المجادله", "الحشر",
            "الممتحنه", "المنافقون", "التغابن", "التحريم", "الحاقه", "المعارج", "المزمل",
            "المدثر", "القيامه", "المرسلات", "النبا", "النازعات", "عبس", "التكوير",
            "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الاعلي", "الغاشيه",
            "البينه", "الزلزله", "العاديات", "القارعه", "التكاثر", "الهمزه", "قريش",
            "الماعون", "الكوثر", "الكافرون", "المسد", "الاخلاص", "الفلق",
        )

    private val DISTINCTIVE_SURAHS_EN =
        listOf(
            "fatiha", "fatihah", "baqarah", "baqara", "imran", "nisaa", "maidah",
            "anam", "araf", "anfal", "tawbah", "isra", "kahf", "maryam", "anbiya",
            "muminun", "furqan", "shuara", "ankabut", "luqman", "sajdah", "ahzab",
            "yaseen", "yasin", "saffat", "zumar", "ghafir", "fussilat", "shura",
            "dukhan", "jathiyah", "ahqaf", "hujurat", "dhariyat", "rahman",
            "waqiah", "waqia", "hashr", "mumtahanah", "munafiqun", "taghabun",
            "mulk", "haqqah", "maarij", "muzammil", "muddathir", "qiyamah",
            "mursalat", "naba", "naziat", "takwir", "infitar", "mutaffifin",
            "inshiqaq", "buruj", "tariq", "alaa", "ghashiyah", "bayyinah",
            "zalzalah", "adiyat", "qariah", "takathur", "humazah", "quraysh",
            "maun", "kawthar", "kafirun", "masad", "ikhlas", "falaq",
        )

    private val RECITERS =
        listOf(
            // Arabic reciters (normalized)
            "الحصري", "عبد الباسط", "عبدالباسط", "المنشاوي", "الطبلاوي",
            "مصطفي اسماعيل", "العفاسي", "مشاري راشد", "مشاري العفاسي",
            "السديس", "الشريم", "المعيقلي", "ماهر المعيقلي", "ياسر الدوسري",
            "الدوسري", "ناصر القطامي", "القطامي", "احمد العجمي", "العجمي",
            "سعد الغامدي", "الغامدي", "هزاع البلوشي", "اسلام صبحي",
            "احمد النفيس", "النفيس", "فارس عباد", "ادريس ابكر",
            "خالد الجليل", "بندر بليله", "بدر التركي", "علي جابر",
            "محمد ايوب", "الحذيفي", "عبدالله بصفر", "توفيق الصايغ",
            "عمر القزابري", "العيون الكوشي", "رعد الكردي", "منصور السالمي",
            "نايف الفيصل", "وديع اليمني", "عبدالرحمن مسعد", "عبد الرحمن مسعد",
            "شعبان الصياد", "الشحات انور", "محمود علي البنا", "محمد رفعت",
            "خليفه الطنيجي", "صلاح بو خاطر", "ابو بكر الشاطري", "الشاطري",
            "سيد متولي", "غلوش", "البهتيمي",
            // English transliterated reciters
            "alafasy", "afasy", "mishary", "sudais", "shuraim", "muaiqly",
            "dosari", "dossary", "qatami", "husary", "hussary", "minshawi",
            "abdulbasit", "abdul basit", "ghamdi", "al ajmi", "fares abbad",
            "idris abkar", "islam sobhi", "hazza al balushi", "raad al kurdi",
            "al jaleel", "ali jaber", "hudhaify", "shatri", "tablawi", "basfar",
        )

    private val GENRE_PROTECTED =
        listOf("quran", "قران", "تلاو", "islamic", "ديني", "religious", "recitation")

    fun normalizeForMatch(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val noDiacritics = TASHKEEL_AND_TATWEEL.replace(raw, "")
        val normalizedChars =
            buildString(noDiacritics.length) {
                for (ch in noDiacritics) {
                    append(
                        when (ch) {
                            'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                            'ى' -> 'ي'
                            'ة' -> 'ه'
                            'ؤ' -> 'و'
                            'ئ' -> 'ي'
                            else -> ch.lowercaseChar()
                        },
                    )
                }
            }
        return MULTI_SPACE.replace(NON_WORD_SEPARATORS.replace(normalizedChars, " "), " ").trim()
    }

    fun isProtectedRecitation(song: Song?): Boolean {
        if (song == null) return false
        return isProtectedMetadata(
            title = song.title,
            artist = song.artist,
            album = song.album,
            genre = song.genre,
            path = song.path,
            uriString = song.contentUri.toString(),
        )
    }

    fun isProtectedMediaItem(item: MediaItem?): Boolean {
        if (item == null) return false
        val meta = item.mediaMetadata
        val extras = meta.extras
        return isProtectedMetadata(
            title = meta.title?.toString(),
            artist = meta.artist?.toString(),
            album = meta.albumTitle?.toString(),
            genre = extras?.getString(EXTRA_GENRE) ?: meta.genre?.toString(),
            path = extras?.getString(EXTRA_FILE_PATH),
            uriString = item.localConfiguration?.uri?.toString(),
        )
    }

    /**
     * Hard playback gate: NEVER crossfade if EITHER the outgoing track OR incoming track is Quran/Tilawa.
     */
    fun canCrossfade(current: Song?, next: Song?): Boolean {
        if (current == null || next == null) return false
        return !isProtectedRecitation(current) && !isProtectedRecitation(next)
    }

    /**
     * Service-level hard playback gate: CANNOT be bypassed by UI, controller, or any caller.
     */
    fun canCrossfadeMediaItems(current: MediaItem?, next: MediaItem?): Boolean {
        if (current == null || next == null) return false
        return !isProtectedMediaItem(current) && !isProtectedMediaItem(next)
    }

    fun isProtectedMetadata(
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        genre: String? = null,
        path: String? = null,
        uriString: String? = null,
    ): Boolean {
        val normGenre = normalizeForMatch(genre)
        if (normGenre.isNotEmpty() && GENRE_PROTECTED.any { containsTokenOrPhrase(normGenre, it) }) {
            return true
        }

        val combined =
            listOf(title, artist, album, path, uriString)
                .map { normalizeForMatch(it) }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        if (combined.isEmpty()) return false

        if (CORE_KEYWORDS.any { containsTokenOrPhrase(combined, it) }) return true
        if (RECITERS.any { containsTokenOrPhrase(combined, it) }) return true

        val normTitle = normalizeForMatch(title)
        val normAlbum = normalizeForMatch(album)
        val normPath = normalizeForMatch(path)
        val targets = listOf(normTitle, normAlbum, normPath).filter { it.isNotEmpty() }

        for (target in targets) {
            if (DISTINCTIVE_SURAHS_AR.any { containsTokenOrPhrase(target, it) }) return true
            if (DISTINCTIVE_SURAHS_EN.any { containsTokenOrPhrase(target, it) }) return true
            // Pattern like "001 الفاتحة" or "114 الناس" or "002 al baqarah"
            if (Regex("""(^|\s)\d{3}\s+(الفاتحه|البقره|الناس|يوسف|مريم|نوح|طه|يس|ق|ص)\b""").containsMatchIn(target)) {
                return true
            }
        }
        return false
    }

    private fun containsTokenOrPhrase(haystack: String, needle: String): Boolean {
        if (haystack.isEmpty() || needle.isEmpty()) return false
        var start = 0
        while (true) {
            val idx = haystack.indexOf(needle, startIndex = start)
            if (idx < 0) return false
            val beforeOk = idx == 0 || haystack[idx - 1] == ' '
            val afterIdx = idx + needle.length
            val afterOk = afterIdx >= haystack.length || haystack[afterIdx] == ' '
            if (beforeOk && afterOk) return true
            start = idx + 1
        }
    }
}

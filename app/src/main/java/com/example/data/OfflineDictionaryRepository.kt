package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import android.util.Log
import com.example.model.GrammarTagType
import java.io.InputStreamReader
import java.util.Locale

private const val TAG = "OfflineDictionaryRepo"

data class DictParticle(
    val surface: String,
    val reading: String,
    val romaji: String,
    val role: String,
    val tr: String
)

data class DictWord(
    val id: String,
    val kanji: String,
    val kana: String,
    val romaji: String,
    val trList: List<String>,
    val pos: String,
    val jlpt: String,
    val category: String
) {
    val primaryTr: String get() = trList.firstOrNull().orEmpty()
}

data class DictPhrase(
    val kanji: String,
    val kana: String,
    val romaji: String,
    val tr: String,
    val tone: String,
    val category: String
)

data class DictAuxiliary(
    val surface: String,
    val reading: String,
    val romaji: String,
    val roleTr: String,
    val meaningTr: String,
    val tagType: GrammarTagType
)

data class DictionaryIndex(
    val particles: List<DictParticle>,
    val words: List<DictWord>,
    val phrases: List<DictPhrase>,
    val jpSurfaceMap: Map<String, Any>,
    val maxSurfaceLength: Int,
    val trExactMap: Map<String, List<DictWord>>,
    val trAsciiMap: Map<String, List<DictWord>>,
    val romajiMap: Map<String, DictWord>,
    val jlptWordsByLevel: Map<String, List<DictWord>>
)

/**
 * Shared singleton repository that lazily streams the bundled 6.3 MB `dictionary.json`
 * (39,004 words) + `dictionary_jlpt_core.json` (42 particles, 58 phrases, 790 JLPT words)
 * using Android's streaming [JsonReader] for low memory usage and fast O(1) HashMap lookups.
 */
object OfflineDictionaryRepository {

    @Volatile
    private var cachedIndex: DictionaryIndex? = null

    private val trLocale = Locale("tr", "TR")

    val commonAuxiliaries: List<DictAuxiliary> = listOf(
        DictAuxiliary("ございます", "ございます", "gozaimasu", "Resmi yardımcı fiil", "saygılı bulunuş / nezaket eki", GrammarTagType.AUXILIARY),
        DictAuxiliary("でございます", "でございます", "de gozaimasu", "Resmi bildirme eki (Keigo)", "-dir / -dır (çok resmi)", GrammarTagType.AUXILIARY),
        DictAuxiliary("いたしました", "いたしました", "itashimashita", "Alçakgönüllü fiil (Keigo)", "yaptım (resmi)", GrammarTagType.AUXILIARY),
        DictAuxiliary("いたします", "いたします", "itashimasu", "Alçakgönüllü fiil (Keigo)", "yaparım / ediyorum (resmi)", GrammarTagType.AUXILIARY),
        DictAuxiliary("ていました", "ていました", "te imashita", "Şimdiki/sürekli geçmiş", "-yordu", GrammarTagType.AUXILIARY),
        DictAuxiliary("ています", "ています", "te imasu", "Şimdiki/sürekli zaman", "-yor / -makta", GrammarTagType.AUXILIARY),
        DictAuxiliary("ている", "ている", "te iru", "Sürekli durum (günlük)", "-yor / halinde", GrammarTagType.AUXILIARY),
        DictAuxiliary("ください", "ください", "kudasai", "Rica kalıbı", "lütfen ... yapınız", GrammarTagType.AUXILIARY),
        DictAuxiliary("ませんでした", "ませんでした", "masen deshita", "Kibar olumsuz geçmiş", "-madı / -medi", GrammarTagType.AUXILIARY),
        DictAuxiliary("ました", "ました", "mashita", "Kibar geçmiş zaman", "-dı / -di", GrammarTagType.AUXILIARY),
        DictAuxiliary("ません", "ません", "masen", "Kibar olumsuz", "-maz / -mez", GrammarTagType.AUXILIARY),
        DictAuxiliary("でしょう", "でしょう", "deshou", "Kibar tahmin eki", "olsa gerek / sanırım", GrammarTagType.AUXILIARY),
        DictAuxiliary("でした", "でした", "deshita", "Kibar geçmiş bildirme", "-idi", GrammarTagType.AUXILIARY),
        DictAuxiliary("ます", "ます", "masu", "Kibar fiil eki", "kibar geniş/şimdiki zaman", GrammarTagType.AUXILIARY),
        DictAuxiliary("です", "です", "desu", "Kibar bildirme eki", "-dir / -dır (kibar)", GrammarTagType.AUXILIARY),
        DictAuxiliary("たい", "たい", "tai", "İstek eki", "-mek istiyor", GrammarTagType.AUXILIARY),
        DictAuxiliary("ない", "ない", "nai", "Olumsuzluk eki", "değil / -ma", GrammarTagType.AUXILIARY),
        DictAuxiliary("だ", "だ", "da", "Günlük bildirme eki", "-dir (samimi)", GrammarTagType.AUXILIARY)
    )

    fun getIndex(context: Context): DictionaryIndex {
        cachedIndex?.let { return it }
        synchronized(this) {
            cachedIndex?.let { return it }
            val appCtx = context.applicationContext
            val particles = mutableListOf<DictParticle>()
            val words = mutableListOf<DictWord>()
            val phrases = mutableListOf<DictPhrase>()
            val seenKanjiKana = HashSet<String>(42_000)

            // 1. Load core curated JLPT dictionary first (gives priority to JLPT-tagged words, particles, and phrases)
            streamDictionaryAsset(appCtx, "dictionary_jlpt_core.json", particles, words, phrases, seenKanjiKana)

            // 2. Load 6.3 MB expanded 39,004-word dictionary via streaming JsonReader
            streamDictionaryAsset(appCtx, "dictionary.json", particles, words, phrases, seenKanjiKana)

            // 3. Merge built-in KotoBi vocabulary and quick phrases as supplementary offline entries
            KotoBiContent.vocabulary.forEach { v ->
                val dedupKey = "${v.kanji}|${v.reading}"
                if (seenKanjiKana.add(dedupKey)) {
                    words += DictWord(
                        id = v.id,
                        kanji = v.kanji,
                        kana = v.reading,
                        romaji = v.romaji,
                        trList = v.meaningTr.split(",", "/", ";").map { it.trim() }.filter { it.isNotEmpty() },
                        pos = v.partOfSpeechTr.lowercase(trLocale),
                        jlpt = v.level.code,
                        category = v.category.labelTr
                    )
                }
            }

            val existingPhrases = phrases.map { it.kanji }.toHashSet()
            KotoBiContent.quickPhrases.forEach { p ->
                if (existingPhrases.add(p.japanese)) {
                    phrases += DictPhrase(
                        kanji = p.japanese,
                        kana = p.reading,
                        romaji = p.romaji,
                        tr = p.turkish,
                        tone = "kibar",
                        category = p.categoryTr
                    )
                }
            }

            // Build fast HashMap indexes (O(1) lookups instead of scanning 39,004 entries!)
            val surfaceMap = HashMap<String, Any>(words.size * 2)
            var maxSurfaceLen = 1
            val trExactMap = HashMap<String, MutableList<DictWord>>(words.size)
            val trAsciiMap = HashMap<String, MutableList<DictWord>>(words.size)
            val romajiMap = HashMap<String, DictWord>(words.size)
            val jlptBuckets = HashMap<String, MutableList<DictWord>>()

            words.forEach { w ->
                if (surfaceMap.putIfAbsent(w.kanji, w) == null && w.kanji.length > maxSurfaceLen) {
                    maxSurfaceLen = w.kanji.length
                }
                if (w.kana != w.kanji && w.kana.length >= 2) {
                    if (surfaceMap.putIfAbsent(w.kana, w) == null && w.kana.length > maxSurfaceLen) {
                        maxSurfaceLen = w.kana.length
                    }
                }
                if (w.romaji.isNotBlank()) {
                    romajiMap.putIfAbsent(w.romaji.lowercase(Locale.US), w)
                }
                val levelKey = w.jlpt.uppercase(Locale.US)
                if (levelKey in setOf("N5", "N4", "N3", "N2", "N1")) {
                    jlptBuckets.getOrPut(levelKey) { mutableListOf() }.add(w)
                }
                w.trList.forEach { trRaw ->
                    val norm = normalizeTurkish(trRaw)
                    if (norm.isNotEmpty()) {
                        trExactMap.getOrPut(norm) { mutableListOf() }.add(w)
                        val ascii = foldTurkishDiacritics(norm)
                        if (ascii.isNotEmpty()) {
                            trAsciiMap.getOrPut(ascii) { mutableListOf() }.add(w)
                        }
                        // Also index clean base before parentheses e.g. "su (içme)" -> "su"
                        if (trRaw.contains('(')) {
                            val baseNorm = normalizeTurkish(trRaw.substringBefore('('))
                            if (baseNorm.length >= 2 && baseNorm != norm) {
                                trExactMap.getOrPut(baseNorm) { mutableListOf() }.add(w)
                                trAsciiMap.getOrPut(foldTurkishDiacritics(baseNorm)) { mutableListOf() }.add(w)
                            }
                        }
                    }
                }
            }

            commonAuxiliaries.forEach { aux ->
                surfaceMap.putIfAbsent(aux.surface, aux)
                if (aux.surface.length > maxSurfaceLen) maxSurfaceLen = aux.surface.length
            }
            particles.forEach { p ->
                surfaceMap[p.surface] = p
                if (p.surface.length > maxSurfaceLen) maxSurfaceLen = p.surface.length
            }

            val built = DictionaryIndex(
                particles = particles,
                words = words,
                phrases = phrases,
                jpSurfaceMap = surfaceMap,
                maxSurfaceLength = maxSurfaceLen.coerceAtMost(24),
                trExactMap = trExactMap,
                trAsciiMap = trAsciiMap,
                romajiMap = romajiMap,
                jlptWordsByLevel = jlptBuckets
            )
            cachedIndex = built
            Log.i(TAG, "Offline dictionary ready: ${words.size} words, ${particles.size} particles, ${phrases.size} phrases")
            return built
        }
    }

    private fun streamDictionaryAsset(
        context: Context,
        assetName: String,
        particles: MutableList<DictParticle>,
        words: MutableList<DictWord>,
        phrases: MutableList<DictPhrase>,
        seenKanjiKana: MutableSet<String>
    ) {
        try {
            context.assets.open(assetName).use { stream ->
                JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "particles" -> readParticlesArray(reader, particles)
                            "words" -> readWordsArray(reader, words, seenKanjiKana)
                            "phrases" -> readPhrasesArray(reader, phrases)
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Skipping/error loading $assetName: ${e.message}")
        }
    }

    private fun readParticlesArray(reader: JsonReader, out: MutableList<DictParticle>) {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return
        }
        val existing = out.map { it.surface }.toHashSet()
        reader.beginArray()
        while (reader.hasNext()) {
            var surface = ""
            var reading = ""
            var romaji = ""
            var role = "Edat"
            var tr = ""
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "surface" -> surface = nextStringSafe(reader)
                    "reading" -> reading = nextStringSafe(reader)
                    "romaji" -> romaji = nextStringSafe(reader)
                    "role" -> role = nextStringSafe(reader)
                    "tr" -> tr = nextStringSafe(reader)
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (surface.isNotEmpty() && existing.add(surface)) {
                out += DictParticle(
                    surface = surface,
                    reading = reading.ifEmpty { surface },
                    romaji = romaji,
                    role = role.ifEmpty { "Edat" },
                    tr = tr
                )
            }
        }
        reader.endArray()
    }

    private fun readWordsArray(
        reader: JsonReader,
        out: MutableList<DictWord>,
        seenKanjiKana: MutableSet<String>
    ) {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return
        }
        var idx = 0
        reader.beginArray()
        while (reader.hasNext()) {
            var id = ""
            var kanji = ""
            var kana = ""
            var romaji = ""
            val trList = ArrayList<String>(3)
            var pos = "isim"
            var jlpt = "Genel"
            var category = "Genel"

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "id" -> id = nextStringSafe(reader)
                    "kanji" -> kanji = nextStringSafe(reader)
                    "kana" -> kana = nextStringSafe(reader)
                    "romaji" -> romaji = nextStringSafe(reader)
                    "pos" -> pos = nextStringSafe(reader)
                    "jlpt" -> jlpt = nextStringSafe(reader)
                    "category" -> category = nextStringSafe(reader)
                    "tr" -> {
                        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                val t = nextStringSafe(reader)
                                if (t.isNotEmpty()) trList.add(t)
                            }
                            reader.endArray()
                        } else {
                            val single = nextStringSafe(reader)
                            if (single.isNotEmpty()) trList.add(single)
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            idx++
            val resolvedKanji = kanji.ifEmpty { kana }
            val resolvedKana = kana.ifEmpty { kanji }
            if (resolvedKanji.isNotEmpty() && trList.isNotEmpty()) {
                val dedupKey = "$resolvedKanji|$resolvedKana"
                if (seenKanjiKana.add(dedupKey)) {
                    out += DictWord(
                        id = id.ifEmpty { "w_$idx" },
                        kanji = resolvedKanji,
                        kana = resolvedKana,
                        romaji = romaji,
                        trList = trList,
                        pos = pos.ifEmpty { "isim" },
                        jlpt = jlpt.ifEmpty { "Genel" },
                        category = category.ifEmpty { "Genel" }
                    )
                }
            }
        }
        reader.endArray()
    }

    private fun readPhrasesArray(reader: JsonReader, out: MutableList<DictPhrase>) {
        if (reader.peek() != JsonToken.BEGIN_ARRAY) {
            reader.skipValue()
            return
        }
        val existing = out.map { it.kanji }.toHashSet()
        reader.beginArray()
        while (reader.hasNext()) {
            var kanji = ""
            var kana = ""
            var romaji = ""
            var tr = ""
            var tone = "kibar"
            var category = "Günlük"
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "kanji" -> kanji = nextStringSafe(reader)
                    "kana" -> kana = nextStringSafe(reader)
                    "romaji" -> romaji = nextStringSafe(reader)
                    "tr" -> tr = nextStringSafe(reader)
                    "tone" -> tone = nextStringSafe(reader)
                    "category" -> category = nextStringSafe(reader)
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            val resolvedKanji = kanji.ifEmpty { kana }
            val resolvedKana = kana.ifEmpty { kanji }
            if (resolvedKanji.isNotEmpty() && tr.isNotEmpty() && existing.add(resolvedKanji)) {
                out += DictPhrase(
                    kanji = resolvedKanji,
                    kana = resolvedKana,
                    romaji = romaji,
                    tr = tr,
                    tone = tone.ifEmpty { "kibar" },
                    category = category.ifEmpty { "Günlük" }
                )
            }
        }
        reader.endArray()
    }

    private fun nextStringSafe(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonToken.STRING -> reader.nextString().trim()
            JsonToken.NUMBER -> reader.nextString().trim()
            JsonToken.NULL -> {
                reader.nextNull()
                ""
            }
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    fun findBestTurkishWord(rawToken: String, index: DictionaryIndex): DictWord? {
        val normToken = normalizeTurkish(rawToken)
        if (normToken.length < 2) return null
        val stems = buildTurkishStemCandidates(normToken)

        // 1. Exact Turkish HashMap lookup (O(1))
        for (stem in stems) {
            index.trExactMap[stem]?.firstOrNull()?.let { return it }
        }

        // 2. ASCII-folded Turkish HashMap lookup (O(1))
        for (stem in stems) {
            val ascii = foldTurkishDiacritics(stem)
            index.trAsciiMap[ascii]?.firstOrNull()?.let { return it }
        }

        // 3. Romaji HashMap lookup (O(1))
        val asciiToken = foldTurkishDiacritics(normToken)
        index.romajiMap[asciiToken]?.let { return it }

        return null
    }

    fun findByJapaneseOrRomaji(rawQuery: String, index: DictionaryIndex): DictWord? {
        val cleaned = rawQuery.trim().replace(Regex("[。、！？!?,\\.\\s「」『』]"), "")
        if (cleaned.isEmpty()) return null
        val hit = index.jpSurfaceMap[cleaned]
        if (hit is DictWord) return hit
        val ascii = foldTurkishDiacritics(cleaned.lowercase(trLocale))
        return index.romajiMap[ascii]
    }

    fun normalizeTurkish(text: String): String =
        text.lowercase(trLocale)
            .replace(Regex("[.,!?;:\"'()\\[\\]«»“”]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun foldTurkishDiacritics(text: String): String =
        text.replace('ı', 'i')
            .replace('İ', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')

    fun buildTurkishStemCandidates(word: String): List<String> {
        val candidates = linkedSetOf(word)
        val suffixes = listOf(
            "iyorum", "ıyorum", "uyorum", "üyorum",
            "iyorsun", "ıyorsun", "uyor", "iyor", "ıyor", "üyor",
            "leri", "ları", "lerim", "larım",
            "den", "dan", "ten", "tan",
            "ler", "lar", "mek", "mak",
            "yi", "yı", "yu", "yü",
            "ye", "ya",
            "de", "da", "te", "ta",
            "im", "ım", "um", "üm",
            "in", "ın", "un", "ün",
            "mi", "mı", "mu", "mü",
            "e", "a", "i", "ı", "u", "ü"
        )
        for (suffix in suffixes) {
            if (word.endsWith(suffix) && word.length - suffix.length >= 2) {
                val stem = word.removeSuffix(suffix)
                candidates += stem
                if (stem.length >= 3) {
                    // Consonant softening reversal (e.g. kitabı -> kitap, yemeği -> yemek)
                    when (stem.last()) {
                        'b' -> candidates += stem.dropLast(1) + 'p'
                        'd' -> candidates += stem.dropLast(1) + 't'
                        'c' -> candidates += stem.dropLast(1) + 'ç'
                        'ğ' -> candidates += stem.dropLast(1) + 'k'
                    }
                    candidates += "${stem}mek"
                    candidates += "${stem}mak"
                }
            }
        }
        return candidates.toList()
    }
}

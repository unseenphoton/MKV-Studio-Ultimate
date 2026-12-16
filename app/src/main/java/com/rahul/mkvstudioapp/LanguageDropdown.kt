package com.rahul.mkvstudioapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import java.util.Locale

data class LanguageOption(
    val code: String,
    val label: String,
    val dialect: String = "",
    val category: String = "Language"
) {
    fun displayText(): String = if (dialect.isBlank()) {
        "$label ($code)"
    } else {
        "$label — $dialect ($code)"
    }

    fun searchBlob(): String = "$label $dialect $code $category".lowercase(Locale.US)
}

val UndefinedLanguage = LanguageOption(
    code = "und",
    label = "Undefined",
    dialect = "Unspecified",
    category = "Default"
)

val ExpandedLanguagesAndDialects: List<LanguageOption> = listOf(
    UndefinedLanguage,
    // Indian Languages & Dialects
    LanguageOption("hin", "Hindi", "Standard", "Indic"),
    LanguageOption("hin-in", "Hindi", "India", "Indic Dialect"),
    LanguageOption("bho", "Bhojpuri", "Bihar / Purvanchal", "Indic Dialect"),
    LanguageOption("mag", "Magahi", "South Bihar", "Indic Dialect"),
    LanguageOption("mai", "Maithili", "Mithila", "Indic Dialect"),
    LanguageOption("awa", "Awadhi", "Awadh", "Indic Dialect"),
    LanguageOption("bgc", "Haryanvi", "Haryana", "Indic Dialect"),
    LanguageOption("raj", "Rajasthani", "Rajasthan", "Indic Dialect"),
    LanguageOption("mwr", "Marwari", "Marwar", "Indic Dialect"),
    LanguageOption("mar", "Marathi", "Standard Maharashtra", "Indic"),
    LanguageOption("mar-in", "Marathi", "Pune / Mumbai", "Indic Dialect"),
    LanguageOption("kok", "Konkani", "Goa / Coastal", "Indic"),
    LanguageOption("ben", "Bengali", "Standard / West Bengal", "Indic"),
    LanguageOption("ben-bd", "Bengali", "Bangladesh", "Indic Dialect"),
    LanguageOption("asm", "Assamese", "Assam", "Indic"),
    LanguageOption("ori", "Odia", "Odisha", "Indic"),
    LanguageOption("pan", "Punjabi", "Eastern / Gurmukhi", "Indic"),
    LanguageOption("pnb", "Punjabi", "Western / Shahmukhi", "Indic Dialect"),
    LanguageOption("guj", "Gujarati", "Gujarat", "Indic"),
    LanguageOption("tam", "Tamil", "Standard / Tamil Nadu", "Dravidian"),
    LanguageOption("tam-lk", "Tamil", "Sri Lanka / Jaffna", "Dravidian Dialect"),
    LanguageOption("tel", "Telugu", "Andhra / Telangana", "Dravidian"),
    LanguageOption("kan", "Kannada", "Karnataka", "Dravidian"),
    LanguageOption("mal", "Malayalam", "Kerala", "Dravidian"),
    LanguageOption("tcy", "Tulu", "Coastal Karnataka", "Dravidian Dialect"),
    LanguageOption("urd", "Urdu", "Standard", "Indo-Aryan"),
    LanguageOption("kas", "Kashmiri", "Kashmir", "Indic"),
    LanguageOption("snd", "Sindhi", "Sindh / Kutch", "Indic"),
    LanguageOption("nep", "Nepali", "Nepal / Darjeeling", "Indic"),
    LanguageOption("san", "Sanskrit", "Classical", "Indic"),
    LanguageOption("mni", "Manipuri", "Meitei", "Tibeto-Burman"),
    LanguageOption("brx", "Bodo", "Assam", "Tibeto-Burman"),
    LanguageOption("sat", "Santali", "Santhal", "Austroasiatic"),
    LanguageOption("doi", "Dogri", "Jammu", "Indic"),

    // English & Dialects
    LanguageOption("eng", "English", "International", "English"),
    LanguageOption("eng-in", "English", "Indian English", "English Dialect"),
    LanguageOption("eng-us", "English", "American (US)", "English Dialect"),
    LanguageOption("eng-gb", "English", "British (UK)", "English Dialect"),
    LanguageOption("eng-au", "English", "Australian", "English Dialect"),
    LanguageOption("eng-ca", "English", "Canadian", "English Dialect"),

    // East & Southeast Asian Languages & Dialects
    LanguageOption("jpn", "Japanese", "Standard Tokyo", "East Asian"),
    LanguageOption("kor", "Korean", "Standard Seoul", "East Asian"),
    LanguageOption("zho", "Chinese", "Standard Mandarin", "Sinitic"),
    LanguageOption("cmn", "Mandarin Chinese", "Putonghua / Guoyu", "Sinitic Dialect"),
    LanguageOption("yue", "Cantonese", "Hong Kong / Guangdong", "Sinitic Dialect"),
    LanguageOption("nan", "Min Nan", "Hokkien / Taiwanese", "Sinitic Dialect"),
    LanguageOption("wuu", "Wu Chinese", "Shanghainese", "Sinitic Dialect"),
    LanguageOption("tha", "Thai", "Central Thai", "Tai-Kadai"),
    LanguageOption("vie", "Vietnamese", "Standard", "Austroasiatic"),
    LanguageOption("ind", "Indonesian", "Bahasa Indonesia", "Austronesian"),
    LanguageOption("msa", "Malay", "Bahasa Melayu", "Austronesian"),
    LanguageOption("tgl", "Tagalog", "Filipino", "Austronesian"),
    LanguageOption("mya", "Burmese", "Myanmar", "Tibeto-Burman"),
    LanguageOption("khm", "Khmer", "Cambodian", "Austroasiatic"),

    // European Languages & Dialects
    LanguageOption("spa", "Spanish", "Castilian / General", "Romance"),
    LanguageOption("spa-419", "Spanish", "Latin American", "Romance Dialect"),
    LanguageOption("spa-mx", "Spanish", "Mexican", "Romance Dialect"),
    LanguageOption("fra", "French", "Standard / France", "Romance"),
    LanguageOption("fra-ca", "French", "Canadian / Quebec", "Romance Dialect"),
    LanguageOption("deu", "German", "Standard High German", "Germanic"),
    LanguageOption("gsw", "German", "Swiss German", "Germanic Dialect"),
    LanguageOption("ita", "Italian", "Standard", "Romance"),
    LanguageOption("por", "Portuguese", "European", "Romance"),
    LanguageOption("por-br", "Portuguese", "Brazilian", "Romance Dialect"),
    LanguageOption("rus", "Russian", "Standard", "Slavic"),
    LanguageOption("ukr", "Ukrainian", "Standard", "Slavic"),
    LanguageOption("pol", "Polish", "Standard", "Slavic"),
    LanguageOption("nld", "Dutch", "Netherlands", "Germanic"),
    LanguageOption("swe", "Swedish", "Standard", "Germanic"),
    LanguageOption("nob", "Norwegian", "Bokmal", "Germanic"),
    LanguageOption("nno", "Norwegian", "Nynorsk", "Germanic Dialect"),
    LanguageOption("dan", "Danish", "Standard", "Germanic"),
    LanguageOption("fin", "Finnish", "Standard", "Uralic"),
    LanguageOption("ell", "Greek", "Modern Greek", "Hellenic"),
    LanguageOption("ron", "Romanian", "Standard", "Romance"),
    LanguageOption("ces", "Czech", "Standard", "Slavic"),
    LanguageOption("hun", "Hungarian", "Standard", "Uralic"),
    LanguageOption("tur", "Turkish", "Standard", "Turkic"),

    // Middle Eastern & African Languages & Dialects
    LanguageOption("ara", "Arabic", "Modern Standard", "Semitic"),
    LanguageOption("arz", "Arabic", "Egyptian Dialect", "Semitic Dialect"),
    LanguageOption("apc", "Arabic", "Levantine Dialect", "Semitic Dialect"),
    LanguageOption("afb", "Arabic", "Gulf Dialect", "Semitic Dialect"),
    LanguageOption("fas", "Persian", "Farsi / Iranian", "Indo-Iranian"),
    LanguageOption("heb", "Hebrew", "Modern Israeli", "Semitic"),
    LanguageOption("swa", "Swahili", "East Africa", "Bantu"),
    LanguageOption("amh", "Amharic", "Ethiopia", "Semitic"),
    LanguageOption("hau", "Hausa", "West Africa", "Chadic"),
    // Additional widely-used languages & dialects
    LanguageOption("sin", "Sinhala", "Sri Lanka", "Indic"),
    LanguageOption("tgl", "Tagalog", "Filipino (alt)", "Austronesian"),
    LanguageOption("ceb", "Cebuano", "Bisaya", "Austronesian"),
    LanguageOption("jav", "Javanese", "Java", "Austronesian"),
    LanguageOption("sun", "Sundanese", "West Java", "Austronesian"),
    LanguageOption("khm", "Khmer", "Cambodian (alt)", "Austroasiatic"),
    LanguageOption("lao", "Lao", "Laos", "Tai-Kadai"),
    LanguageOption("kat", "Georgian", "Georgia", "Kartvelian"),
    LanguageOption("hye", "Armenian", "Armenia", "Indo-European"),
    LanguageOption("aze", "Azerbaijani", "Azerbaijan", "Turkic"),
    LanguageOption("uzb", "Uzbek", "Uzbekistan", "Turkic"),
    LanguageOption("kaz", "Kazakh", "Kazakhstan", "Turkic"),
    LanguageOption("kir", "Kyrgyz", "Kyrgyzstan", "Turkic"),
    LanguageOption("tgk", "Tajik", "Tajikistan", "Indo-Iranian"),
    LanguageOption("pes", "Persian", "Iranian Persian", "Indo-Iranian"),
    LanguageOption("pus", "Pashto", "Afghanistan / Pakistan", "Indo-Iranian"),
    LanguageOption("kur", "Kurdish", "Kurdish (general)", "Indo-Iranian"),
    LanguageOption("ckb", "Kurdish", "Sorani", "Indo-Iranian Dialect"),
    LanguageOption("urd", "Urdu", "Pakistan (alt)", "Indo-Aryan"),
    LanguageOption("swa", "Swahili", "Kenya / Tanzania (alt)", "Bantu"),
    LanguageOption("yor", "Yoruba", "Nigeria", "Atlantic-Congo"),
    LanguageOption("ibo", "Igbo", "Nigeria", "Atlantic-Congo"),
    LanguageOption("zul", "Zulu", "South Africa", "Bantu"),
    LanguageOption("xho", "Xhosa", "South Africa", "Bantu"),
    LanguageOption("som", "Somali", "Somalia", "Cushitic"),
    LanguageOption("fra", "French", "Belgium (alt)", "Romance Dialect"),
    LanguageOption("nld", "Dutch", "Flemish / Belgium", "Germanic Dialect"),
    LanguageOption("dan", "Danish", "Greenland (alt)", "Germanic"),
    LanguageOption("isl", "Icelandic", "Iceland", "Germanic"),
    LanguageOption("est", "Estonian", "Estonia", "Uralic"),
    LanguageOption("lav", "Latvian", "Latvia", "Baltic"),
    LanguageOption("lit", "Lithuanian", "Lithuania", "Baltic"),
    LanguageOption("slk", "Slovak", "Slovakia", "Slavic"),
    LanguageOption("slv", "Slovenian", "Slovenia", "Slavic"),
    LanguageOption("hrv", "Croatian", "Croatia", "Slavic"),
    LanguageOption("srp", "Serbian", "Serbia", "Slavic"),
    LanguageOption("bos", "Bosnian", "Bosnia", "Slavic"),
    LanguageOption("bul", "Bulgarian", "Bulgaria", "Slavic"),
    LanguageOption("mkd", "Macedonian", "North Macedonia", "Slavic"),
    LanguageOption("sqi", "Albanian", "Albania", "Indo-European"),
    LanguageOption("cat", "Catalan", "Catalonia", "Romance"),
    LanguageOption("glg", "Galician", "Galicia", "Romance"),
    LanguageOption("eus", "Basque", "Basque Country", "Isolate"),
    LanguageOption("cym", "Welsh", "Wales", "Celtic"),
    LanguageOption("gla", "Scottish Gaelic", "Scotland", "Celtic"),
    LanguageOption("gle", "Irish", "Ireland", "Celtic"),
    LanguageOption("bre", "Breton", "Brittany", "Celtic"),
    LanguageOption("mlt", "Maltese", "Malta", "Semitic"),
    LanguageOption("yid", "Yiddish", "Ashkenazi", "Germanic"),
    LanguageOption("hat", "Haitian Creole", "Haiti", "Creole"),
    LanguageOption("haw", "Hawaiian", "Hawaii", "Austronesian"),
    LanguageOption("mi", "Maori", "New Zealand", "Austronesian"),
    LanguageOption("chr", "Cherokee", "Native American", "Iroquoian"),
    LanguageOption("oji", "Ojibwe", "Native American", "Algonquian"),
    LanguageOption("que", "Quechua", "Andes", "Quechuan"),
    LanguageOption("aym", "Aymara", "Bolivia / Peru", "Aymaran"),
    LanguageOption("grn", "Guarani", "Paraguay", "Tupian"),
    LanguageOption("ibo", "Igbo", "Nigeria (alt)", "Atlantic-Congo"),
)

private fun normalizeCustomLanguageValue(raw: String): String {
    val cleaned = raw.trim()
    if (cleaned.isEmpty()) return "und"
    val codeInsideParens = Regex("\\(([^()]+)\\)").find(cleaned)?.groupValues?.getOrNull(1)?.trim()
    val candidate = if (!codeInsideParens.isNullOrBlank()) {
        codeInsideParens
    } else {
        cleaned.substringBefore(" — ").substringBefore(" - ").trim()
    }
    return candidate.ifBlank { "und" }.lowercase(Locale.US)
}

/**
 * Finds the longest substring of [needle] (the pristine/committed text)
 * that appears verbatim in [haystack] (the incoming field text).
 * Returns (startInHaystack, length) or null if nothing meaningful
 * (>= 4 chars) overlaps. This is what makes type-to-replace work at ANY
 * tap position: "HinE di..." / "EHindi..." / "...(hin)X" all still
 * contain a big chunk of the old text, which we strip out, leaving
 * only what the user actually typed.
 */
private fun longestChunkRange(haystack: String, needle: String): Pair<Int, Int>? {
    if (needle.isEmpty() || haystack.isEmpty()) return null
    // Fast path: whole pristine text present (insert-at-point case).
    val whole = haystack.indexOf(needle, ignoreCase = true)
    if (whole >= 0) return whole to needle.length
    var bestStart = -1
    var bestLen = 0
    val maxLen = minOf(haystack.length, needle.length)
    // Longest common substring via suffix scan (texts are short, < 80ch).
    for (len in maxLen downTo 4) {
        var found: Pair<Int, Int>? = null
        var hi = 0
        while (hi + len <= haystack.length) {
            val needleIdx = needle.indexOf(haystack.substring(hi, hi + len), ignoreCase = true)
            if (needleIdx >= 0) {
                found = hi to len
                break
            }
            hi++
        }
        if (found != null) {
            bestStart = found.first
            bestLen = found.second
            break
        }
    }
    return if (bestLen >= 4) bestStart to bestLen else null
}

// --- Pinned + recently-used languages (persisted per app) ---
private const val LANG_PREFS = "mkv_studio_language_prefs"
private const val KEY_PINNED = "pinned_langs"
private const val KEY_RECENT = "recent_langs"

private fun loadLangCodeList(
    context: android.content.Context,
    key: String
): List<String> = try {
    context.getSharedPreferences(LANG_PREFS, android.content.Context.MODE_PRIVATE)
        .getString(key, "")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?: emptyList()
} catch (_: Exception) {
    emptyList()
}

private fun saveLangCodeList(
    context: android.content.Context,
    key: String,
    codes: List<String>
) {
    try {
        context.getSharedPreferences(LANG_PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(key, codes.joinToString(",")).apply()
    } catch (_: Exception) {
    }
}

/** Most-commonly-used languages, shown right after Pinned/Recent. */
private val CommonLanguageCodes = listOf(
    "eng", "hin", "jpn", "kor", "zho", "spa", "fra", "deu", "ara", "por",
    "rus", "ita", "ben", "tam", "tel", "urd", "mar", "guj", "kan", "mal",
    "pan", "ori", "asm", "nep", "tha", "vie", "ind", "tur", "nld", "pol"
)

private fun browseOrderLanguages(
    pinnedCodes: List<String>,
    recentCodes: List<String>
): List<LanguageOption> {
    val byCode = ExpandedLanguagesAndDialects
        .distinctBy { it.code.lowercase(Locale.US) }
        .associateBy { it.code.lowercase(Locale.US) }
    val used = mutableSetOf<String>()
    fun take(code: String): LanguageOption? {
        val key = code.trim().lowercase(Locale.US)
        if (key.isEmpty() || key == "und" || !used.add(key)) return null
        return byCode[key]
    }
    val pinned = pinnedCodes.mapNotNull { take(it) }
    val recent = recentCodes.mapNotNull { take(it) }
    val common = CommonLanguageCodes.mapNotNull { take(it) }
    val rest = ExpandedLanguagesAndDialects
        .filterNot { it.code.equals(UndefinedLanguage.code, true) }
        .filter { used.add(it.code.lowercase(Locale.US)) }
    return listOf(UndefinedLanguage) + pinned + recent + common + rest
}

private fun displayForCode(code: String): String {
    val trimmed = code.trim()
    return ExpandedLanguagesAndDialects.firstOrNull {
        it.code.equals(trimmed, ignoreCase = true)
    }?.displayText() ?: trimmed.ifBlank { "und" }
}

private fun exactOptionForText(text: String): LanguageOption? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return ExpandedLanguagesAndDialects.firstOrNull { opt ->
        opt.code.equals(trimmed, ignoreCase = true) ||
            opt.displayText().equals(trimmed, ignoreCase = true) ||
            opt.label.equals(trimmed, ignoreCase = true)
    }
}

/** Ranked, tokenised search: every word must hit somewhere in the blob. */
private fun rankedSearch(query: String, browseAll: Boolean): List<LanguageOption> {
    val all = ExpandedLanguagesAndDialects.distinctBy { it.code.lowercase(Locale.US) }
    val withoutUnd = all.filterNot { it.code.equals(UndefinedLanguage.code, ignoreCase = true) }
    val q = query.trim().lowercase(Locale.US)
    if (browseAll || q.isEmpty()) return listOf(UndefinedLanguage) + withoutUnd
    // Tokenise on any run of non-alphanumerics so searching by label,
    // dialect, category OR code all work ("hindi", "hin", "eng-us",
    // "Indian English", "South Bihar" ...). Also strip a trailing
    // parenthesised code if the full display text was pasted in.
    val qNoParens = q.substringBefore(" (").trim()
    val tokens = qNoParens.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
        .ifEmpty { q.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() } }
    val hits = withoutUnd.filter { opt ->
        val blob = opt.searchBlob()
        tokens.all { token -> blob.contains(token) }
    }
    fun score(opt: LanguageOption): Int {
        val label = opt.label.lowercase(Locale.US)
        val code = opt.code.lowercase(Locale.US)
        val disp = opt.displayText().lowercase(Locale.US)
        var s = 0
        if (label.startsWith(qNoParens)) s += 100
        if (code == q || code == qNoParens) s += 90
        if (disp.startsWith(qNoParens)) s += 60
        if (label.contains(qNoParens)) s += 40
        if (code.startsWith(qNoParens)) s += 30
        s += tokens.count { token -> label.contains(token) } * 10
        s += tokens.count { token -> code.contains(token) } * 5
        return -s
    }
    val ranked = hits.sortedWith(compareBy<LanguageOption> { score(it) }.thenBy { it.label })
    return listOf(UndefinedLanguage) + ranked
}

@Composable
fun LanguageDropdown(
    selectedLang: String,
    modifier: Modifier = Modifier,
    trackType: String = "",
    onLanguageSelected: (String) -> Unit
) {
    var dropdownOpen by remember { mutableStateOf(false) }
    var browseAll by remember { mutableStateOf(false) }

    // Local editing state. INTENTIONALLY not keyed on selectedLang:
    // re-syncing on every keystroke (the old `remember(selectedLang)`)
    // reset the TextFieldValue and trapped the cursor at position 0.
    var query by remember { mutableStateOf(TextFieldValue(displayForCode(selectedLang))) }
    var lastExternalCode by remember { mutableStateOf(selectedLang.trim().lowercase(Locale.US)) }
    var isFocused by remember { mutableStateOf(false) }
    // ALWAYS type-to-replace (see onValueChange): `pristineText` is the
    // committed language display text. On every edit, any surviving chunk
    // of it is stripped out, so typing ALWAYS shows only what the user
    // typed -- no matter where (start/middle/end) they tapped. `searching`
    // is kept only to know whether the current text is user search text.
    var searching by remember { mutableStateOf(false) }
    var pristineText by remember { mutableStateOf(displayForCode(selectedLang)) }
    val langContext = androidx.compose.ui.platform.LocalContext.current
    var pinnedCodes by remember {
        mutableStateOf(loadLangCodeList(langContext, KEY_PINNED))
    }
    var recentCodes by remember {
        mutableStateOf(loadLangCodeList(langContext, KEY_RECENT))
    }
    fun touchRecent(code: String) {
        val c = code.trim().lowercase(Locale.US)
        if (c.isEmpty() || c == "und") return
        val updated = (listOf(c) + recentCodes.filterNot {
            it.equals(c, ignoreCase = true)
        }).take(12)
        recentCodes = updated
        saveLangCodeList(langContext, KEY_RECENT, updated)
    }
    fun togglePin(code: String) {
        val c = code.trim().lowercase(Locale.US)
        if (c.isEmpty() || c == "und") return
        val updated = if (pinnedCodes.any { it.equals(c, true) }) {
            pinnedCodes.filterNot { it.equals(c, true) }
        } else {
            listOf(c) + pinnedCodes
        }
        pinnedCodes = updated
        saveLangCodeList(langContext, KEY_PINNED, updated)
    }

    // Only adopt external changes when this field is NOT being edited
    // (e.g. probe reload, clear-all, track reorder). While focused, the
    // user's typed text always wins and the cursor never jumps.
    LaunchedEffect(selectedLang, isFocused) {
        val external = selectedLang.trim().lowercase(Locale.US)
        if (!isFocused && external != lastExternalCode) {
            lastExternalCode = external
            val disp = displayForCode(selectedLang)
            if (query.text != disp) {
                query = TextFieldValue(disp, TextRange(disp.length))
            }
            pristineText = disp
            searching = false
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val listScrollState = rememberScrollState()
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    var anchorHeightPx by remember { mutableIntStateOf(0) }
    var anchorTopPx by remember { mutableIntStateOf(0) }
    var anchorLeftPx by remember { mutableIntStateOf(0) }

    val searchResults = remember(query.text, browseAll, pinnedCodes, recentCodes) {
        if (browseAll) {
            browseOrderLanguages(pinnedCodes, recentCodes)
        } else {
            rankedSearch(query.text, browseAll)
        }
    }
    LaunchedEffect(searchResults.size, browseAll) {
        listScrollState.scrollTo(0)
    }
    val normalizedTypedCode = remember(query.text) { normalizeCustomLanguageValue(query.text) }
    val hasExactPresetMatch = remember(query.text, normalizedTypedCode) {
        val trimmed = query.text.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) {
            true
        } else {
            ExpandedLanguagesAndDialects.any { opt ->
                opt.code.equals(normalizedTypedCode, ignoreCase = true) ||
                    opt.displayText().lowercase(Locale.US) == trimmed ||
                    opt.label.lowercase(Locale.US) == trimmed
            }
        }
    }
    val typePrefix = remember(trackType) {
        trackType.trim().takeIf { it.isNotEmpty() }?.let { "$it " } ?: ""
    }
    val showCustomRow = query.text.isNotBlank() && !hasExactPresetMatch && !browseAll

    // Selects the whole field text. Called on focus-gain and on tap only
    // -- never while typing -- so the first keystroke replaces the old
    // value ("Hindi Standard (hin)" + "E" -> "E") instead of inserting
    // at the tap point ("EHindi Standard (hin)"), and the cursor never
    // jumps mid-typing.
    fun selectAllQuery() {
        if (query.text.isNotEmpty()) {
            query = query.copy(selection = TextRange(0, query.text.length))
        }
    }

    fun commit(code: String, display: String) {
        touchRecent(code)
        lastExternalCode = code.trim().lowercase(Locale.US)
        query = TextFieldValue(display, TextRange(display.length))
        // Re-arm: the NEXT edit replaces this whole text (fresh search).
        pristineText = display
        searching = false
        onLanguageSelected(code)
    }

    fun commitTypedText(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            commit("und", displayForCode("und"))
            return "und"
        }
        val exact = exactOptionForText(trimmed)
        return if (exact != null) {
            commit(exact.code, exact.displayText())
            exact.code
        } else {
            val code = normalizeCustomLanguageValue(trimmed)
            lastExternalCode = code
            onLanguageSelected(code)
            code
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = { incoming ->
                // ALWAYS TYPE-TO-REPLACE -- tap position never matters.
                //
                // Applies on EVERY edit (not just the first): whenever the
                // incoming text still contains a recognisable chunk of the
                // committed language (pristineText), that chunk is stripped
                // out, leaving ONLY what the user typed:
                //   tap start + "E"   -> "EHindi Standard (hin)" -> "E"
                //   tap middle + "X"  -> "HinXdi Standard (hin)" -> "X"
                //   tap end + "s"     -> "Hindi Standard (hin)s" -> "s"
                //   backspace on old  -> "Hindi Standard (hi"    -> ""
                // Pure taps (text unchanged, selection only) keep the text.
                // Once no pristine chunk remains, the field holds pure user
                // search text and edits pass through untouched.
                val newText = incoming.text
                // KEY FIX: once the user is searching (their text has
                // replaced pristine), edits pass through UNTOUCHED.
                // Previously the strip ran on every edit, so typing
                // letters that happened to match the start of the old
                // language ("eng" vs "English...") got eaten/stripped.
                // Replace only applies while NOT searching (armed state).
                val effective: TextFieldValue = when {
                    newText == pristineText && pristineText.isNotEmpty() -> {
                        // Selection-only change (tap/cursor move): keep text.
                        incoming
                    }
                    searching && newText != pristineText -> {
                        // Already searching: never strip user typing.
                        incoming
                    }
                    pristineText.isNotEmpty() && newText.isNotEmpty() && !searching -> {
                        // Order matters: when lengths are CLOSE, the edit
                        // happened INSIDE the old text (tap middle + type).
                        // The prefix/suffix diff then isolates exactly the
                        // typed chars ("HinXdi..." -> "X"). Chunk-stripping
                        // runs first only for pure insertions at the edges.
                        val lengthClose = kotlin.math.abs(newText.length - pristineText.length) <= 4
                        var stripped = newText
                        var rounds = 0
                        if (!lengthClose) {
                            while (rounds < 4) {
                                val chunk = longestChunkRange(stripped, pristineText) ?: break
                                val (start, len) = chunk
                                stripped = stripped.removeRange(start, start + len)
                                rounds++
                                if (stripped.isEmpty()) break
                            }
                        }
                        if (rounds > 0) {
                            searching = true
                            TextFieldValue(stripped, TextRange(stripped.length))
                        } else if (newText.length < pristineText.length + 4) {
                            // Near-pristine edit (deleted into old text, or
                            // typed inside it with autocorrect): keep only
                            // what differs from the common prefix/suffix,
                            // i.e. purely what the user typed.
                            var prefix = 0
                            val maxPrefix = minOf(newText.length, pristineText.length)
                            while (prefix < maxPrefix &&
                                newText[prefix].lowercaseChar() == pristineText[prefix].lowercaseChar()
                            ) {
                                prefix++
                            }
                            var suffix = 0
                            while (suffix < (newText.length - prefix) &&
                                suffix < (pristineText.length - prefix) &&
                                newText[newText.length - 1 - suffix].lowercaseChar() ==
                                pristineText[pristineText.length - 1 - suffix].lowercaseChar()
                            ) {
                                suffix++
                            }
                            val middle = newText.substring(prefix, newText.length - suffix)
                            // Pure deletion from old text (middle blank,
                            // incoming is a fragment of pristine): the
                            // typed search is empty -- show nothing.
                            val isPristineFragment = pristineText.contains(newText, ignoreCase = true) &&
                                newText.length < pristineText.length
                            val rest = when {
                                isPristineFragment -> ""
                                middle.isNotBlank() -> middle
                                else -> newText
                            }
                            searching = true
                            TextFieldValue(rest, TextRange(rest.length))
                        } else {
                            // No pristine chunk left: pure search text.
                            searching = true
                            incoming
                        }
                    }
                    else -> {
                        searching = newText.isNotEmpty()
                        incoming
                    }
                }
                query = effective
                browseAll = false
                dropdownOpen = true
                val exact = exactOptionForText(effective.text)
                if (exact != null) {
                    lastExternalCode = exact.code.lowercase(Locale.US)
                    onLanguageSelected(exact.code)
                }
            },
            label = { Text("${typePrefix}Language & Dialect") },
            placeholder = { Text("Search languages — e.g. Hindi, jpn, eng-us…") },
            singleLine = true,
            supportingText = {
                if (query.text.isNotBlank() && !hasExactPresetMatch) {
                    Text("Custom code \"${normalizedTypedCode}\" — tap the + row or press Next to use it.")
                }
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.text.isNotEmpty()) {
                        IconButton(onClick = {
                            query = TextFieldValue("")
                            searching = true
                            browseAll = true
                            dropdownOpen = true
                            lastExternalCode = "und"
                            onLanguageSelected("und")
                            searchFocusRequester.requestFocus()
                        }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear & Browse All")
                        }
                    }
                    IconButton(onClick = {
                        dropdownOpen = !dropdownOpen
                        if (dropdownOpen) browseAll = true
                        searchFocusRequester.requestFocus()
                    }) {
                        Icon(
                            imageVector = if (dropdownOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (dropdownOpen) "Close language list" else "Browse all languages"
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = {
                    // Move to the next field instead of trapping the cursor
                    // here. Commits typed text first.
                    commitTypedText(query.text)
                    dropdownOpen = false
                    focusManager.moveFocus(FocusDirection.Down)
                },
                onDone = {
                    commitTypedText(query.text)
                    dropdownOpen = false
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    anchorWidthPx = coords.size.width
                    anchorHeightPx = coords.size.height
                    anchorTopPx = coords.positionInWindow().y.toInt()
                    anchorLeftPx = coords.positionInWindow().x.toInt()
                }
                .focusRequester(searchFocusRequester)
                .onFocusChanged { state ->
                    val wasFocused = isFocused
                    isFocused = state.isFocused
                    if (!wasFocused && state.isFocused) {
                        // Arm hard type-to-replace for this editing session
                        // and open the full list. Select-all is only a
                        // visual hint; the value-level replace in
                        // onValueChange guarantees the behaviour even if
                        // the tap moved the cursor into the middle.
                        if (!searching) {
                            pristineText = query.text
                        }
                        selectAllQuery()
                        browseAll = true
                        dropdownOpen = true
                    }
                    if (wasFocused && !state.isFocused) {
                        dropdownOpen = false
                        searching = false
                        val exact = exactOptionForText(query.text)
                        if (exact != null) {
                            commit(exact.code, exact.displayText())
                        }
                    }
                }
        )

        if (dropdownOpen) {
            val density = LocalDensity.current
            val popupWidth = if (anchorWidthPx > 0) {
                with(density) { anchorWidthPx.toDp() }
            } else {
                320.dp
            }
            // --- Keyboard-aware placement ---------------------------------
            // The old popup always opened BELOW the field, i.e. right on
            // top of the on-screen keyboard. Now: if the IME is visible,
            // or there isn't ~260dp of free space below the field above
            // the keyboard, the dropdown opens ABOVE the field instead.
            // Popup is window-anchored via absolute x/y, so this works no
            // matter where the field sits in its scrollable tab.
            val windowHeightPx = with(density) {
                LocalConfiguration.current.screenHeightDp.dp.roundToPx()
            }
            val imeBottomPx = WindowInsets.ime.asPaddingValues().calculateBottomPadding().let {
                with(density) { it.roundToPx() }
            }
            val visibleBottomPx = windowHeightPx - imeBottomPx
            val gapPx = with(density) { 4.dp.roundToPx() }
            val desiredHeightPx = with(density) { 400.dp.roundToPx() }
            val minUsableHeightPx = with(density) { 240.dp.roundToPx() }
            val spaceBelowPx = visibleBottomPx - (anchorTopPx + anchorHeightPx) - gapPx
            val spaceAbovePx = anchorTopPx - gapPx
            val keyboardVisible = imeBottomPx > with(density) { 8.dp.roundToPx() }
            val placeAbove = when {
                anchorWidthPx == 0 -> false
                keyboardVisible -> true
                spaceBelowPx < minUsableHeightPx && spaceAbovePx > spaceBelowPx -> true
                else -> false
            }
            val popupHeightPx = if (placeAbove) {
                minOf(desiredHeightPx, spaceAbovePx.coerceAtLeast(minUsableHeightPx))
            } else {
                minOf(desiredHeightPx, spaceBelowPx.coerceAtLeast(minUsableHeightPx))
            }
            val popupMaxHeight = with(density) { popupHeightPx.toDp() }
            // Popup offsets are RELATIVE to the parent Box (which wraps the
            // field exactly): below = +(field height + gap), above =
            // -(popup height + gap). Window coords above are only used to
            // measure free space; they must not be passed as the offset.
            val popupOffsetY = if (placeAbove) {
                -(popupHeightPx + gapPx)
            } else {
                anchorHeightPx + gapPx
            }
            // The list area shrinks with the popup; header/footer stay fixed.
            val headerFooterPx = with(density) { 120.dp.roundToPx() }
            val listMaxHeight = with(density) {
                (popupHeightPx - headerFooterPx).coerceAtLeast(with(density) { 80.dp.roundToPx() }).toDp()
            }
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { dropdownOpen = false },
                properties = PopupProperties(focusable = false, dismissOnBackPress = true, dismissOnClickOutside = true)
            ) {
                Surface(
                    modifier = Modifier.width(popupWidth).heightIn(max = popupMaxHeight),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !browseAll,
                                onClick = { browseAll = false },
                                label = { Text("Matches (${(searchResults.size - 1).coerceAtLeast(0)})") }
                            )
                            FilterChip(
                                selected = browseAll,
                                onClick = { browseAll = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.List,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                },
                                label = { Text("All (${ExpandedLanguagesAndDialects.size})") }
                            )
                            Spacer(Modifier.weight(1f))
                            if (showCustomRow) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        commitTypedText(query.text)
                                        dropdownOpen = false
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 2.dp)
                                        )
                                    },
                                    label = { Text("Use \"$normalizedTypedCode\"") }
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))

                        if (showCustomRow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        commitTypedText(query.text)
                                        dropdownOpen = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Custom ${typePrefix}Type: \"${query.text.trim()}\"",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Sets code \"$normalizedTypedCode\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                        }

                        val noMatches = browseAll.not() && searchResults.all {
                            it.code.equals(UndefinedLanguage.code, ignoreCase = true)
                        }
                        if (noMatches) {
                            Text(
                                text = "No languages match \"${query.text.trim()}\".\nTap “All” to browse everything, or use the custom code above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .heightIn(max = listMaxHeight)
                                .fillMaxWidth()
                                .verticalScroll(listScrollState)
                        ) {
                            // Section headers in Browse mode
                            val browsePinnedSet = remember(pinnedCodes) {
                                pinnedCodes.map { it.lowercase(Locale.US) }.toSet()
                            }
                            val browseRecentSet = remember(recentCodes) {
                                recentCodes.map { it.lowercase(Locale.US) }.toSet()
                            }
                            var lastSection = ""
                            searchResults.forEachIndexed { _, option ->
                                val isUndefinedTop = option.code.equals(UndefinedLanguage.code, ignoreCase = true)
                                val isSelected = option.code.equals(selectedLang.trim(), ignoreCase = true)
                                val sectionLabel = if (!browseAll) {
                                    ""
                                } else when {
                                    isUndefinedTop -> "Default"
                                    option.code.lowercase(Locale.US) in browsePinnedSet -> "Pinned"
                                    option.code.lowercase(Locale.US) in browseRecentSet -> "Recent"
                                    option.code.lowercase(Locale.US) in CommonLanguageCodes -> "Common languages"
                                    else -> "All languages"
                                }
                                if (sectionLabel.isNotEmpty() && sectionLabel != lastSection) {
                                    lastSection = sectionLabel
                                    Text(
                                        text = sectionLabel.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 6.dp
                                        )
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            commit(option.code, option.displayText())
                                            browseAll = false
                                            dropdownOpen = false
                                            // commit() re-armed replace-on-next-type;
                                            // select-all is just the hint. Typing now
                                            // replaces the picked language instantly.
                                            selectAllQuery()
                                            searchFocusRequester.requestFocus()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.displayText(),
                                            fontWeight = if (isUndefinedTop || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isUndefinedTop) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        val subtitle = buildString {
                                            if (trackType.isNotBlank()) append(trackType.trim())
                                            if (option.category.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append(option.category)
                                            }
                                        }
                                        if (subtitle.isNotBlank()) {
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    // Pin toggle (persisted). Pinned/Recent
                                    // group to the top in Browse mode.
                                    if (!isUndefinedTop) {
                                        val isPinned = pinnedCodes.any {
                                            it.equals(option.code, ignoreCase = true)
                                        }
                                        IconButton(
                                            onClick = { togglePin(option.code) },
                                            modifier = Modifier.padding(0.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = if (isPinned) {
                                                    "Unpin language"
                                                } else {
                                                    "Pin language to top"
                                                },
                                                tint = if (isPinned) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (isUndefinedTop) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${searchResults.size} result(s) · type to filter · All to scroll",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { dropdownOpen = false }) {
                                Text("Done")
                            }
                        }
                    }
                }
            }
        }
    }
}

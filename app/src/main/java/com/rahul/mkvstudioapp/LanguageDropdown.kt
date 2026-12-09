package com.rahul.mkvstudioapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
    LanguageOption("hau", "Hausa", "West Africa", "Chadic")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageDropdown(
    selectedLang: String,
    modifier: Modifier = Modifier,
    trackType: String = "",
    onLanguageSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var browseAllScrollable by remember { mutableStateOf(false) }
    var query by remember(selectedLang) {
        val trimmed = selectedLang.trim()
        val matched = ExpandedLanguagesAndDialects.firstOrNull {
            it.code.equals(trimmed, ignoreCase = true)
        }
        mutableStateOf(matched?.displayText() ?: trimmed)
    }

    val searchResults = remember(query, browseAllScrollable) {
        val withoutUnd = ExpandedLanguagesAndDialects.filterNot { it.code == UndefinedLanguage.code }
        val q = query.trim().lowercase(Locale.US)
        val matchingOthers = if (browseAllScrollable || q.isEmpty()) {
            withoutUnd
        } else {
            val cleanQuery = q.substringBefore(" (").substringBefore(" —").trim()
            withoutUnd.filter { opt ->
                opt.searchBlob().contains(cleanQuery) ||
                    opt.displayText().lowercase(Locale.US).contains(q)
            }
        }
        listOf(UndefinedLanguage) + matchingOthers
    }

    val normalizedTypedCode = remember(query) {
        normalizeCustomLanguageValue(query)
    }

    val hasExactPresetMatch = remember(query, normalizedTypedCode) {
        val trimmed = query.trim().lowercase(Locale.US)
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

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { typed ->
                query = typed
                browseAllScrollable = false
                expanded = true
                val trimmed = typed.trim()
                if (trimmed.isEmpty()) {
                    onLanguageSelected("und")
                } else {
                    val exactOption = ExpandedLanguagesAndDialects.firstOrNull { opt ->
                        opt.code.equals(trimmed, ignoreCase = true) ||
                            opt.displayText().equals(trimmed, ignoreCase = true) ||
                            opt.label.equals(trimmed, ignoreCase = true)
                    }
                    if (exactOption != null) {
                        onLanguageSelected(exactOption.code)
                    } else {
                        onLanguageSelected(normalizeCustomLanguageValue(trimmed))
                    }
                }
            },
            label = { Text("${typePrefix}Language & Dialect (Search or Scroll All)") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        query = ""
                        browseAllScrollable = true
                        onLanguageSelected("und")
                        expanded = true
                    }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear & Scroll All")
                    }
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !browseAllScrollable && query.isNotBlank(),
                    onClick = { browseAllScrollable = false },
                    label = { Text("Filtered") }
                )
                FilterChip(
                    selected = browseAllScrollable || query.isBlank(),
                    onClick = { browseAllScrollable = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.List,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    },
                    label = { Text("Scroll All (${ExpandedLanguagesAndDialects.size})") }
                )
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))

            if (query.isNotBlank() && !hasExactPresetMatch) {
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    text = "Custom ${typePrefix}Type: \"${query.trim()}\"",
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
                    },
                    onClick = {
                        onLanguageSelected(normalizedTypedCode)
                        expanded = false
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
            }

            searchResults.forEachIndexed { index, option ->
                val isUndefinedTop = option.code == UndefinedLanguage.code
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = option.displayText(),
                                fontWeight = if (isUndefinedTop) FontWeight.SemiBold else FontWeight.Normal,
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
                    },
                    onClick = {
                        query = option.displayText()
                        browseAllScrollable = false
                        onLanguageSelected(option.code)
                        expanded = false
                    }
                )
                if (isUndefinedTop && index < searchResults.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }
    }
}
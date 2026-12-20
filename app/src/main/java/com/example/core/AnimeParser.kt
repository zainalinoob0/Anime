package com.example.core

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

data class SeasonHealth(
    val healthStatus: String,
    val foundCount: Int,
    val fileCount: Int,
    val expectedTotal: Int?,
    val missingEpisodes: List<Int>,
    val duplicateEpisodes: List<Int>,
    val unrecognizedFiles: List<String>,
    val excludedFiles: List<String>,
    val rangeVerified: Boolean,
    val rangeNote: String,
    val episodeStart: Int?,
    val episodeEnd: Int?
)

data class ParsedTxtLine(val title: String, val notes: String)

data class LocalVideoEntry(
    val name: String,
    val uriString: String,
    val sizeBytes: Long,
    val relativePath: String = name
)

object AnimeParser {
    val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "webm", "ts", "m4v", "mov")

    private val romanMap = mapOf(
        "I" to 1, "II" to 2, "III" to 3, "IV" to 4, "V" to 5,
        "VI" to 6, "VII" to 7, "VIII" to 8, "IX" to 9, "X" to 10
    )

    private val seasonPatterns = listOf(
        Regex("\\bS[ ._-]*(\\d{1,2})(?!\\d)(?=\\b|E)", RegexOption.IGNORE_CASE),
        Regex("season\\s*(\\d{1,2})", RegexOption.IGNORE_CASE),
        Regex("(\\d{1,2})(?:st|nd|rd|th)\\s+season", RegexOption.IGNORE_CASE),
        Regex("\\bpart\\s*(\\d{1,2})", RegexOption.IGNORE_CASE),
        Regex("\\b(II|III|IV|V|VI|VII|VIII|IX|X)\\b")
    )

    private val episodeListPatterns = listOf(
        Regex("\\b\\d{1,2}x(\\d{1,4})(?:\\s*-\\s*(?:\\d{1,2}x)?(\\d{1,4}))?", RegexOption.IGNORE_CASE),
        Regex("\\bS[ ._-]*\\d{1,2}[ ._-]*E(?:P)?[ ._-]*(\\d{1,4})(?:v\\d+)?(?:[ ._]*-[ ._]*(?:E(?:P)?)?[ ._]*(\\d{1,4})(?:v\\d+)?)?", RegexOption.IGNORE_CASE),
        Regex("\\bE(?:P(?:ISODE)?)?[ ._-]*(\\d{1,4})(?:v\\d+)?(?:[ ._]*-[ ._]*(?:E(?:P)?)?[ ._]*(\\d{1,4})(?:v\\d+)?)?", RegexOption.IGNORE_CASE),
        Regex("\\s-\\s*(\\d{1,4})(?:[ ._]*v\\d+)?(?:[ ._]*-[ ._]*(\\d{1,4})(?:v\\d+)?)?(?!\\d)", RegexOption.IGNORE_CASE),
        Regex("^\\s*(\\d{1,4})(?:v\\d+)?(?:[ ._]*-[ ._]*(\\d{1,4}))?(?:\\s|$|[.(])"),
        Regex("[ ._](\\d{1,4})(?:v\\d+)?(?=\\s*$|[ ._(])")
    )

    private val junkBracket = Regex("\\[.*?]")
    private val junkParen = Regex("\\(.*?\\)")
    private val junkResolution = Regex("\\b(?:480|720|1080|1440|2160)p\\b", RegexOption.IGNORE_CASE)
    private val junkCodec = Regex("\\b(?:HEVC|x264|x265|AAC|FLAC|BD|BluRay|WEB-?DL|WEBRip|BDRip|Dual Audio|Multi Sub|BATCH|10-?bits?|8-?bits?)\\b", RegexOption.IGNORE_CASE)
    private val samplePattern = Regex("\\b(?:sample|samples|proof|screens|screenshots)\\b", RegexOption.IGNORE_CASE)
    private val specialPattern = Regex("\\b(?:movies?|films?|ovas?|onas?|specials?|sp|extras?|bonus|shorts?)\\b", RegexOption.IGNORE_CASE)
    private val excludedFilePattern = Regex("\\b(?:movies?|films?|specials?|extras?|bonus|NCOP|NCED|OP|ED)\\b|\\bSP\\d+\\b|\\d+SP\\b", RegexOption.IGNORE_CASE)
    private val episodeRangePattern = Regex("\\bEP?(?:ISODES?)?[ ._-]*(\\d{1,4})\\s*[-–]\\s*(\\d{1,4})(?!\\d)", RegexOption.IGNORE_CASE)
    private val videoExtRegex = Regex("\\.(?:mkv|mp4|avi|webm|m4v|ts|mov)$", RegexOption.IGNORE_CASE)
    private val releasePrefix = Regex("^\\[(?:ASW|EMBER|Judas|AnimeRG|Anime Time|AnimeTime|Kayoanime|SubsPlease|Erai-raws)]\\s*", RegexOption.IGNORE_CASE)
    private val multiSpace = Regex("\\s{2,}")

    fun cleanTitle(raw: String): String {
        var text = raw.trim()
        text = junkBracket.replace(text, "")
        text = junkParen.replace(text, "")
        text = junkResolution.replace(text, "")
        text = junkCodec.replace(text, "")
        text = text.replace('_', ' ').replace('.', ' ')
        text = multiSpace.replace(text, " ").trim().trim('-', ' ')
        return text.ifEmpty { raw.trim() }
    }

    fun cleanImportName(value: String): String {
        var text = value.trim()
        text = videoExtRegex.replace(text, "")
        text = releasePrefix.replace(text, "")
        val technical = Regex("(?:480|720|1080|1440|2160)p?|HEVC|x26[45]|AAC|FLAC|10[- ]?bits?|8[- ]?bits?|Dual[- ]Audio|Multi[- ]Sub|WEBRip|WEB-DL|BDRip|Batch|pseudo", RegexOption.IGNORE_CASE)
        text = Regex("\\[([^]]+)]").replace(text) { m ->
            if (technical.containsMatchIn(m.groupValues[1])) "" else m.value
        }
        text = Regex("\\((?:Complete(?: Series)?|Batch)\\)", RegexOption.IGNORE_CASE).replace(text, "")
        text = Regex("\\b(?:Complete Series|All Seasons)\\b", RegexOption.IGNORE_CASE).replace(text, "")
        text = episodeRangePattern.replace(text, "")
        text = Regex("\\b(?:(?:480|720|1080|1440|2160)p|HEVC|x26[45]|AAC|FLAC|10[- ]?bits?|8[- ]?bits?|Dual[- ]Audio|Multi[- ]Sub|WEBRip|WEB-DL|BDRip)\\b", RegexOption.IGNORE_CASE).replace(text, "")
        text = Regex("\\s*-\\s*(?:EMBER|ASW|Judas)\\s*$", RegexOption.IGNORE_CASE).replace(text, "")
        text = Regex("\\s+-\\s+\\d{1,4}(?:v\\d+)?\\s*$").replace(text, "")
        text = multiSpace.replace(text, " ").trim(' ', '-', '–')
        return text.ifEmpty { value.trim() }
    }

    fun titleKey(value: String?): String {
        if (value.isNullOrBlank()) return ""
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase()
        val withSep = Regex("(?<=\\d)[\\W_]+(?=\\d)").replace(normalized, "|")
        return withSep.filter { it.isLetterOrDigit() || it == '|' }
    }

    fun extractSeasonNumber(text: String, default: Int = 1): Int {
        if (samplePattern.containsMatchIn(text)) return -1
        if (specialPattern.containsMatchIn(text)) return 0
        for (pattern in seasonPatterns) {
            val match = pattern.find(text) ?: continue
            val value = match.groupValues[1]
            romanMap[value]?.let { return it }
            value.toIntOrNull()?.let { return it }
        }
        return default
    }

    fun extractEpisodeNumbers(filename: String): List<Int> {
        val baseName = filename.replace('\\', '/').substringAfterLast('/')
        val classification = baseName.split(Regex("\\s-\\s*\\d{1,4}(?:v\\d+)?\\s+-\\s"), limit = 2).first()
        if (excludedFilePattern.containsMatchIn(classification)) return emptyList()
        var name = junkBracket.replace(baseName, " ").replace('_', ' ')
        name = videoExtRegex.replace(name, "")
        for (pattern in episodeListPatterns) {
            val match = pattern.find(name) ?: continue
            val start = match.groupValues[1].toIntOrNull() ?: continue
            val end = match.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }?.toIntOrNull() ?: start
            if (start in setOf(480, 720, 1080, 2160) && Regex("${start}p\\b", RegexOption.IGNORE_CASE).containsMatchIn(name)) {
                continue
            }
            if (start in 1..end && end < 10000 && end - start < 1000) {
                return (start..end).toList()
            }
        }
        return emptyList()
    }

    fun extractEpisodeNumber(filename: String): Int? = extractEpisodeNumbers(filename).firstOrNull()

    fun extractEpisodeRange(text: String): Pair<Int, Int>? {
        val match = episodeRangePattern.find(text) ?: return null
        val start = match.groupValues[1].toIntOrNull() ?: return null
        val end = match.groupValues[2].toIntOrNull() ?: return null
        return if (start in 1..end && end < 10000) start to end else null
    }

    fun parseTxtLine(rawLine: String): ParsedTxtLine? {
        var line = rawLine.trimStart('\uFEFF').trim()
        if (line.isEmpty() || line.startsWith("#")) return null
        var notes = ""
        for (sep in listOf(" // ", " -- ", " | ")) {
            if (sep in line) {
                val parts = line.split(sep, limit = 2)
                line = parts[0].trim()
                notes = parts[1].trim()
                break
            }
        }
        var title = line
        title = Regex("^(?:[-*•]\\s+)(?:\\[[ xX]]\\s*)?").replace(title, "")
        title = Regex("^(?:\\(\\d{1,5}\\)|\\[\\d{1,5}]|\\d{1,5}[)\\]]|\\d{1,5}\\.(?=\\s|$)|\\d{1,5}\\s+[-:]|\\d{1,5}:(?=\\s))\\s*").replace(title, "")
        val wrapped = Regex("^\\d{1,5}\\s+\\((.+)\\)$").matchEntire(title)
        if (wrapped != null) title = wrapped.groupValues[1].trim()
        title = Regex("\\s+").replace(title, " ").trim()
        return if (title.isEmpty()) null else ParsedTxtLine(title, notes)
    }

    fun analyzeSeasonHealth(
        videoFiles: List<String>,
        expectedTotal: Int? = null,
        episodeStart: Int? = null,
        episodeEnd: Int? = null,
        folderName: String = "",
        relationType: String = "SEASON",
        airingStatus: String? = null
    ): SeasonHealth {
        if (relationType in setOf("MOVIE", "SPECIAL", "OVA", "EXTRAS")) {
            return SeasonHealth(
                healthStatus = "Not episode-numbered",
                foundCount = videoFiles.size,
                fileCount = videoFiles.size,
                expectedTotal = null,
                missingEpisodes = emptyList(),
                duplicateEpisodes = emptyList(),
                unrecognizedFiles = emptyList(),
                excludedFiles = emptyList(),
                rangeVerified = false,
                rangeNote = "Movies and specials are checked separately",
                episodeStart = null,
                episodeEnd = null
            )
        }
        val counts = mutableMapOf<Int, Int>()
        val unrecognized = mutableListOf<String>()
        val excluded = mutableListOf<String>()
        for (file in videoFiles) {
            val numbers = extractEpisodeNumbers(file)
            if (numbers.isNotEmpty()) {
                numbers.forEach { counts[it] = (counts[it] ?: 0) + 1 }
            } else if (excludedFilePattern.containsMatchIn(file.substringAfterLast('/'))) {
                excluded.add(file)
            } else {
                unrecognized.add(file)
            }
        }
        val found = counts.keys.sorted()
        var declared: Pair<Int, Int>? =
            if (episodeStart != null && episodeEnd != null && episodeStart > 0 && episodeEnd >= episodeStart)
                episodeStart to episodeEnd
            else extractEpisodeRange(folderName)
        var verified = declared != null
        var note = if (verified) "Folder episode range" else "Boundaries unverified; only internal gaps are checked"

        if (declared != null && found.isNotEmpty() && (found.first() < declared.first || found.last() > declared.second)) {
            declared = null
            verified = false
            note = "Folder range conflicts with files; boundaries unverified"
        }

        var start: Int?
        var end: Int?
        when {
            declared != null -> {
                start = declared.first
                end = declared.second
            }
            expectedTotal != null && expectedTotal > 0 && (found.isEmpty() || found.last() <= expectedTotal) -> {
                start = 1
                end = expectedTotal
                verified = true
                note = "Expected count from matched season metadata"
            }
            found.isNotEmpty() -> {
                start = found.first()
                end = found.last()
            }
            else -> {
                start = null
                end = null
            }
        }
        if (airingStatus == "NOT_YET_RELEASED") {
            start = null
            end = null
            note = "Unreleased; not counted as missing"
        }

        val missing = if (start != null && end != null) (start..end).filter { it !in counts } else emptyList()
        val duplicates = counts.filterValues { it > 1 }.keys.sorted()
        val status = when {
            missing.isNotEmpty() -> "Missing Episodes"
            duplicates.isNotEmpty() -> "Duplicate Episodes"
            unrecognized.isNotEmpty() -> "Needs Review"
            verified -> "Healthy"
            found.isEmpty() && videoFiles.isEmpty() -> "Not Downloaded"
            else -> "Boundaries unverified"
        }
        return SeasonHealth(
            healthStatus = status,
            foundCount = found.size,
            fileCount = videoFiles.size,
            expectedTotal = if (verified && start != null && end != null) end - start + 1 else null,
            missingEpisodes = missing,
            duplicateEpisodes = duplicates,
            unrecognizedFiles = unrecognized,
            excludedFiles = excluded,
            rangeVerified = verified,
            rangeNote = note,
            episodeStart = start,
            episodeEnd = end
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var idx = 0
        while (value >= 1024.0 && idx < units.lastIndex) {
            value /= 1024.0
            idx++
        }
        return if (idx == 0) "$bytes B" else String.format(java.util.Locale.US, "%.1f %s", value, units[idx])
    }

    fun initialsFor(title: String): String {
        val words = title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "AV"
        if (words.size == 1) return words[0].take(min(2, words[0].length)).uppercase()
        return (words[0].first().toString() + words[1].first().toString()).uppercase()
    }

    fun explicitSeasonNumber(title: String?): Int? {
        if (title.isNullOrBlank()) return null
        val normalized = title.replace('_', ' ')
        val patterns = listOf(
            Regex("\\bseason\\s*(\\d{1,3})\\b", RegexOption.IGNORE_CASE),
            Regex("\\b(\\d{1,3})(?:st|nd|rd|th)\\s+season\\b", RegexOption.IGNORE_CASE),
            Regex("\\bS[ ._-]*(\\d{1,3})(?!\\d|E\\d)", RegexOption.IGNORE_CASE)
        )
        val found = patterns.flatMap { p -> p.findAll(normalized).mapNotNull { it.groupValues[1].toIntOrNull() } }.toSet()
        return found.singleOrNull()?.takeIf { it in 1..999 }
    }

    fun safeCsvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        val guarded = if (escaped.startsWith('\t') || escaped.startsWith('\r') || escaped.startsWith('\n') ||
            escaped.trimStart().firstOrNull() in setOf('=', '+', '-', '@')
        ) "'$escaped" else escaped
        return "\"$guarded\""
    }

    fun jaccardSimilarity(a: String, b: String): Double {
        val ta = cleanImportName(a).lowercase().split(Regex("\\W+")).filter { it.isNotEmpty() }.toSet()
        val tb = cleanImportName(b).lowercase().split(Regex("\\W+")).filter { it.isNotEmpty() }.toSet()
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        val inter = ta.intersect(tb).size.toDouble()
        val union = max(1, ta.union(tb).size).toDouble()
        return inter / union
    }
}

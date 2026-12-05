package ir.wordpath.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val faLocale = Locale("fa", "IR")
private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun normalizeEnglishWord(raw: String): String {
    var value = raw.trim().lowercase(Locale.US)
    value = value.replace('\u2019', '\'').replace('\u2018', '\'')
    value = value.replace(Regex("^[\"'“”«»\\[\\](){}.,;:!?]+"), "")
    value = value.replace(Regex("[\"'“”«»\\[\\](){}.,;:!?]+$"), "")
    value = value.replace(Regex("\\s+"), " ")
    return value
}

fun englishWordCandidates(raw: String): List<String> {
    val base = normalizeEnglishWord(raw)
    if (base.isEmpty()) return emptyList()
    val candidates = linkedSetOf(base)
    if (base.endsWith("'s")) candidates += base.dropLast(2)
    if (base.endsWith("ies") && base.length > 4) candidates += base.dropLast(3) + "y"
    if (base.endsWith("es") && base.length > 4) candidates += base.dropLast(2)
    if (base.endsWith("s") && base.length > 3) candidates += base.dropLast(1)
    if (base.endsWith("ed") && base.length > 4) {
        candidates += base.dropLast(2)
        candidates += base.dropLast(1)
    }
    if (base.endsWith("ing") && base.length > 5) {
        val stem = base.dropLast(3)
        candidates += stem
        candidates += stem + "e"
        // running -> runn -> run, stopping -> stopp -> stop
        if (stem.length > 2 && stem.last() == stem[stem.length - 2]) {
            candidates += stem.dropLast(1)
        }
    }
    return candidates.toList()
}

fun tokenizeEnglish(text: String): List<Token> {
    val regex = Regex("[A-Za-z][A-Za-z'’\\-]*")
    val tokens = mutableListOf<Token>()
    var last = 0
    for (match in regex.findAll(text)) {
        if (match.range.first > last) {
            tokens += Token(text.substring(last, match.range.first), false)
        }
        tokens += Token(match.value, true)
        last = match.range.last + 1
    }
    if (last < text.length) tokens += Token(text.substring(last), false)
    return tokens
}

data class Token(val text: String, val isWord: Boolean)

fun toPersianDigits(input: String): String {
    val builder = StringBuilder(input.length)
    input.forEach { char ->
        if (char in '0'..'9') builder.append(persianDigits[char - '0']) else builder.append(char)
    }
    return builder.toString()
}

fun formatPersianNumber(number: Int): String = toPersianDigits(number.toString())

fun formatPersianDate(timestamp: Long): String {
    val calendar = Calendar.getInstance(faLocale)
    calendar.timeInMillis = timestamp
    val format = SimpleDateFormat("yyyy/MM/dd", faLocale)
    format.calendar = calendar
    return toPersianDigits(format.format(Date(timestamp)))
}

fun todayKey(): String {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return format.format(Date())
}

fun dayKey(timestamp: Long): String {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return format.format(Date(timestamp))
}

fun lastNDayKeys(n: Int): List<String> {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val calendar = Calendar.getInstance()
    val result = mutableListOf<String>()
    repeat(n) {
        result += format.format(calendar.time)
        calendar.add(Calendar.DAY_OF_YEAR, -1)
    }
    return result.reversed()
}

fun startOfToday(): Long {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

fun daysBetween(from: Long, to: Long): Long =
    ((to - from) / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)

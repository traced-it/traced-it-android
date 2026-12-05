package app.traced_it.data.extensions

import java.security.MessageDigest
import java.text.NumberFormat
import java.text.ParseException

fun NumberFormat.toDoubleOrNull(value: String): Double? =
    try {
        parse(value)?.toDouble()
    } catch (_: ParseException) {
        null
    }

fun String.md5Hex(): String =
    MessageDigest.getInstance("MD5").digest(toByteArray()).toHexString()

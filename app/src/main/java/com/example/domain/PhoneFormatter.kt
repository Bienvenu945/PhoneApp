package com.example.domain

import java.text.Normalizer
import java.util.Locale

object PhoneFormatter {

  fun normalizeNumber(raw: String): String {
    if (raw.isBlank()) return ""
    val trimmed = raw.trim()
    val hasLeadingPlus = trimmed.startsWith("+")
    val digitsOnly = trimmed.filter { it.isDigit() }
    if (digitsOnly.isEmpty()) return ""
    return if (hasLeadingPlus) "+$digitsOnly" else digitsOnly
  }

  /**
   * Produces a canonical suffix/digit form for matching local vs international numbers
   * (e.g. "06 12 34 56 78" and "+33 6 12 34 56 78" share "612345678") without modifying user input.
   */
  fun comparisonKey(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return when {
      digits.length > 9 -> digits.takeLast(9)
      digits.startsWith("0") && digits.length > 5 -> digits.drop(1)
      else -> digits
    }
  }

  fun numbersMatch(a: String, b: String): Boolean {
    val na = normalizeNumber(a)
    val nb = normalizeNumber(b)
    if (na.isEmpty() || nb.isEmpty()) return false
    if (na == nb) return true
    val ka = comparisonKey(a)
    val kb = comparisonKey(b)
    return ka.length >= 6 && ka == kb
  }

  fun isEmergencyNumber(raw: String): Boolean {
    val digits = raw.filter { it.isDigit() }
    return digits in setOf("112", "15", "17", "18", "114", "115", "119", "911", "999", "000")
  }

  fun isPotentiallyIncomplete(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    if (isEmergencyNumber(trimmed)) return false
    // Short carrier / USSD codes starting with * or #
    if (trimmed.startsWith("*") || trimmed.startsWith("#")) return false
    val digits = trimmed.filter { it.isDigit() }
    return digits.length in 1..5
  }

  fun formatDisplay(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return ""
    // Format standard French 10-digit numbers cleanly if unambiguous, else return raw grouped gently
    val digits = clean.filter { it.isDigit() }
    if (!clean.contains("+") && !clean.contains("*") && !clean.contains("#") && digits.length == 10 && digits.startsWith("0")) {
      return digits.chunked(2).joinToString(" ")
    }
    return clean
  }

  fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "00:00"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
      String.format(Locale.US, "%02d:%02d", minutes, secs)
    }
  }

  fun stripAccents(input: String): String {
    val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
    return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
  }
}

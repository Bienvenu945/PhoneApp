package com.example.domain

import com.example.data.model.ContactSummary

data class T9SearchMatch(
  val contact: ContactSummary,
  val matchedNumber: String,
  val score: Int,
  val matchedNameIndices: Set<Int> = emptySet(),
)

object T9Matcher {

  fun charToT9Digit(ch: Char): Char? {
    val base = PhoneFormatter.stripAccents(ch.toString()).lowercase().firstOrNull() ?: return null
    return when (base) {
      in '0'..'9' -> base
      'a', 'b', 'c' -> '2'
      'd', 'e', 'f' -> '3'
      'g', 'h', 'i' -> '4'
      'j', 'k', 'l' -> '5'
      'm', 'n', 'o' -> '6'
      'p', 'q', 'r', 's' -> '7'
      't', 'u', 'v' -> '8'
      'w', 'x', 'y', 'z' -> '9'
      else -> null
    }
  }

  fun nameToT9Digits(name: String): String =
    buildString {
      for (ch in name) {
        val digit = charToT9Digit(ch)
        if (digit != null) append(digit)
      }
    }

  fun search(
    query: String,
    contacts: List<ContactSummary>,
    t9Enabled: Boolean,
  ): List<T9SearchMatch> {
    val cleanDigits = query.filter { it.isDigit() }
    if (cleanDigits.isEmpty()) return emptyList()
    val queryKey = PhoneFormatter.comparisonKey(cleanDigits)

    val matches = mutableListOf<T9SearchMatch>()
    for (contact in contacts) {
      var bestScore = 0
      var bestNumber = contact.primaryPhone?.number.orEmpty()
      var bestNameIndices = emptySet<Int>()

      // 1. Numeric phone matching
      for (phone in contact.phones) {
        val normDigits = phone.normalizedNumber.filter { it.isDigit() }
        val phoneKey = PhoneFormatter.comparisonKey(normDigits)
        val numericScore =
          when {
            normDigits == cleanDigits -> 1000
            normDigits.startsWith(cleanDigits) -> 850
            queryKey.length >= 4 && phoneKey.startsWith(queryKey) -> 760
            normDigits.contains(cleanDigits) -> 650
            else -> 0
          }
        if (numericScore > bestScore) {
          bestScore = numericScore
          bestNumber = phone.number
        }
      }

      // 2. T9 name matching (if enabled)
      if (t9Enabled) {
        val t9Match = matchNameT9(contact.displayName, cleanDigits)
        if (t9Match != null && t9Match.first > bestScore) {
          bestScore = t9Match.first
          bestNameIndices = t9Match.second
          bestNumber = contact.primaryPhone?.number.orEmpty()
        }
      }

      if (bestScore > 0) {
        val favoriteBonus = if (contact.isStarred) 40 else 0
        matches +=
          T9SearchMatch(
            contact = contact,
            matchedNumber = bestNumber,
            score = bestScore + favoriteBonus,
            matchedNameIndices = bestNameIndices,
          )
      }
    }
    return matches.sortedWith(
      compareByDescending<T9SearchMatch> { it.score }
        .thenBy { it.contact.displayName.lowercase() },
    )
  }

  private fun matchNameT9(displayName: String, digitsQuery: String): Pair<Int, Set<Int>>? {
    if (displayName.isBlank() || digitsQuery.isBlank()) return null

    // Map each character index in displayName to its T9 digit if alphanumeric
    val mappedIndices = mutableListOf<Pair<Int, Char>>()
    displayName.forEachIndexed { idx, ch ->
      val d = charToT9Digit(ch)
      if (d != null) mappedIndices += idx to d
    }
    if (mappedIndices.isEmpty()) return null

    val fullT9 = mappedIndices.map { it.second }.joinToString("")
    val contiguousIdx = fullT9.indexOf(digitsQuery)
    if (contiguousIdx >= 0) {
      val matchedIndices =
        mappedIndices.subList(contiguousIdx, contiguousIdx + digitsQuery.length).map { it.first }.toSet()
      val isWordStart =
        contiguousIdx == 0 || !displayName[mappedIndices[contiguousIdx].first - 1].isLetterOrDigit()
      val score = if (contiguousIdx == 0) 900 else if (isWordStart) 780 else 620
      return score to matchedIndices
    }

    // Initials match across words (e.g. "JD" -> "53" for "Jean Dupont")
    val wordStarts = mutableListOf<Pair<Int, Char>>()
    displayName.forEachIndexed { idx, ch ->
      val d = charToT9Digit(ch)
      if (d != null && (idx == 0 || !displayName[idx - 1].isLetterOrDigit())) {
        wordStarts += idx to d
      }
    }
    val initialsT9 = wordStarts.map { it.second }.joinToString("")
    val initialsIdx = initialsT9.indexOf(digitsQuery)
    if (initialsIdx >= 0) {
      val matched = wordStarts.subList(initialsIdx, initialsIdx + digitsQuery.length).map { it.first }.toSet()
      return 740 to matched
    }

    return null
  }
}

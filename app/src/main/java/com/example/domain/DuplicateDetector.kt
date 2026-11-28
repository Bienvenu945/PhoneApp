package com.example.domain

import com.example.data.model.ContactDetail
import com.example.data.model.DuplicateCluster
import com.example.data.model.DuplicateConfidence
import kotlin.math.max
import kotlin.math.min

object DuplicateDetector {

  fun detectDuplicates(contacts: List<ContactDetail>): List<DuplicateCluster> {
    if (contacts.size < 2) return emptyList()

    val clusters = mutableListOf<DuplicateCluster>()
    val groupedIds = mutableSetOf<Long>()

    // 1. Exact / normalized phone number duplicates
    val byPhoneKey = mutableMapOf<String, MutableList<ContactDetail>>()
    for (contact in contacts) {
      val keys =
        contact.phones
          .mapNotNull { phone ->
            val key = PhoneFormatter.comparisonKey(phone.number)
            key.takeIf { it.length >= 6 }
          }
          .distinct()
      for (key in keys) {
        byPhoneKey.getOrPut(key) { mutableListOf() }.add(contact)
      }
    }

    for ((key, group) in byPhoneKey) {
      val distinct = group.distinctBy { it.id }
      if (distinct.size >= 2) {
        val ids = distinct.map { it.id }
        if (ids.none { it in groupedIds }) {
          groupedIds.addAll(ids)
          clusters +=
            DuplicateCluster(
              id = "num_$key",
              confidence = DuplicateConfidence.EXACT_NUMBER,
              reason = distinct.first().phones.firstOrNull()?.number ?: key,
              contacts = distinct,
            )
        }
      }
    }

    // 2. Probable name duplicates among remaining contacts
    val remaining = contacts.filter { it.id !in groupedIds && it.displayName.isNotBlank() }
    val visited = mutableSetOf<Long>()
    for (i in remaining.indices) {
      val a = remaining[i]
      if (a.id in visited) continue
      val normA = normalizeNameForMatch(a.displayName)
      if (normA.length < 3) continue

      val matches = mutableListOf(a)
      for (j in (i + 1) until remaining.size) {
        val b = remaining[j]
        if (b.id in visited) continue
        val normB = normalizeNameForMatch(b.displayName)
        if (normB.length < 3) continue
        if (normA == normB || jaroWinkler(normA, normB) >= 0.91) {
          matches += b
          visited.add(b.id)
        }
      }
      if (matches.size >= 2) {
        visited.add(a.id)
        clusters +=
          DuplicateCluster(
            id = "name_${a.id}",
            confidence = DuplicateConfidence.PROBABLE_NAME,
            reason = a.displayName,
            contacts = matches,
          )
      }
    }

    return clusters
  }

  private fun normalizeNameForMatch(name: String): String =
    PhoneFormatter.stripAccents(name)
      .lowercase()
      .replace(Regex("[^a-z0-9 ]"), " ")
      .trim()
      .split(Regex("\\s+"))
      .sorted()
      .joinToString(" ")

  internal fun jaroWinkler(s1: String, s2: String): Double {
    if (s1 == s2) return 1.0
    val len1 = s1.length
    val len2 = s2.length
    if (len1 == 0 || len2 == 0) return 0.0

    val matchDistance = max(len1, len2) / 2 - 1
    val s1Matches = BooleanArray(len1)
    val s2Matches = BooleanArray(len2)
    var matches = 0
    for (i in 0 until len1) {
      val start = max(0, i - matchDistance)
      val end = min(i + matchDistance + 1, len2)
      for (j in start until end) {
        if (s2Matches[j] || s1[i] != s2[j]) continue
        s1Matches[i] = true
        s2Matches[j] = true
        matches++
        break
      }
    }
    if (matches == 0) return 0.0

    var t = 0
    var k = 0
    for (i in 0 until len1) {
      if (!s1Matches[i]) continue
      while (!s2Matches[k]) k++
      if (s1[i] != s2[k]) t++
      k++
    }
    val m = matches.toDouble()
    val jaro = (m / len1 + m / len2 + (m - t / 2.0) / m) / 3.0
    var prefix = 0
    for (i in 0 until min(4, min(len1, len2))) {
      if (s1[i] == s2[i]) prefix++ else break
    }
    return jaro + prefix * 0.1 * (1.0 - jaro)
  }
}

package com.example

import com.example.data.local.CallReminderEntity
import com.example.data.local.ContactNoteEntity
import com.example.data.local.FavoriteOrderEntity
import com.example.data.local.LocalSpamEntity
import com.example.data.model.ContactDetail
import com.example.data.model.ContactPhone
import com.example.data.model.ContactSummary
import com.example.data.model.DuplicateConfidence
import com.example.domain.BackupCodec
import com.example.domain.DuplicateDetector
import com.example.domain.ObsidianBackupBundle
import com.example.domain.PhoneFormatter
import com.example.domain.T9Matcher
import com.example.domain.VcfCodec
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.ObsidianSettings
import com.example.ui.theme.SurfaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianDomainUnitTest {

  @Test
  fun `phone normalization and matching handles local and international formats`() {
    assertTrue(PhoneFormatter.numbersMatch("06 12 34 56 78", "+33 6 12 34 56 78"))
    assertFalse(PhoneFormatter.numbersMatch("06 12 34 56 78", "06 99 88 77 66"))
    assertTrue(PhoneFormatter.isEmergencyNumber("112"))
    assertFalse(PhoneFormatter.isPotentiallyIncomplete("112"))
    assertTrue(PhoneFormatter.isPotentiallyIncomplete("061"))
    assertEquals("02:05", PhoneFormatter.formatDuration(125L))
  }

  @Test
  fun `t9 matcher matches accented French names and numbers`() {
    val contacts =
      listOf(
        ContactSummary(
          id = 1L,
          lookupKey = "k1",
          displayName = "Élodie Bernard",
          photoUri = null,
          phones = listOf(ContactPhone(number = "06 11 22 33 44", normalizedNumber = "0611223344")),
          isStarred = true,
        ),
        ContactSummary(
          id = 2L,
          lookupKey = "k2",
          displayName = "Marc Lefèvre",
          photoUri = null,
          phones = listOf(ContactPhone(number = "07 99 88 77 66", normalizedNumber = "0799887766")),
          isStarred = false,
        ),
      )

    // "356343" = ELODIE
    val t9Results = T9Matcher.search("356343", contacts, t9Enabled = true)
    assertEquals(1, t9Results.size)
    assertEquals(1L, t9Results.first().contact.id)

    // T9 disabled falls back to numeric only
    assertTrue(T9Matcher.search("356343", contacts, t9Enabled = false).isEmpty())
    assertEquals(1, T9Matcher.search("0799", contacts, t9Enabled = false).size)
  }

  @Test
  fun `duplicate detector identifies exact number and probable name duplicates`() {
    val c1 =
      ContactDetail(
        id = 10L,
        lookupKey = "a",
        firstName = "Jean",
        lastName = "Dupont",
        displayName = "Jean Dupont",
        photoUri = null,
        phones = listOf(ContactPhone(number = "06 12 34 56 78", normalizedNumber = "0612345678")),
        emails = emptyList(),
        organization = "",
        jobTitle = "",
        address = "",
        isStarred = false,
      )
    val c2 =
      c1.copy(
        id = 11L,
        lookupKey = "b",
        phones = listOf(ContactPhone(number = "+33 6 12 34 56 78", normalizedNumber = "+33612345678")),
      )
    val c3 = c1.copy(id = 12L, lookupKey = "c", displayName = "Claire Moreau", firstName = "Claire", lastName = "Moreau", phones = emptyList())
    val c4 = c3.copy(id = 13L, lookupKey = "d", displayName = "Claire Moreaux")

    val clusters = DuplicateDetector.detectDuplicates(listOf(c1, c2, c3, c4))
    assertEquals(2, clusters.size)
    assertTrue(clusters.any { it.confidence == DuplicateConfidence.EXACT_NUMBER })
    assertTrue(clusters.any { it.confidence == DuplicateConfidence.PROBABLE_NAME })
  }

  @Test
  fun `vcf codec roundtrips contact fields without private notes`() {
    val contact =
      ContactDetail(
        id = 1L,
        lookupKey = "k",
        firstName = "Alice",
        lastName = "Durand",
        displayName = "Alice Durand",
        photoUri = null,
        phones = listOf(ContactPhone(number = "+33612345678", normalizedNumber = "+33612345678", typeLabel = "Mobile")),
        emails = listOf("alice@example.org"),
        organization = "Obsidian Lab",
        jobTitle = "Design",
        address = "10 Rue de la Paix, Paris",
        isStarred = true,
      )
    val vcf = VcfCodec.encodeContact(contact)
    assertFalse(vcf.contains("NOTE:"))
    val parsed = VcfCodec.parse(vcf)
    assertEquals(1, parsed.size)
    assertEquals("Alice Durand", parsed.first().fullName)
    assertEquals("+33612345678", parsed.first().phones.first().number)
    assertEquals("alice@example.org", parsed.first().emails.first())
    assertEquals("Obsidian Lab", parsed.first().organization)
  }
}

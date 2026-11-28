package com.example.domain

import com.example.data.model.ContactDetail
import com.example.data.model.ContactPhone
import com.example.data.model.VCardContact

/**
 * Pure Kotlin RFC-2426 / 3.0 vCard serializer & parser.
 * Explicitly excludes local private notes stored in Room so private notes never leak in VCF exports.
 */
object VcfCodec {

  fun encodeContact(
    contact: ContactDetail,
    includePhones: Boolean = true,
    includeEmails: Boolean = true,
    includeOrganization: Boolean = true,
    includeAddress: Boolean = true,
  ): String {
    val lines = mutableListOf<String>()
    lines += "BEGIN:VCARD"
    lines += "VERSION:3.0"
    val fullName =
      contact.displayName.ifBlank {
        listOf(contact.firstName, contact.lastName).filter { it.isNotBlank() }.joinToString(" ")
      }
    lines += "N:${escapeVCard(contact.lastName)};${escapeVCard(contact.firstName)};;;"
    lines += "FN:${escapeVCard(fullName)}"

    if (includePhones) {
      for (phone in contact.phones) {
        val typeStr =
          when {
            phone.typeLabel.contains("Work", true) || phone.typeLabel.contains("Travail", true) -> "WORK"
            phone.typeLabel.contains("Home", true) || phone.typeLabel.contains("Domicile", true) -> "HOME"
            else -> "CELL"
          }
        lines += "TEL;TYPE=$typeStr:${phone.number}"
      }
    }

    if (includeEmails) {
      for (email in contact.emails) {
        if (email.isNotBlank()) lines += "EMAIL;TYPE=INTERNET:${email.trim()}"
      }
    }

    if (includeOrganization && contact.organization.isNotBlank()) {
      lines += "ORG:${escapeVCard(contact.organization)}"
    }
    if (includeOrganization && contact.jobTitle.isNotBlank()) {
      lines += "TITLE:${escapeVCard(contact.jobTitle)}"
    }
    if (includeAddress && contact.address.isNotBlank()) {
      lines += "ADR;TYPE=HOME:;;${escapeVCard(contact.address)};;;;"
    }
    lines += "END:VCARD"
    return lines.joinToString("\r\n")
  }

  fun encodeList(contacts: List<ContactDetail>): String =
    contacts.joinToString("\r\n") { encodeContact(it) }

  fun parse(rawVcf: String): List<VCardContact> {
    if (rawVcf.isBlank()) return emptyList()
    // Unfold folded vCard lines per RFC 2426
    val unfolded =
      rawVcf
        .replace("\r\n ", "")
        .replace("\r\n\t", "")
        .replace("\n ", "")
        .replace("\n\t", "")

    val cards = mutableListOf<VCardContact>()
    var inCard = false
    var fullName = ""
    var firstName = ""
    var lastName = ""
    val phones = mutableListOf<ContactPhone>()
    val emails = mutableListOf<String>()
    var organization = ""
    var jobTitle = ""
    var address = ""

    for (rawLine in unfolded.lines()) {
      val line = rawLine.trim()
      if (line.equals("BEGIN:VCARD", ignoreCase = true)) {
        inCard = true
        fullName = ""
        firstName = ""
        lastName = ""
        phones.clear()
        emails.clear()
        organization = ""
        jobTitle = ""
        address = ""
        continue
      }
      if (line.equals("END:VCARD", ignoreCase = true)) {
        if (inCard) {
          val resolvedName =
            fullName.ifBlank {
              listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
            }
          if (resolvedName.isNotBlank() || phones.isNotEmpty() || emails.isNotEmpty()) {
            cards +=
              VCardContact(
                fullName = resolvedName,
                firstName = firstName,
                lastName = lastName,
                phones = phones.toList(),
                emails = emails.toList(),
                organization = organization,
                jobTitle = jobTitle,
                address = address,
              )
          }
        }
        inCard = false
        continue
      }
      if (!inCard || !line.contains(":")) continue

      val colonIdx = line.indexOf(":")
      val propPart = line.substring(0, colonIdx).uppercase()
      val valuePart = unescapeVCard(line.substring(colonIdx + 1).trim())
      val propName = propPart.substringBefore(";")

      when (propName) {
        "FN" -> fullName = valuePart
        "N" -> {
          val parts = valuePart.split(";")
          lastName = parts.getOrNull(0)?.trim().orEmpty()
          firstName = parts.getOrNull(1)?.trim().orEmpty()
        }
        "TEL" -> {
          if (valuePart.isNotBlank()) {
            val label =
              when {
                propPart.contains("WORK") -> "Travail"
                propPart.contains("HOME") -> "Domicile"
                else -> "Mobile"
              }
            phones +=
              ContactPhone(
                number = valuePart,
                normalizedNumber = PhoneFormatter.normalizeNumber(valuePart),
                typeLabel = label,
                isPrimary = phones.isEmpty(),
              )
          }
        }
        "EMAIL" -> if (valuePart.isNotBlank()) emails += valuePart
        "ORG" -> organization = valuePart.replace(";", " ").trim()
        "TITLE" -> jobTitle = valuePart
        "ADR" -> address = valuePart.split(";").filter { it.isNotBlank() }.joinToString(", ")
      }
    }
    return cards
  }

  private fun escapeVCard(text: String): String =
    text
      .replace("\\", "\\\\")
      .replace("\n", "\\n")
      .replace(";", "\\;")
      .replace(",", "\\,")

  private fun unescapeVCard(text: String): String =
    text
      .replace("\\n", "\n")
      .replace("\\;", ";")
      .replace("\\,", ",")
      .replace("\\\\", "\\")
}

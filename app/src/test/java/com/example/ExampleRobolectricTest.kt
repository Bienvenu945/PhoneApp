package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CallReminderEntity
import com.example.data.local.ContactNoteEntity
import com.example.data.local.LocalDataRepository
import com.example.data.local.ObsidianDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `app name matches Obsidian Phone`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Obsidian Phone", context.getString(R.string.app_name))
  }

  @Test
  fun `room database persists private notes reminders and spam locally`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, ObsidianDatabase::class.java).allowMainThreadQueries().build()
    val repo = LocalDataRepository(db)

    repo.saveNote("lookup_1", "Client VIP - préfère appel matin")
    val note = repo.observeNote("lookup_1").first()
    assertEquals("Client VIP - préfère appel matin", note?.noteText)

    val remId = repo.createReminder("Claire Martin", "+33612345678", "lookup_1", "Devis", 9_999_999L)
    assertTrue(remId > 0L)
    repo.setReminderCompleted(remId, true)
    val storedRem = repo.getReminderById(remId)
    assertEquals(true, storedRem?.completed)

    repo.addSpamEntry("01 23 45 67 89", "Démarchage")
    val spamList = repo.spamEntries.first()
    assertEquals(1, spamList.size)

    db.close()
  }

  @Test
  fun `dialer keypad enters digits and backspace removes them`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var currentNumber = ""
    composeTestRule.setContent {
      com.example.ui.theme.ObsidianTheme {
        var numState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
        com.example.ui.screens.DialerScreen(
          dialNumber = numState.value,
          t9Matches = emptyList(),
          simAccounts = emptyList(),
          selectedSimIndex = 0,
          settings = com.example.ui.theme.ObsidianSettings(),
          onAppendDigit = { d ->
            numState.value += d
            currentNumber = numState.value
          },
          onSetNumber = { numState.value = it },
          onBackspace = {
            numState.value = numState.value.dropLast(1)
            currentNumber = numState.value
          },
          onClearAll = { numState.value = "" },
          onCycleSim = {},
          onCall = {},
          onOpenContact = {},
          onAddContactWithNumber = {},
          onNotify = {},
          onPermissionsChanged = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dial_key_0").performClick()
    composeTestRule.onNodeWithTag("dial_key_6").performClick()
    composeTestRule.onNodeWithTag("dial_key_1").performClick()
    composeTestRule.waitForIdle()
    assertEquals("061", currentNumber)

    composeTestRule.onNodeWithTag("dialer_backspace_btn").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals("06", currentNumber)
  }

  @Test
  fun `backup codec roundtrips versioned bundle`() {
    val bundle =
      com.example.domain.ObsidianBackupBundle(
        schemaVersion = com.example.domain.BackupCodec.CURRENT_VERSION,
        exportedAtMillis = 123456789L,
        notes = listOf(ContactNoteEntity("k1", "Private note", 100L)),
        reminders = listOf(CallReminderEntity(0L, "Bob", "0600000000", "k1", "Rappel", 5000L, false, 100L)),
        favoriteOrders = listOf(com.example.data.local.FavoriteOrderEntity(1L, 0)),
        spamEntries = listOf(com.example.data.local.LocalSpamEntity("0102030405", "01 02 03 04 05", "Spam", 100L)),
        settings =
          com.example.ui.theme.ObsidianSettings(
            surfaceMode = com.example.ui.theme.SurfaceMode.AMOLED,
            accentPalette = com.example.ui.theme.AccentPalette.ICE_BLUE,
          ),
      )
    val json = com.example.domain.BackupCodec.encode(bundle)
    val decoded = com.example.domain.BackupCodec.decode(json).getOrThrow()
    assertEquals(1, decoded.notes.size)
    assertEquals("Private note", decoded.notes.first().noteText)
    assertEquals(1, decoded.reminders.size)
    assertEquals(1, decoded.spamEntries.size)
    assertEquals(com.example.ui.theme.SurfaceMode.AMOLED, decoded.settings.surfaceMode)
  }

  @Test
  fun `glacier light theme provides light surface tokens and ObsidianIcons render`() {
    var observedLight = false
    var observedBg = androidx.compose.ui.graphics.Color.Unspecified
    composeTestRule.setContent {
      com.example.ui.theme.ObsidianTheme(
        settings = com.example.ui.theme.ObsidianSettings(surfaceMode = com.example.ui.theme.SurfaceMode.LIGHT),
      ) {
        val style = com.example.ui.theme.LocalObsidianStyle.current
        observedLight = style.isLight
        observedBg = style.background
        androidx.compose.foundation.layout.Row {
          androidx.compose.material3.Icon(
            imageVector = com.example.ui.icons.ObsidianIcons.DialerFilled,
            contentDescription = "dialer",
            tint = style.accent,
          )
          androidx.compose.material3.Icon(
            imageVector = com.example.ui.icons.ObsidianIcons.CallHandset,
            contentDescription = "call",
            tint = style.incomingGreen,
          )
          androidx.compose.material3.Icon(
            imageVector = com.example.ui.icons.ObsidianIcons.ToolsOutline,
            contentDescription = "tools",
            tint = style.textPrimary,
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    assertTrue(observedLight)
    assertEquals(com.example.ui.theme.ObsidianTokens.GlacierLightBg, observedBg)
  }

  @Test
  fun `about strings contain developer email and phone contact`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("bienvenukalenga07@gmail.com", context.getString(R.string.about_developer_email))
    assertEquals("+243 83 244 12 50", context.getString(R.string.about_developer_phone))
  }
}

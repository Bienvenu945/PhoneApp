package com.example.telecom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ObsidianAppContainer
import com.example.R
import com.example.domain.PhoneFormatter
import com.example.reminders.ReminderScheduler
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.theme.ObsidianSettings
import com.example.ui.theme.ObsidianTheme
import com.example.ui.theme.SurfaceMode
import kotlinx.coroutines.launch

class InCallActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val container = ObsidianAppContainer.get(this)
    setContent {
      val settings by container.settingsRepository.settingsFlow.collectAsStateWithLifecycle(ObsidianSettings())
      val callState by CallController.uiState.collectAsStateWithLifecycle()

      LaunchedEffect(settings.surfaceMode) {
        val barStyle =
          if (settings.surfaceMode == SurfaceMode.LIGHT) {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      LaunchedEffect(callState.hasCall) {
        if (!callState.hasCall) {
          finish()
        }
      }

      ObsidianTheme(settings = settings) {
        InCallScreen(
          state = callState,
          hapticsEnabled = settings.hapticsEnabled,
          onAnswer = { CallController.answer() },
          onHangup = { CallController.rejectOrDisconnect() },
          onToggleMute = { CallController.toggleMute() },
          onToggleSpeaker = { CallController.toggleSpeaker() },
          onToggleHold = { CallController.toggleHold() },
          onSwap = { CallController.swapCalls() },
          onDtmf = { CallController.playDtmf(it) },
          onSaveNote = { key, text -> container.localRepository.saveNote(key, text) },
          onCreateReminder = { name, number, note ->
            val due = System.currentTimeMillis() + 3_600_000L
            val id =
              container.localRepository.createReminder(
                contactName = name,
                phoneNumber = number,
                contactLookupKey = "",
                note = note,
                dueAtMillis = due,
              )
            ReminderScheduler.schedule(this@InCallActivity, id, name, number, note, due)
          },
        )
      }
    }
  }
}

@Composable
private fun InCallScreen(
  state: ActiveCallUiState,
  hapticsEnabled: Boolean,
  onAnswer: () -> Unit,
  onHangup: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleSpeaker: () -> Unit,
  onToggleHold: () -> Unit,
  onSwap: () -> Unit,
  onDtmf: (Char) -> Unit,
  onSaveNote: suspend (String, String) -> Unit,
  onCreateReminder: suspend (String, String, String) -> Unit,
) {
  val style = LocalObsidianStyle.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  var showKeypad by remember { mutableStateOf(false) }
  var showNoteDialog by remember { mutableStateOf(false) }
  var showReminderDialog by remember { mutableStateOf(false) }
  var noteInput by remember { mutableStateOf("") }
  var reminderNote by remember { mutableStateOf("") }

  fun buzz() {
    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
  }

  val statusText =
    when (state.status) {
      ObsidianCallStatus.RINGING -> stringResource(R.string.incall_ringing)
      ObsidianCallStatus.DIALING -> stringResource(R.string.incall_dialing)
      ObsidianCallStatus.CONNECTING -> stringResource(R.string.incall_connecting)
      ObsidianCallStatus.ACTIVE -> stringResource(R.string.incall_active)
      ObsidianCallStatus.HOLDING -> stringResource(R.string.incall_holding)
      ObsidianCallStatus.DISCONNECTED -> stringResource(R.string.incall_ended)
      ObsidianCallStatus.IDLE -> ""
    }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(style.background, style.accent.copy(alpha = 0.08f), style.background),
          ),
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 24.dp, vertical = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top caller identity block
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!state.simLabel.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = style.glassSurface,
            border = BorderStroke(1.dp, style.glassEdge),
          ) {
            Text(
              text = state.simLabel,
              style = MaterialTheme.typography.labelSmall,
              color = style.textSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        ContactAvatar(
          name = state.displayName.ifBlank { state.phoneNumber },
          photoUri = state.photoUri,
          size = 96.dp,
          highlightColor =
            if (state.status == ObsidianCallStatus.RINGING) style.incomingGreen else style.accent,
        )
        Text(
          text = state.displayName.ifBlank { state.phoneNumber },
          style = MaterialTheme.typography.headlineMedium,
          color = style.textPrimary,
          textAlign = TextAlign.Center,
        )
        if (state.displayName != state.phoneNumber && state.phoneNumber.isNotBlank()) {
          Text(
            text = PhoneFormatter.formatDisplay(state.phoneNumber),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 15.sp,
            color = style.textSecondary,
          )
        }
        Text(
          text =
            if (state.status == ObsidianCallStatus.ACTIVE || state.status == ObsidianCallStatus.HOLDING) {
              "$statusText · ${PhoneFormatter.formatDuration(state.elapsedSeconds)}"
            } else {
              statusText
            },
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 15.sp,
          color =
            if (state.status == ObsidianCallStatus.RINGING) style.incomingGreen else style.accent,
        )
      }

      // Optional DTMF Keypad
      AnimatedVisibility(visible = showKeypad && state.status != ObsidianCallStatus.RINGING) {
        LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val rows =
              listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9'),
                listOf('*', '0', '#'),
              )
            rows.forEach { row ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                row.forEach { digit ->
                  Surface(
                    modifier =
                      Modifier.size(64.dp)
                        .clip(CircleShape)
                        .clickable {
                          buzz()
                          onDtmf(digit)
                        },
                    shape = CircleShape,
                    color = style.blackSurface,
                    border = BorderStroke(1.dp, style.glassEdge),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = digit.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 22.sp,
                        color = style.textPrimary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Bottom controls
      if (state.status == ObsidianCallStatus.RINGING) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CallCircleButton(
            icon = ObsidianIcons.CallEnd,
            label = stringResource(R.string.incall_decline),
            containerColor = style.alertRed,
            contentColor = style.background,
            onClick = {
              buzz()
              onHangup()
            },
            testTag = "incall_decline_btn",
          )
          CallCircleButton(
            icon = ObsidianIcons.CallHandset,
            label = stringResource(R.string.incall_answer),
            containerColor = style.incomingGreen,
            contentColor = style.background,
            onClick = {
              buzz()
              onAnswer()
            },
            testTag = "incall_answer_btn",
          )
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                InCallControlTile(
                  icon = ObsidianIcons.MicOff,
                  label = stringResource(R.string.incall_mute),
                  active = state.isMuted,
                  enabled = true,
                  onClick = {
                    buzz()
                    onToggleMute()
                  },
                )
                InCallControlTile(
                  icon = ObsidianIcons.Speaker,
                  label = stringResource(R.string.incall_speaker),
                  active = state.isSpeakerOn,
                  enabled = true,
                  onClick = {
                    buzz()
                    onToggleSpeaker()
                  },
                )
                InCallControlTile(
                  icon = ObsidianIcons.DialerOutline,
                  label = stringResource(R.string.incall_keypad),
                  active = showKeypad,
                  enabled = true,
                  onClick = {
                    buzz()
                    showKeypad = !showKeypad
                  },
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                InCallControlTile(
                  icon =
                    if (state.status == ObsidianCallStatus.HOLDING) ObsidianIcons.Play
                    else ObsidianIcons.Pause,
                  label = stringResource(R.string.incall_hold),
                  active = state.status == ObsidianCallStatus.HOLDING,
                  enabled = state.canHold,
                  onClick = {
                    buzz()
                    onToggleHold()
                  },
                )
                InCallControlTile(
                  icon = ObsidianIcons.Edit,
                  label = stringResource(R.string.incall_note),
                  active = false,
                  enabled = state.phoneNumber.isNotBlank(),
                  onClick = { showNoteDialog = true },
                )
                InCallControlTile(
                  icon = ObsidianIcons.Bell,
                  label = stringResource(R.string.incall_reminder),
                  active = false,
                  enabled = state.phoneNumber.isNotBlank(),
                  onClick = { showReminderDialog = true },
                )
              }
              if (state.canSwap) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.Center,
                ) {
                  InCallControlTile(
                    icon = ObsidianIcons.SwapCalls,
                    label = stringResource(R.string.incall_swap),
                    active = false,
                    enabled = true,
                    onClick = onSwap,
                  )
                }
              }
            }
          }

          CallCircleButton(
            icon = ObsidianIcons.CallEnd,
            label = stringResource(R.string.incall_hangup),
            containerColor = style.alertRed,
            contentColor = style.background,
            onClick = {
              buzz()
              onHangup()
            },
            testTag = "incall_hangup_btn",
          )
        }
      }
    }
  }

  if (showNoteDialog) {
    AlertDialog(
      onDismissRequest = { showNoteDialog = false },
      title = { Text(stringResource(R.string.contact_private_note)) },
      text = {
        OutlinedTextField(
          value = noteInput,
          onValueChange = { noteInput = it },
          placeholder = { Text(stringResource(R.string.contact_private_note_hint)) },
          minLines = 3,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val key = PhoneFormatter.normalizeNumber(state.phoneNumber).ifBlank { state.phoneNumber }
            scope.launch { onSaveNote(key, noteInput) }
            showNoteDialog = false
          },
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showNoteDialog = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  if (showReminderDialog) {
    AlertDialog(
      onDismissRequest = { showReminderDialog = false },
      title = { Text(stringResource(R.string.contact_add_reminder)) },
      text = {
        OutlinedTextField(
          value = reminderNote,
          onValueChange = { reminderNote = it },
          label = { Text(stringResource(R.string.incall_note)) },
          placeholder = { Text("Rappeler dans 1 heure") },
        )
      },
      confirmButton = {
        Button(
          onClick = {
            scope.launch {
              onCreateReminder(state.displayName, state.phoneNumber, reminderNote)
            }
            showReminderDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = style.accent),
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showReminderDialog = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }
}

@Composable
private fun InCallControlTile(
  icon: ImageVector,
  label: String,
  active: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val bg =
    when {
      !enabled -> style.blackSurface.copy(alpha = 0.4f)
      active -> style.accent.copy(alpha = 0.25f)
      else -> style.blackSurface
    }
  val contentTint =
    when {
      !enabled -> style.textSecondary.copy(alpha = 0.4f)
      active -> style.accent
      else -> style.textPrimary
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.width(84.dp),
  ) {
    Surface(
      modifier =
        Modifier.size(56.dp)
          .clip(CircleShape)
          .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
      shape = CircleShape,
      color = bg,
      border = BorderStroke(1.dp, if (active) style.accent else style.glassEdge),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(imageVector = icon, contentDescription = label, tint = contentTint)
      }
    }
    Text(
      text = if (enabled) label else stringResource(R.string.incall_unsupported),
      style = MaterialTheme.typography.labelSmall,
      color = if (enabled) style.textSecondary else style.textSecondary.copy(alpha = 0.45f),
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
  }
}

@Composable
private fun CallCircleButton(
  icon: ImageVector,
  label: String,
  containerColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      modifier =
        Modifier.size(72.dp)
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .clickable(onClick = onClick)
          .testTag(testTag),
      shape = CircleShape,
      color = containerColor,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = contentColor,
          modifier = Modifier.size(30.dp),
        )
      }
    }
    Text(text = label, style = MaterialTheme.typography.labelLarge, color = LocalObsidianStyle.current.textSecondary)
  }
}

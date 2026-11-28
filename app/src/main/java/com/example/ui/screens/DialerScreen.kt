package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.SimAccount
import com.example.domain.PhoneFormatter
import com.example.domain.T9SearchMatch
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.theme.ObsidianSettings

private data class DialKeySpec(
  val digit: String,
  val letters: String,
  val longPressDigit: String? = null,
)

private val DIAL_ROWS =
  listOf(
    listOf(
      DialKeySpec("1", ""),
      DialKeySpec("2", "ABC"),
      DialKeySpec("3", "DEF"),
    ),
    listOf(
      DialKeySpec("4", "GHI"),
      DialKeySpec("5", "JKL"),
      DialKeySpec("6", "MNO"),
    ),
    listOf(
      DialKeySpec("7", "PQRS"),
      DialKeySpec("8", "TUV"),
      DialKeySpec("9", "WXYZ"),
    ),
    listOf(
      DialKeySpec("*", ""),
      DialKeySpec("0", "+", longPressDigit = "+"),
      DialKeySpec("#", ""),
    ),
  )

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerScreen(
  dialNumber: String,
  t9Matches: List<T9SearchMatch>,
  simAccounts: List<SimAccount>,
  selectedSimIndex: Int,
  settings: ObsidianSettings,
  onAppendDigit: (String) -> Unit,
  onSetNumber: (String) -> Unit,
  onBackspace: () -> Unit,
  onClearAll: () -> Unit,
  onCycleSim: () -> Unit,
  onCall: (String) -> Unit,
  onOpenContact: (Long) -> Unit,
  onAddContactWithNumber: (String) -> Unit,
  onNotify: (String) -> Unit,
  onPermissionsChanged: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  var pendingConfirmNumber by remember { mutableStateOf<String?>(null) }

  val callPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      onPermissionsChanged()
      val target = dialNumber.trim()
      if (target.isNotEmpty()) {
        onCall(target)
      }
      if (!granted) {
        onNotify(context.getString(R.string.dialer_sim_system))
      }
    }

  fun buzz(long: Boolean = false) {
    if (settings.hapticsEnabled) {
      haptics.performHapticFeedback(
        if (long) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
      )
    }
  }

  fun triggerDial(number: String) {
    val clean = number.trim()
    if (clean.isEmpty()) return
    if (settings.confirmBeforeCall) {
      pendingConfirmNumber = clean
    } else {
      val hasCallPerm =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
          PackageManager.PERMISSION_GRANTED
      if (hasCallPerm || PhoneFormatter.isEmergencyNumber(clean)) {
        onCall(clean)
      } else {
        callPermLauncher.launch(Manifest.permission.CALL_PHONE)
      }
    }
  }

  val clipboardText =
    remember(dialNumber) {
      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
    }
  val hasPasteablePhone =
    clipboardText.any { it.isDigit() } && clipboardText.length in 3..24 && clipboardText != dialNumber

  val isEmergency = PhoneFormatter.isEmergencyNumber(dialNumber)
  val isIncomplete = PhoneFormatter.isPotentiallyIncomplete(dialNumber)

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 560.dp)
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top T9 / Numeric Search Results
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (dialNumber.isNotEmpty() && t9Matches.isNotEmpty()) {
          item {
            Text(
              text = stringResource(R.string.dialer_t9_matches),
              style = MaterialTheme.typography.labelSmall,
              color = style.textSecondary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
          items(t9Matches.take(15), key = { it.contact.id }) { match ->
            LiquidGlassSurface(
              modifier = Modifier.fillMaxWidth().testTag("t9_match_${match.contact.id}"),
              shape = RoundedCornerShape(18.dp),
              onClick = { onOpenContact(match.contact.id) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ContactAvatar(
                  name = match.contact.displayName,
                  photoUri = match.contact.photoUri,
                  size = 42.dp,
                  isFavorite = match.contact.isStarred,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  val annotatedName =
                    buildAnnotatedString {
                      match.contact.displayName.forEachIndexed { idx, ch ->
                        if (idx in match.matchedNameIndices) {
                          withStyle(
                            SpanStyle(
                              color = style.accent,
                              fontWeight = FontWeight.SemiBold,
                            ),
                          ) {
                            append(ch)
                          }
                        } else {
                          append(ch)
                        }
                      }
                    }
                  Text(
                    text = annotatedName,
                    style = MaterialTheme.typography.titleMedium,
                    color = style.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = PhoneFormatter.formatDisplay(match.matchedNumber),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = style.textSecondary,
                    maxLines = 1,
                  )
                }
                IconButton(
                  onClick = {
                    buzz()
                    triggerDial(match.matchedNumber)
                  },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = ObsidianIcons.CallHandset,
                    contentDescription = stringResource(R.string.action_call),
                    tint = style.incomingGreen,
                  )
                }
              }
            }
          }
        }
      }

      // Dialed Number Display & Quick Actions
      LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            if (dialNumber.isNotEmpty()) {
              IconButton(
                onClick = {
                  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  cm?.setPrimaryClip(ClipData.newPlainText("phone", dialNumber))
                  onNotify(context.getString(R.string.copied_to_clipboard))
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("dialer_copy_btn"),
              ) {
                Icon(
                  imageVector = ObsidianIcons.Copy,
                  contentDescription = stringResource(R.string.action_copy),
                  tint = style.textSecondary,
                )
              }
            } else {
              Spacer(Modifier.size(48.dp))
            }

            Text(
              text =
                if (dialNumber.isEmpty()) stringResource(R.string.dialer_placeholder)
                else PhoneFormatter.formatDisplay(dialNumber),
              fontFamily = if (dialNumber.isEmpty()) MaterialTheme.typography.titleLarge.fontFamily else JetBrainsMonoFontFamily,
              fontSize =
                if (dialNumber.isEmpty()) 18.sp
                else (30f * style.digitScale).sp,
              fontWeight = FontWeight.Medium,
              color = if (dialNumber.isEmpty()) style.textSecondary.copy(alpha = 0.6f) else style.textPrimary,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).testTag("dialer_number_display"),
            )

            if (dialNumber.isNotEmpty()) {
              Surface(
                modifier =
                  Modifier.size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                      onClick = {
                        buzz()
                        onBackspace()
                      },
                      onLongClick = {
                        buzz(long = true)
                        onClearAll()
                      },
                    )
                    .testTag("dialer_backspace_btn"),
                color = style.background.copy(alpha = 0.4f),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = ObsidianIcons.Backspace,
                    contentDescription = stringResource(R.string.dialer_backspace),
                    tint = style.textPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            } else {
              Spacer(Modifier.size(48.dp))
            }
          }

          AnimatedVisibility(visible = isEmergency || isIncomplete || dialNumber.isNotEmpty() || hasPasteablePhone) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (isEmergency) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = style.alertRed.copy(alpha = 0.18f),
                  border = BorderStroke(1.dp, style.alertRed.copy(alpha = 0.6f)),
                ) {
                  Text(
                    text = stringResource(R.string.dialer_emergency_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.alertRed,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              } else if (isIncomplete) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = ObsidianIcons.Warning,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = stringResource(R.string.dialer_incomplete_warning),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.textSecondary,
                  )
                }
              }

              if (dialNumber.isNotEmpty() && t9Matches.isEmpty()) {
                Spacer(Modifier.width(8.dp))
                TextButton(
                  onClick = { onAddContactWithNumber(dialNumber) },
                  modifier = Modifier.testTag("dialer_add_contact_btn"),
                ) {
                  Icon(
                    imageVector = ObsidianIcons.PersonAdd,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.dialer_add_contact), color = style.accent)
                }
              } else if (hasPasteablePhone) {
                TextButton(
                  onClick = {
                    val sanitized = clipboardText.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                    if (sanitized.isNotEmpty()) onSetNumber(sanitized)
                  },
                  modifier = Modifier.testTag("dialer_paste_btn"),
                ) {
                  Icon(
                    imageVector = ObsidianIcons.Paste,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "${stringResource(R.string.action_paste)} · $clipboardText",
                    color = style.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      // Keypad Grid
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DIAL_ROWS.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            row.forEach { key ->
              Surface(
                modifier =
                  Modifier.weight(1f)
                    .height(60.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .combinedClickable(
                      onClick = {
                        buzz()
                        onAppendDigit(key.digit)
                      },
                      onLongClick = {
                        if (key.longPressDigit != null) {
                          buzz(long = true)
                          onAppendDigit(key.longPressDigit)
                        }
                      },
                    )
                    .testTag("dial_key_${key.digit}"),
                shape = RoundedCornerShape(20.dp),
                color = style.glassSurface,
                border = BorderStroke(1.dp, style.glassEdge),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(
                    text = key.digit,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (24f * style.digitScale).sp,
                    fontWeight = FontWeight.Medium,
                    color = style.textPrimary,
                  )
                  if (key.letters.isNotEmpty()) {
                    Text(
                      text = key.letters,
                      style = MaterialTheme.typography.labelSmall,
                      color = style.textSecondary,
                      letterSpacing = 1.4.sp,
                    )
                  }
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      // Bottom Call & Dual-SIM Row
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (simAccounts.size >= 2) {
          val selectedSim = simAccounts.getOrNull(selectedSimIndex)
          Surface(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onCycleSim)
                .testTag("dialer_sim_selector"),
            shape = RoundedCornerShape(50),
            color = style.glassSurface,
            border = BorderStroke(1.dp, style.accent.copy(alpha = 0.6f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = ObsidianIcons.SimCard,
                contentDescription = null,
                tint = style.accent,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = selectedSim?.label ?: "SIM",
                style = MaterialTheme.typography.labelLarge,
                color = style.textPrimary,
                maxLines = 1,
              )
            }
          }
          Spacer(Modifier.width(12.dp))
        }

        Button(
          onClick = {
            buzz()
            triggerDial(dialNumber)
          },
          enabled = dialNumber.isNotBlank(),
          shape = RoundedCornerShape(28.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = style.incomingGreen,
              contentColor = style.background,
              disabledContainerColor = style.glassSurface,
              disabledContentColor = style.textSecondary.copy(alpha = 0.4f),
            ),
          modifier = Modifier.height(58.dp).widthIn(min = 160.dp).testTag("dialer_call_btn"),
        ) {
          Icon(
            imageVector = ObsidianIcons.CallHandset,
            contentDescription = stringResource(R.string.action_call),
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_call),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }

  pendingConfirmNumber?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingConfirmNumber = null },
      title = { Text(stringResource(R.string.dialer_confirm_title)) },
      text = { Text(stringResource(R.string.dialer_confirm_body, PhoneFormatter.formatDisplay(target))) },
      confirmButton = {
        Button(
          onClick = {
            pendingConfirmNumber = null
            onCall(target)
          },
          colors = ButtonDefaults.buttonColors(containerColor = style.incomingGreen, contentColor = style.background),
        ) {
          Text(stringResource(R.string.action_call))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingConfirmNumber = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

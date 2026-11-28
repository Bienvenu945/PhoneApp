package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ContactSummary
import com.example.domain.PhoneFormatter
import com.example.ui.components.ContactAvatar
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.components.PermissionGateCard
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
  hasPermission: Boolean,
  isLoading: Boolean,
  searchQuery: String,
  favorites: List<ContactSummary>,
  frequentContacts: List<ContactSummary>,
  contacts: List<ContactSummary>,
  frequentEnabled: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onMoveFavorite: (Long, Int) -> Unit,
  onOpenContact: (Long) -> Unit,
  onCallNumber: (String) -> Unit,
  onCreateContact: () -> Unit,
  onToggleFrequent: (Boolean) -> Unit,
  onPermissionsChanged: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  var reorderMode by remember { mutableStateOf(false) }
  var showFrequentInfo by remember { mutableStateOf(false) }

  val permLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      onPermissionsChanged()
    }

  val groupedByInitial =
    remember(contacts) {
      contacts.groupBy { c ->
        val first = PhoneFormatter.stripAccents(c.displayName).firstOrNull()?.uppercaseChar()
        if (first != null && first in 'A'..'Z') first.toString() else "#"
      }
    }
  val letters = remember(groupedByInitial) { groupedByInitial.keys.toList() }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(
        title = stringResource(R.string.nav_contacts),
        subtitle = if (hasPermission) "${contacts.size}" else null,
      )

      if (!hasPermission) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          PermissionGateCard(
            icon = ObsidianIcons.ContactsOutline,
            title = stringResource(R.string.contacts_permission_title),
            description = stringResource(R.string.contacts_permission_desc),
            onRequestPermission = {
              permLauncher.launch(
                arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS),
              )
            },
            onOpenSettings = onOpenSettings,
            testTag = "contacts_permission_gate",
          )
        }
        return@Column
      }

      // Search Field
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(stringResource(R.string.contacts_search_hint), color = style.textSecondary) },
        leadingIcon = { Icon(ObsidianIcons.Search, contentDescription = null, tint = style.textSecondary) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(ObsidianIcons.Close, contentDescription = stringResource(R.string.action_cancel), tint = style.textSecondary)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = style.accent,
            unfocusedBorderColor = style.glassEdge,
            focusedContainerColor = style.glassSurface,
            unfocusedContainerColor = style.glassSurface,
            focusedTextColor = style.textPrimary,
            unfocusedTextColor = style.textPrimary,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("contacts_search_input"),
      )

      Spacer(Modifier.height(10.dp))

      if (isLoading && contacts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = style.accent)
        }
      } else {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 34.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (searchQuery.isBlank() && favorites.isNotEmpty()) {
              item(key = "favorites_header") {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(ObsidianIcons.StarFilled, contentDescription = null, tint = style.accent, modifier = Modifier.size(16.dp))
                    Text(
                      text = stringResource(R.string.contacts_favorites),
                      style = MaterialTheme.typography.labelLarge,
                      color = style.textSecondary,
                    )
                  }
                  if (favorites.size > 1) {
                    TextButton(onClick = { reorderMode = !reorderMode }) {
                      Icon(ObsidianIcons.SwapHoriz, contentDescription = null, tint = style.accent, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(
                        text = if (reorderMode) stringResource(R.string.action_save) else stringResource(R.string.contacts_reorder_favorites),
                        color = style.accent,
                      )
                    }
                  }
                }
              }

              item(key = "favorites_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  itemsIndexed(favorites, key = { _, c -> "fav_${c.id}" }) { index, fav ->
                    LiquidGlassSurface(
                      modifier = Modifier.width(116.dp).testTag("favorite_card_${fav.id}"),
                      shape = RoundedCornerShape(20.dp),
                      onClick = {
                        val primary = fav.primaryPhone?.number
                        if (!reorderMode && !primary.isNullOrBlank()) onCallNumber(primary)
                        else onOpenContact(fav.id)
                      },
                    ) {
                      Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        ContactAvatar(
                          name = fav.displayName,
                          photoUri = fav.photoUri,
                          size = 48.dp,
                          isFavorite = true,
                        )
                        Text(
                          text = fav.displayName,
                          style = MaterialTheme.typography.bodyMedium,
                          color = style.textPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (reorderMode) {
                          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                              onClick = { onMoveFavorite(fav.id, -1) },
                              enabled = index > 0,
                              modifier = Modifier.size(32.dp),
                            ) {
                              Icon(ObsidianIcons.ChevronLeft, contentDescription = "Move left", tint = style.accent)
                            }
                            IconButton(
                              onClick = { onMoveFavorite(fav.id, 1) },
                              enabled = index < favorites.lastIndex,
                              modifier = Modifier.size(32.dp),
                            ) {
                              Icon(ObsidianIcons.ChevronRight, contentDescription = "Move right", tint = style.accent)
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            if (searchQuery.isBlank() && frequentEnabled && frequentContacts.isNotEmpty()) {
              item(key = "frequent_header") {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = stringResource(R.string.contacts_frequent),
                      style = MaterialTheme.typography.labelLarge,
                      color = style.textSecondary,
                    )
                    IconButton(onClick = { showFrequentInfo = !showFrequentInfo }, modifier = Modifier.size(32.dp)) {
                      Icon(ObsidianIcons.Info, contentDescription = stringResource(R.string.contacts_frequent_info), tint = style.textSecondary, modifier = Modifier.size(16.dp))
                    }
                  }
                  TextButton(onClick = { onToggleFrequent(false) }) {
                    Text(stringResource(R.string.action_close), color = style.textSecondary)
                  }
                }
                if (showFrequentInfo) {
                  Text(
                    text = stringResource(R.string.contacts_frequent_info),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.accent,
                    modifier = Modifier.padding(bottom = 4.dp),
                  )
                }
              }
              item(key = "frequent_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(frequentContacts, key = { "freq_${it.id}" }) { freq ->
                    Surface(
                      modifier =
                        Modifier.clip(RoundedCornerShape(16.dp))
                          .clickable { onOpenContact(freq.id) },
                      shape = RoundedCornerShape(16.dp),
                      color = style.glassSurface,
                      border = BorderStroke(1.dp, style.glassEdge),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        ContactAvatar(name = freq.displayName, photoUri = freq.photoUri, size = 30.dp)
                        Text(
                          text = freq.displayName,
                          style = MaterialTheme.typography.bodyMedium,
                          color = style.textPrimary,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }
            }

            if (contacts.isEmpty()) {
              item {
                EmptyGlassState(
                  icon = ObsidianIcons.ContactsOutline,
                  title = stringResource(R.string.contacts_empty),
                )
              }
            } else {
              groupedByInitial.forEach { (initial, groupContacts) ->
                item(key = "hdr_$initial") {
                  Text(
                    text = initial,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = style.accent,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
                  )
                }
                items(groupContacts, key = { it.id }) { contact ->
                  LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth().testTag("contact_row_${contact.id}"),
                    shape = RoundedCornerShape(18.dp),
                    onClick = { onOpenContact(contact.id) },
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      ContactAvatar(
                        name = contact.displayName,
                        photoUri = contact.photoUri,
                        size = 44.dp,
                        isFavorite = contact.isStarred,
                      )
                      Spacer(Modifier.width(12.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = contact.displayName,
                          style = MaterialTheme.typography.titleMedium,
                          color = style.textPrimary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        val phoneText = contact.primaryPhone?.number
                        if (!phoneText.isNullOrBlank()) {
                          Text(
                            text = PhoneFormatter.formatDisplay(phoneText),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = style.textSecondary,
                            maxLines = 1,
                          )
                        }
                      }
                      val primaryNumber = contact.primaryPhone?.number
                      if (!primaryNumber.isNullOrBlank()) {
                        IconButton(
                          onClick = { onCallNumber(primaryNumber) },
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
            }
          }

          // Alphabetical Quick-Jump Rail
          if (letters.size > 3) {
            Column(
              modifier =
                Modifier.align(Alignment.CenterEnd)
                  .fillMaxHeight()
                  .padding(end = 4.dp, top = 8.dp, bottom = 76.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              letters.take(26).forEach { letter ->
                Text(
                  text = letter,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  color = style.textSecondary,
                  modifier =
                    Modifier.clickable {
                        val headerKey = "hdr_$letter"
                        val flatIndex =
                          listState.layoutInfo.totalItemsCount // fallback
                        scope.launch {
                          // Find matching index in current composition items
                          var idx = 0
                          if (searchQuery.isBlank() && favorites.isNotEmpty()) idx += 2
                          if (searchQuery.isBlank() && frequentEnabled && frequentContacts.isNotEmpty()) idx += 2
                          for ((k, grp) in groupedByInitial) {
                            if (k == letter) break
                            idx += 1 + grp.size
                          }
                          if (idx < flatIndex) listState.animateScrollToItem(idx)
                        }
                      }
                      .padding(horizontal = 4.dp, vertical = 1.dp),
                )
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = onCreateContact,
      shape = CircleShape,
      containerColor = style.accent,
      contentColor = style.background,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("contacts_fab_add"),
    ) {
      Icon(ObsidianIcons.Add, contentDescription = stringResource(R.string.contacts_new))
    }
  }
}

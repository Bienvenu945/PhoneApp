package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.DateRangeFilter
import com.example.data.model.GroupedCallItem
import com.example.domain.PhoneFormatter
import com.example.ui.components.ContactAvatar
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.components.PermissionGateCard
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsScreen(
  hasPermission: Boolean,
  isLoading: Boolean,
  filter: CallFilter,
  dateFilter: DateRangeFilter,
  searchQuery: String,
  groupedCalls: List<GroupedCallItem>,
  onFilterChange: (CallFilter) -> Unit,
  onDateFilterChange: (DateRangeFilter) -> Unit,
  onCustomDateRangeSelected: (Long?, Long?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onCallNumber: (String) -> Unit,
  onOpenCallDetail: (CallLogEntry) -> Unit,
  onPermissionsChanged: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
  var showCustomDatePicker by remember { mutableStateOf(false) }

  val permLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      onPermissionsChanged()
    }

  val timeFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(title = stringResource(R.string.nav_recents))

      if (!hasPermission) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          PermissionGateCard(
            icon = ObsidianIcons.RecentsOutline,
            title = stringResource(R.string.recents_permission_title),
            description = stringResource(R.string.recents_permission_desc),
            onRequestPermission = {
              permLauncher.launch(
                arrayOf(
                  Manifest.permission.READ_CALL_LOG,
                  Manifest.permission.WRITE_CALL_LOG,
                  Manifest.permission.READ_PHONE_STATE,
                ),
              )
            },
            onOpenSettings = onOpenSettings,
            testTag = "recents_permission_gate",
          )
        }
        return@Column
      }

      // Search Bar
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(stringResource(R.string.recents_search_hint), color = style.textSecondary) },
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("recents_search_input"),
      )

      Spacer(Modifier.height(10.dp))

      // Direction Filters
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          LiquidGlassPill(
            selected = filter == CallFilter.ALL,
            label = stringResource(R.string.recents_filter_all),
            onClick = { onFilterChange(CallFilter.ALL) },
          )
        }
        item {
          LiquidGlassPill(
            selected = filter == CallFilter.MISSED,
            label = stringResource(R.string.recents_filter_missed),
            onClick = { onFilterChange(CallFilter.MISSED) },
          )
        }
        item {
          LiquidGlassPill(
            selected = filter == CallFilter.INCOMING,
            label = stringResource(R.string.recents_filter_incoming),
            onClick = { onFilterChange(CallFilter.INCOMING) },
          )
        }
        item {
          LiquidGlassPill(
            selected = filter == CallFilter.OUTGOING,
            label = stringResource(R.string.recents_filter_outgoing),
            onClick = { onFilterChange(CallFilter.OUTGOING) },
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      // Period Filters
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          LiquidGlassPill(
            selected = dateFilter == DateRangeFilter.ALL,
            label = stringResource(R.string.recents_period_all),
            onClick = { onDateFilterChange(DateRangeFilter.ALL) },
          )
        }
        item {
          LiquidGlassPill(
            selected = dateFilter == DateRangeFilter.TODAY,
            label = stringResource(R.string.recents_period_today),
            onClick = { onDateFilterChange(DateRangeFilter.TODAY) },
          )
        }
        item {
          LiquidGlassPill(
            selected = dateFilter == DateRangeFilter.LAST_7_DAYS,
            label = stringResource(R.string.recents_period_7d),
            onClick = { onDateFilterChange(DateRangeFilter.LAST_7_DAYS) },
          )
        }
        item {
          LiquidGlassPill(
            selected = dateFilter == DateRangeFilter.LAST_30_DAYS,
            label = stringResource(R.string.recents_period_30d),
            onClick = { onDateFilterChange(DateRangeFilter.LAST_30_DAYS) },
          )
        }
        item {
          LiquidGlassPill(
            selected = dateFilter == DateRangeFilter.CUSTOM,
            label = stringResource(R.string.recents_period_custom),
            onClick = { showCustomDatePicker = true },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      if (isLoading && groupedCalls.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = style.accent)
        }
      } else if (groupedCalls.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyGlassState(
            icon = ObsidianIcons.RecentsOutline,
            title = stringResource(R.string.recents_empty),
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(groupedCalls, key = { it.groupKey }) { group ->
            val primary = group.primaryEntry
            val isExpanded = expandedGroups[group.groupKey] == true
            val isMissed =
              primary.direction == CallDirection.MISSED || primary.direction == CallDirection.REJECTED

            LiquidGlassSurface(
              modifier = Modifier.fillMaxWidth().testTag("recent_group_${primary.id}"),
              shape = RoundedCornerShape(20.dp),
              onClick = { onOpenCallDetail(primary) },
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  ContactAvatar(
                    name = primary.contactName ?: primary.number,
                    photoUri = primary.photoUri,
                    size = 44.dp,
                    highlightColor = if (isMissed) style.alertRed else null,
                  )
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(
                        text =
                          primary.contactName
                            ?: PhoneFormatter.formatDisplay(primary.number).ifBlank { stringResource(R.string.unknown_number) },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isMissed) style.alertRed else style.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (group.count > 1) {
                        Text(
                          text = "(${group.count})",
                          fontFamily = JetBrainsMonoFontFamily,
                          fontSize = 13.sp,
                          color = style.accent,
                        )
                      }
                    }
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      DirectionIcon(primary.direction)
                      Text(
                        text = timeFormatter.format(Date(primary.timestampMillis)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textSecondary,
                      )
                      if (!primary.simLabel.isNullOrBlank()) {
                        Text(
                          text = "· ${primary.simLabel}",
                          style = MaterialTheme.typography.labelSmall,
                          color = style.accent,
                        )
                      }
                    }
                  }

                  if (group.count > 1) {
                    IconButton(
                      onClick = { expandedGroups[group.groupKey] = !isExpanded },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        imageVector = if (isExpanded) ObsidianIcons.ExpandLess else ObsidianIcons.ExpandMore,
                        contentDescription = "Développer le groupe",
                        tint = style.textSecondary,
                      )
                    }
                  }

                  if (primary.number.isNotBlank()) {
                    IconButton(
                      onClick = { onCallNumber(primary.number) },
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

                AnimatedVisibility(visible = isExpanded && group.count > 1) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 56.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    group.entries.forEach { child ->
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .clickable { onOpenCallDetail(child) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          DirectionIcon(child.direction)
                          Text(
                            text = timeFormatter.format(Date(child.timestampMillis)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textPrimary,
                          )
                        }
                        Text(
                          text = PhoneFormatter.formatDuration(child.durationSeconds),
                          fontFamily = JetBrainsMonoFontFamily,
                          fontSize = 12.sp,
                          color = style.textSecondary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCustomDatePicker) {
    val pickerState = rememberDateRangePickerState()
    DatePickerDialog(
      onDismissRequest = { showCustomDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            onCustomDateRangeSelected(
              pickerState.selectedStartDateMillis,
              pickerState.selectedEndDateMillis?.let { it + 86_399_999L },
            )
            showCustomDatePicker = false
          },
        ) {
          Text(stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showCustomDatePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    ) {
      DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
    }
  }
}

@Composable
fun DirectionIcon(direction: CallDirection, modifier: Modifier = Modifier) {
  val style = LocalObsidianStyle.current
  val (icon, tint) =
    when (direction) {
      CallDirection.INCOMING -> ObsidianIcons.CallIncoming to style.incomingGreen
      CallDirection.OUTGOING -> ObsidianIcons.CallOutgoing to style.accent
      CallDirection.MISSED -> ObsidianIcons.CallMissed to style.alertRed
      CallDirection.REJECTED -> ObsidianIcons.CallMissed to style.alertRed
      CallDirection.BLOCKED -> ObsidianIcons.Block to style.textSecondary
    }
  Icon(imageVector = icon, contentDescription = direction.name, tint = tint, modifier = modifier.size(15.dp))
}

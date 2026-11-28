package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.ContactDraft
import com.example.data.model.ContactPhone
import com.example.domain.PhoneFormatter
import com.example.ui.icons.ObsidianIcons
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CallDetailScreen
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.ContactEditorDialog
import com.example.ui.screens.ContactManagementScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.DialerScreen
import com.example.ui.screens.QuickReminderDialog
import com.example.ui.screens.RecentsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.theme.ObsidianSettings
import com.example.ui.theme.ObsidianTheme
import com.example.ui.theme.StartTab
import com.example.ui.theme.SurfaceMode
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ToolsViewModel

object ObsidianRoutes {
  const val DIALER = "dialer"
  const val CONTACTS = "contacts"
  const val RECENTS = "recents"
  const val TOOLS = "tools"
  const val CONTACT_DETAIL = "contact_detail/{contactId}"
  const val CALL_DETAIL = "call_detail/{entryId}"
  const val CONTACT_MANAGEMENT = "contact_management?qrContactId={qrContactId}"
  const val REMINDERS = "reminders"
  const val SETTINGS = "settings"
  const val ABOUT = "about"

  fun contactDetail(contactId: Long) = "contact_detail/$contactId"
  fun callDetail(entryId: Long) = "call_detail/$entryId"
  fun contactManagement(qrContactId: Long? = null) =
    if (qrContactId != null) "contact_management?qrContactId=$qrContactId"
    else "contact_management"
}

private data class NavTabItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val NAV_TABS =
  listOf(
    NavTabItem(ObsidianRoutes.DIALER, R.string.nav_dialer, ObsidianIcons.DialerFilled, ObsidianIcons.DialerOutline, "tab_dialer"),
    NavTabItem(ObsidianRoutes.CONTACTS, R.string.nav_contacts, ObsidianIcons.ContactsFilled, ObsidianIcons.ContactsOutline, "tab_contacts"),
    NavTabItem(ObsidianRoutes.RECENTS, R.string.nav_recents, ObsidianIcons.RecentsFilled, ObsidianIcons.RecentsOutline, "tab_recents"),
    NavTabItem(ObsidianRoutes.TOOLS, R.string.nav_tools, ObsidianIcons.ToolsFilled, ObsidianIcons.ToolsOutline, "tab_tools"),
  )

class MainActivity : ComponentActivity() {
  private var pendingIntentNumber by mutableStateOf<String?>(null)
  private var pendingOpenReminders by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    handleIncomingIntent(intent)
    setContent {
      val mainViewModel: MainViewModel = viewModel()
      val toolsViewModel: ToolsViewModel = viewModel()
      val settings by mainViewModel.settings.collectAsStateWithLifecycle()

      LaunchedEffect(settings.surfaceMode) {
        val barStyle =
          if (settings.surfaceMode == SurfaceMode.LIGHT) {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      LaunchedEffect(pendingIntentNumber) {
        pendingIntentNumber?.let { num ->
          mainViewModel.setDialNumber(num)
          pendingIntentNumber = null
        }
      }

      ObsidianTheme(settings = settings) {
        ObsidianAppShell(
          mainViewModel = mainViewModel,
          toolsViewModel = toolsViewModel,
          settings = settings,
          openRemindersOnStart = pendingOpenReminders,
          onConsumedOpenReminders = { pendingOpenReminders = false },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent == null) return
    if (intent.getStringExtra("open_tab") == "reminders") {
      pendingOpenReminders = true
    }
    val data = intent.data
    if (data != null && data.scheme == "tel") {
      pendingIntentNumber = data.schemeSpecificPart.orEmpty()
    }
  }
}

@Composable
private fun ObsidianAppShell(
  mainViewModel: MainViewModel,
  toolsViewModel: ToolsViewModel,
  settings: ObsidianSettings,
  openRemindersOnStart: Boolean,
  onConsumedOpenReminders: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val snackbarHostState = remember { SnackbarHostState() }
  val snackbarMessage by mainViewModel.snackbarMessage.collectAsStateWithLifecycle()

  val dialNumber by mainViewModel.dialNumber.collectAsStateWithLifecycle()
  val t9Matches by mainViewModel.t9Matches.collectAsStateWithLifecycle()
  val simAccounts by mainViewModel.simAccounts.collectAsStateWithLifecycle()
  val selectedSimIndex by mainViewModel.selectedSimIndex.collectAsStateWithLifecycle()

  val hasContactsPerm by mainViewModel.hasContactsPermission.collectAsStateWithLifecycle()
  val contactsLoading by mainViewModel.contactsLoading.collectAsStateWithLifecycle()
  val contactQuery by mainViewModel.contactSearchQuery.collectAsStateWithLifecycle()
  val favorites by mainViewModel.orderedFavorites.collectAsStateWithLifecycle()
  val frequentContacts by mainViewModel.frequentContacts.collectAsStateWithLifecycle()
  val filteredContacts by mainViewModel.filteredContacts.collectAsStateWithLifecycle()

  val hasCallLogPerm by mainViewModel.hasCallLogPermission.collectAsStateWithLifecycle()
  val callLogsLoading by mainViewModel.callLogsLoading.collectAsStateWithLifecycle()
  val recentsFilter by mainViewModel.recentsFilter.collectAsStateWithLifecycle()
  val recentsDateFilter by mainViewModel.recentsDateFilter.collectAsStateWithLifecycle()
  val recentsQuery by mainViewModel.recentsSearchQuery.collectAsStateWithLifecycle()
  val groupedRecents by mainViewModel.groupedRecents.collectAsStateWithLifecycle()

  val postCallSummary by mainViewModel.postCallSummary.collectAsStateWithLifecycle()

  var editorInitialDraft by remember { mutableStateOf<ContactDraft?>(null) }
  var postCallReminderNumber by remember { mutableStateOf<Pair<String, String>?>(null) }

  val initialRoute =
    remember(settings.startTab) {
      when (settings.startTab) {
        StartTab.DIALER -> ObsidianRoutes.DIALER
        StartTab.CONTACTS -> ObsidianRoutes.CONTACTS
        StartTab.RECENTS -> ObsidianRoutes.RECENTS
      }
    }

  LaunchedEffect(openRemindersOnStart) {
    if (openRemindersOnStart) {
      navController.navigate(ObsidianRoutes.REMINDERS)
      onConsumedOpenReminders()
    }
  }

  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      mainViewModel.clearMessage()
    }
  }

  val isTopLevelTab =
    currentRoute in setOf(
      ObsidianRoutes.DIALER,
      ObsidianRoutes.CONTACTS,
      ObsidianRoutes.RECENTS,
      ObsidianRoutes.TOOLS,
    )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 680.dp

    Scaffold(
      containerColor = style.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (isTopLevelTab && !useRail) {
          ObsidianBottomBar(
            currentRoute = currentRoute,
            onSelectTab = { route -> navigateToTopTab(navController, route) },
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isTopLevelTab && useRail) {
          ObsidianNavRail(
            currentRoute = currentRoute,
            onSelectTab = { route -> navigateToTopTab(navController, route) },
          )
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          NavHost(
            navController = navController,
            startDestination = initialRoute,
            enterTransition = {
              if (style.reducedMotion) EnterTransition.None else fadeIn(tween(180))
            },
            exitTransition = {
              if (style.reducedMotion) ExitTransition.None else fadeOut(tween(180))
            },
          ) {
            composable(ObsidianRoutes.DIALER) {
              DialerScreen(
                dialNumber = dialNumber,
                t9Matches = t9Matches,
                simAccounts = simAccounts,
                selectedSimIndex = selectedSimIndex,
                settings = settings,
                onAppendDigit = mainViewModel::appendDigit,
                onSetNumber = mainViewModel::setDialNumber,
                onBackspace = mainViewModel::backspaceDigit,
                onClearAll = mainViewModel::clearDialNumber,
                onCycleSim = mainViewModel::cycleSimAccount,
                onCall = mainViewModel::placeCall,
                onOpenContact = { id -> navController.navigate(ObsidianRoutes.contactDetail(id)) },
                onAddContactWithNumber = { number ->
                  editorInitialDraft =
                    ContactDraft(
                      phones =
                        listOf(
                          ContactPhone(
                            number = number,
                            normalizedNumber = PhoneFormatter.normalizeNumber(number),
                            isPrimary = true,
                          ),
                        ),
                    )
                },
                onNotify = mainViewModel::showMessage,
                onPermissionsChanged = mainViewModel::refreshAll,
              )
            }

            composable(ObsidianRoutes.CONTACTS) {
              ContactsScreen(
                hasPermission = hasContactsPerm,
                isLoading = contactsLoading,
                searchQuery = contactQuery,
                favorites = favorites,
                frequentContacts = frequentContacts,
                contacts = filteredContacts,
                frequentEnabled = settings.frequentContactsEnabled,
                onSearchQueryChange = mainViewModel::setContactSearchQuery,
                onMoveFavorite = mainViewModel::moveFavorite,
                onOpenContact = { id -> navController.navigate(ObsidianRoutes.contactDetail(id)) },
                onCallNumber = mainViewModel::placeCall,
                onCreateContact = { editorInitialDraft = ContactDraft() },
                onToggleFrequent = { enabled ->
                  mainViewModel.updateSettings { it.copy(frequentContactsEnabled = enabled) }
                },
                onPermissionsChanged = mainViewModel::refreshAll,
                onOpenSettings = mainViewModel::openAppSettings,
              )
            }

            composable(ObsidianRoutes.RECENTS) {
              RecentsScreen(
                hasPermission = hasCallLogPerm,
                isLoading = callLogsLoading,
                filter = recentsFilter,
                dateFilter = recentsDateFilter,
                searchQuery = recentsQuery,
                groupedCalls = groupedRecents,
                onFilterChange = mainViewModel::setRecentsFilter,
                onDateFilterChange = mainViewModel::setRecentsDateFilter,
                onCustomDateRangeSelected = mainViewModel::setCustomDateRange,
                onSearchQueryChange = mainViewModel::setRecentsSearchQuery,
                onCallNumber = mainViewModel::placeCall,
                onOpenCallDetail = { entry -> navController.navigate(ObsidianRoutes.callDetail(entry.id)) },
                onPermissionsChanged = mainViewModel::refreshAll,
                onOpenSettings = mainViewModel::openAppSettings,
              )
            }

            composable(ObsidianRoutes.TOOLS) {
              ToolsScreen(
                mainViewModel = mainViewModel,
                onOpenContactManagement = { navController.navigate(ObsidianRoutes.contactManagement()) },
                onOpenReminders = { navController.navigate(ObsidianRoutes.REMINDERS) },
                onOpenSettings = { navController.navigate(ObsidianRoutes.SETTINGS) },
                onOpenAbout = { navController.navigate(ObsidianRoutes.ABOUT) },
              )
            }

            composable(
              route = ObsidianRoutes.CONTACT_DETAIL,
              arguments = listOf(navArgument("contactId") { type = NavType.LongType }),
            ) { entry ->
              val contactId = entry.arguments?.getLong("contactId") ?: 0L
              ContactDetailScreen(
                contactId = contactId,
                mainViewModel = mainViewModel,
                toolsViewModel = toolsViewModel,
                onBack = { navController.popBackStack() },
                onOpenQrForContact = { id ->
                  navController.navigate(ObsidianRoutes.contactManagement(id))
                },
              )
            }

            composable(
              route = ObsidianRoutes.CALL_DETAIL,
              arguments = listOf(navArgument("entryId") { type = NavType.LongType }),
            ) { entry ->
              val entryId = entry.arguments?.getLong("entryId") ?: 0L
              CallDetailScreen(
                entryId = entryId,
                mainViewModel = mainViewModel,
                onBack = { navController.popBackStack() },
                onCreateContactWithNumber = { number ->
                  editorInitialDraft =
                    ContactDraft(
                      phones =
                        listOf(
                          ContactPhone(
                            number = number,
                            normalizedNumber = PhoneFormatter.normalizeNumber(number),
                            isPrimary = true,
                          ),
                        ),
                    )
                },
                onOpenContact = { id -> navController.navigate(ObsidianRoutes.contactDetail(id)) },
              )
            }

            composable(
              route = ObsidianRoutes.CONTACT_MANAGEMENT,
              arguments =
                listOf(
                  navArgument("qrContactId") {
                    type = NavType.LongType
                    defaultValue = -1L
                  },
                ),
            ) { entry ->
              val qrId = entry.arguments?.getLong("qrContactId")?.takeIf { it > 0L }
              ContactManagementScreen(
                mainViewModel = mainViewModel,
                toolsViewModel = toolsViewModel,
                initialQrContactId = qrId,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ObsidianRoutes.REMINDERS) {
              RemindersScreen(
                mainViewModel = mainViewModel,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ObsidianRoutes.SETTINGS) {
              SettingsScreen(
                mainViewModel = mainViewModel,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ObsidianRoutes.ABOUT) {
              AboutScreen(
                mainViewModel = mainViewModel,
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }

  editorInitialDraft?.let { draft ->
    ContactEditorDialog(
      initialDraft = draft,
      onDismiss = { editorInitialDraft = null },
      onSave = { savedDraft ->
        mainViewModel.saveContact(savedDraft) {
          editorInitialDraft = null
        }
      },
    )
  }

  if (settings.postCallSummaryEnabled) {
    postCallSummary?.let { summary ->
      AlertDialog(
        onDismissRequest = { mainViewModel.dismissPostCallSummary() },
        title = { Text(stringResource(R.string.postcall_title)) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(summary.displayName ?: PhoneFormatter.formatDisplay(summary.number))
            Text(
              text = "Durée : ${PhoneFormatter.formatDuration(summary.durationSeconds)}" +
                (summary.simLabel?.let { " · $it" }.orEmpty()),
              color = style.textSecondary,
            )
            Spacer(Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (summary.displayName == null) {
                OutlinedButton(
                  onClick = {
                    val number = summary.number
                    mainViewModel.dismissPostCallSummary()
                    editorInitialDraft =
                      ContactDraft(
                        phones =
                          listOf(
                            ContactPhone(
                              number = number,
                              normalizedNumber = PhoneFormatter.normalizeNumber(number),
                              isPrimary = true,
                            ),
                          ),
                      )
                  },
                ) {
                  Text(stringResource(R.string.call_detail_create_contact))
                }
              }
              OutlinedButton(
                onClick = {
                  val pair = (summary.displayName ?: summary.number) to summary.number
                  mainViewModel.dismissPostCallSummary()
                  postCallReminderNumber = pair
                },
              ) {
                Text(stringResource(R.string.incall_reminder))
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = { mainViewModel.dismissPostCallSummary() },
            colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
          ) {
            Text(stringResource(R.string.action_close))
          }
        },
      )
    }
  }

  postCallReminderNumber?.let { (name, number) ->
    QuickReminderDialog(
      contactName = name,
      phoneNumber = number,
      onDismiss = { postCallReminderNumber = null },
      onSave = { note, dueMillis ->
        mainViewModel.createReminder(name, number, "", note, dueMillis)
        postCallReminderNumber = null
      },
    )
  }
}

private fun navigateToTopTab(navController: NavHostController, route: String) {
  navController.navigate(route) {
    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
  }
}

@Composable
private fun ObsidianBottomBar(
  currentRoute: String?,
  onSelectTab: (String) -> Unit,
) {
  val style = LocalObsidianStyle.current
  Surface(
    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
    shape = RoundedCornerShape(26.dp),
    color = style.glassSurface,
    border = BorderStroke(1.dp, style.glassEdge),
  ) {
    NavigationBar(
      containerColor = Color.Transparent,
      windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
      NAV_TABS.forEach { tab ->
        val selected = currentRoute == tab.route
        NavigationBarItem(
          selected = selected,
          onClick = { onSelectTab(tab.route) },
          icon = {
            Icon(
              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
              contentDescription = stringResource(tab.labelRes),
            )
          },
          label = { Text(stringResource(tab.labelRes), maxLines = 1) },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = style.accent,
              selectedTextColor = style.accent,
              indicatorColor = style.accent.copy(alpha = 0.16f),
              unselectedIconColor = style.textSecondary,
              unselectedTextColor = style.textSecondary,
            ),
          modifier = Modifier.testTag(tab.testTag),
        )
      }
    }
  }
}

@Composable
private fun ObsidianNavRail(
  currentRoute: String?,
  onSelectTab: (String) -> Unit,
) {
  val style = LocalObsidianStyle.current
  NavigationRail(containerColor = style.blackSurface) {
    NAV_TABS.forEach { tab ->
      val selected = currentRoute == tab.route
      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab.route) },
        icon = {
          Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = stringResource(tab.labelRes),
          )
        },
        label = { Text(stringResource(tab.labelRes)) },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = style.accent,
            selectedTextColor = style.accent,
            indicatorColor = style.accent.copy(alpha = 0.16f),
            unselectedIconColor = style.textSecondary,
            unselectedTextColor = style.textSecondary,
          ),
        modifier = Modifier.testTag(tab.testTag),
      )
    }
  }
}

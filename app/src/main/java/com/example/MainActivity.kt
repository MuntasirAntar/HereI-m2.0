package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalPreferencesStore
import com.example.data.location.LocationProvider
import com.example.data.model.AppScreen
import com.example.data.model.PendingIntent
import com.example.data.model.UiState
import com.example.data.model.isShareActive
import com.example.data.repository.HereIamRepository
import com.example.data.repository.authStateFlow
import com.example.ui.components.BottomNavBar
import com.example.ui.components.ConsentModal
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.OfflineBanner
import com.example.ui.components.ToastBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.InviteScreen
import com.example.ui.screens.LoadingSpaceScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.HereIamTheme
import com.example.viewmodel.CircleViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appContext = applicationContext
            val localPrefs = remember(appContext) { LocalPreferencesStore(appContext) }
            val darkMode by localPrefs.darkMode.collectAsState(initial = false)

            HereIamTheme(darkTheme = darkMode) {
                HereIamApp(localPrefs = localPrefs)
            }
        }
    }
}

@Composable
private fun HereIamApp(
    localPrefs: LocalPreferencesStore
) {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = {})
        return
    }

    val user = currentUser!!
    val appContext = LocalContext.current.applicationContext

    key(user.uid) {
        val db = remember(appContext) {
            FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        }
        val viewModel: CircleViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
                initializer {
                    CircleViewModel(
                        repository = HereIamRepository(db = db, auth = Firebase.auth),
                        localPrefs = localPrefs,
                        locationProvider = LocationProvider(appContext),
                        appContext = appContext,
                        currentUserId = user.uid
                    )
                }
            }
        )
        AuthenticatedAppShell(
            viewModel = viewModel,
            userDisplayName = user.displayName.orEmpty(),
            userPhotoUrl = user.photoUrl?.toString()
        )
    }
}

@Composable
private fun AuthenticatedAppShell(
    viewModel: CircleViewModel,
    userDisplayName: String,
    userPhotoUrl: String?
) {
    val activityContext = LocalContext.current

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val contactsState by viewModel.contactsState.collectAsStateWithLifecycle()
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val detailUid by viewModel.detailUid.collectAsStateWithLifecycle()
    val selectedUid by viewModel.selectedUid.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val shareDuration by viewModel.shareDuration.collectAsStateWithLifecycle()
    val pingDuration by viewModel.pingDuration.collectAsStateWithLifecycle()
    val pendingIntent by viewModel.pendingIntent.collectAsStateWithLifecycle()
    val myPosition by viewModel.myPosition.collectAsStateWithLifecycle()
    val localPosition by viewModel.localPosition.collectAsStateWithLifecycle()
    val sheetExpanded by viewModel.sheetExpanded.collectAsStateWithLifecycle()
    val fitVersion by viewModel.fitVersion.collectAsStateWithLifecycle()
    val focusVersion by viewModel.focusVersion.collectAsStateWithLifecycle()
    val locateVersion by viewModel.locateVersion.collectAsStateWithLifecycle()
    val zoomInVersion by viewModel.zoomInVersion.collectAsStateWithLifecycle()
    val zoomOutVersion by viewModel.zoomOutVersion.collectAsStateWithLifecycle()
    val createdInvite by viewModel.createdInvite.collectAsStateWithLifecycle()
    val joinCode by viewModel.joinCode.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val formError by viewModel.formError.collectAsStateWithLifecycle()
    val deleteDialogOpen by viewModel.deleteDialogOpen.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val offlineBannerDismissed by viewModel.offlineBannerDismissed.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val arrivalAlerts by viewModel.arrivalAlerts.collectAsStateWithLifecycle()
    val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.executePendingIntentAfterPermission()
        } else {
            viewModel.dismissPendingIntent()
            viewModel.showMessage("Location permission was denied. You can enable it in your device settings.")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setArrivalAlerts(granted)
        if (!granted) {
            viewModel.showMessage("Notifications weren't enabled. Arrival alerts will stay off.")
        }
    }

    fun handleContinueConsent() {
        if (viewModel.hasLocationPermission()) {
            viewModel.executePendingIntentAfterPermission()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun handleToggleArrivalAlerts() {
        if (arrivalAlerts) {
            viewModel.setArrivalAlerts(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPost = ContextCompat.checkSelfPermission(
                activityContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPost) {
                viewModel.setArrivalAlerts(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.setArrivalAlerts(true)
        }
    }

    // Back handling for detail screen and non-map secondary screens
    BackHandler(enabled = detailUid != null || screen != AppScreen.MAP) {
        when {
            detailUid != null -> viewModel.closeContactDetail()
            screen == AppScreen.PRIVACY -> viewModel.setScreen(AppScreen.SETTINGS)
            else -> viewModel.setScreen(AppScreen.MAP)
        }
    }

    when (val profState = profileState) {
        is UiState.Loading -> {
            LoadingSpaceScreen(message = "Loading your circle…")
        }
        is UiState.Error -> {
            LoadingSpaceScreen(message = profState.message)
        }
        is UiState.Success -> {
            val profile = profState.data
            if (profile == null) {
                ProfileSetupScreen(
                    initialDisplayName = userDisplayName,
                    initialPhotoUrl = userPhotoUrl,
                    busy = busy,
                    errorMessage = formError,
                    onSave = { name, username, photo ->
                        viewModel.createProfile(name, username, photo)
                    }
                )
            } else {
                val allContacts = (contactsState as? UiState.Success)?.data.orEmpty()
                val filteredContacts = remember(allContacts, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) allContacts
                    else allContacts.filter {
                        (it.profile?.displayName ?: "").lowercase().contains(q)
                    }
                }
                val activeOutgoingCount = remember(allContacts, profile.sharingPaused, nowMillis) {
                    if (profile.sharingPaused) 0
                    else allContacts.count { isShareActive(it.sharingWithThem, nowMillis) }
                }
                val detailContact = detailUid?.let { id -> allContacts.find { it.uid == id } }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    val isMapVisible = detailContact == null && screen == AppScreen.MAP

                    MapScreen(
                        contactsState = contactsState,
                        filteredContacts = filteredContacts,
                        allContacts = allContacts,
                        myPosition = myPosition,
                        localPosition = localPosition,
                        effectiveSharingCount = activeOutgoingCount,
                        selectedUid = selectedUid,
                        searchQuery = searchQuery,
                        arrivalAlertsEnabled = arrivalAlerts,
                        sheetExpanded = sheetExpanded,
                        nowMillis = nowMillis,
                        fitVersion = fitVersion,
                        focusVersion = focusVersion,
                        locateVersion = locateVersion,
                        zoomInVersion = zoomInVersion,
                        zoomOutVersion = zoomOutVersion,
                        isVisible = isMapVisible,
                        onSearchChange = viewModel::updateSearchQuery,
                        onOpenContacts = { viewModel.setScreen(AppScreen.CONTACTS) },
                        onOpenSettings = { viewModel.setScreen(AppScreen.SETTINGS) },
                        onOpenInvite = { viewModel.setScreen(AppScreen.INVITE) },
                        onLocateMe = viewModel::requestLocateMe,
                        onFitAll = viewModel::fitAllOnMap,
                        onZoomIn = viewModel::zoomIn,
                        onZoomOut = viewModel::zoomOut,
                        onRequestSos = viewModel::requestSos,
                        onToggleSheetExpanded = viewModel::toggleSheetExpanded,
                        onSetSheetExpanded = viewModel::setSheetExpanded,
                        onSelectContactOnMap = viewModel::selectContactOnMap,
                        onOpenContactDetail = viewModel::openContactDetail,
                        onShareToggle = viewModel::requestShareToggle,
                        onNavigateScreen = viewModel::setScreen
                    )

                    if (detailContact != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            ContactDetailScreen(
                                contact = detailContact,
                                myPosition = myPosition,
                                nowMillis = nowMillis,
                                shareDuration = shareDuration,
                                pingDuration = pingDuration,
                                onDurationChange = viewModel::setShareDuration,
                                onPingDurationChange = viewModel::setPingDuration,
                                onBack = viewModel::closeContactDetail,
                                onShareToggle = { enabled -> viewModel.requestShareToggle(detailContact, enabled) },
                                onPing = { viewModel.requestPing(detailContact) },
                                onViewOnMap = { viewModel.selectContactOnMap(detailContact.uid) },
                                onRemove = { viewModel.removeOrBlockContact(detailContact, shouldBlock = false) },
                                onBlock = { viewModel.removeOrBlockContact(detailContact, shouldBlock = true) }
                            )
                        }
                    } else if (screen != AppScreen.MAP) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize()
                            ) {
                            ContentTopHeader(
                                screen = screen,
                                effectiveSharingCount = activeOutgoingCount,
                                darkMode = darkMode,
                                onBack = {
                                    if (screen == AppScreen.PRIVACY) viewModel.setScreen(AppScreen.SETTINGS)
                                    else viewModel.setScreen(AppScreen.MAP)
                                },
                                onToggleTheme = viewModel::toggleDarkMode
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                when (screen) {
                                    AppScreen.CONTACTS -> ContactsScreen(
                                        contactsState = contactsState,
                                        nowMillis = nowMillis,
                                        shareDuration = shareDuration,
                                        pingDuration = pingDuration,
                                        onDurationChange = viewModel::setShareDuration,
                                        onPingDurationChange = viewModel::setPingDuration,
                                        onInviteClick = { viewModel.setScreen(AppScreen.INVITE) },
                                        onShareToggle = viewModel::requestShareToggle,
                                        onPing = viewModel::requestPing,
                                        onOpenDetail = { viewModel.openContactDetail(it.uid) },
                                        onViewOnMap = { viewModel.selectContactOnMap(it.uid) },
                                        onRemove = { viewModel.removeOrBlockContact(it, shouldBlock = false) },
                                        onBlock = { viewModel.removeOrBlockContact(it, shouldBlock = true) }
                                    )
                                    AppScreen.INVITE -> InviteScreen(
                                        createdInvite = createdInvite,
                                        joinCode = joinCode,
                                        busy = busy,
                                        onCreateInvite = viewModel::createInvite,
                                        onJoinCodeChange = viewModel::updateJoinCode,
                                        onJoinCircle = viewModel::joinCircle
                                    )
                                    AppScreen.SETTINGS -> SettingsScreen(
                                        profile = profile,
                                        activeOutgoingCount = activeOutgoingCount,
                                        shareDuration = shareDuration,
                                        pingDuration = pingDuration,
                                        arrivalAlerts = arrivalAlerts,
                                        savedPlaces = savedPlaces,
                                        currentPosition = myPosition ?: localPosition,
                                        darkMode = darkMode,
                                        busy = busy,
                                        onUpdateDisplayName = viewModel::updateDisplayName,
                                        onTogglePauseSharing = viewModel::togglePauseSharing,
                                        onDurationChange = viewModel::setShareDuration,
                                        onPingDurationChange = viewModel::setPingDuration,
                                        onOpenPrivacy = { viewModel.setScreen(AppScreen.PRIVACY) },
                                        onToggleArrivalAlerts = ::handleToggleArrivalAlerts,
                                        onAddSavedPlace = viewModel::addSavedPlace,
                                        onRemoveSavedPlace = viewModel::removeSavedPlace,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onSignOut = { viewModel.signOut(activityContext) },
                                        onDeleteAccount = { viewModel.setDeleteDialogOpen(true) }
                                    )
                                    AppScreen.PRIVACY -> PrivacyScreen()
                                    AppScreen.MAP -> Unit
                                }
                            }

                            BottomNavBar(
                                currentScreen = screen,
                                onSelectScreen = viewModel::setScreen,
                                onCenterPinClick = { viewModel.setScreen(AppScreen.MAP) }
                            )
                            }
                        }
                    }

                    // Offline status banner at top
                    OfflineBanner(
                        visible = !isOnline && !offlineBannerDismissed,
                        onDismiss = viewModel::dismissOfflineBanner,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 64.dp)
                    )

                    // Floating toast pill above bottom navigation
                    ToastBanner(
                        message = toastMessage,
                        onDismiss = viewModel::dismissMessage,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 84.dp)
                    )

                    // Explicit consent dialog before accessing GPS / sharing / pinging / SOS
                    pendingIntent?.let { intent ->
                        ConsentModal(
                            pendingIntent = intent,
                            contacts = allContacts,
                            shareDuration = shareDuration,
                            pingDuration = pingDuration,
                            onShareDurationChange = viewModel::setShareDuration,
                            onPingDurationChange = viewModel::setPingDuration,
                            busy = busy,
                            onDismiss = viewModel::dismissPendingIntent,
                            onContinue = ::handleContinueConsent
                        )
                    }

                    if (deleteDialogOpen) {
                        DeleteAccountDialog(
                            busy = busy,
                            onDismiss = { viewModel.setDeleteDialogOpen(false) },
                            onConfirm = { viewModel.confirmDeleteAccount(activityContext) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContentTopHeader(
    screen: AppScreen,
    effectiveSharingCount: Int,
    darkMode: Boolean,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("content_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HEREI'AM",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when (screen) {
                            AppScreen.CONTACTS -> stringResource(R.string.circle_title)
                            AppScreen.INVITE -> stringResource(R.string.invite_title)
                            AppScreen.PRIVACY -> stringResource(R.string.privacy_title)
                            AppScreen.SETTINGS -> stringResource(R.string.settings_title)
                            AppScreen.MAP -> ""
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (effectiveSharingCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = com.example.ui.theme.HereIamTheme.extended.liveGreenSoft
                    ) {
                        Text(
                            text = "Sharing with $effectiveSharingCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = com.example.ui.theme.HereIamTheme.extended.liveGreenText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("header_theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (darkMode) "Switch to light mode" else "Switch to dark mode",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

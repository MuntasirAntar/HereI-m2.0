package com.example.viewmodel

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyError
import com.example.data.local.LocalPreferencesStore
import com.example.data.location.LocationProvider
import com.example.data.model.AppScreen
import com.example.data.model.CircleContact
import com.example.data.model.LiveLocation
import com.example.data.model.PendingIntent
import com.example.data.model.PingDuration
import com.example.data.model.SavedPlace
import com.example.data.model.ShareDuration
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.distanceMeters
import com.example.data.model.isShareActive
import com.example.data.repository.HereIamRepository
import com.example.data.repository.reauthenticateWithGoogle
import com.example.data.repository.signOutWithCleanup
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class CircleViewModel(
    private val repository: HereIamRepository,
    private val localPrefs: LocalPreferencesStore,
    private val locationProvider: LocationProvider,
    private val appContext: Context,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyError(fe ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val contactsState: StateFlow<UiState<List<CircleContact>>> = repository.observeCircleContacts(currentUserId)
        .map<List<CircleContact>, UiState<List<CircleContact>>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyError(fe ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val darkMode: StateFlow<Boolean> = localPrefs.darkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val arrivalAlerts: StateFlow<Boolean> = localPrefs.arrivalAlerts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val savedPlaces: StateFlow<List<SavedPlace>> = localPrefs.savedPlaces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _screen = MutableStateFlow(AppScreen.MAP)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _detailUid = MutableStateFlow<String?>(null)
    val detailUid: StateFlow<String?> = _detailUid.asStateFlow()

    private val _selectedUid = MutableStateFlow<String?>(null)
    val selectedUid: StateFlow<String?> = _selectedUid.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _shareDuration = MutableStateFlow(ShareDuration.UNTIL_OFF)
    val shareDuration: StateFlow<ShareDuration> = _shareDuration.asStateFlow()

    private val _pingDuration = MutableStateFlow(PingDuration.FIVE_MINUTES)
    val pingDuration: StateFlow<PingDuration> = _pingDuration.asStateFlow()

    private val _pendingIntent = MutableStateFlow<PendingIntent?>(null)
    val pendingIntent: StateFlow<PendingIntent?> = _pendingIntent.asStateFlow()

    private val _myPosition = MutableStateFlow<LiveLocation?>(null)
    val myPosition: StateFlow<LiveLocation?> = _myPosition.asStateFlow()

    private val _localPosition = MutableStateFlow<LiveLocation?>(null)
    val localPosition: StateFlow<LiveLocation?> = _localPosition.asStateFlow()

    private val _sheetExpanded = MutableStateFlow(false)
    val sheetExpanded: StateFlow<Boolean> = _sheetExpanded.asStateFlow()

    private val _fitVersion = MutableStateFlow(0)
    val fitVersion: StateFlow<Int> = _fitVersion.asStateFlow()

    private val _focusVersion = MutableStateFlow(0)
    val focusVersion: StateFlow<Int> = _focusVersion.asStateFlow()

    private val _locateVersion = MutableStateFlow(0)
    val locateVersion: StateFlow<Int> = _locateVersion.asStateFlow()

    private val _zoomInVersion = MutableStateFlow(0)
    val zoomInVersion: StateFlow<Int> = _zoomInVersion.asStateFlow()

    private val _zoomOutVersion = MutableStateFlow(0)
    val zoomOutVersion: StateFlow<Int> = _zoomOutVersion.asStateFlow()

    private val _createdInvite = MutableStateFlow("")
    val createdInvite: StateFlow<String> = _createdInvite.asStateFlow()

    private val _joinCode = MutableStateFlow("")
    val joinCode: StateFlow<String> = _joinCode.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _formError = MutableStateFlow("")
    val formError: StateFlow<String> = _formError.asStateFlow()

    private val _deleteDialogOpen = MutableStateFlow(false)
    val deleteDialogOpen: StateFlow<Boolean> = _deleteDialogOpen.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _isOnline = MutableStateFlow(checkOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _offlineBannerDismissed = MutableStateFlow(false)
    val offlineBannerDismissed: StateFlow<Boolean> = _offlineBannerDismissed.asStateFlow()

    private var toastJob: Job? = null
    private var locationWatchJob: Job? = null
    private var localLocationWatchJob: Job? = null
    private var lastSentLocation: LiveLocation? = null
    private var lastSentAtMs: Long = 0L
    private val alertedPlaceKeys = mutableSetOf<String>()
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        startClockTicker()
        observeConnectivity()
        observeSharingLifecycle()
        observeArrivalGeofences()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    private fun observeConnectivity() {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                _offlineBannerDismissed.value = false
            }

            override fun onLost(network: Network) {
                _isOnline.value = checkOnline()
            }
        }
        networkCallback = cb
        try {
            cm.registerDefaultNetworkCallback(cb)
        } catch (_: Exception) {
        }
    }

    private fun checkOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun observeSharingLifecycle() {
        viewModelScope.launch {
            combine(profileState, contactsState, nowMillis) { profState, contState, now ->
                val profile = (profState as? UiState.Success)?.data
                val contacts = (contState as? UiState.Success)?.data.orEmpty()
                val activeOutgoing = contacts.filter { isShareActive(it.sharingWithThem, now) }
                Triple(profile, activeOutgoing, now)
            }.collect { (profile, activeOutgoing, _) ->
                val shouldWatch = profile != null && !profile.sharingPaused && activeOutgoing.isNotEmpty()
                if (shouldWatch && locationWatchJob == null) {
                    startLocationWatcher()
                } else if (!shouldWatch && locationWatchJob != null) {
                    stopLocationWatcher()
                }
            }
        }
    }

    private fun startLocationWatcher() {
        locationWatchJob?.cancel()
        lastSentLocation = null
        lastSentAtMs = 0L
        locationWatchJob = viewModelScope.launch {
            locationProvider.observeLocationUpdates()
                .catch { error ->
                    if (error is CancellationException) throw error
                    if (error is SecurityException) {
                        showMessage("Location permission was revoked. Sharing has been paused and your stored location cleared.")
                        repository.setSharingPaused(true)
                        repository.clearMyLocation()
                    } else {
                        showMessage("GPS is temporarily unavailable. Check that Location Services are on.")
                    }
                    stopLocationWatcher()
                }
                .collect { next ->
                    _myPosition.value = next
                    val prev = lastSentLocation
                    val elapsed = System.currentTimeMillis() - lastSentAtMs
                    val moved = prev == null || distanceMeters(prev.lat, prev.lng, next.lat, next.lng) >= 2.5
                    if (prev != null && (!moved || elapsed < 1_500L) && elapsed < 5_000L) return@collect

                    lastSentLocation = next
                    lastSentAtMs = System.currentTimeMillis()

                    val currentContacts = (contactsState.value as? UiState.Success)?.data.orEmpty()
                    val now = System.currentTimeMillis()
                    val activeOutgoing = currentContacts.filter { isShareActive(it.sharingWithThem, now) }
                    val expiries = activeOutgoing.mapNotNull { it.sharingWithThem?.expiresAt?.toDate()?.time }
                    val locationExpiry = if (activeOutgoing.isNotEmpty() && expiries.size == activeOutgoing.size) {
                        Timestamp(Date(expiries.max()))
                    } else {
                        null
                    }
                    repository.updateMyLocation(next, locationExpiry).onFailure { err ->
                        showMessage("Location update couldn't be sent. ${friendlyError(err)}")
                    }
                }
        }
    }

    private fun stopLocationWatcher() {
        locationWatchJob?.cancel()
        locationWatchJob = null
        _myPosition.value = null
        viewModelScope.launch {
            repository.clearMyLocation()
        }
    }

    private fun startLocalLocateWatcher() {
        if (localLocationWatchJob?.isActive == true) return
        localLocationWatchJob = viewModelScope.launch {
            locationProvider.observeLocationUpdates()
                .catch { error ->
                    if (error is CancellationException) throw error
                    localLocationWatchJob = null
                }
                .collect { next ->
                    _localPosition.value = next
                }
        }
    }

    private fun observeArrivalGeofences() {
        viewModelScope.launch {
            combine(arrivalAlerts, contactsState, savedPlaces) { alertsEnabled, contState, places ->
                Triple(alertsEnabled, (contState as? UiState.Success)?.data.orEmpty(), places)
            }.collect { (alertsEnabled, contacts, places) ->
                if (!alertsEnabled || places.isEmpty()) return@collect
                contacts.forEach { contact ->
                    val loc = contact.location ?: return@forEach
                    places.forEach { place ->
                        val key = "${contact.uid}:${place.id}"
                        val inside = distanceMeters(loc.lat, loc.lng, place.lat, place.lng) <= place.radius
                        if (inside && key !in alertedPlaceKeys) {
                            alertedPlaceKeys.add(key)
                            val name = contact.profile?.displayName ?: "Someone"
                            val message = "$name arrived near ${place.name}."
                            showMessage(message)
                            postArrivalNotification(message)
                        } else if (!inside) {
                            alertedPlaceKeys.remove(key)
                        }
                    }
                }
            }
        }
    }

    private fun postArrivalNotification(body: String) {
        try {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "hereiam_arrivals"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Arrival alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)
            }
            val notification = NotificationCompat.Builder(appContext, channelId)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("HereI'am arrival alert")
                .setContentText(body)
                .setAutoCancel(true)
                .build()
            nm.notify(body.hashCode(), notification)
        } catch (_: Exception) {
        }
    }

    fun showMessage(message: String) {
        _toastMessage.value = message
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(5_000L)
            _toastMessage.value = null
        }
    }

    fun dismissMessage() {
        toastJob?.cancel()
        _toastMessage.value = null
    }

    fun dismissOfflineBanner() {
        _offlineBannerDismissed.value = true
    }

    fun setScreen(next: AppScreen) {
        _screen.value = next
    }

    fun openContactDetail(uid: String) {
        _detailUid.value = uid
    }

    fun closeContactDetail() {
        _detailUid.value = null
    }

    fun selectContactOnMap(uid: String) {
        _selectedUid.value = uid
        _focusVersion.update { it + 1 }
        _sheetExpanded.value = false
        _detailUid.value = null
        _screen.value = AppScreen.MAP
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setShareDuration(duration: ShareDuration) {
        _shareDuration.value = duration
    }

    fun setPingDuration(duration: PingDuration) {
        _pingDuration.value = duration
    }

    fun setSheetExpanded(expanded: Boolean) {
        _sheetExpanded.value = expanded
    }

    fun toggleSheetExpanded() {
        _sheetExpanded.update { !it }
    }

    fun fitAllOnMap() {
        _selectedUid.value = null
        _fitVersion.update { it + 1 }
    }

    fun zoomIn() {
        _zoomInVersion.update { it + 1 }
    }

    fun zoomOut() {
        _zoomOutVersion.update { it + 1 }
    }

    fun requestLocateMe() {
        _selectedUid.value = null
        val profile = (profileState.value as? UiState.Success)?.data
        val contacts = (contactsState.value as? UiState.Success)?.data.orEmpty()
        val hasActive = contacts.any { isShareActive(it.sharingWithThem, _nowMillis.value) }
        if (profile != null && !profile.sharingPaused && hasActive && _myPosition.value != null) {
            _locateVersion.update { it + 1 }
            return
        }
        _pendingIntent.value = PendingIntent.Locate
    }

    fun requestShareToggle(contact: CircleContact, enable: Boolean) {
        if (enable) {
            _pendingIntent.value = PendingIntent.Share(contact.uid)
        } else {
            viewModelScope.launch {
                repository.setShareForContact(contact.uid, enabled = false, expiresAt = null, sos = false)
                    .onSuccess {
                        showMessage("Sharing with ${contact.profile?.displayName ?: "your contact"} is off.")
                    }
                    .onFailure { showMessage(friendlyError(it)) }
            }
        }
    }

    fun requestPing(contact: CircleContact) {
        _pendingIntent.value = PendingIntent.Ping(contact.uid)
    }

    fun requestSos() {
        _pendingIntent.value = PendingIntent.Sos
    }

    fun dismissPendingIntent() {
        _pendingIntent.value = null
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasLocationPermission()

    fun executePendingIntentAfterPermission() {
        val intent = _pendingIntent.value ?: return
        _pendingIntent.value = null
        viewModelScope.launch {
            _busy.value = true
            try {
                val positionResult = locationProvider.getCurrentLocation()
                val position = positionResult.getOrElse { error ->
                    showMessage(error.message ?: "Your location couldn't be retrieved. Please try again.")
                    return@launch
                }

                when (intent) {
                    is PendingIntent.Locate -> {
                        _localPosition.value = position
                        _selectedUid.value = null
                        _locateVersion.update { it + 1 }
                        startLocalLocateWatcher()
                        showMessage("Map centered on your location. It is only visible to you.")
                    }
                    is PendingIntent.Share -> {
                        _myPosition.value = position
                        val contacts = (contactsState.value as? UiState.Success)?.data.orEmpty()
                        val contact = contacts.find { it.uid == intent.contactUid }
                        val hours = _shareDuration.value.hours
                        val expiresAt = hours?.let {
                            Timestamp(Date(System.currentTimeMillis() + it * 60L * 60_000L - 1_000L))
                        }
                        repository.setShareForContact(
                            viewerUid = intent.contactUid,
                            enabled = true,
                            expiresAt = expiresAt,
                            sos = false
                        ).onSuccess {
                            val name = contact?.profile?.displayName ?: "your contact"
                            val suffix = when (hours) {
                                null -> " until you turn it off"
                                1 -> " for 1 hour"
                                else -> " for $hours hours"
                            }
                            showMessage("Your location is now shared with $name$suffix.")
                        }.onFailure { showMessage(friendlyError(it)) }
                    }
                    is PendingIntent.Ping -> {
                        _myPosition.value = position
                        val selectedPingDuration = _pingDuration.value
                        repository.sendPing(intent.contactUid, position, selectedPingDuration.minutes)
                            .onSuccess {
                                showMessage("Your \"I'm here\" pin was sent. It stays visible for ${selectedPingDuration.label.lowercase()}.")
                            }
                            .onFailure { showMessage(friendlyError(it)) }
                    }
                    is PendingIntent.Sos -> {
                        _myPosition.value = position
                        val contacts = (contactsState.value as? UiState.Success)?.data.orEmpty()
                        val profile = (profileState.value as? UiState.Success)?.data
                        repository.triggerSosForCircle(
                            contactUids = contacts.map { it.uid },
                            currentlyPaused = profile?.sharingPaused == true
                        ).onSuccess {
                            showMessage("SOS is on. Your live location is shared with your circle for one hour.")
                        }.onFailure { showMessage(friendlyError(it)) }
                    }
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun createProfile(displayName: String, username: String, photoUrl: String?) {
        viewModelScope.launch {
            _busy.value = true
            _formError.value = ""
            repository.createProfile(displayName, username, photoUrl)
                .onFailure { _formError.value = friendlyError(it) }
            _busy.value = false
        }
    }

    fun updateDisplayName(name: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateDisplayName(name)
                .onSuccess {
                    showMessage("Display name updated.")
                    onDone()
                }
                .onFailure { showMessage(friendlyError(it)) }
            _busy.value = false
        }
    }

    fun togglePauseSharing() {
        val currentPaused = (profileState.value as? UiState.Success)?.data?.sharingPaused ?: return
        viewModelScope.launch {
            repository.setSharingPaused(!currentPaused)
                .onSuccess {
                    showMessage(
                        if (!currentPaused) "All location sharing is paused. Your stored location was cleared."
                        else "Location sharing resumed for your selected people."
                    )
                }
                .onFailure { showMessage(friendlyError(it)) }
        }
    }

    fun createInvite() {
        viewModelScope.launch {
            _busy.value = true
            repository.createInvite()
                .onSuccess { code ->
                    _createdInvite.value = code
                    showMessage("Invite created. It can be used once and expires in 24 hours.")
                }
                .onFailure { showMessage(friendlyError(it)) }
            _busy.value = false
        }
    }

    fun updateJoinCode(code: String) {
        _joinCode.value = code.uppercase().filter { it.isLetterOrDigit() }.take(8)
    }

    fun joinCircle() {
        val code = _joinCode.value
        viewModelScope.launch {
            _busy.value = true
            repository.joinCircleWithInvite(code)
                .onSuccess {
                    _joinCode.value = ""
                    _createdInvite.value = ""
                    _screen.value = AppScreen.CONTACTS
                    showMessage("You're connected. Both of you choose separately whether to share location.")
                }
                .onFailure { showMessage(friendlyError(it)) }
            _busy.value = false
        }
    }

    fun removeOrBlockContact(contact: CircleContact, shouldBlock: Boolean) {
        val name = contact.profile?.displayName ?: "this person"
        viewModelScope.launch {
            repository.removeOrBlockContact(contact.uid, shouldBlock)
                .onSuccess {
                    if (_selectedUid.value == contact.uid) _selectedUid.value = null
                    if (_detailUid.value == contact.uid) _detailUid.value = null
                    showMessage(
                        if (shouldBlock) "$name is blocked and disconnected."
                        else "$name was removed from your circle."
                    )
                }
                .onFailure { showMessage(friendlyError(it)) }
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            localPrefs.setDarkMode(!darkMode.value)
        }
    }

    fun setArrivalAlerts(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setArrivalAlerts(enabled)
        }
    }

    fun addSavedPlace(name: String, latStr: String, lngStr: String, onDone: () -> Unit) {
        val trimmed = name.trim()
        val lat = latStr.trim().toDoubleOrNull()
        val lng = lngStr.trim().toDoubleOrNull()
        if (trimmed.isEmpty() || lat == null || lng == null || kotlin.math.abs(lat) > 90 || kotlin.math.abs(lng) > 180) {
            showMessage("Enter a place name and valid latitude/longitude coordinates.")
            return
        }
        viewModelScope.launch {
            val updated = savedPlaces.value + SavedPlace(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                lat = lat,
                lng = lng,
                radius = 100.0
            )
            localPrefs.savePlaces(updated)
            showMessage("Place saved on this device only.")
            onDone()
        }
    }

    fun removeSavedPlace(placeId: String) {
        viewModelScope.launch {
            localPrefs.savePlaces(savedPlaces.value.filterNot { it.id == placeId })
        }
    }

    fun setDeleteDialogOpen(open: Boolean) {
        _deleteDialogOpen.value = open
    }

    fun signOut(context: Context) {
        val credentialManager = CredentialManager.create(context)
        signOutWithCleanup(
            credentialManager = credentialManager,
            scope = viewModelScope,
            onBeforeSignOut = {
                locationWatchJob?.cancel()
                locationWatchJob = null
                localLocationWatchJob?.cancel()
                localLocationWatchJob = null
                repository.clearMyLocation()
            }
        )
    }

    fun confirmDeleteAccount(context: Context) {
        val user = Firebase.auth.currentUser ?: return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val credentialManager = CredentialManager.create(context)
        viewModelScope.launch {
            _busy.value = true
            try {
                val reauthResult = reauthenticateWithGoogle(context, credentialManager, user)
                reauthResult.onFailure { err ->
                    showMessage("Account deletion did not finish. ${err.message ?: friendlyError(err)}")
                    return@launch
                }
                locationWatchJob?.cancel()
                locationWatchJob = null
                localLocationWatchJob?.cancel()
                localLocationWatchJob = null
                repository.deleteAccountData(profile.username).onFailure { err ->
                    showMessage("Account deletion did not finish. ${friendlyError(err)}")
                    return@launch
                }
                user.delete().await()
                _deleteDialogOpen.value = false
                showMessage("Your account and personal location data were deleted.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("Account deletion did not finish. ${friendlyError(e)}")
            } finally {
                _busy.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        locationWatchJob?.cancel()
        localLocationWatchJob?.cancel()
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        networkCallback?.let {
            try {
                cm?.unregisterNetworkCallback(it)
            } catch (_: Exception) {
            }
        }
    }
}

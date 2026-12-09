package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppScreen
import com.example.data.model.CircleContact
import com.example.data.model.LiveLocation
import com.example.data.model.UiState
import com.example.data.model.distanceMeters
import com.example.data.model.formatDistance
import com.example.data.model.formatLastSeen
import com.example.data.model.isPingActive
import com.example.data.model.isShareActive
import com.example.ui.components.Avatar
import com.example.ui.components.BottomNavBar
import com.example.ui.components.BrandWordmark
import com.example.ui.components.OsmMapView
import com.example.ui.components.PresenceDot
import com.example.ui.theme.HereIamTheme

@Composable
fun MapScreen(
    contactsState: UiState<List<CircleContact>>,
    filteredContacts: List<CircleContact>,
    allContacts: List<CircleContact>,
    myPosition: LiveLocation?,
    localPosition: LiveLocation?,
    effectiveSharingCount: Int,
    selectedUid: String?,
    searchQuery: String,
    arrivalAlertsEnabled: Boolean,
    sheetExpanded: Boolean,
    nowMillis: Long,
    fitVersion: Int,
    focusVersion: Int,
    locateVersion: Int,
    zoomInVersion: Int,
    zoomOutVersion: Int,
    isVisible: Boolean,
    onSearchChange: (String) -> Unit,
    onOpenContacts: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInvite: () -> Unit,
    onLocateMe: () -> Unit,
    onFitAll: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRequestSos: () -> Unit,
    onToggleSheetExpanded: () -> Unit,
    onSetSheetExpanded: (Boolean) -> Unit,
    onSelectContactOnMap: (String) -> Unit,
    onOpenContactDetail: (String) -> Unit,
    onShareToggle: (CircleContact, Boolean) -> Unit,
    onNavigateScreen: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val shownMapPosition = if (effectiveSharingCount > 0) myPosition else localPosition

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen OSM map
        OsmMapView(
            contacts = if (searchQuery.isNotBlank()) filteredContacts else allContacts,
            myPosition = shownMapPosition,
            myPositionIsShared = effectiveSharingCount > 0,
            selectedUid = selectedUid,
            nowMillis = nowMillis,
            fitVersion = fitVersion,
            focusVersion = focusVersion,
            locateVersion = locateVersion,
            zoomInVersion = zoomInVersion,
            zoomOutVersion = zoomOutVersion,
            isVisible = isVisible,
            onSelectContact = onOpenContactDetail,
            modifier = Modifier.fillMaxSize()
        )

        // Top Blue Gradient Header + Docked Search + Live Strip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                HereIamTheme.extended.headerGradientStart,
                                HereIamTheme.extended.headerGradientEnd
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onOpenContacts,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("map_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open friends list",
                            tint = Color.White
                        )
                    }

                    BrandWordmark(light = true, fontSize = 24.sp)

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (arrivalAlertsEnabled) Color.White.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.14f)
                            )
                            .testTag("map_alerts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Arrival alerts & settings",
                            tint = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_people_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("map_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (effectiveSharingCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HereIamTheme.extended.liveGreenSoft,
                        border = BorderStroke(1.dp, HereIamTheme.extended.liveGreen.copy(alpha = 0.4f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier.testTag("live_sharing_strip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(HereIamTheme.extended.liveGreen)
                            )
                            Text(
                                text = "Sharing live with $effectiveSharingCount ${if (effectiveSharingCount == 1) "person" else "people"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = HereIamTheme.extended.liveGreenText
                            )
                        }
                    }
                }
            }
        }

        // Right floating map controls + Bottom Sheet + Bottom Nav
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = 14.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = onZoomIn,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_zoom_in_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom in")
                }

                SmallFloatingActionButton(
                    onClick = onZoomOut,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_zoom_out_fab")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom out")
                }

                SmallFloatingActionButton(
                    onClick = onLocateMe,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_locate_fab")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Go to my location")
                }

                SmallFloatingActionButton(
                    onClick = onFitAll,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_fit_all_fab")
                ) {
                    Icon(Icons.Default.Layers, contentDescription = "Fit everyone on map")
                }

                if (allContacts.isNotEmpty()) {
                    Button(
                        onClick = onRequestSos,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HereIamTheme.extended.sosRed,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("map_sos_fab")
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sos_label), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Floating "My Loved Ones" card lifted cleanly above the raised center location pin nav bar
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .padding(bottom = 10.dp)
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount < -18f) onSetSheetExpanded(true)
                                    else if (dragAmount > 18f) onSetSheetExpanded(false)
                                }
                            }
                            .clickable(onClick = onToggleSheetExpanded)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("loved_ones_sheet_handle"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(HereIamTheme.extended.handlePill)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.my_loved_ones),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (allContacts.isNotEmpty()) {
                                        "${allContacts.size} in your trusted circle"
                                    } else {
                                        "Invite someone you trust to get started"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onOpenContacts,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sheet_see_all_button")
                            ) {
                                Text(stringResource(R.string.see_all), fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    when {
                        contactsState is UiState.Loading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Loading your circle…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        allContacts.isEmpty() -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.People,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "No one in your circle yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = onOpenInvite,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("map_empty_invite_button")
                                ) {
                                    Text("Invite someone", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        sheetExpanded || searchQuery.isNotBlank() -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredContacts, key = { it.uid }) { contact ->
                                    val canLocate = (isShareActive(contact.sharingWithMe, nowMillis) && contact.location != null) ||
                                        (isPingActive(contact.ping, nowMillis) && contact.ping != null)
                                    MapContactRow(
                                        contact = contact,
                                        myPosition = myPosition,
                                        nowMillis = nowMillis,
                                        onLocate = {
                                            if (canLocate) onSelectContactOnMap(contact.uid)
                                            else onOpenContactDetail(contact.uid)
                                        },
                                        onOpenDetail = { onOpenContactDetail(contact.uid) },
                                        onShareToggle = { enabled -> onShareToggle(contact, enabled) }
                                    )
                                }
                                if (filteredContacts.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No contacts match \"$searchQuery\".",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(filteredContacts, key = { it.uid }) { contact ->
                                    val incoming = isShareActive(contact.sharingWithMe, nowMillis)
                                    val hasPin = isPingActive(contact.ping, nowMillis) && contact.ping != null
                                    val canLocate = (incoming && contact.location != null) || hasPin
                                    val isSelected = selectedUid == contact.uid
                                    val updatedMs = contact.location?.updatedAt?.toDate()?.time
                                    val isLive = incoming && contact.location != null && updatedMs != null && (nowMillis - updatedMs) < 30_000L
                                    val fullName = contact.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Friend"
                                    val shortName = fullName.trim().split(Regex("\\s+")).firstOrNull() ?: fullName
                                    val statusText = when {
                                        incoming && contact.location != null ->
                                            if (isLive) "Online" else formatLastSeen(contact.location.updatedAt, nowMillis).removePrefix("Last seen ")
                                        incoming -> "Waiting"
                                        hasPin -> "Check-in"
                                        else -> "Offline"
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                if (canLocate && !isSelected) {
                                                    onSelectContactOnMap(contact.uid)
                                                } else {
                                                    onOpenContactDetail(contact.uid)
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("loved_one_tile_${contact.uid}")
                                    ) {
                                        Box(contentAlignment = Alignment.BottomEnd) {
                                            Avatar(profile = contact.profile, size = 48.dp)
                                            PresenceDot(isLive = isLive, size = 12.dp)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = shortName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isSelected) "Tap for info" else statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isLive -> HereIamTheme.extended.liveGreen
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BottomNavBar(
                currentScreen = AppScreen.MAP,
                onSelectScreen = onNavigateScreen,
                onCenterPinClick = onLocateMe
            )
        }
    }
}

@Composable
private fun MapContactRow(
    contact: CircleContact,
    myPosition: LiveLocation?,
    nowMillis: Long,
    onLocate: () -> Unit,
    onOpenDetail: () -> Unit,
    onShareToggle: (Boolean) -> Unit
) {
    val incoming = isShareActive(contact.sharingWithMe, nowMillis)
    val sharingMine = isShareActive(contact.sharingWithThem, nowMillis)
    val updatedMs = contact.location?.updatedAt?.toDate()?.time
    val isLive = incoming && contact.location != null && updatedMs != null && (nowMillis - updatedMs) < 30_000L
    val name = contact.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Loading…"
    val distance = if (incoming && myPosition != null && contact.location != null) {
        formatDistance(distanceMeters(myPosition.lat, myPosition.lng, contact.location.lat, contact.location.lng))
    } else {
        null
    }
    val status = when {
        incoming && contact.location != null -> formatLastSeen(contact.location.updatedAt, nowMillis)
        incoming -> "Sharing · waiting for location"
        isPingActive(contact.ping, nowMillis) -> "Sent you a one-time check-in"
        contact.sharingWithMe?.enabled == true -> "Sharing expired"
        else -> "Not sharing with you"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLocate)
                    .padding(4.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Avatar(profile = contact.profile, size = 40.dp)
                    PresenceDot(isLive = isLive, size = 11.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (contact.sharingWithMe?.sos == true && incoming) "$name · SOS" else name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (distance != null) "$status · $distance" else status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenDetail,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Details for $name",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Share mine",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = sharingMine,
                        onCheckedChange = { onShareToggle(!sharingMine) },
                        modifier = Modifier.testTag("sheet_share_switch_${contact.uid}")
                    )
                }
            }
        }
    }
}

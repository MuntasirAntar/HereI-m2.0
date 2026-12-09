package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppScreen
import com.example.data.model.CircleContact
import com.example.data.model.PendingIntent
import com.example.data.model.PingDuration
import com.example.data.model.ShareDuration
import com.example.data.model.UserProfile
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBright
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.HereIamTheme

@Composable
fun Avatar(
    profile: UserProfile?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val name = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Friend"
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
    val photo = profile?.photoURL?.takeIf { it.startsWith("https://") }
    val bgBrush = Brush.linearGradient(listOf(BrandBlueSoft, Color(0xFFD5E7FF)))

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgBrush)
            .semantics { contentDescription = "$name's avatar" },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = BrandBlueDeep,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.38f).sp
        )
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun PresenceDot(
    isLive: Boolean,
    size: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isLive) HereIamTheme.extended.liveGreen else Color(0xFF9FB0C7)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor)
            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
    )
}

@Composable
fun OfflineBanner(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Surface(
            color = HereIamTheme.extended.warningBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HereIamTheme.extended.warningBorder),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("offline_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = HereIamTheme.extended.warningText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.offline_banner),
                    color = HereIamTheme.extended.warningText,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dismiss_offline_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss offline message",
                        tint = HereIamTheme.extended.warningText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ToastBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = Color(0xFF102443),
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .testTag("toast_banner")
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF69F0AE),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss message",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    currentScreen: AppScreen,
    onSelectScreen: (AppScreen) -> Unit,
    onCenterPinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        NavBarTab(
                            label = stringResource(R.string.nav_home),
                            selected = currentScreen == AppScreen.MAP,
                            selectedIcon = Icons.Filled.Home,
                            unselectedIcon = Icons.Outlined.Home,
                            testTag = "nav_home_button",
                            onClick = { onSelectScreen(AppScreen.MAP) },
                            modifier = Modifier.weight(1f)
                        )
                        NavBarTab(
                            label = stringResource(R.string.nav_invite),
                            selected = currentScreen == AppScreen.INVITE,
                            selectedIcon = Icons.Filled.PersonAdd,
                            unselectedIcon = Icons.Outlined.PersonAdd,
                            testTag = "nav_invite_button",
                            onClick = { onSelectScreen(AppScreen.INVITE) },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        NavBarTab(
                            label = stringResource(R.string.nav_friends),
                            selected = currentScreen == AppScreen.CONTACTS,
                            selectedIcon = Icons.Filled.People,
                            unselectedIcon = Icons.Outlined.People,
                            testTag = "nav_friends_button",
                            onClick = { onSelectScreen(AppScreen.CONTACTS) },
                            modifier = Modifier.weight(1f)
                        )
                        NavBarTab(
                            label = stringResource(R.string.nav_profile),
                            selected = currentScreen == AppScreen.SETTINGS || currentScreen == AppScreen.PRIVACY,
                            selectedIcon = Icons.Filled.Person,
                            unselectedIcon = Icons.Outlined.Person,
                            testTag = "nav_profile_button",
                            onClick = { onSelectScreen(AppScreen.SETTINGS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Raised center blue pin button rendered outside Surface so its top is never clipped
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(56.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(BrandBlueBright, BrandBlueDeep)
                    )
                )
                .border(3.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                .clickable(onClick = onCenterPinClick)
                .testTag("nav_center_pin_button")
                .semantics {
                    contentDescription = if (currentScreen == AppScreen.MAP) "Center on my location" else "Open live map"
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun NavBarTab(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DurationSelector(
    duration: ShareDuration,
    onSelect: (ShareDuration) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .testTag("duration_selector")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = duration.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Choose share duration",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ShareDuration.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
fun PingDurationSelector(
    duration: PingDuration,
    onSelect: (PingDuration) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .testTag("ping_duration_selector")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = duration.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Choose pin share time",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PingDuration.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
fun ConsentModal(
    pendingIntent: PendingIntent,
    contacts: List<CircleContact>,
    shareDuration: ShareDuration,
    pingDuration: PingDuration,
    onShareDurationChange: (ShareDuration) -> Unit,
    onPingDurationChange: (PingDuration) -> Unit,
    busy: Boolean,
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    val isSos = pendingIntent is PendingIntent.Sos
    val isLocate = pendingIntent is PendingIntent.Locate
    val contactName = when (pendingIntent) {
        is PendingIntent.Share -> contacts.find { it.uid == pendingIntent.contactUid }?.profile?.displayName ?: "this person"
        is PendingIntent.Ping -> contacts.find { it.uid == pendingIntent.contactUid }?.profile?.displayName ?: "this person"
        else -> ""
    }
    val eyebrow = when (pendingIntent) {
        is PendingIntent.Sos -> "SOS · One Hour"
        is PendingIntent.Locate -> "On This Device Only"
        else -> "Location Permission"
    }
    val title = when (pendingIntent) {
        is PendingIntent.Share -> "Share with $contactName?"
        is PendingIntent.Ping -> "Share your pin with $contactName?"
        is PendingIntent.Locate -> "Show your location on this map?"
        is PendingIntent.Sos -> "Share your location with your circle?"
    }
    val body = when (pendingIntent) {
        is PendingIntent.Share -> {
            val durSuffix = when (shareDuration) {
                ShareDuration.UNTIL_OFF -> " until you turn it off"
                ShareDuration.ONE_HOUR -> " for one hour"
                ShareDuration.EIGHT_HOURS -> " for eight hours"
            }
            "Only this person will see your live location$durSuffix. Your location is requested only after you continue."
        }
        is PendingIntent.Ping -> "Your current pin will be sent only to $contactName and will stay visible for ${pingDuration.label.lowercase()}."
        is PendingIntent.Locate -> "Your current location will be used to center the map and will stay on this device. It will not be uploaded or shared."
        is PendingIntent.Sos -> "This sends your live location to every person in your circle for one hour. SOS will be highlighted for them. Continue only if it is safe to do so."
    }
    val note = if (isLocate) {
        "Device location permission is requested only after you continue. This does not turn on sharing."
    } else {
        "Device location permission is requested after you tap Continue. You can still stop sharing at any time."
    }
    val confirmLabel = when (pendingIntent) {
        is PendingIntent.Ping -> "Send pin"
        is PendingIntent.Sos -> "Confirm SOS"
        is PendingIntent.Locate -> "Show my location"
        is PendingIntent.Share -> "Continue & allow location"
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSos) HereIamTheme.extended.sosRedSoft else MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSos) Icons.Default.Warning else Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = if (isSos) HereIamTheme.extended.sosRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pendingIntent is PendingIntent.Share) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Share for",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        DurationSelector(duration = shareDuration, onSelect = onShareDurationChange)
                    }
                } else if (pendingIntent is PendingIntent.Ping) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pin visible for",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PingDurationSelector(duration = pingDuration, onSelect = onPingDurationChange)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                enabled = !busy,
                colors = if (isSos) {
                    ButtonDefaults.buttonColors(containerColor = HereIamTheme.extended.sosRed, contentColor = Color.White)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("consent_confirm_button")
            ) {
                Text(if (busy) "Waiting…" else confirmLabel)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.testTag("consent_cancel_button")
            ) {
                Text("Not now")
            }
        }
    )
}

@Composable
fun DeleteAccountDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(HereIamTheme.extended.sosRedSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = HereIamTheme.extended.sosRed,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PERMANENT ACTION",
                    style = MaterialTheme.typography.labelMedium,
                    color = HereIamTheme.extended.sosRed
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Delete your account?", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Text(
                text = "This permanently removes your profile, connections, invites, sharing settings, and latest location. You will be asked to confirm with Google Sign-In. This cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HereIamTheme.extended.sosRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("delete_account_confirm_button")
            ) {
                Text(if (busy) "Deleting…" else "Delete permanently")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.testTag("delete_account_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

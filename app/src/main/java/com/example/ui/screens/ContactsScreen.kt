package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CircleContact
import com.example.data.model.PingDuration
import com.example.data.model.ShareDuration
import com.example.data.model.UiState
import com.example.data.model.formatLastSeen
import com.example.data.model.isShareActive
import com.example.ui.components.Avatar
import com.example.ui.components.DurationSelector
import com.example.ui.components.PingDurationSelector
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.HereIamTheme
import kotlin.math.roundToInt

@Composable
fun ContactsScreen(
    contactsState: UiState<List<CircleContact>>,
    nowMillis: Long,
    shareDuration: ShareDuration,
    pingDuration: PingDuration,
    onDurationChange: (ShareDuration) -> Unit,
    onPingDurationChange: (PingDuration) -> Unit,
    onInviteClick: () -> Unit,
    onShareToggle: (CircleContact, Boolean) -> Unit,
    onPing: (CircleContact) -> Unit,
    onOpenDetail: (CircleContact) -> Unit,
    onViewOnMap: (CircleContact) -> Unit,
    onRemove: (CircleContact) -> Unit,
    onBlock: (CircleContact) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Connections are mutual. Location sharing is separate, always off by default, and controlled person by person.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onInviteClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("contacts_invite_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Invite someone", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (contactsState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                            Text("Loading your circle…", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Couldn't load your circle",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = contactsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
            is UiState.Success -> {
                val contacts = contactsState.data
                if (contacts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.People,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Your circle starts with trust",
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Connect with a loved one using a private, one-use invite code.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onInviteClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("empty_create_invite_button")
                                ) {
                                    Text("Create an invite", fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                } else {
                    items(contacts, key = { it.uid }) { contact ->
                        ContactCard(
                            contact = contact,
                            nowMillis = nowMillis,
                            duration = shareDuration,
                            pingDuration = pingDuration,
                            onDurationChange = onDurationChange,
                            onPingDurationChange = onPingDurationChange,
                            onShareToggle = { enabled -> onShareToggle(contact, enabled) },
                            onPing = { onPing(contact) },
                            onOpenDetail = { onOpenDetail(contact) },
                            onViewOnMap = { onViewOnMap(contact) },
                            onRemove = { onRemove(contact) },
                            onBlock = { onBlock(contact) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactCard(
    contact: CircleContact,
    nowMillis: Long,
    duration: ShareDuration,
    pingDuration: PingDuration,
    onDurationChange: (ShareDuration) -> Unit,
    onPingDurationChange: (PingDuration) -> Unit,
    onShareToggle: (Boolean) -> Unit,
    onPing: () -> Unit,
    onOpenDetail: () -> Unit,
    onViewOnMap: () -> Unit,
    onRemove: () -> Unit,
    onBlock: () -> Unit
) {
    val sharingMine = isShareActive(contact.sharingWithThem, nowMillis)
    val sharingMe = isShareActive(contact.sharingWithMe, nowMillis)
    val isSos = sharingMe && contact.sharingWithMe?.sos == true
    val updatedMs = contact.location?.updatedAt?.toDate()?.time
    val isLive = sharingMe && contact.location != null && updatedMs != null && (nowMillis - updatedMs) < 30_000L
    val name = contact.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Loading…"

    var menuOpen by remember { mutableStateOf(false) }
    var pendingConfirmBlock by remember { mutableStateOf<Boolean?>(null) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSos) 1.5.dp else 1.dp,
            color = if (isSos) HereIamTheme.extended.sosRed else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contact_card_${contact.uid}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenDetail)
                        .padding(4.dp)
                ) {
                    Avatar(profile = contact.profile, size = 48.dp)
                    Column {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "@${contact.profile?.username ?: "…"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options for $name",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Remove contact") },
                            onClick = {
                                menuOpen = false
                                pendingConfirmBlock = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Block contact", color = HereIamTheme.extended.sosRed) },
                            onClick = {
                                menuOpen = false
                                pendingConfirmBlock = true
                            }
                        )
                    }
                }
            }

            // Status & SOS line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isLive) HereIamTheme.extended.liveGreenSoft else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isLive) HereIamTheme.extended.liveGreen else Color(0xFF9FB0C7))
                        )
                        Text(
                            text = when {
                                sharingMe && contact.location != null -> formatLastSeen(contact.location.updatedAt, nowMillis)
                                sharingMe -> "Sharing · waiting for location"
                                else -> "Not sharing with you"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLive) HereIamTheme.extended.liveGreenText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isSos) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HereIamTheme.extended.sosRedSoft
                    ) {
                        Text(
                            text = "SOS Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = HereIamTheme.extended.sosRed,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Telemetry meta if incoming location is active
            contact.location?.takeIf { sharingMe }?.let { loc ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "±${loc.accuracy.roundToInt()} m",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if ((loc.speed ?: 0.0) > 0.5) "Moving" else "Stopped",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    loc.battery?.let { bat ->
                        Text(
                            text = "${(bat * 100.0).roundToInt()}% battery",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Per-contact sharing toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Share my location with $name",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Only they can see your live location.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = sharingMine,
                        onCheckedChange = { onShareToggle(!sharingMine) },
                        modifier = Modifier.testTag("contact_share_switch_${contact.uid}")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Share duration",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DurationSelector(duration = duration, onSelect = onDurationChange)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Pin share duration",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PingDurationSelector(duration = pingDuration, onSelect = onPingDurationChange)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlueSoft,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("contact_ping_button_${contact.uid}")
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("I'm here", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onViewOnMap,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("contact_map_button_${contact.uid}")
                ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View on map", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    pendingConfirmBlock?.let { shouldBlock ->
        AlertDialog(
            onDismissRequest = { pendingConfirmBlock = null },
            title = { Text(if (shouldBlock) "Block $name?" else "Remove $name?") },
            text = { Text("This will stop location sharing in both directions.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmBlock = null
                        if (shouldBlock) onBlock() else onRemove()
                    },
                    colors = if (shouldBlock) {
                        ButtonDefaults.buttonColors(containerColor = HereIamTheme.extended.sosRed, contentColor = Color.White)
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(if (shouldBlock) "Block" else "Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmBlock = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

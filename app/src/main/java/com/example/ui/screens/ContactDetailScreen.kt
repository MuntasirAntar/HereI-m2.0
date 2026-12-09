package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CircleContact
import com.example.data.model.LiveLocation
import com.example.data.model.PingDuration
import com.example.data.model.ShareDuration
import com.example.data.model.distanceMeters
import com.example.data.model.formatDistance
import com.example.data.model.formatLastSeen
import com.example.data.model.isPingActive
import com.example.data.model.isShareActive
import com.example.ui.components.Avatar
import com.example.ui.components.DurationSelector
import com.example.ui.components.PingDurationSelector
import com.example.ui.components.PresenceDot
import com.example.ui.components.SkylineSilhouette
import com.example.ui.theme.BrandBlueSoft
import com.example.ui.theme.HereIamTheme
import kotlin.math.roundToInt

@Composable
fun ContactDetailScreen(
    contact: CircleContact,
    myPosition: LiveLocation?,
    nowMillis: Long,
    shareDuration: ShareDuration,
    pingDuration: PingDuration,
    onDurationChange: (ShareDuration) -> Unit,
    onPingDurationChange: (PingDuration) -> Unit,
    onBack: () -> Unit,
    onShareToggle: (Boolean) -> Unit,
    onPing: () -> Unit,
    onViewOnMap: () -> Unit,
    onRemove: () -> Unit,
    onBlock: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var pendingConfirmBlock by remember { mutableStateOf<Boolean?>(null) }

    val sharingMine = isShareActive(contact.sharingWithThem, nowMillis)
    val sharingMe = isShareActive(contact.sharingWithMe, nowMillis)
    val updatedMs = contact.location?.updatedAt?.toDate()?.time
    val isLive = sharingMe && contact.location != null && updatedMs != null && (nowMillis - updatedMs) < 30_000L
    val hasPing = isPingActive(contact.ping, nowMillis)
    val distance = if (sharingMe && myPosition != null && contact.location != null) {
        formatDistance(distanceMeters(myPosition.lat, myPosition.lng, contact.location.lat, contact.location.lng))
    } else {
        null
    }

    val statusSummary = when {
        sharingMe && contact.location != null -> {
            val base = if (isLive) "Online" else formatLastSeen(contact.location.updatedAt, nowMillis)
            if (distance != null) "$base · $distance" else base
        }
        sharingMe -> "Sharing · waiting for location"
        hasPing -> "Sent a one-time check-in"
        else -> "Offline · location not shared"
    }

    val locationPrimary = when {
        sharingMe && contact.location != null ->
            distance ?: "${"%.4f".format(contact.location.lat)}, ${"%.4f".format(contact.location.lng)}"
        hasPing && contact.ping != null ->
            "${"%.4f".format(contact.ping.lat)}, ${"%.4f".format(contact.ping.lng)} (Check-in)"
        else -> "Location unavailable"
    }

    val locationSecondary = if (sharingMe && contact.location != null) {
        "Accurate up to ~${contact.location.accuracy.roundToInt()} meters"
    } else {
        "Only visible when they turn on sharing"
    }

    val displayName = contact.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Friend"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero curved-style header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                HereIamTheme.extended.headerGradientStart,
                                HereIamTheme.extended.headerGradientEnd
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("detail_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options for $displayName",
                            tint = Color.White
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

            // Overlapping hero avatar
            Box(
                modifier = Modifier.offset(y = (-54).dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Avatar(
                    profile = contact.profile,
                    size = 108.dp,
                    modifier = Modifier.border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
                PresenceDot(
                    isLive = isLive,
                    size = 18.dp,
                    modifier = Modifier.offset(x = (-4).dp, y = (-4).dp)
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .offset(y = (-36).dp)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isLive) HereIamTheme.extended.liveGreen else Color(0xFF9FB0C7))
                    )
                    Text(
                        text = statusSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Location info row
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = locationPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = locationSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Location sharing highlight row
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Navigation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Location Sharing",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (sharingMine) {
                                    "Sharing your location with $displayName"
                                } else {
                                    "Off · Only they can see your live location"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sharingMine,
                            onCheckedChange = { onShareToggle(!sharingMine) },
                            modifier = Modifier.testTag("detail_share_switch")
                        )
                    }
                }

                // Duration rows
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Share duration",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            DurationSelector(duration = shareDuration, onSelect = onDurationChange)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pin share duration",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PingDurationSelector(duration = pingDuration, onSelect = onPingDurationChange)
                        }
                    }
                }

                // About row
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "About $displayName",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "@${contact.profile?.username ?: "circle"}${if (contact.sharingWithMe?.sos == true && sharingMe) " · SOS active" else " · Trusted circle"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPing,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlueSoft,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_ping_button")
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("I'm Here Pin", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onViewOnMap,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_view_map_button")
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View on Map", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        SkylineSilhouette()
    }

    pendingConfirmBlock?.let { shouldBlock ->
        AlertDialog(
            onDismissRequest = { pendingConfirmBlock = null },
            title = { Text(if (shouldBlock) "Block $displayName?" else "Remove $displayName?") },
            text = {
                Text("This will disconnect you and stop location sharing in both directions.")
            },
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

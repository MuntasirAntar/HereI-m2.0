package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.CircleContact
import com.example.data.model.LiveLocation
import com.example.data.model.isPingActive
import com.example.data.model.isShareActive
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.max

@Composable
fun OsmMapView(
    contacts: List<CircleContact>,
    myPosition: LiveLocation?,
    myPositionIsShared: Boolean,
    selectedUid: String?,
    nowMillis: Long,
    fitVersion: Int,
    locateVersion: Int,
    onSelectContact: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnSelect by rememberUpdatedState(onSelectContact)

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 2.0
            maxZoomLevel = 19.0
            controller.setZoom(2.5)
            controller.setCenter(GeoPoint(20.0, 0.0))
        }
    }

    var didInitialFit by remember { mutableStateOf(false) }
    var lastFitVersion by remember { mutableStateOf(fitVersion) }
    var lastLocateVersion by remember { mutableStateOf(locateVersion) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    // Update markers, trails, and pings whenever data changes
    LaunchedEffect(contacts, myPosition, myPositionIsShared, nowMillis) {
        mapView.overlays.clear()

        // Trails & Contact Markers
        contacts.forEach { contact ->
            val sharingMe = isShareActive(contact.sharingWithMe, nowMillis)
            val loc = if (sharingMe) contact.location else null
            if (loc != null) {
                val trail = contact.trail
                if (trail.size >= 2) {
                    for (i in 1 until trail.size) {
                        val alpha = ((0.16f + (i.toFloat() / trail.size) * 0.65f) * 255).toInt().coerceIn(40, 220)
                        val segment = Polyline(mapView).apply {
                            setPoints(
                                listOf(
                                    GeoPoint(trail[i - 1].lat, trail[i - 1].lng),
                                    GeoPoint(trail[i].lat, trail[i].lng)
                                )
                            )
                            outlinePaint.color = android.graphics.Color.argb(alpha, 11, 110, 246)
                            outlinePaint.strokeWidth = 9f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                        }
                        mapView.overlays.add(segment)
                    }
                }

                val isSos = contact.sharingWithMe?.sos == true
                val displayName = contact.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Friend"
                val shortName = displayName.trim().split(Regex("\\s+")).firstOrNull() ?: displayName
                val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                val bitmap = createContactPinBitmap(context, shortName, initial, isSos)

                val marker = Marker(mapView).apply {
                    position = GeoPoint(loc.lat, loc.lng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = BitmapDrawable(context.resources, bitmap)
                    title = if (isSos) "$displayName · SOS" else displayName
                    setOnMarkerClickListener { _, _ ->
                        latestOnSelect(contact.uid)
                        true
                    }
                }
                mapView.overlays.add(marker)
            }

            // Active 5-min ping marker
            val ping = contact.ping
            if (isPingActive(ping, nowMillis) && ping != null) {
                val displayName = contact.profile?.displayName?.takeIf { it.isNotBlank() } ?: "Friend"
                val shortName = displayName.trim().split(Regex("\\s+")).firstOrNull() ?: displayName
                val pingBitmap = createPingPinBitmap(context, "$shortName · I'm here")
                val pingMarker = Marker(mapView).apply {
                    position = GeoPoint(ping.lat, ping.lng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = BitmapDrawable(context.resources, pingBitmap)
                    title = "$displayName · I'm here"
                    setOnMarkerClickListener { _, _ ->
                        latestOnSelect(contact.uid)
                        true
                    }
                }
                mapView.overlays.add(pingMarker)
            }
        }

        // My pulsing dot marker
        if (myPosition != null) {
            val youBitmap = createYouPinBitmap(context, myPositionIsShared)
            val youMarker = Marker(mapView).apply {
                position = GeoPoint(myPosition.lat, myPosition.lng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = BitmapDrawable(context.resources, youBitmap)
                title = if (myPositionIsShared) "You · Sharing location" else "You · Only visible to you"
            }
            mapView.overlays.add(youMarker)
        }

        mapView.invalidate()
    }

    // Fly to selected contact
    LaunchedEffect(selectedUid, contacts, nowMillis) {
        if (selectedUid == null) return@LaunchedEffect
        val target = contacts.find { it.uid == selectedUid } ?: return@LaunchedEffect
        val pos = when {
            isShareActive(target.sharingWithMe, nowMillis) && target.location != null ->
                GeoPoint(target.location.lat, target.location.lng)
            isPingActive(target.ping, nowMillis) && target.ping != null ->
                GeoPoint(target.ping.lat, target.ping.lng)
            else -> null
        } ?: return@LaunchedEffect
        val targetZoom = max(mapView.zoomLevelDouble, 15.0)
        mapView.controller.animateTo(pos, targetZoom, 700L)
    }

    // Fit all points initially or when Fit button pressed
    LaunchedEffect(fitVersion, contacts, myPosition, nowMillis) {
        val points = buildList {
            if (myPosition != null) add(GeoPoint(myPosition.lat, myPosition.lng))
            contacts.forEach { contact ->
                if (isShareActive(contact.sharingWithMe, nowMillis) && contact.location != null) {
                    add(GeoPoint(contact.location.lat, contact.location.lng))
                } else if (isPingActive(contact.ping, nowMillis) && contact.ping != null) {
                    add(GeoPoint(contact.ping.lat, contact.ping.lng))
                }
            }
        }
        val shouldFit = fitVersion != lastFitVersion || (!didInitialFit && points.isNotEmpty())
        if (!shouldFit || points.isEmpty()) return@LaunchedEffect
        lastFitVersion = fitVersion
        didInitialFit = true
        if (points.size == 1) {
            mapView.controller.animateTo(points.first(), 15.0, 700L)
        } else {
            val box = BoundingBox.fromGeoPointsSafe(points)
            val padPx = (64 * context.resources.displayMetrics.density).toInt()
            mapView.zoomToBoundingBox(box, true, padPx, 15.0, 700L)
        }
    }

    // Locate me trigger
    LaunchedEffect(locateVersion, myPosition) {
        if (locateVersion == lastLocateVersion || myPosition == null) return@LaunchedEffect
        lastLocateVersion = locateVersion
        val zoom = max(mapView.zoomLevelDouble, 15.5)
        mapView.controller.animateTo(GeoPoint(myPosition.lat, myPosition.lng), zoom, 700L)
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.testTag("osm_map_view")
    )
}

private fun createYouPinBitmap(context: Context, isShared: Boolean): Bitmap {
    val d = context.resources.displayMetrics.density
    val size = (44 * d).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val center = size / 2f

    val accent = if (isShared) android.graphics.Color.rgb(30, 188, 111) else android.graphics.Color.rgb(11, 110, 246)

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        alpha = 52
    }
    canvas.drawCircle(center, center, 19 * d, haloPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(center, center, 11 * d, ringPaint)

    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
    }
    canvas.drawCircle(center, center, 8 * d, corePaint)
    return bmp
}

private fun createContactPinBitmap(
    context: Context,
    shortName: String,
    initial: String,
    isSos: Boolean
): Bitmap {
    val d = context.resources.displayMetrics.density
    val label = if (isSos) "$shortName · SOS" else shortName
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSos) android.graphics.Color.WHITE else android.graphics.Color.rgb(15, 33, 64)
        textSize = 11.5f * d
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val textWidth = textPaint.measureText(label)
    val pillW = max(56 * d, textWidth + 18 * d)
    val pillH = 22 * d
    val avatarSize = 40 * d
    val totalW = max(avatarSize + 12 * d, pillW + 8 * d).toInt()
    val totalH = (avatarSize + pillH + 10 * d).toInt()

    val bmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = totalW / 2f
    val cy = avatarSize / 2f + 2 * d

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSos) android.graphics.Color.rgb(217, 69, 85) else android.graphics.Color.rgb(11, 110, 246)
    }
    canvas.drawCircle(cx, cy, avatarSize / 2f, ringPaint)

    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(234, 243, 255)
    }
    canvas.drawCircle(cx, cy, avatarSize / 2f - 3 * d, innerPaint)

    val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(7, 89, 214)
        textSize = 16 * d
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val fm = initPaint.fontMetrics
    canvas.drawText(initial, cx, cy - (fm.ascent + fm.descent) / 2f, initPaint)

    // Name pill below circle
    val pillTop = avatarSize + 4 * d
    val pillRect = RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + pillH)
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSos) android.graphics.Color.rgb(217, 69, 85) else android.graphics.Color.WHITE
    }
    canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * d
        color = if (isSos) android.graphics.Color.WHITE else android.graphics.Color.rgb(210, 224, 244)
    }
    canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, borderPaint)

    textPaint.textAlign = Paint.Align.CENTER
    val tfm = textPaint.fontMetrics
    canvas.drawText(label, cx, pillRect.centerY() - (tfm.ascent + tfm.descent) / 2f, textPaint)
    return bmp
}

private fun createPingPinBitmap(context: Context, label: String): Bitmap {
    val d = context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 11.5f * d
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val pillW = textPaint.measureText(label) + 24 * d
    val pillH = 26 * d
    val dotR = 9 * d
    val totalW = max(pillW + 8 * d, 48 * d).toInt()
    val totalH = (pillH + dotR * 2 + 10 * d).toInt()

    val bmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = totalW / 2f

    val pillRect = RectF(cx - pillW / 2f, 2 * d, cx + pillW / 2f, 2 * d + pillH)
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(244, 154, 49)
    }
    canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)

    textPaint.textAlign = Paint.Align.CENTER
    val tfm = textPaint.fontMetrics
    canvas.drawText(label, cx, pillRect.centerY() - (tfm.ascent + tfm.descent) / 2f, textPaint)

    val dotY = pillH + 6 * d + dotR
    canvas.drawCircle(cx, dotY, dotR + 2 * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
    canvas.drawCircle(cx, dotY, dotR, pillPaint)
    return bmp
}

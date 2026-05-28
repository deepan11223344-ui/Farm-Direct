package com.agon.app.ui.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/**
 * OSMDroid-based live map composable.
 * Uses OpenStreetMap tiles — completely free, no API key needed.
 *
 * @param volunteerLat  Current volunteer latitude (updates live)
 * @param volunteerLon  Current volunteer longitude
 * @param consumerLat   Consumer/destination latitude
 * @param consumerLon   Consumer/destination longitude
 * @param pickupLat     Pickup (farm) latitude
 * @param pickupLon     Pickup (farm) longitude
 * @param showMyLocation Whether to show the device's GPS blue dot
 */
@Composable
fun LiveDeliveryMap(
    volunteerLat: Double,
    volunteerLon: Double,
    consumerLat: Double,
    consumerLon: Double,
    pickupLat: Double,
    pickupLon: Double,
    showMyLocation: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val context = LocalContext.current

    // Configure osmdroid user agent (required)
    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
    }

    // Keep a reference to update markers without recreating the map
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var volunteerMarker by remember { mutableStateOf<Marker?>(null) }
    var routeLine by remember { mutableStateOf<Polyline?>(null) }

    // Update volunteer marker whenever position changes
    LaunchedEffect(volunteerLat, volunteerLon) {
        val mv = mapView ?: return@LaunchedEffect
        val vMarker = volunteerMarker
        if (vMarker != null && volunteerLat != 0.0 && volunteerLon != 0.0) {
            vMarker.position = GeoPoint(volunteerLat, volunteerLon)
            // Update route line
            val rl = routeLine
            if (rl != null) {
                rl.setPoints(listOf(
                    GeoPoint(pickupLat, pickupLon),
                    GeoPoint(volunteerLat, volunteerLon),
                    GeoPoint(consumerLat, consumerLon)
                ))
            }
            mv.invalidate()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = ctx.packageName
            val mv = MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK) // OpenStreetMap — free
                setMultiTouchControls(true)
                controller.setZoom(14.0)
                // Center on volunteer position or midpoint
                val centerLat = if (volunteerLat != 0.0) volunteerLat else (pickupLat + consumerLat) / 2
                val centerLon = if (volunteerLon != 0.0) volunteerLon else (pickupLon + consumerLon) / 2
                controller.setCenter(GeoPoint(centerLat, centerLon))
            }

            // Route polyline (pickup → volunteer → consumer)
            val route = Polyline(mv).apply {
                outlinePaint.color = AndroidColor.parseColor("#4CAF50")
                outlinePaint.strokeWidth = 8f
                setPoints(listOf(
                    GeoPoint(pickupLat, pickupLon),
                    GeoPoint(if (volunteerLat != 0.0) volunteerLat else pickupLat,
                             if (volunteerLon != 0.0) volunteerLon else pickupLon),
                    GeoPoint(consumerLat, consumerLon)
                ))
            }
            mv.overlays.add(route)
            routeLine = route

            // Farm (pickup) marker
            if (pickupLat != 0.0 && pickupLon != 0.0) {
                val farmMarker = Marker(mv).apply {
                    position = GeoPoint(pickupLat, pickupLon)
                    title = "Farm (Pickup)"
                    snippet = "Order pickup location"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                mv.overlays.add(farmMarker)
            }

            // Consumer (destination) marker
            if (consumerLat != 0.0 && consumerLon != 0.0) {
                val consumerMarker = Marker(mv).apply {
                    position = GeoPoint(consumerLat, consumerLon)
                    title = "Customer (Destination)"
                    snippet = "Delivery destination"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                mv.overlays.add(consumerMarker)
            }

            // Volunteer marker (animated)
            val vLat = if (volunteerLat != 0.0) volunteerLat else pickupLat
            val vLon = if (volunteerLon != 0.0) volunteerLon else pickupLon
            if (vLat != 0.0 && vLon != 0.0) {
                val vm = Marker(mv).apply {
                    position = GeoPoint(vLat, vLon)
                    title = "Volunteer (You)"
                    snippet = "Current location"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                mv.overlays.add(vm)
                volunteerMarker = vm
            }

            // My location overlay (blue GPS dot)
            if (showMyLocation) {
                val myLocationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), mv)
                myLocationOverlay.enableMyLocation()
                mv.overlays.add(myLocationOverlay)
            }

            mapView = mv
            mv
        },
        update = { mv ->
            // Refresh map on recomposition
            mv.invalidate()
        }
    )
}

/**
 * Simple single-point map — shows user's current GPS location.
 * Used on the Home screen and checkout address step.
 */
@Composable
fun CurrentLocationMap(
    lat: Double,
    lon: Double,
    label: String = "Your Location",
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = ctx.packageName
            val mv = MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(15.0)
                if (lat != 0.0 && lon != 0.0) {
                    controller.setCenter(GeoPoint(lat, lon))
                } else {
                    // Default to India center
                    controller.setCenter(GeoPoint(20.5937, 78.9629))
                    controller.setZoom(5.0)
                }
            }
            // My location overlay
            val myLocOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), mv)
            myLocOverlay.enableMyLocation()
            mv.overlays.add(myLocOverlay)

            // Pin marker
            if (lat != 0.0 && lon != 0.0) {
                val marker = Marker(mv).apply {
                    position = GeoPoint(lat, lon)
                    title = label
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                mv.overlays.add(marker)
            }
            mv
        },
        update = { mv ->
            if (lat != 0.0 && lon != 0.0) {
                mv.controller.setCenter(GeoPoint(lat, lon))
                mv.invalidate()
            }
        }
    )
}

package com.example.myapplication

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

private val UmCentre = GeoPoint(UM_CENTRE_LAT, UM_CENTRE_LNG)

// MapTiler "Streets" map tiles (OpenStreetMap data). Free plan: no credit card,
// non-commercial use, 100,000 requests a month. The key comes from local.properties.
// Credit shown on the map: "© MapTiler © OpenStreetMap contributors" (MapTiler's logo is required on the free plan)
private class MapTilerTileSource(private val apiKey: String) : OnlineTileSourceBase(
    "MapTilerStreets", 0, 20, 256, ".png",
    arrayOf("https://api.maptiler.com/maps/streets-v2/256/")
) {
    // Builds e.g. https://api.maptiler.com/maps/streets-v2/256/16/51200/32000.png?key=...
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl +
            MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getX(pMapTileIndex) + "/" +
            MapTileIndex.getY(pMapTileIndex) +
            mImageFilenameEnding + "?key=" + apiKey
}

/**
 * A real OpenStreetMap of UM (free, no API key), with one pin per hazard report.
 * osmdroid is a classic Android View, so it is wrapped in AndroidView to use it in Compose.
 */
@Composable
fun CampusOsmMap(
    hazards: List<Hazard>,
    onPinClick: (String) -> Unit,
    recenterTrigger: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnPinClick by rememberUpdatedState(onPinClick)

    // Create the map once and keep it while this screen is shown
    val mapView = remember {
        // Map servers ask each app to identify itself with a clear name
        Configuration.getInstance().userAgentValue = "WeazardUMHazardApp/1.0 (WIA2007 student project)"
        MapView(context).apply {
            setTileSource(MapTilerTileSource(BuildConfig.MAPTILER_KEY))
            setMultiTouchControls(true)       // pinch to zoom
            controller.setZoom(16.5)
            controller.setCenter(UmCentre)
        }
    }

    // Start and stop the map with the screen, so it does not keep downloading in the background
    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // The recenter button increases recenterTrigger; move back to the campus centre each time
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) mapView.controller.animateTo(UmCentre)
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        // Runs again whenever the list of hazards changes: redraw all pins
        update = { map ->
            map.overlays.clear()
            hazards
                .groupBy { it.locationLabel }
                .forEach { (place, reports) ->
                    val base = CampusPlaceCoordinates[place]
                        ?.let { GeoPoint(it.first, it.second) } ?: UmCentre
                    reports.forEachIndexed { index, hazard ->
                        map.overlays.add(Marker(map).apply {
                            // Several reports at one place are nudged apart (about 10 m each)
                            position = GeoPoint(base.latitude, base.longitude + index * 0.0001)
                            title = hazard.category.label
                            icon = ContextCompat.getDrawable(context, pinIconFor(hazard.category))
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setOnMarkerClickListener { _, _ ->
                                currentOnPinClick(hazard.id)
                                true   // we show our own card, not osmdroid's pop-up
                            }
                        })
                    }
                }
            map.invalidate()
        }
    )
}

// Uses the pin icons exported from Figma. "Other" has no icon yet, so it reuses the flood pin.
fun pinIconFor(category: HazardCategory): Int = when (category) {
    HazardCategory.FLOOD -> R.drawable.flood_map_marker
    HazardCategory.DRAIN -> R.drawable.blocked_drain_map_marker
    HazardCategory.TREE -> R.drawable.fallen_tree
    HazardCategory.OTHER -> R.drawable.flood_map_marker
}

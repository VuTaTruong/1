package com.vutaride.app

import android.location.Location
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline

@Composable
fun RideMap(points: List<Location>, modifier: Modifier = Modifier) {
    AndroidView(modifier = modifier.fillMaxSize(), factory = { context ->
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
            if (points.isNotEmpty()) controller.setCenter(GeoPoint(points.last().latitude, points.last().longitude))
        }
    }, update = { map ->
        map.overlays.removeAll { it is Polyline }
        if (points.isNotEmpty()) {
            val line = Polyline().apply {
                setPoints(points.map { GeoPoint(it.latitude, it.longitude) })
                width = 8f
            }
            map.overlays.add(line)
            map.controller.setCenter(GeoPoint(points.last().latitude, points.last().longitude))
        }
        map.invalidate()
    })
}

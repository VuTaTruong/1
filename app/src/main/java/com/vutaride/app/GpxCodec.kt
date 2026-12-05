package com.vutaride.app

import android.location.Location
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** GPX 1.1 import/export. Keeps coordinates, elevation and timestamp when present. */
object GpxCodec {
    fun read(input: InputStream): List<Location> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(input, "UTF-8")
        val result = mutableListOf<Location>()
        var current: Location? = null
        var tag = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.lowercase(Locale.ROOT)
                    if (tag == "trkpt" || tag == "rtept" || tag == "wpt") {
                        val lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                        val lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                        if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                            current = Location("gpx").apply { latitude = lat; longitude = lon }
                        }
                    }
                }
                XmlPullParser.TEXT -> when (tag) {
                    "ele" -> parser.text.trim().toDoubleOrNull()?.let { current?.altitude = it }
                    "time" -> try { current?.time = javax.xml.datatype.DatatypeFactory.newInstance().newXMLGregorianCalendar(parser.text.trim()).toGregorianCalendar().timeInMillis } catch (_: Exception) { }
                }
                XmlPullParser.END_TAG -> if (parser.name.equals("trkpt", true) || parser.name.equals("rtept", true) || parser.name.equals("wpt", true)) {
                    current?.let { result.add(it) }; current = null
                }
            }
            event = parser.next()
        }
        return result
    }

    fun write(points: List<Location>, output: OutputStream) {
        val date = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        output.bufferedWriter(Charsets.UTF_8).use { w ->
            w.appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            w.appendLine("<gpx version=\"1.1\" creator=\"VutaRide\" xmlns=\"http://www.topografix.com/GPX/1/1\">")
            w.appendLine("  <trk><name>VutaRide activity</name><trkseg>")
            points.forEach { pt ->
                w.append("    <trkpt lat=\"${pt.latitude}\" lon=\"${pt.longitude}\">")
                if (pt.hasAltitude()) w.append("<ele>${pt.altitude}</ele>")
                if (pt.time > 0) w.append("<time>${date.format(Date(pt.time))}</time>")
                w.appendLine("</trkpt>")
            }
            w.appendLine("  </trkseg></trk>")
            w.appendLine("</gpx>")
        }
    }
}

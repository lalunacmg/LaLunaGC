package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextMuted
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

private const val DEFAULT_MAP_LAT = 14.5995
private const val DEFAULT_MAP_LNG = 120.9842

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentDeviceLocation(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

    // Try fresh single update first, falling back to best last known location
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    ).filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

    val activeProvider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }

    val freshLocation = if (activeProvider != null) {
        withTimeoutOrNull(5500L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { lm.removeUpdates(this) }
                        if (cont.isActive) cont.resume(location)
                    }

                    @Deprecated("Deprecated in Android API")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }
                try {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
                cont.invokeOnCancellation {
                    runCatching { lm.removeUpdates(listener) }
                }
            }
        }
    } else {
        null
    }

    if (freshLocation != null) {
        return freshLocation.latitude to freshLocation.longitude
    }

    val bestLast = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    ).mapNotNull { provider ->
        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time }

    return bestLast?.let { it.latitude to it.longitude }
}

@Suppress("DEPRECATION")
suspend fun reverseGeocodeCoordinates(context: Context, lat: Double, lng: Double): String? =
    withContext(Dispatchers.IO) {
        // 1. Android Geocoder
        val geocoderResult = runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<android.location.Address>?> { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }
            } else {
                geocoder.getFromLocation(lat, lng, 1)
            }
            val addr = addresses?.firstOrNull() ?: return@runCatching null
            val parts = listOfNotNull(
                addr.featureName?.takeIf { it.isNotBlank() && it != addr.thoroughfare },
                addr.thoroughfare,
                addr.subLocality,
                addr.locality,
                addr.adminArea
            ).distinct()
            parts.joinToString(", ").ifBlank { addr.getAddressLine(0) }
        }.getOrNull()

        if (!geocoderResult.isNullOrBlank()) return@withContext geocoderResult

        // 2. OpenStreetMap Nominatim HTTPS fallback
        runCatching {
            val urlStr = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.6f&lon=%.6f",
                lat,
                lng
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "LaLunaCafeAndroid/1.0")
            }
            conn.inputStream.bufferedReader().use { reader ->
                val json = JSONObject(reader.readText())
                json.optString("display_name").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

@Suppress("DEPRECATION")
suspend fun forwardGeocodeQuery(context: Context, query: String): Triple<Double, Double, String>? =
    withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext null

        // 1. OpenStreetMap Nominatim search
        val nominatim = runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val urlStr = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=$encoded"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "LaLunaCafeAndroid/1.0")
            }
            conn.inputStream.bufferedReader().use { reader ->
                val arr = JSONArray(reader.readText())
                if (arr.length() > 0) {
                    val obj = arr.getJSONObject(0)
                    val lat = obj.getDouble("lat")
                    val lon = obj.getDouble("lon")
                    val name = obj.optString("display_name").ifBlank { clean }
                    Triple(lat, lon, name)
                } else {
                    null
                }
            }
        }.getOrNull()
        if (nominatim != null) return@withContext nominatim

        // 2. Android Geocoder fallback
        runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val geocoder = Geocoder(context, Locale.getDefault())
            val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<android.location.Address>?> { cont ->
                    geocoder.getFromLocationName(clean, 1) { res ->
                        if (cont.isActive) cont.resume(res)
                    }
                }
            } else {
                geocoder.getFromLocationName(clean, 1)
            }
            val addr = list?.firstOrNull() ?: return@runCatching null
            val label = addr.getAddressLine(0)?.ifBlank { clean } ?: clean
            Triple(addr.latitude, addr.longitude, label)
        }.getOrNull()
    }

private class MapPinBridge(
    private val onPinMoved: (Double, Double) -> Unit
) {
    @JavascriptInterface
    fun onLocationSelected(lat: Double, lng: Double) {
        onPinMoved(lat, lng)
    }
}

private fun buildLeafletMapHtml(initialLat: Double, initialLng: Double): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { margin: 0; padding: 0; width: 100%; height: 100%; background: #16161a; }
            .leaflet-control-attribution { font-size: 9px; opacity: 0.7; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var map = L.map('map', { zoomControl: true }).setView([$initialLat, $initialLng], 15);
            L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
              maxZoom: 19,
              attribution: '&copy; OpenStreetMap'
            }).addTo(map);

            var marker = L.marker([$initialLat, $initialLng], { draggable: true }).addTo(map);

            function notify(lat, lng) {
              if (window.AndroidPinBridge) {
                window.AndroidPinBridge.onLocationSelected(lat, lng);
              }
            }

            marker.on('dragend', function(e) {
              var pos = marker.getLatLng();
              notify(pos.lat, pos.lng);
            });

            map.on('click', function(e) {
              marker.setLatLng(e.latlng);
              notify(e.latlng.lat, e.latlng.lng);
            });

            window.setMapPin = function(lat, lng, zoom) {
              marker.setLatLng([lat, lng]);
              map.setView([lat, lng], zoom || 16, { animate: true });
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}

@Composable
fun DeliveryMapPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    initialAddress: String,
    onDismiss: () -> Unit,
    onConfirmLocation: (lat: Double, lng: Double, address: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pinLat by remember { mutableDoubleStateOf(initialLat ?: DEFAULT_MAP_LAT) }
    var pinLng by remember { mutableDoubleStateOf(initialLng ?: DEFAULT_MAP_LNG) }
    var resolvedAddress by remember { mutableStateOf(initialAddress) }
    var searchText by remember { mutableStateOf("") }
    var isResolving by remember { mutableStateOf(false) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun updateMapPinAndGeocode(lat: Double, lng: Double, presetAddress: String? = null) {
        pinLat = lat
        pinLng = lng
        webViewRef?.post {
            webViewRef?.evaluateJavascript("window.setMapPin($lat, $lng, 16);", null)
        }
        if (!presetAddress.isNullOrBlank()) {
            resolvedAddress = presetAddress
            statusMessage = null
        } else {
            scope.launch {
                isResolving = true
                try {
                    val found = reverseGeocodeCoordinates(context, lat, lng)
                    resolvedAddress = found ?: String.format(Locale.US, "Pinned Location (%.5f, %.5f)", lat, lng)
                    statusMessage = null
                } finally {
                    isResolving = false
                }
            }
        }
    }

    fun triggerGpsPin() {
        if (isLocatingGps) return
        scope.launch {
            isLocatingGps = true
            statusMessage = "Detecting your GPS location…"
            val coords = try {
                fetchCurrentDeviceLocation(context)
            } finally {
                isLocatingGps = false
            }
            if (coords != null) {
                updateMapPinAndGeocode(coords.first, coords.second)
            } else {
                statusMessage = "Unable to detect GPS right now. Tap the map or search an address."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsPin()
        } else {
            statusMessage = "Location permission denied. Tap anywhere on the map to pin manually."
        }
    }

    // If user didn't have a pin yet and already granted permission, auto-center on GPS
    LaunchedEffect(Unit) {
        if (initialLat == null && initialLng == null) {
            if (hasLocationPermission(context)) {
                triggerGpsPin()
            } else if (initialAddress.isBlank()) {
                val found = reverseGeocodeCoordinates(context, pinLat, pinLng)
                if (!found.isNullOrBlank()) resolvedAddress = found
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 640.dp)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = LunaCard,
            border = BorderStroke(1.dp, LunaBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LunaSurfaceDark)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PIN DELIVERY LOCATION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = LunaOrangeLight
                        )
                        Text(
                            text = "Tap map or drag pin to exact spot",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = LunaTextSecondary
                        )
                    }
                }

                // Search Address Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = {
                            Text(
                                text = "Search street, barangay, landmark…",
                                style = MaterialTheme.typography.bodySmall,
                                color = LunaTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_search_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LunaOrange,
                            unfocusedBorderColor = LunaBorder,
                            focusedContainerColor = LunaSurfaceDark,
                            unfocusedContainerColor = LunaSurfaceDark,
                            focusedTextColor = LunaTextPrimary,
                            unfocusedTextColor = LunaTextPrimary
                        )
                    )

                    Button(
                        onClick = {
                            val q = searchText.trim()
                            if (q.isNotEmpty()) {
                                scope.launch {
                                    isResolving = true
                                    statusMessage = "Searching \"$q\"…"
                                    val found = try {
                                        forwardGeocodeQuery(context, q)
                                    } finally {
                                        isResolving = false
                                    }
                                    if (found != null) {
                                        updateMapPinAndGeocode(found.first, found.second, found.third)
                                    } else {
                                        statusMessage = "Location not found. Try tapping directly on the map."
                                    }
                                }
                            }
                        },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunaCardElevated,
                            contentColor = LunaOrangeLight
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Find on map",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Interactive OpenStreetMap WebView
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(LunaSurfaceDark)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = true
                                }
                                addJavascriptInterface(
                                    MapPinBridge { lat, lng ->
                                        post {
                                            pinLat = lat
                                            pinLng = lng
                                            scope.launch {
                                                isResolving = true
                                                try {
                                                    val found = reverseGeocodeCoordinates(context, lat, lng)
                                                    resolvedAddress = found ?: String.format(
                                                        Locale.US,
                                                        "Pinned Location (%.5f, %.5f)",
                                                        lat,
                                                        lng
                                                    )
                                                    statusMessage = null
                                                } finally {
                                                    isResolving = false
                                                }
                                            }
                                        }
                                    },
                                    "AndroidPinBridge"
                                )
                                loadDataWithBaseURL(
                                    "https://openstreetmap.org",
                                    buildLeafletMapHtml(pinLat, pinLng),
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        }
                    )

                    // Pin Current GPS Location Floating Button
                    Surface(
                        onClick = {
                            if (hasLocationPermission(context)) {
                                triggerGpsPin()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .testTag("map_gps_fab"),
                        shape = CircleShape,
                        color = LunaOrange,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isLocatingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Pin My Current Location",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "MY GPS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Selected Location Summary + Confirm CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LunaSurfaceDark,
                        border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = LunaEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusMessage
                                        ?: if (isResolving) "Resolving street address…"
                                        else resolvedAddress.ifBlank {
                                            String.format(Locale.US, "Pinned Location (%.5f, %.5f)", pinLat, pinLng)
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = String.format(Locale.US, "Pin: %.5f, %.5f", pinLat, pinLng),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LunaEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val finalAddr = resolvedAddress.trim().ifBlank {
                                String.format(Locale.US, "Pinned Location (%.5f, %.5f)", pinLat, pinLng)
                            }
                            onConfirmLocation(pinLat, pinLng, finalAddr)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_map_pin_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunaOrange,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "CONFIRM PINNED LOCATION",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}


package br.com.motoboy.entregas

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class MapActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var db: DeliveryDb
    private lateinit var locationManager: LocationManager

    private val permissionCode = 100
    private var mapReady = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (mapReady) {
                val javascript =
                    "setMyLocation(${location.latitude},${location.longitude})"
                webView.evaluateJavascript(javascript, null)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = DeliveryDb(this)
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString =
                settings.userAgentString + " MotoboyEntregas/1.0"

            webViewClient = object : WebViewClient() {

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false

                    if (url.startsWith("https://www.google.com/maps")) {
                        openGoogleMaps(url)
                        return true
                    }

                    return false
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    mapReady = true
                    loadDeliveries()
                    startGps()
                }
            }
        }

        setContentView(webView)

        webView.loadDataWithBaseURL(
            "https://motoboy.local/",
            mapHtml(),
            "text/html",
            "UTF-8",
            null
        )
    }

    private fun loadDeliveries() {
        val array = JSONArray()

        db.all(false).forEach { delivery ->
            val item = JSONObject().apply {
                put("id", delivery.id)
                put("order", delivery.orderNumber)
                put("source", delivery.source)
                put("address", delivery.address)
            }

            array.put(item)
        }

        webView.evaluateJavascript(
            "loadDeliveries($array)",
            null
        )
    }

    private fun startGps() {
        if (
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                permissionCode
            )
            return
        }

        try {
            val providers = locationManager.getProviders(true)

            for (provider in providers) {
                val lastLocation =
                    locationManager.getLastKnownLocation(provider)

                if (lastLocation != null) {
                    locationListener.onLocationChanged(lastLocation)
                }

                locationManager.requestLocationUpdates(
                    provider,
                    5000L,
                    10f,
                    locationListener
                )
            }

        } catch (e: SecurityException) {
            Toast.makeText(
                this,
                "Não foi possível acessar o GPS.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == permissionCode) {
            if (grantResults.any {
                    it == PackageManager.PERMISSION_GRANTED
                }) {
                startGps()
            } else {
                Toast.makeText(
                    this,
                    "O mapa funcionará sem mostrar sua localização.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun openGoogleMaps(url: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Não foi possível abrir o Google Maps.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun mapHtml(): String {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport"
                    content="width=device-width, initial-scale=1.0">

                <link rel="stylesheet"
                    href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>

                <script
                    src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js">
                </script>

                <style>
                    html, body, #map {
                        height: 100%;
                        width: 100%;
                        margin: 0;
                        padding: 0;
                        background: #111827;
                    }

                    .info {
                        font-family: Arial;
                        font-size: 14px;
                    }

                    .number {
                        color: white;
                        font-weight: bold;
                        font-size: 15px;
                        text-align: center;
                        line-height: 30px;
                    }
                </style>
            </head>

            <body>
                <div id="map"></div>

                <script>
                    var map = L.map('map').setView([-15.78, -47.9], 4);

                    L.tileLayer(
                        'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                        {
                            maxZoom: 19,
                            attribution: '&copy; OpenStreetMap'
                        }
                    ).addTo(map);

                    var myMarker = null;
                    var markers = [];

                    function setMyLocation(lat, lon) {
                        var position = [lat, lon];

                        if (myMarker) {
                            myMarker.setLatLng(position);
                        } else {
                            myMarker = L.circleMarker(position, {
                                radius: 9,
                                color: '#ffffff',
                                weight: 3,
                                fillColor: '#2563eb',
                                fillOpacity: 1
                            }).addTo(map);

                            myMarker.bindPopup('Minha localização');
                        }

                        map.setView(position, 14);
                    }

                    function loadDeliveries(deliveries) {
                        markers.forEach(function(marker) {
                            map.removeLayer(marker);
                        });

                        markers = [];

                        if (deliveries.length === 0) {
                            return;
                        }

                        deliveries.forEach(function(item, index) {
                            setTimeout(function() {
                                findAddress(item, index);
                            }, index * 1200);
                        });
                    }

                    function findAddress(item, index) {
                        var query = encodeURIComponent(item.address);

                        fetch(
                            'https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q='
                            + query,
                            {
                                headers: {
                                    'Accept': 'application/json'
                                }
                            }
                        )
                        .then(function(response) {
                            if (!response.ok) {
                                throw new Error('Falha na busca');
                            }

                            return response.json();
                        })
                        .then(function(results) {
                            if (!results.length) {
                                return;
                            }

                            var lat = parseFloat(results[0].lat);
                            var lon = parseFloat(results[0].lon);

                            var color = item.source === 'iFood'
                                ? '#f97316'
                                : '#16a34a';

                            var icon = L.divIcon({
                                className: '',
                                html:
                                    '<div style="background:' + color +
                                    ';width:30px;height:30px;border-radius:50%;' +
                                    'border:2px solid white">' +
                                    '<div class="number">' + (index + 1) +
                                    '</div></div>',
                                iconSize: [34, 34],
                                iconAnchor: [17, 17]
                            });

                            var marker = L.marker([lat, lon], {
                                icon: icon
                            }).addTo(map);

                            var destination = encodeURIComponent(item.address);

                            var googleUrl =
                                'https://www.google.com/maps/dir/?api=1' +
                                '&destination=' + destination +
                                '&travelmode=two-wheeler';

                            marker.bindPopup(
                                '<div class="info"><b>Comanda ' +
                                item.order + '</b><br>' +
                                item.source + '<br>' +
                                item.address +
                                '<br><br><a href="' + googleUrl +
                                '">ABRIR NO GOOGLE MAPS - MOTO</a></div>'
                            );

                            markers.push(marker);
                        })
                        .catch(function(error) {
                            console.log(
                                'Erro ao localizar endereço:',
                                error
                            );
                        });
                    }
                </script>
            </body>
            </html>
        """.trimIndent()
    }

    override fun onDestroy() {
        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {
        }

        webView.destroy()
        db.close()

        super.onDestroy()
    }
}

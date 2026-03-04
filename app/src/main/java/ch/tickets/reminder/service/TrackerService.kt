package ch.tickets.reminder.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import ch.tickets.reminder.MainActivity
import ch.tickets.reminder.bluetooth.SbbBeaconScanner
import ch.tickets.reminder.data.NotificationPreferences
import ch.tickets.reminder.location.LocationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import ch.tickets.reminder.util.DebugLogger
import java.util.concurrent.TimeUnit

class TrackerService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private lateinit var locationHelper: LocationHelper
    private lateinit var beaconScanner: SbbBeaconScanner
    private lateinit var alertManager: AlertManager
    private lateinit var preferences: NotificationPreferences
    private lateinit var stateMachine: TravelStateMachine

    // Shared OkHttpClient (reuse connections)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // Config
    private val LOCATION_POLL_INTERVAL_MS = 60000L // 1 minute
    private val TRAIN_SLEEP_INTERVAL_MS = 600000L // 10 minutes
    private val TRAIN_LOST_THRESHOLD_MS = 300000L // 5 minutes

    private var lastBeaconTimeMs = 0L

    companion object {
        private const val CHANNEL_ID = "TrackerServiceChannel"
        private const val NOTIFICATION_ID = 1
        const val DEFAULT_STATION_RADIUS_METERS = 500

        @Volatile
        var isServiceRunning = false
        var mockLocationLat: Double? = null
        var mockLocationLng: Double? = null
        var mockBeaconTriggered = false
        var forceScanBeacons = false

        // Configurable settings
        var stationRadiusMeters: Int = DEFAULT_STATION_RADIUS_METERS

        val currentLocationFlow = MutableStateFlow("Unbekannt")
        val nearbyStationsFlow = MutableStateFlow<List<String>>(emptyList())
        val currentStateFlow = MutableStateFlow(TravelState.IDLE)
    }

    override fun onCreate() {
        super.onCreate()
        locationHelper = LocationHelper(this)
        beaconScanner = SbbBeaconScanner(this)
        alertManager = AlertManager(this)
        preferences = NotificationPreferences(this)

        stateMachine = TravelStateMachine { newState ->
            currentStateFlow.value = newState
            updateForegroundNotification(newState)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_SERVICE") {
            stopForegroundService()
            return START_NOT_STICKY
        }

        startForegroundService()
        startTrackingLoop()

        return START_STICKY
    }

    private fun startForegroundService() {
        createNotificationChannel()
        val notification = createNotification(stateMachine.currentState)
        startForeground(NOTIFICATION_ID, notification)
        isServiceRunning = true
        DebugLogger.log("Service gestartet")
    }

    private fun stopForegroundService() {
        beaconScanner.stopScanning()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        isServiceRunning = false
        currentStateFlow.value = TravelState.IDLE
        DebugLogger.log("Service gestoppt")
        mockLocationLat = null
        mockLocationLng = null
        mockBeaconTriggered = false
        forceScanBeacons = false
    }

    private fun createNotification(state: TravelState): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, TrackerService::class.java).apply {
            action = "STOP_SERVICE"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val stateText = when (state) {
            TravelState.IDLE -> "Suche nach Haltestellen..."
            TravelState.AT_STATION -> "An Haltestelle - Suche nach Zug..."
            TravelState.IN_TRAIN -> "Im Zug - Ticket nicht vergessen!"
            TravelState.LEFT_TRAIN -> "Zug verlassen"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("KeiBuess aktiv")
            .setContentText(stateText)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stoppen", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateForegroundNotification(state: TravelState) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, createNotification(state))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Tracking Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun startTrackingLoop() {
        serviceScope.launch {
            while (serviceScope.isActive) {
                when (stateMachine.currentState) {
                    TravelState.IDLE -> handleIdleState()
                    TravelState.AT_STATION -> handleAtStationState()
                    TravelState.IN_TRAIN -> handleInTrainState()
                    TravelState.LEFT_TRAIN -> handleLeftTrainState()
                }
            }
        }
    }

    private suspend fun handleIdleState() {
        if (forceScanBeacons) {
            DebugLogger.log("Beacon-Scan erzwungen im IDLE-Modus")
            stateMachine.transitionTo(TravelState.AT_STATION)
            return
        }

        // Get location ONCE (fix: was calling getCurrentLocation() twice)
        val location = locationHelper.getCurrentLocation()
        val lat = mockLocationLat ?: location?.latitude
        val lng = mockLocationLng ?: location?.longitude

        if (lat != null && lng != null) {
            currentLocationFlow.value = "Lat: %.5f, Lng: %.5f".format(lat, lng)
        } else {
            currentLocationFlow.value = "Unbekannt"
        }

        if (lat == null || lng == null) {
            DebugLogger.log("Idle: Kein Standort verfuegbar.", DebugLogger.Category.LOCATION)
        } else {
            DebugLogger.log("Idle: Pruefe Haltestellen bei lat=$lat, lng=$lng", DebugLogger.Category.LOCATION)
            val isAtStation = checkOpenTransportApi(lat, lng)
            if (isAtStation) {
                DebugLogger.log("Transition: IDLE -> AT_STATION")
                stateMachine.transitionTo(TravelState.AT_STATION)
                return
            } else {
                DebugLogger.log("Idle: Keine Haltestelle in der Naehe. Naechste Pruefung in 1 Min.")
            }
        }

        // Wait for next poll interval (no aggressive 1-second API hammering)
        delay(LOCATION_POLL_INTERVAL_MS)
    }

    private suspend fun handleAtStationState() {
        DebugLogger.log("Status: AT_STATION. Starte Beacon-Scanner...")
        beaconScanner.startScanning {
            DebugLogger.log("SBB BEACON ERKANNT!", DebugLogger.Category.BLUETOOTH)
            if (stateMachine.currentState == TravelState.AT_STATION) {
                stateMachine.transitionTo(TravelState.IN_TRAIN)
            }
            lastBeaconTimeMs = System.currentTimeMillis()
        }

        var checkLimit = LOCATION_POLL_INTERVAL_MS / 1000
        while (checkLimit > 0 && stateMachine.currentState == TravelState.AT_STATION) {
            if (mockBeaconTriggered) {
                DebugLogger.log("Manueller Beacon-Trigger!", DebugLogger.Category.BLUETOOTH)
                mockBeaconTriggered = false
                if (stateMachine.currentState == TravelState.AT_STATION) {
                    stateMachine.transitionTo(TravelState.IN_TRAIN)
                }
                lastBeaconTimeMs = System.currentTimeMillis()
                return
            }
            delay(1000)
            checkLimit--
        }

        // Skip location check if forcibly scanning
        if (forceScanBeacons) return

        // Check if we left the station without boarding (single location fetch)
        val location = locationHelper.getCurrentLocation()
        val lat = mockLocationLat ?: location?.latitude
        val lng = mockLocationLng ?: location?.longitude

        if (lat != null && lng != null) {
            currentLocationFlow.value = "Lat: %.5f, Lng: %.5f".format(lat, lng)
            DebugLogger.log("AtStation: Pruefe ob noch an Haltestelle (lat=$lat, lng=$lng)", DebugLogger.Category.LOCATION)
            if (!checkOpenTransportApi(lat, lng)) {
                DebugLogger.log("AtStation -> Haltestelle verlassen. Zurueck zu IDLE.")
                beaconScanner.stopScanning()
                stateMachine.transitionTo(TravelState.IDLE)
            }
        }
    }

    private suspend fun handleInTrainState() {
        DebugLogger.log("Status: IN_TRAIN. Stoppe Scanner zum Batterie-Sparen.")
        beaconScanner.stopScanning()

        // Trigger alert based on preferences
        val alertType = preferences.alertTypeFlow.first()
        DebugLogger.log("Alarm ausgeloest! Typ: ${alertType.name}")
        alertManager.triggerAlert(alertType)

        DebugLogger.log("Schlafe 10 Minuten um Spam zu verhindern...")
        delay(if (forceScanBeacons) 10000 else TRAIN_SLEEP_INTERVAL_MS)

        DebugLogger.log("Pruefe ob noch im Zug...")
        beaconScanner.startScanning {
            lastBeaconTimeMs = System.currentTimeMillis()
        }

        // Check if we lost the beacon
        while (serviceScope.isActive && stateMachine.currentState == TravelState.IN_TRAIN) {
            delay(5000)
            val timeSinceLastBeacon = System.currentTimeMillis() - lastBeaconTimeMs
            if (timeSinceLastBeacon > if (forceScanBeacons) 15000L else TRAIN_LOST_THRESHOLD_MS) {
                DebugLogger.log("Zug-Beacon verloren. Ausgestiegen.")
                beaconScanner.stopScanning()
                stateMachine.transitionTo(TravelState.LEFT_TRAIN)
            }
        }
    }

    private suspend fun handleLeftTrainState() {
        alertManager.notifyCheckout()

        mockLocationLat = null
        mockLocationLng = null
        mockBeaconTriggered = false

        stateMachine.transitionTo(TravelState.IDLE)
    }

    private fun checkOpenTransportApi(lat: Double, lng: Double): Boolean {
        return try {
            val request = Request.Builder()
                .url("https://transport.opendata.ch/v1/locations?x=$lat&y=$lng&type=station")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    DebugLogger.log("API HTTP ${response.code}", DebugLogger.Category.LOCATION)
                    return false
                }
                val body = response.body?.string() ?: return false
                val json = JSONObject(body)
                val stations = json.optJSONArray("stations") ?: return false

                val foundStations = mutableListOf<String>()
                var hasNearbyStation = false

                for (i in 0 until stations.length()) {
                    val stationItem = stations.getJSONObject(i)
                    val id = stationItem.optString("id", "")
                    val name = stationItem.optString("name", "")

                    if (id.isNotEmpty() && id != "null" && stationItem.optString("type") == "station") {
                        // Parse distance and check against configured radius
                        val distanceStr = stationItem.optString("distance", "")
                        val distance = distanceStr.toDoubleOrNull()
                        val distanceDisplay = if (distance != null) "${distance.toInt()}m" else "?"

                        foundStations.add("$name ($distanceDisplay)")

                        // Check if within configured radius
                        if (distance != null && distance <= stationRadiusMeters) {
                            hasNearbyStation = true
                        }
                    }
                }

                nearbyStationsFlow.value = foundStations.take(5)

                if (hasNearbyStation) {
                    DebugLogger.log("API: Haltestelle in Reichweite -> ${foundStations.first()}", DebugLogger.Category.LOCATION)
                    return true
                }

                if (foundStations.isNotEmpty()) {
                    DebugLogger.log("API: Haltestellen gefunden, aber ausserhalb Radius (${stationRadiusMeters}m): ${foundStations.first()}", DebugLogger.Category.LOCATION)
                } else {
                    DebugLogger.log("API: Keine Haltestellen gefunden.", DebugLogger.Category.LOCATION)
                }
                return false
            }
        } catch (e: Exception) {
            Log.e("TrackerService", "API Request Failed", e)
            DebugLogger.log("API Fehler: ${e.message}", DebugLogger.Category.LOCATION)
            return false
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        beaconScanner.stopScanning()
    }
}

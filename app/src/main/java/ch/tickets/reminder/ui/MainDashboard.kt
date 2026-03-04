package ch.tickets.reminder.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.tickets.reminder.service.TrackerService
import ch.tickets.reminder.service.TravelState
import ch.tickets.reminder.ui.theme.*
import ch.tickets.reminder.util.DebugLogger
import ch.tickets.reminder.util.DebugLogger.Category

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(
    onNavigateToSettings: () -> Unit,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit
) {
    var isTracking by remember { mutableStateOf(TrackerService.isServiceRunning) }
    val allLogs by DebugLogger.logs.collectAsState()
    val currentLocation by TrackerService.currentLocationFlow.collectAsState()
    val nearbyStations by TrackerService.nearbyStationsFlow.collectAsState()
    val currentState by TrackerService.currentStateFlow.collectAsState()

    var showDebugSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "KeiBuess",
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "v${ch.tickets.reminder.BuildConfig.VERSION_NAME}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Einstellungen")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            // State Hero Card
            item {
                StateHeroCard(
                    currentState = currentState,
                    isTracking = isTracking
                )
            }

            // Big Start/Stop Button
            item {
                TrackingButton(
                    isTracking = isTracking,
                    onToggle = {
                        if (isTracking) {
                            onStopTracking()
                            DebugLogger.log("Tracking gestoppt")
                        } else {
                            onStartTracking()
                            DebugLogger.log("Tracking gestartet")
                        }
                        isTracking = !isTracking
                    }
                )
            }

            // Location Card
            item {
                LocationCard(
                    currentLocation = currentLocation,
                    nearbyStations = nearbyStations,
                    isTracking = isTracking
                )
            }

            // Debug Log Toggle
            item {
                OutlinedButton(
                    onClick = { showDebugSheet = !showDebugSheet },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (showDebugSheet) "Log ausblenden" else "Debug-Log anzeigen")
                }
            }

            // Debug Logs (collapsible)
            if (showDebugSheet) {
                item {
                    DebugLogCard(logs = allLogs)
                }
            }

            // Bottom spacer
            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun StateHeroCard(currentState: TravelState, isTracking: Boolean) {
    val stateColor by animateColorAsState(
        when {
            !isTracking -> MaterialTheme.colorScheme.outline
            currentState == TravelState.IDLE -> SoftBlue
            currentState == TravelState.AT_STATION -> AccentGold
            currentState == TravelState.IN_TRAIN -> CoralPink
            currentState == TravelState.LEFT_TRAIN -> SuccessGreen
            else -> MaterialTheme.colorScheme.outline
        },
        label = "stateColor"
    )

    val stateEmoji = when {
        !isTracking -> "..."
        currentState == TravelState.IDLE -> "..."
        currentState == TravelState.AT_STATION -> "..."
        currentState == TravelState.IN_TRAIN -> "..."
        currentState == TravelState.LEFT_TRAIN -> "..."
        else -> "..."
    }

    val stateTitle = when {
        !isTracking -> "Inaktiv"
        currentState == TravelState.IDLE -> "Suche Haltestellen"
        currentState == TravelState.AT_STATION -> "An Haltestelle"
        currentState == TravelState.IN_TRAIN -> "Im Zug!"
        currentState == TravelState.LEFT_TRAIN -> "Ausgestiegen"
        else -> "Unbekannt"
    }

    val stateSubtitle = when {
        !isTracking -> "Starte das Tracking um Erinnerungen zu erhalten"
        currentState == TravelState.IDLE -> "GPS-Standort wird alle 60 Sekunden geprueft"
        currentState == TravelState.AT_STATION -> "Bluetooth Beacon-Scanner aktiv"
        currentState == TravelState.IN_TRAIN -> "Vergiss dein Ticket nicht!"
        currentState == TravelState.LEFT_TRAIN -> "Hast du ausgecheckt?"
        else -> ""
    }

    // Pulse animation for active states
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isTracking && currentState == TravelState.IN_TRAIN) 1.05f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(pulseScale),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = stateColor.copy(alpha = 0.12f)
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Large state emoji
            Text(
                text = stateEmoji,
                fontSize = 56.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stateTitle,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = stateColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stateSubtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TrackingButton(isTracking: Boolean, onToggle: () -> Unit) {
    val bgColor by animateColorAsState(
        if (isTracking) CoralPink else SuccessGreen,
        label = "buttonColor"
    )

    Button(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bgColor)
    ) {
        Icon(
            if (isTracking) Icons.Default.Close else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isTracking) "Tracking stoppen" else "Tracking starten",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LocationCard(
    currentLocation: String,
    nearbyStations: List<String>,
    isTracking: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SoftBlue.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("...", fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "Standort",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isTracking) currentLocation else "Tracking nicht aktiv",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (nearbyStations.isNotEmpty() && isTracking) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AccentGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("...", fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Haltestellen in der Naehe",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                nearbyStations.forEach { station ->
                    Row(
                        modifier = Modifier.padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AccentGold)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(station, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugLogCard(logs: List<DebugLogger.LogEntry>) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Alle", "Allgemein", "Standort", "Bluetooth")

    val filteredLogs = remember(logs, selectedTab) {
        when (selectedTab) {
            1 -> logs.filter { it.category == Category.GENERAL }
            2 -> logs.filter { it.category == Category.LOCATION }
            3 -> logs.filter { it.category == Category.BLUETOOTH }
            else -> logs
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Debug Log", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                TextButton(onClick = { DebugLogger.clear() }) {
                    Text("Leeren", color = CoralPink)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        onClick = { selectedTab = index },
                        selected = selectedTab == index,
                        label = { Text(title, fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Log entries (max height to avoid infinite scroll in LazyColumn)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp)
            ) {
                if (filteredLogs.isEmpty()) {
                    Text(
                        "Noch keine Log-Eintraege",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    filteredLogs.take(50).forEach { logEntry ->
                        val catColor = when (logEntry.category) {
                            Category.LOCATION -> SoftBlue
                            Category.BLUETOOTH -> AccentGold
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                "[${logEntry.timestamp}]",
                                fontSize = 10.sp,
                                color = catColor,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                logEntry.message,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

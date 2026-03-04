package ch.tickets.reminder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.tickets.reminder.data.AlertType
import ch.tickets.reminder.data.NotificationPreferences
import ch.tickets.reminder.service.TrackerService
import ch.tickets.reminder.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val preferences = remember { NotificationPreferences(context) }

    val currentAlert by preferences.alertTypeFlow.collectAsState(initial = AlertType.LOUD_RING)

    var stationRadius by remember { mutableStateOf(TrackerService.stationRadiusMeters.toFloat()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurueck")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Alert Type Section
            SectionHeader(title = "Benachrichtigungstyp", subtitle = "Wie wirst du erinnert?")

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .padding(8.dp)
                        .selectableGroup()
                ) {
                    AlertOption(
                        icon = "...",
                        text = "Lauter Alarm",
                        description = "Wecker-Ton mit hoher Prioritaet",
                        selected = currentAlert == AlertType.LOUD_RING,
                        onClick = {
                            coroutineScope.launch { preferences.saveAlertType(AlertType.LOUD_RING) }
                        }
                    )
                    AlertOption(
                        icon = "...",
                        text = "Push-Benachrichtigung",
                        description = "Standard Benachrichtigung",
                        selected = currentAlert == AlertType.PUSH_NOTIFICATION,
                        onClick = {
                            coroutineScope.launch { preferences.saveAlertType(AlertType.PUSH_NOTIFICATION) }
                        }
                    )
                    AlertOption(
                        icon = "...",
                        text = "Nur Vibration",
                        description = "Vibriert 3x kurz",
                        selected = currentAlert == AlertType.VIBRATE_ONLY,
                        onClick = {
                            coroutineScope.launch { preferences.saveAlertType(AlertType.VIBRATE_ONLY) }
                        }
                    )
                    AlertOption(
                        icon = "...",
                        text = "Ticket-App oeffnen",
                        description = "Oeffnet SBB oder Fairtiq automatisch",
                        selected = currentAlert == AlertType.AUTO_OPEN_APP,
                        onClick = {
                            coroutineScope.launch { preferences.saveAlertType(AlertType.AUTO_OPEN_APP) }
                        }
                    )
                }
            }

            // Station Radius Section
            SectionHeader(title = "Erkennungsradius", subtitle = "Wie nah musst du an einer Haltestelle sein?")

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Haltestellenradius", fontWeight = FontWeight.Medium)
                        Text(
                            "${stationRadius.toInt()}m",
                            fontWeight = FontWeight.Bold,
                            color = SoftBlue,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = stationRadius,
                        onValueChange = {
                            stationRadius = it
                            TrackerService.stationRadiusMeters = it.toInt()
                        },
                        valueRange = 100f..2000f,
                        steps = 18,
                        colors = SliderDefaults.colors(
                            thumbColor = SoftBlue,
                            activeTrackColor = SoftBlue
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("100m", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("2000m", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Ein groesserer Radius erkennt Haltestellen frueher, verbraucht aber mehr Strom durch haeufigeres Beacon-Scanning.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            // Info Section
            SectionHeader(title = "Info")

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SoftBlue.copy(alpha = 0.1f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("So funktioniert KeiBuess", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    InfoStep(number = "1", text = "GPS prueft ob du an einer Haltestelle bist")
                    InfoStep(number = "2", text = "Bluetooth sucht nach SBB-Beacons im Zug")
                    InfoStep(number = "3", text = "Alarm erinnert dich an dein Ticket")
                    InfoStep(number = "4", text = "Benachrichtigung beim Aussteigen")
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = AccentGold.copy(alpha = 0.1f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Berechtigungen", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AccentGold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "KeiBuess benoetigt Standort- und Bluetooth-Zugriff im Hintergrund. Ohne diese Berechtigungen kann die App keine Haltestellen erkennen.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.primary
        )
        if (subtitle != null) {
            Text(
                subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AlertOption(
    icon: String,
    text: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.01f)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 24.sp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun InfoStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(SoftBlue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(number, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SoftBlue)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

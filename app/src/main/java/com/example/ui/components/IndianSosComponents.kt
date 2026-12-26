package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.location.LocationTracker
import com.example.util.LocalAppStrings
import kotlinx.coroutines.launch

private val SosCrimson = com.example.ui.theme.StatusErrorRed
private val SosDarkRed = com.example.ui.theme.StatusOnErrorBgDay

data class IndianHelpline(
    val number: String,
    val label: String,
    val detail: String
)

private val INDIAN_EMERGENCY_HELPLINES = listOf(
    IndianHelpline("112", "112 • National Emergency", "All-in-one India Police, Ambulance & Fire"),
    IndianHelpline("100", "100 • Police", "Immediate Police Assistance"),
    IndianHelpline("108", "108 • Ambulance", "Medical & Trauma Emergency"),
    IndianHelpline("1091", "1091 • Women Helpline", "24x7 Women Safety Helpline"),
    IndianHelpline("101", "101 • Fire Brigade", "Fire & Rescue Services"),
    IndianHelpline("181", "181 • Women Distress", "Emergency Women Support")
)

fun dialEmergencyNumber(context: Context, number: String) {
    val intent = Intent(Intent.ACTION_DIAL, "tel:$number".toUri()).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

fun shareEmergencyLocation(
    context: Context,
    userName: String,
    lat: Double,
    lng: Double,
    pinCode: String,
    locality: String,
    activeOrderId: String?
) {
    val mapsUrl = "https://maps.google.com/?q=$lat,$lng"
    val body = buildString {
        append("EMERGENCY SOS ALERT (India)\n")
        if (userName.isNotBlank()) append("From: $userName\n")
        append("I need immediate help!\n")
        append("Live Location: $mapsUrl\n")
        append("Area: $locality (PIN $pinCode)\n")
        if (!activeOrderId.isNullOrBlank()) append("Aaharee Order: #${activeOrderId.takeLast(6)}\n")
        append("India Emergency Helpline: 112")
    }
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "EMERGENCY SOS - Live Location")
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share SOS Live Location"))
    }
}

@Composable
fun SosEmergencyPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("sos_emergency_button"),
        contentAlignment = Alignment.Center
    ) {
        val sosBorder = Color.White.copy(alpha = 0.28f)
        val sosColor = com.example.ui.theme.LocalEmoKartExtendedColors.current.sosRed
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = sosColor,
            border = BorderStroke(1.dp, sosBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.heightIn(min = 34.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Rounded.Warning,
                    contentDescription = strings.sosTitle,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    strings.sosShort,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IndianSosDialog(
    userName: String,
    currentLat: Double,
    currentLng: Double,
    pinCode: String,
    locality: String,
    activeOrderId: String? = null,
    isLoggedIn: Boolean = false,
    onAlertSafetyTeam: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.Shield,
                contentDescription = null,
                tint = SosCrimson,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    strings.sosTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = SosDarkRed
                )
                Text(
                    strings.sosSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Primary 112 National Emergency CTA
                Button(
                    onClick = { dialEmergencyNumber(context, "112") },
                    colors = ButtonDefaults.buttonColors(containerColor = SosCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sos_call_112_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        strings.sosCall112,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Quick Share Live GPS Location
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val tracker = LocationTracker(context)
                            val live = if (tracker.hasLocationPermission() && tracker.isDeviceLocationEnabled()) {
                                tracker.detectCurrentLocation().getOrNull()
                            } else null
                            shareEmergencyLocation(
                                context = context,
                                userName = userName,
                                lat = live?.latitude ?: currentLat,
                                lng = live?.longitude ?: currentLng,
                                pinCode = live?.pinCode ?: pinCode,
                                locality = live?.locality ?: locality,
                                activeOrderId = activeOrderId
                            )
                        }
                    },
                    border = BorderStroke(1.2.dp, SosCrimson),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SosDarkRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sos_share_location_button")
                ) {
                    Icon(Icons.Rounded.ShareLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.sosShareLocation, fontWeight = FontWeight.Bold)
                }

                if (isLoggedIn) {
                    OutlinedButton(
                        onClick = {
                            onAlertSafetyTeam()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sos_alert_admin_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.sosAlertAdmin, fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider()
                Text(
                    "Indian Emergency Helplines (Tap to Dial)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    INDIAN_EMERGENCY_HELPLINES.drop(1).forEach { helpline ->
                        Surface(
                            onClick = { dialEmergencyNumber(context, helpline.number) },
                            shape = RoundedCornerShape(12.dp),
                            color = SosCrimson.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, SosCrimson.copy(alpha = 0.30f)),
                            modifier = Modifier.testTag("sos_helpline_${helpline.number}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    when (helpline.number) {
                                        "108" -> Icons.Rounded.LocalHospital
                                        else -> Icons.Rounded.LocalPolice
                                    },
                                    contentDescription = helpline.label,
                                    tint = SosDarkRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        helpline.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SosDarkRed
                                    )
                                    Text(
                                        helpline.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Current Area: $locality • PIN $pinCode\nGPS: ${String.format(Locale.US, "%.4f", currentLat)}, ${String.format(Locale.US, "%.4f", currentLng)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

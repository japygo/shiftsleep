package com.japygo.shiftsleep.ui.components

import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.domain.model.LightTherapyAdvice
import com.japygo.shiftsleep.domain.model.LightTherapyReason
import com.japygo.shiftsleep.domain.model.LightTherapyTiming
import com.japygo.shiftsleep.domain.model.LightTherapyType
import com.japygo.shiftsleep.domain.model.NapPrescription
import com.japygo.shiftsleep.domain.model.NapReason
import com.japygo.shiftsleep.domain.model.NapType
import com.japygo.shiftsleep.domain.model.SWSDType
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun NapSuggestionCard(
    prescription: NapPrescription,
    onSetAlarmFallback: (LocalTime) -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.nap_recommendation_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "${getNapTypeDescription(prescription.type)} (${prescription.duration} min)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            
            val reasonMessage = when (prescription.reason) {
                NapReason.MicroAlertness -> stringResource(R.string.nap_reason_micro_alertness)
                NapReason.MicroFatigue -> stringResource(R.string.nap_reason_micro_fatigue)
                NapReason.PowerRecovery -> stringResource(R.string.nap_reason_power_recovery)
                NapReason.FullRestoration -> stringResource(R.string.nap_reason_full_restoration)
                NapReason.Prophylactic -> stringResource(R.string.nap_reason_prophylactic)
            }
            
            Text(
                text = "Recommended at ${prescription.time.format(DateTimeFormatter.ofPattern("HH:mm"))}\n$reasonMessage",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            val napTypeDesc = getNapTypeDescription(prescription.type)
            Button(
                onClick = {
                    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_MESSAGE, "ShiftSleep: $napTypeDesc")
                        putExtra(AlarmClock.EXTRA_HOUR, prescription.time.hour)
                        putExtra(AlarmClock.EXTRA_MINUTES, prescription.time.minute)
                        putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: android.content.ActivityNotFoundException) {
                         onSetAlarmFallback(prescription.time)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.nap_set_alarm))
            }
        }
    }
}

@Composable
fun getNapTypeDescription(type: NapType): String {
    return when (type) {
        NapType.MICRO_NAP -> stringResource(R.string.nap_type_micro)
        NapType.POWER_NAP -> stringResource(R.string.nap_type_power)
        NapType.FULL_CYCLE -> stringResource(R.string.nap_type_full)
        NapType.PROPHYLACTIC -> stringResource(R.string.nap_type_prophylactic)
    }
}

@Composable
fun LightTherapyCard(advice: LightTherapyAdvice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (advice.type == LightTherapyType.SEEK_LIGHT) "☀️" else "🕶️",
                    style = MaterialTheme.typography.displaySmall
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.pt_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when (advice.timing) {
                            LightTherapyTiming.WakeUp -> stringResource(R.string.pt_timing_wake_up)
                            LightTherapyTiming.Evening -> stringResource(R.string.pt_timing_evening)
                            LightTherapyTiming.PostWork -> stringResource(R.string.pt_timing_post_work)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            val message = when (advice.reason) {
                LightTherapyReason.CircadianAdvance -> stringResource(R.string.pt_reason_advance, advice.durationMinutes)
                LightTherapyReason.CircadianDelay -> stringResource(R.string.pt_reason_delay, advice.durationMinutes)
                LightTherapyReason.Alertness -> stringResource(R.string.pt_reason_alertness, advice.durationMinutes)
                LightTherapyReason.MelatoninPreservation -> stringResource(R.string.pt_reason_melatonin)
            }
            
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun CaffeineStatusCard(limitTime: java.time.LocalDateTime) {
    val now = java.time.LocalDateTime.now()
    val isCaffeineAllowed = now.isBefore(limitTime)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCaffeineAllowed) 
                MaterialTheme.colorScheme.secondaryContainer 
            else 
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isCaffeineAllowed) "☕" else "🚫",
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = if (isCaffeineAllowed) stringResource(R.string.caffeine_status_ok) else stringResource(R.string.caffeine_status_avoid),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCaffeineAllowed) 
                        MaterialTheme.colorScheme.onSecondaryContainer 
                    else 
                        MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Cutoff: ${limitTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCaffeineAllowed) 
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    else 
                        MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun SWSDWarningCard(type: SWSDType) {
    if (type == SWSDType.NONE) return

    val (containerColor, contentColor, titleRes, msgRes) = when (type) {
        SWSDType.HIGH_RISK -> Quadruple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            R.string.swsd_title_high,
            R.string.swsd_msg_high
        )
        SWSDType.MEDIUM_RISK -> Quadruple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            R.string.swsd_title_medium,
            R.string.swsd_msg_medium
        )
        else -> return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(msgRes),
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

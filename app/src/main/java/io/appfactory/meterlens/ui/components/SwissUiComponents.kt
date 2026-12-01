package io.appfactory.meterlens.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.appfactory.meterlens.data.media.BitmapLumaExtractor
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.UtilityType
import io.appfactory.meterlens.ui.theme.LocalIsDarkTheme
import io.appfactory.meterlens.ui.theme.MeterLensPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun utilityIcon(type: UtilityType): ImageVector = when (type) {
    UtilityType.ELECTRICITY -> Icons.Default.Bolt
    UtilityType.GAS -> Icons.Default.LocalFireDepartment
    UtilityType.WATER -> Icons.Default.WaterDrop
    UtilityType.HEAT -> Icons.Default.Thermostat
    UtilityType.SOLAR -> Icons.Default.WbSunny
    UtilityType.OTHER -> Icons.Default.Sensors
}

@Composable
fun SwissHairlineCard(
    modifier: Modifier = Modifier,
    accentStripeColor: Color? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (accentStripeColor != null) {
                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accentStripeColor),
                )
            }
            content()
        }
    }
}

@Composable
fun UtilityTypeBadge(utilityType: UtilityType, modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val accentBg = MeterLensPalette.utilityAccent(utilityType, isDark)
    val accentFg = MeterLensPalette.utilityTextAccent(utilityType, isDark)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = accentBg.copy(alpha = if (isDark) 0.18f else 0.11f),
        border = BorderStroke(1.dp, accentFg.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = utilityIcon(utilityType),
                contentDescription = null,
                tint = accentFg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = utilityType.displayName.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = accentFg,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun AnomalyStatusPill(severity: AnomalySeverity, text: String, modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val (bg, fg) =
        when (severity) {
            AnomalySeverity.CRITICAL -> {
                val bgTint = if (isDark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonLight
                val fgInk = if (isDark) MeterLensPalette.AlertCrimsonDark else MeterLensPalette.AlertCrimsonTextLight
                bgTint.copy(alpha = 0.14f) to fgInk
            }
            AnomalySeverity.WATCH -> {
                val bgTint = if (isDark) MeterLensPalette.CopperGasDark else MeterLensPalette.CopperGasLight
                val fgInk = if (isDark) MeterLensPalette.CopperGasDark else MeterLensPalette.CopperGasTextLight
                bgTint.copy(alpha = 0.16f) to fgInk
            }
            AnomalySeverity.NORMAL -> {
                val bgTint = if (isDark) MeterLensPalette.SolarEmeraldDark else MeterLensPalette.SolarEmeraldLight
                val fgInk = if (isDark) MeterLensPalette.SolarEmeraldDark else MeterLensPalette.SolarEmeraldTextLight
                bgTint.copy(alpha = 0.14f) to fgInk
            }
        }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (severity != AnomalySeverity.NORMAL) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
fun ProFeatureGateDialog(
    featureTitle: String,
    featureSummary: String,
    onDismiss: () -> Unit,
    onEnableProPreview: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(text = "$featureTitle (MeterLens Pro)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = featureSummary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                    "Billing is currently in local preview mode. Enable Pro Preview now " +
                        "to test Camera OCR, Leak Anomaly Radar, Multi-Tier TOU tariffs, and " +
                        "Photo-Proof PDF Dispute exports free on-device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onEnableProPreview) {
                Text("Enable Pro Preview")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay on Free")
            }
        },
    )
}

private sealed interface ProofLoadState {
    data object Loading : ProofLoadState

    data class Loaded(val bitmap: ImageBitmap) : ProofLoadState

    data object Missing : ProofLoadState
}

@Composable
fun PhotoProofViewerDialog(
    filePath: String,
    readingLabel: String,
    capturedAtMs: Long,
    sha256: String?,
    onDismiss: () -> Unit,
) {
    var loadState by remember(filePath) { mutableStateOf<ProofLoadState>(ProofLoadState.Loading) }
    LaunchedEffect(filePath) {
        loadState = ProofLoadState.Loading
        val loaded =
            withContext(Dispatchers.IO) {
                BitmapLumaExtractor.decodeScaledBitmapFromFile(filePath, maxDim = 1080)?.asImageBitmap()
            }
        loadState = if (loaded != null) ProofLoadState.Loaded(loaded) else ProofLoadState.Missing
    }
    val ts =
        remember(capturedAtMs) {
            Instant
                .ofEpochMilli(capturedAtMs)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US))
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            PhotoProofViewerContent(
                loadState = loadState,
                readingLabel = readingLabel,
                timestamp = ts,
                sha256 = sha256,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun PhotoProofViewerContent(
    loadState: ProofLoadState,
    readingLabel: String,
    timestamp: String,
    sha256: String?,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(text = "Photo Proof Evidence", style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close photo proof")
            }
        }
        when (loadState) {
            ProofLoadState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is ProofLoadState.Loaded -> {
                Image(
                    bitmap = loadState.bitmap,
                    contentDescription = "Timestamped meter photo proof for $readingLabel",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(MaterialTheme.shapes.medium),
                    contentScale = ContentScale.Fit,
                )
            }
            ProofLoadState.Missing -> {
                Text(
                    text = "Photo file is no longer present on local storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Text(text = "Reading: $readingLabel · Captured: $timestamp", style = MaterialTheme.typography.labelMedium)
        if (!sha256.isNullOrBlank()) {
            Text(
                text = "SHA-256: $sha256",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

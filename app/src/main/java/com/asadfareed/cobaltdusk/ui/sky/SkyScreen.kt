package com.asadfareed.cobaltdusk.ui.sky

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asadfareed.cobaltdusk.astro.ObjectKind
import com.asadfareed.cobaltdusk.astro.SkyObject
import com.asadfareed.cobaltdusk.ui.SkyViewModel
import com.asadfareed.cobaltdusk.ui.ViewMode
import com.asadfareed.cobaltdusk.ui.compass
import com.asadfareed.cobaltdusk.ui.formatOffset
import com.asadfareed.cobaltdusk.ui.formatTime
import com.asadfareed.cobaltdusk.ui.theme.Space
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkyScreen(viewModel: SkyViewModel, onRequestLocation: () -> Unit) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val view by viewModel.view.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val offset by viewModel.offsetMinutes.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedId.collectAsStateWithLifecycle()

    val sky = snapshot
    Box(Modifier.fillMaxSize().background(Space.Void)) {
        if (sky != null) {
            SkyCanvas(
                snapshot = sky,
                view = view,
                selectedId = selectedId,
                onPan = viewModel::pan,
                onZoom = viewModel::zoom,
                onTap = viewModel::select,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Scrim so the status bar and top controls stay readable over bright objects.
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Brush.verticalGradient(listOf(Space.Void.copy(alpha = 0.85f), Color.Transparent))),
        )

        // Top bar
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onRequestLocation)
                    .background(Space.Panel.copy(alpha = 0.72f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MyLocation, null, tint = Space.Accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(location.label, style = MaterialTheme.typography.labelMedium, color = Space.Muted)
                }
                Text(
                    (sky?.instant?.let(::formatTime) ?: "--:--") + if (offset != 0) "  ·  ${formatOffset(offset)}" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (offset != 0) Space.Star else Space.Text,
                )
            }
            Spacer(Modifier.width(10.dp))
            RoundAction(
                icon = when {
                    !viewModel.sensorAvailable -> Icons.Rounded.ExploreOff
                    view.mode == ViewMode.SENSOR -> Icons.Rounded.ScreenRotation
                    else -> Icons.Rounded.PanTool
                },
                active = view.mode == ViewMode.SENSOR,
                onClick = viewModel::toggleMode,
            )
        }

        // Bottom: what's in the reticle + time travel
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val centred = sky?.let { objectAtCentre(it, view) }
            if (centred != null) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { viewModel.select(centred.id) }
                        .background(Space.Panel.copy(alpha = 0.85f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, null, tint = Space.Star, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(centred.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        "  ${centred.horizontal.altitude.roundToInt()}° up · ${compass(centred.horizontal.azimuth)}",
                        color = Space.Muted,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            TimeTravel(offset = offset, onChange = viewModel::setOffset)
        }

        val selected = selectedId?.let { id -> sky?.find(id) }
        if (selected != null) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.select(null) },
                containerColor = Space.Panel,
            ) { ObjectDetails(selected, viewModel) }
        }
    }
}

@Composable
private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Space.Accent else Space.Panel.copy(alpha = 0.72f)),
    ) {
        Icon(icon, contentDescription = "Toggle sensor mode", tint = if (active) Space.Void else Space.Text)
    }
}

@Composable
private fun TimeTravel(offset: Int, onChange: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Space.Panel.copy(alpha = 0.82f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Time travel", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(if (offset == 0) "Now" else formatOffset(offset), color = if (offset == 0) Space.Muted else Space.Star)
            if (offset != 0) {
                IconButton(onClick = { onChange(0) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Restore, contentDescription = "Back to now", tint = Space.Accent)
                }
            }
        }
        Slider(
            value = offset.toFloat(),
            onValueChange = { onChange((it / 10).roundToInt() * 10) },
            valueRange = -720f..720f,
            colors = SliderDefaults.colors(
                thumbColor = Space.Star,
                activeTrackColor = Space.Accent,
                inactiveTrackColor = Space.Line,
            ),
        )
    }
}

@Composable
private fun ObjectDetails(obj: SkyObject, viewModel: SkyViewModel) {
    val riseSet = remember(obj.id) { viewModel.riseSetFor(obj) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
        Text(obj.name, style = MaterialTheme.typography.headlineSmall)
        Text(
            when (obj.kind) {
                ObjectKind.STAR -> "Star in ${obj.constellation}"
                ObjectKind.PLANET -> "Planet"
                ObjectKind.MOON -> "Earth's Moon"
                ObjectKind.SUN -> "Our star"
            },
            color = Space.Muted,
        )
        Spacer(Modifier.height(20.dp))
        val rows = buildList {
            add("Altitude" to "${"%.1f".format(Locale.US, obj.horizontal.altitude)}°")
            add("Azimuth" to "${"%.1f".format(Locale.US, obj.horizontal.azimuth)}° ${compass(obj.horizontal.azimuth)}")
            add("Right ascension" to raString(obj.equatorial.raHours))
            add("Declination" to "${"%.2f".format(Locale.US, obj.equatorial.dec)}°")
            add("Magnitude" to "%.1f".format(Locale.US, obj.magnitude))
            obj.distance?.let { d ->
                add("Distance" to if (obj.kind == ObjectKind.MOON) "${"%,.0f".format(Locale.US, d)} km" else "${"%.3f".format(Locale.US, d)} AU")
            }
            riseSet?.rise?.let { add("Rises" to formatTime(it)) }
            riseSet?.set?.let { add("Sets" to formatTime(it)) }
            if (riseSet != null && riseSet.rise == null && riseSet.set == null) {
                add("Visibility" to if (riseSet.upAtStart) "Never sets today" else "Below horizon all day")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { (k, v) ->
                Row {
                    Text(k, color = Space.Muted, modifier = Modifier.weight(1f))
                    Text(v, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

private fun raString(hours: Double): String {
    val h = hours.toInt()
    val m = ((hours - h) * 60).toInt()
    val s = (((hours - h) * 60 - m) * 60).roundToInt()
    return "%02dh %02dm %02ds".format(Locale.US, h, m, s)
}

package com.asadfareed.cobaltdusk.ui.tonight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asadfareed.cobaltdusk.astro.ScreenPoint
import com.asadfareed.cobaltdusk.ui.PlanetTonight
import com.asadfareed.cobaltdusk.ui.SkyViewModel
import com.asadfareed.cobaltdusk.ui.TonightState
import com.asadfareed.cobaltdusk.ui.compass
import com.asadfareed.cobaltdusk.ui.formatDate
import com.asadfareed.cobaltdusk.ui.formatTime
import com.asadfareed.cobaltdusk.ui.sky.drawMoon
import com.asadfareed.cobaltdusk.ui.theme.Space
import kotlin.math.roundToInt

@Composable
fun TonightScreen(viewModel: SkyViewModel, onShowInSky: (String) -> Unit) {
    val tonight by viewModel.tonight.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val state = tonight
    if (state == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Space.Accent)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Space.Void).statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Tonight", style = MaterialTheme.typography.headlineSmall)
                Text("${formatDate(state.snapshot.instant)} · ${location.label}", color = Space.Muted)
            }
        }
        item { MoonCard(state) }
        item { SunCard(state) }
        item { Text("Planets", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp)) }
        items(state.planets, key = { it.obj.id }) { PlanetRow(it, onClick = { onShowInSky(it.obj.id) }) }
        if (state.brightStarsUp.isNotEmpty()) {
            item { Text("Bright stars up now", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.brightStarsUp, key = { it.id }) { star ->
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onShowInSky(star.id) }
                                .background(Space.Panel)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(star.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${star.horizontal.altitude.roundToInt()}° · ${compass(star.horizontal.azimuth)}",
                                color = Space.Muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Space.Panel)
            .padding(20.dp),
    ) { content() }
}

@Composable
private fun MoonCard(state: TonightState) {
    val phase = state.snapshot.moonPhase
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(84.dp)) {
                drawMoon(ScreenPoint(size.width / 2, size.height / 2), size.minDimension / 2.8f, phase)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(phase.name, style = MaterialTheme.typography.titleLarge)
                Text("${(phase.illumination * 100).roundToInt()}% illuminated", color = Space.Muted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Stat("Moonrise", state.moon.rise?.let(::formatTime) ?: "—")
                    Stat("Moonset", state.moon.set?.let(::formatTime) ?: "—")
                }
            }
        }
    }
}

@Composable
private fun SunCard(state: TonightState) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Color(0x33FFB547)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.WbTwilight, null, tint = Color(0xFFFFB547)) }
            Spacer(Modifier.width(16.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Sunset", state.sun.set?.let(::formatTime) ?: "—")
                Stat("Sunrise", state.sun.rise?.let(::formatTime) ?: "—")
                val sunAlt = state.snapshot.find("sun")?.horizontal?.altitude ?: 0.0
                Stat("Sky", skyCondition(sunAlt))
            }
        }
    }
}

private fun skyCondition(sunAltitude: Double) = when {
    sunAltitude > 0 -> "Daylight"
    sunAltitude > -6 -> "Civil twilight"
    sunAltitude > -12 -> "Nautical"
    sunAltitude > -18 -> "Astronomical"
    else -> "Dark"
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(label, color = Space.Muted, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PlanetRow(item: PlanetTonight, onClick: () -> Unit) {
    val obj = item.obj
    val up = obj.horizontal.altitude > 0
    val color = Color(obj.color.toInt())
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .background(Space.Panel)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Box(Modifier.size(16.dp).clip(CircleShape).background(color))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(obj.name, style = MaterialTheme.typography.titleMedium)
            Text(
                if (up) "Up now · ${obj.horizontal.altitude.roundToInt()}° ${compass(obj.horizontal.azimuth)}"
                else item.riseSet.rise?.let { "Rises ${formatTime(it)}" } ?: "Below horizon",
                color = if (up) Space.Good else Space.Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("mag ${"%.1f".format(obj.magnitude)}", color = Space.Muted, style = MaterialTheme.typography.labelMedium)
            item.riseSet.set?.takeIf { up }?.let {
                Text("Sets ${formatTime(it)}", color = Space.Muted, style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Show in sky", tint = Space.Accent)
    }
}

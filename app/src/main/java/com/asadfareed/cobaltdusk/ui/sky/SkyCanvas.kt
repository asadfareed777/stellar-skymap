package com.asadfareed.cobaltdusk.ui.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.asadfareed.cobaltdusk.astro.Horizontal
import com.asadfareed.cobaltdusk.astro.MoonPhase
import com.asadfareed.cobaltdusk.astro.ObjectKind
import com.asadfareed.cobaltdusk.astro.ScreenPoint
import com.asadfareed.cobaltdusk.astro.SkyObject
import com.asadfareed.cobaltdusk.astro.SkyProjector
import com.asadfareed.cobaltdusk.astro.SkySnapshot
import com.asadfareed.cobaltdusk.astro.StarCatalog
import com.asadfareed.cobaltdusk.ui.ViewState
import com.asadfareed.cobaltdusk.ui.theme.Space
import kotlin.math.hypot
import kotlin.math.max

private val CompassPoints = listOf(
    0.0 to "N", 45.0 to "NE", 90.0 to "E", 135.0 to "SE", 180.0 to "S", 225.0 to "SW", 270.0 to "W", 315.0 to "NW",
)

/** Sky background colours from deep night to daylight, driven by the Sun's altitude. */
fun skyGradient(sunAltitude: Double): Brush = when {
    sunAltitude < -12 -> Brush.verticalGradient(listOf(Space.Void, Space.Deep))
    sunAltitude < -4 -> Brush.verticalGradient(listOf(Color(0xFF0B1430), Color(0xFF2E2A5C), Color(0xFF6B3F5E)))
    sunAltitude < 4 -> Brush.verticalGradient(listOf(Color(0xFF1C2E6B), Color(0xFF8A4D6E), Color(0xFFF59E66)))
    else -> Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF7DB8F5)))
}

@Composable
fun SkyCanvas(
    snapshot: SkySnapshot,
    view: ViewState,
    selectedId: String?,
    onPan: (dAz: Double, dAlt: Double) -> Unit,
    onZoom: (Float) -> Unit,
    onTap: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    // Gesture detectors are keyed on Unit and read the latest state, so a pinch or tap
    // isn't cancelled when the sky recomputes every second.
    val latestSnapshot by rememberUpdatedState(snapshot)
    val latestView by rememberUpdatedState(view)
    val sunAlt = snapshot.find("sun")?.horizontal?.altitude ?: -30.0
    val background = remember(sunAlt.toInt()) { skyGradient(sunAlt) }
    // Stars fade out as the sky brightens.
    val starAlpha = ((-sunAlt - 2) / 10).coerceIn(0.15, 1.0).toFloat()

    Canvas(
        modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val degPerPx = latestView.fieldOfView / size.width
                    if (pan != Offset.Zero) onPan(-pan.x * degPerPx, pan.y * degPerPx)
                    if (zoom != 1f) onZoom(zoom)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val projector = projectorFor(latestView, size.width.toFloat(), size.height.toFloat())
                    val hit = latestSnapshot.objects
                        .filter { it.kind != ObjectKind.STAR || it.magnitude < 3.5 }
                        .mapNotNull { o -> projector.project(o.horizontal)?.let { o to it } }
                        .minByOrNull { (_, p) -> hypot(p.x - tap.x, p.y - tap.y) }
                        ?.takeIf { (_, p) -> hypot(p.x - tap.x, p.y - tap.y) < 70f }
                    onTap(hit?.first?.id)
                }
            },
    ) {
        drawRect(background)
        val projector = projectorFor(view, size.width, size.height)

        drawGround(projector)
        drawConstellations(snapshot, projector, measurer, starAlpha)

        snapshot.objects.filter { it.kind == ObjectKind.STAR }.forEach { star ->
            projector.project(star.horizontal)?.takeIf { projector.isOnScreen(it) }?.let { p ->
                drawStar(star, p, starAlpha, measurer)
            }
        }
        val placedLabels = mutableListOf<Rect>()
        snapshot.objects.filter { it.kind != ObjectKind.STAR }
            .sortedBy { it.magnitude } // brightest get first pick of label positions
            .forEach { body ->
                projector.project(body.horizontal)?.takeIf { projector.isOnScreen(it, 80f) }?.let { p ->
                    when (body.kind) {
                        ObjectKind.MOON -> drawMoon(p, 18.dpPx(this), snapshot.moonPhase)
                        ObjectKind.SUN -> drawSun(p)
                        else -> drawPlanet(body, p)
                    }
                    val clearance = when (body.kind) { ObjectKind.MOON -> 22f; ObjectKind.SUN -> 20f; else -> 10f }
                    label(measurer, body.name, p, Color(body.color.toInt()), bold = true, placed = placedLabels, clearance = clearance)
                }
            }
        drawCompass(projector, measurer)
        selectedId?.let { id -> snapshot.find(id) }?.let { sel ->
            projector.project(sel.horizontal)?.let { p ->
                drawCircle(Space.Accent, 26.dpPx(this), Offset(p.x, p.y), style = Stroke(2.dpPx(this)))
            }
        }
        // Reticle
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(Color.White.copy(alpha = 0.35f), 34.dpPx(this), c, style = Stroke(1.5f.dpPx(this)))
        drawLine(Color.White.copy(alpha = 0.35f), c.copy(x = c.x - 46.dpPx(this)), c.copy(x = c.x - 38.dpPx(this)), 1.5f.dpPx(this))
        drawLine(Color.White.copy(alpha = 0.35f), c.copy(x = c.x + 38.dpPx(this)), c.copy(x = c.x + 46.dpPx(this)), 1.5f.dpPx(this))
    }
}

fun projectorFor(view: ViewState, width: Float, height: Float) = SkyProjector(
    centerAz = view.pointing.azimuth,
    centerAlt = view.pointing.altitude,
    roll = view.pointing.roll,
    fieldOfView = view.fieldOfView,
    width = width,
    height = height,
)

/** The object nearest the reticle, if within a few degrees: shown as a hint chip. */
fun objectAtCentre(snapshot: SkySnapshot, view: ViewState): SkyObject? {
    val centre = Horizontal(view.pointing.azimuth, view.pointing.altitude)
    return snapshot.objects
        .filter { it.kind != ObjectKind.STAR || it.magnitude < 2.5 }
        .minByOrNull { com.asadfareed.cobaltdusk.astro.Transforms.separation(it.horizontal, centre) }
        ?.takeIf { com.asadfareed.cobaltdusk.astro.Transforms.separation(it.horizontal, centre) < view.fieldOfView / 12 }
}

private fun Float.dpPx(scope: DrawScope) = this * scope.density
private fun Int.dpPx(scope: DrawScope) = this * scope.density

private fun DrawScope.drawGround(projector: SkyProjector) {
    // Fill between the horizon (alt 0°) and alt −45°, in continuous visible segments.
    val upper = (0..360 step 4).map { az -> projector.project(Horizontal(az.toDouble(), 0.0)) }
    val lower = (0..360 step 4).map { az -> projector.project(Horizontal(az.toDouble(), -45.0)) }
    var i = 0
    while (i < upper.size) {
        if (upper[i] == null || lower[i] == null) { i++; continue }
        var j = i
        while (j + 1 < upper.size && upper[j + 1] != null && lower[j + 1] != null) j++
        if (j > i) {
            val path = Path().apply {
                moveTo(upper[i]!!.x, upper[i]!!.y)
                for (k in i + 1..j) lineTo(upper[k]!!.x, upper[k]!!.y)
                for (k in j downTo i) lineTo(lower[k]!!.x, lower[k]!!.y)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(Space.Ground.copy(alpha = 0.92f), Color(0xFF040A08))))
            val horizon = Path().apply {
                moveTo(upper[i]!!.x, upper[i]!!.y)
                for (k in i + 1..j) lineTo(upper[k]!!.x, upper[k]!!.y)
            }
            drawPath(horizon, Space.Horizon, style = Stroke(2.dpPx(this)))
        }
        i = j + 1
    }
}

private fun DrawScope.drawConstellations(
    snapshot: SkySnapshot,
    projector: SkyProjector,
    measurer: TextMeasurer,
    alpha: Float,
) {
    val lineColor = Space.Accent.copy(alpha = 0.38f * alpha)
    StarCatalog.constellations.forEach { con ->
        val points = mutableListOf<ScreenPoint>()
        con.lines.forEach { (a, b) ->
            val pa = snapshot.find(a)?.let { projector.project(it.horizontal) }
            val pb = snapshot.find(b)?.let { projector.project(it.horizontal) }
            if (pa != null && pb != null) {
                drawLine(lineColor, Offset(pa.x, pa.y), Offset(pb.x, pb.y), 1.2f.dpPx(this))
                points += pa
                points += pb
            }
        }
        if (points.size >= 4) {
            val cx = points.map { it.x }.average().toFloat()
            val cy = points.map { it.y }.average().toFloat()
            if (cx in 0f..size.width && cy in 0f..size.height) {
                val text = measurer.measure(
                    con.name.uppercase(),
                    TextStyle(color = Space.Accent.copy(alpha = 0.55f * alpha), fontSize = 10.sp, letterSpacing = 2.sp),
                )
                drawText(text, topLeft = Offset(cx - text.size.width / 2, cy - text.size.height / 2))
            }
        }
    }
}

private fun DrawScope.drawStar(star: SkyObject, p: ScreenPoint, alpha: Float, measurer: TextMeasurer) {
    val radius = max(1.1f, 4.6f - 0.85f * star.magnitude.toFloat()).dpPx(this)
    val color = Color(star.color.toInt())
    val c = Offset(p.x, p.y)
    if (star.magnitude < 1.5) {
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.35f * alpha), Color.Transparent), c, radius * 4),
            radius * 4,
            c,
        )
    }
    drawCircle(color.copy(alpha = alpha), radius, c)
    if (star.magnitude < 1.0 && star.horizontal.altitude > 0) {
        label(measurer, star.name, p, Space.Text.copy(alpha = 0.75f * alpha), bold = false)
    }
}

private fun DrawScope.drawPlanet(body: SkyObject, p: ScreenPoint) {
    val color = Color(body.color.toInt())
    val r = max(3.5f, 6.5f - 0.6f * body.magnitude.toFloat()).dpPx(this)
    val c = Offset(p.x, p.y)
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), c, r * 3.5f), r * 3.5f, c)
    drawCircle(color, r, c)
    if (body.id == "saturn") {
        drawOval(color.copy(alpha = 0.8f), Offset(c.x - r * 2f, c.y - r * 0.6f), Size(r * 4f, r * 1.2f), style = Stroke(1.5f.dpPx(this)))
    }
}

private fun DrawScope.drawSun(p: ScreenPoint) {
    val c = Offset(p.x, p.y)
    val r = 16.dpPx(this)
    drawCircle(Brush.radialGradient(listOf(Color(0x99FFD34D), Color.Transparent), c, r * 4), r * 4, c)
    drawCircle(Color(0xFFFFE08A), r, c)
}

/** Moon disc with the correct lit fraction; waxing is lit on the right (northern-hemisphere view). */
fun DrawScope.drawMoon(p: ScreenPoint, r: Float, phase: MoonPhase) {
    val c = Offset(p.x, p.y)
    drawCircle(Brush.radialGradient(listOf(Color(0x55E8ECF2), Color.Transparent), c, r * 3), r * 3, c)
    drawCircle(Color(0xFF2A3045), r, c)
    val k = phase.illumination.toFloat()
    val ex = r * (1 - 2 * k)
    val lit = Path().apply {
        moveTo(c.x, c.y - r)
        arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), -90f, 180f, false)
        arcTo(Rect(c.x - kotlin.math.abs(ex), c.y - r, c.x + kotlin.math.abs(ex), c.y + r), 90f, if (ex > 0) -180f else 180f, false)
        close()
    }
    if (phase.waxing) {
        drawPath(lit, Color(0xFFF1F3F8))
    } else {
        scale(-1f, 1f, pivot = c) { drawPath(lit, Color(0xFFF1F3F8)) }
    }
}

private fun DrawScope.drawCompass(projector: SkyProjector, measurer: TextMeasurer) {
    CompassPoints.forEach { (az, name) ->
        projector.project(Horizontal(az, 0.0))?.takeIf { projector.isOnScreen(it) }?.let { p ->
            val main = name.length == 1
            val text = measurer.measure(
                name,
                TextStyle(
                    color = if (name == "N") Color(0xFFFF6B6B) else Space.Horizon.copy(alpha = 0.95f),
                    fontSize = if (main) 16.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            drawText(text, topLeft = Offset(p.x - text.size.width / 2, p.y + 6.dpPx(this)))
        }
    }
}

/**
 * Draws a label next to a point. When [placed] is given, tries the four corners
 * (above-right first) and takes the first spot that doesn't overlap an earlier label,
 * which keeps close pairs like a Jupiter–Mars conjunction readable.
 */
private fun DrawScope.label(
    measurer: TextMeasurer,
    text: String,
    p: ScreenPoint,
    color: Color,
    bold: Boolean,
    placed: MutableList<Rect>? = null,
    clearance: Float = 10f,
) {
    val layout = measurer.measure(
        text,
        TextStyle(color = color, fontSize = if (bold) 13.sp else 11.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal),
    )
    val w = layout.size.width.toFloat()
    val h = layout.size.height.toFloat()
    val gap = clearance.dpPx(this)
    val candidates = listOf(
        Offset(p.x + gap, p.y - h - 4.dpPx(this)),
        Offset(p.x + gap, p.y + 4.dpPx(this)),
        Offset(p.x - gap - w, p.y - h - 4.dpPx(this)),
        Offset(p.x - gap - w, p.y + 4.dpPx(this)),
    )
    val topLeft = placed?.let { taken ->
        candidates.firstOrNull { c -> taken.none { it.overlaps(Rect(c, Size(w, h))) } }
    } ?: candidates.first()
    placed?.add(Rect(topLeft, Size(w, h)))
    drawText(layout, topLeft = topLeft)
}

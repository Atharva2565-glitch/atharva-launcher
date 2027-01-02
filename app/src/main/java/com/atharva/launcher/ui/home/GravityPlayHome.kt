package com.atharva.launcher.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.atharva.launcher.data.InstalledApp
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Gravity Play Home — icons are physical balls.
 * Flick them, they bounce off walls/floor and each other, pile up.
 * Tap a ball = open that app. No grid, no list, no lag (custom canvas physics).
 *
 * Perf notes (fixes v3 lag):
 * - Physics runs on a plain canvas loop with a fixed timestep accumulator.
 * - Icon bitmaps are decoded ONCE (remember) at small size (96px), never per-frame.
 * - No Compose layout churn during animation; only draw calls.
 */
@Composable
fun GravityPlayHome(
    apps: List<InstalledApp>,
    repository: com.atharva.launcher.data.AppRepository,
    onLaunchRecord: (String) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    // Decode small bitmaps once.
    val bitmaps = remember(apps) {
        apps.map { app ->
            try {
                repository.iconFor(app)?.let { d ->
                    androidx.core.graphics.drawable.DrawableCompat.wrap(d).mutate()
                    val bmp = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
                    val cv = Canvas(bmp)
                    d.setBounds(0, 0, 96, 96)
                    d.draw(cv)
                    bmp
                }
            } catch (e: Exception) { null }
        }
    }

    val density = LocalDensity.current
    var balls by remember { mutableStateOf<List<Ball>>(emptyList()) }
    var sizePx by remember { mutableStateOf(Offset(0f, 0f)) }
    var draggingBall by remember { mutableStateOf<Ball?>(null) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }
    var lastTapTime by remember { mutableStateOf(0L) }

    // Seed balls once we know the area.
    LaunchedEffect(apps.size, sizePx) {
        if (sizePx.x > 0 && balls.isEmpty() && apps.isNotEmpty()) {
            val w = sizePx.x; val h = sizePx.y
            val r = with(density) { 30.dp.toPx() }
            val seed = apps.mapIndexed { i, app ->
                val col = i % 5
                val row = i / 5
                Ball(
                    app = app,
                    x = 50f + col * ((w - 100f) / 4f).coerceAtLeast(60f) + (if (row % 2 == 0) 10f else -14f),
                    y = 90f + row * 110f,
                    vx = (if (i % 2 == 0) 1.2f else -1.2f) * (1f + (i % 3) * 0.4f),
                    vy = (i % 4).toFloat() * 0.8f,
                    r = r,
                    bmpIndex = i
                )
            }
            balls = seed
        }
    }

    // Fixed-timestep physics loop (~60fps), decoupled from recomposition.
    LaunchedEffect(sizePx) {
        var last = System.nanoTime()
        var acc = 0.0
        val stepNs = 16_666_667L // ~60fps
        while (true) {
            if (sizePx.x > 0 && balls.isNotEmpty()) {
                val now = System.nanoTime()
                var frame = now - last
                last = now
                if (frame > 100_000_000L) frame = 100_000_000L // clamp after tab switch
                acc += frame
                var guard = 0
                while (acc >= stepNs && guard < 5) {
                    acc -= stepNs
                    guard++
                    balls = stepPhysics(balls, sizePx.x, sizePx.y, draggingBall)
                }
            }
            delay(8)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ComposeCanvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        lastTapPos = offset
                        lastTapTime = System.currentTimeMillis()
                        val hit = balls.firstOrNull { b ->
                            if (b === draggingBall) false else hypot(b.x - offset.x, b.y - offset.y) < b.r * 1.15f
                        }
                        if (hit != null) {
                            onLaunchRecord(hit.app.key)
                            repository.launch(hit.app)
                            hit.vx += (offset.x - hit.x) * 0.02f
                            hit.vy -= 2.2f
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            draggingBall = balls.firstOrNull { b -> hypot(b.x - offset.x, b.y - offset.y) < b.r * 1.25f }
                            draggingBall?.let { it.vx = 0f; it.vy = 0f }
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            draggingBall?.let { b ->
                                b.x = (b.x + drag.x).coerceIn(b.r, sizePx.x - b.r)
                                b.y = (b.y + drag.y).coerceIn(b.r, sizePx.y - b.r)
                                b.vx = drag.x * 0.9f
                                b.vy = drag.y * 0.9f
                            }
                        },
                        onDragEnd = { draggingBall = null },
                        onDragCancel = { draggingBall = null }
                    )
                }
        ) {
            sizePx = Offset(size.width, size.height)
            // soft floor glow
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color(0xFF1E1B4B).copy(alpha = 0.55f))
                )
            )
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val paint = Paint().apply { isAntiAlias = true }
                balls.forEach { b ->
                    val bmp = bitmaps.getOrNull(b.bmpIndex)
                    val left = b.x - b.r; val top = b.y - b.r
                    if (bmp != null) {
                        val dest = RectF(left, top, left + b.r * 2, top + b.r * 2)
                        nc.drawBitmap(bmp, null, dest, paint)
                    } else {
                        paint.color = android.graphics.Color.rgb(39, 39, 42)
                        nc.drawCircle(b.x, b.y, b.r, paint)
                        paint.color = android.graphics.Color.WHITE
                        paint.textSize = b.r * 0.9f
                        paint.textAlign = Paint.Align.CENTER
                        nc.drawText(b.app.label.take(1).uppercase(), b.x, b.y + b.r * 0.32f, paint)
                    }
                    if (b === draggingBall) {
                        paint.style = Paint.Style.STROKE
                        paint.color = android.graphics.Color.argb(160, 167, 139, 250)
                        paint.strokeWidth = 4f
                        nc.drawCircle(b.x, b.y, b.r + 6f, paint)
                        paint.style = Paint.Style.FILL
                    }
                }
            }
        }
    }
}

private class Ball(
    val app: InstalledApp,
    var x: Float, var y: Float,
    var vx: Float, var vy: Float,
    val r: Float,
    val bmpIndex: Int
)

private fun stepPhysics(balls: List<Ball>, w: Float, h: Float, held: Ball?): List<Ball> {
    if (w <= 0 || h <= 0) return balls
    val g = 0.55f // gravity px/frame^2 (tuned for ~60fps steps)
    val restitution = 0.72f
    val friction = 0.985f
    for (b in balls) {
        if (b === held) continue
        b.vy += g
        b.vx *= friction
        b.vy *= friction
        // cap speed (perf + sanity)
        val sp = hypot(b.vx, b.vy)
        if (sp > 22f) { b.vx = b.vx / sp * 22f; b.vy = b.vy / sp * 22f }
        b.x += b.vx
        b.y += b.vy
        if (b.x < b.r) { b.x = b.r; b.vx = -b.vx * restitution }
        if (b.x > w - b.r) { b.x = w - b.r; b.vx = -b.vx * restitution }
        if (b.y < b.r) { b.y = b.r; b.vy = -b.vy * restitution }
        if (b.y > h - b.r) { b.y = h - b.r; b.vy = -b.vy * restitution; b.vx *= 0.92f }
    }
    // circle-circle collisions (O(n^2), n is small: favorites-scale lists only in wave mode;
    // in gravity mode we expect a curated subset — still fine up to ~80 balls)
    for (i in balls.indices) {
        for (j in i + 1 until balls.size) {
            val a = balls[i]; val b = balls[j]
            var dx = b.x - a.x; var dy = b.y - a.y
            val minD = a.r + b.r
            val d2 = dx * dx + dy * dy
            if (d2 < minD * minD && d2 > 0.01f) {
                val d = sqrt(d2)
                dx /= d; dy /= d
                val overlap = (minD - d) / 2f
                if (a !== held) { a.x -= dx * overlap; a.y -= dy * overlap }
                if (b !== held) { b.x += dx * overlap; b.y += dy * overlap }
                // elastic-ish exchange along normal
                val rvx = b.vx - a.vx; val rvy = b.vy - a.vy
                val velAlongNormal = rvx * dx + rvy * dy
                if (velAlongNormal < 0) {
                    val impulse = -(1f + restitution) * velAlongNormal / 2f
                    if (a !== held) { a.vx -= impulse * dx; a.vy -= impulse * dy }
                    if (b !== held) { b.vx += impulse * dx; b.vy += impulse * dy }
                }
            }
        }
    }
    return balls
}

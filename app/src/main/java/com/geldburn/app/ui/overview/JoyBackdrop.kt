package com.geldburn.app.ui.overview

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Original geometry inspired by the supplied 12 / Fitness / Mindaro references.
// Each card gets a composition, not a repeated wallpaper. Drawn behind all content.
internal fun Modifier.joyBackdrop(kind: String): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val u = 1.dp.toPx()
    val tint = when (kind) {
        "saldo" -> Color(0xFFFFE4AF).copy(alpha = .16f)
        "summary" -> Color(0xFFBDE0D4).copy(alpha = .17f)
        "income" -> Color(0xFF3D6546).copy(alpha = .12f)
        "heatmap" -> Color(0xFFAD9470).copy(alpha = .16f)
        else -> Color(0xFF975F32).copy(alpha = .12f)
    }
    fun flower(cx: Float, cy: Float, radius: Float, petals: Int) {
        val shape = Path()
        for (i in 0..180) {
            val a = i * 2.0 * PI / 180
            val r = radius * (.8 + .2 * cos(petals * a))
            val x = cx + (cos(a) * r).toFloat()
            val y = cy + (sin(a) * r).toFloat()
            if (i == 0) shape.moveTo(x, y) else shape.lineTo(x, y)
        }
        shape.close()
        drawPath(shape, tint)
    }
    when (kind) {
        "saldo" -> {
            // Cropped, broad concentric arches: the strongest motif in 12.jpg.
            repeat(4) { i ->
                drawCircle(tint, (37 + i * 22) * u, Offset(w * 1.03f, h * .25f), style = Stroke(9 * u))
            }
            flower(w * .08f, h * 1.03f, 43 * u, 8)
        }
        "summary" -> {
            // Interlocking paper ribbons instead of another concentric-circle card.
            repeat(2) { i ->
                val x = w * (.8f + i * .14f)
                val ribbon = Path().apply {
                    moveTo(x, -20 * u); lineTo(x, h * .45f)
                    cubicTo(x, h * .78f, x - 55 * u, h * .78f, x - 55 * u, h * .45f)
                    lineTo(x - 55 * u, h * .2f)
                }
                drawPath(ribbon, tint, style = Stroke(12 * u, cap = StrokeCap.Round))
            }
            flower(w * .06f, h * .95f, 35 * u, 6)
        }
        "expense" -> {
            // Bold, quiet ribbon from the Fitness reference, cropped at both ends.
            val ribbon = Path().apply {
                moveTo(w * .56f, -h * .1f)
                cubicTo(w * .96f, h * .08f, w * .48f, h * .45f, w * .83f, h * .55f)
                cubicTo(w * 1.15f, h * .64f, w * .6f, h * .93f, w * .92f, h * 1.12f)
            }
            drawPath(ribbon, tint, style = Stroke(18 * u, cap = StrokeCap.Round))
            flower(-8 * u, h * .88f, 39 * u, 7)
        }
        "income" -> {
            // Larger organic petal clusters, not small repeated leaf doodles.
            flower(w * .94f, h * .27f, 65 * u, 5)
            flower(w * .76f, h * .91f, 42 * u, 6)
            rotate(-28f, Offset(w * .96f, h * .73f)) {
                drawOval(tint, Offset(w * .96f - 15 * u, h * .73f - 50 * u), Size(30 * u, 100 * u))
            }
        }
        "heatmap" -> {
            // Tonal folded fans: broad enough to read through the grid gaps.
            repeat(4) { i ->
                val x = w * .88f
                val y = h * .72f
                rotate(i * 38f - 70f, Offset(x, y)) {
                    drawOval(tint, Offset(x - 14 * u, y - 67 * u), Size(28 * u, 74 * u))
                }
            }
            repeat(3) { i ->
                drawArc(tint, 270f, 180f, false, Offset(-45 * u + i * 14 * u, h * .12f), Size(100 * u, 100 * u), style = Stroke(5 * u))
            }
        }
        "categories" -> {
            // A large petal seal and offset checker fragment from 12.jpg.
            flower(w * .93f, h * .14f, 69 * u, 8)
            repeat(4) { row ->
                repeat(5) { col ->
                    if ((row + col) % 2 == 0) drawRect(tint,
                        Offset(w * .37f + col * 22 * u, h - (4 - row) * 22 * u), Size(22 * u, 22 * u))
                }
            }
            repeat(3) { i ->
                drawCircle(tint, (28 + i * 18) * u, Offset(-12 * u, h * .52f), style = Stroke(7 * u))
            }
        }
    }
}

package dev.kevin.kevbercail.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevbercail.ui.theme.BercailColors

/** Humeurs et poses de Kossi, le castor bâtisseur. */
enum class Mood {
    /** Content, les pattes jointes. */
    HAPPY,

    /** Les deux pattes en l'air, bouche ouverte. */
    CHEER,

    /** Une planche sur l'épaule, un clin d'œil. */
    PROUD,

    /** Patte au menton, il réfléchit (pause, indice). */
    THINK,
}

/**
 * Kossi, le castor bâtisseur de la rivière : casque de chantier jaune, grandes incisives, queue plate
 * en pagaie. Dessiné en code, il reste net à toutes les tailles et change de pose selon le moment.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawBeaver(mood) }
}

/** Repère de 100 x 100 unités centré dans le cadre. */
private class Frame(
    scope: DrawScope,
) {
    val u = scope.size.minDimension / UNITS
    private val left = (scope.size.width - UNITS * u) / 2
    private val top = (scope.size.height - UNITS * u) / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun size(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)
}

private fun DrawScope.drawBeaver(mood: Mood) {
    val f = Frame(this)
    drawOval(BercailColors.Shadow, f.at(18f, 90f), f.size(64f, 8f))
    drawTail(f)
    if (mood == Mood.PROUD) drawPlank(f)
    // Corps et ventre.
    drawOval(BercailColors.WoodDark, f.at(22f, 46f), f.size(56f, 48f))
    drawOval(BercailColors.Fur, f.at(24f, 47.5f), f.size(52f, 44f))
    drawOval(BercailColors.FurLight, f.at(34f, 58f), f.size(32f, 32f))
    // Pieds.
    drawOval(BercailColors.WoodDark, f.at(28f, 86f), f.size(16f, 8f))
    drawOval(BercailColors.WoodDark, f.at(56f, 86f), f.size(16f, 8f))
    drawHead(f, mood)
    drawPaws(f, mood)
}

/** La queue plate, quadrillée comme une pagaie. */
private fun DrawScope.drawTail(f: Frame) {
    rotate(TAIL_TILT, f.at(70f, 80f)) {
        drawRoundRect(BercailColors.WoodDark, f.at(64f, 70f), f.size(30f, 18f), CornerRadius(9 * f.u))
        for (i in 1..3) {
            val x = 64f + i * 7.5f
            drawLine(BercailColors.Ink.copy(alpha = 0.35f), f.at(x, 72f), f.at(x, 86f), 1.2f * f.u)
        }
        drawLine(BercailColors.Ink.copy(alpha = 0.35f), f.at(67f, 79f), f.at(91f, 79f), 1.2f * f.u)
    }
}

private fun DrawScope.drawPlank(f: Frame) {
    rotate(PLANK_TILT, f.at(50f, 40f)) {
        drawRoundRect(BercailColors.WoodDark, f.at(2f, 30f), f.size(96f, 11f), CornerRadius(2.5f * f.u))
        drawRoundRect(BercailColors.WoodLight, f.at(3f, 31f), f.size(94f, 9f), CornerRadius(2f * f.u))
        drawLine(BercailColors.Wood, f.at(8f, 35.5f), f.at(92f, 35.5f), 1.2f * f.u)
    }
}

@Suppress("LongMethod")
private fun DrawScope.drawHead(
    f: Frame,
    mood: Mood,
) {
    // Oreilles, tête.
    drawCircle(BercailColors.WoodDark, 7f * f.u, f.at(29f, 20f))
    drawCircle(BercailColors.WoodDark, 7f * f.u, f.at(71f, 20f))
    drawCircle(BercailColors.WoodDark, 27f * f.u, f.at(50f, 38f))
    drawCircle(BercailColors.Fur, 25.5f * f.u, f.at(50f, 38f))
    // Casque de chantier.
    val helmet = Path()
    helmet.moveTo(f.at(25f, 27f).x, f.at(25f, 27f).y)
    helmet.cubicTo(f.at(26f, 6f).x, f.at(26f, 6f).y, f.at(74f, 6f).x, f.at(74f, 6f).y, f.at(75f, 27f).x, f.at(75f, 27f).y)
    helmet.close()
    drawPath(helmet, BercailColors.Sun)
    drawRoundRect(BercailColors.SunDeep, f.at(20f, 25f), f.size(60f, 5.5f), CornerRadius(2.75f * f.u))
    drawRoundRect(BercailColors.SunDeep, f.at(46f, 9f), f.size(8f, 17f), CornerRadius(3f * f.u))
    // Museau, nez, dents.
    drawOval(BercailColors.FurLight, f.at(36f, 41f), f.size(28f, 19f))
    drawRoundRect(BercailColors.White, f.at(44.6f, 52f), f.size(5f, 8f), CornerRadius(1.2f * f.u))
    drawRoundRect(BercailColors.White, f.at(50.4f, 52f), f.size(5f, 8f), CornerRadius(1.2f * f.u))
    drawLine(BercailColors.SandLine, f.at(50f, 52.5f), f.at(50f, 59.5f), 0.8f * f.u)
    drawOval(BercailColors.Ink, f.at(44f, 42f), f.size(12f, 7.5f))
    drawCircle(BercailColors.White.copy(alpha = 0.6f), 1.4f * f.u, f.at(47.5f, 43.8f))
    drawMouth(f, mood)
    drawEyes(f, mood)
    // Joues.
    drawCircle(BercailColors.ActionLight.copy(alpha = 0.35f), 4f * f.u, f.at(32f, 46f))
    drawCircle(BercailColors.ActionLight.copy(alpha = 0.35f), 4f * f.u, f.at(68f, 46f))
}

private fun DrawScope.drawMouth(
    f: Frame,
    mood: Mood,
) {
    val mouth = Path()
    val stroke = Stroke(2f * f.u, cap = StrokeCap.Round)
    when (mood) {
        Mood.CHEER -> {
            mouth.moveTo(f.at(41f, 50f).x, f.at(41f, 50f).y)
            mouth.quadraticTo(f.at(50f, 66f).x, f.at(50f, 66f).y, f.at(59f, 50f).x, f.at(59f, 50f).y)
            mouth.close()
            drawPath(mouth, BercailColors.Ink)
            drawRoundRect(BercailColors.White, f.at(44.6f, 50f), f.size(5f, 7f), CornerRadius(1.2f * f.u))
            drawRoundRect(BercailColors.White, f.at(50.4f, 50f), f.size(5f, 7f), CornerRadius(1.2f * f.u))
        }
        Mood.THINK -> drawLine(BercailColors.Ink, f.at(44f, 51f), f.at(55f, 50f), 2f * f.u, StrokeCap.Round)
        Mood.HAPPY, Mood.PROUD -> {
            mouth.moveTo(f.at(40f, 49f).x, f.at(40f, 49f).y)
            mouth.quadraticTo(f.at(50f, 55f).x, f.at(50f, 55f).y, f.at(60f, 49f).x, f.at(60f, 49f).y)
            drawPath(mouth, BercailColors.Ink, style = stroke)
        }
    }
}

private fun DrawScope.drawEyes(
    f: Frame,
    mood: Mood,
) {
    val gaze =
        when (mood) {
            Mood.THINK -> Offset(1.5f * f.u, -1.8f * f.u)
            else -> Offset.Zero
        }
    for ((index, x) in listOf(39f, 61f).withIndex()) {
        val closed = mood == Mood.CHEER || (mood == Mood.PROUD && index == 1)
        if (closed) {
            // Œil rieur : un arc.
            val arc = Path()
            arc.moveTo(f.at(x - 4.5f, 35f).x, f.at(x - 4.5f, 35f).y)
            arc.quadraticTo(f.at(x, 29f).x, f.at(x, 29f).y, f.at(x + 4.5f, 35f).x, f.at(x + 4.5f, 35f).y)
            drawPath(arc, BercailColors.Ink, style = Stroke(2.4f * f.u, cap = StrokeCap.Round))
        } else {
            drawCircle(BercailColors.White, 6f * f.u, f.at(x, 34f))
            drawCircle(BercailColors.Ink, 3.4f * f.u, f.at(x, 34.5f) + gaze)
            drawCircle(BercailColors.White, 1.2f * f.u, f.at(x - 1.2f, 33.2f) + gaze)
        }
    }
}

private fun DrawScope.drawPaws(
    f: Frame,
    mood: Mood,
) {
    val paw = 5.5f * f.u
    when (mood) {
        Mood.HAPPY -> {
            drawCircle(BercailColors.WoodDark, paw, f.at(42f, 66f))
            drawCircle(BercailColors.WoodDark, paw, f.at(58f, 66f))
        }
        Mood.CHEER -> {
            drawLine(BercailColors.Fur, f.at(28f, 58f), f.at(14f, 40f), 8f * f.u, StrokeCap.Round)
            drawLine(BercailColors.Fur, f.at(72f, 58f), f.at(86f, 40f), 8f * f.u, StrokeCap.Round)
            drawCircle(BercailColors.WoodDark, paw, f.at(13f, 38f))
            drawCircle(BercailColors.WoodDark, paw, f.at(87f, 38f))
        }
        Mood.PROUD -> {
            drawCircle(BercailColors.WoodDark, paw, f.at(28f, 52f))
            drawCircle(BercailColors.WoodDark, paw, f.at(58f, 68f))
        }
        Mood.THINK -> {
            drawLine(BercailColors.Fur, f.at(62f, 70f), f.at(58f, 60f), 8f * f.u, StrokeCap.Round)
            drawCircle(BercailColors.WoodDark, paw, f.at(58f, 59f))
            drawCircle(BercailColors.WoodDark, paw, f.at(40f, 68f))
        }
    }
}

private const val UNITS = 100f
private const val TAIL_TILT = -18f
private const val PLANK_TILT = -24f

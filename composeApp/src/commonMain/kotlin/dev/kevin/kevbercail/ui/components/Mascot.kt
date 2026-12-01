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

/** Humeurs et poses de Wouri, le chien de berger. */
enum class Mood {
    /** Assis, content, la langue un peu sortie. */
    HAPPY,

    /** Les deux pattes en l'air, il aboie de joie. */
    CHEER,

    /** Son bâton de berger contre l'épaule, un clin d'œil. */
    PROUD,

    /** Une oreille dressée, la tête penchée : il réfléchit (pause, indice). */
    THINK,
}

/**
 * Wouri, le chien de berger du village : pelage fauve et poitrail blanc, oreilles tombantes, foulard
 * jaune noué au cou, et le bâton du berger qu'il garde fièrement. Dessiné en code, il reste net à
 * toutes les tailles et change de pose selon le moment.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawDog(mood) }
}

/** Repère de 100 x 100 unités centré dans le cadre. */
internal class MascotFrame(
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

private fun DrawScope.drawDog(mood: Mood) {
    val f = MascotFrame(this)
    drawOval(BercailColors.Shadow, f.at(16f, 90f), f.size(68f, 8f))
    drawTail(f, mood)
    if (mood == Mood.PROUD) drawStaff(f)
    // Corps assis et poitrail blanc.
    drawOval(BercailColors.FurDark, f.at(23f, 48f), f.size(54f, 46f))
    drawOval(BercailColors.Fur, f.at(25f, 49.5f), f.size(50f, 42f))
    drawOval(BercailColors.Wool, f.at(36f, 54f), f.size(28f, 34f))
    // Pattes arrière.
    drawOval(BercailColors.FurDark, f.at(24f, 84f), f.size(20f, 9f))
    drawOval(BercailColors.FurDark, f.at(56f, 84f), f.size(20f, 9f))
    drawOval(BercailColors.Wool, f.at(26f, 85f), f.size(15f, 6.5f))
    drawOval(BercailColors.Wool, f.at(59f, 85f), f.size(15f, 6.5f))
    drawScarf(f)
    drawHead(f, mood)
    drawPaws(f, mood)
}

/** La queue en panache, qui remue plus haut quand il est content. */
private fun DrawScope.drawTail(
    f: MascotFrame,
    mood: Mood,
) {
    val tilt = if (mood == Mood.CHEER || mood == Mood.HAPPY) TAIL_UP else TAIL_DOWN
    rotate(tilt, f.at(72f, 80f)) {
        drawOval(BercailColors.FurDark, f.at(68f, 62f), f.size(14f, 26f))
        drawOval(BercailColors.Fur, f.at(69.5f, 63f), f.size(11f, 23f))
        drawOval(BercailColors.Wool, f.at(71f, 62f), f.size(8f, 8f))
    }
}

/** Le bâton du berger, poli par les années, avec sa crosse. */
private fun DrawScope.drawStaff(f: MascotFrame) {
    rotate(STAFF_TILT, f.at(20f, 60f)) {
        drawLine(BercailColors.Post, f.at(18f, 18f), f.at(18f, 94f), 4.2f * f.u, StrokeCap.Round)
        drawLine(BercailColors.RailLight, f.at(17.2f, 22f), f.at(17.2f, 90f), 1.4f * f.u, StrokeCap.Round)
        val crook = Path()
        crook.moveTo(f.at(18f, 18f).x, f.at(18f, 18f).y)
        crook.cubicTo(f.at(18f, 6f).x, f.at(18f, 6f).y, f.at(31f, 6f).x, f.at(31f, 6f).y, f.at(30f, 15f).x, f.at(30f, 15f).y)
        drawPath(crook, BercailColors.Post, style = Stroke(4.2f * f.u, cap = StrokeCap.Round))
    }
}

/** Le foulard jaune noué au cou, avec un liseré à motif. */
private fun DrawScope.drawScarf(f: MascotFrame) {
    drawRoundRect(BercailColors.SunDeep, f.at(30f, 52f), f.size(40f, 8f), CornerRadius(4f * f.u))
    drawRoundRect(BercailColors.Sun, f.at(31f, 52.5f), f.size(38f, 6f), CornerRadius(3f * f.u))
    val knot = Path()
    knot.moveTo(f.at(44f, 57f).x, f.at(44f, 57f).y)
    knot.lineTo(f.at(56f, 57f).x, f.at(56f, 57f).y)
    knot.lineTo(f.at(50f, 68f).x, f.at(50f, 68f).y)
    knot.close()
    drawPath(knot, BercailColors.SunDeep)
    for (i in 0..4) drawCircle(BercailColors.ClueDone, 0.9f * f.u, f.at(36f + i * 7f, 55.5f))
}

private fun DrawScope.drawPaws(
    f: MascotFrame,
    mood: Mood,
) {
    val paw = 5f * f.u
    when (mood) {
        Mood.HAPPY -> {
            drawLine(BercailColors.Fur, f.at(42f, 72f), f.at(42f, 86f), 8f * f.u, StrokeCap.Round)
            drawLine(BercailColors.Fur, f.at(58f, 72f), f.at(58f, 86f), 8f * f.u, StrokeCap.Round)
            drawCircle(BercailColors.Wool, paw, f.at(42f, 88f))
            drawCircle(BercailColors.Wool, paw, f.at(58f, 88f))
        }
        Mood.CHEER -> {
            drawLine(BercailColors.Fur, f.at(30f, 62f), f.at(15f, 42f), 8f * f.u, StrokeCap.Round)
            drawLine(BercailColors.Fur, f.at(70f, 62f), f.at(85f, 42f), 8f * f.u, StrokeCap.Round)
            drawCircle(BercailColors.Wool, paw, f.at(14f, 40f))
            drawCircle(BercailColors.Wool, paw, f.at(86f, 40f))
        }
        Mood.PROUD -> {
            drawLine(BercailColors.Fur, f.at(32f, 66f), f.at(22f, 60f), 8f * f.u, StrokeCap.Round)
            drawCircle(BercailColors.Wool, paw, f.at(21f, 59f))
            drawCircle(BercailColors.Wool, paw, f.at(58f, 88f))
        }
        Mood.THINK -> {
            drawLine(BercailColors.Fur, f.at(60f, 72f), f.at(57f, 62f), 8f * f.u, StrokeCap.Round)
            drawCircle(BercailColors.Wool, paw, f.at(57f, 60f))
            drawCircle(BercailColors.Wool, paw, f.at(42f, 88f))
        }
    }
}

private const val UNITS = 100f
private const val TAIL_UP = -35f
private const val TAIL_DOWN = 10f
private const val STAFF_TILT = -8f

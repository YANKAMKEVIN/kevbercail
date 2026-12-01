package dev.kevin.kevbercail.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevbercail.ui.theme.BercailColors

/** La tête de Wouri : oreilles tombantes (une dressée quand il réfléchit), liste blanche, truffe et regard. */
internal fun DrawScope.drawHead(
    f: MascotFrame,
    mood: Mood,
) {
    val tilt = if (mood == Mood.THINK) HEAD_TILT else 0f
    rotate(tilt, f.at(50f, 50f)) {
        drawEars(f, mood)
        drawOval(BercailColors.FurDark, f.at(24f, 12f), f.size(52f, 46f))
        drawOval(BercailColors.Fur, f.at(25.5f, 13.5f), f.size(49f, 43f))
        // Liste blanche du front au museau.
        val blaze = Path()
        blaze.moveTo(f.at(47f, 14f).x, f.at(47f, 14f).y)
        blaze.lineTo(f.at(53f, 14f).x, f.at(53f, 14f).y)
        blaze.lineTo(f.at(58f, 40f).x, f.at(58f, 40f).y)
        blaze.lineTo(f.at(42f, 40f).x, f.at(42f, 40f).y)
        blaze.close()
        drawPath(blaze, BercailColors.Wool)
        drawOval(BercailColors.Wool, f.at(36f, 36f), f.size(28f, 19f))
        // Truffe.
        drawOval(BercailColors.FurDark, f.at(44.5f, 37f), f.size(11f, 7.5f))
        drawCircle(BercailColors.White.copy(alpha = 0.6f), 1.3f * f.u, f.at(47.5f, 38.6f))
        drawMouth(f, mood)
        drawEyes(f, mood)
        drawCircle(BercailColors.ClueOver.copy(alpha = 0.22f), 3.5f * f.u, f.at(33f, 41f))
        drawCircle(BercailColors.ClueOver.copy(alpha = 0.22f), 3.5f * f.u, f.at(67f, 41f))
    }
}

private fun DrawScope.drawEars(
    f: MascotFrame,
    mood: Mood,
) {
    // Oreille gauche tombante.
    rotate(EAR_DROOP, f.at(28f, 18f)) {
        drawOval(BercailColors.FurDark, f.at(18f, 14f), f.size(14f, 26f))
    }
    if (mood == Mood.THINK) {
        // Oreille droite dressée : il écoute, il cherche.
        val ear = Path()
        ear.moveTo(f.at(64f, 20f).x, f.at(64f, 20f).y)
        ear.lineTo(f.at(76f, 0f).x, f.at(76f, 0f).y)
        ear.lineTo(f.at(78f, 22f).x, f.at(78f, 22f).y)
        ear.close()
        drawPath(ear, BercailColors.FurDark)
    } else {
        rotate(-EAR_DROOP, f.at(72f, 18f)) {
            drawOval(BercailColors.FurDark, f.at(68f, 14f), f.size(14f, 26f))
        }
    }
}

private fun DrawScope.drawMouth(
    f: MascotFrame,
    mood: Mood,
) {
    val stroke = Stroke(1.8f * f.u, cap = StrokeCap.Round)
    when (mood) {
        Mood.CHEER -> {
            val mouth = Path()
            mouth.moveTo(f.at(42f, 46f).x, f.at(42f, 46f).y)
            mouth.quadraticTo(f.at(50f, 60f).x, f.at(50f, 60f).y, f.at(58f, 46f).x, f.at(58f, 46f).y)
            mouth.close()
            drawPath(mouth, BercailColors.FurDark)
            drawOval(BercailColors.ClueOver.copy(alpha = 0.8f), f.at(46f, 50f), f.size(8f, 7f))
        }
        Mood.THINK -> drawLine(BercailColors.FurDark, f.at(45f, 48f), f.at(55f, 47f), 1.8f * f.u, StrokeCap.Round)
        Mood.HAPPY, Mood.PROUD -> {
            val mouth = Path()
            mouth.moveTo(f.at(42f, 45f).x, f.at(42f, 45f).y)
            mouth.quadraticTo(f.at(46f, 49f).x, f.at(46f, 49f).y, f.at(50f, 45f).x, f.at(50f, 45f).y)
            mouth.quadraticTo(f.at(54f, 49f).x, f.at(54f, 49f).y, f.at(58f, 45f).x, f.at(58f, 45f).y)
            drawPath(mouth, BercailColors.FurDark, style = stroke)
            if (mood == Mood.HAPPY) drawOval(BercailColors.ClueOver.copy(alpha = 0.75f), f.at(47.5f, 47f), f.size(5f, 6f))
        }
    }
}

private fun DrawScope.drawEyes(
    f: MascotFrame,
    mood: Mood,
) {
    val gaze = if (mood == Mood.THINK) Offset(1.4f * f.u, -1.6f * f.u) else Offset.Zero
    for ((index, x) in listOf(39f, 61f).withIndex()) {
        val closed = mood == Mood.CHEER || (mood == Mood.PROUD && index == 1)
        if (closed) {
            val arc = Path()
            arc.moveTo(f.at(x - 4.5f, 30f).x, f.at(x - 4.5f, 30f).y)
            arc.quadraticTo(f.at(x, 24f).x, f.at(x, 24f).y, f.at(x + 4.5f, 30f).x, f.at(x + 4.5f, 30f).y)
            drawPath(arc, BercailColors.FurDark, style = Stroke(2.4f * f.u, cap = StrokeCap.Round))
        } else {
            drawCircle(BercailColors.White, 5.6f * f.u, f.at(x, 29f))
            drawCircle(BercailColors.FurDark, 3.4f * f.u, f.at(x, 29.5f) + gaze)
            drawCircle(BercailColors.White, 1.2f * f.u, f.at(x - 1.2f, 28.2f) + gaze)
        }
    }
}

private const val HEAD_TILT = -10f
private const val EAR_DROOP = 18f

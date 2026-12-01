package dev.kevin.kevbercail.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.ui.theme.BercailColors
import kotlin.math.PI
import kotlin.math.sin

/** Ce que montre un chiffre : jamais la couleur seule, chaque état a aussi son symbole. */
enum class ClueLook(
    val fill: Color,
    val rim: Color,
    val digit: Color,
) {
    /** Il lui manque de la clôture : pierre claire, sans symbole. */
    OPEN(BercailColors.ClueOpen, BercailColors.CreamLine, BercailColors.Ink),

    /** Son compte est bon : vert, avec une coche. */
    DONE(BercailColors.ClueDone, BercailColors.Post, BercailColors.White),

    /** Trop de clôture : rouge, avec un point d'exclamation. */
    OVER(BercailColors.ClueOver, BercailColors.Post, BercailColors.White),
    ;

    companion object {
        fun of(missing: Int): ClueLook =
            when {
                missing > 0 -> OPEN
                missing == 0 -> DONE
                else -> OVER
            }
    }
}

/** Un chiffre posé sur une pierre ronde au milieu de sa case ; [pop] le fait rebondir quand il a son compte. */
fun DrawScope.drawClue(
    g: BoardGeometry,
    cell: Int,
    look: ClueLook,
    digit: TextLayoutResult,
    pop: Float,
) {
    val center = g.center(cell).offset()
    val bounce = if (pop in 0f..1f) 1f + POP_GROW * sin(pop * PI.toFloat()) else 1f
    val r = g.cell * STONE * bounce
    drawCircle(BercailColors.Shadow, r * 1.05f, center + Offset(0f, r * 0.14f))
    drawCircle(look.rim, r, center)
    drawCircle(look.fill, r * 0.88f, center)
    drawText(digit, color = look.digit, topLeft = Offset(center.x - digit.size.width / 2f, center.y - digit.size.height / 2f))
    val badge = center + Offset(r * 0.78f, -r * 0.78f)
    val s = r * 0.36f
    when (look) {
        ClueLook.OPEN -> Unit
        ClueLook.DONE -> {
            drawBadge(badge, s)
            val path = Path()
            path.moveTo(badge.x - s * 0.5f, badge.y)
            path.lineTo(badge.x - s * 0.1f, badge.y + s * 0.42f)
            path.lineTo(badge.x + s * 0.55f, badge.y - s * 0.4f)
            drawPath(path, BercailColors.ClueDone, style = Stroke(s * 0.32f, cap = StrokeCap.Round))
        }
        ClueLook.OVER -> {
            drawBadge(badge, s)
            drawLine(
                BercailColors.ClueOver,
                Offset(badge.x, badge.y - s * 0.55f),
                Offset(badge.x, badge.y + s * 0.12f),
                s * 0.3f,
                StrokeCap.Round,
            )
            drawCircle(BercailColors.ClueOver, s * 0.16f, Offset(badge.x, badge.y + s * 0.5f))
        }
    }
}

private fun DrawScope.drawBadge(
    c: Offset,
    s: Float,
) {
    drawCircle(BercailColors.Post, s * 1.12f, c)
    drawCircle(BercailColors.Paper, s, c)
}

/** Un mouton : toison en nuage, tête sombre, petites oreilles ; [pop] le fait sauter de joie. */
fun DrawScope.drawSheep(
    g: BoardGeometry,
    cell: Int,
    pop: Float,
) {
    val hop = if (pop in 0f..1f) sin(pop * PI.toFloat()) * g.cell * HOP else 0f
    val c = g.center(cell).offset() + Offset(0f, -hop)
    val u = g.cell
    drawOval(BercailColors.Shadow, Offset(c.x - u * 0.26f, c.y + u * 0.2f + hop), Size(u * 0.52f, u * 0.1f))
    // Pattes.
    for (dx in listOf(-0.13f, 0.11f)) {
        drawLine(
            BercailColors.Face,
            Offset(c.x + dx * u, c.y + u * 0.08f),
            Offset(
                c.x + dx * u,
                c.y + u * 0.22f,
            ),
            u * 0.045f,
            StrokeCap.Round,
        )
    }
    // Toison : des bouclettes autour d'un corps rond.
    val puffs = listOf(-0.16f to -0.02f, -0.06f to -0.1f, 0.06f to -0.1f, 0.15f to -0.02f, 0.08f to 0.07f, -0.08f to 0.07f)
    for ((dx, dy) in puffs) drawCircle(BercailColors.WoolShade, u * 0.115f, Offset(c.x + dx * u, c.y + dy * u))
    for ((dx, dy) in puffs) drawCircle(BercailColors.Wool, u * 0.1f, Offset(c.x + dx * u, c.y + dy * u - u * 0.01f))
    drawCircle(BercailColors.Wool, u * 0.14f, c)
    // Tête.
    val head = Offset(c.x - u * 0.2f, c.y - u * 0.06f)
    drawOval(BercailColors.Face, Offset(head.x - u * 0.13f, head.y - u * 0.04f), Size(u * 0.08f, u * 0.05f))
    drawOval(BercailColors.Face, Offset(head.x + u * 0.03f, head.y - u * 0.06f), Size(u * 0.08f, u * 0.05f))
    drawOval(BercailColors.Face, Offset(head.x - u * 0.07f, head.y - u * 0.06f), Size(u * 0.14f, u * 0.17f))
    drawCircle(BercailColors.Wool, u * 0.05f, Offset(head.x, head.y - u * 0.07f))
    drawCircle(BercailColors.White, u * 0.018f, Offset(head.x - u * 0.03f, head.y))
    drawCircle(BercailColors.White, u * 0.018f, Offset(head.x + u * 0.03f, head.y))
}

/** Un loup : tête grise aux oreilles pointues, museau allongé, yeux jaunes ; [caught] : il est du mauvais côté, il grimace. */
fun DrawScope.drawWolf(
    g: BoardGeometry,
    cell: Int,
    caught: Boolean,
) {
    val c = g.center(cell).offset()
    val u = g.cell
    drawOval(BercailColors.Shadow, Offset(c.x - u * 0.24f, c.y + u * 0.2f), Size(u * 0.48f, u * 0.1f))
    // Oreilles pointues.
    for (side in listOf(-1f, 1f)) {
        val ear = Path()
        ear.moveTo(c.x + side * u * 0.06f, c.y - u * 0.12f)
        ear.lineTo(c.x + side * u * 0.2f, c.y - u * 0.3f)
        ear.lineTo(c.x + side * u * 0.22f, c.y - u * 0.04f)
        ear.close()
        drawPath(ear, BercailColors.WolfDark)
    }
    // Tête et joues en pointe.
    val head = Path()
    head.moveTo(c.x - u * 0.24f, c.y - u * 0.08f)
    head.lineTo(c.x + u * 0.24f, c.y - u * 0.08f)
    head.lineTo(c.x + u * 0.14f, c.y + u * 0.12f)
    head.lineTo(c.x, c.y + u * 0.24f)
    head.lineTo(c.x - u * 0.14f, c.y + u * 0.12f)
    head.close()
    drawPath(head, BercailColors.Wolf)
    drawPath(head, BercailColors.WolfDark, style = Stroke(u * 0.025f))
    // Museau clair et truffe.
    drawOval(BercailColors.WolfLight, Offset(c.x - u * 0.07f, c.y + u * 0.04f), Size(u * 0.14f, u * 0.16f))
    drawCircle(BercailColors.FurDark, u * 0.03f, Offset(c.x, c.y + u * 0.17f))
    // Yeux jaunes, sourcils froncés.
    for (side in listOf(-1f, 1f)) {
        val eye = Offset(c.x + side * u * 0.09f, c.y - u * 0.01f)
        drawCircle(BercailColors.Sun, u * 0.035f, eye)
        drawCircle(BercailColors.FurDark, u * 0.016f, eye)
        val brow = if (caught) -0.02f else 0.02f
        drawLine(
            BercailColors.WolfDark,
            eye + Offset(-side * u * 0.05f, -u * (0.06f + brow)),
            eye + Offset(side * u * 0.04f, -u * 0.04f),
            u * 0.02f,
            StrokeCap.Round,
        )
    }
}

private const val STONE = 0.27f
private const val POP_GROW = 0.22f
private const val HOP = 0.12f

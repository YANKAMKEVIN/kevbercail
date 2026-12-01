package dev.kevin.kevbercail.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Link
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.scene.LinkPose
import dev.kevin.kevbercail.scene.Pt
import dev.kevin.kevbercail.ui.theme.BercailColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

fun Pt.offset(): Offset = Offset(x, y)

/** L'étang : l'eau, ses rides, les repères de la grille et quelques roseaux sur les berges. Décor fixe. */
fun DrawScope.drawPond(
    g: BoardGeometry,
    level: Level,
) {
    val pad = g.cell * 0.18f
    val corner = CornerRadius(g.cell * 0.6f)
    drawRoundRect(BercailColors.WaterDeep, Offset(g.left - pad, g.top - pad), Size(g.pondWidth + 2 * pad, g.pondHeight + 2 * pad), corner)
    drawRoundRect(
        BercailColors.Water,
        Offset(g.left - pad * 0.6f, g.top - pad * 0.6f),
        Size(
            g.pondWidth + pad * 1.2f,
            g.pondHeight + pad * 1.2f,
        ),
        corner,
    )
    // Rides : de petits arcs posés sur une case sur trois, toujours aux mêmes endroits.
    for (x in 0 until level.width) {
        for (y in 0 until level.height) {
            val c = Offset(g.left + (x + 0.5f) * g.cell, g.top + (y + 0.5f) * g.cell)
            if ((x * 7 + y * 3) % 5 == 0 && level.islandAt(x, y) == null) {
                drawArc(
                    BercailColors.WaterLine,
                    200f,
                    140f,
                    false,
                    Offset(c.x - g.cell * 0.28f, c.y - g.cell * 0.1f),
                    Size(g.cell * 0.56f, g.cell * 0.3f),
                    style = Stroke(g.cell * 0.045f, cap = StrokeCap.Round),
                )
            } else {
                drawCircle(BercailColors.WaterLine.copy(alpha = 0.7f), g.cell * 0.04f, c)
            }
        }
    }
    drawReeds(Offset(g.left - pad * 0.2f, g.top + g.pondHeight + pad * 0.2f), g.cell, 1f)
    drawReeds(Offset(g.left + g.pondWidth + pad * 0.2f, g.top - pad * 0.2f), g.cell, -1f)
}

private fun DrawScope.drawReeds(
    base: Offset,
    cell: Float,
    side: Float,
) {
    for (i in 0..2) {
        val x = base.x + side * i * cell * 0.14f
        val tip = Offset(x + side * cell * 0.08f * i, base.y - side * cell * (0.55f + 0.12f * i))
        drawLine(BercailColors.Reed, Offset(x, base.y), tip, cell * 0.05f, StrokeCap.Round)
        drawOval(
            BercailColors.WoodDark,
            Offset(tip.x - cell * 0.045f, tip.y - side * cell * 0.02f - cell * 0.08f),
            Size(
                cell * 0.09f,
                cell * 0.18f,
            ),
        )
    }
}

/** Où dessiner une planche : ses deux bouts, au ras des îles, décalés de [shift] vers le côté. */
private fun plankEnds(
    g: BoardGeometry,
    link: Link,
    shift: Float,
): Pair<Offset, Offset> {
    val a = g.center(link.a).offset()
    val b = g.center(link.b).offset()
    val r = g.islandRadius * 0.85f
    return if (link.horizontal) {
        Offset(a.x + r, a.y + shift) to Offset(b.x - r, b.y + shift)
    } else {
        Offset(a.x + shift, a.y + r) to Offset(b.x + shift, b.y - r)
    }
}

/** Une planche du castor : bois sombre, cœur clair, et des lattes en travers. [length] (0..1) la fait pousser. */
fun DrawScope.drawPlank(
    g: BoardGeometry,
    link: Link,
    shift: Float,
    length: Float = 1f,
    alpha: Float = 1f,
    tint: Color? = null,
) {
    if (length <= 0f || alpha <= 0f) return
    val (start, full) = plankEnds(g, link, shift)
    val end = Offset(start.x + (full.x - start.x) * length, start.y + (full.y - start.y) * length)
    val w = g.cell * 0.16f
    drawLine(tint ?: BercailColors.WoodDark, start, end, w, StrokeCap.Round, alpha = alpha)
    drawLine(tint?.copy(alpha = 0.6f) ?: BercailColors.WoodLight, start, end, w * 0.55f, StrokeCap.Round, alpha = alpha)
    val span = if (link.horizontal) end.x - start.x else end.y - start.y
    val step = g.cell * 0.3f
    var d = step / 2
    while (d < span) {
        val p = if (link.horizontal) Offset(start.x + d, start.y) else Offset(start.x, start.y + d)
        val half = w * 0.5f
        val (from, to) =
            if (link.horizontal) {
                Offset(p.x, p.y - half) to Offset(p.x, p.y + half)
            } else {
                Offset(p.x - half, p.y) to
                    Offset(p.x + half, p.y)
            }
        drawLine(BercailColors.WoodDark, from, to, g.cell * 0.025f, alpha = alpha * 0.8f)
        d += step
    }
}

/** Écart entre les deux planches d'un pont double. */
fun gap(g: BoardGeometry): Float = g.cell * 0.12f

/** Les ponts d'une liaison à l'instant présent : ils poussent, glissent de côté ou s'effacent. */
fun DrawScope.drawBridge(
    g: BoardGeometry,
    link: Link,
    pose: LinkPose,
) {
    val p = pose.progress.coerceIn(0f, 1f)
    val grow = BoardGeometry.overshoot(p).coerceAtMost(1f)
    val d = gap(g)
    when {
        pose.to == pose.from -> repeat(pose.to) { drawPlank(g, link, offsetOf(it, pose.to, d)) }
        pose.to > pose.from -> {
            // Un pont de plus : le premier glisse de côté, le nouveau pousse d'une île à l'autre.
            if (pose.from == 1) drawPlank(g, link, -d * p)
            drawPlank(g, link, offsetOf(pose.to - 1, pose.to, d), grow)
        }
        else -> {
            // Retrait : les planches en trop s'effacent, celle qui reste revient au milieu.
            if (pose.to == 1) drawPlank(g, link, -d * (1f - p))
            for (i in pose.to until pose.from) drawPlank(g, link, offsetOf(i, pose.from, d), alpha = 1f - p)
        }
    }
}

fun offsetOf(
    index: Int,
    count: Int,
    d: Float,
): Float =
    if (count < 2) {
        0f
    } else if (index == 0) {
        -d
    } else {
        d
    }

/** Refus : un trait rouge en pointillé là où le pont aurait croisé, qui s'efface. */
fun DrawScope.drawRefused(
    g: BoardGeometry,
    link: Link,
    fade: Float,
) {
    if (fade <= 0f) return
    val (a, b) = plankEnds(g, link, 0f)
    val shake = sin(fade * PI.toFloat() * 6f) * g.cell * 0.05f * fade
    val s = if (link.horizontal) Offset(0f, shake) else Offset(shake, 0f)
    drawLine(
        BercailColors.IslandOver,
        a + s,
        b + s,
        g.cell * 0.09f,
        StrokeCap.Round,
        PathEffect.dashPathEffect(floatArrayOf(g.cell * 0.16f, g.cell * 0.14f)),
        alpha = fade,
    )
}

/** Halo sous une liaison (indice, main du tutoriel, pont fautif). */
fun DrawScope.drawLinkGlow(
    g: BoardGeometry,
    link: Link,
    color: Color,
    strength: Float,
) {
    if (strength <= 0f) return
    val (a, b) = plankEnds(g, link, 0f)
    drawLine(color, a, b, g.cell * 0.5f, StrokeCap.Round, alpha = 0.55f * strength)
}

/** Fil tendu de l'île de départ jusqu'au doigt, tant qu'aucune voisine n'est visée. */
fun DrawScope.drawRope(
    g: BoardGeometry,
    from: Int,
    to: Offset,
) {
    val a = g.center(from).offset()
    val dx = to.x - a.x
    val dy = to.y - a.y
    val end = if (abs(dx) >= abs(dy)) Offset(to.x, a.y) else Offset(a.x, to.y)
    drawLine(
        BercailColors.WoodDark,
        a,
        end,
        g.cell * 0.05f,
        StrokeCap.Round,
        PathEffect.dashPathEffect(floatArrayOf(g.cell * 0.1f, g.cell * 0.1f)),
        alpha = 0.6f,
    )
}

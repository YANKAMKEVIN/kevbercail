package dev.kevin.kevbercail.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.scene.EdgePose
import dev.kevin.kevbercail.scene.Pt
import dev.kevin.kevbercail.ui.theme.BercailColors
import kotlin.math.sin

fun Pt.offset(): Offset = Offset(x, y)

/** Le pré : une bordure de terre battue, l'herbe, des touffes toujours aux mêmes endroits, la grille en pointillé léger. Décor fixe. */
fun DrawScope.drawField(g: BoardGeometry) {
    val grid = g.level.grid
    val pad = g.cell * 0.26f
    val corner = CornerRadius(g.cell * 0.3f)
    drawRoundRect(BercailColors.SoilDeep, Offset(g.left - pad, g.top - pad), Size(g.fieldWidth + 2 * pad, g.fieldHeight + 2 * pad), corner)
    drawRoundRect(
        BercailColors.Soil,
        Offset(g.left - pad * 0.7f, g.top - pad * 0.7f),
        Size(g.fieldWidth + pad * 1.4f, g.fieldHeight + pad * 1.4f),
        corner,
    )
    drawRect(BercailColors.Grass, Offset(g.left, g.top), Size(g.fieldWidth, g.fieldHeight))
    for (c in 0 until grid.cells) {
        val x = grid.cellX(c)
        val y = grid.cellY(c)
        if ((x + y) % 2 == 0) {
            drawRect(BercailColors.GrassLine.copy(alpha = 0.35f), Offset(g.left + x * g.cell, g.top + y * g.cell), Size(g.cell, g.cell))
        }
        if ((x * 7 + y * 3) % 5 == 0) drawTuft(g.center(c).offset() + Offset(g.cell * 0.28f, g.cell * 0.3f), g.cell)
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(g.cell * 0.06f, g.cell * 0.1f))
    for (e in 0 until grid.edges) {
        val (a, b) = grid.endsOf(e).let { g.vertex(it[0]).offset() to g.vertex(it[1]).offset() }
        drawLine(BercailColors.GrassDeep, a, b, g.cell * 0.02f, StrokeCap.Round, dash, alpha = 0.7f)
    }
}

/** Une touffe d'herbe : trois brins. */
private fun DrawScope.drawTuft(
    base: Offset,
    cell: Float,
) {
    for (i in -1..1) {
        drawLine(
            BercailColors.Leaf.copy(alpha = 0.55f),
            base,
            base + Offset(i * cell * 0.06f, -cell * (0.12f + 0.03f * (1 - i * i))),
            cell * 0.025f,
            StrokeCap.Round,
        )
    }
}

/** Une case dans l'enclos, une fois la victoire acquise : herbe plus claire, à l'abri. */
fun DrawScope.drawPen(
    g: BoardGeometry,
    cell: Int,
) {
    val grid = g.level.grid
    drawRect(
        BercailColors.GrassLine.copy(alpha = 0.8f),
        Offset(g.left + grid.cellX(cell) * g.cell, g.top + grid.cellY(cell) * g.cell),
        Size(g.cell, g.cell),
    )
}

private fun ends(
    g: BoardGeometry,
    edge: Int,
): Pair<Offset, Offset> =
    g.level.grid
        .endsOf(edge)
        .let { g.vertex(it[0]).offset() to g.vertex(it[1]).offset() }

/** Deux perches de bois entre deux piquets ; [length] (0..1) les fait pousser du premier piquet. */
fun DrawScope.drawRails(
    g: BoardGeometry,
    edge: Int,
    length: Float = 1f,
    alpha: Float = 1f,
    shine: Float = -1f,
) {
    if (length <= 0f || alpha <= 0f) return
    val (start, full) = ends(g, edge)
    val end = Offset(start.x + (full.x - start.x) * length, start.y + (full.y - start.y) * length)
    val horizontal = g.level.grid.isHorizontal(edge)
    val gap = g.cell * 0.055f
    val w = g.cell * 0.075f
    for (side in listOf(-1f, 1f)) {
        val shift = if (horizontal) Offset(0f, side * gap) else Offset(side * gap, 0f)
        drawLine(BercailColors.Post, start + shift, end + shift, w, StrokeCap.Round, alpha = alpha)
        drawLine(BercailColors.RailLight, start + shift, end + shift, w * 0.45f, StrokeCap.Round, alpha = alpha)
    }
    if (shine in 0f..1f) {
        drawLine(BercailColors.Sun, start, end, g.cell * 0.2f, StrokeCap.Round, alpha = 0.7f * sin(shine * PI_F))
    }
}

/** Une croix : « la clôture ne passe pas ici ». [scale] la fait apparaître. */
private fun DrawScope.drawCross(
    g: BoardGeometry,
    edge: Int,
    scale: Float,
    alpha: Float = 1f,
) {
    if (scale <= 0f || alpha <= 0f) return
    val m = g.middle(edge).offset()
    val r = g.cell * 0.09f * scale
    drawLine(BercailColors.InkSoft, m + Offset(-r, -r), m + Offset(r, r), g.cell * 0.035f, StrokeCap.Round, alpha = alpha)
    drawLine(BercailColors.InkSoft, m + Offset(-r, r), m + Offset(r, -r), g.cell * 0.035f, StrokeCap.Round, alpha = alpha)
}

/** Un côté à l'instant présent : la clôture pousse ou s'efface, la croix apparaît ou s'éteint. */
fun DrawScope.drawEdge(
    g: BoardGeometry,
    edge: Int,
    pose: EdgePose,
) {
    val p = pose.progress.coerceIn(0f, 1f)
    if (pose.bump in 0f..1f) drawEdgeGlow(g, edge, BercailColors.Sun, 1f - pose.bump)
    // Ce qui s'en va.
    if (pose.from != pose.to && p < 1f) {
        when (pose.from) {
            Mark.FENCE -> drawRails(g, edge, alpha = 1f - p)
            Mark.CROSS -> drawCross(g, edge, 1f, alpha = 1f - p)
            Mark.EMPTY -> Unit
        }
    }
    // Ce qui arrive (ou reste).
    val grow = if (pose.from == pose.to) 1f else BoardGeometry.overshoot(p).coerceAtMost(1f)
    when (pose.to) {
        Mark.FENCE -> drawRails(g, edge, length = if (pose.from == pose.to) 1f else p.coerceAtLeast(0.001f), shine = pose.shine)
        Mark.CROSS -> drawCross(g, edge, grow)
        Mark.EMPTY -> Unit
    }
}

/** Halo sous un côté (indice, main du tutoriel, faute, gomme). */
fun DrawScope.drawEdgeGlow(
    g: BoardGeometry,
    edge: Int,
    color: Color,
    strength: Float,
) {
    if (strength <= 0f) return
    val (a, b) = ends(g, edge)
    drawLine(color, a, b, g.cell * 0.3f, StrokeCap.Round, alpha = 0.55f * strength)
}

/** Un piquet planté au sommet ; plus gros quand la clôture y passe. */
fun DrawScope.drawPost(
    g: BoardGeometry,
    vertex: Int,
    used: Boolean,
) {
    val c = g.vertex(vertex).offset()
    val r = g.cell * if (used) 0.085f else 0.05f
    if (used) drawCircle(BercailColors.Shadow, r * 1.15f, c + Offset(0f, r * 0.35f))
    drawCircle(if (used) BercailColors.Post else BercailColors.GrassDeep, r, c)
    if (used) drawCircle(BercailColors.RailLight, r * 0.45f, c + Offset(-r * 0.2f, -r * 0.25f))
}

/** Anneau autour d'un piquet : jaune pour l'indice, pointillé rouge pour une clôture qui se ramifie. */
fun DrawScope.drawVertexRing(
    g: BoardGeometry,
    vertex: Int,
    color: Color,
    strength: Float,
    dashed: Boolean = false,
) {
    drawCircle(
        color,
        g.cell * 0.2f,
        g.vertex(vertex).offset(),
        alpha = 0.4f + 0.6f * strength,
        style = ringStroke(g, dashed),
    )
}

/** Anneau autour d'une case : jaune pour l'indice, pointillé rouge pour une règle enfreinte. */
fun DrawScope.drawCellRing(
    g: BoardGeometry,
    cell: Int,
    color: Color,
    strength: Float,
    dashed: Boolean = false,
) {
    drawCircle(
        color,
        g.cell * (0.4f + 0.03f * strength),
        g.center(cell).offset(),
        alpha = 0.4f + 0.6f * strength,
        style = ringStroke(g, dashed),
    )
}

private fun ringStroke(
    g: BoardGeometry,
    dashed: Boolean,
): Stroke =
    Stroke(
        g.cell * 0.06f,
        cap = StrokeCap.Round,
        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(g.cell * 0.1f, g.cell * 0.08f)) else null,
    )

private const val PI_F = 3.1415927f

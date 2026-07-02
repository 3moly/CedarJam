package com.moly3.cedarjam.core.graphengine.engines

import com.moly3.cedarjam.core.graphengine.AbstractGraphEngine
import com.moly3.cedarjam.core.graphengine.GraphEngineConfig
import com.moly3.cedarjam.core.graphengine.GraphSolver
import com.moly3.cedarjam.core.graphengine.SolveContext
import kotlin.math.sqrt

/**
 * **Idea #3 — the architect (stress majorization / SMACOF).**
 *
 * Not perpetual physics. It computes graph-theoretic (BFS shortest-path) target distances
 * between every pair of nodes, then each frame runs one localized **majorization** sweep
 * that moves each node toward the position minimising layout stress. Stress decreases
 * monotonically, so the layout **converges to a deterministic, crossing-minimal map and
 * then freezes — with zero idle jiggle**. The most "settled" of the three, and the nicest
 * for a fixed reference map of ≤300 notes (also used headless for the workspace mini-graph).
 *
 * Dragging relaxes locally (shared [com.moly3.cedarjam.core.graphengine.DragController]) and
 * release never reflows the whole map — the node stays pinned where you dropped it.
 */
class AnchorEngine<Id, Data>(
    config: GraphEngineConfig = GraphEngineConfig.Anchor,
) : AbstractGraphEngine<Id, Data>(config, AnchorSolver())

internal class AnchorSolver : GraphSolver {
    /** Capped BFS hop distance between every pair, row-major n×n. 0 on the diagonal. */
    private var graphDist = FloatArray(0)
    private var dim = 0

    // BFS scratch.
    private var queue = IntArray(0)
    private var bfsDist = IntArray(0)

    override fun reset() {
        graphDist = FloatArray(0)
        dim = 0
    }

    override fun onStructureChanged(ctx: SolveContext) {
        val n = ctx.nodeCount
        dim = n
        if (n == 0) return
        if (graphDist.size < n * n) graphDist = FloatArray(n * n)
        if (queue.size < n) { queue = IntArray(n); bfsDist = IntArray(n) }

        val off = ctx.connectionsOffset
        val flat = ctx.connectionsFlat
        for (s in 0 until n) {
            for (i in 0 until n) bfsDist[i] = -1
            var head = 0; var tail = 0
            queue[tail++] = s
            bfsDist[s] = 0
            while (head < tail) {
                val u = queue[head++]
                val d = bfsDist[u]
                if (d >= MAX_HOPS) continue
                for (k in off[u] until off[u + 1]) {
                    val v = flat[k]
                    if (bfsDist[v] == -1) {
                        bfsDist[v] = d + 1
                        queue[tail++] = v
                    }
                }
            }
            val row = s * n
            for (t in 0 until n) {
                val d = bfsDist[t]
                graphDist[row + t] = if (d <= 0) (if (t == s) 0f else MAX_HOPS.toFloat()) else d.toFloat()
            }
        }
    }

    override fun solve(ctx: SolveContext): Float {
        val n = ctx.nodeCount
        if (n < 2) return 0f
        if (dim != n || graphDist.size < n * n) onStructureChanged(ctx)

        val b = ctx.buffers
        val posX = b.posX; val posY = b.posY
        val dragged = ctx.draggedIndex
        val ideal = ctx.settings.linkDistance
        val maxDisp = ctx.config.maxDisplacementPerFrame
        val maxDispSq = maxDisp * maxDisp

        var energy = 0f
        // Gauss-Seidel majorization: update each node in place against the (partly updated) rest.
        for (i in 0 until n) {
            if (i == dragged) continue
            val row = i * n
            val xi = posX[i]; val yi = posY[i]
            var numX = 0f; var numY = 0f; var denom = 0f
            for (j in 0 until n) {
                if (j == i) continue
                val gd = graphDist[row + j]
                if (gd <= 0f) continue
                val w = 1f / (gd * gd)
                val target = gd * ideal
                var dx = xi - posX[j]; var dy = yi - posY[j]
                var len = sqrt(dx * dx + dy * dy)
                if (len < MIN_LEN) { dx = MIN_LEN; dy = 0f; len = MIN_LEN }
                val inv = target / len
                numX += w * (posX[j] + dx * inv)
                numY += w * (posY[j] + dy * inv)
                denom += w
            }
            if (denom <= 0f) continue
            var nx = numX / denom
            var ny = numY / denom
            // Cap the per-frame move so a big initial correction animates rather than teleports.
            var mvX = nx - xi; var mvY = ny - yi
            val mvSq = mvX * mvX + mvY * mvY
            if (mvSq > maxDispSq) {
                val sc = maxDisp / sqrt(mvSq)
                mvX *= sc; mvY *= sc
                nx = xi + mvX; ny = yi + mvY
            }
            posX[i] = nx; posY[i] = ny
            energy += mvX * mvX + mvY * mvY
        }

        // Gentle recenter so the converged map doesn't slowly drift off-origin.
        if (dragged < 0) {
            var cx = 0f; var cy = 0f
            for (i in 0 until n) { cx += posX[i]; cy += posY[i] }
            cx = (cx / n) * RECENTER_GAIN
            cy = (cy / n) * RECENTER_GAIN
            if (cx != 0f || cy != 0f) {
                for (i in 0 until n) { posX[i] -= cx; posY[i] -= cy }
            }
        }
        return energy
    }

    private companion object {
        const val MAX_HOPS = 12
        const val MIN_LEN = 0.01f
        const val RECENTER_GAIN = 0.2f
    }
}

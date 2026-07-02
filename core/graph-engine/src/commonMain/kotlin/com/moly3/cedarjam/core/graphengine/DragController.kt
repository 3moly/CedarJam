package com.moly3.cedarjam.core.graphengine

import com.moly3.dataviz.core.graph.model.GraphViewSettings
import kotlin.math.max
import kotlin.math.sqrt

/**
 * The calm-drag model — and the whole point of the rewrite.
 *
 * The old engine reheated the ENTIRE graph every drag frame and ran a per-node speed
 * boost that, on release, flung the drag-stretched springs ("everything explodes when
 * you let go"). Here a drag is **always local and self-contained**:
 *
 *  1. The dragged node is pinned exactly to the cursor.
 *  2. Only a bounded k-hop neighbourhood relaxes, at a fixed small [GraphEngineConfig.dragAlpha]
 *     that is completely independent of the global heat.
 *  3. The global simulation is paused for the duration of the drag (see [AbstractGraphEngine]).
 *
 * Because nothing outside the neighbourhood ever moved and nothing was ever boosted,
 * releasing the node has nothing to fling — the springs were only ever gently stretched.
 */
internal class DragController {
    private var active = IntArray(0)
    private var visited = BooleanArray(0)
    private var hopOf = IntArray(0)

    /**
     * Pin the dragged node to ([targetX], [targetY]) and relax its [hops]-hop neighbourhood.
     * Pass hops = 0 to move only the dragged node (rigid layout, drag-one-pin).
     */
    fun run(ctx: SolveContext, draggedIdx: Int, targetX: Float, targetY: Float, hops: Int) {
        val n = ctx.nodeCount
        if (n == 0) return
        ensure(n)

        val buffers = ctx.buffers
        val posX = buffers.posX; val posY = buffers.posY
        val velX = buffers.velX; val velY = buffers.velY
        val forceX = buffers.forceX; val forceY = buffers.forceY
        val off = ctx.connectionsOffset
        val flat = ctx.connectionsFlat

        // BFS the active neighbourhood.
        for (i in 0 until n) visited[i] = false
        var head = 0; var tail = 0
        active[tail++] = draggedIdx
        visited[draggedIdx] = true
        hopOf[draggedIdx] = 0
        while (head < tail) {
            val u = active[head++]
            if (hopOf[u] >= hops) continue
            for (k in off[u] until off[u + 1]) {
                val v = flat[k]
                if (!visited[v]) {
                    visited[v] = true
                    hopOf[v] = hopOf[u] + 1
                    active[tail++] = v
                }
            }
        }
        val activeCount = tail

        // Pin first so every force sees the dragged node at the cursor.
        posX[draggedIdx] = targetX; posY[draggedIdx] = targetY
        velX[draggedIdx] = 0f; velY[draggedIdx] = 0f

        val settings = ctx.settings
        val config = ctx.config
        val alpha = config.dragAlpha
        val repel = settings.repelForce * alpha
        val link = settings.linkForce * alpha
        val linkDistance = settings.linkDistance
        val softening = settings.circleSize * SOFTENING_FRACTION
        val softeningSq = softening * softening
        val damping = ForceIntegration.damping(settings, config)
        val maxF = settings.maxForce
        val maxFSq = maxF * maxF

        val subSteps = config.dragSubSteps.coerceAtLeast(1)
        val timestep = config.timestep / subSteps
        val stepDamping = damping
        val posScale = DRAG_POS_SCALE
        val cap = config.maxDisplacementPerFrame / subSteps
        val capSq = cap * cap

        repeat(subSteps) {
            for (idx in 0 until activeCount) {
                val i = active[idx]
                forceX[i] = 0f; forceY[i] = 0f
            }
            // Repulsion within the (small) active set — O(k²).
            for (a in 0 until activeCount) {
                val i = active[a]
                if (i == draggedIdx) continue
                val px = posX[i]; val py = posY[i]
                var fx = 0f; var fy = 0f
                for (b in 0 until activeCount) {
                    if (a == b) continue
                    val j = active[b]
                    val dx = px - posX[j]; val dy = py - posY[j]
                    val distSq = max(dx * dx + dy * dy, softeningSq)
                    val mag = repel / distSq
                    fx += dx * mag; fy += dy * mag
                }
                forceX[i] = fx; forceY[i] = fy
            }
            // Springs on edges with both ends active.
            for (a in 0 until activeCount) {
                val i = active[a]
                for (k in off[i] until off[i + 1]) {
                    val j = flat[k]
                    if (!visited[j] || j <= i) continue
                    val dx = posX[j] - posX[i]; val dy = posY[j] - posY[i]
                    val dist = sqrt(max(dx * dx + dy * dy, MIN_DIST_SQ))
                    val mag = link * (dist - linkDistance) / dist
                    val fx = dx * mag; val fy = dy * mag
                    if (i != draggedIdx) { forceX[i] += fx; forceY[i] += fy }
                    if (j != draggedIdx) { forceX[j] -= fx; forceY[j] -= fy }
                }
            }
            // Integrate the active set (dragged node stays pinned).
            for (idx in 0 until activeCount) {
                val i = active[idx]
                if (i == draggedIdx) continue
                var fx = forceX[i]; var fy = forceY[i]
                val fMagSq = fx * fx + fy * fy
                if (fMagSq > maxFSq) {
                    val s = maxF / sqrt(fMagSq)
                    fx *= s; fy *= s
                }
                var vx = (velX[i] + fx * timestep) * stepDamping
                var vy = (velY[i] + fy * timestep) * stepDamping
                if (vx * vx + vy * vy < VELOCITY_SLEEP_EPSILON_SQ) { vx = 0f; vy = 0f }
                velX[i] = vx; velY[i] = vy
                var dx = vx * posScale; var dy = vy * posScale
                val stepSq = dx * dx + dy * dy
                if (stepSq > capSq) {
                    val s = cap / sqrt(stepSq)
                    dx *= s; dy *= s
                }
                posX[i] += dx; posY[i] += dy
            }
        }

        // Park stale velocity on everything outside the active set so resuming the
        // global sim later never unleashes leftover motion.
        for (i in 0 until n) {
            if (!visited[i]) { velX[i] = 0f; velY[i] = 0f }
        }
        // Re-pin (springs nudged it).
        posX[draggedIdx] = targetX; posY[draggedIdx] = targetY
        velX[draggedIdx] = 0f; velY[draggedIdx] = 0f
    }

    private fun ensure(n: Int) {
        if (active.size < n) {
            active = IntArray(n)
            visited = BooleanArray(n)
            hopOf = IntArray(n)
        }
    }

    private companion object {
        const val SOFTENING_FRACTION = 0.5f
        const val MIN_DIST_SQ = 0.01f
        const val VELOCITY_SLEEP_EPSILON_SQ = 1e-5f
        const val DRAG_POS_SCALE = 0.5f
    }
}

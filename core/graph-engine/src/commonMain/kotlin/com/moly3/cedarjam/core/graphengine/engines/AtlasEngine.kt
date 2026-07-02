package com.moly3.cedarjam.core.graphengine.engines

import com.moly3.cedarjam.core.graphengine.AbstractGraphEngine
import com.moly3.cedarjam.core.graphengine.ForceIntegration
import com.moly3.cedarjam.core.graphengine.GraphEngineConfig
import com.moly3.cedarjam.core.graphengine.GraphSolver
import com.moly3.cedarjam.core.graphengine.SolveContext
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

/**
 * **Idea #2 — the cluster cartographer (ForceAtlas2 / LinLog).**
 *
 * Gephi's ForceAtlas2 flavour, tuned for thematic note vaults:
 *  - repulsion scaled by node "mass" `(degree + 1)` → hubs clear space around themselves,
 *  - **LinLog attraction** `ln(1 + dist)` along edges → clusters pull *tight* while staying
 *    clearly separated (the signature FA2 look),
 *  - mass-scaled gravity → disconnected islands stay on screen instead of drifting off,
 *  - a light per-node swing damper (previous-force smoothing) → the FA2 anti-jitter.
 *
 * Best when you want to *see the structure* of a vault rather than an even mesh.
 */
class AtlasEngine<Id, Data>(
    config: GraphEngineConfig = GraphEngineConfig.Atlas,
) : AbstractGraphEngine<Id, Data>(config, AtlasSolver())

internal class AtlasSolver : GraphSolver {
    private var prevForceX = FloatArray(0)
    private var prevForceY = FloatArray(0)

    override fun reset() {
        prevForceX = FloatArray(0)
        prevForceY = FloatArray(0)
    }

    override fun solve(ctx: SolveContext): Float {
        val b = ctx.buffers
        val n = ctx.nodeCount
        val s = ctx.settings
        val alpha = ctx.alpha
        ensure(n)

        val posX = b.posX; val posY = b.posY
        val forceX = b.forceX; val forceY = b.forceY
        val degree = ctx.degree

        val effRepel = s.repelForce * alpha * REPEL_MASS_SCALE
        val effLink = s.linkForce * alpha
        val effGravity = s.centerForce * alpha
        val softeningSq = (s.circleSize * SOFTENING_FRACTION).let { it * it }

        // ---- Mass-scaled repulsion + mass gravity
        for (i in 0 until n) {
            val px = posX[i]; val py = posY[i]
            val mi = (degree[i] + 1).toFloat()
            var fx = 0f; var fy = 0f
            for (j in 0 until n) {
                if (i == j) continue
                val dx = px - posX[j]; val dy = py - posY[j]
                val distSq = max(dx * dx + dy * dy, softeningSq)
                val mag = effRepel * mi * (degree[j] + 1) / distSq
                fx += dx * mag; fy += dy * mag
            }
            // Gravity toward origin, proportional to mass (keeps islands home).
            val distSq = px * px + py * py
            if (distSq > MIN_DIST_SQ) {
                val inv = 1f / sqrt(distSq)
                fx -= px * inv * effGravity * mi
                fy -= py * inv * effGravity * mi
            }
            forceX[i] = fx; forceY[i] = fy
        }

        // ---- Group cohesion / separation (shared component)
        ctx.applyGroupForces()

        // ---- LinLog attraction along edges
        val edgeA = ctx.edgeA; val edgeB = ctx.edgeB
        for (e in 0 until ctx.edgeCount) {
            val a = edgeA[e]; val c = edgeB[e]
            val dx = posX[c] - posX[a]; val dy = posY[c] - posY[a]
            val dist = sqrt(max(dx * dx + dy * dy, MIN_DIST_SQ))
            val attract = effLink * ln(1f + dist) / dist
            val fx = dx * attract; val fy = dy * attract
            forceX[a] += fx; forceY[a] += fy
            forceX[c] -= fx; forceY[c] -= fy
        }

        // ---- Swing damper: blend with last frame's force to kill oscillation (FA2 anti-jitter)
        for (i in 0 until n) {
            val fx = prevForceX[i] * (1f - SWING_BLEND) + forceX[i] * SWING_BLEND
            val fy = prevForceY[i] * (1f - SWING_BLEND) + forceY[i] * SWING_BLEND
            forceX[i] = fx; forceY[i] = fy
            prevForceX[i] = fx; prevForceY[i] = fy
        }

        // ---- Integrate (shared velocity-Verlet)
        val damping = ForceIntegration.damping(s, ctx.config)
        val posScale = POS_BLEND + alpha * POS_ALPHA_SCALE
        return ForceIntegration.integrate(
            buffers = b,
            draggedIdx = ctx.draggedIndex,
            timestep = ctx.config.timestep,
            damping = damping,
            posScale = posScale,
            maxForce = s.maxForce * (1f + alpha),
            maxDisp = ctx.config.maxDisplacementPerFrame,
        )
    }

    private fun ensure(n: Int) {
        if (prevForceX.size < n) {
            prevForceX = FloatArray(n.coerceAtLeast(16))
            prevForceY = FloatArray(n.coerceAtLeast(16))
        }
    }

    private companion object {
        const val SOFTENING_FRACTION = 0.5f
        const val MIN_DIST_SQ = 0.01f
        // Counters the (deg+1)² mass inflation so a leaf-leaf pair matches Calm's repulsion.
        const val REPEL_MASS_SCALE = 0.25f
        const val SWING_BLEND = 0.5f
        const val POS_BLEND = 0.4f
        const val POS_ALPHA_SCALE = 0.3f
    }
}

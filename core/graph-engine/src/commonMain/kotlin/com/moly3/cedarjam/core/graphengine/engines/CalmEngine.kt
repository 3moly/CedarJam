package com.moly3.cedarjam.core.graphengine.engines

import com.moly3.cedarjam.core.graphengine.AbstractGraphEngine
import com.moly3.cedarjam.core.graphengine.ForceIntegration
import com.moly3.cedarjam.core.graphengine.GraphEngineConfig
import com.moly3.cedarjam.core.graphengine.GraphSolver
import com.moly3.cedarjam.core.graphengine.SolveContext
import kotlin.math.max
import kotlin.math.sqrt

/**
 * **Idea #1 — the calm cartographer.**
 *
 * A faithful d3-force / velocity-Verlet simulation: inverse-distance many-body
 * repulsion, Hooke springs toward `linkDistance`, gentle centre gravity, integrated
 * with honest damping and a hard per-frame displacement cap. No per-node "convergence
 * boost", no drag reheat — motion is gentle and *predictable*, which is exactly the
 * Obsidian feel. This is the default engine.
 */
class CalmEngine<Id, Data>(
    config: GraphEngineConfig = GraphEngineConfig.Calm,
) : AbstractGraphEngine<Id, Data>(config, CalmSolver())

internal class CalmSolver : GraphSolver {
    override fun solve(ctx: SolveContext): Float {
        val b = ctx.buffers
        val n = ctx.nodeCount
        val s = ctx.settings
        val alpha = ctx.alpha

        val posX = b.posX; val posY = b.posY
        val forceX = b.forceX; val forceY = b.forceY

        val effRepel = s.repelForce * alpha * ForceIntegration.repelDamper(n)
        val effLink = s.linkForce * alpha
        val effCenter = s.centerForce * alpha
        val softeningSq = (s.circleSize * SOFTENING_FRACTION).let { it * it }

        // ---- Many-body repulsion (brute force; trivial at the ≤300-node target) + centre pull
        for (i in 0 until n) {
            val px = posX[i]; val py = posY[i]
            var fx = 0f; var fy = 0f
            for (j in 0 until n) {
                if (i == j) continue
                val dx = px - posX[j]; val dy = py - posY[j]
                val distSq = max(dx * dx + dy * dy, softeningSq)
                val mag = effRepel / distSq
                fx += dx * mag; fy += dy * mag
            }
            val distFromCenterSq = px * px + py * py
            if (distFromCenterSq > MIN_DIST_SQ) {
                fx -= px * effCenter; fy -= py * effCenter
            }
            forceX[i] = fx; forceY[i] = fy
        }

        // ---- Group cohesion / separation (shared component)
        ctx.applyGroupForces()

        // ---- Springs (each undirected edge once)
        val edgeA = ctx.edgeA; val edgeB = ctx.edgeB
        val linkDistance = s.linkDistance
        for (e in 0 until ctx.edgeCount) {
            val a = edgeA[e]; val c = edgeB[e]
            val dx = posX[c] - posX[a]; val dy = posY[c] - posY[a]
            val dist = sqrt(max(dx * dx + dy * dy, MIN_DIST_SQ))
            val mag = effLink * (dist - linkDistance) / dist
            val fx = dx * mag; val fy = dy * mag
            forceX[a] += fx; forceY[a] += fy
            forceX[c] -= fx; forceY[c] -= fy
        }

        // ---- Integrate (shared velocity-Verlet)
        val damping = ForceIntegration.damping(s, ctx.config) * ForceIntegration.dampingScale(n)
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

    private companion object {
        const val SOFTENING_FRACTION = 0.5f
        const val MIN_DIST_SQ = 0.01f
        const val POS_BLEND = 0.4f
        const val POS_ALPHA_SCALE = 0.3f
    }
}

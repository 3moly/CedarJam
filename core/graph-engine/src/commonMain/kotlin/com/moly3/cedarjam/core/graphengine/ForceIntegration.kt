package com.moly3.cedarjam.core.graphengine

import com.moly3.dataviz.core.graph.model.GraphViewSettings
import kotlin.math.sqrt

/**
 * Shared velocity-Verlet integration for the force-directed engines (Calm, Atlas) and
 * the drag relaxation. Reads `forceX/Y`, advances `velX/Y` and `posX/Y`. There is no
 * per-node "convergence boost" here — that boost, in the old engine, is exactly what
 * flung the graph; calm motion comes from honest damping + a hard displacement cap.
 */
internal object ForceIntegration {
    private const val MIN_FORCE = 1e-4f
    private const val VELOCITY_SLEEP_EPSILON_SQ = 1e-5f

    private const val SMALL_GRAPH = 30
    private const val MEDIUM_GRAPH = 80

    /** Damping to use: the host's value, or the config fallback, clamped to a sane max. */
    fun damping(settings: GraphViewSettings, config: GraphEngineConfig): Float =
        settings.dampingFactor.let {
            if (it == 0f) config.fallbackDamping else it.coerceAtMost(config.maxDamping)
        }

    /**
     * Tiny graphs have no "crowd friction", so a raw inverse-square field blasts 5 nodes
     * apart. Soften repulsion (and add a touch of damping) on small graphs so they settle
     * gently. Large graphs damp themselves through dense pairwise interaction → 1.0.
     */
    fun repelDamper(n: Int): Float = when {
        n < SMALL_GRAPH -> 0.7f
        n < MEDIUM_GRAPH -> 0.85f
        else -> 1f
    }

    fun dampingScale(n: Int): Float = when {
        n < SMALL_GRAPH -> 0.92f
        n < MEDIUM_GRAPH -> 0.96f
        else -> 1f
    }

    /**
     * Integrate one step over node indices `0 until n`.
     *
     * @param posScale   fraction of velocity applied to position this step (heat-scaled by caller)
     * @param maxForce   net-force clamp (a stability net for reheat spikes)
     * @param maxDisp    hard per-frame displacement cap in world units
     * @return total kinetic energy after the step (Σ v²)
     */
    fun integrate(
        buffers: GraphBuffers,
        draggedIdx: Int,
        timestep: Float,
        damping: Float,
        posScale: Float,
        maxForce: Float,
        maxDisp: Float,
    ): Float {
        val n = buffers.size
        val posX = buffers.posX; val posY = buffers.posY
        val velX = buffers.velX; val velY = buffers.velY
        val forceX = buffers.forceX; val forceY = buffers.forceY

        val maxFSq = maxForce * maxForce
        val maxDispSq = maxDisp * maxDisp
        var energy = 0f

        for (i in 0 until n) {
            if (i == draggedIdx) continue
            var fx = forceX[i]; var fy = forceY[i]
            val fMagSq = fx * fx + fy * fy
            if (fMagSq > maxFSq) {
                val s = maxForce / sqrt(fMagSq.coerceAtLeast(MIN_FORCE))
                fx *= s; fy *= s
            }

            var vx = (velX[i] + fx * timestep) * damping
            var vy = (velY[i] + fy * timestep) * damping
            val vMagSq = vx * vx + vy * vy
            if (vMagSq < VELOCITY_SLEEP_EPSILON_SQ) {
                vx = 0f; vy = 0f
            } else {
                energy += vMagSq
            }
            velX[i] = vx; velY[i] = vy

            var dx = vx * posScale
            var dy = vy * posScale
            val stepSq = dx * dx + dy * dy
            if (stepSq > maxDispSq) {
                val s = maxDisp / sqrt(stepSq)
                dx *= s; dy *= s
            }
            posX[i] += dx; posY[i] += dy
        }
        return energy
    }
}

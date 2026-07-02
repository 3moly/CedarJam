package com.moly3.cedarjam.core.graphengine

import kotlin.math.max

/**
 * The "heat" half of the decomposed core: owns the global [alpha] (simulation energy),
 * its decay schedule, the reheat/nudge API, and the sleep gate. It produces NO forces —
 * it only decides how energetic and how persistent the simulation is, so it can never
 * fight a settled layout.
 *
 * Force-directed engines multiply their forces by [alpha]; the deterministic Anchor
 * engine uses it purely as a "keep sweeping" flag. Either way, the lifecycle lives here.
 */
class HeatController(private val config: GraphEngineConfig) {
    var alpha = config.startAlpha
        private set

    private var alphaTarget = 0f
    private var decay = config.baseAlphaDecay
    private var nodeCount = 0

    /** Last reported kinetic energy (or layout residual), used by the sleep gate. */
    private var energy = 0f

    /** True while any two nodes overlap — blocks sleep so they can separate. */
    private var overlapping = false

    /** Set false for a "live" mode that never fully freezes. */
    var freezingEnabled = true

    /** Recompute the adaptive decay for the current node count (call from sync). */
    fun onNodeCount(n: Int) {
        nodeCount = n
        decay = if (config.adaptiveDecayByNodeCount && n > 0) {
            (config.baseAlphaDecay * (config.decayPivotNodeCount / n))
                .coerceIn(config.minAlphaDecay, config.maxAlphaDecay)
        } else {
            config.baseAlphaDecay
        }
    }

    fun reheat() = bump(config.reheatAlpha)
    fun nudge() = bump(config.nudgeAlpha)
    fun moderate() = bump(config.moderateChangeAlpha)
    fun groupChanged() {
        if (config.groupChangeReheatAlpha > 0f) bump(config.groupChangeReheatAlpha)
    }

    /** Raise alpha to [intensity], softened on small graphs so they don't visibly explode. */
    fun bump(intensity: Float) {
        val scaled = when {
            nodeCount in 1..SMALL_GRAPH -> intensity * SMALL_GRAPH_SCALE
            nodeCount in (SMALL_GRAPH + 1)..MEDIUM_GRAPH -> intensity * MEDIUM_GRAPH_SCALE
            else -> intensity
        }
        alpha = max(alpha, scaled)
        alphaTarget = 0f
    }

    fun setEnergy(e: Float) { energy = e }
    fun setOverlapping(o: Boolean) { overlapping = o }

    /** Cool one step toward the target and apply the snap-freeze / overlap-floor gate. */
    fun cool() {
        alpha += (alphaTarget - alpha) * decay
        if (!freezingEnabled) {
            alpha = max(alpha, config.minAlphaWhenUnfrozen)
            return
        }
        if (overlapping) return // keep awake so overlapping nodes push apart
        if (alpha < config.sleepAlphaThreshold && energy < config.sleepEnergyThreshold) {
            alpha = 0f
        }
    }

    /** Hard freeze — used by the paused (isMoving = false, no drag) path. */
    fun freeze() {
        alpha = 0f
        alphaTarget = 0f
        energy = 0f
    }

    val isAsleep: Boolean
        get() {
            if (!freezingEnabled) return false
            if (overlapping) return false
            return alpha <= 0f ||
                (alpha < config.asleepAlphaCheck && energy < config.sleepEnergyThreshold)
        }

    private companion object {
        const val SMALL_GRAPH = 30
        const val MEDIUM_GRAPH = 80
        const val SMALL_GRAPH_SCALE = 0.5f
        const val MEDIUM_GRAPH_SCALE = 0.75f
    }
}

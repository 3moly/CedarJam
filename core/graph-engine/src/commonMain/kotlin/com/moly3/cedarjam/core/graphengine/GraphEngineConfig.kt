package com.moly3.cedarjam.core.graphengine

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

/**
 * Behaviour knobs shared by every engine in this module.
 *
 * Deliberately small and self-documenting — the opposite of the 60-field
 * `UltraFastEngineConfig`. It controls the *simulation lifecycle* (heat / decay /
 * sleep / drag), never the *forces* themselves (those live in `GraphViewSettings`).
 *
 *   GraphViewSettings  = "how strongly do nodes push / pull?"
 *   GraphEngineConfig  = "how energetic, persistent and calm is the simulation?"
 *
 * Per-variant flavour is expressed by the [Calm] / [Atlas] / [Anchor] presets plus
 * the solver class itself — not by piling variant-specific fields in here.
 */
@Stable
@Serializable
data class GraphEngineConfig(
    // ---- Heat lifecycle -------------------------------------------------
    /** Heat the engine carries before any data/reheat. Keep 0 → a restored layout never twitches on mount. */
    val startAlpha: Float = 0f,
    /** Full wake — a big structural change or an explicit reheat(). */
    val reheatAlpha: Float = 0.4f,
    /** Soft wake — single-node add, settings tweak, group edit. */
    val nudgeAlpha: Float = 0.1f,
    /** Wake for a "moderate" structural change (between gentle and big). */
    val moderateChangeAlpha: Float = 0.25f,
    /** Wake when group membership changes (0 disables). */
    val groupChangeReheatAlpha: Float = 0.2f,

    /** Base per-step cooling. Smaller = longer, gentler settle. */
    val baseAlphaDecay: Float = 0.022f,
    /** Scale decay by node count (more nodes → slower cooling) so big graphs still finish. */
    val adaptiveDecayByNodeCount: Boolean = true,
    val minAlphaDecay: Float = 0.006f,
    val maxAlphaDecay: Float = 0.03f,
    /** Node count the adaptive decay is normalised around. */
    val decayPivotNodeCount: Float = 300f,

    /** Below this alpha AND [sleepEnergyThreshold] kinetic energy → snap to sleep. */
    val sleepAlphaThreshold: Float = 0.01f,
    val sleepEnergyThreshold: Float = 0.2f,
    /** "asleep enough to skip work" window — wider than the snap-freeze threshold. */
    val asleepAlphaCheck: Float = 0.02f,
    /** When freezing is disabled, never let alpha fall below this (live mode). */
    val minAlphaWhenUnfrozen: Float = 0.05f,

    // ---- Structural-change grading -------------------------------------
    /** Adds/removes of this many nodes or fewer use [nudgeAlpha] instead of a reheat. */
    val gentleAddThreshold: Int = 2,
    /** Fraction of node count above which a change is "big" → full [reheatAlpha]. */
    val bigChangeFraction: Float = 0.1f,

    // ---- Integration ----------------------------------------------------
    /** Damping used when GraphViewSettings.dampingFactor == 0. */
    val fallbackDamping: Float = 0.9f,
    /** Hard upper bound on damping. */
    val maxDamping: Float = 0.98f,
    /** Integration timestep (force-directed engines). */
    val timestep: Float = 0.5f,
    /**
     * Hard cap on how far ANY node may move in one frame, in world units. The single
     * most important smoothness knob — prevents a tiny graph teleporting to equilibrium
     * in two frames. The dragged node bypasses this (it tracks the cursor).
     */
    val maxDisplacementPerFrame: Float = 14f,

    // ---- Placement ------------------------------------------------------
    /** Random spread for a node that appears with no saved position. */
    val spawnSpread: Float = 240f,
    /** Spiral step used to separate nodes that loaded on identical coordinates. */
    val deStackRadius: Float = 4f,
    /** Pairs closer than circleSize * this count as "overlapping" (keeps the sim awake until resolved). */
    val overlapDistanceMultiplier: Float = 0.9f,

    // ---- Drag (the calm, never-fling model) ----------------------------
    /**
     * How many hops of connected neighbours follow a drag (when moveConnectedWhenPaused).
     * 0 = only the dragged node moves. The drag is ALWAYS local: it relaxes this
     * neighbourhood at [dragAlpha] and never reheats or boosts the wider graph, so
     * releasing the node can never fling the layout.
     */
    val dragHops: Int = 2,
    /** Fixed heat for the local drag relaxation. Independent of the global alpha. */
    val dragAlpha: Float = 0.25f,
    /** Sub-steps for the local drag relaxation (small neighbourhood → cheap, stays smooth). */
    val dragSubSteps: Int = 4,
) {
    companion object {
        /** Gentle, Obsidian-faithful default for [com.moly3.cedarjam.core.graphengine.engines.CalmEngine]. */
        val Calm = GraphEngineConfig()

        /**
         * For [com.moly3.cedarjam.core.graphengine.engines.AtlasEngine]. ForceAtlas2 self-cools
         * through its swing damper, so the alpha lifecycle only needs to gate sleep — keep decay
         * slow and the energy threshold a touch higher so clusters fully settle.
         */
        val Atlas = GraphEngineConfig(
            baseAlphaDecay = 0.015f,
            sleepEnergyThreshold = 0.4f,
            maxDisplacementPerFrame = 18f,
        )

        /**
         * For [com.moly3.cedarjam.core.graphengine.engines.AnchorEngine]. Stress majorization
         * converges monotonically, so it just needs to keep sweeping until displacement is tiny
         * and then freeze hard. Decay is irrelevant (the solver reports its own residual energy).
         */
        val Anchor = GraphEngineConfig(
            baseAlphaDecay = 0.03f,
            sleepEnergyThreshold = 0.05f,
            maxDisplacementPerFrame = 30f,
        )
    }
}

/** The three available layout engines. Used by [graphEngine] to construct one by name. */
enum class EngineKind { CALM, ATLAS, ANCHOR }

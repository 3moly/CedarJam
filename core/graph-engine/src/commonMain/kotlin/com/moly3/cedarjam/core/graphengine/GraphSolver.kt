package com.moly3.cedarjam.core.graphengine

import com.moly3.dataviz.core.graph.model.GraphViewSettings

/**
 * Everything a [GraphSolver] needs for one frame, in pure index space (no `Id` generics).
 *
 * It is a reusable, mutable holder — [AbstractGraphEngine] refreshes its fields each
 * frame and hands the same instance to the solver, so a solver runs allocation-free.
 * Solvers read positions / topology and write new positions (and optionally velocities)
 * back into [buffers].
 */
class SolveContext {
    lateinit var buffers: GraphBuffers
    lateinit var settings: GraphViewSettings
    lateinit var config: GraphEngineConfig

    var nodeCount = 0
    var alpha = 0f

    /** Index of the node pinned to the cursor, or -1. Solvers must leave it untouched. */
    var draggedIndex = -1

    /**
     * Folds the shared group cohesion/separation forces into `buffers.forceX/Y`.
     * Force-directed solvers invoke this after their own accumulation, before integrating.
     * Wired by [AbstractGraphEngine]; defaults to a no-op so a solver can ignore groups.
     */
    var applyGroupForces: () -> Unit = {}

    // Index-space topology (owned by GraphTopology, referenced here).
    lateinit var connectionsOffset: IntArray
    lateinit var connectionsFlat: IntArray
    lateinit var edgeA: IntArray
    lateinit var edgeB: IntArray
    var edgeCount = 0
    lateinit var degree: IntArray
}

/**
 * The ONLY thing a variant implements. Calm / Atlas / Anchor differ here and nowhere
 * else — all the buffers, topology, heat, grouping and drag plumbing is shared by
 * [AbstractGraphEngine].
 */
interface GraphSolver {
    /** Rebuild any structure-derived caches (masses, shortest-path distances, …). */
    fun onStructureChanged(ctx: SolveContext) {}

    /**
     * Advance the layout by one frame: mutate `ctx.buffers` positions (and velocities).
     * @return a residual "energy" (kinetic energy, or layout displacement) the heat
     *         controller uses to decide when to sleep. Return 0 when fully settled.
     */
    fun solve(ctx: SolveContext): Float

    /** Drop any accumulated state (called on a full reheat / fresh graph). */
    fun reset() {}
}

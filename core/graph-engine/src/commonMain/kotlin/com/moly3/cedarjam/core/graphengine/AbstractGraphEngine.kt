package com.moly3.cedarjam.core.graphengine

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import com.moly3.dataviz.core.graph.engine.DragNodeData
import com.moly3.dataviz.core.graph.engine.IGraphEngine
import com.moly3.dataviz.core.graph.hull.GroupSettings
import com.moly3.dataviz.core.graph.model.GraphNode
import com.moly3.dataviz.core.graph.model.GraphViewSettings
import com.moly3.dataviz.core.graph.model.GroupId
import com.moly3.dataviz.core.graph.model.GroupIndex
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The shared engine skeleton. It wires together every component of the decomposed core —
 * [GraphBuffers], [GraphTopology], [HeatController], [GroupSolver], [DragController] — and
 * implements [IGraphEngine.step] once. A concrete engine supplies only a [GraphSolver].
 *
 * The frame contract:
 *
 *  1. Sync topology + read host positions/velocities into the SoA buffers.
 *  2. Grade any structural change into a reheat; let the solver rebuild its caches.
 *  3. Sync groups.
 *  4. **Drag → always local** ([DragController]); the global sim is paused while dragging,
 *     so a release can never fling the layout.
 *  5. Paused with no drag → hard freeze.
 *  6. Asleep and unchanged → publish and skip work.
 *  7. Otherwise: zero forces → `solver.solve(ctx)` (which folds in group forces) →
 *     overlap + heat update → write positions/velocities back to the host maps.
 */
@Stable
abstract class AbstractGraphEngine<Id, Data>(
    protected val config: GraphEngineConfig,
    private val solver: GraphSolver,
) : IGraphEngine<Id, Data> {

    private val buffers = GraphBuffers()
    private val topology = GraphTopology<Id>()
    private val heat = HeatController(config)
    private val groups = GroupSolver<Id>()
    private val drag = DragController()
    private val ctx = SolveContext().also { it.buffers = buffers; it.config = config }

    override val isAsleep: Boolean get() = heat.isAsleep

    override fun reheat() = heat.reheat()
    override fun nudge() = heat.nudge()

    override fun setGroupData(
        groupIndex: GroupIndex<Id>?,
        settings: GroupSettings,
        groupIndexIdentity: Int,
        suppressReheat: Boolean,
    ) {
        if (groups.setData(groupIndex, settings, groupIndexIdentity, suppressReheat)) nudge()
    }

    override fun snapshotGroupsForHulls(): List<Pair<GroupId, FloatArray>> =
        groups.snapshotForHulls(buffers.posX, buffers.posY, buffers.size)

    override fun hasSyncedGroupIndex(groupIndexIdentity: Int): Boolean =
        groups.hasSynced(groupIndexIdentity)

    override suspend fun step(
        nodes: List<GraphNode<Id, Data>>,
        connections: Map<Id, List<Id>>,
        settings: GraphViewSettings,
        coordinates: MutableMap<Id, Offset>,
        velocities: MutableMap<Id, Offset>,
        draggedNode: DragNodeData<Id>?,
        isMoving: Boolean,
        moveConnectedWhenPaused: Boolean,
    ) {
        val prevNodeCount = buffers.size
        val structureChanged = topology.sync(nodes, connections)
        heat.onNodeCount(nodes.size)

        // Grade the change BEFORE spawning positions: syncPositions writes random spawn
        // coords into the host map, which would otherwise look like a saved layout and
        // rob a genuinely fresh graph of its one-time warm-up.
        if (structureChanged) gradeStructuralChange(prevNodeCount, nodes, coordinates)

        syncPositions(nodes, coordinates, velocities, structureChanged)

        val draggedIdx = draggedNode?.id?.let { topology.idToIndex[it] } ?: -1
        refreshContext(settings, draggedIdx)

        if (structureChanged) solver.onStructureChanged(ctx)
        if (groups.sync(nodes)) heat.groupChanged()

        // ---- Drag: always local, global paused (the calm, never-fling model) ----
        val dragOffset = draggedNode?.offset
        if (draggedIdx >= 0 && dragOffset != null) {
            val hops = if (moveConnectedWhenPaused) config.dragHops else 0
            drag.run(ctx, draggedIdx, dragOffset.x, dragOffset.y, hops)
            writeBack(coordinates, velocities)
            return
        }

        // ---- Paused with no drag → freeze ----
        if (!isMoving) {
            buffers.zeroVelocities()
            heat.freeze()
            writeBack(coordinates, velocities)
            return
        }

        // ---- Idle and unchanged → publish and skip ----
        if (heat.isAsleep && !structureChanged) {
            writeBack(coordinates, velocities)
            return
        }

        // ---- Solve one frame ----
        buffers.zeroForces()
        ctx.alpha = heat.alpha
        val energy = solver.solve(ctx)

        heat.setEnergy(energy)
        heat.setOverlapping(detectOverlap(settings))
        heat.cool()
        writeBack(coordinates, velocities)
    }

    private fun refreshContext(settings: GraphViewSettings, draggedIdx: Int) {
        ctx.settings = settings
        ctx.nodeCount = buffers.size
        ctx.draggedIndex = draggedIdx
        ctx.alpha = heat.alpha
        ctx.connectionsOffset = topology.connectionsOffset
        ctx.connectionsFlat = topology.connectionsFlat
        ctx.edgeA = topology.edgeA
        ctx.edgeB = topology.edgeB
        ctx.edgeCount = topology.edgeCount
        ctx.degree = topology.degree
        ctx.applyGroupForces = { groups.applyForces(buffers, ctx.alpha, ctx.draggedIndex) }
    }

    // -----------------------------------------------------------------
    // Host map <-> buffers
    // -----------------------------------------------------------------

    private fun syncPositions(
        nodes: List<GraphNode<Id, Data>>,
        coordinates: MutableMap<Id, Offset>,
        velocities: MutableMap<Id, Offset>,
        structureChanged: Boolean,
    ) {
        val n = nodes.size
        buffers.resize(n)
        for (i in 0 until n) {
            val id = topology.ids[i]
            var p = coordinates[id] ?: Offset.Zero
            if (p == Offset.Zero) {
                p = Offset(
                    (Random.nextFloat() - 0.5f) * config.spawnSpread,
                    (Random.nextFloat() - 0.5f) * config.spawnSpread,
                )
                coordinates[id] = p
            }
            buffers.posX[i] = p.x
            buffers.posY[i] = p.y
            val v = velocities[id] ?: Offset.Zero
            buffers.velX[i] = v.x
            buffers.velY[i] = v.y
        }
        if (structureChanged && n > 1) deStackCoincident(coordinates)
    }

    private fun writeBack(coordinates: MutableMap<Id, Offset>, velocities: MutableMap<Id, Offset>) {
        for (i in 0 until buffers.size) {
            val id = topology.ids[i]
            coordinates[id] = Offset(buffers.posX[i], buffers.posY[i])
            velocities[id] = Offset(buffers.velX[i], buffers.velY[i])
        }
    }

    // -----------------------------------------------------------------
    // Structural-change grading (cold-start, gentle/moderate/big reheat)
    // -----------------------------------------------------------------

    private fun gradeStructuralChange(
        prevNodeCount: Int,
        nodes: List<GraphNode<Id, Data>>,
        coordinates: MutableMap<Id, Offset>,
    ) {
        val n = nodes.size
        when {
            prevNodeCount == 0 -> {
                // Fresh load: warm up only if the host did NOT hand us a saved layout
                // (most nodes coincident / unpositioned). A restored layout stays calm.
                var positioned = 0
                for (node in nodes) {
                    val p = coordinates[node.id]
                    if (p != null && p != Offset.Zero) positioned++
                }
                if (positioned * 2 < n) { solver.reset(); heat.reheat() }
            }
            abs(n - prevNodeCount) <= config.gentleAddThreshold -> heat.nudge()
            abs(n - prevNodeCount) <= (n * config.bigChangeFraction).toInt().coerceAtLeast(1) -> heat.moderate()
            else -> heat.reheat()
        }
    }

    /** One-time spiral nudge for nodes that loaded on identical coordinates. */
    private fun deStackCoincident(coordinates: MutableMap<Id, Offset>) {
        val seen = HashMap<Long, Int>()
        for (i in 0 until buffers.size) {
            val qx = (buffers.posX[i] * QUANTIZE).toInt()
            val qy = (buffers.posY[i] * QUANTIZE).toInt()
            val key = (qx.toLong() shl 32) xor (qy.toLong() and 0xFFFFFFFFL)
            if (seen[key] == null) {
                seen[key] = i
            } else {
                val rank = seen.size + i
                val ang = rank * GOLDEN_ANGLE
                val r = config.deStackRadius * (1f + (rank and 0x7) * 0.15f)
                buffers.posX[i] += cos(ang) * r
                buffers.posY[i] += sin(ang) * r
                coordinates[topology.ids[i]] = Offset(buffers.posX[i], buffers.posY[i])
            }
        }
    }

    // -----------------------------------------------------------------
    // Overlap detection — sleep gate only, brute force (fine at the target size).
    // -----------------------------------------------------------------

    private fun detectOverlap(settings: GraphViewSettings): Boolean {
        val n = buffers.size
        if (n < 2 || n > MAX_OVERLAP_NODES) return false
        val minDist = settings.circleSize * config.overlapDistanceMultiplier
        if (minDist <= 0f) return false
        val minDistSq = minDist * minDist
        val posX = buffers.posX; val posY = buffers.posY
        for (i in 0 until n) {
            val px = posX[i]; val py = posY[i]
            for (j in i + 1 until n) {
                val dx = px - posX[j]; val dy = py - posY[j]
                if (dx * dx + dy * dy < minDistSq) return true
            }
        }
        return false
    }

    private companion object {
        const val QUANTIZE = 2f
        const val GOLDEN_ANGLE = 2.3999632f
        const val MAX_OVERLAP_NODES = 3000
    }
}

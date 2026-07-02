package com.moly3.cedarjam.core.graphengine

import androidx.compose.ui.geometry.Offset
import com.moly3.dataviz.core.graph.engine.DragNodeData
import com.moly3.dataviz.core.graph.engine.IGraphEngine
import com.moly3.dataviz.core.graph.model.GraphNode
import com.moly3.dataviz.core.graph.model.GraphViewSettings
import kotlinx.coroutines.test.runTest
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Behavioural guarantees shared by all three engines:
 *  - they converge (fall asleep) within a sane number of frames,
 *  - they never produce NaN/Inf coordinates,
 *  - the layout doesn't collapse to a single point,
 *  - and — the whole point of the rewrite — a drag never flings the rest of the graph.
 */
class EngineConvergenceTest {
    private val settings = GraphViewSettings.Default

    private fun engineFor(kind: EngineKind): IGraphEngine<String, Int> = graphEngine(kind)

    /** A ring of [n] nodes, every node linked to its two neighbours. */
    private fun ring(n: Int): Pair<List<GraphNode<String, Int>>, Map<String, List<String>>> {
        val nodes = (0 until n).map { GraphNode(it.toString(), "n$it", it) }
        val conns = (0 until n).associate {
            it.toString() to listOf(((it + 1) % n).toString(), ((it - 1 + n) % n).toString())
        }
        return nodes to conns
    }

    private suspend fun runToRest(
        engine: IGraphEngine<String, Int>,
        nodes: List<GraphNode<String, Int>>,
        conns: Map<String, List<String>>,
        coords: MutableMap<String, Offset>,
        vels: MutableMap<String, Offset>,
        maxSteps: Int = 800,
    ): Int {
        for (step in 1..maxSteps) {
            engine.step(nodes, conns, settings, coords, vels, null, isMoving = true, moveConnectedWhenPaused = true)
            if (engine.isAsleep) return step
        }
        return maxSteps
    }

    private fun assertFinite(coords: Map<String, Offset>) {
        for ((id, p) in coords) {
            assertTrue(p.x.isFinite() && p.y.isFinite(), "node $id has non-finite position $p")
        }
    }

    private fun maxSpread(coords: Map<String, Offset>): Float {
        val pts = coords.values.toList()
        var maxD = 0f
        for (i in pts.indices) for (j in i + 1 until pts.size) {
            val dx = pts[i].x - pts[j].x; val dy = pts[i].y - pts[j].y
            val d = sqrt(dx * dx + dy * dy)
            if (d > maxD) maxD = d
        }
        return maxD
    }

    @Test
    fun allEnginesConvergeOnARing() = runTest {
        for (kind in EngineKind.entries) {
            val engine = engineFor(kind)
            val (nodes, conns) = ring(24)
            val coords = nodes.associate { it.id to Offset.Zero }.toMutableMap()
            val vels = mutableMapOf<String, Offset>()

            val steps = runToRest(engine, nodes, conns, coords, vels)
            assertTrue(engine.isAsleep, "$kind did not settle within budget")
            assertTrue(steps < 800, "$kind took the full budget ($steps) to settle")
            assertFinite(coords)
            assertTrue(maxSpread(coords) > settings.linkDistance, "$kind collapsed the ring to a point")
        }
    }

    @Test
    fun dragDoesNotFlingTheRestOfTheGraph() = runTest {
        // CalmEngine is the interactive default; this asserts the core "no explosion" fix.
        val engine = engineFor(EngineKind.CALM)
        val (nodes, conns) = ring(16)
        val coords = nodes.associate { it.id to Offset.Zero }.toMutableMap()
        val vels = mutableMapOf<String, Offset>()
        runToRest(engine, nodes, conns, coords, vels)

        // A node well outside node 0's 2-hop drag neighbourhood must not move at all.
        val farId = "8"
        val before = coords.getValue(farId)

        // Drag node 0 far away for 40 frames, then release for 40 frames.
        val target = Offset(5000f, 5000f)
        repeat(40) {
            engine.step(nodes, conns, settings, coords, vels, DragNodeData("0", target), isMoving = true, moveConnectedWhenPaused = true)
        }
        repeat(40) {
            engine.step(nodes, conns, settings, coords, vels, null, isMoving = true, moveConnectedWhenPaused = true)
        }

        assertFinite(coords)
        val after = coords.getValue(farId)
        val moved = sqrt((after.x - before.x).let { it * it } + (after.y - before.y).let { it * it })
        assertTrue(moved < settings.circleSize, "drag flung a far node by $moved (expected ~0)")
    }
}

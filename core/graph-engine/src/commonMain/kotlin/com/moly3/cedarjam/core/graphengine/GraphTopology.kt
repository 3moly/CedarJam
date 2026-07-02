package com.moly3.cedarjam.core.graphengine

import com.moly3.dataviz.core.graph.model.GraphNode

/**
 * The "wiring" half of the decomposed core: turns the host's `List<GraphNode>` +
 * `Map<id, neighbours>` into index-space adjacency every solver can read cheaply.
 *
 * Owns, for the current frame:
 *  - [ids] / [idToIndex] — the dense 0..n-1 ↔ Id mapping (positions are read by id)
 *  - CSR adjacency ([connectionsOffset] / [connectionsFlat]) for BFS / neighbour walks
 *  - a deduplicated undirected edge list ([edgeA] / [edgeB], a < b) for spring passes
 *  - [degree] per node
 *  - a structural signature so the engine can tell "the graph changed shape" from
 *    "the same graph moved a bit"
 *
 * Rebuilt every [sync] (cheap at the ≤300-node target); [sync] returns whether the
 * structure actually changed since last time.
 */
class GraphTopology<Id> {
    val ids = ArrayList<Id>()
    val idToIndex = HashMap<Id, Int>()
    var nodeCount = 0; private set

    var connectionsOffset = IntArray(1); private set
    var connectionsFlat = IntArray(0); private set
    var edgeA = IntArray(0); private set
    var edgeB = IntArray(0); private set
    var edgeCount = 0; private set
    var degree = IntArray(0); private set

    private var lastSignature = NO_SIGNATURE

    /**
     * Rebuild index-space adjacency from [nodes] + [connections].
     * @return true if the structure (node set or any edge) changed since the previous sync.
     */
    fun <Data> sync(
        nodes: List<GraphNode<Id, Data>>,
        connections: Map<Id, List<Id>>,
    ): Boolean {
        val n = nodes.size
        val signature = computeSignature(nodes, connections)
        val changed = signature != lastSignature
        lastSignature = signature

        if (connectionsOffset.size < n + 1) connectionsOffset = IntArray(n + 1)
        if (degree.size < n) degree = IntArray(n.coerceAtLeast(MIN_CAPACITY))

        ids.clear()
        idToIndex.clear()
        nodeCount = n
        for (i in 0 until n) {
            val id = nodes[i].id
            ids.add(id)
            idToIndex[id] = i
        }

        // CSR adjacency (skip self-loops and edges to unknown nodes).
        var totalConns = 0
        for (i in 0 until n) {
            val conns = connections[ids[i]] ?: continue
            for (c in conns) if (idToIndex.containsKey(c)) totalConns++
        }
        if (connectionsFlat.size < totalConns) {
            connectionsFlat = IntArray(totalConns.coerceAtLeast(MIN_CAPACITY))
        }
        var write = 0
        for (i in 0 until n) {
            connectionsOffset[i] = write
            val conns = connections[ids[i]]
            var deg = 0
            if (conns != null) {
                for (c in conns) {
                    val j = idToIndex[c]
                    if (j != null && j != i) {
                        connectionsFlat[write++] = j
                        deg++
                    }
                }
            }
            degree[i] = deg
        }
        connectionsOffset[n] = write

        // Deduplicated undirected edge list (each pair once, a < b).
        val edgeCap = (totalConns / 2 + MIN_CAPACITY).coerceAtLeast(MIN_CAPACITY)
        if (edgeA.size < edgeCap) {
            edgeA = IntArray(edgeCap)
            edgeB = IntArray(edgeCap)
        }
        var e = 0
        for (i in 0 until n) {
            val from = connectionsOffset[i]
            val to = connectionsOffset[i + 1]
            for (k in from until to) {
                val j = connectionsFlat[k]
                if (j > i) {
                    if (e >= edgeA.size) {
                        edgeA = edgeA.copyOf(edgeA.size * 2)
                        edgeB = edgeB.copyOf(edgeB.size * 2)
                    }
                    edgeA[e] = i
                    edgeB[e] = j
                    e++
                }
            }
        }
        edgeCount = e
        return changed
    }

    private fun <Data> computeSignature(
        nodes: List<GraphNode<Id, Data>>,
        connections: Map<Id, List<Id>>,
    ): Int {
        var h = nodes.size
        for (node in nodes) {
            h = h * HASH_MULTIPLIER + node.id.hashCode()
            val list = connections[node.id]
            if (list != null) {
                h = h * HASH_MULTIPLIER + list.size
                for (t in list) h = h * HASH_MULTIPLIER + t.hashCode()
            } else {
                h *= HASH_MULTIPLIER
            }
        }
        return h
    }

    private companion object {
        const val HASH_MULTIPLIER = 31
        const val MIN_CAPACITY = 16
        const val NO_SIGNATURE = 0
    }
}

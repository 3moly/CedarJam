package com.moly3.cedarjam.core.graphengine

import com.moly3.dataviz.core.graph.hull.GroupSettings
import com.moly3.dataviz.core.graph.model.GraphNode
import com.moly3.dataviz.core.graph.model.GroupId
import com.moly3.dataviz.core.graph.model.GroupIndex
import kotlin.concurrent.Volatile
import kotlin.math.max

/**
 * The "grouping" half of the decomposed core, written once and shared by every engine.
 *
 * Responsibilities:
 *  - turn a [GroupIndex] into per-node membership arrays (engine group index + weight)
 *  - apply group cohesion (pull to weighted centroid) + inter-group separation forces
 *  - publish an immutable membership snapshot for the hull controller, which reads it
 *    from a *different* coroutine — so hull reads never tear against a half-built sync
 *
 * [setData] is called from the UI; [sync]/[applyForces]/[snapshotForHulls] from the
 * physics coroutine — the `@Volatile` fields and the immutable snapshot bridge the two.
 */
class GroupSolver<Id> {
    @Volatile private var pendingIndex: GroupIndex<Id>? = null
    @Volatile private var pendingSettings: GroupSettings = GroupSettings()
    @Volatile private var pendingIdentity: Int = 0
    @Volatile private var publishedIdentity: Int = 0

    // Per-node resolved memberships (rebuilt each sync), indexed by node index.
    private var perNodeGroupIds: Array<IntArray?> = emptyArray()
    private var perNodeWeights: Array<FloatArray?> = emptyArray()
    private var groupCount = 0
    private var groupIdValues: Array<GroupId> = emptyArray()

    private var centroidX = FloatArray(0)
    private var centroidY = FloatArray(0)
    private var memberCount = IntArray(0)
    private var weightSum = FloatArray(0)

    private var lastSignature = NO_SIGNATURE

    private class Snapshot(val groupIds: Array<GroupId>, val members: Array<IntArray>) {
        companion object { val EMPTY = Snapshot(emptyArray(), emptyArray()) }
    }

    @Volatile private var published: Snapshot = Snapshot.EMPTY

    val settings: GroupSettings get() = pendingSettings
    val active: Boolean get() = pendingSettings.enabled && groupCount > 0

    /** @return true if the caller should reheat (a real, non-suppressed change). */
    fun setData(index: GroupIndex<Id>?, settings: GroupSettings, identity: Int, suppressReheat: Boolean): Boolean {
        val sameIdentity = identity == publishedIdentity
        val sameSettings = settings == pendingSettings
        val sameNullness = (index == null) == (pendingIndex == null)
        if (sameIdentity && sameSettings && sameNullness) {
            pendingIndex = index
            return false
        }
        pendingIndex = index
        pendingSettings = settings
        pendingIdentity = identity
        return !suppressReheat
    }

    fun hasSynced(identity: Int): Boolean = publishedIdentity == identity

    /** Resolve memberships for the current frame. @return true if the membership shape changed. */
    fun <Data> sync(nodes: List<GraphNode<Id, Data>>): Boolean {
        val n = nodes.size
        val index = pendingIndex
        val identity = pendingIdentity

        if (index == null || !pendingSettings.enabled || n == 0) {
            groupCount = 0
            groupIdValues = emptyArray()
            perNodeGroupIds = arrayOfNulls(n)
            perNodeWeights = arrayOfNulls(n)
            val wasGrouped = lastSignature != NO_SIGNATURE
            lastSignature = NO_SIGNATURE
            published = Snapshot.EMPTY
            publishedIdentity = identity
            return wasGrouped
        }

        val groupIds = index.groupIds
        val g = groupIds.size
        val groupIndexOf = HashMap<GroupId, Int>(g * 2)
        for (gi in 0 until g) groupIndexOf[groupIds[gi]] = gi

        val nodeGroupIds = arrayOfNulls<IntArray>(n)
        val nodeWeights = arrayOfNulls<FloatArray>(n)
        val memberLists = Array(g) { ArrayList<Int>() }
        var totalEntries = 0

        for (i in 0 until n) {
            val memberships = index.membershipsOf(nodes[i].id)
            if (memberships.isEmpty()) continue
            var count = 0
            for (m in memberships) if (groupIndexOf.containsKey(m.groupId)) count++
            if (count == 0) continue
            val gids = IntArray(count)
            val gws = FloatArray(count)
            var k = 0
            for (m in memberships) {
                val gi = groupIndexOf[m.groupId] ?: continue
                gids[k] = gi
                gws[k] = m.weight
                memberLists[gi].add(i)
                k++
            }
            nodeGroupIds[i] = gids
            nodeWeights[i] = gws
            totalEntries += count
        }

        var sig = g * SIGNATURE_PRIME + totalEntries
        for (i in 0 until n) sig = sig * HASH_MULTIPLIER + (nodeGroupIds[i]?.size ?: 0)
        for (gi in 0 until g) sig = sig * HASH_MULTIPLIER + groupIds[gi].raw.hashCode()
        val wasFirst = lastSignature == NO_SIGNATURE
        val changed = sig != lastSignature
        lastSignature = sig

        if (centroidX.size < g) {
            val cap = g.coerceAtLeast(MIN_GROUP_CAPACITY)
            centroidX = FloatArray(cap)
            centroidY = FloatArray(cap)
            memberCount = IntArray(cap)
            weightSum = FloatArray(cap)
        }

        perNodeGroupIds = nodeGroupIds
        perNodeWeights = nodeWeights
        groupCount = g
        groupIdValues = Array(g) { groupIds[it] }

        published = Snapshot(groupIdValues, Array(g) { memberLists[it].toIntArray() })
        publishedIdentity = identity
        return changed && !wasFirst
    }

    /** Add cohesion + separation forces into the buffers (scaled by [alpha]). */
    fun applyForces(buffers: GraphBuffers, alpha: Float, draggedIdx: Int) {
        val gs = pendingSettings
        if (!gs.enabled || groupCount == 0) return
        if (gs.cohesionForce <= 0f && gs.groupSeparation <= 0f) return

        val n = buffers.size
        val posX = buffers.posX; val posY = buffers.posY
        val forceX = buffers.forceX; val forceY = buffers.forceY

        for (gi in 0 until groupCount) {
            centroidX[gi] = 0f; centroidY[gi] = 0f; memberCount[gi] = 0; weightSum[gi] = 0f
        }
        for (i in 0 until n) {
            if (i == draggedIdx) continue // pinned node would drag its whole group along
            val gids = perNodeGroupIds[i] ?: continue
            val gws = perNodeWeights[i]!!
            val px = posX[i]; val py = posY[i]
            for (k in gids.indices) {
                val g = gids[k]; val w = gws[k]
                centroidX[g] += px * w; centroidY[g] += py * w
                weightSum[g] += w; memberCount[g]++
            }
        }
        for (g in 0 until groupCount) {
            val ws = weightSum[g]
            if (ws > WEIGHT_EPSILON) {
                centroidX[g] /= ws; centroidY[g] /= ws
            }
        }

        val sepX = FloatArray(groupCount)
        val sepY = FloatArray(groupCount)
        val sep = gs.groupSeparation * alpha
        if (sep > 0f && groupCount > 1) {
            val softSq = gs.groupSeparationSoftening * gs.groupSeparationSoftening
            for (a in 0 until groupCount) {
                if (memberCount[a] == 0) continue
                for (b in a + 1 until groupCount) {
                    if (memberCount[b] == 0) continue
                    var dx = centroidX[a] - centroidX[b]
                    var dy = centroidY[a] - centroidY[b]
                    var distSq = dx * dx + dy * dy
                    if (distSq < MIN_DIST_SQ) {
                        dx = ((a - b) and JITTER_MASK) * JITTER_STEP + JITTER_BASE
                        dy = ((a + b) and JITTER_MASK) * JITTER_STEP + JITTER_BASE
                        distSq = dx * dx + dy * dy
                    }
                    val mag = sep / max(distSq, softSq)
                    sepX[a] += dx * mag; sepY[a] += dy * mag
                    sepX[b] -= dx * mag; sepY[b] -= dy * mag
                }
            }
        }

        val cohesion = gs.cohesionForce * alpha
        for (i in 0 until n) {
            if (i == draggedIdx) continue
            val gids = perNodeGroupIds[i] ?: continue
            val gws = perNodeWeights[i]!!
            val px = posX[i]; val py = posY[i]
            var fx = 0f; var fy = 0f
            for (k in gids.indices) {
                val g = gids[k]; val w = gws[k]
                fx += (centroidX[g] - px) * cohesion * w + sepX[g]
                fy += (centroidY[g] - py) * cohesion * w + sepY[g]
            }
            val invM = 1f / gids.size
            forceX[i] += fx * invM
            forceY[i] += fy * invM
        }
    }

    /** Live positions, torn-free topology — exactly the hull controller's contract. */
    fun snapshotForHulls(posX: FloatArray, posY: FloatArray, nodeCount: Int): List<Pair<GroupId, FloatArray>> {
        val snap = published
        val out = ArrayList<Pair<GroupId, FloatArray>>(snap.groupIds.size)
        for (gi in snap.groupIds.indices) {
            val members = snap.members[gi]
            val pts = FloatArray(members.size * 2)
            var w = 0
            for (m in members) {
                if (m >= nodeCount) continue
                pts[w++] = posX[m]; pts[w++] = posY[m]
            }
            out.add(snap.groupIds[gi] to if (w == pts.size) pts else pts.copyOf(w))
        }
        return out
    }

    private companion object {
        const val NO_SIGNATURE = -1
        const val HASH_MULTIPLIER = 31
        const val SIGNATURE_PRIME = 1_000_003
        const val MIN_GROUP_CAPACITY = 8
        const val WEIGHT_EPSILON = 1e-4f
        const val MIN_DIST_SQ = 0.01f
        const val JITTER_MASK = 0xF
        const val JITTER_STEP = 0.1f
        const val JITTER_BASE = 0.01f
    }
}

package com.moly3.cedarjam.core.graphengine

/**
 * Structure-of-arrays storage for one graph, indexed 0 until [size].
 *
 * Plain parallel `FloatArray`s grown on demand (never reallocated per frame) so the
 * solvers do zero allocation in their hot loop. Every engine in this module shares
 * exactly this layout — it is the "node state" half of the decomposed core.
 */
class GraphBuffers {
    var posX = FloatArray(0); private set
    var posY = FloatArray(0); private set
    var velX = FloatArray(0); private set
    var velY = FloatArray(0); private set
    var forceX = FloatArray(0); private set
    var forceY = FloatArray(0); private set

    /** Number of live nodes currently described by the arrays. */
    var size = 0; private set

    /** Grow (never shrink) all arrays to hold at least [n] nodes, then set [size] = n. */
    fun resize(n: Int) {
        if (posX.size < n) {
            val cap = n.coerceAtLeast(MIN_CAPACITY)
            posX = FloatArray(cap)
            posY = FloatArray(cap)
            velX = FloatArray(cap)
            velY = FloatArray(cap)
            forceX = FloatArray(cap)
            forceY = FloatArray(cap)
        }
        size = n
    }

    fun zeroForces() {
        forceX.fill(0f, 0, size)
        forceY.fill(0f, 0, size)
    }

    fun zeroVelocities() {
        velX.fill(0f, 0, size)
        velY.fill(0f, 0, size)
    }

    private companion object {
        const val MIN_CAPACITY = 16
    }
}

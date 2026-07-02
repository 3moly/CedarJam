package com.moly3.cedarjam.core.graphengine

import com.moly3.cedarjam.core.graphengine.engines.AnchorEngine
import com.moly3.cedarjam.core.graphengine.engines.AtlasEngine
import com.moly3.cedarjam.core.graphengine.engines.CalmEngine
import com.moly3.dataviz.core.graph.engine.IGraphEngine

/**
 * Construct one of the three engines by [kind]. The single swap point CedarJam uses so
 * Calm / Atlas / Anchor are interchangeable (and later surfaceable in graph settings).
 *
 * @param config override the per-variant default preset if you want custom behaviour.
 */
fun <Id, Data> graphEngine(
    kind: EngineKind = EngineKind.CALM,
    config: GraphEngineConfig? = null,
): IGraphEngine<Id, Data> = when (kind) {
    EngineKind.CALM -> CalmEngine(config ?: GraphEngineConfig.Calm)
    EngineKind.ATLAS -> AtlasEngine(config ?: GraphEngineConfig.Atlas)
    EngineKind.ANCHOR -> AnchorEngine(config ?: GraphEngineConfig.Anchor)
}

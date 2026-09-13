package io.aequicor.visualization.engine.ir.resolve

import io.aequicor.visualization.engine.ir.model.PropValue

/** Resolved external leaf. Its authored representation remains an ordinary library Instance. */
data class ExternalComponent(
    val libraryId: String,
    val componentId: String,
    val props: Map<String, PropValue>,
    val variant: Map<String, String>,
)

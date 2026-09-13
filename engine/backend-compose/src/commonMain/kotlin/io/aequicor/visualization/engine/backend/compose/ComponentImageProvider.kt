package io.aequicor.visualization.engine.backend.compose

import androidx.compose.ui.graphics.ImageBitmap
import io.aequicor.visualization.engine.ir.resolve.ExternalComponent

/** Lookup only: no composition, I/O or allocation in the Canvas draw pass. */
interface ComponentImageProvider {
    val generation: Int
    fun resolve(component: ExternalComponent, width: Double, height: Double): ImageBitmap?
}
object NoComponentImages : ComponentImageProvider {
    override val generation = 0
    override fun resolve(component: ExternalComponent, width: Double, height: Double): ImageBitmap? = null
}

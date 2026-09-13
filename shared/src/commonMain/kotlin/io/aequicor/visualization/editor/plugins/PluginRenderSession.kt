package io.aequicor.visualization.editor.plugins

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.aequicor.visualization.engine.backend.compose.ComponentImageProvider
import io.aequicor.visualization.engine.ir.layout.LayoutBox
import io.aequicor.visualization.engine.ir.resolve.ExternalComponent
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.ceil

val LocalPluginRenderSession = staticCompositionLocalOf<PluginRenderSession?> { null }

/** Project-scoped bounded cache. prepare is called by a cancellable composition effect, not draw. */
class PluginRenderSession(private val registry: DesignSystemPlugins, private val byteLimit: Long = 64L * 1024 * 1024) : ComponentImageProvider {
    private val cache = linkedMapOf<ComponentRenderRequest, ComponentRaster>()
    val errors = mutableStateMapOf<ComponentRenderRequest, String>()
    override var generation by mutableStateOf(0)
        private set
    private var closed = false
    private var revision = 0
    private var bytes = 0L
    var retryRevision by mutableStateOf(0)
        private set
    val cachedCount: Int get() = cache.size
    fun retry() { errors.clear(); retryRevision++ }

    override fun resolve(component: ExternalComponent, width: Double, height: Double) =
        request(component, width, height)?.let { cache[it]?.image }

    suspend fun prepare(requests: List<ComponentRenderRequest>) {
        val attempt = ++revision
        for (request in requests.distinct()) {
            currentCoroutineContext().ensureActive()
            if (closed || attempt != revision) return
            if (cache.containsKey(request)) continue
            if (errors.containsKey(request)) continue
            val validation = registry.errors(request.component)
            if (validation.isNotEmpty()) {
                recordError(request, validation.joinToString("; "))
                continue
            }
            val plugin = registry.plugin(request.component.libraryId) ?: continue
            var pending: ComponentRaster? = null
            try {
                pending = plugin.render(request)
                currentCoroutineContext().ensureActive()
                if (closed || attempt != revision) continue
                val cost = request.width.toLong() * request.height * 4
                require(cost <= byteLimit) { "Component exceeds raster budget" }
                while (bytes + cost > byteLimit || cache.size >= 96) {
                    val first = cache.entries.first()
                    cache.remove(first.key)
                    bytes -= first.key.width.toLong() * first.key.height * 4
                    dispose(first.key, first.value)
                }
                cache[request] = pending
                pending = null
                bytes += cost
                generation++
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                plugin.reportFailure(request.component.componentId, "render", failure)
                if (!closed && attempt == revision) recordError(request, "Preview unavailable. Retry.")
            } finally {
                pending?.let { dispose(request, it) }
            }
        }
    }
    private fun recordError(request: ComponentRenderRequest, message: String) {
        if (request !in errors && errors.size >= 96) errors.remove(errors.keys.first())
        errors[request] = message
    }
    private fun dispose(request: ComponentRenderRequest, raster: ComponentRaster) {
        try { raster.dispose() }
        catch (failure: Exception) {
            registry.plugin(request.component.libraryId)?.reportFailure(request.component.componentId, "dispose", failure)
            recordError(request, "Preview cleanup failed. Reopen the project.")
        }
    }
    fun close() {
        closed = true
        revision++
        cache.forEach { (key, image) -> dispose(key, image) }
        cache.clear()
        bytes = 0
        generation++
    }
    companion object {
        fun request(component: ExternalComponent, width: Double, height: Double): ComponentRenderRequest? {
            if (!width.isFinite() || !height.isFinite() || width <= 0 || height <= 0 || width > 4096 || height > 4096) return null
            val w = ceil(width).toInt(); val h = ceil(height).toInt()
            if (w.toLong() * h > 4_194_304) return null
            return ComponentRenderRequest(component, w, h)
        }
        fun requests(layout: LayoutBox?): List<ComponentRenderRequest> {
            if (layout == null) return emptyList()
            return listOfNotNull(layout.node.externalComponent?.let { request(it, layout.width, layout.height) }) +
                layout.children.flatMap { requests(it) }
        }
    }
}

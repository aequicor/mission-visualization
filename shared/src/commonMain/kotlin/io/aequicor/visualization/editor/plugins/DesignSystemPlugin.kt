package io.aequicor.visualization.editor.plugins

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import io.aequicor.visualization.engine.ir.model.PropValue
import io.aequicor.visualization.engine.ir.resolve.ExternalComponent

/** Build-time injection. Plugins own isolated fixture state, never application services. */
interface DesignSystemPlugin {
    val id: String
    val name: String
    val components: List<PluginComponent>
    suspend fun render(request: ComponentRenderRequest): ComponentRaster
    @Composable fun Preview(component: ExternalComponent, modifier: Modifier)
    /** Called once when the editor leaves composition. */
    fun close() {}
    fun reportEvent(event: String, componentId: String) {}
    /** Sanitized operation metadata; the host never logs authored property values. */
    fun reportFailure(componentId: String, operation: String, cause: Throwable)
}

enum class PluginPropertyType { TEXT, BOOLEAN, NUMBER }
data class PluginProperty(
    val id: String,
    val label: String,
    val type: PluginPropertyType,
    val default: PropValue,
)
data class PluginComponent(
    val id: String,
    val name: String,
    val group: String,
    val width: Int,
    val height: Int,
    val properties: List<PluginProperty> = emptyList(),
    val variants: Map<String, List<String>> = emptyMap(),
    val variantLabels: Map<String, String> = emptyMap(),
    val variantValueLabels: Map<String, Map<String, String>> = emptyMap(),
) {
    fun instance(library: String) = ExternalComponent(
        library, id, properties.associate { it.id to it.default },
        variants.mapValues { it.value.first() },
    )
    fun validate(value: ExternalComponent): List<String> = buildList {
        value.props.forEach { (key, value) ->
            val definition = properties.find { it.id == key }
            val valid = when (definition?.type) {
                PluginPropertyType.TEXT -> value is PropValue.Text
                PluginPropertyType.BOOLEAN -> value is PropValue.Bool
                PluginPropertyType.NUMBER -> value is PropValue.Number && value.value.isFinite()
                null -> false
            }
            if (!valid) add("Unsupported property: $key")
        }
        value.variant.forEach { (key, value) ->
            if (value !in variants[key].orEmpty()) add("Unsupported variant: $key")
        }
    }
}
data class ComponentRenderRequest(val component: ExternalComponent, val width: Int, val height: Int) {
    init { require(width in 1..4096 && height in 1..4096 && width.toLong() * height <= 4_194_304) }
}
/** Cache owns the raster; disposal releases native resources. */
class ComponentRaster(val image: ImageBitmap, val dispose: () -> Unit = {})

class DesignSystemPlugins(val plugins: List<DesignSystemPlugin>) {
    init {
        require(plugins.map { it.id }.distinct().size == plugins.size) { "Duplicate plugin ID" }
        plugins.forEach { plugin ->
            require(plugin.id.isNotBlank())
            require(plugin.components.map { it.id }.distinct().size == plugin.components.size) { "Duplicate component ID" }
            plugin.components.forEach { c ->
                require(c.id.isNotBlank() && c.width in 1..4096 && c.height in 1..4096)
                require(c.properties.map { it.id }.distinct().size == c.properties.size)
                require(c.variants.values.all { it.isNotEmpty() && it.distinct().size == it.size })
                require(c.validate(c.instance(plugin.id)).isEmpty())
            }
        }
    }
    val libraryIds = plugins.map { it.id }.toSet()
    fun plugin(id: String) = plugins.find { it.id == id }
    fun definition(value: ExternalComponent) = plugin(value.libraryId)?.components?.find { it.id == value.componentId }
    fun errors(value: ExternalComponent): List<String> = when {
        plugin(value.libraryId) == null -> listOf("Plugin unavailable: ${value.libraryId}")
        definition(value) == null -> listOf("Component unavailable: ${value.componentId}")
        else -> definition(value)!!.validate(value)
    }
}

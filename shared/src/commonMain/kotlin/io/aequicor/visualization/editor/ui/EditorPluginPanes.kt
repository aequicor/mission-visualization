package io.aequicor.visualization.editor.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import io.aequicor.visualization.editor.ui.theme.LocalEditorColors
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.aequicor.visualization.MissionEditorStateHolder
import io.aequicor.visualization.editor.plugins.*
import io.aequicor.visualization.editor.presentation.DesignEditorIntent
import io.aequicor.visualization.editor.presentation.CompactLabel
import io.aequicor.visualization.editor.presentation.isNodeLocked
import io.aequicor.visualization.engine.ir.model.*
import io.aequicor.visualization.engine.ir.resolve.ExternalComponent

@Composable
fun EditorPluginSourcePane(state: MissionEditorStateHolder, modifier: Modifier = Modifier) {
    if (state.designPlugins.plugins.isEmpty()) { EditorSourcePane(state, modifier); return }
    var catalog by remember { mutableStateOf(true) }
    Column(modifier.background(LocalEditorColors.current.paneSurface)) {
        PluginPaneTabs(listOf("Components", "Sources"), if (catalog) "Components" else "Sources") { catalog = it == "Components" }
        if (!catalog) { EditorSourcePane(state, Modifier.weight(1f)); return@Column }
        var query by remember { mutableStateOf("") }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(8.dp), label = { Text("Search components") }, singleLine = true)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(8.dp)) {
            for (plugin in state.designPlugins.plugins) {
                Text(plugin.name, style = MaterialTheme.typography.titleMedium)
                for ((group, components) in plugin.components.filter { it.name.contains(query, true) || it.group.contains(query, true) }.groupBy { it.group }) {
                    Text(group, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelLarge)
                    for (component in components) {
                        TextButton(
                            onClick = { plugin.reportEvent("insert_requested", component.id); insertPluginComponent(state, component, plugin.id) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColors(contentColor = LocalEditorColors.current.onAccentContainer),
                            enabled = insertionParent(state)?.let { !state.designState.isNodeLocked(it.id) } == true,
                        ) {
                            Text(component.name)
                        }
                    }
                }
            }
        }
    }
}

private fun insertPluginComponent(state: MissionEditorStateHolder, definition: PluginComponent, libraryId: String) {
    val document = state.designState.document ?: return
    val parent = insertionParent(state) ?: return
    val value = definition.instance(libraryId)
    var index = 1
    while (document.nodeById("plugin-$index") != null) index++
    val node = DesignNode(
        id = "plugin-$index", type = "instance", name = definition.name,
        kind = DesignNodeKind.Instance(definition.id.bindable(), libraryId, value.variant, value.props),
        position = DesignPoint(16.0, 16.0), size = DesignSize(definition.width.toDouble(), definition.height.toDouble()),
        sizing = DesignSizing(SizingMode.Fixed, SizingMode.Fixed),
    )
    state.dispatch(DesignEditorIntent.InsertPluginComponent(parent.id, node))
}

@Composable
fun EditorPluginInspectorPane(state: MissionEditorStateHolder, modifier: Modifier = Modifier) {
    val node = state.designState.selectedNode
    val instance = node?.kind as? DesignNodeKind.Instance
    if (state.designPlugins.plugins.isEmpty() || instance == null || instance.libraryRef.isBlank()) { EditorInspectorPane(state, modifier); return }
    var componentTab by remember(node.id) { mutableStateOf(true) }
    Column(modifier.background(LocalEditorColors.current.paneSurface)) {
        PluginPaneTabs(listOf("Component", "Layout"), if (componentTab) "Component" else "Layout") { componentTab = it == "Component" }
        if (!componentTab) { EditorInspectorPane(state, Modifier.weight(1f)); return@Column }
        val value = ExternalComponent(instance.libraryRef, instance.componentId.literalOrNull().orEmpty(), instance.props, instance.variant)
        val definition = state.designPlugins.definition(value)
        val plugin = state.designPlugins.plugin(value.libraryId)
        val errors = state.designPlugins.errors(value)
        val renders = LocalPluginRenderSession.current
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(node.name, style = MaterialTheme.typography.titleMedium)
            errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
            if (definition == null || plugin == null) return@Column
            val editable = !state.designState.isNodeLocked(node.id)
            if (!editable) Text("Layer is locked", style = MaterialTheme.typography.labelMedium)
            for (property in definition.properties) {
                val current = instance.props[property.id] ?: property.default
                PluginPropertyField(property, current, editable) { next ->
                    state.dispatch(DesignEditorIntent.UpdatePluginComponent(node.id, instance.copy(props = instance.props + (property.id to next))))
                }
            }
            for ((axis, choices) in definition.variants) {
                Text(definition.variantLabels[axis] ?: axis, style = MaterialTheme.typography.labelMedium)
                val labels = definition.variantValueLabels[axis].orEmpty()
                val icon = when (axis) { "platform" -> EditorIcon.Screens; "textScale" -> EditorIcon.Text; else -> EditorIcon.Component }
                SelectField(
                    enabled = editable,
                    value = labels[instance.variant[axis] ?: choices.first()] ?: (instance.variant[axis] ?: choices.first()), options = choices.map { labels[it] ?: it },
                    onSelect = { selected ->
                        val choice = choices.first { (labels[it] ?: it) == selected }
                        state.dispatch(DesignEditorIntent.UpdatePluginComponent(node.id, instance.copy(variant = instance.variant + (axis to choice))))
                    },
                    leadingContent = { EditorSvgIcon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    optionLeadingContent = { EditorSvgIcon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
            }
            Text("Interactive preview", style = MaterialTheme.typography.titleMedium)
            val box = state.artboardLayout?.allBoxes()?.find { it.node.sourceId == node.id }
            val width = box?.width ?: node.size.width ?: definition.width.toDouble()
            val height = box?.height ?: node.size.height ?: definition.height.toDouble()
            val request = PluginRenderSession.request(value, width, height)
            if (errors.isEmpty() && request != null) {
                Box(Modifier.fillMaxWidth().height(height.coerceAtMost(480.0).dp)
                    .horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState())) {
                    key(node.id, value) { plugin.Preview(value, Modifier.size(width.dp, height.dp)) }
                }
            }
            val failure = renders?.errors?.entries?.firstOrNull { it.key.component == value }?.value
            if (failure != null) {
                Text(failure, color = MaterialTheme.colorScheme.error)
                Button({ renders.retry() }) { Text("Retry") }
            }
            if (request == null) Text("Preview size limit: 4096 px per side, 4 megapixels.", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun PluginPropertyField(property: PluginProperty, current: PropValue, enabled: Boolean, commit: (PropValue) -> Unit) {
    if (property.type == PluginPropertyType.BOOLEAN) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox((current as? PropValue.Bool)?.value ?: false, { commit(PropValue.Bool(it)) }, enabled = enabled)
            Text(property.label)
        }
        return
    }
    val initial = when (current) { is PropValue.Text -> current.value; is PropValue.Number -> current.value.toString(); else -> "" }
    var draft by remember(current) { mutableStateOf(initial) }
    val number = draft.toDoubleOrNull()?.takeIf { it.isFinite() }
    val invalid = property.type == PluginPropertyType.NUMBER && number == null
    OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text(property.label) }, isError = invalid, enabled = enabled)
    if (draft != initial) Button(enabled = enabled && !invalid, onClick = {
        commit(if (property.type == PluginPropertyType.NUMBER) PropValue.Number(number!!) else PropValue.Text(draft))
    }) { Text("Apply") }
}

/** Narrow windows keep one usable pane instead of shrinking all three below their minimums. */
@Composable
fun EditorPluginNarrowLayout(state: MissionEditorStateHolder) {
    var pane by remember { mutableStateOf("Canvas") }
    Column(Modifier.fillMaxSize().background(LocalEditorColors.current.paneSurface)) {
        PluginPaneTabs(listOf("Components", "Canvas", "Properties"), pane) { pane = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (pane) {
                "Components" -> EditorPluginSourcePane(state, Modifier.fillMaxSize())
                "Properties" -> EditorPluginInspectorPane(state, Modifier.fillMaxSize())
                else -> EditorCanvasPane(state, Modifier.fillMaxSize())
            }
        }
    }
}

private fun insertionParent(state: MissionEditorStateHolder): DesignNode? {
    val document = state.designState.document ?: return null
    return state.designState.selectedNode?.takeIf { it.kind == DesignNodeKind.Frame }
        ?: document.pageById(state.designState.selectedPageId)?.children?.firstOrNull()?.takeIf { it.kind == DesignNodeKind.Frame }
}

@Composable
private fun PluginPaneTabs(tabs: List<String>, selected: String, onSelect: (String) -> Unit) {
    val colors = LocalEditorColors.current
    CompositionLocalProvider(LocalEditorColors provides colors.copy(accent = colors.onAccentContainer)) {
        TabStrip(tabs, selected, { CompactLabel(it) }, icon = {
            when (it) { "Components", "Component" -> EditorIcon.Component; "Sources" -> EditorIcon.Source; "Canvas" -> EditorIcon.Frame; else -> EditorIcon.Inspector }
        }, onSelect = onSelect)
    }
}

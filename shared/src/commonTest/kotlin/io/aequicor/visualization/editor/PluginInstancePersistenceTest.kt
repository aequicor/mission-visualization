package io.aequicor.visualization.editor

import io.aequicor.visualization.editor.domain.MissionDocumentSource
import io.aequicor.visualization.editor.domain.compileMissionDocuments
import io.aequicor.visualization.editor.presentation.*
import io.aequicor.visualization.engine.ir.model.*
import io.aequicor.visualization.engine.ir.resolve.*
import kotlin.test.*

class PluginInstancePersistenceTest {
    private fun initial() = createDesignEditorState(compileMissionDocuments(listOf(MissionDocumentSource("paper.layout.md", """
        ---
        screen: paper-test
        sourceLocale: en-US
        ---
        # Paper test
        ## Frame: Canvas id canvas 800 by 600
    """.trimIndent()))))

    private fun instance() = DesignNode(
        id = "paper-button-1", type = "instance", name = "PaperButton",
        kind = DesignNodeKind.Instance("PaperButton".bindable(), "paper", mapOf("state" to "NORMAL", "platform" to "Windows"), mapOf("text" to PropValue.Text("Save"))),
        position = DesignPoint(16.0, 24.0), size = DesignSize(200.0, 72.0),
        sizing = DesignSizing(SizingMode.Fixed, SizingMode.Fixed),
    )
    @Test fun insertEditUndoRedoAndReopenRetainsInstanceIdentityAndProperties() {
        val before = initial()
        val inserted = reduceDesignEditor(before, DesignEditorIntent.InsertPluginComponent("canvas", instance()))
        assertNotEquals(before.sources, inserted.sources, inserted.diagnostics.joinToString { it.message })
        assertEquals("paper-button-1", inserted.selectedNodeId)
        val kind = inserted.document!!.nodeById("paper-button-1")!!.kind as DesignNodeKind.Instance
        val editedKind = kind.copy(props = kind.props + ("text" to PropValue.Text("Строка \"Paper\"\nВторая строка")), variant = kind.variant + ("state" to "DISABLED"))
        val edited = reduceDesignEditor(inserted, DesignEditorIntent.UpdatePluginComponent("paper-button-1", editedKind))
        assertNotEquals(inserted.sources, edited.sources, edited.diagnostics.joinToString { it.message })
        assertTrue(edited.diagnostics.none { it.severity == DesignSeverity.Error }, edited.diagnostics.joinToString { it.message })
        val undone = reduceDesignEditor(edited, DesignEditorIntent.Undo)
        assertEquals(inserted.sources, undone.sources)
        val redone = reduceDesignEditor(undone, DesignEditorIntent.Redo)
        assertEquals(edited.sources, redone.sources)
        val reopened = initial().copy(document = compileMissionDocuments(redone.sources).document)
        val restored = reopened.document!!.nodeById("paper-button-1")!!
        assertEquals(editedKind, restored.kind)
        assertEquals(200.0, restored.size.width)
        val resolver = DesignResolver(reopened.document!!, ResolveContext(externalLibraries = setOf("paper")))
        val resolved = resolver.resolveNodeTree(restored)!!
        assertEquals("paper", resolved.externalComponent!!.libraryId)
        assertEquals("paper-button-1", resolved.selectableId)
        assertEquals(editedKind.props, resolved.externalComponent!!.props)
        assertTrue(resolver.diagnostics.isEmpty())
    }
    @Test fun missingPluginKeepsAuthoredReferenceAndReportsDiagnostic() {
        val document = initial().document!!
        val resolver = DesignResolver(document)
        val resolved = resolver.resolveNodeTree(instance())
        assertNotNull(resolved)
        assertTrue(resolver.diagnostics.any { it.message.contains("Unknown library") })
        assertEquals("paper", (instance().kind as DesignNodeKind.Instance).libraryRef)
    }
    @Test fun lockedContainerRejectsInsertionWithoutHistoryOrSourceMutation() {
        val state = reduceDesignEditor(initial(), DesignEditorIntent.SetLocked("canvas", true))
        val next = reduceDesignEditor(state, DesignEditorIntent.InsertPluginComponent("canvas", instance()))
        assertEquals(state, next)
    }
}

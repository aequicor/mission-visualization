package io.aequicor.visualization.editor.presentation

import io.aequicor.visualization.editor.domain.MissionDocumentSource
import io.aequicor.visualization.editor.domain.annotationLayersFrom
import io.aequicor.visualization.editor.domain.annotationSidecarFileName
import io.aequicor.visualization.editor.domain.compileMissionDocuments
import io.aequicor.visualization.editor.domain.editorSlmCompileOptions
import io.aequicor.visualization.editor.domain.isAnnotationSidecarFileName
import io.aequicor.visualization.editor.domain.mergeMissionDocuments
import io.aequicor.visualization.editor.domain.normalizeAnnotationSidecarSources
import io.aequicor.visualization.engine.frontend.blocks.TypedBlockKind
import io.aequicor.visualization.engine.frontend.compileSlm
import io.aequicor.visualization.engine.frontend.edit.DeleteSection
import io.aequicor.visualization.engine.frontend.edit.InsertChildSubtree
import io.aequicor.visualization.engine.frontend.edit.LayoutProp
import io.aequicor.visualization.engine.frontend.edit.isInteractionExpressibleInSlm
import io.aequicor.visualization.engine.frontend.edit.MoveSection
import io.aequicor.visualization.engine.frontend.edit.RenameNode as RenameNodeEdit
import io.aequicor.visualization.engine.frontend.edit.ReplaceSection
import io.aequicor.visualization.engine.frontend.edit.ReemitNode
import io.aequicor.visualization.engine.frontend.edit.SetEffects
import io.aequicor.visualization.engine.frontend.edit.SetFills
import io.aequicor.visualization.engine.frontend.edit.SetInteractions
import io.aequicor.visualization.engine.frontend.edit.SetMotion
import io.aequicor.visualization.engine.frontend.edit.SetLayoutProperty
import io.aequicor.visualization.engine.frontend.edit.SetNodeConstraints
import io.aequicor.visualization.engine.frontend.edit.SetBooleanOp
import io.aequicor.visualization.engine.frontend.edit.SetCornerRadii
import io.aequicor.visualization.engine.frontend.edit.SetStrokes
import io.aequicor.visualization.engine.frontend.edit.SetSizing
import io.aequicor.visualization.engine.frontend.edit.SetScreenFrame
import io.aequicor.visualization.engine.frontend.edit.SetNodePosition
import io.aequicor.visualization.engine.frontend.edit.SetNodeRotation
import io.aequicor.visualization.engine.frontend.edit.SetStyleProperty
import io.aequicor.visualization.engine.frontend.edit.SetText as SetTextEdit
import io.aequicor.visualization.engine.frontend.edit.SetTextStyle
import io.aequicor.visualization.engine.frontend.edit.SetTextSpans as SetTextSpansEdit
import io.aequicor.visualization.engine.frontend.edit.SetTextAutoResize as SetTextAutoResizeEdit
import io.aequicor.visualization.engine.frontend.edit.SetTextTruncate as SetTextTruncateEdit
import io.aequicor.visualization.engine.frontend.edit.SetTypedBlockScalar
import io.aequicor.visualization.engine.frontend.edit.SetVectorNetwork
import io.aequicor.visualization.engine.frontend.edit.SetViewBox
import io.aequicor.visualization.engine.frontend.edit.ScreenSourceWriter
import io.aequicor.visualization.engine.frontend.edit.SizingSpec
import io.aequicor.visualization.engine.frontend.edit.SlmEdit
import io.aequicor.visualization.engine.frontend.edit.StyleProp
import io.aequicor.visualization.engine.frontend.edit.YamlScalarValue
import io.aequicor.visualization.engine.frontend.edit.applySlmEdits
import io.aequicor.visualization.subsystems.figures.BooleanOperationKind
import io.aequicor.visualization.engine.ir.model.DesignColor
import io.aequicor.visualization.engine.ir.model.ContainerKind
import io.aequicor.visualization.engine.ir.model.DesignAutoLayout
import io.aequicor.visualization.engine.ir.model.DesignConstraints
import io.aequicor.visualization.engine.ir.model.DesignCornerRadius
import io.aequicor.visualization.engine.ir.model.DesignDiagnostic
import io.aequicor.visualization.subsystems.figures.DesignViewBox
import io.aequicor.visualization.engine.ir.model.DesignDocument
import io.aequicor.visualization.engine.ir.model.DesignEffect
import io.aequicor.visualization.engine.ir.model.DesignGap
import io.aequicor.visualization.engine.ir.model.DesignInsets
import io.aequicor.visualization.engine.ir.model.DesignLayoutChild
import io.aequicor.visualization.engine.ir.model.DesignNode
import io.aequicor.visualization.engine.ir.model.DesignNodeKind
import io.aequicor.visualization.engine.ir.model.DesignPaint
import io.aequicor.visualization.engine.ir.model.DesignPage
import io.aequicor.visualization.engine.ir.model.DesignPoint
import io.aequicor.visualization.engine.ir.model.DesignSize
import io.aequicor.visualization.engine.ir.model.DesignSeverity
import io.aequicor.visualization.engine.ir.model.DesignSizing
import io.aequicor.visualization.engine.ir.model.DesignStrokes
import io.aequicor.visualization.engine.ir.model.StrokeAlign
import io.aequicor.visualization.engine.ir.model.DesignTextStyle
import io.aequicor.visualization.engine.ir.model.Bindable
import io.aequicor.visualization.engine.ir.model.DesignUnit
import io.aequicor.visualization.engine.ir.model.TextLink
import io.aequicor.visualization.engine.ir.model.TextStyleRange
import io.aequicor.visualization.engine.ir.model.TextAutoResize
import io.aequicor.visualization.engine.ir.model.GradientKind
import io.aequicor.visualization.engine.ir.model.GradientStop
import io.aequicor.visualization.engine.ir.model.FramePreset
import io.aequicor.visualization.engine.ir.model.HorizontalConstraint
import io.aequicor.visualization.engine.ir.model.LayoutMode
import io.aequicor.visualization.engine.ir.model.GridTrack
import io.aequicor.visualization.subsystems.figures.ShapeType
import io.aequicor.visualization.engine.ir.model.SizingMode
import io.aequicor.visualization.engine.ir.model.VerticalConstraint
import io.aequicor.visualization.engine.ir.model.UnitValue
import io.aequicor.visualization.subsystems.figures.VectorNetwork
import io.aequicor.visualization.subsystems.figures.appendVertex
import io.aequicor.visualization.subsystems.figures.closePath
import io.aequicor.visualization.subsystems.figures.insertVertexOnSegment
import io.aequicor.visualization.subsystems.figures.moveHandle
import io.aequicor.visualization.subsystems.figures.moveVertex
import io.aequicor.visualization.subsystems.figures.removeVertex
import io.aequicor.visualization.subsystems.figures.setMirror
import io.aequicor.visualization.subsystems.figures.setVertexCornerRadius
import io.aequicor.visualization.subsystems.figures.toggleCorner
import io.aequicor.visualization.subsystems.figures.withWindingRule
import io.aequicor.visualization.subsystems.figures.PathFillRule
import io.aequicor.visualization.subsystems.figures.PathGeometry
import io.aequicor.visualization.subsystems.figures.RectD
import io.aequicor.visualization.subsystems.figures.VectorPath
import io.aequicor.visualization.subsystems.figures.arrowGeometry
import io.aequicor.visualization.subsystems.figures.bounds
import io.aequicor.visualization.subsystems.figures.ellipseArcGeometry
import io.aequicor.visualization.subsystems.figures.ellipseGeometry
import io.aequicor.visualization.subsystems.figures.fittedInto
import io.aequicor.visualization.subsystems.figures.lineGeometry
import io.aequicor.visualization.subsystems.figures.networkToGeometry
import io.aequicor.visualization.subsystems.figures.parseSvgPathToGeometry
import io.aequicor.visualization.subsystems.figures.regularPolygonGeometry
import io.aequicor.visualization.subsystems.figures.roundedRectGeometry
import io.aequicor.visualization.subsystems.figures.starGeometry
import io.aequicor.visualization.subsystems.figures.PathBooleanOp
import io.aequicor.visualization.subsystems.figures.pathBooleanFold
import io.aequicor.visualization.subsystems.figures.refitCurves
import io.aequicor.visualization.subsystems.figures.strokeOutline
import io.aequicor.visualization.subsystems.figures.toSvgPathData
import io.aequicor.visualization.subsystems.figures.translateSvgPoint
import io.aequicor.visualization.engine.ir.model.bindable
import io.aequicor.visualization.engine.ir.model.orZero
import io.aequicor.visualization.engine.ir.model.literalOrNull
import io.aequicor.visualization.engine.ir.model.isSelfDescribingAssetRef
import io.aequicor.visualization.subsystems.annotations.AnnotationPoint
import io.aequicor.visualization.subsystems.annotations.addAnnotationReference
import io.aequicor.visualization.subsystems.annotations.attachAnnotationImage
import io.aequicor.visualization.subsystems.annotations.attachAnnotationToNode
import io.aequicor.visualization.subsystems.annotations.deleteAnnotation
import io.aequicor.visualization.subsystems.annotations.detachAnnotationAnchor
import io.aequicor.visualization.subsystems.annotations.detachAnnotationImage
import io.aequicor.visualization.subsystems.annotations.moveAnnotation
import io.aequicor.visualization.subsystems.annotations.removeAnnotationReference
import io.aequicor.visualization.subsystems.annotations.setAnnotationKind
import io.aequicor.visualization.subsystems.annotations.setAnnotationStatus
import io.aequicor.visualization.subsystems.annotations.updateAnnotationText
import kotlin.math.cos
import kotlin.math.sin

private fun DesignCornerRadius?.orDefault(): DesignCornerRadius = this ?: DesignCornerRadius()

private fun DesignCornerRadius.withUpdates(intent: DesignEditorIntent.UpdateCornerRadiusPerCorner): DesignCornerRadius =
    copy(
        topLeft = intent.topLeft?.coerceAtLeast(0.0)?.bindable() ?: topLeft,
        topRight = intent.topRight?.coerceAtLeast(0.0)?.bindable() ?: topRight,
        bottomRight = intent.bottomRight?.coerceAtLeast(0.0)?.bindable() ?: bottomRight,
        bottomLeft = intent.bottomLeft?.coerceAtLeast(0.0)?.bindable() ?: bottomLeft,
    )

/**
 * Pure `(State, Intent) -> State` reducer. Selection and workspace-independent document
 * edits live here. Property edits that SLM can express (geometry, sizing, constraints,
 * visibility, lock, rename, text, opacity, radius, layout mode/gap/padding) write back to
 * the owning SLM source via [writeBackEdits] and mirror onto the working document in
 * lock-step, falling back to an in-memory-only edit for non-anchor / in-memory-created
 * nodes. Structural edits and not-yet-expressible property edits mutate only the working
 * document and record undo history ([DesignEditorState.editNode] / [editDocument]).
 */
internal fun reduceDesignEditorUnchecked(state: DesignEditorState, intent: DesignEditorIntent): DesignEditorState =
    when (intent) {
        // --- Selection ---
        is DesignEditorIntent.SelectPage -> {
            val page = state.document?.pageById(intent.pageId)
            val first = page?.children?.firstOrNull()?.id.orEmpty()
            state.copy(
                selectedPageId = page?.id ?: intent.pageId,
                selectedNodeId = first,
                selectedNodeIds = if (first.isBlank()) emptySet() else setOf(first),
                editingTextNodeId = "",
            )
        }
        is DesignEditorIntent.SelectNode -> state.selectSingle(intent.nodeId)
        is DesignEditorIntent.SelectNodes -> state.selectMany(intent.nodeIds)
        is DesignEditorIntent.ToggleNodeSelection -> {
            val next = if (intent.nodeId in state.selectedNodeIds) {
                state.selectedNodeIds - intent.nodeId
            } else {
                state.selectedNodeIds + intent.nodeId
            }
            state.selectMany(next)
        }
        DesignEditorIntent.ClearSelection ->
            state.copy(selectedNodeId = "", selectedNodeIds = emptySet(), editingTextNodeId = "")
        DesignEditorIntent.SelectAll -> {
            val ids = state.document?.pageById(state.selectedPageId)?.children?.map { it.id }?.toSet().orEmpty()
            state.selectMany(ids)
        }
        is DesignEditorIntent.SetEditingText ->
            // Exiting ("" ) is always allowed; entering edit mode on a locked node is not.
            if (intent.nodeId.isNotBlank() && state.isNodeLocked(intent.nodeId)) state
            else state.copy(editingTextNodeId = intent.nodeId)

        // --- Position / size / transform ---
        is DesignEditorIntent.UpdatePosition -> state.editUnlockedNode(intent.nodeId) { node ->
            val current = node.position ?: DesignPoint()
            node.copy(position = DesignPoint(intent.x ?: current.x.orZero, intent.y ?: current.y.orZero))
        }
        is DesignEditorIntent.PositionNode -> state.positionNodeWriteBack(intent)
        is DesignEditorIntent.UpdateSize -> state.editUnlockedNode(intent.nodeId) { node ->
            node.withExplicitSize(intent.width, intent.height)
        }
        is DesignEditorIntent.ResizeNode -> state.resizeNodeWriteBack(intent)
        is DesignEditorIntent.MoveNodes -> state.moveNodes(intent)
        is DesignEditorIntent.UpdateSizingMode -> state.editUnlockedNode(intent.nodeId) { node ->
            val sizing = node.sizing ?: DesignSizing()
            node.copy(sizing = sizing.copy(
                horizontal = intent.horizontal ?: sizing.horizontal,
                vertical = intent.vertical ?: sizing.vertical,
            ))
        }
        is DesignEditorIntent.UpdateConstraints -> state.updateConstraintsWriteBack(intent)
        is DesignEditorIntent.SetRotation -> state.editUnlockedNode(intent.nodeId) { it.copy(rotation = intent.degrees) }
        is DesignEditorIntent.RotateNode -> state.rotationNodeWriteBack(intent)
        is DesignEditorIntent.SetAbsolutePosition -> state.editUnlockedNode(intent.nodeId) { node ->
            node.copy(
                layoutChild = node.layoutChild.copy(absolute = true),
                position = DesignPoint(intent.x, intent.y),
            )
        }
        is DesignEditorIntent.FlipHorizontal -> state.flip(intent.nodeIds, horizontal = true)
        is DesignEditorIntent.FlipVertical -> state.flip(intent.nodeIds, horizontal = false)

        // --- Visibility / lock / structure ---
        // These stay editable on a locked node (respectLock = false) so it can still be
        // revealed, unlocked or renamed; they also write back to the node contract in SLM.
        is DesignEditorIntent.SetVisible -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Node, listOf("visible"), YamlScalarValue.Bool(intent.visible))),
            respectLock = false,
        ) { it.copy(visible = intent.visible.bindable()) }
        is DesignEditorIntent.SetLocked -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Node, listOf("locked"), YamlScalarValue.Bool(intent.locked))),
            respectLock = false,
        ) { it.copy(locked = intent.locked) }
        is DesignEditorIntent.RenameNode -> state.writeBackEdits(
            intent.nodeId,
            listOf(RenameNodeEdit(intent.nodeId, intent.name)),
            respectLock = false,
        ) { it.copy(name = intent.name) }
        is DesignEditorIntent.DeleteNodes -> state.deleteNodesWriteBack(intent.nodeIds)
        is DesignEditorIntent.DuplicateNodes -> state.duplicateNodesWriteBack(intent.nodeIds)
        is DesignEditorIntent.PasteNodes -> state.pasteNodesWriteBack(intent)
        is DesignEditorIntent.GroupNodes -> state.groupNodesWriteBack(intent)
        is DesignEditorIntent.ReorderNode -> state.reorderNodeWriteBack(intent)
        is DesignEditorIntent.ReparentNode -> state.reparentNodeWriteBack(intent)
        is DesignEditorIntent.InsertPluginComponent -> state.insertPluginComponent(intent)
        is DesignEditorIntent.UpdatePluginComponent -> state.updatePluginComponent(intent)
        is DesignEditorIntent.CreateObject -> state.createObject(intent)
        is DesignEditorIntent.CreateDiagramObject -> state.createDiagramObject(intent)
        is DesignEditorIntent.AddResourceMedia -> state.addResourceMedia(intent)
        is DesignEditorIntent.CreateScreen -> state.createScreenWriteBack(intent)
        is DesignEditorIntent.DuplicateScreen -> state.duplicateScreenWriteBack(intent)
        is DesignEditorIntent.DeleteScreen -> state.deleteScreenWriteBack(intent.pageId)
        is DesignEditorIntent.DetachInstance -> state.detachInstanceReduce(intent.nodeId)

        // --- Source ---
        is DesignEditorIntent.EditSource -> state.editSource(intent)

        // --- Layout container ---
        is DesignEditorIntent.SetLayoutMode -> state.setAutoLayoutMode(intent)
        is DesignEditorIntent.ConvertContainer -> state.convertContainer(intent)
        is DesignEditorIntent.SetLayoutGap -> if (state.isAutoLayout(intent.nodeId)) {
            state.writeBackEdits(
                intent.nodeId,
                listOf(SetLayoutProperty(intent.nodeId, LayoutProp.Gap, YamlScalarValue.Num(intent.gap))),
            ) { node -> node.copy(layout = node.layout.copy(gap = DesignGap.Fixed(intent.gap.bindable()))) }
        } else state
        is DesignEditorIntent.SetLayoutPadding -> if (state.isAutoLayout(intent.nodeId)) {
            state.writeBackEdits(
                intent.nodeId,
                paddingWriteBackEdits(intent.nodeId, intent.side, intent.value),
            ) { node -> node.copy(layout = node.layout.copy(padding = node.layout.padding.withSide(intent.side, intent.value))) }
        } else state
        is DesignEditorIntent.SetLayoutAlign -> if (state.isAutoLayout(intent.nodeId)) {
            state.editUnlockedNode(intent.nodeId) { node ->
                node.copy(layout = node.layout.copy(
                    alignItems = intent.alignItems ?: node.layout.alignItems,
                    justifyContent = intent.justifyContent ?: node.layout.justifyContent,
                ))
            }
        } else state
        is DesignEditorIntent.SetClipsContent -> state.editUnlockedNode(intent.nodeId) { node ->
            node.copy(layout = node.layout.copy(clipsContent = intent.clips))
        }
        is DesignEditorIntent.SetSticky -> state.editUnlockedNode(intent.nodeId) { node ->
            node.copy(scroll = node.scroll.copy(sticky = intent.sticky))
        }

        // --- Appearance / fill / stroke / effects ---
        is DesignEditorIntent.UpdateOpacity -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetStyleProperty(intent.nodeId, StyleProp.Opacity, YamlScalarValue.Num(intent.opacity.coerceIn(0.0, 1.0)))),
        ) { it.copy(opacity = intent.opacity.coerceIn(0.0, 1.0).bindable()) }
        is DesignEditorIntent.SetBlendMode -> state.editUnlockedNode(intent.nodeId) { it.copy(blendMode = intent.blendMode) }
        is DesignEditorIntent.UpdateCornerRadius -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetStyleProperty(intent.nodeId, StyleProp.Radius, YamlScalarValue.Num(intent.radius.coerceAtLeast(0.0)))),
        ) { it.copy(cornerRadius = DesignCornerRadius.all(intent.radius.coerceAtLeast(0.0).bindable())) }
        is DesignEditorIntent.UpdateCornerRadiusPerCorner -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetCornerRadii(intent.nodeId, state.document?.nodeById(intent.nodeId)?.cornerRadius
                .orDefault()
                .withUpdates(intent))),
        ) { node ->
            val current = node.cornerRadius ?: DesignCornerRadius()
            node.copy(cornerRadius = current.copy(
                topLeft = intent.topLeft?.coerceAtLeast(0.0)?.bindable() ?: current.topLeft,
                topRight = intent.topRight?.coerceAtLeast(0.0)?.bindable() ?: current.topRight,
                bottomRight = intent.bottomRight?.coerceAtLeast(0.0)?.bindable() ?: current.bottomRight,
                bottomLeft = intent.bottomLeft?.coerceAtLeast(0.0)?.bindable() ?: current.bottomLeft,
            ))
        }
        is DesignEditorIntent.PreviewCornerRadiusPerCorner -> state.editUnlockedNode(intent.nodeId) { node ->
            node.copy(cornerRadius = DesignCornerRadius(
                topLeft = intent.topLeft.coerceAtLeast(0.0).bindable(),
                topRight = intent.topRight.coerceAtLeast(0.0).bindable(),
                bottomRight = intent.bottomRight.coerceAtLeast(0.0).bindable(),
                bottomLeft = intent.bottomLeft.coerceAtLeast(0.0).bindable(),
                smoothing = node.cornerRadius?.smoothing ?: 0.0,
            ))
        }
        is DesignEditorIntent.UpdateSolidFill -> state.fillsWriteBack(intent.nodeId) { node ->
            val solid = DesignPaint.Solid(intent.color.bindable())
            val fills = node.fills.orEmpty()
            node.copy(fills = if (fills.isEmpty()) listOf(solid) else listOf(solid) + fills.drop(1), fillStyleId = "")
        }
        is DesignEditorIntent.FillCommand -> state.fillsWriteBack(intent.nodeId) { it.applyFillOp(intent.op) }
        is DesignEditorIntent.UpdateStroke -> state.strokesWriteBack(intent.nodeId) { node ->
            val current = node.strokes ?: DesignStrokes()
            val paints = if (intent.color != null) {
                listOf(DesignPaint.Solid(intent.color.bindable())) + current.paints.drop(1)
            } else {
                current.paints
            }
            node.copy(strokes = current.copy(paints = paints, weight = intent.weight?.bindable() ?: current.weight), strokeStyleId = "")
        }
        is DesignEditorIntent.StrokeCommand -> state.strokesWriteBack(intent.nodeId) { it.applyStrokeOp(intent.op) }
        is DesignEditorIntent.EffectCommand -> state.effectsWriteBack(intent.nodeId) { it.applyEffectOp(intent.op) }

        // --- Typography ---
        is DesignEditorIntent.UpdateTypography -> state.typographyWriteBack(intent)
        is DesignEditorIntent.UpdateTypographyRange -> state.typographyRangeWriteBack(intent)
        is DesignEditorIntent.SetTextRangeFills -> state.textRangeFillsWriteBack(intent)
        is DesignEditorIntent.SetTextRangeStyleRef -> state.textRangeStyleRefWriteBack(intent)
        is DesignEditorIntent.SetTextLink -> state.textLinkWriteBack(intent)
        is DesignEditorIntent.SetTextCharacters -> state.setTextCharactersWriteBack(intent)
        is DesignEditorIntent.SetTextAutoResize -> state.textAutoResizeWriteBack(intent)
        is DesignEditorIntent.SetTextTruncate -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTextTruncateEdit(intent.nodeId, intent.truncate)),
        ) patch@{ node ->
            val kind = node.kind as? DesignNodeKind.Text ?: return@patch node
            node.copy(kind = kind.copy(truncate = intent.truncate))
        }
        is DesignEditorIntent.SetTextList -> state.editUnlockedNode(intent.nodeId) patch@{ node ->
            val kind = node.kind as? DesignNodeKind.Text ?: return@patch node
            node.copy(kind = kind.copy(list = intent.list))
        }

        // --- Prototype behavior (interactions + motion) ---
        is DesignEditorIntent.InteractionCommand -> state.interactionsWriteBack(intent.nodeId) { node ->
            node.copy(interactions = applyInteractionOp(node.interactions, intent.op, state.defaultNavTarget(intent.nodeId)))
        }
        is DesignEditorIntent.MotionCommand -> state.motionWriteBack(intent.nodeId) { node ->
            node.copy(motion = applyMotionOp(node.motion, intent.op))
        }

        // --- Vector ---
        is DesignEditorIntent.MoveVectorPoint -> state.editUnlockedNode(intent.nodeId) { it.moveVectorPoint(intent) }
        is DesignEditorIntent.SetShapeType -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Shape, listOf("kind"), YamlScalarValue.Str(shapeToken(intent.shape)))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(shape = intent.shape))
        }
        is DesignEditorIntent.SetPointCount -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Shape, listOf("pointCount"), YamlScalarValue.Num(intent.count.toDouble()))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(pointCount = intent.count))
        }
        is DesignEditorIntent.SetStarInnerRadius -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Shape, listOf("innerRadius"), YamlScalarValue.Num(intent.ratio))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(innerRadius = intent.ratio))
        }
        is DesignEditorIntent.SetArcStart -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Shape, listOf("arcStart"), YamlScalarValue.Num(intent.degrees))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(arcStartDeg = intent.degrees))
        }
        is DesignEditorIntent.SetArcSweep -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Shape, listOf("arcSweep"), YamlScalarValue.Num(intent.degrees))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(arcSweepDeg = intent.degrees))
        }
        is DesignEditorIntent.SetArcRatio -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Shape, listOf("innerRadius"), YamlScalarValue.Num(intent.ratio))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(innerRadius = intent.ratio))
        }
        is DesignEditorIntent.SetIconRef -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Vector, listOf("iconRef"), YamlScalarValue.Str(intent.ref))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(iconRef = intent.ref))
        }
        is DesignEditorIntent.SetPathRef -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetTypedBlockScalar(intent.nodeId, TypedBlockKind.Vector, listOf("pathRef"), YamlScalarValue.Str(intent.ref))),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(pathRef = intent.ref))
        }
        is DesignEditorIntent.SetVectorViewBox -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetViewBox(intent.nodeId, intent.viewBox)),
        ) patch@{ node ->
            val shape = node.kind as? DesignNodeKind.Shape ?: return@patch node
            node.copy(kind = shape.copy(viewBox = intent.viewBox))
        }
        is DesignEditorIntent.SetBooleanOperation -> state.writeBackEdits(
            intent.nodeId,
            listOf(SetBooleanOp(intent.nodeId, intent.op, children = state.document?.nodeById(intent.nodeId)?.children?.map { it.id }.orEmpty())),
        ) patch@{ node ->
            if (node.kind !is DesignNodeKind.BooleanOperation) return@patch node
            node.copy(kind = DesignNodeKind.BooleanOperation(intent.op))
        }
        is DesignEditorIntent.SetWindingRule ->
            state.commitVectorNetwork(intent.nodeId) { it.withWindingRule(intent.rule) }
        is DesignEditorIntent.SetVertexCornerRadius ->
            state.commitVectorNetwork(intent.nodeId) { it.setVertexCornerRadius(intent.vertexIndex, intent.radius) }
        is DesignEditorIntent.SetRegionFill -> state.setRegionFill(intent.nodeId, intent.regionIndex, intent.fills)
        is DesignEditorIntent.RegionFillCommand -> state.regionFillCommand(intent.nodeId, intent.regionIndex, intent.op)
        is DesignEditorIntent.ConvertToEditableVector -> state.convertToEditableVector(intent.nodeId)
        is DesignEditorIntent.FlattenNode -> state.flattenNode(intent.nodeId)
        is DesignEditorIntent.OutlineStroke -> state.outlineStrokeNode(intent.nodeId)
        is DesignEditorIntent.MoveVectorVertex -> state.editUnlockedNode(intent.nodeId) patch@{ node ->
            val network = networkOf(node) ?: return@patch node
            node.withNetwork(network.moveVertex(intent.vertexIndex, intent.dx, intent.dy))
        }
        is DesignEditorIntent.MoveVectorHandle -> state.editUnlockedNode(intent.nodeId) patch@{ node ->
            val network = networkOf(node) ?: return@patch node
            node.withNetwork(network.moveHandle(intent.vertexIndex, intent.side, intent.dx, intent.dy))
        }
        is DesignEditorIntent.SetVertexMirror ->
            state.commitVectorNetwork(intent.nodeId) { it.setMirror(intent.vertexIndex, intent.mirror) }
        is DesignEditorIntent.ToggleVertexCorner ->
            state.commitVectorNetwork(intent.nodeId) { it.toggleCorner(intent.vertexIndex) }
        is DesignEditorIntent.AddVectorVertex ->
            state.commitVectorNetwork(intent.nodeId) { it.insertVertexOnSegment(intent.segmentIndex, intent.x, intent.y) }
        is DesignEditorIntent.AppendVectorVertex ->
            state.commitVectorNetwork(intent.nodeId) { it.appendVertex(intent.x, intent.y) }
        is DesignEditorIntent.DeleteVectorVertex ->
            state.commitVectorNetwork(intent.nodeId) { it.removeVertex(intent.vertexIndex) }
        is DesignEditorIntent.CloseVectorNetwork ->
            state.commitVectorNetwork(intent.nodeId) { it.closePath() }
        is DesignEditorIntent.CommitVectorNetwork ->
            state.commitVectorNetwork(intent.nodeId) { it }

        // --- Annotations (review layer; sidecar write-back via writeBackAnnotations) ---
        is DesignEditorIntent.AddAnnotation -> state.addAnnotationWriteBack(intent)
        is DesignEditorIntent.SetAnnotationText -> state.writeBackAnnotations(intent.screenFileName) {
            it.updateAnnotationText(intent.annotationId, intent.text)
        }
        is DesignEditorIntent.SetAnnotationKind -> state.writeBackAnnotations(intent.screenFileName) {
            it.setAnnotationKind(intent.annotationId, intent.kind)
        }
        is DesignEditorIntent.SetAnnotationStatus -> state.writeBackAnnotations(intent.screenFileName) {
            it.setAnnotationStatus(intent.annotationId, intent.status)
        }
        is DesignEditorIntent.CommitAnnotation -> state.writeBackAnnotations(intent.screenFileName) {
            it.setAnnotationKind(intent.annotationId, intent.kind)
                .updateAnnotationText(intent.annotationId, intent.text)
        }
        is DesignEditorIntent.AttachAnnotationImage -> state.writeBackAnnotations(intent.screenFileName) {
            it.attachAnnotationImage(intent.annotationId, intent.image)
        }
        is DesignEditorIntent.DetachAnnotationImage -> state.writeBackAnnotations(intent.screenFileName) {
            it.detachAnnotationImage(intent.annotationId)
        }
        is DesignEditorIntent.MoveAnnotation -> state.writeBackAnnotations(intent.screenFileName) {
            it.moveAnnotation(intent.annotationId, intent.x, intent.y)
        }
        is DesignEditorIntent.AttachAnnotationToNode -> state.writeBackAnnotations(intent.screenFileName) {
            it.attachAnnotationToNode(intent.annotationId, intent.nodeId, intent.offsetX, intent.offsetY)
        }
        is DesignEditorIntent.DetachAnnotationAnchor -> state.writeBackAnnotations(intent.screenFileName) {
            it.detachAnnotationAnchor(intent.annotationId, AnnotationPoint(intent.x, intent.y))
        }
        is DesignEditorIntent.AddAnnotationReference -> state.writeBackAnnotations(intent.screenFileName) {
            it.addAnnotationReference(intent.annotationId, intent.nodeId)
        }
        is DesignEditorIntent.RemoveAnnotationReference -> state.writeBackAnnotations(intent.screenFileName) {
            it.removeAnnotationReference(intent.annotationId, intent.nodeId)
        }
        is DesignEditorIntent.DeleteAnnotation -> state.writeBackAnnotations(intent.screenFileName) {
            it.deleteAnnotation(intent.annotationId)
        }
        is DesignEditorIntent.CancelAnnotationAuthoring -> state.writeBackAnnotations(intent.screenFileName) { layer ->
            val draft = layer.annotations.firstOrNull { it.id == intent.annotationId }
            if (
                draft != null &&
                draft.body.text.isBlank() &&
                draft.image == null &&
                draft.references.isEmpty()
            ) {
                layer.deleteAnnotation(intent.annotationId)
            } else {
                layer
            }
        }

        // --- Annotations (view; the document itself is untouched) ---
        // Activating annotation placement must also leave inline text edit: its full-canvas
        // field otherwise owns the press before the annotation gesture surface can see it.
        is DesignEditorIntent.SetAnnotationTool -> if (intent.tool == AnnotationTool.None) {
            state
        } else {
            state.copy(editingTextNodeId = "")
        }
        // The remaining view state is handled by reduceAnnotationWorkspace.
        is DesignEditorIntent.ToggleAnnotationExpanded,
        is DesignEditorIntent.SelectAnnotation,
        -> state

        // --- Diagram canvas (see DiagramEditing.kt) ---
        is DiagramEditorIntent -> state.reduceDiagramIntent(intent)

        // --- Interaction checkpoints ---
        DesignEditorIntent.BeginInteraction -> state.beginInteraction()
        DesignEditorIntent.EndInteraction -> state.endInteraction()
        DesignEditorIntent.CancelInteraction -> state.cancelInteraction()

        // --- History ---
        DesignEditorIntent.Undo -> state.undo()
        DesignEditorIntent.Redo -> state.redo()
    }

private fun DesignEditorState.beginInteraction(): DesignEditorState {
    val document = document ?: return copy(interacting = true)
    return copy(
        interacting = true,
        undoStack = (undoStack + document).takeLast(MaxDocumentHistory),
        redoStack = emptyList(),
    )
}

/**
 * Ends a drag. Drops the checkpoint taken at [beginInteraction] when the drag changed
 * nothing (a locked or auto-layout node that never moved), so an inert drag leaves no
 * "dead" undo entry.
 */
private fun DesignEditorState.endInteraction(): DesignEditorState {
    val document = document
    val inert = document != null && undoStack.lastOrNull() == document
    val trimmed = if (inert) copy(undoStack = undoStack.dropLast(1)) else this
    return trimmed.copy(interacting = false)
}

/**
 * Cancels a drag (Escape): restores the pre-drag document from the checkpoint and drops
 * it, so an aborted drag records no undo entry.
 */
private fun DesignEditorState.cancelInteraction(): DesignEditorState {
    val checkpoint = undoStack.lastOrNull() ?: return copy(interacting = false)
    return copy(
        document = checkpoint,
        undoStack = undoStack.dropLast(1),
        interacting = false,
    ).pruneSelection()
}

// --- Selection helpers -------------------------------------------------------

private fun DesignEditorState.selectSingle(nodeId: String): DesignEditorState {
    if (nodeId.isBlank()) return copy(selectedNodeId = "", selectedNodeIds = emptySet(), editingTextNodeId = "")
    val page = document?.pageOfNode(nodeId)
    return copy(
        selectedNodeId = nodeId,
        selectedNodeIds = setOf(nodeId),
        selectedPageId = page?.id ?: selectedPageId,
        editingTextNodeId = if (editingTextNodeId == nodeId) editingTextNodeId else "",
    )
}

private fun DesignEditorState.selectMany(ids: Set<String>): DesignEditorState {
    val doc = document
    // Preserve the exact marquee/Layers selection, including containers together with their
    // descendants. Manipulation commands collapse that hierarchy to its outermost selected nodes
    // so a child is not transformed twice when its selected parent moves or resizes.
    val existing = ids.filter { doc?.nodeById(it) != null }.toSet()
    if (existing.isEmpty()) return copy(selectedNodeId = "", selectedNodeIds = emptySet(), editingTextNodeId = "")
    val primary = if (selectedNodeId in existing) selectedNodeId else existing.last()
    val page = document?.pageOfNode(primary)
    return copy(
        selectedNodeId = primary,
        selectedNodeIds = existing,
        selectedPageId = page?.id ?: selectedPageId,
        editingTextNodeId = "",
    )
}

// --- Structural edits --------------------------------------------------------

private fun DesignEditorState.moveNodes(intent: DesignEditorIntent.MoveNodes): DesignEditorState {
    val document = document ?: return this
    val outermost = intent.nodeIds.filterNot { id ->
        intent.nodeIds.any { ancestorId ->
            ancestorId != id && document.isSelfOrAncestor(ancestorId, id)
        }
    }
    val movable = outermost.filter { id ->
        val node = document.nodeById(id)
        node != null && !node.locked && document.isCoordinatePositioned(id)
    }
    if (movable.isEmpty()) return this
    val moved = movable.fold(document) { doc, id ->
        doc.updateNode(id) { node ->
            val p = node.position ?: DesignPoint()
            node.copy(position = DesignPoint(p.x.orZero + intent.dx, p.y.orZero + intent.dy))
        }
    }
    return commitDocument(document, moved)
}

private fun DesignEditorState.deleteNodes(ids: Set<String>): DesignEditorState {
    val document = document ?: return this
    val deletable = ids.filter { document.nodeById(it)?.locked == false }.toSet()
    if (deletable.isEmpty()) return this
    val next = document.removeNodes(deletable)
    if (next == document) return this
    // Prune against the resulting tree: removing a node also drops its descendants,
    // so a selected child of a deleted parent must leave the selection too.
    val remaining = selectedNodeIds.filter { next.nodeById(it) != null }.toSet()
    val primary = if (selectedNodeId in remaining) selectedNodeId else remaining.firstOrNull().orEmpty()
    return pushHistory(document).copy(
        document = next,
        selectedNodeIds = remaining,
        selectedNodeId = primary,
        editingTextNodeId = "",
    )
}

/**
 * Builds the requested delete and mirrors every addressable delete root into its owning source.
 * Multi-file selections are prepared and validated together; an unaddressable or id-drifting
 * result is returned only as a candidate and rejected atomically by [reduceDesignEditor].
 */
private fun DesignEditorState.deleteNodesWriteBack(ids: Set<String>): DesignEditorState {
    val document = document ?: return this
    val deletable = ids.filter { document.nodeById(it)?.locked == false }.toSet()
    if (deletable.isEmpty()) return this
    // Nothing actually left the tree (e.g. only unknown/locked ids): don't touch sources.
    if (deleteNodes(deletable) === this) return this
    // Freeze annotation badges anchored inside the deleted subtrees at their pre-delete
    // on-canvas positions (FreePoint write-back per affected screen) BEFORE the nodes
    // leave the tree — a dangling node anchor would fall back near the document origin.
    val base = detachAnnotationsForNodeDelete(deletable)
    val inMemory = base.deleteNodes(deletable)

    // Address only the delete roots — ids none of whose ancestors are also being deleted — so a
    // parent+descendant multi-select never tries to delete an already-removed section twice.
    val roots = deletable.filter { id -> document.ancestorIdsOf(id).none { it in deletable } }
    val rootsByOwner = roots.groupBy { base.owningSourceIndex(it) }
    if (rootsByOwner.containsKey(null)) return inMemory
    if (rootsByOwner.size > 1) {
        val plans = rootsByOwner.entries.associate { (owner, nodeIds) ->
            owner!! to nodeIds.map { DeleteSection(it) }
        }
        return base.withMultiSourceStructuralEdits(plans, inMemory)
    }
    val owner = rootsByOwner.keys.singleOrNull() ?: return inMemory
    val edits = roots.map { DeleteSection(it) }
    val deletedSubtreeIds = deletable.flatMap { id ->
        document.nodeById(id)?.let { node -> listOf(node.id) + node.allDescendants().map { it.id } } ?: listOf(id)
    }.toSet()
    val ownerIds = base.compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val expected = ownerIds - deletedSubtreeIds
    return base.withStructuralSource(deletable.first(), edits, inMemory, expected)
}

/**
 * One planned duplication: a fresh-id [clone] to insert after [originalId] under [parentId]
 * at [index]. The plan is built by folding a working document so sibling clones that share a
 * prefix get distinct minted ids ([deepCopyWithFreshIds] sees the clones already placed).
 */
private data class DuplicationStep(
    val parentId: String,
    val originalId: String,
    val clone: DesignNode,
    val index: Int,
)

/**
 * Deterministic clone plan for duplicating [ids] (empty when nothing is duplicable). Pure in the
 * document, so the in-memory apply and the SLM write-back edits share identical minted ids.
 */
private fun DesignEditorState.duplicationPlan(ids: Set<String>): List<DuplicationStep> {
    val document = document ?: return emptyList()
    var working = document
    return buildList {
        // Duplicate each node next to itself; offset by (16,16) for visual separation.
        ids.forEach { id ->
            val original = working.nodeById(id) ?: return@forEach
            val clone = original.deepCopyWithFreshIds(working)
            val offset = clone.copy(position = clone.position?.let { DesignPoint(it.x.orZero + 16, it.y.orZero + 16) })
            val siblings = working.siblingsOf(id)
            val insertIndex = siblings.indexOfFirst { it.id == id }.let { if (it < 0) -1 else it + 1 }
            val parentId = working.parentNodeOf(id)?.id ?: working.topLevelOwnerPage(id)?.id ?: return@forEach
            working = working.insertNode(parentId, offset, insertIndex)
            add(DuplicationStep(parentId, id, offset, insertIndex))
        }
    }
}

/** In-memory duplicate: applies [plan] to the working document and selects the clones. */
private fun DesignEditorState.applyDuplication(plan: List<DuplicationStep>): DesignEditorState {
    val document = document ?: return this
    val working = plan.fold(document) { doc, step -> doc.insertNode(step.parentId, step.clone, step.index) }
    return pushHistory(document).copy(document = working).selectMany(plan.map { it.clone.id }.toSet())
}

private fun DesignEditorState.duplicateNodes(ids: Set<String>): DesignEditorState {
    val plan = duplicationPlan(ids)
    if (plan.isEmpty()) return this
    return applyDuplication(plan)
}

/**
 * Duplicates [ids] and mirrors each clone into its owning source as a fresh child section landing
 * right after its original ([InsertChildSubtree]). Cross-file plans commit together; any subtree
 * the emitter cannot round-trip is rejected by the central semantic gate.
 */
private fun DesignEditorState.duplicateNodesWriteBack(ids: Set<String>): DesignEditorState {
    val plan = duplicationPlan(ids)
    if (plan.isEmpty()) return this
    if (plan.any { step -> document?.pages?.any { it.id == step.parentId } == true }) {
        return rejectScreenRootClone()
    }
    val inMemory = applyDuplication(plan)

    // Only faithfully-expressible clones reach the patcher; the central contract turns this local
    // candidate return into an explicit rejection, never a published document-only state.
    if (plan.any { !it.clone.isStructurallyExpressible() }) return inMemory
    val owners = plan.map { owningSourceIndex(it.originalId) }
    if (owners.any { it == null }) return inMemory
    if (owners.distinct().size > 1) {
        val plans = plan.groupBy { owningSourceIndex(it.originalId)!! }.mapValues { (_, steps) ->
            steps.map { InsertChildSubtree(it.parentId, it.clone, afterSiblingId = it.originalId) }
        }
        return withMultiSourceStructuralEdits(plans, inMemory)
    }
    val owner = owners.firstOrNull() ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val mintedIds = plan.flatMap { step -> listOf(step.clone.id) + step.clone.allDescendants().map { it.id } }
    val expected = ownerIds + mintedIds
    // Each clone lands right after its original's footprint (afterSiblingId), preserving the
    // sibling order the working document already reflects.
    val edits = plan.map { InsertChildSubtree(it.parentId, it.clone, afterSiblingId = it.originalId) }
    return withStructuralSource(plan.first().originalId, edits, inMemory, expected)
}

private data class PasteStep(val parentId: String, val clone: DesignNode)

/**
 * A clone landing directly on a PAGE would copy a screen ROOT beside itself. A screen
 * source holds exactly one top-level section — any later `#` heading compiles as a
 * child of the first — so the sibling copy is not expressible in the source; that
 * operation is Duplicate Screen's job. Reject honestly: document, sources, history and
 * selection all stay untouched, and the user gets an actionable message instead of a
 * silent no-op.
 */
private fun DesignEditorState.rejectScreenRootClone(): DesignEditorState = copy(
    diagnostics = diagnostics + DesignDiagnostic(
        severity = DesignSeverity.Error,
        message = "A screen root frame cannot be copied beside itself: a screen source " +
            "holds exactly one top-level section. Use Duplicate Screen instead.",
    ),
)

/**
 * Deterministic landing plan for pasting clipboard [DesignEditorIntent.PasteNodes.nodes]:
 * each snapshot re-lands under its copy-time parent when that parent still exists, else
 * under the selected page's root frame (the create-object fallback). Pure in the document,
 * so the in-memory apply and the SLM write-back edits share identical minted ids.
 */
private fun DesignEditorState.pastePlan(intent: DesignEditorIntent.PasteNodes): List<PasteStep> {
    val document = document ?: return emptyList()
    var working = document
    return buildList {
        intent.nodes.forEach { snapshot ->
            val preferred = intent.parentIds[snapshot.id]?.takeIf { candidate ->
                working.pages.any { it.id == candidate } || working.nodeById(candidate) != null
            }
            val parentId = preferred
                ?: working.pageById(selectedPageId)?.children?.firstOrNull()?.id
                ?: working.pageById(selectedPageId)?.id
                ?: return@forEach
            val clone = snapshot.deepCopyWithFreshIds(working)
            val offset = clone.copy(
                position = clone.position?.let {
                    DesignPoint(it.x.orZero + intent.offsetX, it.y.orZero + intent.offsetY)
                },
            )
            working = working.insertNode(parentId, offset)
            add(PasteStep(parentId, offset))
        }
    }
}

/**
 * Pastes clipboard snapshots ([DesignEditorIntent.PasteNodes]) and mirrors each copy into
 * its landing parent's owning source as a fresh child section ([InsertChildSubtree]) —
 * one undoable step, selection on the copies. A local `return inMemory` here is a
 * CANDIDATE, not a published state: the central write-back contract turns a structural
 * document change with byte-identical sources into an explicit rejection (the
 * id-stability net), exactly as it does for duplicate.
 */
private fun DesignEditorState.pasteNodesWriteBack(
    intent: DesignEditorIntent.PasteNodes,
): DesignEditorState {
    val document = document ?: return this
    val plan = pastePlan(intent)
    if (plan.isEmpty()) return this
    if (plan.any { step -> document.pages.any { it.id == step.parentId } }) {
        return rejectScreenRootClone()
    }
    val working = plan.fold(document) { doc, step -> doc.insertNode(step.parentId, step.clone) }
    if (working == document) return this
    val inMemory = pushHistory(document).copy(document = working)
        .selectMany(plan.map { it.clone.id }.toSet())

    if (plan.any { !it.clone.isStructurallyExpressible() }) return inMemory
    // Ownership follows the LANDING parent (the originals may already be deleted).
    val owners = plan.map { owningSourceIndex(it.parentId) }
    if (owners.any { it == null }) return inMemory
    if (owners.distinct().size > 1) {
        val plans = plan.groupBy { owningSourceIndex(it.parentId)!! }.mapValues { (_, steps) ->
            steps.map { InsertChildSubtree(it.parentId, it.clone) }
        }
        return withMultiSourceStructuralEdits(plans, inMemory)
    }
    val owner = owners.firstOrNull() ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val mintedIds = plan.flatMap { step -> listOf(step.clone.id) + step.clone.allDescendants().map { it.id } }
    val edits = plan.map { InsertChildSubtree(it.parentId, it.clone) }
    return withStructuralSource(plan.first().parentId, edits, inMemory, ownerIds + mintedIds)
}

private data class GroupingPlan(
    val parentId: String,
    val group: DesignNode,
    val orderedChildren: List<DesignNode>,
)

/** Builds a Figma-style transparent group without changing the selected objects' visual geometry. */
private fun DesignEditorState.groupingPlan(intent: DesignEditorIntent.GroupNodes): GroupingPlan? {
    val document = document ?: return null
    if (intent.nodeIds.size < 2) return null
    val firstId = intent.nodeIds.firstOrNull() ?: return null
    val parent = document.parentNodeOf(firstId) ?: return null
    val selected = parent.children.filter { it.id in intent.nodeIds }
    if (selected.size != intent.nodeIds.size || selected.size < 2) return null
    if (selected.any { it.locked || !document.isCoordinatePositioned(it.id) }) return null

    val authoredPositions = selected.associate { node -> node.id to node.position }
    val fallbackPosition = if (authoredPositions.values.all { it != null } &&
        selected.all { it.size.width != null && it.size.height != null }
    ) {
        val minX = selected.minOf { authoredPositions.getValue(it.id)!!.x.orZero }
        val minY = selected.minOf { authoredPositions.getValue(it.id)!!.y.orZero }
        DesignPoint(minX, minY)
    } else {
        null
    }
    val position = intent.position ?: fallbackPosition ?: return null
    val fallbackSize = if (fallbackPosition != null) {
        val maxX = selected.maxOf { authoredPositions.getValue(it.id)!!.x.orZero + (it.size.width ?: 0.0) }
        val maxY = selected.maxOf { authoredPositions.getValue(it.id)!!.y.orZero + (it.size.height ?: 0.0) }
        DesignSize(maxX - fallbackPosition.x.orZero, maxY - fallbackPosition.y.orZero)
    } else {
        null
    }
    val size = intent.size ?: fallbackSize ?: return null
    val width = size.width?.takeIf { it > 0.0 } ?: return null
    val height = size.height?.takeIf { it > 0.0 } ?: return null

    val children = selected.map { node ->
        val childPosition = intent.childPositions[node.id] ?: node.position?.let {
            DesignPoint(it.x.orZero - position.x.orZero, it.y.orZero - position.y.orZero)
        } ?: return null
        node.copy(
            position = childPosition,
            anchors = null,
            constraints = DesignConstraints(),
            layoutChild = DesignLayoutChild(absolute = true),
        )
    }
    val group = DesignNode(
        id = EditorNodeFactory.uniqueId(document, "group"),
        type = "group",
        kind = DesignNodeKind.Frame,
        containerKind = ContainerKind.Frame,
        name = "Group",
        position = position,
        size = DesignSize(width, height),
        sizing = DesignSizing(SizingMode.Fixed, SizingMode.Fixed),
        layout = DesignAutoLayout(mode = LayoutMode.None),
        layoutChild = DesignLayoutChild(absolute = true),
        children = children,
    )
    return GroupingPlan(parent.id, group, children)
}

/** Replaces the selected sibling sections with one emitted group subtree, preserving their ids. */
private fun DesignEditorState.groupNodesWriteBack(intent: DesignEditorIntent.GroupNodes): DesignEditorState {
    val document = document ?: return this
    val plan = groupingPlan(intent) ?: return this
    // A nested heading cannot be interleaved with parent-owned CNL sentence nodes. Appending the
    // new group keeps the source structurally valid and makes the persisted and in-memory z-order
    // identical for both heading-authored and sentence-authored components.
    val grouped = document.removeNodes(intent.nodeIds).insertNode(plan.parentId, plan.group)
    if (grouped == document) return this
    val inMemory = pushHistory(document).copy(
        document = grouped,
        selectedNodeId = plan.group.id,
        selectedNodeIds = setOf(plan.group.id),
        editingTextNodeId = "",
    )

    if (!plan.group.isStructurallyExpressible()) return inMemory
    val parentOwner = owningSourceIndex(plan.parentId) ?: return inMemory
    if (plan.orderedChildren.any { owningSourceIndex(it.id) != parentOwner }) return inMemory
    val ownerIds = compiledResults.getOrNull(parentOwner)?.document?.pageTreeIds() ?: return inMemory
    val edits = buildList<SlmEdit> {
        // Reverse paint order keeps every earlier source anchor intact until it is deleted.
        plan.orderedChildren.asReversed().forEach { child -> add(DeleteSection(child.id)) }
        add(InsertChildSubtree(plan.parentId, plan.group))
    }
    return withStructuralSource(
        ownerNodeId = plan.parentId,
        edits = edits,
        inMemory = inMemory,
        expectedPageIds = ownerIds + plan.group.id,
    ) { recompiled ->
        recompiled.parentNodeOf(plan.group.id)?.id == plan.parentId &&
            recompiled.nodeById(plan.group.id)?.children?.map { it.id } == plan.orderedChildren.map { it.id }
    }
}

/**
 * Reorders [intent.nodeId] among its siblings in the candidate document
 * and, when the move is expressible as a same-parent heading relocation, mirrors the new z-order
 * into the owning SLM source by relocating the node's section after its new preceding sibling
 * ([MoveSection]) — z-order is document order in CNL (there is no `order:` scalar). A reorder never
 * changes the node set, so [withStructuralSource] runs with the owning page's id set unchanged plus
 * a parent-unchanged check. A prose sibling (no addressable heading anchor), a top-level (page)
 * parent or a non-expressible subtree makes the central contract reject the operation atomically.
 */
private fun DesignEditorState.reorderNodeWriteBack(intent: DesignEditorIntent.ReorderNode): DesignEditorState {
    val document = document ?: return this
    val siblings = document.siblingsOf(intent.nodeId)
    val current = siblings.indexOfFirst { it.id == intent.nodeId }
    if (current < 0) return this
    val target = when (intent.move) {
        ZOrderMove.Forward -> current + 1
        ZOrderMove.Backward -> current - 1
        ZOrderMove.ToFront -> siblings.size - 1
        ZOrderMove.ToBack -> 0
    }.coerceIn(0, siblings.size - 1)
    if (target == current) return this
    val inMemory = editDocument { it.reorderSibling(intent.nodeId, target) }
    // Defensive: an inert move (never happens once target != current) writes nothing.
    if (inMemory === this) return this

    // Persist the new z-order by physically relocating the heading section after the sibling that
    // now precedes it (mirrors reparent's [MoveSection]) — z-order is document order in CNL. The
    // A front landing is encoded by moving each formerly preceding sibling behind the target in
    // order; this uses the same after-sibling primitive without requiring a lossy subtree re-emit.
    // Any unaddressable prose/ir-splice sibling still makes the atomic batch fail cleanly.
    val moving = document.nodeById(intent.nodeId) ?: return inMemory
    val parentId = document.parentNodeOf(intent.nodeId)?.id ?: return inMemory
    val owner = owningSourceIndex(intent.nodeId) ?: return inMemory
    if (owningSourceIndex(parentId) != owner) return inMemory
    val newSiblings = inMemory.document?.siblingsOf(intent.nodeId) ?: return inMemory
    val movedIndex = newSiblings.indexOfFirst { it.id == intent.nodeId }
    if (movedIndex < 0) return inMemory
    val expected = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val edits = if (movedIndex == 0) {
        // Example [a,b,c] -> c first: move a after c, then b after a => [c,a,b].
        siblings.take(current).mapIndexed { index, sibling ->
            MoveSection(
                nodeId = sibling.id,
                newParentId = parentId,
                afterSiblingId = if (index == 0) intent.nodeId else siblings[index - 1].id,
            )
        }
    } else {
        listOf(MoveSection(intent.nodeId, parentId, newSiblings[movedIndex - 1].id))
    }
    if (edits.isEmpty()) return inMemory
    return withStructuralSource(intent.nodeId, edits, inMemory, expected) { recompiled ->
        recompiled.parentNodeOf(intent.nodeId)?.id == parentId
    }
}

/**
 * Reparents [intent.nodeId] under [intent.newParentId] and mirrors the move into the owning SLM
 * source(s). Same-file moves normally use [MoveSection]. A CNL sentence landing after a heading
 * sibling is promoted to its own heading through one delete+insert transaction because Markdown
 * cannot place parent-owned prose after a nested heading. Cross-file moves use the same re-emission
 * strategy. Parent, id, depth and semantic parity are validated before publication.
 */
private fun DesignEditorState.reparentNodeWriteBack(intent: DesignEditorIntent.ReparentNode): DesignEditorState {
    val document = document ?: return this
    val moving = document.nodeById(intent.nodeId) ?: return this
    val inMemory = editDocument {
        it.reparent(
            nodeId = intent.nodeId,
            newParentId = intent.newParentId,
            index = intent.index,
            position = intent.position,
            size = intent.size,
            rotation = intent.rotation,
        )
    }
    // No-op (cycle, missing end, or unchanged tree): don't touch sources.
    if (inMemory === this) return inMemory

    // Only faithfully-expressible subtrees write back (instance/media/vector-path stay in-memory).
    if (!moving.isStructurallyExpressible()) return inMemory
    // A cross-page move is a two-source transaction: delete the old section and insert the final
    // subtree in the target source, then compile and validate the complete project before either
    // source becomes visible to the editor.
    val movingOwner = owningSourceIndex(intent.nodeId) ?: return inMemory
    val parentOwner = owningSourceIndex(intent.newParentId) ?: return inMemory
    // Cross-source moves re-emit the whole IR subtree as headings, so its IR height must fit ATX 6.
    // Same-source moves retain the authored mixture of headings and CNL sentence children; the
    // source-aware SectionWriter validates the actual heading footprint without treating every
    // sentence child as another heading level.
    val childLevel = document.ancestorIdsOf(intent.newParentId).size + 2
    if (movingOwner != parentOwner && childLevel + moving.subtreeHeight() > 6) return inMemory

    // Placement: land right after the sibling preceding the moved node in its NEW order, so the
    // source order matches the in-memory tree. Landing before existing children (index 0 with
    // siblings) is not an append/after-sibling relocation, so it stays in-memory.
    val newSiblings = inMemory.document?.siblingsOf(intent.nodeId) ?: return inMemory
    val movedIndex = newSiblings.indexOfFirst { it.id == intent.nodeId }
    if (movedIndex < 0) return inMemory
    val afterSiblingId = when {
        movedIndex == 0 && newSiblings.size == 1 -> null
        movedIndex == 0 -> return inMemory
        else -> newSiblings[movedIndex - 1].id
    }

    if (movingOwner != parentOwner) {
        val finalNode = inMemory.document?.nodeById(intent.nodeId) ?: return inMemory
        return withMultiSourceStructuralEdits(
            plans = mapOf(
                movingOwner to listOf(DeleteSection(intent.nodeId)),
                parentOwner to listOf(InsertChildSubtree(intent.newParentId, finalNode, afterSiblingId)),
            ),
            inMemory = inMemory,
        )
    }

    val expected = compiledResults[movingOwner].document?.pageTreeIds() ?: return inMemory
    val ownerIndex = compiledResults[movingOwner].editIndex
    val cnlSentenceAfterHeading = ownerIndex.isCnlSentence(intent.nodeId) &&
        afterSiblingId?.let(ownerIndex::isHeading) == true
    val edits: List<SlmEdit> = if (cnlSentenceAfterHeading) {
        val finalNode = inMemory.document?.nodeById(intent.nodeId) ?: return inMemory
        if (childLevel + finalNode.subtreeHeight() > 6) return inMemory
        listOf(
            DeleteSection(intent.nodeId),
            InsertChildSubtree(intent.newParentId, finalNode, afterSiblingId),
        )
    } else {
        buildList {
            add(MoveSection(intent.nodeId, intent.newParentId, afterSiblingId))
            intent.position?.let {
                add(SetNodePosition(intent.nodeId, it.x.orZero, it.y.orZero))
                add(SetNodeConstraints(intent.nodeId, HorizontalConstraint.Left, VerticalConstraint.Top))
            }
            intent.size?.let { size ->
                add(
                    SetSizing(
                        nodeId = intent.nodeId,
                        width = SizingSpec(SizingMode.Fixed, size.width),
                        height = SizingSpec(SizingMode.Fixed, size.height),
                    ),
                )
            }
            intent.rotation?.let { add(SetNodeRotation(intent.nodeId, it)) }
        }
    }
    return withStructuralSource(intent.nodeId, edits, inMemory, expected) { recompiled ->
        val node = recompiled.nodeById(intent.nodeId)
        recompiled.parentNodeOf(intent.nodeId)?.id == intent.newParentId &&
            (intent.position == null || (node?.position == intent.position &&
                node.layoutChild.absolute &&
                node.constraints.horizontal == HorizontalConstraint.Left &&
                node.constraints.vertical == VerticalConstraint.Top)) &&
            (intent.size == null || node?.let {
                it.size == intent.size &&
                    it.sizing?.let { sizing ->
                        sizing.horizontal == SizingMode.Fixed && sizing.vertical == SizingMode.Fixed
                    } == true
            } == true) &&
            (intent.rotation == null || node?.rotation == intent.rotation)
    }
}

private fun DesignEditorState.createObject(intent: DesignEditorIntent.CreateObject): DesignEditorState {
    val document = document ?: return this
    val node = EditorNodeFactory.newObject(
        document = document,
        kind = intent.kind,
        x = intent.x,
        y = intent.y,
        width = intent.width,
        height = intent.height,
        fixedWidthText = intent.fixedWidthText,
    )
    val parentValid = intent.parentId in document.pages.map { it.id } || document.nodeById(intent.parentId) != null
    val parentId = if (parentValid) intent.parentId else document.pageById(selectedPageId)?.children?.firstOrNull()?.id
        ?: document.pageById(selectedPageId)?.id ?: return this
    // When the parent runs an Auto layout (row/column/grid), a newly created object should
    // flow inside it (Figma: dropping into an Auto layout frame inserts it into the stack)
    // rather than float at absolute coordinates. Free / top-level parents keep the factory's
    // absolute placement.
    val placed = when (document.nodeById(parentId)?.layout?.mode) {
        LayoutMode.Horizontal, LayoutMode.Vertical, LayoutMode.Grid ->
            node.copy(layoutChild = node.layoutChild.copy(absolute = false))
        else -> node
    }
    val next = document.insertNode(parentId, placed)
    if (next == document) return this
    val inMemory = pushHistory(document).copy(
        document = next,
        selectedNodeId = placed.id,
        selectedNodeIds = setOf(placed.id),
        editingTextNodeId = if (intent.enterTextEditing) placed.id else "",
    )
    // Structural write-back: emit `placed` as a fresh child section under the parent's owning
    // source ([InsertChildSubtree], appended at the end of the parent's footprint). A page-id /
    // prose / unaddressable parent, a node the section writer can't faithfully round-trip, or any
    // surviving-id drift keeps the in-memory create with every source byte-identical.
    if (!placed.isStructurallyExpressible()) return inMemory
    val owner = owningSourceIndex(parentId) ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val expected = ownerIds + placed.id + placed.allDescendants().map { it.id }
    return withStructuralSource(parentId, listOf(InsertChildSubtree(parentId, placed)), inMemory, expected)
}

/**
 * Creates a new diagram canvas node (seeded with the picked element,
 * [EditorNodeFactory.newDiagram]) and persists it exactly like [createObject]: a structural
 * insert whose section carries the `diagram:` typed block (extension emit hook); any veto in
 * [withStructuralSource] keeps the in-memory create with every source byte-identical.
 */
private fun DesignEditorState.createDiagramObject(
    intent: DesignEditorIntent.CreateDiagramObject,
): DesignEditorState {
    val document = document ?: return this
    val node = EditorNodeFactory.newDiagram(
        document = document,
        payload = intent.payload,
        x = intent.x,
        y = intent.y,
        width = intent.width,
        height = intent.height,
        elementWidth = intent.elementWidth,
        elementHeight = intent.elementHeight,
        elementLabel = intent.elementLabel,
    )
    val parentValid = intent.parentId in document.pages.map { it.id } || document.nodeById(intent.parentId) != null
    val parentId = if (parentValid) intent.parentId else document.pageById(selectedPageId)?.children?.firstOrNull()?.id
        ?: document.pageById(selectedPageId)?.id ?: return this
    val placed = when (document.nodeById(parentId)?.layout?.mode) {
        LayoutMode.Horizontal, LayoutMode.Vertical, LayoutMode.Grid ->
            node.copy(layoutChild = node.layoutChild.copy(absolute = false))
        else -> node
    }
    val next = document.insertNode(parentId, placed)
    if (next == document) return this
    val inMemory = pushHistory(document).copy(
        document = next,
        selectedNodeId = placed.id,
        selectedNodeIds = setOf(placed.id),
    )
    if (!placed.isStructurallyExpressible()) return inMemory
    val owner = owningSourceIndex(parentId) ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val expected = ownerIds + placed.id + placed.allDescendants().map { it.id }
    return withStructuralSource(parentId, listOf(InsertChildSubtree(parentId, placed)), inMemory, expected)
}

/**
 * Creates an image (media) node referencing a dropped/pasted resource ([EditorNodeFactory.newMedia])
 * and persists it exactly like [createObject]: a structural insert whose section carries the media
 * phrase. The resource path is a self-describing asset ref (no `assets` registry entry needed); the
 * bytes live in the platform resource store, loaded by the render provider. Any write-back veto
 * keeps the in-memory create with every source byte-identical.
 */
private fun DesignEditorState.addResourceMedia(
    intent: DesignEditorIntent.AddResourceMedia,
): DesignEditorState {
    val document = document ?: return this
    val node = EditorNodeFactory.newMedia(
        document = document,
        resPath = intent.resPath,
        name = intent.name,
        x = intent.x,
        y = intent.y,
        width = intent.width,
        height = intent.height,
    )
    val parentValid = intent.parentId in document.pages.map { it.id } || document.nodeById(intent.parentId) != null
    val parentId = if (parentValid) intent.parentId else document.pageById(selectedPageId)?.children?.firstOrNull()?.id
        ?: document.pageById(selectedPageId)?.id ?: return this
    // Draw the dropped image on top: it appends last in its sibling list, and insertNode
    // re-materializes z-order from list position (see DocumentEditing.reindexOrder), so the image
    // lands above every existing sibling — a screen's background/panels can no longer hide it.
    val placed = when (document.nodeById(parentId)?.layout?.mode) {
        LayoutMode.Horizontal, LayoutMode.Vertical, LayoutMode.Grid ->
            node.copy(layoutChild = node.layoutChild.copy(absolute = false))
        else -> node
    }
    val next = document.insertNode(parentId, placed)
    if (next == document) return this
    val inMemory = pushHistory(document).copy(
        document = next,
        selectedNodeId = placed.id,
        selectedNodeIds = setOf(placed.id),
    )
    if (!placed.isStructurallyExpressible()) return inMemory
    val owner = owningSourceIndex(parentId) ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val expected = ownerIds + placed.id + placed.allDescendants().map { it.id }
    return withStructuralSource(parentId, listOf(InsertChildSubtree(parentId, placed)), inMemory, expected)
}

private fun DesignEditorState.detachInstanceReduce(nodeId: String): DesignEditorState {
    val document = document ?: return this
    if (isNodeLocked(nodeId)) return this
    val next = detachInstance(document, nodeId) ?: return this
    if (next == document) return this
    val detached = next.nodeById(nodeId) ?: return this
    val inMemory = pushHistory(document).copy(
        document = next,
        selectedNodeId = nodeId,
        selectedNodeIds = setOf(nodeId),
        editingTextNodeId = "",
    )
    if (!detached.isStructurallyExpressible()) return inMemory
    val owner = owningSourceIndex(nodeId) ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val expected = ownerIds + detached.allDescendants().map { it.id }
    return withStructuralSource(
        ownerNodeId = nodeId,
        edits = listOf(ReplaceSection(nodeId, detached)),
        inMemory = inMemory,
        expectedPageIds = expected,
    )
}

private fun DesignEditorState.convertContainer(
    intent: DesignEditorIntent.ConvertContainer,
): DesignEditorState {
    val before = document ?: return this
    val current = before.nodeById(intent.nodeId) ?: return this
    if (current.kind !is DesignNodeKind.Frame || isNodeLocked(intent.nodeId)) return this
    if (intent.target == ContainerKind.AutoLayout && intent.targetMode == LayoutMode.None) return this
    val geometry = intent.children.associateBy { it.nodeId }
    if (current.children.any { it.kind !is DesignNodeKind.Annotation && it.id !in geometry }) return this

    val convertedChildren = when (intent.target) {
        ContainerKind.Frame -> current.children.map { child ->
            val box = geometry[child.id] ?: return@map child
            child.copy(
                position = DesignPoint(box.x, box.y),
                size = DesignSize(box.width, box.height),
                sizing = DesignSizing(SizingMode.Fixed, SizingMode.Fixed),
                constraints = io.aequicor.visualization.engine.ir.model.DesignConstraints(
                    HorizontalConstraint.Left,
                    VerticalConstraint.Top,
                ),
                layoutChild = child.layoutChild.copy(absolute = true),
            )
        }
        ContainerKind.AutoLayout -> {
            fun key(child: DesignNode): Pair<Double, Double> {
                val box = geometry[child.id]
                return when (intent.targetMode) {
                    LayoutMode.Horizontal -> (box?.x ?: 0.0) to (box?.y ?: 0.0)
                    LayoutMode.Vertical, LayoutMode.Grid, LayoutMode.None ->
                        (box?.y ?: 0.0) to (box?.x ?: 0.0)
                }
            }
            val sortedFlow = current.children
                .withIndex()
                .filterNot { it.value.kind is DesignNodeKind.Annotation }
                .sortedWith(compareBy<IndexedValue<DesignNode>>({ key(it.value).first }, { key(it.value).second }, { it.index }))
                .map { indexed ->
                    indexed.value.copy(
                        position = null,
                        constraints = io.aequicor.visualization.engine.ir.model.DesignConstraints(),
                        layoutChild = indexed.value.layoutChild.copy(absolute = false),
                    )
                }
                .iterator()
            current.children.map { child ->
                if (child.kind is DesignNodeKind.Annotation) child else sortedFlow.next()
            }
        }
    }

    val nextLayout = when (intent.target) {
        ContainerKind.Frame -> DesignAutoLayout(
            mode = LayoutMode.None,
            clipsContent = current.layout.clipsContent,
        )
        ContainerKind.AutoLayout -> DesignAutoLayout(
            mode = intent.targetMode,
            clipsContent = current.layout.clipsContent,
            columns = if (intent.targetMode == LayoutMode.Grid) {
                listOf(GridTrack.Flex(1.0.bindable()), GridTrack.Flex(1.0.bindable()))
            } else {
                emptyList()
            },
            implicitRows = if (intent.targetMode == LayoutMode.Grid) GridTrack.Hug else null,
        )
    }
    val converted = current.copy(
        containerKind = intent.target,
        size = DesignSize(intent.width, intent.height),
        sizing = DesignSizing(SizingMode.Fixed, SizingMode.Fixed),
        layout = nextLayout,
        children = convertedChildren,
    )
    val nextDocument = before.updateNode(intent.nodeId) { converted }
    val inMemory = pushHistory(before).copy(document = nextDocument)
    // Keep the in-memory conversion even when the node has no stable owning source; peer
    // structural ops (createObject/addResourceMedia/detach) fall back to `inMemory`. On write-back
    // failure `withStructuralSource` also returns the in-memory conversion plus a diagnostic (never
    // the pre-conversion document), so reduceCommitted does not early-return and persistCandidate's
    // ReemitNode rescue can still express the change (e.g. an AutoLayout group or a screen-root
    // frame that ReplaceSection cannot address).
    val expected = compiledResults.getOrNull(owningSourceIndex(intent.nodeId) ?: -1)
        ?.document?.pageTreeIds() ?: return inMemory
    return withStructuralSource(
        ownerNodeId = intent.nodeId,
        edits = listOf(ReplaceSection(intent.nodeId, converted)),
        inMemory = inMemory,
        expectedPageIds = expected,
        verify = { doc ->
            val actual = doc.nodeById(intent.nodeId)
            actual != null && semanticallyEquivalent(
                DesignDocument(pages = listOf(DesignPage(id = "conversion", children = listOf(converted)))),
                DesignDocument(pages = listOf(DesignPage(id = "conversion", children = listOf(actual)))),
            )
        },
    )
}

private fun DesignEditorState.setAutoLayoutMode(intent: DesignEditorIntent.SetLayoutMode): DesignEditorState {
    val node = document?.nodeById(intent.nodeId) ?: return this
    if (node.containerKind != ContainerKind.AutoLayout) return this
    val mode = intent.mode.toLayoutMode()
    if (mode == LayoutMode.None) return this
    return writeBackEdits(intent.nodeId, listOf(ReemitNode(intent.nodeId))) { current ->
        current.copy(
            layout = current.layout.copy(
                mode = mode,
                columns = if (mode == LayoutMode.Grid && current.layout.columns.isEmpty()) {
                    listOf(GridTrack.Flex(1.0.bindable()), GridTrack.Flex(1.0.bindable()))
                } else if (mode == LayoutMode.Grid) current.layout.columns else emptyList(),
                implicitRows = if (mode == LayoutMode.Grid) current.layout.implicitRows ?: GridTrack.Hug else null,
            ),
        )
    }
}

private fun DesignEditorState.isAutoLayout(nodeId: String): Boolean =
    document?.nodeById(nodeId)?.containerKind == ContainerKind.AutoLayout

/**
 * Adds a fresh screen [page][EditorNodeFactory.newScreen] to the working document (the authority
 * + fallback) and, when the page renders to a standalone SLM document that compiles back to
 * exactly the minted screen id and root frame id, appends that document as a **new source**
 * ([ScreenSourceWriter]) so the created screen persists — a new screen has no owning source to
 * patch, so it grows the source list rather than editing an existing entry (mirroring
 * [addPage]). A render that fails to compile, or drifts the screen/root id, keeps the in-memory
 * page only, leaving every existing source byte-identical — non-corrupting by construction.
 */
private fun DesignEditorState.createScreenWriteBack(intent: DesignEditorIntent.CreateScreen): DesignEditorState {
    // A brand-new (empty) project has no working document yet: the empty source set compiles to a
    // null document. Synthesize a blank one so the very first screen is minted exactly like a
    // screen added to a populated document — the write-back below then grows the empty source list
    // (sources/compiledResults both start empty, so the consistency guard passes) and the screen
    // persists instead of the create being silently dropped.
    val document = document ?: DesignDocument()
    val page = EditorNodeFactory.newScreen(document, intent.preset, intent.title)
    val rootId = page.children.firstOrNull()?.id.orEmpty()
    val inMemory = pushHistory(document).copy(
        document = document.addPage(page),
        selectedPageId = page.id,
        selectedNodeId = rootId,
        selectedNodeIds = if (rootId.isBlank()) emptySet() else setOf(rootId),
        editingTextNodeId = "",
    )
    // Source write-back only over a consistent source/compile list.
    if (sources.size != compiledResults.size) return inMemory
    val fileName = "${page.id}.layout.md"
    val sourceLocale = document.i18n.sourceLocale.ifBlank { "en-US" }
    val text = ScreenSourceWriter.render(page, sourceLocale)
    val options = editorSlmCompileOptions(fileName)
    val compiled = compileSlm(text, options)
    val compiledDocument = compiled.document ?: return inMemory
    // Id-preservation net: the rendered document must recompile to exactly the screen id we
    // minted (mergeMissionDocuments re-ids the page from `screen`) and the root frame's node
    // id — any drift discards the source and keeps the in-memory-only page.
    val screenMatches = compiledDocument.screen?.id == page.id
    val nodesMatch = compiledDocument.pageTreeIds() == page.allNodes().map { it.id }.toSet()
    if (!screenMatches || !nodesMatch) return inMemory
    val nextSources = sources + MissionDocumentSource(fileName, text)
    val documents = compileMissionDocuments(nextSources)
    val compiledMission = documents.document ?: return inMemory
    if (documents.hasErrors || compiledMission.nodeById(rootId) == null) return inMemory
    return inMemory.copy(
        document = compiledMission,
        diagnostics = documents.diagnostics,
        sources = documents.sources,
        compiledResults = documents.compiled,
        previousSources = (previousSources + listOf(sources)).takeLast(MaxSourceHistory),
    )
}

/**
 * Copies a complete page into its own source. Every node and the page itself receive fresh ids;
 * the canonical screen writer and the central semantic gate ensure the copy can be reloaded
 * without drifting from the in-memory page before the operation is published.
 */
private fun DesignEditorState.duplicateScreenWriteBack(intent: DesignEditorIntent.DuplicateScreen): DesignEditorState {
    val document = document ?: return this
    val original = document.pages.firstOrNull { it.id == intent.pageId } ?: return this
    val pageId = EditorNodeFactory.uniqueId(document, "screen")
    var idDocument = document
    val clonedChildren = buildList {
        original.children.forEach { child ->
            val clone = child.deepCopyWithFreshIds(idDocument).let { copied ->
                if (isEmpty()) copied.copy(name = intent.title) else copied
            }
            add(clone)
            idDocument = document.copy(
                pages = document.pages + DesignPage(id = pageId, name = intent.title, children = toList()),
            )
        }
    }
    val page = DesignPage(id = pageId, name = intent.title, children = clonedChildren)
    val rootId = page.children.firstOrNull()?.id.orEmpty()
    val desiredDocument = document.addPage(page)
    val inMemory = pushHistory(document).copy(
        document = desiredDocument,
        selectedPageId = page.id,
        selectedNodeId = rootId,
        selectedNodeIds = if (rootId.isBlank()) emptySet() else setOf(rootId),
        editingTextNodeId = "",
    )
    fun rejected(reason: String) = inMemory.copy(
        diagnostics = inMemory.diagnostics + DesignDiagnostic(
            severity = DesignSeverity.Error,
            message = "Screen duplication does not support SLM write-back: $reason",
        ),
    )
    if (sources.size != compiledResults.size) return rejected("source/compile state is unavailable")

    val sourceLocale = document.i18n.sourceLocale.ifBlank { "en-US" }
    val fileName = "${page.id}.layout.md"
    val text = ScreenSourceWriter.render(page, sourceLocale)
    val compiled = compileSlm(text, editorSlmCompileOptions(fileName))
    val compiledDocument = compiled.document ?: return rejected("the copied screen source does not compile")
    val screenMatches = compiledDocument.screen?.id == page.id
    val nodesMatch = compiledDocument.pageTreeIds() == page.allNodes().map { it.id }.toSet()
    if (!screenMatches || !nodesMatch) return rejected("the copied screen source changed its minted ids")

    val documents = compileMissionDocuments(sources + MissionDocumentSource(fileName, text))
    val compiledMission = documents.document ?: return rejected("the project does not compile with the copied screen")
    if (documents.hasErrors) return rejected("the project has errors after adding the copied screen")
    // Compiling a new screen also extracts its title into the merged i18n resources. Compare the
    // intended pages against that compiled metadata so the fidelity check targets the copied tree
    // rather than rejecting the compiler-owned resource entry.
    val expectedMission = compiledMission.copy(pages = desiredDocument.pages)
    if (!semanticallyEquivalent(expectedMission, compiledMission)) {
        return rejected(semanticMismatchSummary(expectedMission, compiledMission))
    }
    return inMemory.copy(
        document = compiledMission,
        diagnostics = documents.diagnostics,
        sources = documents.sources,
        compiledResults = documents.compiled,
        previousSources = (previousSources + listOf(sources)).takeLast(MaxSourceHistory),
    )
}

/** Removes the screen source and its review sidecar, then selects the nearest remaining page. */
private fun DesignEditorState.deleteScreenWriteBack(pageId: String): DesignEditorState {
    val document = document ?: return this
    val pageIndex = document.pages.indexOfFirst { it.id == pageId }
    if (pageIndex < 0 || sources.size != compiledResults.size) return this
    val screenFileName = screenFileNamesByPageId()[pageId] ?: return this
    val sidecarFileName = annotationSidecarFileName(screenFileName)
    val nextSources = sources.filterNot { source ->
        source.fileName == screenFileName || source.fileName == sidecarFileName
    }
    if (nextSources.size == sources.size) return this

    val documents = compileMissionDocuments(nextSources)
    if (documents.diagnostics.any { it.severity == DesignSeverity.Error }) return this
    val nextDocument = documents.document ?: DesignDocument()
    val preferredPageId = selectedPageId.takeIf { it != pageId }
        ?: document.pages.getOrNull(pageIndex + 1)?.id
        ?: document.pages.getOrNull(pageIndex - 1)?.id
    val selectedPage = nextDocument.pages.firstOrNull { it.id == preferredPageId }
        ?: nextDocument.pages.firstOrNull()
    val keptSelection = selectedNodeIds.filter { id ->
        nextDocument.nodeById(id) != null && nextDocument.pageOfNode(id)?.id == selectedPage?.id
    }.toSet()
    val nextSelectedNodeId = selectedNodeId.takeIf { it in keptSelection }
        ?: keptSelection.firstOrNull()
        ?: selectedPage?.children?.firstOrNull()?.id.orEmpty()
    val nextSelection = keptSelection.ifEmpty {
        if (nextSelectedNodeId.isBlank()) emptySet() else setOf(nextSelectedNodeId)
    }
    return pushHistory(document).copy(
        document = nextDocument,
        diagnostics = documents.diagnostics,
        sources = documents.sources,
        compiledResults = documents.compiled,
        selectedPageId = selectedPage?.id.orEmpty(),
        selectedNodeId = nextSelectedNodeId,
        selectedNodeIds = nextSelection,
        editingTextNodeId = "",
        previousSources = (previousSources + listOf(sources)).takeLast(MaxSourceHistory),
    )
}

/**
 * Flips the selected nodes by mirroring their parent-relative positions around the
 * selection's common bounding-box center. Note: the IR carries no scale/flip
 * transform, so a single primitive's glyph/geometry is not mirrored — only the
 * arrangement of a multi-selection is (documented gap).
 */
private fun DesignEditorState.flip(ids: Set<String>, horizontal: Boolean): DesignEditorState {
    val document = document ?: return this
    val nodes = ids.mapNotNull { document.nodeById(it) }.filter { it.position != null && !it.locked }
    if (nodes.size < 2) return this
    val lefts = nodes.map { it.position!!.x.orZero }
    val rights = nodes.map { it.position!!.x.orZero + (it.size.width ?: 0.0) }
    val tops = nodes.map { it.position!!.y.orZero }
    val bottoms = nodes.map { it.position!!.y.orZero + (it.size.height ?: 0.0) }
    val minX = lefts.min(); val maxX = rights.max()
    val minY = tops.min(); val maxY = bottoms.max()
    val next = nodes.fold(document) { doc, node ->
        doc.updateNode(node.id) { n ->
            val p = n.position ?: DesignPoint()
            val w = n.size.width ?: 0.0
            val h = n.size.height ?: 0.0
            val np = if (horizontal) DesignPoint(minX + maxX - p.x.orZero - w, p.y.orZero) else DesignPoint(p.x.orZero, minY + maxY - p.y.orZero - h)
            n.copy(position = np)
        }
    }
    if (next == document) return this
    return pushHistory(document).copy(document = next)
}

// --- History -----------------------------------------------------------------

private fun DesignEditorState.undo(): DesignEditorState {
    val document = document ?: return this
    val previous = undoStack.lastOrNull() ?: return this
    return copy(
        document = previous,
        undoStack = undoStack.dropLast(1),
        redoStack = (redoStack + document).takeLast(MaxDocumentHistory),
    ).pruneSelection()
}

private fun DesignEditorState.redo(): DesignEditorState {
    val document = document ?: return this
    val next = redoStack.lastOrNull() ?: return this
    return copy(
        document = next,
        redoStack = redoStack.dropLast(1),
        undoStack = (undoStack + document).takeLast(MaxDocumentHistory),
    ).pruneSelection()
}

/** Drops selection ids no longer present after an undo/redo swap. */
private fun DesignEditorState.pruneSelection(): DesignEditorState {
    val doc = document ?: return this
    val kept = selectedNodeIds.filter { doc.nodeById(it) != null }.toSet()
    return copy(
        selectedNodeIds = kept,
        selectedNodeId = if (selectedNodeId in kept) selectedNodeId else kept.firstOrNull().orEmpty(),
    )
}

// --- Direct SLM source editing ---------------------------------------------

private fun DesignEditorState.editSource(intent: DesignEditorIntent.EditSource): DesignEditorState {
    val index = intent.sourceIndex
    if (index !in sources.indices) return this
    val source = sources[index]
    if (source.content == intent.content) return this
    // Annotation sidecars are not SLM: re-parse the review layer instead of compiling.
    if (isAnnotationSidecarFileName(source.fileName)) return editAnnotationSidecarSource(index, intent.content)

    val nextSources = sources.toMutableList().apply {
        this[index] = source.copy(content = intent.content)
    }.toList()
    val recompiled = compileSlm(intent.content, editorSlmCompileOptions(source.fileName))

    if (!recompiled.isSuccess || compiledResults.size != sources.size) {
        val diagnostics = sourceEditDiagnostics(index, recompiled.diagnostics)
        return copy(sources = nextSources, diagnostics = diagnostics)
    }

    val normalizedSources = normalizeAnnotationSidecarSources(nextSources)
    if (normalizedSources != nextSources) {
        val documents = compileMissionDocuments(normalizedSources)
        return copy(
            document = documents.document,
            diagnostics = documents.diagnostics,
            sources = documents.sources,
            compiledResults = documents.compiled,
            annotationLayers = annotationLayersFrom(documents.sources),
            redoStack = emptyList(),
        ).reselectAfterSourceEdit(index)
    }

    val nextCompiled = compiledResults.toMutableList().apply {
        this[index] = recompiled
    }.toList()
    val merged = mergeMissionDocuments(nextSources, nextCompiled)
    val next = copy(
        document = merged.document,
        diagnostics = merged.diagnostics,
        sources = merged.sources,
        compiledResults = merged.compiled,
        annotationLayers = annotationLayersFrom(nextSources),
        redoStack = emptyList(),
    )
    return next.reselectAfterSourceEdit(index)
}

private fun DesignEditorState.sourceEditDiagnostics(
    editedIndex: Int,
    editedDiagnostics: List<DesignDiagnostic>,
): List<DesignDiagnostic> =
    compiledResults.flatMapIndexed { index, result ->
        if (index == editedIndex) editedDiagnostics else result.diagnostics
    }.ifEmpty { editedDiagnostics }

private fun DesignEditorState.reselectAfterSourceEdit(editedIndex: Int): DesignEditorState {
    val doc = document ?: return copy(selectedPageId = "", selectedNodeId = "", selectedNodeIds = emptySet(), editingTextNodeId = "")
    val previousPage = doc.pages.firstOrNull { it.id == selectedPageId }
    val editedPageId = compiledResults.getOrNull(editedIndex)?.document?.let { editedDocument ->
        editedDocument.pages.firstOrNull()?.let { page -> editedDocument.screen?.id?.ifBlank { page.id } ?: page.id }
    }
    val page = previousPage
        ?: doc.pages.firstOrNull { it.id == editedPageId }
        ?: doc.pages.firstOrNull()
        ?: return copy(selectedPageId = "", selectedNodeId = "", selectedNodeIds = emptySet(), editingTextNodeId = "")

    val keptSelection = selectedNodeIds
        .filter { id -> doc.nodeById(id) != null && doc.pageOfNode(id)?.id == page.id }
        .toSet()
    val fallbackNodeId = page.children.firstOrNull()?.id.orEmpty()
    val primary = when {
        selectedNodeId in keptSelection -> selectedNodeId
        keptSelection.isNotEmpty() -> keptSelection.first()
        else -> fallbackNodeId
    }
    val nextSelection = if (primary.isBlank()) emptySet() else keptSelection.ifEmpty { setOf(primary) }

    return copy(
        selectedPageId = page.id,
        selectedNodeId = primary,
        selectedNodeIds = nextSelection,
        editingTextNodeId = if (editingTextNodeId in nextSelection) editingTextNodeId else "",
    )
}

// --- SLM source write-back --------------------------------------------------

/**
 * Applies [edits] to the SLM source that owns [nodeId] (surgical patch + recompile,
 * keeping the fingerprint chain valid for the next write-back). Once the patch passes the
 * fidelity gate, every project source is recompiled and that result becomes the working document.
 * This matters for canonical CNL normalization (for example physical padding -> logical padding)
 * and compiler-derived metadata: the editor must not retain a parallel, subtly different model.
 *
 * The unchecked reducer may still produce an in-memory candidate when a surgical edit cannot be
 * expressed; the central [reduceDesignEditor] contract either persists it through canonical
 * re-emission or rejects it explicitly before it can escape. When [respectLock] is true a locked
 * node is left untouched; visibility, lock and rename pass false so a locked layer stays editable.
 */
private fun DesignEditorState.writeBackEdits(
    nodeId: String,
    edits: List<SlmEdit>,
    respectLock: Boolean = true,
    patchNode: (DesignNode) -> DesignNode,
): DesignEditorState {
    if (nodeId.isBlank() || edits.isEmpty()) return this
    if (respectLock && isNodeLocked(nodeId)) return this
    val document = document
    val inMemory: () -> DesignEditorState =
        { if (respectLock) editUnlockedNode(nodeId, patchNode) else editNode(nodeId, patchNode) }
    if (document == null || sources.isEmpty() || sources.size != compiledResults.size) {
        return inMemory()
    }
    var preferredFailure: List<DesignDiagnostic> = emptyList()
    // The fully patched node feeds CnlWriter's tier-3 re-emit: an edit a CNL sentence cannot
    // express surgically regenerates the whole sentence rather than falling back to YAML.
    val patchedNode = document.nodeById(nodeId)?.let(patchNode)
    val intended = document.updateNode(nodeId, patchNode)
    candidateSourceIndices(nodeId).forEachIndexed { attempt, index ->
        val source = sources[index]
        val options = editorSlmCompileOptions(source.fileName)
        val result = applySlmEdits(source.content, edits, compiledResults[index], options, patchedNode)
        val newSource = result.newSource
        if (newSource == null) {
            if (attempt == 0) preferredFailure = result.diagnostics
            return@forEachIndexed
        }
        val recompiled = compileSlm(newSource, options)
        if (!recompiled.isSuccess) {
            if (attempt == 0) preferredFailure = recompiled.diagnostics
            return@forEachIndexed
        }
        // Fidelity veto: the patched source must recompile to the SAME node the edit intends —
        // same page-tree id set and same authored fingerprint at [nodeId]. A tier-3 whole-sentence
        // re-emit that recompiles cleanly but drops an inexpressible phrase (interaction / effect /
        // stroke / role) or strips a line prefix and reparents the node would otherwise silently
        // corrupt the source; here the local attempt is rejected (the central contract then rejects
        // anti-corruption contract as [withStructuralSource]). Compare SINGLE-source to single-source:
        // the in-memory [document] is the merged multi-file tree, so its id set / node would never
        // match a one-source recompile.
        val sourceDoc = compiledResults[index].document
        val recompiledDoc = recompiled.document
        val intendedNode = sourceDoc?.nodeById(nodeId)?.let(patchNode)
        val faithful = recompiledDoc != null && sourceDoc != null &&
            recompiledDoc.pageTreeIds() == sourceDoc.pageTreeIds() &&
            recompiledDoc.nodeById(nodeId)?.identityFingerprint() == intendedNode?.identityFingerprint()
        if (!faithful) {
            if (attempt == 0) preferredFailure = result.diagnostics
            return@forEachIndexed
        }
        val newSources = sources.toMutableList().apply { this[index] = source.copy(content = newSource) }.toList()
        val documents = compileMissionDocuments(newSources)
        val compiledDocument = documents.document
        if (documents.hasErrors || compiledDocument == null) {
            if (attempt == 0) preferredFailure = documents.diagnostics
            return@forEachIndexed
        }
        return copy(
            document = compiledDocument,
            diagnostics = documents.diagnostics,
            sources = documents.sources,
            compiledResults = documents.compiled,
            previousSources = (previousSources + listOf(sources)).takeLast(MaxSourceHistory),
            // Fork in-memory history like every other edit: checkpoint the pre-edit
            // document for Undo and clear redo, so a later Redo can't resurrect a
            // stale document that disagrees with the freshly patched sources.
            undoStack = if (interacting) undoStack else (undoStack + document).takeLast(MaxDocumentHistory),
            redoStack = if (interacting) redoStack else emptyList(),
        )
    }
    // No source accepted the edit: return a candidate plus diagnostics. The public reducer never
    // publishes this candidate; it restores the pre-edit document and reports an explicit error.
    val fallback = inMemory()
    return if (preferredFailure.isEmpty()) fallback else fallback.copy(diagnostics = fallback.diagnostics + preferredFailure)
}

/**
 * Routes an interactions edit through SLM write-back. [transform] both derives the whole-set
 * `SetInteractions` payload and mirrors onto the working document; an inexpressible interaction
 * (CubicBezier easing, unknown action, …) or an unaddressable node is rejected by the central
 * semantic gate. An empty list cleanly removes the blocks.
 */
private fun DesignEditorState.interactionsWriteBack(
    nodeId: String,
    transform: (DesignNode) -> DesignNode,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    if (isNodeLocked(nodeId)) return this
    return writeBackEdits(nodeId, listOf(SetInteractions(nodeId, transform(node).interactions)), patchNode = transform)
}

/** Routes a motion edit through write-back; a null motion cleanly removes the `motion:` block. */
private fun DesignEditorState.motionWriteBack(
    nodeId: String,
    transform: (DesignNode) -> DesignNode,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    if (isNodeLocked(nodeId)) return this
    return writeBackEdits(nodeId, listOf(SetMotion(nodeId, transform(node).motion)), patchNode = transform)
}

/** First screen a Navigate authored on [nodeId] should default to: the first OTHER page id. */
private fun DesignEditorState.defaultNavTarget(nodeId: String): String {
    val doc = document ?: return ""
    val currentPageId = doc.pageOfNode(nodeId)?.id
    return doc.pages.firstOrNull { it.id != currentPageId }?.id ?: currentPageId.orEmpty()
}

/**
 * Routes a fills edit through SLM write-back when the resulting list is non-empty
 * (removing every fill would leave a dangling `fills:`, so that falls back to in-memory).
 * [transform] both derives the payload and mirrors onto the working document.
 */
private fun DesignEditorState.fillsWriteBack(
    nodeId: String,
    transform: (DesignNode) -> DesignNode,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    if (isNodeLocked(nodeId)) return this
    val newFills = transform(node).fills.orEmpty()
    return if (newFills.isEmpty()) editUnlockedNode(nodeId, transform)
    else writeBackEdits(nodeId, listOf(SetFills(nodeId, newFills)), patchNode = transform)
}

/**
 * Routes a strokes edit through write-back. Stroke removal (null / no paints) and
 * per-side weights (which the SLM strokes reader cannot express) fall back to in-memory.
 */
private fun DesignEditorState.strokesWriteBack(
    nodeId: String,
    transform: (DesignNode) -> DesignNode,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    if (isNodeLocked(nodeId)) return this
    val newStrokes = transform(node).strokes
    return if (newStrokes == null || newStrokes.paints.isEmpty() || newStrokes.weightPerSide != null) {
        editUnlockedNode(nodeId, transform)
    } else {
        writeBackEdits(nodeId, listOf(SetStrokes(nodeId, newStrokes)), patchNode = transform)
    }
}

/** Routes an effects edit through write-back when the resulting list is non-empty. */
private fun DesignEditorState.effectsWriteBack(
    nodeId: String,
    transform: (DesignNode) -> DesignNode,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    if (isNodeLocked(nodeId)) return this
    val newEffects = transform(node).effects
    return if (newEffects.isEmpty()) editUnlockedNode(nodeId, transform)
    else writeBackEdits(nodeId, listOf(SetEffects(nodeId, newEffects)), patchNode = transform)
}

/**
 * Routes a typography edit through SLM write-back. The merged [DesignTextStyle] is
 * serialized into the node's `text.typography` block ([SetTextStyle], creating the block
 * when absent) and mirrored onto the working document. Non-text nodes are a no-op; a node
 * with no source anchor, or a percent-vs-px `lineHeight`/`letterSpacing` merge conflict the
 * patcher can't express in place, falls back to an in-memory-only edit via [writeBackEdits].
 */
private fun DesignEditorState.typographyWriteBack(intent: DesignEditorIntent.UpdateTypography): DesignEditorState {
    val node = document?.nodeById(intent.nodeId) ?: return this
    if (node.kind !is DesignNodeKind.Text) return this
    val style = (node.applyTypography(intent.patch).kind as DesignNodeKind.Text).textStyle ?: return this
    // A cleared decoration color must delete the authored `decorationColor` key, not just omit it.
    val clearKeys = if (intent.patch.clearDecorationColor) setOf("decorationColor") else emptySet()
    return writeBackEdits(
        intent.nodeId,
        listOf(SetTextStyle(intent.nodeId, style, clearKeys = clearKeys)),
    ) { it.applyTypography(intent.patch) }
}

/**
 * Per-range typography: splits/merges the node's style ranges and writes them back as
 * `text.spans`. An empty selection routes to the whole-node [typographyWriteBack]. Span
 * write-back is gated to nodes whose rendered string equals the authored one (no ICU
 * params) so `[start, end)` offsets line up with the authored `defaultText`; otherwise
 * the central contract rejects the edit without changing document or source.
 */
private fun DesignEditorState.typographyRangeWriteBack(intent: DesignEditorIntent.UpdateTypographyRange): DesignEditorState {
    if (intent.end <= intent.start) {
        return typographyWriteBack(DesignEditorIntent.UpdateTypography(intent.nodeId, intent.patch))
    }
    return applyTextSpanEdit(intent.nodeId) { kind ->
        kind.copy(
            styleRanges = TextRangeEditing.applyRange(
                ranges = kind.styleRanges,
                length = kind.editableLength(),
                start = intent.start,
                end = intent.end,
                override = intent.patch.toRangeOverride(),
            ),
        )
    }
}

private fun DesignEditorState.textRangeFillsWriteBack(intent: DesignEditorIntent.SetTextRangeFills): DesignEditorState =
    applyTextSpanEdit(intent.nodeId) { kind ->
        kind.copy(
            styleRanges = TextRangeEditing.applyRange(
                ranges = kind.styleRanges,
                length = kind.editableLength(),
                start = intent.start,
                end = intent.end,
                override = DesignTextStyle(),
                fillsChange = TextRangeEditing.FillsChange.Set(intent.fills),
            ),
        )
    }

private fun DesignEditorState.textRangeStyleRefWriteBack(intent: DesignEditorIntent.SetTextRangeStyleRef): DesignEditorState =
    applyTextSpanEdit(intent.nodeId) { kind ->
        kind.copy(
            styleRanges = TextRangeEditing.applyStyleRef(
                ranges = kind.styleRanges,
                length = kind.editableLength(),
                start = intent.start,
                end = intent.end,
                ref = intent.ref.ifBlank { null },
            ),
        )
    }

private fun DesignEditorState.textLinkWriteBack(intent: DesignEditorIntent.SetTextLink): DesignEditorState =
    applyTextSpanEdit(intent.nodeId) { kind ->
        val cleared = kind.links.filterNot { it.start == intent.start && it.end == intent.end }
        val links = if (intent.url.isBlank() && intent.nodeTarget.isBlank()) {
            cleared
        } else {
            cleared + TextLink(intent.start, intent.end, intent.url, intent.nodeTarget)
        }
        kind.copy(links = links)
    }

/** Shared span write-back: applies [transform] to the text kind and mirrors + persists as `text.spans`. */
private fun DesignEditorState.applyTextSpanEdit(
    nodeId: String,
    transform: (DesignNodeKind.Text) -> DesignNodeKind.Text,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    val kind = node.kind as? DesignNodeKind.Text ?: return this
    if (isNodeLocked(nodeId)) return this
    val newKind = transform(kind)
    val patch: (DesignNode) -> DesignNode = { n ->
        (n.kind as? DesignNodeKind.Text)?.let { n.copy(kind = transform(it)) } ?: n
    }
    // Spans address the authored string; skip SLM write-back when ICU params could shift offsets.
    return if (kind.content?.params.isNullOrEmpty()) {
        writeBackEdits(nodeId, listOf(SetTextSpansEdit(nodeId, newKind.styleRanges, newKind.links)), patchNode = patch)
    } else {
        editUnlockedNode(nodeId, patch)
    }
}

/** Content edits heal existing span/link offsets and re-persist spans alongside the text. */
private fun DesignEditorState.setTextCharactersWriteBack(intent: DesignEditorIntent.SetTextCharacters): DesignEditorState {
    val node = document?.nodeById(intent.nodeId) ?: return this
    val kind = node.kind as? DesignNodeKind.Text ?: return this
    val oldText = kind.editableString()
    val healed = healSpansForTextChange(kind, oldText, intent.text)
    val patch: (DesignNode) -> DesignNode = { n ->
        (n.kind as? DesignNodeKind.Text)?.let {
            n.copy(kind = it.copy(characters = intent.text.bindable(), content = null, styleRanges = healed.first, links = healed.second))
        } ?: n
    }
    val edits = buildList {
        add(SetTextEdit(intent.nodeId, intent.text))
        if (kind.content?.params.isNullOrEmpty() && (healed.first != kind.styleRanges || healed.second != kind.links)) {
            add(SetTextSpansEdit(intent.nodeId, healed.first, healed.second))
        }
    }
    return writeBackEdits(intent.nodeId, edits, patchNode = patch)
}

private fun DesignEditorState.textAutoResizeWriteBack(intent: DesignEditorIntent.SetTextAutoResize): DesignEditorState =
    writeBackEdits(intent.nodeId, listOf(SetTextAutoResizeEdit(intent.nodeId, intent.mode))) patch@{ node ->
        val kind = node.kind as? DesignNodeKind.Text ?: return@patch node
        node.copy(kind = kind.copy(autoResize = intent.mode))
    }

private fun DesignEditorState.resizeNodeWriteBack(intent: DesignEditorIntent.ResizeNode): DesignEditorState {
    if (intent.width == null && intent.height == null) return this
    val rootPage = document?.pages?.firstOrNull { page ->
        page.children.firstOrNull()?.id == intent.nodeId
    }
    if (rootPage != null) return resizeScreenRootWriteBack(intent, rootPage.id)
    val patched = document?.nodeById(intent.nodeId)?.withExplicitSize(intent.width, intent.height)
    val edits = buildList {
        add(
            SetSizing(
                nodeId = intent.nodeId,
                width = intent.width?.let { SizingSpec(mode = SizingMode.Fixed, value = it) },
                height = intent.height?.let { SizingSpec(mode = SizingMode.Fixed, value = it) },
            ),
        )
        // Text owns a second resizing contract in addition to layout sizing. Persist both in one
        // transaction; otherwise an authored `autosize both` wins again after recompile and the
        // box snaps back to its content dimensions on pointer-up.
        (patched?.kind as? DesignNodeKind.Text)?.let { text ->
            add(SetTextAutoResizeEdit(intent.nodeId, text.autoResize))
        }
    }
    return writeBackEdits(intent.nodeId, edits) { node ->
        node.withExplicitSize(intent.width, intent.height)
    }
}

/**
 * Screen roots get their artboard size from `frame:` frontmatter. A legacy plain H1 root has no
 * ordinary node source anchor, so routing it through [SetSizing] makes a valid live preview snap
 * back on interaction end. Persist the screen contract directly and mirror the first screen's
 * metadata in detached interaction state so the atomic semantic gate sees the same desired model.
 */
private fun DesignEditorState.resizeScreenRootWriteBack(
    intent: DesignEditorIntent.ResizeNode,
    pageId: String,
): DesignEditorState {
    val resized = writeBackEdits(
        nodeId = intent.nodeId,
        edits = listOf(SetScreenFrame(intent.nodeId, intent.width, intent.height)),
    ) { node ->
        node.withExplicitSize(intent.width, intent.height)
    }
    val document = resized.document ?: return resized
    val screen = document.screen ?: return resized
    if (screen.id != pageId) return resized
    val current = screen.frame
    val nextFrame = FramePreset(
        preset = current?.preset.orEmpty(),
        width = intent.width ?: current?.width,
        height = intent.height ?: current?.height,
    )
    return resized.copy(document = document.copy(screen = screen.copy(frame = nextFrame)))
}

/**
 * Applies an explicit box dimension and keeps text measurement consistent with it. Horizontal
 * resize of auto-width text becomes fixed-width/auto-height so wrapping still reflows; an explicit
 * height makes the text box fully fixed because the model has no auto-width-only mode.
 */
private fun DesignNode.withExplicitSize(width: Double?, height: Double?): DesignNode {
    val currentSizing = sizing ?: DesignSizing()
    var nextSizing = currentSizing.copy(
        horizontal = if (width != null) SizingMode.Fixed else currentSizing.horizontal,
        vertical = if (height != null) SizingMode.Fixed else currentSizing.vertical,
    )
    val text = kind as? DesignNodeKind.Text
    val nextAutoResize = text?.let {
        when {
            height != null -> TextAutoResize.None
            width != null && it.autoResize == TextAutoResize.WidthAndHeight -> TextAutoResize.Height
            else -> it.autoResize
        }
    }
    if (text != null && nextAutoResize != text.autoResize) {
        nextSizing = when (nextAutoResize) {
            TextAutoResize.WidthAndHeight -> DesignSizing(SizingMode.Hug, SizingMode.Hug)
            TextAutoResize.Height -> DesignSizing(SizingMode.Fixed, SizingMode.Hug)
            TextAutoResize.None -> DesignSizing(SizingMode.Fixed, SizingMode.Fixed)
            null -> nextSizing
        }
    }
    return copy(
        size = DesignSize(width ?: size.width, height ?: size.height),
        sizing = nextSizing,
        kind = if (text != null && nextAutoResize != null) text.copy(autoResize = nextAutoResize) else kind,
    )
}

private fun DesignEditorState.positionNodeWriteBack(intent: DesignEditorIntent.PositionNode): DesignEditorState =
    writeBackEdits(intent.nodeId, listOf(SetNodePosition(intent.nodeId, intent.x, intent.y))) { node ->
        node.copy(
            position = DesignPoint(intent.x, intent.y),
            layoutChild = node.layoutChild.copy(absolute = true),
        )
    }

private fun DesignEditorState.rotationNodeWriteBack(intent: DesignEditorIntent.RotateNode): DesignEditorState =
    writeBackEdits(intent.nodeId, listOf(SetNodeRotation(intent.nodeId, intent.degrees))) { node ->
        node.copy(rotation = intent.degrees)
    }

private fun DesignEditorState.updateConstraintsWriteBack(intent: DesignEditorIntent.UpdateConstraints): DesignEditorState {
    if (intent.horizontal == null && intent.vertical == null) return this
    return writeBackEdits(
        intent.nodeId,
        listOf(SetNodeConstraints(intent.nodeId, intent.horizontal, intent.vertical)),
    ) { node ->
        node.copy(constraints = node.constraints.copy(
            horizontal = intent.horizontal ?: node.constraints.horizontal,
            vertical = intent.vertical ?: node.constraints.vertical,
        ))
    }
}

/** SLM `layout.mode` token for [mode]; matches `ReaderEnums.layoutMode`. */
private fun layoutModeToken(mode: LayoutMode): String = when (mode) {
    LayoutMode.None -> "none"
    LayoutMode.Horizontal -> "row"
    LayoutMode.Vertical -> "column"
    LayoutMode.Grid -> "grid"
}

/**
 * Padding write-back edits for [side]. Per-side logical keys (blockStart/inlineEnd/…)
 * override any authored `block`/`inline` shorthand on recompile, so [PaddingSide.All]
 * writes all four sides to keep the source and the mirrored [DesignInsets] in agreement.
 */
private fun paddingWriteBackEdits(nodeId: String, side: PaddingSide, value: Double): List<SlmEdit> {
    val scalar = YamlScalarValue.Num(value.coerceAtLeast(0.0))
    val props = when (side) {
        PaddingSide.Top -> listOf(LayoutProp.PaddingTop)
        PaddingSide.Right -> listOf(LayoutProp.PaddingRight)
        PaddingSide.Bottom -> listOf(LayoutProp.PaddingBottom)
        PaddingSide.Left -> listOf(LayoutProp.PaddingLeft)
        PaddingSide.All -> listOf(LayoutProp.PaddingTop, LayoutProp.PaddingRight, LayoutProp.PaddingBottom, LayoutProp.PaddingLeft)
    }
    return props.map { SetLayoutProperty(nodeId, it, scalar) }
}

private fun DesignEditorState.candidateSourceIndices(nodeId: String): List<Int> {
    val indices = compiledResults.indices.toList()
    val pageId = document?.pageOfNode(nodeId)?.id ?: return indices
    val owner = indices.firstOrNull { index ->
        val compiledDocument = compiledResults[index].document ?: return@firstOrNull false
        val screenId = compiledDocument.screen?.id.orEmpty()
        compiledDocument.pages.any { page -> screenId.ifBlank { page.id } == pageId }
    } ?: return indices
    return listOf(owner) + indices.filterNot { it == owner }
}

/** The single SLM source index that owns [nodeId]'s page, or null when it can't be resolved. */
internal fun DesignEditorState.owningSourceIndex(nodeId: String): Int? {
    // A page id is its own owner key: structural edits may legitimately target a page
    // as the insert parent (pasting a top-level frame), and pageOfNode only searches
    // node trees — without this, such an edit would be rejected while the equivalent
    // duplicate (keyed off the original node) sails through.
    val pageId = document?.pageOfNode(nodeId)?.id
        ?: document?.pages?.firstOrNull { it.id == nodeId }?.id
        ?: return null
    return compiledResults.indices.firstOrNull { index ->
        val compiledDocument = compiledResults[index].document ?: return@firstOrNull false
        val screenId = compiledDocument.screen?.id.orEmpty()
        compiledDocument.pages.any { page -> screenId.ifBlank { page.id } == pageId }
    }
}

// --- Structural SLM source write-back ---------------------------------------

/**
 * Prepares structural edits for several owning files entirely in memory, then recompiles and
 * validates the complete project. No partially patched source list escapes on any failure.
 */
private fun DesignEditorState.withMultiSourceStructuralEdits(
    plans: Map<Int, List<SlmEdit>>,
    inMemory: DesignEditorState,
): DesignEditorState {
    fun rejected(reason: String): DesignEditorState = inMemory.copy(
        diagnostics = inMemory.diagnostics + DesignDiagnostic(
            severity = DesignSeverity.Error,
            message = "Operation does not support SLM write-back: $reason",
        ),
    )
    if (plans.isEmpty()) return inMemory
    if (sources.size != compiledResults.size) return rejected("source/compile state is unavailable")
    var preparedSources = sources
    for ((index, edits) in plans.entries.sortedBy { it.key }) {
        if (index !in sources.indices) return rejected("owning source index $index is invalid")
        val source = sources[index]
        val result = applySlmEdits(
            source = source.content,
            edits = edits,
            compiled = compiledResults[index],
            options = editorSlmCompileOptions(source.fileName),
        )
        val content = result.newSource ?: return rejected(
            result.diagnostics.firstOrNull()?.message ?: "structural edit is not expressible in ${source.fileName}",
        )
        preparedSources = preparedSources.toMutableList().apply {
            this[index] = source.copy(content = content)
        }.toList()
    }
    val documents = compileMissionDocuments(preparedSources)
    val compiledDocument = documents.document ?: return rejected("the complete project no longer compiles")
    if (documents.hasErrors) return rejected(
        documents.diagnostics.firstOrNull { it.severity == DesignSeverity.Error }?.message
            ?: "the complete project contains errors",
    )
    val intended = inMemory.document ?: return rejected("the edit produced no document")
    if (!semanticallyEquivalent(intended, compiledDocument)) {
        return rejected(
            "the multi-file result is not semantically equivalent to the requested document: " +
                semanticMismatchSummary(intended, compiledDocument),
        )
    }
    return inMemory.copy(
        document = compiledDocument,
        diagnostics = documents.diagnostics,
        sources = documents.sources,
        compiledResults = documents.compiled,
        previousSources = (previousSources + listOf(sources)).takeLast(MaxSourceHistory),
    )
}

/**
 * Overlays a structural SLM write-back onto an already-computed [inMemory] result: applies
 * [edits] (whole-section insert/delete/move) to the single source owning [ownerNodeId],
 * recompiles it, and — only when the recompiled page's node-id set matches [expectedPageIds]
 * exactly — swaps the patched source and its compile into [inMemory]. The [inMemory] state
 * stays the document/selection/undo authority; the wrapper only touches [sources] /
 * [compiledResults] (leaving every other source byte-identical) and captures the pre-edit
 * source undo entry. The accepted state document is rebuilt from the complete source set, so
 * structural edits cannot leave the UI model one revision ahead of SLM.
 *
 * The id-set comparison is the corruption net (blueprint's id-preservation strategy): a failed
 * patch, a failed recompile, or ANY id drift — a synthetic id renumbering, a collision suffix,
 * an unexpected loss — discards the patched source and returns [inMemory] unchanged, so a
 * structural edit can never corrupt the authored SLM. The caller supplies [expectedPageIds] as
 * the owning source's pre-edit id set adjusted for the edit (minus a deleted subtree, plus the
 * minted ids of an insert, unchanged for a same-parent move).
 *
 * [verify] is an extra structural assertion run on the recompiled owning document after the id-set
 * veto passes (it defaults to always-true). Reparent uses it to assert parent-of(moved)==newParent,
 * which id-set equality alone cannot see: a wrong-parent placement keeps the same id set but fails
 * [verify], discarding the patch.
 */
private fun DesignEditorState.withStructuralSource(
    ownerNodeId: String,
    edits: List<SlmEdit>,
    inMemory: DesignEditorState,
    expectedPageIds: Set<String>,
    verify: (DesignDocument) -> Boolean = { true },
): DesignEditorState {
    fun rejected(reason: String): DesignEditorState = inMemory.copy(
        diagnostics = inMemory.diagnostics + DesignDiagnostic(
            severity = DesignSeverity.Error,
            message = "Operation does not support SLM write-back: $reason",
        ),
    )
    if (edits.isEmpty()) return inMemory
    if (sources.isEmpty() || sources.size != compiledResults.size) return rejected("source/compile state is unavailable")
    val index = owningSourceIndex(ownerNodeId) ?: return rejected("node '$ownerNodeId' has no stable owning source")
    val source = sources[index]
    val options = editorSlmCompileOptions(source.fileName)
    val result = applySlmEdits(
        source = source.content,
        edits = edits,
        compiled = compiledResults[index],
        options = options,
        patchedNode = inMemory.document?.nodeById(ownerNodeId),
    )
    val newSource = result.newSource ?: return rejected(
        result.diagnostics.firstOrNull()?.message ?: "structural edit is not expressible",
    )
    val recompiled = compileSlm(newSource, options)
    val recompiledDocument = recompiled.document ?: return rejected(
        recompiled.diagnostics.firstOrNull()?.message ?: "patched source does not compile",
    )
    // Id-preservation veto: the patched source must recompile to EXACTLY the ids we expect.
    val actualPageIds = recompiledDocument.pageTreeIds()
    if (actualPageIds != expectedPageIds) return rejected(
        "patched source changed the expected node id set " +
            "(missing=${(expectedPageIds - actualPageIds).sorted()}, unexpected=${(actualPageIds - expectedPageIds).sorted()})",
    )
    // Identity veto: the recompiled owning document must reproduce the in-memory working tree
    // node-for-node — same id -> intrinsic fingerprint — not merely the same id *set*. Two
    // same-slug id-less nodes trading ids on recompile (an identity SWAP: e.g. a reparent that
    // moves an id-less node next to an id-less same-name sibling, so the slug generator re-mints
    // both by document order) keep the id set intact but diverge here. That discards the patched
    // source and keeps the in-memory edit, so a structural write-back can never persist a swapped
    // (corrupted) mapping — it gracefully falls back instead.
    val intended = inMemory.document
    if (intended != null &&
        expectedPageIds.any { id ->
            intended.nodeById(id)?.identityFingerprint() != recompiledDocument.nodeById(id)?.identityFingerprint()
        }
    ) {
        return rejected("patched source changed the identity of a surviving node")
    }
    // Structural veto: extra placement assertion the id-set check can't see (reparent parent-of).
    if (!verify(recompiledDocument)) return rejected("patched source failed the structural placement check")
    val newSources = sources.toMutableList().apply { this[index] = source.copy(content = newSource) }.toList()
    val documents = compileMissionDocuments(newSources)
    val compiledMission = documents.document ?: return rejected("the complete project no longer compiles")
    if (documents.hasErrors) return rejected(
        documents.diagnostics.firstOrNull { it.severity == DesignSeverity.Error }?.message
            ?: "the complete project contains errors",
    )
    return inMemory.copy(
        document = compiledMission,
        diagnostics = documents.diagnostics,
        sources = documents.sources,
        compiledResults = documents.compiled,
        previousSources = (previousSources + listOf(sources)).takeLast(MaxSourceHistory),
    )
}

/** Every node id in the page tree (component subtrees live outside pages and are excluded). */
private fun DesignDocument.pageTreeIds(): Set<String> =
    pages.flatMap { it.allNodes() }.map { it.id }.toSet()

/**
 * Parent-, id- and position-independent fingerprint of a node's own intrinsic, authored
 * (pre-layout) properties. Compared per id across a structural write-back's expected id set (see
 * [withStructuralSource]) to catch an identity *swap* — two same-slug id-less nodes trading ids on
 * recompile — that the id-*set* veto cannot see. Deliberately excludes id / order / position /
 * parent (a relocation legitimately changes those) and every resolved/derived field, so a faithful
 * edit's recompiled node fingerprints exactly match the in-memory working tree and never false-trip.
 */
private fun DesignNode.identityFingerprint(): List<Any?> = listOf(
    name,
    type,
    role,
    size.width,
    size.height,
    kindFingerprint(kind),
    // Authored behavior must survive a rewrite: a section that recompiles without its
    // interactions/motion diverges here and the veto keeps the edit in-memory. Source maps differ
    // between the intended tree and a recompile, so compare interactions without them.
    interactions.map { it.copy(sourceMap = null) },
    motion,
    // Authored appearance the emitter is expected to round-trip. A whole-sentence re-emit (tier-3
    // write-back) or a fresh structural section that silently drops a non-CNL-expressible
    // fill/stroke/effect (a hidden paint, `weightPerSide`, a hidden effect) or a shared-style ref
    // diverges here, so the veto keeps the faithful in-memory edit instead of persisting a loss.
    fills,
    strokes,
    effects,
    cornerRadius,
    opacity,
    visible,
    locked,
    rotation,
    blendMode,
    fillStyleId,
    strokeStyleId,
    effectStyleId,
    gridStyleId,
    variableModes,
    mask,
)

/** Kind discriminator for [identityFingerprint]: enough to tell same-name/size nodes of different kinds apart. */
private fun kindFingerprint(kind: DesignNodeKind): Any? = when (kind) {
    DesignNodeKind.Frame -> "frame"
    is DesignNodeKind.Text -> listOf(
        "text",
        kind.content?.defaultText ?: kind.characters.literalOrNull(),
        kind.styleRanges,
        kind.links,
    )
    is DesignNodeKind.Shape ->
        listOf("shape", kind.shape.name, kind.pointCount, kind.innerRadius, kind.paths.map { it.windingRule to it.d })
    is DesignNodeKind.Instance -> listOf("instance", kind.componentId.literalOrNull())
    else -> kind::class.simpleName
}

/**
 * True when this node and its whole subtree are faithfully expressible as fresh SLM heading
 * sections by `NodeSectionWriter` — frame / parametric-shape / text kinds only. Instances,
 * media, tables, boolean ops, slots and vector-path shapes are excluded: the section writer
 * would drop their defining semantics (component ref, media asset, vector `d`, …) while the
 * id-set veto — which only compares ids — cannot see the resulting wrong-kind node. Such a
 * subtree therefore stays in-memory rather than risk writing a section that recompiles wrong.
 */
private fun DesignNode.isStructurallyExpressible(): Boolean {
    val kindOk = when (val nodeKind = kind) {
        DesignNodeKind.Frame -> true
        is DesignNodeKind.Text -> true
        is DesignNodeKind.Shape ->
            // A parametric primitive, or a Vector shape whose geometry is inline `paths` — both of
            // which `NodeSectionWriter.vectorPayload` re-emits faithfully (this is what Flatten and
            // Outline Stroke produce). Asset refs and structural networks stay in-memory-only.
            (nodeKind.paths.isEmpty() && nodeKind.iconRef.isEmpty() && nodeKind.pathRef.isEmpty()) ||
                (nodeKind.shape == ShapeType.Vector && nodeKind.iconRef.isEmpty() && nodeKind.pathRef.isEmpty() && nodeKind.network == null)
        // A diagram node's section carries its whole graph as a `diagram:` typed block (the
        // registry emit hook), which the extension round-trips at IR parity. An EMPTY graph
        // however writes a bare `diagram:` the parser drops (the node would recompile as a
        // plain section and trip the fingerprint veto) — keep that case in-memory.
        is DesignNodeKind.Diagram -> nodeKind.graph.nodes.isNotEmpty()
        // A media node whose asset is a self-describing resource ref (`res/…`) round-trips through
        // CNL (`Image media ( asset res/… )`) with no `assets` registry entry needed — the resolver
        // surfaces the ref as its own url. Registry-ref media (`media/hero`) still stays in-memory,
        // since SLM has no assets registry to recompile the url from.
        is DesignNodeKind.Media ->
            nodeKind.media.assetId.literalOrNull()?.let { isSelfDescribingAssetRef(it) } == true
        // The CNL emitter preserves the component reference and instance overrides. The global
        // semantic recompile gate remains the final authority for any future instance feature the
        // emitter does not yet understand.
        is DesignNodeKind.Instance -> nodeKind.componentId.literalOrNull() != null
        else -> false
    }
    // A node carrying an interaction the SLM writer can't round-trip (CubicBezier easing, unknown
    // action, …) would persist a behavior-stripped section — keep the whole subtree in-memory.
    val behaviorOk = interactions.all { isInteractionExpressibleInSlm(it) }
    return kindOk && behaviorOk && children.all { it.isStructurallyExpressible() }
}

/**
 * Longest descendant chain below this node: 0 for a leaf, 1 for a node with only leaf children, etc.
 * Combined with the new parent's heading level it bounds the deepest heading a reparent would emit.
 */
private fun DesignNode.subtreeHeight(): Int =
    if (children.isEmpty()) 0 else 1 + children.maxOf { it.subtreeHeight() }

/** Ids of every ancestor of [nodeId], nearest first; empty for a top-level node. */
private fun DesignDocument.ancestorIdsOf(nodeId: String): Set<String> {
    val result = mutableSetOf<String>()
    var current = parentNodeOf(nodeId)
    while (current != null) {
        result += current.id
        current = parentNodeOf(current.id)
    }
    return result
}

// --- Node property helpers ---------------------------------------------------

/** True when [nodeId] is positioned by coordinates (root frame, absolute child, or child of a free parent). */
internal fun io.aequicor.visualization.engine.ir.model.DesignDocument.isCoordinatePositioned(nodeId: String): Boolean {
    if (topLevelOwnerPage(nodeId) != null) return true
    val node = nodeById(nodeId) ?: return false
    if (node.layoutChild.absolute) return true
    val parent = parentNodeOf(nodeId) ?: return true
    return parent.layout.mode == LayoutMode.None
}

private fun DesignInsets.withSide(side: PaddingSide, value: Double): DesignInsets {
    val v = value.coerceAtLeast(0.0).bindable()
    return when (side) {
        PaddingSide.Top -> copy(top = v)
        PaddingSide.Right -> copy(right = v)
        PaddingSide.Bottom -> copy(bottom = v)
        PaddingSide.Left -> copy(left = v)
        PaddingSide.All -> DesignInsets(v, v, v, v)
    }
}

private val DefaultFillColor: DesignColor = DesignColor.fromHex("#B9C4D2") ?: DesignColor(0xFFB9C4D2)
private val DefaultStrokeColor: DesignColor = DesignColor.fromHex("#1E88FF") ?: DesignColor(0xFF1E88FF)
private val DefaultShadowColor: DesignColor = DesignColor(0x40000000)

private fun DesignNode.applyFillOp(op: FillOp): DesignNode =
    copy(
        // The parser represents an absent fill phrase as null. Keep the editor model in the same
        // canonical form when the last fill is removed; otherwise the write-back fidelity gate
        // compares [] with null, rejects the round-trip, and the UI appears to undo the click.
        fills = applyFillOp(fills.orEmpty(), op).takeIf { it.isNotEmpty() },
        fillStyleId = "",
    )

/** Pure paint-list transformation shared by node fills, text ranges and vector-network regions. */
internal fun applyFillOp(current: List<DesignPaint>, op: FillOp): List<DesignPaint> {
    val fills = current.toMutableList()
    when (op) {
        FillOp.Add -> fills.add(DesignPaint.Solid(DefaultFillColor.bindable()))
        is FillOp.RemoveAt -> if (op.index in fills.indices) fills.removeAt(op.index)
        is FillOp.ToggleAt -> if (op.index in fills.indices) {
            fills[op.index] = fills[op.index].withVisible(!(fills[op.index].visible.literalOrNull() ?: true))
        }
        is FillOp.Move -> if (op.from in fills.indices && op.to in fills.indices) {
            val p = fills.removeAt(op.from); fills.add(op.to.coerceIn(0, fills.size), p)
        }
        is FillOp.SetColor -> if (op.index in fills.indices) {
            val prev = fills[op.index]
            fills[op.index] = DesignPaint.Solid(op.color.bindable(), prev.visible, prev.opacity, prev.blendMode)
        }
        is FillOp.SetOpacity -> if (op.index in fills.indices) {
            fills[op.index] = fills[op.index].withOpacity(op.opacity.coerceIn(0.0, 1.0))
        }
        is FillOp.SetType -> if (op.index in fills.indices) {
            fills[op.index] = convertFill(fills[op.index], op.type)
        }
        is FillOp.AddGradientStop -> if (op.index in fills.indices) {
            (fills[op.index] as? DesignPaint.Gradient)?.let { g ->
                val mid = midStop(g.stops)
                fills[op.index] = g.copy(stops = (g.stops + mid).sortedBy { it.position })
            }
        }
        is FillOp.RemoveGradientStop -> if (op.index in fills.indices) {
            (fills[op.index] as? DesignPaint.Gradient)?.let { g ->
                if (g.stops.size > 2 && op.stopIndex in g.stops.indices) {
                    fills[op.index] = g.copy(stops = g.stops.filterIndexed { i, _ -> i != op.stopIndex })
                }
            }
        }
        is FillOp.SetGradientStopColor -> if (op.index in fills.indices) {
            (fills[op.index] as? DesignPaint.Gradient)?.let { g ->
                if (op.stopIndex in g.stops.indices) {
                    fills[op.index] = g.copy(stops = g.stops.mapIndexed { i, s ->
                        if (i == op.stopIndex) s.copy(color = op.color.bindable()) else s
                    })
                }
            }
        }
        is FillOp.SetGradientStopPosition -> if (op.index in fills.indices) {
            (fills[op.index] as? DesignPaint.Gradient)?.let { g ->
                if (op.stopIndex in g.stops.indices) {
                    fills[op.index] = g.copy(stops = g.stops.mapIndexed { i, s ->
                        if (i == op.stopIndex) s.copy(position = op.position.coerceIn(0.0, 1.0)) else s
                    }.sortedBy { it.position })
                }
            }
        }
        is FillOp.ReverseGradient -> if (op.index in fills.indices) {
            (fills[op.index] as? DesignPaint.Gradient)?.let { g ->
                fills[op.index] = g.copy(stops = g.stops.map { it.copy(position = 1.0 - it.position) }.sortedBy { it.position })
            }
        }
        is FillOp.SetGradientAngle -> if (op.index in fills.indices) {
            (fills[op.index] as? DesignPaint.Gradient)?.let { g ->
                val (from, to) = angleToLine(op.angleDegrees)
                fills[op.index] = g.copy(from = from, to = to)
            }
        }
    }
    return fills.toList()
}

private fun convertFill(paint: DesignPaint, type: FillKind): DesignPaint {
    val seedColor = (paint as? DesignPaint.Solid)?.color
        ?: (paint as? DesignPaint.Gradient)?.stops?.firstOrNull()?.color
        ?: DefaultFillColor.bindable()
    return when (type) {
        FillKind.Solid -> DesignPaint.Solid(seedColor, paint.visible, paint.opacity, paint.blendMode)
        FillKind.LinearGradient, FillKind.RadialGradient -> {
            val kind = if (type == FillKind.LinearGradient) GradientKind.Linear else GradientKind.Radial
            val (from, to) = angleToLine(90.0)
            DesignPaint.Gradient(
                gradientType = kind,
                from = from,
                to = to,
                stops = listOf(
                    GradientStop(0.0, seedColor),
                    GradientStop(1.0, DesignColor.Transparent.bindable()),
                ),
                visible = paint.visible,
                opacity = paint.opacity,
                blendMode = paint.blendMode,
            )
        }
        FillKind.Image -> DesignPaint.Image(assetId = "", visible = paint.visible, opacity = paint.opacity, blendMode = paint.blendMode)
    }
}

private fun midStop(stops: List<GradientStop>): GradientStop {
    val sorted = stops.sortedBy { it.position }
    val a = sorted.firstOrNull()?.position ?: 0.0
    val b = sorted.lastOrNull()?.position ?: 1.0
    val color = sorted.firstOrNull()?.color ?: DefaultFillColor.bindable()
    return GradientStop((a + b) / 2.0, color)
}

private fun angleToLine(angleDegrees: Double): Pair<DesignPoint, DesignPoint> {
    val rad = angleDegrees * kotlin.math.PI / 180.0
    val dx = cos(rad) * 0.5
    val dy = sin(rad) * 0.5
    return DesignPoint(0.5 - dx, 0.5 - dy) to DesignPoint(0.5 + dx, 0.5 + dy)
}

private fun DesignNode.applyStrokeOp(op: StrokeOp): DesignNode = when (op) {
    StrokeOp.Add -> copy(
        strokes = DesignStrokes(paints = listOf(DesignPaint.Solid(DefaultStrokeColor.bindable())), weight = 1.0.bindable()),
        strokeStyleId = "",
    )
    StrokeOp.Remove -> copy(strokes = null, strokeStyleId = "")
    else -> {
        val strokes = this.strokes ?: DesignStrokes()
        val next = when (op) {
            is StrokeOp.SetVisible -> strokes.copy(paints = strokes.paints.mapIndexed { i, p -> if (i == 0) p.withVisible(op.visible) else p })
            is StrokeOp.SetColor -> strokes.copy(paints = listOf(DesignPaint.Solid(op.color.bindable())) + strokes.paints.drop(1))
            is StrokeOp.SetOpacity -> strokes.copy(paints = strokes.paints.mapIndexed { i, p -> if (i == 0) p.withOpacity(op.opacity.coerceIn(0.0, 1.0)) else p })
            is StrokeOp.SetWeight -> strokes.copy(weight = op.weight.coerceAtLeast(0.0).bindable())
            is StrokeOp.SetAlign -> strokes.copy(align = op.align)
            is StrokeOp.SetCap -> strokes.copy(cap = op.cap)
            is StrokeOp.SetJoin -> strokes.copy(join = op.join)
            is StrokeOp.SetDashed -> strokes.copy(dashPattern = if (op.dashed) listOf(6.0, 4.0) else emptyList())
            is StrokeOp.SetPerSide -> strokes.copy(weightPerSide = strokes.weightPerSide.mergePerSide(op))
            else -> strokes
        }
        copy(strokes = next, strokeStyleId = "")
    }
}

private fun DesignInsets?.mergePerSide(op: StrokeOp.SetPerSide): DesignInsets {
    val base = this ?: DesignInsets()
    return DesignInsets(
        top = op.top?.coerceAtLeast(0.0)?.bindable() ?: base.top,
        right = op.right?.coerceAtLeast(0.0)?.bindable() ?: base.right,
        bottom = op.bottom?.coerceAtLeast(0.0)?.bindable() ?: base.bottom,
        left = op.left?.coerceAtLeast(0.0)?.bindable() ?: base.left,
    )
}

private fun DesignNode.applyEffectOp(op: EffectOp): DesignNode {
    val effects = effects.toMutableList()
    when (op) {
        is EffectOp.Add -> effects.add(defaultEffect(op.type))
        is EffectOp.RemoveAt -> if (op.index in effects.indices) effects.removeAt(op.index)
        is EffectOp.ToggleAt -> if (op.index in effects.indices) {
            effects[op.index] = effects[op.index].withVisible(!(effects[op.index].visible.literalOrNull() ?: true))
        }
        is EffectOp.SetType -> if (op.index in effects.indices) {
            effects[op.index] = defaultEffect(op.type).withVisible(effects[op.index].visible.literalOrNull() ?: true)
        }
        is EffectOp.UpdateShadow -> if (op.index in effects.indices) {
            effects[op.index] = updateShadow(effects[op.index], op)
        }
        is EffectOp.SetBlurRadius -> if (op.index in effects.indices) {
            effects[op.index] = when (val e = effects[op.index]) {
                is DesignEffect.LayerBlur -> e.copy(radius = op.radius.coerceAtLeast(0.0).bindable())
                is DesignEffect.BackgroundBlur -> e.copy(radius = op.radius.coerceAtLeast(0.0).bindable())
                else -> e
            }
        }
    }
    return copy(effects = effects.toList(), effectStyleId = "")
}

private fun defaultEffect(type: EffectType): DesignEffect = when (type) {
    EffectType.DropShadow -> DesignEffect.DropShadow(color = DefaultShadowColor.bindable(), offset = DesignPoint(0.0, 4.0), blur = 12.0.bindable(), spread = 0.0.bindable())
    EffectType.InnerShadow -> DesignEffect.InnerShadow(color = DefaultShadowColor.bindable(), offset = DesignPoint(0.0, 2.0), blur = 8.0.bindable(), spread = 0.0.bindable())
    EffectType.LayerBlur -> DesignEffect.LayerBlur(radius = 8.0.bindable())
    EffectType.BackgroundBlur -> DesignEffect.BackgroundBlur(radius = 12.0.bindable())
}

private fun updateShadow(effect: DesignEffect, op: EffectOp.UpdateShadow): DesignEffect = when (effect) {
    is DesignEffect.DropShadow -> effect.copy(
        // A null axis edit preserves the existing bindable (keeps a `$var`/`{{expr}}` ref intact).
        offset = DesignPoint(op.dx?.bindable() ?: effect.offset.x, op.dy?.bindable() ?: effect.offset.y),
        blur = op.blur?.coerceAtLeast(0.0)?.bindable() ?: effect.blur,
        spread = op.spread?.bindable() ?: effect.spread,
        color = op.color?.bindable() ?: effect.color,
    )
    is DesignEffect.InnerShadow -> effect.copy(
        offset = DesignPoint(op.dx?.bindable() ?: effect.offset.x, op.dy?.bindable() ?: effect.offset.y),
        blur = op.blur?.coerceAtLeast(0.0)?.bindable() ?: effect.blur,
        spread = op.spread?.bindable() ?: effect.spread,
        color = op.color?.bindable() ?: effect.color,
    )
    else -> effect
}

private fun DesignNode.applyTypography(patch: TypographyPatch): DesignNode {
    val kind = kind as? DesignNodeKind.Text ?: return this
    val base = kind.textStyle ?: DesignTextStyle()
    return copy(kind = kind.copy(textStyle = base.applyTypographyPatch(patch)))
}

/** Applies a [TypographyPatch] over a [DesignTextStyle] (node-level, honoring Auto/clear sentinels). */
internal fun DesignTextStyle.applyTypographyPatch(patch: TypographyPatch): DesignTextStyle = copy(
    fontFamily = patch.fontFamily ?: fontFamily,
    fontSize = patch.fontSize?.coerceAtLeast(1.0)?.bindable() ?: fontSize,
    fontWeight = patch.fontWeight?.bindable() ?: fontWeight,
    italic = patch.italic ?: italic,
    lineHeight = when {
        patch.lineHeight?.auto == true -> null
        patch.lineHeight?.px != null -> UnitValue(DesignUnit.Px, patch.lineHeight.px)
        patch.lineHeight?.percent != null -> UnitValue(DesignUnit.Percent, patch.lineHeight.percent)
        patch.lineHeightPercent != null -> UnitValue(DesignUnit.Percent, patch.lineHeightPercent)
        else -> lineHeight
    },
    letterSpacing = patch.letterSpacingUnit() ?: letterSpacing,
    paragraphSpacing = patch.paragraphSpacing ?: paragraphSpacing,
    paragraphIndent = patch.paragraphIndent ?: paragraphIndent,
    textAlignHorizontal = patch.alignHorizontal ?: textAlignHorizontal,
    textAlignVertical = patch.alignVertical ?: textAlignVertical,
    textCase = patch.textCase ?: textCase,
    textDecoration = patch.textDecoration ?: textDecoration,
    decorationStyle = patch.decorationStyle ?: decorationStyle,
    decorationColor = if (patch.clearDecorationColor) null else patch.decorationColor ?: decorationColor,
    decorationThickness = patch.decorationThickness ?: decorationThickness,
    decorationSkipInk = patch.decorationSkipInk ?: decorationSkipInk,
    textPosition = patch.textPosition ?: textPosition,
    leadingTrim = patch.leadingTrim ?: leadingTrim,
    hangingPunctuation = patch.hangingPunctuation ?: hangingPunctuation,
    hangingList = patch.hangingList ?: hangingList,
    fontFeatures = fontFeatures + patch.fontFeatures,
    variableAxes = variableAxes + patch.variableAxes,
)

private fun TypographyPatch.letterSpacingUnit(): UnitValue? = when {
    letterSpacingPercent != null -> UnitValue(DesignUnit.Percent, letterSpacingPercent)
    letterSpacing != null -> UnitValue(DesignUnit.Px, letterSpacing)
    else -> null
}

/**
 * Builds a partial [DesignTextStyle] from the patch for per-range merging: only the
 * fields the patch touches are set. Range styles are pure overrides, so Auto/clear
 * sentinels (which mean "inherit") don't apply here.
 */
internal fun TypographyPatch.toRangeOverride(): DesignTextStyle = DesignTextStyle(
    fontFamily = fontFamily,
    fontWeight = fontWeight?.bindable(),
    italic = italic,
    fontSize = fontSize?.coerceAtLeast(1.0)?.bindable(),
    lineHeight = when {
        lineHeight?.px != null -> UnitValue(DesignUnit.Px, lineHeight.px)
        lineHeight?.percent != null -> UnitValue(DesignUnit.Percent, lineHeight.percent)
        lineHeightPercent != null -> UnitValue(DesignUnit.Percent, lineHeightPercent)
        else -> null
    },
    letterSpacing = letterSpacingUnit(),
    paragraphSpacing = paragraphSpacing,
    paragraphIndent = paragraphIndent,
    textAlignHorizontal = alignHorizontal,
    textAlignVertical = alignVertical,
    textCase = textCase,
    textDecoration = textDecoration,
    decorationStyle = decorationStyle,
    decorationColor = decorationColor,
    decorationThickness = decorationThickness,
    decorationSkipInk = decorationSkipInk,
    textPosition = textPosition,
    leadingTrim = leadingTrim,
    hangingPunctuation = hangingPunctuation,
    hangingList = hangingList,
    fontFeatures = fontFeatures,
    variableAxes = variableAxes,
)

/** The authored (source-locale) string of a text node: content default text, else raw characters. */
internal fun DesignNodeKind.Text.editableString(): String {
    val default = content?.defaultText
    return if (!default.isNullOrEmpty()) default else (characters as? Bindable.Value)?.value ?: ""
}

internal fun DesignNodeKind.Text.editableLength(): Int = editableString().length

private fun healSpansForTextChange(
    kind: DesignNodeKind.Text,
    oldText: String,
    newText: String,
): Pair<List<TextStyleRange>, List<TextLink>> =
    TextRangeEditing.healForTextChange(kind.styleRanges, kind.links, oldText, newText)

private fun DesignNode.moveVectorPoint(intent: DesignEditorIntent.MoveVectorPoint): DesignNode {
    val kind = kind as? DesignNodeKind.Shape ?: return this
    if (intent.pathIndex !in kind.paths.indices) return this
    val path = kind.paths[intent.pathIndex]
    val moved = translateSvgPoint(path.d, intent.pointIndex, intent.dx, intent.dy) ?: return this
    val newPaths = kind.paths.toMutableList().apply { this[intent.pathIndex] = path.copy(d = moved) }
    return copy(kind = kind.copy(paths = newPaths.toList()))
}

// --- Vector network helpers --------------------------------------------------

/** The editable structural geometry of a shape node, or null for non-shape / path-only nodes. */
private fun networkOf(node: DesignNode): VectorNetwork? = (node.kind as? DesignNodeKind.Shape)?.network

/** Replaces a shape node's structural network in memory; a no-op on non-shape nodes. */
private fun DesignNode.withNetwork(network: VectorNetwork): DesignNode {
    val shape = kind as? DesignNodeKind.Shape ?: return this
    return copy(kind = shape.copy(network = network))
}

/** Canonical SLM `shape.kind` token for [shape]; matches the SLM shape reader's spellings. */
private fun shapeToken(shape: ShapeType): String = when (shape) {
    ShapeType.Rectangle -> "rectangle"
    ShapeType.Ellipse -> "ellipse"
    ShapeType.Polygon -> "polygon"
    ShapeType.Star -> "star"
    ShapeType.Line -> "line"
    ShapeType.Arrow -> "arrow"
    ShapeType.Vector -> "vector"
}

/**
 * Applies [transform] to the node's current in-memory structural network and commits the result
 * to SLM in one surgical [SetVectorNetwork] rewrite (one undo entry), mirroring onto the working
 * document. Identity [transform] is the drag-release commit path. A non-shape / network-less node
 * is a no-op; a locked node is skipped by [writeBackEdits].
 */
private fun DesignEditorState.commitVectorNetwork(
    nodeId: String,
    transform: (VectorNetwork) -> VectorNetwork,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    val shape = node.kind as? DesignNodeKind.Shape ?: return this
    val network = shape.network ?: return this
    val newNetwork = transform(network)
    // Preserve region fills across geometry edits (they are keyed by surviving region indices).
    val regionFills = if (newNetwork.regions.isEmpty()) emptyMap() else shape.regionFills
    return writeBackEdits(nodeId, listOf(SetVectorNetwork(nodeId, newNetwork, regionFills))) {
        it.withNetwork(newNetwork).let { n ->
            val s = n.kind as? DesignNodeKind.Shape ?: return@let n
            n.copy(kind = s.copy(regionFills = regionFills))
        }
    }
}

/** Sets or clears one region's fills, committing the network with the updated per-region map. */
private fun DesignEditorState.setRegionFill(
    nodeId: String,
    regionIndex: Int,
    fills: List<DesignPaint>,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    val shape = node.kind as? DesignNodeKind.Shape ?: return this
    val network = shape.network ?: return this
    if (regionIndex !in network.regions.indices) return this
    val newFills = shape.regionFills.toMutableMap().apply {
        if (fills.isEmpty()) remove(regionIndex) else put(regionIndex, fills)
    }
    return writeBackEdits(nodeId, listOf(SetVectorNetwork(nodeId, network, newFills))) {
        val s = it.kind as? DesignNodeKind.Shape ?: return@writeBackEdits it
        it.copy(kind = s.copy(regionFills = newFills))
    }
}

/** Applies a [FillOp] to one region's current paint list and commits via [setRegionFill]. */
private fun DesignEditorState.regionFillCommand(
    nodeId: String,
    regionIndex: Int,
    op: FillOp,
): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    val shape = node.kind as? DesignNodeKind.Shape ?: return this
    val network = shape.network ?: return this
    if (regionIndex !in network.regions.indices) return this
    val updated = applyFillOp(shape.regionFills[regionIndex].orEmpty(), op)
    return setRegionFill(nodeId, regionIndex, updated)
}

/**
 * Bakes a parametric shape ([parametricToNetwork]) into an editable [VectorNetwork], switching the
 * node to `shape: vector` and seeding a box-sized viewBox, in one write-back (kind + network +
 * viewBox). A non-shape node is a no-op; a locked node is skipped by [writeBackEdits].
 */
private fun DesignEditorState.convertToEditableVector(nodeId: String): DesignEditorState {
    val node = document?.nodeById(nodeId) ?: return this
    val shape = node.kind as? DesignNodeKind.Shape ?: return this
    val net = parametricToNetwork(shape, node.size)
    val viewBox = DesignViewBox(0.0, 0.0, node.size.width ?: 100.0, node.size.height ?: 100.0)
    return writeBackEdits(
        nodeId,
        listOf(
            SetTypedBlockScalar(nodeId, TypedBlockKind.Vector, listOf("kind"), YamlScalarValue.Str("vector")),
            SetVectorNetwork(nodeId, net),
            SetViewBox(nodeId, viewBox),
        ),
    ) patch@{ target ->
        val targetShape = target.kind as? DesignNodeKind.Shape ?: return@patch target
        target.copy(kind = targetShape.copy(shape = ShapeType.Vector, network = net, viewBox = viewBox))
    }
}

/** A shape's outline geometry placed into [rect] (primitives built directly; vectors fit from view box). */
private fun shapeGeometryInRect(node: DesignNode, rect: RectD): PathGeometry? {
    val shape = node.kind as? DesignNodeKind.Shape ?: return null
    shape.network?.takeIf { it.isNotEmpty() }?.let { net ->
        return networkToGeometry(net, shape.viewBox)?.fittedInto(rect)
    }
    if (shape.paths.isNotEmpty()) {
        val fillRule = if (shape.paths.first().windingRule == "evenodd") PathFillRule.EvenOdd else PathFillRule.NonZero
        val commands = shape.paths.flatMap { parseSvgPathToGeometry(it.d).commands }
        val geom = PathGeometry(commands, fillRule)
        val vb = shape.viewBox?.let { RectD(it.x, it.y, it.x + it.width, it.y + it.height) } ?: geom.bounds()
        return geom.copy(sourceViewBox = vb).fittedInto(rect)
    }
    val weight = node.strokes?.weight?.literalOrNull() ?: 1.0
    return when (shape.shape) {
        ShapeType.Ellipse -> {
            val sweep = shape.arcSweepDeg
            val inner = shape.innerRadius ?: 0.0
            if ((sweep != null && kotlin.math.abs(sweep) < 360.0) || inner > 0.0) {
                ellipseArcGeometry(rect, shape.arcStartDeg ?: 0.0, sweep ?: 360.0, inner)
            } else {
                ellipseGeometry(rect)
            }
        }
        ShapeType.Polygon -> regularPolygonGeometry(rect, shape.pointCount ?: 3)
        ShapeType.Star -> starGeometry(rect, shape.pointCount ?: 5, shape.innerRadius ?: 0.5)
        ShapeType.Line -> lineGeometry(rect)
        ShapeType.Arrow -> arrowGeometry(rect, weight)
        ShapeType.Rectangle -> roundedRectGeometry(rect, 0.0, 0.0, 0.0, 0.0)
        ShapeType.Vector -> null
    }
}

/**
 * Flattens a node into a single vector shape. A parametric shape delegates to
 * [convertToEditableVector]; a boolean-operation node folds its children's geometry through the
 * pure polygon boolean engine ([pathBooleanFold]) into ONE clean vector path — exact for all four
 * ops including Intersect. Output is polyline geometry (curves are flattened; accepted v1 tradeoff).
 */
private fun DesignEditorState.flattenNode(nodeId: String): DesignEditorState {
    val doc = document ?: return this
    val node = doc.nodeById(nodeId) ?: return this
    if (node.locked) return this
    when (node.kind) {
        is DesignNodeKind.Shape -> return convertToEditableVector(nodeId)
        is DesignNodeKind.BooleanOperation -> Unit
        else -> return this
    }
    val op = (node.kind as DesignNodeKind.BooleanOperation).operation
    val w = node.size.width ?: return this
    val h = node.size.height ?: return this
    val childGeoms = node.children.mapNotNull { child ->
        val cx = child.position?.x?.orZero ?: 0.0
        val cy = child.position?.y?.orZero ?: 0.0
        val cw = child.size.width ?: return@mapNotNull null
        val ch = child.size.height ?: return@mapNotNull null
        shapeGeometryInRect(child, RectD(cx, cy, cx + cw, cy + ch))
    }
    if (childGeoms.isEmpty()) return this
    val combined = pathBooleanFold(childGeoms, op.toBooleanOp())
    if (combined.commands.isEmpty()) return this
    val paths = listOf(VectorPath(windingRule = "nonzero", d = combined.refitCurves().toSvgPathData()))
    val flattened = node.copy(
        type = "vector",
        kind = DesignNodeKind.Shape(shape = ShapeType.Vector, paths = paths, viewBox = DesignViewBox(0.0, 0.0, w, h)),
        children = emptyList(),
    )
    val removed = node.children.flatMap { c -> listOf(c.id) + c.allDescendants().map { it.id } }.toSet()
    return replaceNodeStructural(nodeId, flattened, removed)
}

private fun BooleanOperationKind.toBooleanOp(): PathBooleanOp = when (this) {
    BooleanOperationKind.Union -> PathBooleanOp.Union
    BooleanOperationKind.Subtract -> PathBooleanOp.Subtract
    BooleanOperationKind.Intersect -> PathBooleanOp.Intersect
    BooleanOperationKind.Exclude -> PathBooleanOp.Exclude
}

/**
 * Converts a shape's stroke into a filled vector outline ([strokeOutline]); the stroke paint
 * becomes the fill and the stroke is cleared. Requires a shape with a positive-weight stroke.
 */
private fun DesignEditorState.outlineStrokeNode(nodeId: String): DesignEditorState {
    val doc = document ?: return this
    val node = doc.nodeById(nodeId) ?: return this
    if (node.locked) return this
    node.kind as? DesignNodeKind.Shape ?: return this
    val strokes = node.strokes ?: return this
    val weight = strokes.weight.literalOrNull() ?: return this
    if (weight <= 0.0) return this
    val w = node.size.width ?: return this
    val h = node.size.height ?: return this
    val geometry = shapeGeometryInRect(node, RectD(0.0, 0.0, w, h)) ?: return this
    val align = when (strokes.align) {
        StrokeAlign.Inside -> "inside"
        StrokeAlign.Center -> "center"
        StrokeAlign.Outside -> "outside"
    }
    val outlined = strokeOutline(geometry, weight, cap = strokes.cap, join = strokes.join, align = align)
    if (outlined.commands.isEmpty()) return this
    val outlinedNode = node.copy(
        type = "vector",
        kind = DesignNodeKind.Shape(
            shape = ShapeType.Vector,
            paths = listOf(VectorPath("nonzero", outlined.refitCurves().toSvgPathData())),
            viewBox = DesignViewBox(0.0, 0.0, w, h),
        ),
        fills = strokes.paints,
        strokes = null,
    )
    return replaceNodeStructural(nodeId, outlinedNode, emptySet())
}

/**
 * Replaces [oldId] with [newNode] in the working document (authority + fallback) and mirrors it to
 * the owning SLM source by deleting the old section (+ any nested children) and inserting the fresh
 * node. Any veto in [withStructuralSource] keeps the in-memory replace with sources byte-identical.
 */
private fun DesignEditorState.replaceNodeStructural(
    oldId: String,
    newNode: DesignNode,
    removedIds: Set<String>,
): DesignEditorState {
    val document = document ?: return this
    val inMemory = editNode(oldId) { newNode }
    if (inMemory === this) return this
    if (!newNode.isStructurallyExpressible()) return inMemory
    val owner = owningSourceIndex(oldId) ?: return inMemory
    val ownerIds = compiledResults[owner].document?.pageTreeIds() ?: return inMemory
    val expected = (ownerIds - removedIds) + newNode.allDescendants().map { it.id }
    val edits = listOf(ReplaceSection(oldId, newNode))
    val expectedPaths = (newNode.kind as? DesignNodeKind.Shape)?.paths?.size
    return withStructuralSource(oldId, edits, inMemory, expected) { recompiled ->
        val k = recompiled.nodeById(oldId)?.kind as? DesignNodeKind.Shape
        k?.shape == ShapeType.Vector && (expectedPaths == null || k.paths.size == expectedPaths)
    }
}

// --- Paint / effect variance helpers ----------------------------------------

private fun DesignPaint.withVisible(v: Boolean): DesignPaint = when (this) {
    is DesignPaint.Solid -> copy(visible = v.bindable())
    is DesignPaint.Gradient -> copy(visible = v.bindable())
    is DesignPaint.Image -> copy(visible = v.bindable())
    is DesignPaint.Video -> copy(visible = v.bindable())
    is DesignPaint.Unknown -> copy(visible = v.bindable())
}

private fun DesignPaint.withOpacity(o: Double): DesignPaint = when (this) {
    is DesignPaint.Solid -> copy(opacity = o.bindable())
    is DesignPaint.Gradient -> copy(opacity = o.bindable())
    is DesignPaint.Image -> copy(opacity = o.bindable())
    is DesignPaint.Video -> copy(opacity = o.bindable())
    is DesignPaint.Unknown -> copy(opacity = o.bindable())
}

private fun DesignEffect.withVisible(v: Boolean): DesignEffect = when (this) {
    is DesignEffect.DropShadow -> copy(visible = v.bindable())
    is DesignEffect.InnerShadow -> copy(visible = v.bindable())
    is DesignEffect.LayerBlur -> copy(visible = v.bindable())
    is DesignEffect.BackgroundBlur -> copy(visible = v.bindable())
    is DesignEffect.Unknown -> copy(visible = v.bindable())
}

/** Plugins use the same transactional SLM writer and history as editor-native objects. */
private fun DesignEditorState.insertPluginComponent(intent: DesignEditorIntent.InsertPluginComponent): DesignEditorState {
    val before = document ?: return this
    val parent = before.nodeById(intent.parentId) ?: return this
    if (isNodeLocked(parent.id) || parent.kind != DesignNodeKind.Frame || before.nodeById(intent.node.id) != null) return this
    if (intent.node.kind !is DesignNodeKind.Instance) return this
    val placed = intent.node.copy(layoutChild = intent.node.layoutChild.copy(absolute = parent.layout.mode == LayoutMode.None))
    val next = before.insertNode(parent.id, placed)
    val owner = owningSourceIndex(parent.id) ?: return this
    val expected = compiledResults[owner].document?.pageTreeIds()?.plus(placed.id) ?: return this
    val inMemory = pushHistory(before).copy(document = next, selectedNodeId = placed.id, selectedNodeIds = setOf(placed.id))
    return withStructuralSource(parent.id, listOf(InsertChildSubtree(parent.id, placed)), inMemory, expected)
}

private fun DesignEditorState.updatePluginComponent(intent: DesignEditorIntent.UpdatePluginComponent): DesignEditorState {
    val before = document ?: return this
    val node = before.nodeById(intent.nodeId) ?: return this
    if (isNodeLocked(node.id) || node.kind !is DesignNodeKind.Instance || node.kind == intent.instance) return this
    val nextNode = node.copy(kind = intent.instance)
    val owner = owningSourceIndex(node.id) ?: return this
    val expected = compiledResults[owner].document?.pageTreeIds() ?: return this
    val inMemory = editNode(node.id) { nextNode }
    return withStructuralSource(node.id, listOf(ReplaceSection(node.id, nextNode)), inMemory, expected)
}

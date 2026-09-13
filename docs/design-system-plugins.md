# Build-time design-system plugins

`MissionEditorApp(plugins = listOf(plugin))` registers an optional catalogue.
The default empty list preserves the standalone editor. Contracts live in
`shared/.../editor/plugins`; neither contracts nor IR depend on a design system.

Desktop hosts can pass `initialProjectPath` to connect the requested folder before
restoring the last project. `onProjectChanged` reports the active project ID, or
null while the landing is visible. Hosts can acknowledge that their requested
project has actually been compiled and opened without automating the folder picker.
Omitting these parameters preserves the normal startup flow.

Implement `DesignSystemPlugin` with a stable library ID, component descriptors,
an isolated suspending raster renderer and an interactive Compose `Preview`.
Descriptors declare stable component IDs, display names/groups, default dimensions,
typed TEXT/BOOLEAN/NUMBER properties and variant axes. Use a `state` axis for
supported states. Defaults are the first variant values. Optional labels translate
variant axes/values without changing persisted IDs. Registry construction rejects
duplicate IDs and incompatible defaults. Render failures must be reported through
the host's sanitized diagnostic owner; never log authored property values.

Catalogue insertion and inspector edits use `InsertPluginComponent` and
`UpdatePluginComponent`, through the existing structural write-back, history and
storage. Documents retain their native Instance/libraryRef/componentId/props/variant
representation. Unknown components or values are diagnosed without rewriting them.
Explicit library references take precedence over local component-name lifting.

`ResolveContext.externalLibraries` preserves external instances as resolved boxes
with `ExternalComponent` payloads. `ComponentImageProvider` supplies existing images
to `DesignArtboard`; drawing reuses normal layer ordering, outline clipping and
transforms. No composition or image allocation occurs in the draw pass.

`PluginRenderSession` belongs to the active project. `prepare` runs in a cancellable
effect, keyed by resolved geometry/props/variants, independently of viewport zoom.
Its 64 MiB/96-entry cache owns rasters. A renderer transfers raster ownership only
on successful return, closes its Compose scene after capture, and must reclaim
results discarded by coroutine cancellation. Session eviction/close releases images;
cancelled or superseded work cannot publish. Errors are bounded and retryable.
The missing-image placeholder is used while a new key loads, so an old image is
never presented as current. Hosts close plugin resources when the editor leaves
composition. The renderer should move expensive work off the UI thread.

The plugin workspace uses Canvas for layout and an isolated inspector preview for
interactions. Scene runtime mode remains available in the standalone editor without
plugins. Small windows show catalogue/canvas/properties one pane at a time. Plugin
examples must not launch application services or persist their interactive state.

On JVM, `mission.visualization.dataDir` optionally isolates workspace settings from
the standalone editor's default directory. This integration does not add dynamic
JAR loading, code generation, image diffing or another document format.

Verification: shared `PluginInstancePersistenceTest` covers insertion, edits,
Undo/Redo and reopening; frontend `ComponentLifterTest` covers explicit library
references. Concrete host tests exercise registration, real rasters, cache lifetime,
canvas clipping/zoom/overlap and interactive Compose semantics.

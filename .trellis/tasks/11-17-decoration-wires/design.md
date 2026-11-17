# Technical design — static catenary decorations

Status: planning draft. The preceding chat proposal was approved for implementation in a worktree; Q1 in prd.md remains unresolved. No product implementation is authorized to guess that UX decision.

## Ownership and existing evidence

- Decorations owns world decoration definitions, wire scripts, pole assets, editing and persisted placement state.
- BukkitPlugin owns ordinary model rendering, Native/EntityLib selection, audiences, owner/world cleanup and cross-region entity scheduling. Use bukkit.api.model and bukkit.api.operation services.
- Existing ModelDefinition / ModelPart.Item / ModelPose / ModelScale / ItemAppearance carry immutable generated geometry. ModelAssetYamlCompiler compiles captured pole model YAML without file I/O.
- TrainBehaviorRuntime is a train-specific implementation, not a reusable public geometry-script API. Reuse the existing GraalVM engine dependency and isolation principles through a Decorations-owned adapter; do not link the private behavior implementation.
- Existing ordinary ModelHandle has no definition replacement operation. Follow the actual supported close/recreate lifecycle when edited topology changes; keep the domain ID and model handle identities distinct. Exact evidence is recorded by research/public-api-boundaries.md.

## Data flow

Authoring values -> Decorations definition candidate -> worker-side script/model preparation -> immutable ModelDefinition -> public ModelPresentationService -> existing display backend.

JS entry concept: generate(start, end), each argument containing x/y/z world coordinates. Output consists of item-model descriptors with pose, scale and ItemAppearance-compatible values; no Bukkit entity or live world object crosses into JS. The adapter can convert generated world coordinates into root-local coordinates before creating the public immutable model tree. The exact serialized script-output shape is an implementation detail to document and test once Q1 is resolved.

Default script uses a length-scaled low-poly rod for straight pieces, an expression sampled by geometric deviation for the messenger, and one scaled rod per dropper. The script and adapter are event-driven; no physical tick callback is added.

## Poles and manual points

Poles reuse the host public YAML compiler and ordinary presentation service, with captured source resources and explicit pose. Wire instances associate two manually chosen points and a script/style identity. Q1 determines whether a point is an independent authoring object or a named attachment resolved from a pole pose. Do not freeze or implement both variants before the user chooses.

The contact-wire baseline is derived from stored endpoint facts. Future pantograph logic is not implemented, and no unused physics/query interface is added now.

## Editing, state and lifetime

Use existing public player operation history, editor-only marker/highlight APIs and existing Bukkit/Paper interactions. ConfigUI value types exist, but no public ConfigUI registry/factory/open service is registered; use Paper public Dialog APIs for this consumer rather than importing ConfigUIRegistry, DialogRenderer or PlatformDispatcher. Do not import RailWand or SimpleSignals implementation classes. Capture player inputs on their owner; run scripts and JSON/file work on a worker, return responses through the player owner, and reject results whose world/session/object revision has retired.

Prepare script/definition candidates before author-state publication. Preparation failure retains the saved definition. Preserve the ordinary presentation service's existing asynchronous-render error behavior; do not claim that submit proves the client displayed the model.

World initialization follows the existing add-on pattern: enumerate loaded worlds after dependency enable; receive WorldLoadEvent at MONITOR after the host NORMAL registration attempt, and accepted WorldUnloadEvent at MONITOR. An event is not proof of successful host registration: corrupt host snapshots can leave the Bukkit world unregistered. Public model create is the actual capability gate; report that world failure and preserve Decorations data. Never poll or access private WorldManager. Retire the exact local world runtime so stale work cannot target a new load with the same UUID.

## Persistence and resources

Store only authoring definitions and stable resource references in a Decorations-owned per-world document. Generated entities are disposable derived state. This is a new unpublished boundary: start at its initial schema version and current-only decoding; do not change Core world formats or add aliases/migrations. Read versioning.md before persistence changes.

Client rod and pole assets must be real assets, with explicit source ownership and packaging. JavaRailwaysResources is an adjacent independently versioned repository; do not silently edit its primary checkout or substitute a placeholder model. Resolve asset ownership and use an isolated checkout if that repository needs changes.

## Scope and risks

Expected production changes: Decorations plugin wiring/build/commands plus new wire definition, script, rendering, authoring and store code; samples and required asset packaging. Host changes are allowed only for a concrete missing public model capability demonstrated by this consumer. Core/Basic/SimpleATO behavior is outside the implementation boundary.

Risks to validate: long-segment visibility with existing view range/culling behavior, async close/recreate on edited models, script lifecycle failures, stale work after world unload, and actual client entity/render cost. One logical ModelDefinition still creates one ItemDisplay per item leaf. Current ordinary audience indexing uses the model root, and selectionBoxes are pick boxes, not client render bounds: bind/partition static output by actual segment locations where necessary and test approaching either end of a long span. Keep script execution/cancellation bounded using the engine mechanisms needed for custom-script work; sandbox flags alone are not an execution deadline. The new adapter must declare concrete same-version Graal libraries in the plugin descriptor; js-community is a POM, not an installable library JAR. No invented entity-count ceiling or speculative fallback backend.

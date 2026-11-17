# Design — static ordinary-entity catenary

The user approved the preceding implementation proposal, then resolved the final decision: persist free coordinates and defer all editing to the next batch. The narrowed implementation starts without another approval gate.

## Boundary

Decorations owns immutable world definitions, a current-only per-world store, captured script/pole assets, JS generation, static ordinary model binding and world lifecycle. BukkitPlugin public APIs own actual entity creation, Native/EntityLib, audience and cleanup. No Core/Basic/SimpleATO behavior or existing display command is changed. Reuse GraalVM 24.2.2 as a third-party dependency, never TrainBehaviorRuntime or other private host/add-on implementation classes.

## Frozen integration contract

See research/implementation-contract.md for exact class names and cross-agent interfaces. Source-backed capabilities and limitations are in research/public-api-boundaries.md.

WireWorldDefinition contains worldId, spans and poles. Each WireSpanDefinition stores id, script, start/end WirePoint; each WirePoleDefinition stores id, model, position, yawDegrees. New strict JSON schemaVersion 1, per-world file at plugins/Decorations/worlds/<uuid>.json. No separate point registry, pole-point discriminator, compatibility path or migration. JSON encode/save are part of the store, while this batch only loads configured files at startup/world load; no editor command is introduced.

Assets are captured at plugin enable from wires/scripts/*.js and wires/poles/*.yml. Bundled defaults are installed only when absent. Pole YAML uses ModelAssetYamlCompiler and its complete CompiledModelAsset defaults. The runtime passes only two coordinate objects into generate(start,end). Script output is decoded to existing ModelPart.Item values whose poses are in world coordinates; no live World/Player/entity is exposed. Normal runtime does not rerun scripts.

## Presentation and lifetime

Generated wire item leaves are bound at their own world pose to public ModelPresentationService handles, with an identity local pose inside each ModelDefinition, rather than indexing an entire long span solely at its first endpoint. This adds no entities beyond the existing one-display-per-item model rule. Poles use their compiled ModelDefinition with a root pose derived from free position and yaw. Do not reinterpret selectionBoxes as render bounds.

World startup follows the existing add-on pattern: enumerate server.worlds after dependency enable; WorldLoadEvent MONITOR occurs after host NORMAL registration attempt, and accepted WorldUnloadEvent MONITOR retires local state. The event is not proof of host registration (corrupt host files can prevent it); public create is the capability gate. Preserve author files and report failures, without private registry polling or retry paths.

One Decorations-owned worker captures/loads/prepares immutable definitions and generated geometry. Exact world-runtime identity guards publication and cleanup. Stop marks runtimes retired before cancelling guest execution and closing model handles; late create results are closed. Script close must cancel an active context rather than wait on arbitrary guest code. Model closeOwner remains asynchronous and reports cleanup errors. Scripts/models and runtime state must remain independently owned from the original display provider so a wire-world preparation error cannot break existing train displays.

## Defaults and assets

Default contact wire is the straight segment between saved endpoints. Default messenger uses a configurable-in-source sag expression above it; droppers connect matching parameters. Rods use midpoint world poses, +Y longitudinal unit direction, quaternion rotations and independent X/Y/Z scale. The client model javarailways:wire_rod is a genuine six-face centered cuboid, 1 block tall along Y and 1/16 block across X/Z. Unit conversion is explicit in default JS. Default pole is an actual ordinary YAML model assembled from visible item parts.

Client resource source belongs to JavaRailwaysResources. Use /tmp/javarailways-resources-decoration-wires on codex/decoration-wires, preserve its main checkout, package a standalone overlay, validate model references/metadata and commit independently.

## Risks and acceptance limits

Long-rod range/lighting, shader appearance and frame-time cost require actual client verification. Ordinary public APIs do not promise arbitrary entity metadata or per-part viewRange/bounds. Do not invent geometry/entity-count limits or silently add another renderer. Report unexecuted Paper/Folia/client acceptance accurately.

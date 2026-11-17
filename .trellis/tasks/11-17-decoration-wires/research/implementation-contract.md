# Shared implementation contract

Working code root: /home/user/.codex/worktrees/decoration-wires/JavaRailways; task .trellis/tasks/11-17-decoration-wires; branch feat/decoration-wires.

User final scope: free-coordinate persistence; editor/tools/interaction/undo/redo deferred. Implement this batch directly. Each agent owns only its assigned files, must accommodate the others and must not spawn further implement/check agents or commit.

## Data / assets (agent data_assets)

Package work.art1st.javarailways.decorations.wire.
- WirePoint(x:Double,y:Double,z:Double)
- WireSpanDefinition(id:String,script:String,start:WirePoint,end:WirePoint)
- WirePoleDefinition(id:String,model:String,position:WirePoint,yawDegrees:Double)
- WireWorldDefinition(worldId:UUID,spans:List<WireSpanDefinition>,poles:List<WirePoleDefinition>)
- WireWorldStore(dataFolder:Path): load(worldId:UUID):WireWorldDefinition? (null means absent); save(definition:WireWorldDefinition). Path dataFolder/worlds/<uuid>.json. Public WireWorldCodec.encode/decode as needed for meaningful tests. Strict schemaVersion=1/worldId/spans/poles, free coordinates inline. Do not add old readers or name sanitization. Existing model numeric/ID requirements determine concrete validation.
- WireAssets(scripts:Map<String,String>,poles:Map<String,CompiledModelAsset>), companion or object loader load(dataFolder:Path). Data paths wires/scripts/*.js and wires/poles/*.yml, captured once, source filenames are map IDs without extension. Default IDs default (script) and default (pole). Use public ModelAssetYamlCompiler; no private implementation imports. Maps/definitions immutable.
- Bundle default pole at Decorations/src/main/resources/wires/poles/default.yml; native ordinary item parts are acceptable genuine geometry. JS default resource belongs to JS agent, not this agent.
- Ownership files: WireDefinitions.kt, WireWorldStore.kt, WireAssets.kt and matching data/assets tests plus default pole resource. Coordinate any different public signatures before changing the contract.

## JS / rod assets (agent js_generator)

- WireScriptRuntime(scripts:Map<String,String>):AutoCloseable; generate(scriptId:String,start:WirePoint,end:WirePoint):List<ModelPart.Item>. Returned ModelPose values are WORLD poses. Calls are worker-side, static/event-driven. Capture sources and own engine/contexts; close must cancel active guest work without holding a monitor around guest execution. No arbitrary entity-count or geometry-name restriction.
- JS function generate(start,end) returns an array. Each element has position:{x,y,z}, rotation:{x,y,z,w}, scale:{x,y,z}, item:{material,itemModelKey?,customModelData?,brightness?}. Reuse public ModelPose/ModelScale/ItemAppearance constructors; document the output contract and concrete failures.
- Bundle default JS at Decorations/src/main/resources/wires/scripts/default.js. Contact baseline equals the two input points. Messenger uses sag expression above it, sampled by geometric error; droppers connect matching parameters. Use midpoint position and +Y longitudinal quaternion. Rod model javarailways:wire_rod is centered, Y length=1 block, X/Z width=1/16 block, six faces; JS scale accounts for that width.
- Own Decorations/build.gradle for GraalVM 24.2.2 dependencies and concrete plugin libraries/JAR gate. Keep thin JAR and existing descriptor behavior; use same add-on packaging pattern as SimpleSignals.
- Own real standalone client overlay and packaging under /tmp/javarailways-resources-decoration-wires on codex/decoration-wires. Read existing resource metadata/packaging conventions; no changes in resource original checkout. Do not commit; report exact files and validation to parent.
- Own WireScriptRuntime.kt and JS-focused tests. Do not change data/assets or plugin/runtime-owned files.

## World rendering/lifecycle (agent wire_lifecycle)

- Own WireWorldRuntime.kt (or narrowly named lifecycle classes), DecorationsPlugin.kt wiring and runtime tests. Do not add editing/commands/UI or change original display command behavior.
- Consume WireWorldStore, WireAssets and WireScriptRuntime above. Install bundled default resources only when absent using existing plugin saveResource conventions; parse/capture/load/generate on owned worker, not physical tick or player entity owner.
- ModelPresentationService via Bukkit ServicesManager. Each generated Item creates a handle at its WORLD pose with a local identity-pose item inside the definition, stable object IDs incorporating logical span ID and leaf index. Poles use compiled definition/defaultScenes at position and yaw.
- Enumerate current Bukkit worlds after dependency enable; listen WorldLoadEvent MONITOR and accepted WorldUnloadEvent MONITOR. Exact runtime/world-instance token prevents stale work from publishing to reload of same UUID. Host public create may reject unregistered world: report and preserve file, no private lookup or retry.
- Missing per-world file produces no decorations. Bad file or missing script/model reports this world failure and preserves disk. No authoring fallback. Release partial handles on failure. Disable retires state, cancels active guest/worker, closes handles, and asynchronously observes closeOwner cleanup.
- Do not introduce private host/add-on imports. Keep existing display provider independent and unchanged except necessary lifecycle composition.

## Parent-owned files and gates

Parent owns task artifacts, shared integration contract, Decorations/README.md, current schema/example files and spec updates. All Gradle builds are serialized by parent after implementations converge; workers can add meaningful tests and validate local syntax, but should not launch competing builds.

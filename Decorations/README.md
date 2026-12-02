# Decorations

Independent JavaRailways add-on for decorative train/rail content. Decorations implements display definitions, captured package resources and optional SimpleDisplays template compilation and dynamic XML/document-JS rendering on train parts. It also loads static contact-wire decorations and independently placed poles through the public ordinary-model API.

JavaRailways owns common parts-tree structure, transforms/animations, generic config and source-package snapshots. Decorations registers `decorations:display` through the public host service. Without Decorations, trains load with intact extension nodes and children; captured source resources remain available.

A train manifest declares the resource directory:

```yaml
extensions:
  decorations:display:
    schema-version: 1
    directory: decorations
```

A standalone or inline part uses the existing parts tree:

```yaml
config-version: 1
name: cabin_lcd
type: decorations:display
schema-version: 1
config:
  category: cabin_side_lcd
  # Optional template ID from this car package or an enabled external style bundle.
  # template: destination
  interior: true
  # Optional fixed car/model HEAD side; omit when this screen has no side association.
  # door-side: left
  width: 0.8
  height: 0.45
parts: []
```

A part’s optional `config.template` takes precedence over its category default. Explicit template references must exist in the owning car’s captured resources or the enabled external style catalog, including for imported part geometry; an unknown explicit reference is rejected. Selection order is runtime fixed-unit/category override, part template, then package category default. Without any selection the group has no generated screen content.

Optional `decorations/displays.yml`:

```yaml
config-version: 1
templates:
  destination:
    file: displays/destination.xml
defaults:
  head_led: destination
```

File paths are relative to the captured extension directory, with forward slashes and no absolute/drive/dot/parent segments. Host capture enforces UTF-8 and safe real paths; Decorations validates YAML and local references. XML, including embedded document scripts, is stored as source. When SimpleDisplays is available, all declared templates are compiled during provider validation; malformed XML/layout or script syntax fails reload preparation with package/template/file context. Compilation parses JS without running it. Without SimpleDisplays, metadata and captured source continue to load normally. Template dimensions belong in XML; physical dimensions belong to the part.

Schemas: `schemas/display-part-v1.schema.json` adds display-specific validation to the host common part schema; nested tree validation is enforced by the registered provider. `schemas/displays-v1.schema.json` describes the resources file. Config payload and resources each default to schema-version 1; no legacy built-in screen reader is provided.

## Independent display styles

Install an independent style directory below `plugins/Decorations/styles/`, for example:

```text
styles/cabin-route/displays.yml
styles/cabin-route/displays/route.xml
```

The file uses the same `displays.yml` schema, with a bundle-qualified template ID:

```yaml
config-version: 1
templates:
  cabin-route.route:
    file: displays/route.xml
```

Bundle directory names use lowercase letters, numbers, underscores and hyphens; every template ID must start with the directory name and a dot. External bundles cannot supply category defaults. A car chooses this template with `config.template: cabin-route.route` or the existing fixed-unit/category style override. Local category defaults continue to select local templates. A duplicate ID between a car catalog and an external bundle is an error, with no implicit precedence.

Decorations captures all external XML sources once during enable and validates their syntax when SimpleDisplays is available. Each car's exact captured catalog is merged with that immutable enable-time catalog for validation, mounting and runtime style selection. Editing files requires restarting Decorations; drawing never reads the filesystem. A missing styles directory is allowed; an installed malformed bundle or missing explicitly referenced template produces a diagnostic rather than falling back. Ordinary files must be UTF-8, without symbolic links; source limits are 256 files, 4 MiB per file and 16 MiB total, with at most 16 directory levels and 1024 entries per bundle. Extra documentation files are ignored. This style installation does not change train package or payload schema versions.

## Contact wires and poles

Wire definitions use free world coordinates. The temporary `/decorations wand wire` command gives a contact-wire wand (permission `decorations.wire-wand`, default OP). Hold it in the main hand and right-click a block to select the first point. Each subsequent right-click creates and saves a default span; after success, its endpoint becomes the next start so you can continue laying wires. Placement accepts the four vertical block faces. For north/south faces, Z uses the block center and X uses the nearer side boundary; east/west faces use the converse. The click height is ignored: the lowest contact-wire surface aligns with the clicked block bottom. Top/bottom faces leave the current selection intact and ask you to aim at a vertical side. Runtime derives the centerline lift from the generated rod geometry, preserving these bottom references for the next span and saving the resulting centerline coordinates. Existing saved spans keep their positions. A failed creation keeps the previous start for retry. Left-click a block or air to clear the current selection; already submitted spans finish creating, and their late completions do not restore the cancelled selection. Logging out, changing worlds or disabling Decorations clears the temporary selection. Press F (the swap-hands key) while holding the wand in the main hand to toggle placement/deletion mode and clear the current placement chain. In deletion mode, aim at a contact wire, messenger segment or dropper and right-click to delete its whole span, including all its generated parts. Left-click a block or air to return to placement mode. Deletion stays active after success, a miss or failure. The tool does not place poles or offer modification, GUI or undo history. Definitions do not reference rails or pole attachments; pole placement and wire endpoints are independent. Pantograph following and electrical/physics behavior remain deferred.

On enable, Decorations installs missing defaults into `plugins/Decorations/wires/scripts/default.js` and `wires/poles/default.yml`. Scripts and pole models are captured once per plugin enable; changing them requires restarting Decorations. A script ID is its `.js` filename without the extension, and a pole model ID is its `.yml` filename without the extension. Pole files use the public ordinary-model YAML format (`parts` and optional scene definitions), including sibling model imports and default scenes.

The wand saves to `plugins/Decorations/worlds/<world UUID>.json`. You can also place a world document there before loading that world or restarting Decorations. Start from [the example](examples/wire-world.json), replacing both its `worldId` and its filename with the actual world's UUID. The [schema](schemas/wire-world-v1.schema.json) describes initial unpublished `schemaVersion: 1`. The store preserves the authored IDs, script/model references, start/end coordinates, pole positions and yaw; generated entities and curve samples are never saved. Coordinates are blocks/metres; `yawDegrees` is rotation about world +Y. The default pole's origin is its foot and its cantilever points toward local +X.

Absent documents produce no wire entities. Malformed/unreadable documents, unknown fields/versions and missing referenced assets are reported without rewriting the file. Deletion saves the updated world definition before closing the selected span's models; a failed save preserves that span. Other spans and poles remain intact. A failed world render releases its partial handles. Accepted world unload and plugin disable retire pending work and close owned models; old world instances cannot publish into a replacement world with the same UUID. Wire failures do not disable the existing train display connection.

Each script defines synchronous `generate(start, end)`. Inputs are frozen plain `{x, y, z}` objects; each invocation has a fresh JavaScript realm, without host/world objects. Return an array of ordinary item descriptions, for example:

```js
function generate(start, end) {
  return [{
    position: {x: start.x, y: start.y, z: start.z},
    rotation: {x: 0, y: 0, z: 0, w: 1},
    scale: {x: 1, y: 1, z: 1},
    item: {material: "PAPER", itemModelKey: "javarailways:wire_rod"}
  }];
}
```

`position` is the world center, `rotation` is a unit quaternion, and `scale` supplies independent axes. `material` is a Bukkit Material enum name. Optional appearance fields are `itemModelKey`, integer `customModelData`, and `brightness: {block, sky}` (each 0–15). Every returned item becomes an ordinary ItemDisplay at its own world center. This example only illustrates the output contract; the bundled default computes segment midpoints and orientations.

The default script uses 0.04-block contact/messenger diameters and a 0.02-block dropper diameter. It keeps the contact wire on the exact straight start/end baseline, adds a parabolic messenger cable (support height 1.5, center sag 0.75), subdivides to at most 0.01 block midpoint chord error, and places droppers at curve vertices at approximately 5-block intervals. A 50-block level span produces 22 item leaves. JS runs during loading, with no per-tick generation.

For the thin rods, clients need the matching `wires/` overlay from [JavaRailwaysResources](https://github.com/i-Moril/JavaRailwaysResources). Its standalone builder is `python3 wires/build_pack.py`, producing `wires/distributions/javarailways-wires-1.21.11.zip`; the resources repository's combined builder also includes it. The genuine six-face `javarailways:wire_rod` model is centered at the origin, one block long along +Y and 1/16 block wide. The script scales X/Z by desired diameter divided by 1/16 and Y by segment length. The pole uses ordinary vanilla block-item geometry.

Offline tests cover real Graal execution, geometry, storage, resource compilation and lifecycle races. Actual Paper/Folia world loading, client appearance, long-wire visibility and rendering performance require game acceptance; an entity count alone does not establish frame time.

## Build and dependencies

Install JavaRailways, then optionally SimpleDisplays. Decorations hard-depends JavaRailways and soft-depends SimpleDisplays. Absence/incompatibility of SimpleDisplays only disables its connection. This is a thin JAR: the host and optional provider supply their APIs/runtime libraries. Decorations declares its own concrete Graal 24.2.2 libraries in plugin.yml for static wire scripts.

The API coordinate is `simpledisplays:simpledisplays-api:0.1.0-SNAPSHOT`, compile-only. CI checks out [SimpleDisplays](https://github.com/i-Moril/SimpleDisplays) at `ca37ad21ffa134462ab6a5eab646d79a552ca222` into `.ci/SimpleDisplays`, then uses JavaRailways' Gradle wrapper with JDK 21 to publish the API into `${RUNNER_TEMP}/simpledisplays-maven`. The JavaRailways build uses JDK 25 and passes `-PsimpleDisplaysRepository="${RUNNER_TEMP}/simpledisplays-maven"` to resolve that exact prepared API.

For a local build, make JDK 21 available, check out the same source revision and publish to an explicit repository:

```sh
git clone https://github.com/i-Moril/SimpleDisplays.git ../SimpleDisplays
git -C ../SimpleDisplays checkout ca37ad21ffa134462ab6a5eab646d79a552ca222
./gradlew -p ../SimpleDisplays publishToMavenLocal -Dmaven.repo.local=/tmp/javarailways-simpledisplays-maven
./gradlew -PsimpleDisplaysRepository=/tmp/javarailways-simpledisplays-maven :Decorations:test :Decorations:verifyPluginJar
```

The property resolves only that API module; default repository is ~/.m2/repository. The current adapter requires the keyed-frame SimpleDisplays API: `TextDraw.key`, `TextDraw.zIndex`, independent `scaleX/scaleY`, XML/document JS and native `<rect>` support. The previously deployed `fe2898d` lacks the key/layer ABI and must be upgraded together with Decorations. The connection probes these getters before retaining the service. No API classes are copied into either plugin. Build/release preparation must pin artifact provenance for its actual API usage.

Disable closes part registration and optional connection. Service unregister/provider disable retires the optional connection; restarting Decorations is required to reconnect. Paper/Folia rendering and dynamic plugin replacement require separate acceptance; unit tests and descriptor flags alone do not prove them.

## Compilation lifecycle

Discovery runs before part registration, so already loaded packages are compiled during the registration check. Invalid existing packages are reported while their captured data remains intact. On future reloads, invalid templates reject the candidate and preserve the published baseline.

Each connection caches at most 64 compiled templates in least-recently-used order, keyed by exact XML source; current package resources declare no custom icon map. Repeated source across IDs/packages reuses compilation, while a changed source compiles separately. This is a bounded validation cache, not a store of mounted live templates. It has no active package-name alias or effect on snapshot selection; successful partial compilations from rejected candidates may remain cached until eviction.

Eviction, service unregister, provider disable and Decorations disable close owned templates and release their references. Concurrent duplicate compilations close the loser; compilation finishing after retirement cannot enter the cache. Compiler/close callbacks run outside its lock. Cleanup attempts every owned template and reports failures. Decorations never closes the shared DisplayService. Runtime mounting opens a privately owned template session rather than borrowing this validation cache. Each selected private template compiles once and draws repeatedly with detached data and elapsed ticks; changing the effective template closes it and lazily opens the replacement. Retirement closes the private template after any active invocation exits; the shared DisplayService remains open.

## Dynamic train rendering

The host opens each mounted extension session on its worker pool, then requests frames every10 source ticks (nominally2Hz), with an immediate refresh when operational context changes. One in-flight draw and one overwritten latest request prevent unbounded backlog. Context or style refresh invalidates obsolete worker output while retaining the last successful frame until its replacement succeeds; a successful EMPTY frame clears it. Decorations resolves the effective template from the owning car’s captured source package, lazily compiles that exact XML, and returns immutable text values. Each draw receives an isolated document/JS invocation. The canvas fits physical part dimensions with preserved aspect ratio and centered margins.

Simple XML bindings use top-level strings: `trainId`, `trainName`, `trainType` (empty when unknown), `carId`, `carNumber` (1-based physical car order), `destination`, `runType`, `currentStationName` and `nextStationName`. Operational aliases are empty strings when unknown; runType comes only from authored string values. Destination uses an authored string when present; when the destination key is absent, it uses the actual current run’s terminal station `metadata.name`, if supplied. JS additionally receives typed objects:

- `ctx.data.train`: `id`, `name`, `type` (string or null), `speedMetersPerSecond`, `reversed`, `derailed`, `carCount`.
- `ctx.data.car`: `id`, `index` (0-based physical frame order), `number` (1-based), `operatingEnd` (`head`/`tail` relative to this installed car, or null when unavailable). Operating end uses the same owner-captured control-end and installed-direction mapping as actual door execution; it is not inferred from car index or train name.
- `ctx.data.unit`: null or `{id, carIds}`, based on a complete registered fixed unit, independent of physical car index/reversal.
- `ctx.data.operational`: null without an active context; otherwise `{timetableId, operationalTripId, cycleIndex, values, stops, stationIndex, phase, plannedStopCount, completedStopCount, unresolvedRuns, currentStation, nextStation, currentRun, doorSide}`. `cycleIndex` and planned ticks are exact decimal strings.
- `stops` contains the complete known ordered call sequence for this exact fixed unit and operational trip (history plus future), and each entry contains `serviceId`, `runId`, `callId`, `stationId`, nullable `stationName`, `destinationId`, `status`, nullable `arrivalTick`/`departureTick`, and `completed`. PASS entries and repeated station visits remain distinct. Each entry also includes station `metadata`. `completed` and `completedStopCount` mean reached, including a STOP arrival; they do not mean departed or passed. `unresolvedRuns` explicitly lists future segments whose unit membership is unproven; their calls are not fabricated. The template input has no duplicate `remainingStops` list.
- `currentStation` is null without current stopped-placement proof; otherwise `{stationId, stationName, berthId}`. It does not claim a timetable call occurrence. `nextStation` is the first STOP/TERMINAL starting at the cursor when in transit, or after the cursor when at a station. It is null when progress is unknown/finished or future membership is unresolved. Selection uses occurrence index, so two visits to the same station are not confused. The scalar `stationName` and station-name bindings use `metadata.name`, preferring Chinese for a bilingual object. Unknown station names stay null in typed objects and empty in string bindings.
- `stationIndex` is a zero-based index into `stops` or null. `phase` is `at_station` (cursor is the arrived stopping call), `in_transit` (cursor is the next unreached physical call, including PASS), `finished`, or `unknown` (both have null cursor). A stationary signal wait remains in transit; preparing the next movement does not by itself mark departure. No current index is guessed from station name, schedule, speed alone or completed counts.
- `ctx.elapsedTicks`: elapsed source ticks since this model session began. No wall-clock or frame-count guess is needed.

For a route window, use the authoritative cursor rather than the `completed` diagnostic flag. For example, within XML's `render(ctx)`:

```js
const op = ctx.data.operational;
const known = op && (op.phase === "at_station" || op.phase === "in_transit");
const start = known ? Math.max(0, op.stationIndex - 2) : 0;
const visible = known ? op.stops.slice(start, start + 8) : [];
const cells = visible.map((stop, slot) => ({
  stop,
  index: start + slot,
  passed: start + slot < op.stationIndex,
  stopping: stop.status !== "PASS"
}));
// Render cells with document.createElement(...); no world queries are needed.
// At arrival, the indexed station is still current, not passed.
```

The list may include only the proven parts of a future trip; its final known call is not a destination source. `currentRun` is null or `{serviceId, runId, lineId, isInService, metadata, terminalStationId}`. When the destination key is absent, `values.destination` defaults to that actual run’s terminal station: valid station `metadata.name` string or `{zh,en}`, then canonical station name. Explicit values, including empty strings and null, suppress this default. This only changes detached render values; domain values are unchanged. An unknown terminal/name remains unset. Unknown/finished cursors are null, not an end index or a guessed first station. This is a template-input change only; the timetable HTTP diagnostic API retains its separate planned/completed/remaining lists.


Use `bind` for a simple alias, for example `<span bind="destination">Unknown</span>`. A nonempty binding takes precedence over that span’s fallback/textContent; leave it off a node whose text is computed by JS. For example:

```xml
<screen width="128" height="32">
  <span id="speed" style="left:64;top:0;font-size:9">Train</span>
  <script><![CDATA[
    function render(ctx) {
      if (!ctx.data.train) return; // Keep fallback text before the first train input.
      document.getElementById("speed").textContent =
        ctx.data.train.name + " " + (ctx.data.train.speedMetersPerSecond * 3.6).toFixed(0) + " km/h";
    }
  ]]></script>
</screen>
```

Basic facts are sampled from the immutable train frame; operational facts are freshly captured after dispatcher/postTick in the same world owner boundary. Samples refresh every10ticks or on domain display revision changes. Each geometry envelope retains the latest same-stream immutable sample so region-task coalescing cannot discard a pending SET/reset; it then passes through the existing stream/revision gate. Workers never read live trains or players. Parked trains receive a clock refresh through the existing world tick only while an extension model is active. Train split/join publication stream changes retire the old model session before applying new identity data. Car indices do not imply fixed-unit membership or travel order under reversal.

JavaRailways applies part transforms/animations and the existing train audience through native or packet backends. Draw keys are passed unchanged to the host, which reuses text entities by key across frame growth, shrink and reordering; EMPTY clears them. A text animation with unchanged identity updates only that element. Routine draw/create failure preserves successful output within the same operational context and reports one diagnostic per failure episode. A changed unit/operational context or effective style first clears generated text and rejects old queued/completed results; a failed replacement remains blank. The private template session and elapsed clock remain in use. Missing Decorations or SimpleDisplays preserves original groups/children. A screen with captured templates but no default remains available for a runtime override. Installing/re-enabling a provider affects the next model rebuild.

Template drawables created by JS must have stable explicit DOM `id` values. Use semantic roles for labels and backgrounds, `(serviceId, runId, callId)` plus a role for each ordered stop occurrence, and a character slot within that occurrence for vertical text. Do not derive identity from translated text or a flat frame index. The library rejects missing, duplicate or overlong keys rather than replacing a previous element silently. Keep the blinking next-stop dot as one span whose text alternates between the dot and an empty string.

CSS `z-index` is an integer in `0..63`, inherited as an absolute default from a parent div and overridden by a child. Decorations maps it to `zIndex / 63 * min(physicalWidth, physicalHeight) * 0.01` blocks. Depth depends only on the screen size and selected layer, so adding, removing or reordering elements cannot move other layers. Current templates use background0, route10, ring/badge-background20, dot21 and text30. Overlapping primitives within one layer require a distinct layer if the template needs a defined front/back relationship.

Closing registration invalidates queued/late output immediately and asynchronously observes both generated visual deletion and actual session close. SimpleDisplays retirement suppresses further session output and releases private templates without closing the shared service. No compiled runtime template is borrowed from the validation LRU.

Current mounted output is shared across the existing train audience. Per-viewer mounted content is deferred alongside PlaceholderAPI and is outside current acceptance; interior distance and fixed-unit style overrides are implemented with integrated acceptance deferred. The independent library's viewer capability remains available; Bukkit PlaceholderAPI adaptation is excluded from this task. Paper server-side probes do not establish game-client or real Folia acceptance.


## Interior display distance

`plugins/Decorations/config.yml` supplies the initial policy:

```yaml
displays:
  interior-distance:
    default-blocks: 32.0
    max-blocks: 128.0
```

Values must be finite numbers, `0 <= default-blocks <= max-blocks <= 4096`, with a positive maximum. Unknown keys/duplicate keys and string numbers are rejected. The plugin creates this config from its packaged default on first enable.

Players use `/decorations display-distance` to query, `/decorations display-distance <blocks>` to set, and `/decorations display-distance reset` to restore the server default. Permission `decorations.display-distance` defaults to true. Zero hides interior screen content; settings last for the current login and clear on quit or plugin disable. A change requests an audience refresh without requiring movement.

Distance is from the player's eye to each screen part's fully transformed world origin, including ancestor/car rotation, part offset and animation; it is never measured to the car center. The ordinary car audience is still the candidate set. `interior: false` follows that audience without an extra screen distance. The host filters generated text only, keeping the original part subtree's normal visibility.

When no viewer is eligible the group stops requesting JS frames and rejects obsolete in-flight output. It retains latest input and source-clock origin for resuming. Warm compilation and already allocated hidden native entities may remain; this is not a claim of eliminating every server-side entity cost. No cabin occupancy, camera-cone, backface or occlusion policy is enabled.

Implementation and test cases are present; this batch has compilation checks only. Integrated tests, real Paper/Folia and client acceptance are deferred until the remaining work is complete, per the requested workflow.


Runtime styles are keyed by world UUID, actual fixed-unit ID (`ctx.data.unit.id`) and category. They follow the unit through reversing, splitting, coupling and model rebuilds; a player leaving does not clear them. They are runtime-only: accepted world unload, Decorations disable and server restart clear them. No train-name or car-index lookup substitutes for unit identity.

Players with `decorations.display-style` (default OP) use their current world:

```text
/decorations display-style <unitId> <category>
/decorations display-style <unitId> <category> <templateId>
/decorations display-style <unitId> <category> reset
```

The query reports the override, bound screen count and common available templates. Setting validates the ID against every currently bound screen’s exact captured catalog before changing anything. Overrides survive temporarily having no bound screens, but a new set requires a bound catalog. A later resource change that removes the selected template fails locally; reset restores defaults. Only screens whose effective selection changes clear and redraw, preserving their source clock and the car model.

Other extensions can load `work.art1st.javarailways.decorations.api.display.DisplayStyleService` from Bukkit ServicesManager for immutable queries and set/reset. This service exposes no SimpleDisplays or host-private types. Hidden screens continue cheap detached unit-binding updates without evaluating XML/JS; private templates open only when drawing resumes.


Train model inline parts inherit the containing car/part document's `config-version`; do not repeat it inside `body-parts`, `wheel-parts` or nested `parts`. Standalone part files still require `config-version: 1`. Part animation definitions now use a map keyed by animation name (no inner `name`); installation and action execution entries remain ordered lists. Existing development packages can use [the one-time converter](../scripts/model-schema-consistency/README.md).

Station metadata is supplied as structured data on `ctx.data.operational.currentStation.metadata`, `nextStation.metadata`, and every `stops` entry's `metadata`. Each existing station defaults to `{}`; unavailable current/next station objects remain `null`. For example:

```js
function render(ctx) {
  const station = ctx.data.operational && ctx.data.operational.nextStation;
  const transfers = station && station.metadata.transfers;
  document.getElementById("transfers").textContent = Array.isArray(transfers)
    ? transfers.map(line => line.name).filter(name => typeof name === "string").join(" / ")
    : "";
}
```

The authenticated WebUI Stations page edits that JSON directly, once per world/station rather than per berth. Fields such as `transfers` are author conventions; custom fields remain intact. Metadata is never executed. Saves update the live station; existing periodic and normal shutdown world saves persist it in the SimpleATO infrastructure snapshot. Screens capture changes on the next regular input sample (at most 10 simulation ticks under normal ticking), without rebuilding the model. Whole-template input limits still apply when many stop metadata objects are included. JSON data retains its numeric text in persistence; use strings for identifiers or integers that require precision beyond JavaScript's safe integer range.

Lines are indexed by their actual infrastructure line ID in `ctx.data.lines`, including lines referenced only by transfer information. The index belongs to the current world and contains `{id, metadata, color?}` records. It is captured on the simulation owner with the regular input sample, and missing IDs have no record:

```js
const transferLine = ctx.data.lines["metro_2"];
const name = transferLine?.metadata.name;
const transferName = typeof name === "string"
  ? name
  : name?.en || name?.zh || transferLine?.id || "";
const currentRun = ctx.data.operational && ctx.data.operational.currentRun;
const runNotice = currentRun ? currentRun.metadata.notice : null;
```

`currentRun` is `null` outside an unambiguous actual run scope; otherwise it contains `{serviceId, runId, lineId, isInService, metadata}`. Its timetable and cycle are those of the enclosing operational context. It is captured from the active physical service/entered segment, not guessed from the first remaining stop or `diagramLineId`. `isInService` is the compiled authoring passenger-service switch: PASSENGER is true and DEADHEAD is false. A deadhead run still has a `currentRun`; the template decides how to display it. Line metadata and run metadata are independent of operational display `values`; templates decide which values to use. Updates use existing sampled refresh and immutable data; no live-world query is made by JS. The complete catalog and stop data remain subject to the library's existing aggregate input limits.


### This-side and opposite-side opening

An installation may set `config.door-side: left` or `right`, in the fixed installed car/model HEAD basis. Keep this value unchanged on turnback. It associates the screen with a side; it does not change which doors open or infer side from screen rotation/position. The field is optional and uses existing display schema-version1.

`ctx.data.operational.doorSide` is the effective **operating-direction** LEFT/RIGHT/BOTH/NONE at a proven current stop, or null when unknown. It incorporates station-program/accepted explicit opening overrides and a committed reversal. It is retained with actual arrival evidence when a future mission is prepared, cleared by physical departure or lost/ambiguous execution evidence, and never predicts the next stop. It describes effective opening side, not measured door animation/aperture.

Decorations combines it with `car.operatingEnd` and the installation before calling SimpleDisplays:

```js
// Derived per installation; metadata remains detached and read-only.
ctx.data.display.doorSide;     // "left" | "right" | null (fixed installed side)
ctx.data.display.openingSide;  // "this" | "opposite" | "both" | "none" | null
```

LEFT/RIGHT flips when the car's operating end is tail, then compares to the fixed installation side. For example, raw LEFT + head + left installation is `this`; after reversal raw RIGHT + tail + the same left installation is still `this`, preserving the physical platform side. A screen on the opposite wall reports `opposite`. Missing installation/end facts suppress directional hints (null). Known BOTH/NONE produce `both`/`none` even without a side association; neither is conflated with unknown.

The cabin template translates these stable values into its 9-second language pages, for example:

```js
const english = Math.floor(ctx.elapsedTicks / 180) % 2 === 1;
const labels = english
  ? {this:"Doors open on this side", opposite:"Doors open on the opposite side", both:"Doors open on both sides", none:""}
  : {this:"本侧开门", opposite:"对侧开门", both:"两侧开门", none:""};
const side = ctx.data.display.openingSide;
document.getElementById("door").textContent = side === null ? "" : (labels[side] || "");
```

The host captures these values on its simulation owner and invalidates old-direction output when the operating end/side changes. Workers perform no live train/player lookups. Actual template/glyph rendering and game-client door-indicator acceptance remain separate from this data integration.

The S100 example XML uses `minecraft:default` for ordinary labels, retaining the ring/dot geometry font. Cabin language changes every 180 source ticks (9 seconds), and exterior language every 120 ticks (6 seconds). When `currentRun.isInService` is false, cabin output is empty and exterior labels alternate between “回送” and “Out of Service” without a service-class badge. The existing provider gate still returns EMPTY when no actual current run exists.

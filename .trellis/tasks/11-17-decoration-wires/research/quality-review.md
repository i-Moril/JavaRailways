# Independent quality review — catenary decorations

Reviewed on `feat/decoration-wires` in the isolated code worktree against the final free-coordinate / no-editor scope. Read PRD/design/implementation plan, every check-context source, public model API and relevant full lifecycle sections. The earlier research suggestions about editor tools and grouped span handles are historical; the final design controls this batch.

## Findings (fixed)

- `Decorations/src/test/kotlin/work/art1st/javarailways/decorations/wire/WireWorldRuntimeTest.kt`: the file ended mid-type at the `RecordedHandle` declaration. Restored the missing handle recorder, proxy helper, two-item JS fixture and real Paper registry bootstrap. This resolved the compile errors rather than weakening the assertions.
- `Decorations/src/main/kotlin/work/art1st/javarailways/decorations/wire/WireWorldRuntime.kt`: removed two unnecessary non-null assertions in cleanup aggregation. This is a mechanical warning cleanup with no behavior/interface change.

## Findings (not fixed)

No unresolved feature-code defect or public-interface change was identified.

- Existing compiler warnings in older display/host modules are outside this feature's scope. No suppression or unrelated cleanup was added.
- Actual Paper/Folia loading/unloading, Native/EntityLib rendering, long-wire visibility, lighting and client frame time were not exercised. Offline geometry/entity counts do not establish those results; these remain explicitly separate game acceptance.

## Verification

- Parent serialized `:Decorations:test :Decorations:verifyPluginJar` completed successfully after all review fixes (`/tmp/jr-wire-build/final-gate.log`, BUILD SUCCESSFUL in 51s). JUnit XML records **99 tests, zero failures/errors/skips**, including **26 wire tests**. The final gate recompiles production and test Kotlin; neither removed wire warning remains.
- No separate lint task is configured for Decorations. `git diff --check` passed; production/test Kotlin compilation serves as type checking. Existing source and third-party JDK warnings are distinct from failures.
- Confirmed data flow: strict initial schema 1 with fixed-fixture and invalid-input tests → immutable free-coordinate definitions → fresh JS realm → existing public immutable model values → per-leaf world-center handles / independently placed compiled poles. Generated geometry is not saved; damaged source files are retained. No editor/commands/physics/compatibility reader was added.
- Confirmed lifecycle paths: assets and definitions prepare on one owned worker; same-instance loads do not regenerate; exact world tokens retire old work; late create results close before submit; failures release partial handles; guest cancellation executes outside lifecycle locks; owner cleanup is observed asynchronously after worker creation ends. Existing display setup/commands remain intact and included in the module tests.
- Production imports use public host APIs only. The thin-JAR gate checks no host, optional API, Kotlin/serialization/YAML/Graal implementation classes are embedded and concrete Graal libraries/default resources are declared.
- Read-only resource verification: standalone wire ZIP exactly equals all four resource source files. The model has six faces, nominal Y length 1 and X/Z width 1/16, agreeing with the default script's midpoint/quaternion/scale convention; the PNG is valid 1×1. The default pole compiles via the public model compiler.
- README/schema/example and Decorations specs were checked against the code. The parent corrected the model-import wording and marked the original public-API research historical.

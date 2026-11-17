# Final offline acceptance — 2026-11-17

## Scope and branch

Implementation is on feat/decoration-wires in the isolated managed worktree. It contains local main@000b8dff, verified by merge-base. Remote SSH authentication and GitHub connector access were unavailable, so remote freshness is not confirmed. Original JavaRailways checkout remains on main and unchanged.

The final user decision is free world coordinates with editing deferred. This batch supplies file-driven loading, a strict unpublished schema 1 world store, real JS geometry, ordinary model binding, poles and lifecycle. No editor, commands, pantograph/physics, push or deployment was added.

## Required gates

Final command (existing Java 25 toolchain and pinned SimpleDisplays API):

```sh
./gradlew --no-daemon --max-workers=1 \
  -PsimpleDisplaysRepository=/tmp/javarailways-simpledisplays-ci.T6TYKq/maven \
  -Porg.gradle.java.installations.paths=/nix/store/6mwdyvwm1qpzry3z1nkg9777vnmhy9ab-openjdk-25.0.4+1 \
  :Decorations:test :Decorations:verifyPluginJar
```

BUILD SUCCESSFUL in 51s. XML results: 99 tests total, including 26 wire tests, with zero failures/errors/skips. Existing display tests are included. Final log: /tmp/jr-wire-build/final-gate.log. The independent Trellis check is recorded in quality-review.md; its two newly introduced warnings were removed before this final gate. Remaining pre-existing host/display and Java runtime warnings do not indicate failures.

The API is built from SimpleDisplays ca37ad21ffa134462ab6a5eab646d79a552ca222. Its API JAR SHA256 is 97e495cc31cad7d9afdd59be6a1db808d2678348a089763bc375b53dd5060078. No shared dependency was rewritten to make tests pass.

Plugin artifact: Decorations/build/libs/Decorations-1.0-SNAPSHOT.jar; SHA256 900e38b508ba06b628da1d9a1c175985e6f169e592b20cae1b37b06c52400a05. The thin-JAR gate confirms the default script/pole resources and concrete Graal libraries in the descriptor, and excludes host/provider/Kotlin/YAML/Graal runtime classes.

The new example and schema JSON parse successfully; formal JSON-Schema validation was not run because no validator was installed. Actual current codec/store validation is exercised in the unit suite.

## Client resources

JavaRailwaysResources local commit 9c69c4f on codex/decoration-wires adds the genuine centered six-face +Y rod, standalone ZIP and combined pack. Standalone ZIP is 1136 bytes, SHA256 bd5fa7f0b23e88b5ad7b9e2de18b4b74217fb85003a36c9145dccde1b9ef7e69; repeated build and all 4 archived files match source byte-for-byte. The combined pack adds exactly 3 rod asset files, retaining all earlier asset bytes and metadata except its description. No live resource URL or server file was changed. The unrelated untracked S100 directory in the original resources checkout was preserved.

## Coverage boundary

Real Graal tests cover inclined/different-height spans, exact contact endpoints, messenger/dropper connectivity, immutable captured inputs, appearance mapping, fresh realms, errors and active guest cancellation. Controlled lifecycle tests cover one-time preparation, free pole transforms/default scenes, exact world identity, stale load/create, public host rejection, partial cleanup, accepted/cancelled unload and asynchronous disable. Store tests distinguish missing, damaged and unreadable files and preserve authored coordinates/IDs.

Actual Paper/Folia world loading, Native/EntityLib game behavior, client rod/pole appearance, long-span culling and rendering frame time have not been exercised. Offline tests, package bytes and a 50-block default span's 22 leaves do not prove those properties. These remain explicit game acceptance steps, not implementation of the deferred editor.

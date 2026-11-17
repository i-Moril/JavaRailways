# Implementation plan

## Planning gate

- [x] Obtain task-creation and independent-worktree authorization.
- [x] Base worktree on feat/decoration-wires@06521c32, containing local main@000b8dff.
- [x] Record confirmed requirements and acceptance criteria.
- [ ] Resolve Q1: free coordinate hangpoints or pole-defined named hangpoints.
- [x] Incorporate research/public-api-boundaries.md and record the public API, world-registration, audience and Graal packaging constraints.
- [ ] Finalize data/editor/persistence contracts after Q1.
- [ ] Perform lossless PRD convergence; remove resolved questions and cross-check all acceptance mappings.
- [ ] Validate manifests and activate task only after the unresolved decision has been answered.

## Ordered implementation

1. Define immutable authoring and generated-model values; use existing public item/pose/scale types for rendering. Add the first real default wire script and minimal genuine rod asset.
2. Implement the worker-side JS adapter and default generation; test two-coordinate inputs, actual default output, rotations, scaling, curve segmentation and script failures.
3. Implement static model ownership and pole asset loading through public host services; verify same ordinary model definition works with existing backend abstractions and that existing display services remain independent.
4. Implement the selected manual-point interaction, creation/edit/delete and public undo/redo integration. Preserve existing Decorations command behavior.
5. Add per-world authoring persistence and startup/world unload/plugin disable cleanup, with current-only new schema and no changes to Core snapshots.
6. Wire plugin lifecycle, diagnostics, real default resources and usage documentation. Update affected Trellis specs to describe actual executable contracts.
7. Dispatch Trellis check, fix real findings and run affected module gates; inspect exact task-owned diffs, commit locally, and leave deployment/client acceptance explicitly separated.

## Validation plan

- Focused Decorations tests for actual JS generation, authoring transactions, storage, runtime lifecycle and original display behavior.
- ./gradlew :Decorations:test :Decorations:verifyPluginJar
- If host API/rendering changes: ./gradlew :BukkitPlugin:test :BukkitPlugin:shadowJar and public consumer compilation.
- Use the pinned SimpleDisplays API source/artifact provenance required by Decorations/README.md; do not install or rewrite shared dependencies speculatively.
- git diff --check and task.py validate before commit. If native context injection truncates a referenced spec, the implement/check agent must pull the needed full sections from the worktree rather than treating the truncated text as complete.
- Paper/Folia and real-client acceptance must cover static wires/poles, endpoint alignment, editing/removal, reload/unload cleanup, close-range visibility and dense scenes with/without shaders. Report unexecuted acceptance as unexecuted.

## Rollback and commits

Planning baseline: 06521c32. All changes and commits belong to feat/decoration-wires in the isolated worktree. Stage only task-owned files. Any client-resource repository changes require an independent isolated checkout and commit; do not change the original code or resource checkouts. No push, merge to main, deployment or server restart is included.

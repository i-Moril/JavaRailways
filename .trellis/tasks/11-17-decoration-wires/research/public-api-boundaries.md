# Research: 接触网与架线柱的公开 API 边界

> Historical API investigation before the final scope decision. The user subsequently chose free coordinates and deferred all editing to the next batch; the current PRD/design and implementation-contract.md govern implementation. Statements below about pending point/editor decisions describe that earlier investigation.

- Query: 可直接复用的静态模型、世界生命周期、JS、编辑/撤销和持久化能力，以及真实缺口。
- Scope: internal
- Date: 2026-11-17
- Repository: `/home/user/.codex/worktrees/decoration-wires/JavaRailways`
- Baseline: parent dispatch 指定 `feat/decoration-wires`、`06521c32`；研究角色未执行 Git 操作。
- Requirement boundary: 普通 ItemDisplay 接触线/承力索/吊弦与柱体，静态生成，受电弓留待未来。自由坐标挂点还是柱挂点仍待用户决定。
- Path notation: 以下 `api/...` 指 `BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/...`；`host/...` 指同层 `bukkit/...`；`signals/...` 指 `SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/...`；`decorations/...` 指 `Decorations/src/main/kotlin/work/art1st/javarailways/decorations/...`。

## Findings

### 1. 静态模型构造、更新与清理

**已存在的公开 API：**

- `api/model/ModelDefinition.java:9-17`：不可变 parts/selectionBoxes；`ModelPart.java:12-35`：Group 和 Item。静态杆直接使用 Item + 空 animations，不需要 Car 或宿主私有模型加载器。
- `api/model/ModelPose.java:3-21`：米 + unit quaternion (x,y,z,w)，不会静默归一化；`ModelScale.java:3-9` 支持叶子三轴独立缩放，适合杆段拉伸。
- `api/model/ItemAppearance.java:8-26`：Material、完整 item-model key、整数 CMD、可选 brightness。它不是任意 entity NBT 容器。
- `api/model/ModelPresentationService.java:10-16`：create 只分配句柄，首次有效 submit 才安排实体创建；身份为 exact plugin instance + exact loaded world instance + objectId，活动重复 ID 拒绝。
- `api/model/ModelHandle.java:3-13`、`ModelPresentation.java:6-16`：可任意线程提交完整 revision/root pose/scenes；同旧 revision 和关闭后提交忽略。submit 返回不证明实体创建完成。
- `api/internal/JavaRailwaysServiceRegistration.kt:35-40` 已注册 ModelPresentationService、PlayerOperationService 和 EditorTextService。

**现有替换方式：**

ModelHandle 无 replaceDefinition；生成树变化需先准备完整候选，再 close 旧 handle、create 同 ID 新 handle、submit。已有消费者 `signals/presentation/SignalModelBinding.kt:189-212` 就按此方式处理模型变化；只借鉴模式，不导入实现类。`api/internal/DefaultModelPresentationService.kt:270-283` 在 close 时立即撤销 active 身份，再异步清理，故同 ID 重建受支持。旧清理不能误删新对象，见 `.trellis/spec/bukkit-plugin/backend/model-presentation-api.md:144-150`。当前 API 不保证几何替换完全无闪烁或跨模型原子换帧。

**建议适配（尚未实现）：**

- Decorations worker 将 JS 输出转换为这些公开不可变值；一段线网用一个 ModelDefinition、每个杆段为一个 Item。一个 handle 仍产生多个 ItemDisplay，不能称为一个实体。
- 确定 root 后将部件转换为相对坐标；柱体共享编译后的 ModelDefinition，以各自 root pose 摆放。宿主负责 Native/EntityLib、调度、观众和清理。
- 只在创建/修改/恢复时生成，不逐 tick 执行 JS/重建实体。
- `api/model/ModelPresentationService.java:32-39` 要求先停止生产，再异步观察 closeOwner(plugin)，其中包含此前单独 close 但未清理完的对象；不能阻塞区域线程。`signals/SimpleSignalsPlugin.kt:144-178` 展示停工具、清 local runtime、组合 model/editor 清理 futures 的顺序。

**具体限制与实施检查：**

- selectionBoxes 是拾取体积，不是客户端剔除 bounds。公开 Item/Appearance 没有每部件 width/height/viewRange/billboard 字段，不应在 JS 输出契约宣称支持。
- `api/internal/DefaultModelPresentationService.kt:412-419` 与 `host/render/chunk/OrdinaryModelRenderable.kt:17-25` 按 root pose 将整组加入观众索引；长跨靠近远端时的可见性需要实测。跨中 root 可减少偏移，但不是无限跨度可见性保证；此研究不提出额外实体上限。
- Decorations 当前 `decorations/DecorationsPlugin.kt:90-105` 只关闭 part-extension provider；新普通模型 runtime/closeOwner 必须由其自己的 lifecycle 接线。

### 2. 世界注册：复用现有事件，不访问 WorldManager

**实际时序：**

1. `host/BukkitPlugin.kt:335-357` 创建 WorldManager、注册它的事件 listener、发布公开 services。
2. `host/BukkitPlugin.kt:449-460` 在 onEnable 结束前同步注册 server.worlds，然后准备 physics 首个 global callback。静态模型不需要等 physics。
3. `host/logic/WorldManager.kt:545-548` 在 WorldLoadEvent 默认 NORMAL handler 同步注册；成功路径 `:286-288` publish world、register model binding，再启动已获准的 physics。
4. `signals/SimpleSignalsWorldLifecycleListener.kt:18-29` 使用已有世界枚举 + WorldLoadEvent MONITOR + WorldUnloadEvent MONITOR/ignoreCancelled；`signals/SimpleSignalsPlugin.kt:89-92` 实际接线。
5. `Decorations/build.gradle:53-60` 已有 depend JavaRailways，启动枚举可沿用该模式。

**必须如实处理的边界：**

- 仓库没有公开 WorldReadyEvent/WorldLifecycleService/isRegistered。基本渲染/恢复可直接复用上述 Bukkit 事件，无需新增 service 或导入私有 WorldManager。
- MONITOR 只表示在宿主 NORMAL 尝试之后：`WorldManager.kt:198-208` 遇损坏宿主存档会记录错误并返回，Bukkit 世界仍存在；此时 public model create 明确抛 IllegalStateException（`api/internal/DefaultModelPresentationService.kt:78-82`）。报告该 world 不可用并保留 Decorations 文件，不能把事件当成成功，也不使用无关 infrastructure API 作探针。
- 双方 unload 都在 MONITOR，不能依赖同 priority 内顺序。宿主撤销 exact binding，Decorations 撤销自身 runtime、拒绝晚结果发布并 close 本地 handles；取消的 unload 保留状态。
- 异步生成跨 unload/reload 完成时，核对自己捕获的 exact world/runtime 身份，防止把旧结果装进同 UUID 新世界。无需延时猜测、轮询或自动重试。

### 3. JS：复用 Graal 运行库，适配器由 Decorations 持有

**实际存在：**

- `BukkitPlugin/build.gradle:98-99` 使用 GraalVM 24.2.2；`:218,225-226` 合并 service files 并排除 POM-only 聚合项。
- `host/behavior/TrainBehaviorRuntime.kt:33-50` 耦合 TrainBehaviorScript/TrainBehaviorApi，位于非 api 包；它不是附属插件脚本 API，不能导入。
- `signals/signalpack/SignalLogicRuntime.kt:20-66,89-113` 展示附属插件自主拥有 Engine/Source/Context/close、只暴露 Export 桥、禁用 host class lookup/IO/线程/进程的模式。该实现不属于公共能力，Decorations 不依赖 SimpleSignals。
- `SimpleSignals/build.gradle:31-32,100-103`：Gradle 使用 polyglot/js-community 解析依赖；Paper libraries 必须列 concrete polyglot、js-language、truffle-runtime JAR。js-community 是 POM-only，不能填入 Paper JAR libraries。规范证据：`.trellis/spec/simple-signals/backend/index.md:455-468`。
- `Decorations/build.gradle:26-42,53-72` 当前无 Graal 自有依赖/descriptor libraries，普通 JAR 隔离 gate 为 `:74-100`。Kotlin/serialization 继续由 JavaRailways 提供，不声明重复私有 libraries。

**最小建议（新实现，不是现成 API）：**

Decorations-owned WireScriptRuntime 接收捕获 source 与两个 immutable coordinate DTO，生成位置/旋转/缩放/外观，最终构造现有 ModelDefinition。JS 不取得 Bukkit world/entity，不改变宿主保存的接触线基准几何；未来受电弓查询不依赖 JS 任意输出。worker 串行拥有 Context/Engine，只在创建、修改和恢复时运行，结果绑定 world generation/revision。依照已存在附属模式声明同版 concrete Graal libraries，测试 descriptor 和 JAR 不复制 owner classes。

已有 SignalLogicRuntime 未提供 deadline/statement limit，sandbox 不等于无限循环不会卡 worker。线网生成的执行预算、取消和关闭应作为具体实施检查，不声称仓库已提供通用受限脚本执行 API。

### 4. 编辑、撤销、配置 UI 和 addon 存档

**可直接消费：**

- `api/operation/PlayerOperationService.java:9-26`：forward change 成功后 record 到宿主全局 undo/redo；`UndoableOperation.java:9-18` 提供 description/异步 undo/redo。用 Decorations 自己的不可变前后定义与同一保存/发布入口实现，不能另建历史栈。
- `api/model/ModelPresentationService.java:18-30`：pick(owner, worldId, ModelRay) 与 createEditorHighlight；前提是配置 selectionBoxes。pick 返回 objectId/revision，适合精确选中。
- `api/editor/EditorTextService.java:9-21`：viewer-owner 创建玩家私有临时标记，closeOwner 可观察清理；EditorMarkerGlyph/Labels 提供现有标记语义。
- `api/wand/WandModeSwitch.java:13-32`：公开 F 键路由；插件仍负责自己的状态/PDC/权限/listener。
- Paper 公开 Dialog/ActionButton/DialogInput 可直接使用，`signals/authoring/WandDialogs.kt:3-28,48-67` 是模式参考；该 internal object 不能跨插件复用。

**ConfigUI 不能误当成完整已发布服务：**

`api/wand/config/ConfigUI.kt:19-59,125-165` 和 ConfigKey/ConfigGroup/PlayerConfigSession/WandConfigItemImpl 值合同确实存在，但 service registry 无 ConfigUI，也无公开 factory/dialog-opening 入口。现有 `bukkit.ui.config.ConfigUIRegistry` 和 `bukkit.ui.dialog.DialogRenderer` 由 `host/tool/RailWand.kt:627-628` private 构造，后者还依赖私有 PlatformDispatcher。新 AGENTS 禁止未经同意导入这些实现。首版少量字段可直接使用 Paper 公开 Dialog API，不复制通用 registry/renderer；此研究不提出新 host UI service。

**存档 ownership：**

- `decorations/DecorationsPlugin.kt:32-74` 只有 display config、style bundle 和内存 styles，没有独立世界装饰 store。
- `signals/persistence/SimpleSignalsWorldDefinitionStore.kt:35-71,75-118,159-177` 提供独立插件 dataFolder/worlds 按 UUID 保存定义、worker 准备编码/staging 写、有限提交的模式。该 store 是 internal，只借鉴，不导入。
- 线网/柱体应作为 Decorations 独立持久化边界，只保存稳定 ID、宿主几何/获批准的挂点引用、style/script/model 身份和摆放，实体为可重建结果。无需改 Core snapshot、列车 render extension 或增加 Basic 资源。
- 缺文件与坏文件区分；坏文件保留和报告，不能覆盖为空。检查针对真实几何/公开值构造/引用错误，不扩展名字清洗或添加旧格式路径。
- 已读 `.trellis/spec/javarailways/shared/versioning.md:7-33` 与 `ai_tasks/persistence_schema_evolution_rules.md`：新独立格式约定初始 schema 1，未发布开发修订保持 current；没有旧兼容基线，不新增 reader/migration，不改既有 display payload schema。

### 5. 最小建议 affected-file boundary

- `Decorations/build.gradle`：Graal 库/descriptor、保留普通 JAR 隔离；DTO 如需生成 serializer 再加对应编译插件，不打入 runtime。
- `DecorationsPlugin.kt`、既有 `display/DecorationsCommand.kt`：公开 service 获取、新命令/工具路由、世界 lifecycle 与关闭；旧 display 行为保持。
- Decorations-owned wire 相关代码：定义/codec/store、捕获 assets、JS adapter、world model binding、编辑会话/Paper Dialog/UndoableOperation，按具体责任拆分。
- bundled 默认 JS、柱 YAML、低面数杆资源引用与实际客户端资源资产；模型 YAML 使用公开 `api/model/asset/ModelAssetYamlCompiler.kt:24-28`，捕获文本由 Decorations 提供，不重复实现 YAML 树解析器。编译结果 `:145-149` 含 immutable definition/default/variants/placement。
- 对应 Decorations tests/README/schema/examples 和最小 Decorations spec 更新；基本路径不需要 Core/Basic/BukkitPlugin production 改动。

### Related specs

`AGENTS.md`；`.trellis/workflow.md`；`.trellis/spec/decorations/backend/index.md`；`.trellis/spec/bukkit-plugin/backend/{index,lifecycle-and-threading,model-presentation-api,interaction-render-persistence,wand-config}.md`；`.trellis/spec/simple-signals/backend/index.md`；`.trellis/spec/javarailways/shared/versioning.md`；`ai_tasks/persistence_schema_evolution_rules.md`。

### External references / versions

未访问外部文档；以本 worktree 源码为依据。仓库目标 Paper API 1.21.11、JVM 25、GraalVM 24.2.2，不声称上游最新或实际部署版本。

## Caveats / Not Found

- 未实现、测试或运行服务器/客户端；没有 Git 操作。此文件不是验收证据。
- 挂点 UX 待用户选择，不能默认柱挂点或自由坐标。
- 宿主不公开一般脚本运行时、ConfigUI service/factory、definition replacement、任意实体 metadata 或 per-part bounds/viewRange。
- 实施检查：资源模型实际交付、长跨度观众、无限循环脚本的预算/关闭、两种后端的真实视觉和清理；不预先增加服务、限制或兼容路径。

# Core API · 线程、Tick、插件扩展和生命周期

- **现有边界。** `threading.host` 明确供平台宿主注册线程判定。普通插件使用只读线程识别和订阅能力。
- **待审。** `World.tickManager` 同时能注册任务和驱动循环、排空提交队列。扩展数据公开了注册、查找、持久化和容器写入。逐一核实公开签名中的调用者权限，尤其是 `ExtensionDataContainer.extensionData`。

[总目录](../core-api-inventory.md) · [首轮调用链审查](../core-api-review.md)

## api.threading

### ThreadContext

当前扫描未找到模块外直接引用。

- `enum class ThreadContext` · The execution context recognized by \[ThreadGuard\]. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadContext.kt#L9)
- `MAIN_THREAD` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadContext.kt#L10)
- `ASYNC_TICK_WORKER` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadContext.kt#L11)
- `UNKNOWN_BACKGROUND` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadContext.kt#L12)

### ThreadGuard

模块外直接引用。Basic、BukkitPlugin、SimpleSignals。[Basic/RailCurveFactory](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/curve/RailCurveFactory.kt#L8) · [BukkitPlugin/TrainExtension](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/train/TrainExtension.kt#L18) · [SimpleSignals/CurrentRouteRecording](../../../../../SimpleSignals/src/main/kotlin/work/art1st/javarailways/simplesignals/authoring/CurrentRouteRecording.kt#L4)

- `object ThreadGuard` · Fail-fast checks for JavaRailways thread-ownership contracts. · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L16)
- `fun isMainThread(): Boolean` · Returns whether the caller is in the registered platform owner context. · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L18)
- `fun isAsyncTickThread(): Boolean` · Returns whether the caller is executing the Core asynchronous physics-tick phase. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L21)
- `fun currentContext(): ThreadContext` · Returns a diagnostic classification of the calling thread. · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L24)
- `fun ensureMainThread(operation: String)` · Fails with \[IllegalStateException\] unless the caller is in the main/simulation context. · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L31)
- `fun ensureOffMainThread(operation: String)` · Fails with \[IllegalStateException\] when the caller is in the main/simulation context. · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L38)
- `fun ensureAsyncTickThread(operation: String)` · Fails with \[IllegalStateException\] unless the caller is in the Core async-tick context. · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/ThreadGuard.kt#L45)

## api.threading.host

### ThreadGuardHost

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L82)

- `object ThreadGuardHost` · 第一方 · 现有宿主契约 · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/host/ThreadGuardHost.kt#L11)
- `fun registerPlatformBridge(bridge: ThreadGuardPlatformBridge): ThreadGuardRegistration` · 第一方 · 现有宿主契约 · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/host/ThreadGuardHost.kt#L19)

### ThreadGuardPlatformBridge

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitThreadGuardBridge](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/util/BukkitThreadGuardBridge.kt#L7)

- `interface ThreadGuardPlatformBridge` · 第一方 · 现有宿主契约 · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/host/ThreadGuardPlatformBridge.kt#L11)
- `fun isMainThread(): Boolean` · 第一方 · 现有宿主契约 · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/host/ThreadGuardPlatformBridge.kt#L13)

### ThreadGuardRegistration

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L83)

- `interface ThreadGuardRegistration : AutoCloseable` · 第一方 · 现有宿主契约 · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/host/ThreadGuardRegistration.kt#L9)
- `override fun close()` · 第一方 · 现有宿主契约 · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/threading/host/ThreadGuardRegistration.kt#L11)

## api.util

### Destroyable

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailArcVisualSegment](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailArcVisualSegment.kt#L60)

- `interface Destroyable` · Explicit resource retirement. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L6)
- `fun destroy(): CompletionStage<Void>` · Repeated calls return the same outcome. · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destroyable.kt#L8)

### Destruction

模块外直接引用。Basic、BukkitPlugin。[Basic/OperationalSpeedLimitSignal](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/rail/OperationalSpeedLimitSignal.kt#L5) · [BukkitPlugin/RailArcVisualSegment](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailArcVisualSegment.kt#L5)

- `class Destruction` · Retains a single cleanup result, publishing it before invoking potentially reentrant cleanup. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L7)
- `constructor()` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L7)
- `@Synchronized fun run(cleanup: () -> CompletionStage<Void>): CompletionStage<Void>` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L11)

### DestructionSteps

模块外直接引用。BukkitPlugin、BukkitPluginDev。[BukkitPlugin/DefaultModelPresentationService](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/api/internal/DefaultModelPresentationService.kt#L23) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L4)

- `class DestructionSteps` · Starts every independent cleanup, preserving all failures without blocking an execution owner. · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L28)
- `constructor()` · [28](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L28)
- `fun action(cleanup: () -> Unit)` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L31)
- `fun await(cleanup: () -> CompletionStage<Void>)` · [36](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L36)
- `fun finish(): CompletionStage<Void>` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/Destruction.kt#L44)

## api.util.annotation

### AsyncEventApi

模块外直接引用。Basic。[Basic/PreparedFormationAdmission](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/infrastructure/admission/PreparedFormationAdmission.kt#L104)

- `@RequiresOptIn( level = RequiresOptIn.Level.ERROR, message = "This event is dispatched on an asynchronous physics worker. The listener must be thread-safe." ) @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION) @Retention(AnnotationRetention.BINARY) annotation class AsyncEventApi` · Marks events dispatched synchronously on a physics worker rather than on the platform thread. · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/AsyncEventApi.kt#L10)
- `constructor()` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/AsyncEventApi.kt#L10)

### Concurrent

当前扫描未找到模块外直接引用。

- `@RequiresOptIn() @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.PROPERTY) @Retention(AnnotationRetention.BINARY) annotation class Concurrent()` · Marks an API whose caller must account for concurrent execution and publication semantics. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/Concurrent.kt#L7)
- `constructor()` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/Concurrent.kt#L7)

### Heavy

模块外直接引用。Basic、BukkitPlugin、BukkitPluginDev、SimpleATO。[Basic/RailGradeBounds](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/ato/RailGradeBounds.kt#L8) · [BukkitPlugin/RailWorldFactory](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/RailWorldFactory.kt#L32) · [BukkitPluginDev/PhysTestCommand](../../../../../BukkitPluginDev/src/main/kotlin/work/art1st/javarailways/bukkit/tests/PhysTestCommand.kt#L36)

- `@RequiresOptIn( level = RequiresOptIn.Level.ERROR, message = "This method has high performance cost. Do not use this in functions called by tick()." ) @Retention(AnnotationRetention.BINARY) annotation class Heavy` · Marks an operation too expensive for a per-tick hot path without explicit review. · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/Heavy.kt#L9)
- `constructor()` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/Heavy.kt#L9)

### MainThread

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/TrainOperation](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/api/operation/TrainOperation.kt#L3) · [BukkitPlugin/BukkitRenderable](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/BukkitRenderable.kt#L8) · [SimpleATO/RouteAuthorityAdmissionClient](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/admission/RouteAuthorityAdmissionClient.kt#L14)

- `@Target( AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.FIELD, AnnotationTarget.PROPERTY, AnnotationTarget.CONSTRUCTOR, AnnotationTarget.LOCAL_VARIABLE, AnnotationTarget.VALUE_PARAMETER, ) @Retention(AnnotationRetention.BINARY) annotation class MainThread()` · Declares that a platform main thread must own the annotated operation. · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/MainThread.kt#L20)
- `constructor()` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/MainThread.kt#L20)

### Pure

当前扫描未找到模块外直接引用。

- `@Target(AnnotationTarget.FUNCTION) @Retention(AnnotationRetention.BINARY) annotation class Pure()` · Indicates that a function is intended to be free of externally visible side effects. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/Pure.kt#L6)
- `constructor()` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/annotation/Pure.kt#L6)

## api.util.exception

### CorruptedDataException

当前扫描未找到模块外直接引用。

- `class CorruptedDataException(val data: Loads<*, *>) : Exception()` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/exception/CorruptedDataException.kt#L5)
- `constructor(val data: Loads<*, *>)` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/exception/CorruptedDataException.kt#L5)
- `val data: Loads<*, *>` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/exception/CorruptedDataException.kt#L5)

## api.util.plugin

### Extendable

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailArcVisualSegment](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailArcVisualSegment.kt#L16)

- `interface Extendable<ExtensionDataBase>` · 扩展数据由宿主在创建时通过 \[registerExtensionData\] 按 \[PluginRegistry\] 中注册的 \[Plugin\] 写入。 · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)
- `@ExtensionData fun <T : ExtensionDataBase> getExtensionDataOrNull(plugin: Plugin) : T?` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L8)
- `@ExtensionData fun <T : ExtensionDataBase> requireExtensionData(plugin: Plugin) : T` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L11)
- `fun <T : ExtensionDataBase> registerExtensionData(plugin: Plugin, data: T)` · 将某 \[Plugin\] 对应的扩展数据挂到当前宿主上（与 \[PluginRegistry.register\] 的 identifier 对齐）。 · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L16)
- `fun forEachExtensionData(action: (ExtensionDataBase) -> Unit)` · Invokes \[action\] once for every registered, non-null extension slot in identifier order. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L21)

### Extension

当前扫描未找到模块外直接引用。

- `interface Extension<T>` · Lifecycle contract for data attached to a JavaRailways host object. · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extension.kt#L8)
- `fun initialize(host: T, savedExtensionData: Map<String, SerializableExtensionData>)` · Attach this extension to \[host\] and restore extension-owned data. · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extension.kt#L15)
- `fun save(): Pair<String, SerializableExtensionData>?` · Return a stable extension ID and serializable snapshot, or `null` when this extension has no persistent state. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extension.kt#L21)

### ExtensionData

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/BasicWorldDataAccessors](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/BasicWorldDataAccessors.kt#L4) · [BukkitPlugin/BukkitWorldData](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/BukkitWorldData.kt#L6) · [SimpleATO/SimpleATOWorldData](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOWorldData.kt#L9)

- `@RequiresOptIn("Use a wrapper to wrap access to extension data for type safety.", level = RequiresOptIn.Level.ERROR) @Target(AnnotationTarget.FUNCTION) @Retention(AnnotationRetention.BINARY) annotation class ExtensionData` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionData.kt#L6)
- `constructor()` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionData.kt#L6)

### ExtensionDataContainer

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailArcVisualSegment](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailArcVisualSegment.kt#L18)

继承的 Core 公共成员。[Extendable](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Extendable.kt#L6)（`forEachExtensionData`, `getExtensionDataOrNull`, `registerExtensionData`, `requireExtensionData`）

- `class ExtensionDataContainer<Base> : Extendable<Base>` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L3)
- `constructor()` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L3)
- `val extensionData: MutableList<Base?>` · 内部 · 公开可变槽位可绕过注册、替换与遍历契约 · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L4)
- `@ExtensionData @Suppress("UNCHECKED_CAST") override fun <T : Base> getExtensionDataOrNull(plugin: Plugin) : T?` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L14)
- `@ExtensionData override fun <T : Base> requireExtensionData(plugin: Plugin) : T` · [20](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L20)
- `override fun <T : Base> registerExtensionData(plugin: Plugin, data: T)` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L40)
- `override fun forEachExtensionData(action: (Base) -> Unit)` · [44](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataContainer.kt#L44)

### ExtensionDataMapSerializer

当前扫描未找到模块外直接引用。

- `object ExtensionDataMapSerializer : KSerializer<Map<String, SerializableExtensionData>> by MapSerializer(String.serializer(), ExtensionDataTypeRegistry.global.serializer)` · Map-bound codec, independent of polymorphic curve/config discriminator conventions. · [112](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L112)

### ExtensionDataTypeRegistry

模块外直接引用。BukkitPlugin。[BukkitPlugin/BukkitExtensionDataSerializers](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/train/BukkitExtensionDataSerializers.kt#L3)

- `class ExtensionDataTypeRegistry` · Explicit startup registrations for persisted extension payloads; never discovers JVM classes. · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L27)
- `constructor()` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L27)
- `@Synchronized fun <T : SerializableExtensionData> register( typeId: String, schemaVersion: Int, payloadClass: KClass<T>, serializer: KSerializer<T> )` · Binds a stable namespaced ID to an exact class and its explicitly supplied current serializer. · [45](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L45)
- `val serializer: KSerializer<SerializableExtensionData>` · Strict JSON envelope codec; unknown IDs, classes and versions fail before payload decoding. · [68](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L68)
- `companion object` · [105](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L105)
- `val global` · Shared startup registry used by Core's persisted train, car and bogie extension maps. · [107](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/ExtensionDataTypeRegistry.kt#L107)

### Plugin

模块外直接引用。Basic、BukkitPlugin、SimpleATO。[Basic/BasicPlugin](../../../../../Basic/src/main/java/work/art1st/javarailways/basic/BasicPlugin.kt#L3) · [BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L77) · [SimpleATO/SimpleATOPlugin](../../../../../SimpleATO/src/main/kotlin/work/art1st/javarailways/simpleato/SimpleATOPlugin.kt#L3)

- `interface Plugin` · Identifies one extension namespace in an \[ExtensionDataContainer\]. · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Plugin.kt#L11)
- `var identifier: Int` · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/Plugin.kt#L12)

### PluginRegistry

模块外直接引用。BukkitPlugin、SimpleATOBukkit。[BukkitPlugin/BukkitPlugin](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/BukkitPlugin.kt#L78) · [SimpleATOBukkit/SimpleATOBukkitModule](../../../../../SimpleATOBukkit/src/main/kotlin/work/art1st/javarailways/simpleatobukkit/SimpleATOBukkitModule.kt#L3)

- `object PluginRegistry` · Registers extension namespaces before creating hosts such as physics worlds. · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/PluginRegistry.kt#L7)
- `val plugins: List<Plugin>` · Active owners in slot order. · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/PluginRegistry.kt#L13)
- `@Synchronized fun register(plugin: Plugin)` · Registers one extension namespace per plugin implementation name. · [21](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/PluginRegistry.kt#L21)
- `@Synchronized fun unregister(owner: Plugin)` · Releases this exact owner after its extension hosts have stopped. · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/PluginRegistry.kt#L38)

### SerializableExtensionData

模块外直接引用。BukkitPlugin。[BukkitPlugin/RailExtension](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/extension/rail/RailExtension.kt#L31)

- `@Serializable abstract class SerializableExtensionData` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/SerializableExtensionData.kt#L6)
- `constructor()` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/plugin/SerializableExtensionData.kt#L6)

## api.util.tick

### AsyncTickObjectMetrics

当前扫描未找到模块外直接引用。

- `data class AsyncTickObjectMetrics( val category: String, val id: String, val samples: Int, val lastNanos: Long, val avg20Nanos: Double, val avg100Nanos: Double, val max100Nanos: Long )` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L3)
- `constructor( val category: String, val id: String, val samples: Int, val lastNanos: Long, val avg20Nanos: Double, val avg100Nanos: Double, val max100Nanos: Long )` · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L3)
- `val category: String` · [4](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L4)
- `val id: String` · [5](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L5)
- `val samples: Int` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L6)
- `val lastNanos: Long` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L7)
- `val avg20Nanos: Double` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L8)
- `val avg100Nanos: Double` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L9)
- `val max100Nanos: Long` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L10)

### AsyncTickPhaseMetrics

当前扫描未找到模块外直接引用。

- `data class AsyncTickPhaseMetrics( val tickIndex: Long, val deltaMillis: Double, val objectCount: Int, val wallTimeNanos: Long, val totalObjectNanos: Long, val errorCount: Int )` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L13)
- `constructor( val tickIndex: Long, val deltaMillis: Double, val objectCount: Int, val wallTimeNanos: Long, val totalObjectNanos: Long, val errorCount: Int )` · [13](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L13)
- `val tickIndex: Long` · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L14)
- `val deltaMillis: Double` · [15](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L15)
- `val objectCount: Int` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L16)
- `val wallTimeNanos: Long` · [17](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L17)
- `val totalObjectNanos: Long` · [18](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L18)
- `val errorCount: Int` · [19](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L19)

### MainThreadTickMetrics

当前扫描未找到模块外直接引用。

- `data class MainThreadTickMetrics( val tickIndex: Long, val computeNanos: Long, val blockedWaitAsyncNanos: Long, val totalImpactNanos: Long, val phaseBreakdownNanos: Map<String, Long> )` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L30)
- `constructor( val tickIndex: Long, val computeNanos: Long, val blockedWaitAsyncNanos: Long, val totalImpactNanos: Long, val phaseBreakdownNanos: Map<String, Long> )` · [30](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L30)
- `val tickIndex: Long` · [31](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L31)
- `val computeNanos: Long` · [32](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L32)
- `val blockedWaitAsyncNanos: Long` · [33](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L33)
- `val totalImpactNanos: Long` · [34](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L34)
- `val phaseBreakdownNanos: Map<String, Long>` · [35](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L35)

### Synchronizable

模块外直接引用。BukkitPlugin。[BukkitPlugin/CarBehaviorClock](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehaviorClock.kt#L6)

- `interface Synchronizable` · 第一方候选 · 平台提交接口；Train 不应继承 · [3](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L3)
- `fun commit()` · 同步地更新信息 · 调用 [BukkitPlugin/WorldManager](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/logic/WorldManager.kt#L656) · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/Synchronizable.kt#L7)

### TickBatchPreparing

模块外直接引用。BukkitPlugin。[BukkitPlugin/CarBehaviorClock](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehaviorClock.kt#L8)

继承的 Core 公共成员。[TickingObject](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickingObject.kt#L6)（`tick`）

- `interface TickBatchPreparing : TickingObject` · A registered \[TickingObject\] whose work must be captured before workers are submitted. · [12](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickBatchPreparing.kt#L12)
- `fun prepareTick()` · Captures this object's pending work on the owner before any worker in the batch starts. · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickBatchPreparing.kt#L14)

### TickCommitMailboxMetrics

当前扫描未找到模块外直接引用。

- `data class TickCommitMailboxMetrics( val size: Int, val capacity: Int, val peakSize: Int, val coalescedRequests: Long, val droppedCapacityRequests: Long )` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L22)
- `constructor( val size: Int, val capacity: Int, val peakSize: Int, val coalescedRequests: Long, val droppedCapacityRequests: Long )` · [22](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L22)
- `val size: Int` · [23](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L23)
- `val capacity: Int` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L24)
- `val peakSize: Int` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L25)
- `val coalescedRequests: Long` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L26)
- `val droppedCapacityRequests: Long` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L27)

### TickManager

模块外直接引用。BukkitPlugin。[BukkitPlugin/CarBehaviorClock](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/behavior/CarBehaviorClock.kt#L7)

- `interface TickManager` · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L6)
- `fun register(obj: TickingObject)` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L7)
- `fun unregister(obj: TickingObject)` · [8](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L8)
- `fun preTick(currentTimeMs: Long)` · [9](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L9)
- `fun postTick()` · [10](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L10)
- `fun <T> scheduleMainThreadPostTickTask(task: Callable<T>): Future<T>` · [11](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L11)
- `fun drainPendingCommits(limit: Int = Int.MAX_VALUE): List<Synchronizable>` · Drains platform commit requests without executing their side effects on the simulation path. · [14](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L14)
- `fun pendingCommitMetrics(): TickCommitMailboxMetrics` · [16](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L16)
- `fun latestAsyncPhaseMetrics(): AsyncTickPhaseMetrics?` · [24](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L24)
- `fun latestMainThreadTickMetrics(): MainThreadTickMetrics?` · [25](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L25)
- `fun asyncObjectMetrics(category: String, id: String): AsyncTickObjectMetrics?` · [26](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L26)
- `fun topAsyncObjectMetrics(limit: Int): List<AsyncTickObjectMetrics>` · [27](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickManager.kt#L27)

### TickProfiled

当前扫描未找到模块外直接引用。

- `interface TickProfiled` · [38](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L38)
- `val profileCategory: String` · [39](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L39)
- `val profileId: String` · [40](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickMetrics.kt#L40)

### TickingObject

模块外直接引用。BukkitPlugin。[BukkitPlugin/Animation](../../../../../BukkitPlugin/src/main/java/work/art1st/javarailways/bukkit/render/Animation.kt#L12)

- `interface TickingObject` · Object registered into world ticking manager. · [6](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickingObject.kt#L6)
- `fun tick(deltaT: Double)` · [7](../../../../../Core/src/main/java/work/art1st/javarailways/core/api/util/tick/TickingObject.kt#L7)

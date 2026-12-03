# Core 逐项接口清单

基线为 `codex/railway-api-boundaries@e4dd73a7`。清单按组件列出类型、构造器、属性、函数、枚举项及可供子类使用的 protected 声明。每行可跳到对应源码，重载各占一行。类型小节还列出继承得到的 Core 公共成员，例如 `Train` 继承的 `commit()`。

首轮可以直接从 [World](core-api/infrastructure-world.md#world)、[TopologyEditRequest](core-api/infrastructure-world.md#topologyeditrequest)、[Rail](core-api/rail.md#rail)、[RailView](core-api/rail.md#railview)、[Train](core-api/train.md#train) 和 [TrainController](core-api/train.md#traincontroller) 开始。

| 组件 | 声明数 | 审查重点 |
| --- | ---: | --- |
| [世界与基础设施](core-api/infrastructure-world.md) | 168 | 普通改轨、资源协调、帧间操作及世界发布 |
| [轨道、几何与拓扑](core-api/rail.md) | 202 | 方向、里程、曲线、道岔、占用与拓扑 |
| [列车与控制器](core-api/train.md) | 180 | 观察、摆位、主动控制、构成和异常 |
| [事件与渲染](core-api/events-render.md) | 182 | 世界与逐车回调、通知权限、渲染读写 |
| [线程、Tick、插件扩展和生命周期](core-api/host.md) | 124 | 线程桥接、Tick 驱动、扩展数据与销毁 |
| [第一方实现协作与公开签名泄漏](core-api/implementation-used.md) | 533 | 例如 CoreWorld、CoreTrain、PhysicsCoordinator、PreparedRailCreationBatch |
| [未确认用途的实现层可见声明](core-api/implementation-unconfirmed.md) | 203 | 核对推断类型及间接暴露 |

## 如何核对

- 共覆盖 `core.api.*` 的 856 条源码声明和实现包的 736 条源码可见声明。使用 Kotlin PSI 提取。部分条目附有源码 KDoc 摘要。签名保留源码写法。可检索 `getRailLocationAt`、`setController` 等方法名。Kotlin 属性对应的 JVM getter/setter、编译器生成的 data/enum 方法和桥接方法按其所属声明读取。外部依赖的类型和方法随签名可查。
- `core.api.*` 表示现有 API 候选面。清单里明确标注的公开、简化、第一方或内部是**审查建议**。`threading.host` 有现行宿主契约。尚未填写建议的声明待逐项审查。
- 调用证据来自仓库内 Core 以外的生产源码。类型的显式引用和成员的调用例分开显示。类型 import 只能证明该文件接触过该类型。引用样例按模块给链接。扩展、推断类型、星号导入及仓库外插件无法据此完成全面调用分析。
- 建议的行为和需要决定的公开权限见[首轮调用链审查](core-api-review.md)。现有稳定性承诺以源码、发布记录及[Core API 边界规范](../../../spec/javarailways/core/api-boundaries.md)为依据。

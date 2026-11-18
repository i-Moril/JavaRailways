# Package work.art1st.javarailways.simpleato.api.ato

SimpleATO 安全参数、控制器基类、控制输入及世界级 Stall 协调。子类可通过 `plan` 提供运行速度需求，也可通过 `motionControlFrame` 替换整份控制输入，包括运行目标、ATP 目标、坡度和输入不可用的原因。

控制器可在物理 worker 内通过 `captureControllerStateForPublication` 准备本步不可变结果。世界帧提交后，才可读取与该步物理快照配对的控制器状态。

# Package work.art1st.javarailways.simpleato.api.constraint

按来源标识的速度、停车、跟车和移动授权约束。

# Package work.art1st.javarailways.simpleato.api.atp

ATP 防护目标与判定值，以及查询列车 ATP 干预状态和请求确认的接口。

# Package work.art1st.javarailways.simpleato.api.mission

从稳定 WayPoint 引用解析、按 revision 提交并在 physics Tick 边界激活的不可变 ATO Mission 契约。

# Package work.art1st.javarailways.simpleato.api.route

SimpleATO跨限制与资源检查共用的常量大小冻结路线绑定，以及独立信号插件安装中立寻路限制时使用的namespaced source binding。冻结绑定只携带路线身份、路线revision、拓扑revision和总长度；完整有序traversal仍由host持有。寻路source在搜索前编译一次，不在Dijkstra扩展中执行。

# Package work.art1st.javarailways.simpleato.api.line

SimpleATO拥有的运营线路身份、上下行站序、revisioned world-local store与基于Basic通用最短路能力的线路编译结果。
Station与Destination由同world的SimpleATO canonical stores提供；Basic只接收显式WayPoint和方向执行通用寻路。

# Package work.art1st.javarailways.simpleato.api.destination

SimpleATO拥有的stable directed Destination、普通/StationBerth/DepotStablingPoint角色，以及原子维护Basic WayPoint和SimpleATO Depot/Station投影的world service。

# Package work.art1st.javarailways.simpleato.api.station

SimpleATO拥有的Station聚合、被动StationBerth RailObject、StationCall/DwellPlan、主线程解析和不可变停站通知。

# Package work.art1st.javarailways.simpleato.api.depot

SimpleATO拥有的Depot/StablingPoint定义、只读候选列车事实、任务单元归属与结构操作保护。车辆事实来自Core及宿主配置，不设独立车辆库存登记；重置位置由时刻表initialPositions定义。

# Package work.art1st.javarailways.simpleato.api.inspection

外部信号系统注册不可变`InspectionSource`；host在选定production route后把exact train/`RouteSnapshot`交给binding provider，插件返回该路线的完整资源检查声明，不自行猜测路线。每份新binding先执行一次完整snapshot baseline；此后只有完整active声明集合变化或其中声明dirty时才调用，且每次向插件提供完整active集合。声明包含稳定身份、具体轨道/方向、路线内触发位置和提前检查时间；SimpleATO按当前速度、加速度与最高速度换算激活距离，并负责动态制动距离、激活状态和共享perception。

# Package work.art1st.javarailways.simpleato.api.restriction

外部信号系统按列车发布的 namespaced、revisioned、冻结路线绑定限制。限制只能收紧 Basic 已有的速度、停车和移动授权约束；空的新 revision 用于显式撤销该来源的限制。

# Package work.art1st.javarailways.simpleato.api.signal

独立 Java/Kotlin 信号系统的同步 railway-epoch callback、静态监测区 source binding 与不可变输入/结果。结果还可把变化的声明ID传给同source ID的inspection binding；空 epoch result 表示没有限制或声明变化，撤销仍须发布更高 revision 的空限制 snapshot。

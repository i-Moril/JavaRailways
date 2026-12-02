# Decorations backend

适用于独立 Decorations Gradle 模块。公开宿主 API 在 `work.art1st.javarailways.bukkit.api.model.extension`；禁止链接 host config/model/render 私有实现。

CURRENT：Decorations hard-depend JavaRailways，soft-depend SimpleDisplays。普通 JAR 不打入宿主、SimpleDisplays API、Kotlin/serialization/YAML/Graal runtime。`verifyPluginJar` 检查 descriptor 与 owner class 边界。包含列车 display 和独立接触网装饰，不迁移 vehicle collision platform 或普通 item_display pantograph。

## 自由坐标接触网（CURRENT）

`wire/WireWorldCodec` 的独立未发布文档使用初始 `schemaVersion: 1`，路径为
`plugins/Decorations/worlds/<world UUID>.json`。只保存 worldId、spans 的 id/script/start/end 和 poles 的
id/model/position/yawDegrees，不保存展示实体、生成几何、轨道或柱体挂点引用。每个坐标为世界格数；
yaw 为绕世界 +Y 的角度。字段严格完整，未知版本/字段、非有限坐标、同类重复 ID 拒绝；不存在文档表示空，
损坏或不可读文档报错并保留。save 用同目录临时文件和原子替换，先确认原文档可读，不写入损坏源。
Codec 复用公开 `Json.Default`；字段由手工 JSON tree 与严格 decoder 管理，不调用跨插件 Kotlin
`Function1` 的 Json builder。SimpleDisplays 的 Kotlin library 与宿主 serialization 可来自不同 classloader，
即便字节相同也不能把该 callback 传给宿主。独立 classloader fixture 必须覆盖真实 codec/store。
临时连续铺设 wand 通过此 store 保存新增跨段；没有完整编辑 GUI、修改或撤销。

启用时独立 worker 安装缺失的 `wires/scripts/default.js`、`wires/poles/default.yml`，捕获目录中的
UTF-8 普通文件；文件名去后缀为资源 ID。柱体复用公开 `api.model.asset.ModelAssetYamlCompiler`
的 MODELS 模式和 defaultScenes。脚本由插件自有 Graal 24.2.2 执行，plugin.yml 声明具体 JAR libraries，
不借宿主私有脚本运行器或实体实现。每次生成是全新 realm，只有冻结的 start/end 数字对象；
`generate(start,end)` 同步返回 item position/quaternion/scale/appearance，pose 为世界坐标。
没有每 tick JS，JS 也不改存档坐标。活动 Context 在独立生命周期锁外执行和取消。

默认杆资源为独立客户端覆盖包的 `javarailways:wire_rod`：中心在原点，+Y 长 1 格、X/Z 宽 1/16 格。
脚本按目标直径换算横向 scale，按段长换算 Y，以中点定位、四元数转向。接触线保持 start/end 直线；
承力索采用抛物线下垂和弦误差细分，吊弦对应承力索顶点。每个 item 叶由公开 ModelPresentationService
分配一个句柄，以其实际世界中心为 root、局部 pose 为 identity，避免整跨观众范围只跟随一端。
柱体单独模型、自由位置和 yaw；不得把 selectionBoxes 当作客户端裁剪边界。

已加载世界和后续 WorldLoad 均安装；accepted WorldUnload、替换和 disable 先退休 token 再清理。
相同 UUID 的旧 World 实例、旧任务结果不能影响新实例。初始加载 create/submit 失败关闭该世界所有已取得的句柄；
宿主未注册世界时公开 create 拒绝并诊断，不私查 WorldManager、不轮询重试。disable 取消活动 guest，
owned worker 最后调用并异步观察 closeOwner，不能在 region/event 线程 join。
接触网失败不阻断原有 display provider。游戏内外观、视距裁剪和客户端帧时间需单独验收。

### 临时连续铺设 wand（CURRENT）

Decorations 的 `WireWandCommand` 负责临时选点与连续铺设状态，复用现有 `WireWorldRuntime.createSpan`。
`/decorations wand wire` 发放带 `wire_wand` BYTE 标记的 BLAZE_ROD，权限 `decorations.wire-wand` 默认 OP。
仅主手标记物品处理交互；普通物品不受影响。右键方块首次记录起点，再次右键提交 default 跨段。
创建与保存成功后，用该终点建立新的选点状态，后续右键从此处继续；例如依次点击 A/B/C 形成 A→B、B→C。
失败保留原起点并解除在途标记，允许重新右键重试；在途重复右键不得再次提交。

铺设右键只读取事件自带的 `interactionPoint` 和 clickedBlock/blockFace，选取点击面与背面之间的中间平面，
再取该平面与两侧面的竖直交线中较近的一根。NORTH/SOUTH 面固定 `z=block.z+0.5`，X 取较近的方块边界；
EAST/WEST 面固定 `x=block.x+0.5`，Z 取较近边界。沿被选择方向的局部坐标 `<0.5` 取低边界，`>=0.5` 取高边界。
方块坐标来自 clickedBlock，负坐标也按该方块边界计算，不能用整数截断世界坐标。
原始选点 Y 为 `block.y`，表示接触线下缘的底面参考，不保留点击高度；它与最终保存的中心线坐标有区别。
例如方块 (10,64,20) 的北/南面候选为 (10,64,20.5)/(11,64,20.5)，东/西面候选为 (10.5,64,20)/(10.5,64,21)。
仅四个竖直侧面可铺设；UP/DOWN 等不支持的面给出侧面提示，保持当前选点或连续接续。
这一限制不影响删除模式的上下表面点击，也不影响 F 切换、左键取消。
右键缺少点击方块或点击坐标时不能提交；缺少坐标报告选点失败，不改用方块中心或当前视线射线。
两次点击吸附为同一点时仍按既有零长度规则拒绝，保留当前起点。

主手持工具时按默认换手键 F 切换铺设/删除模式，同时清除当前铺设起点。`PlayerSwapHandItemsEvent`
委托公开 `bukkit.api.wand.WandModeSwitch.handle`，复用[宿主共用路由](../../bukkit-plugin/backend/interaction-render-persistence.md#共用wand按f切换模式current)：
仅匹配当前主手标记物品，匹配时先取消真实换手再执行本工具的权限检查与模式更新，忽略已取消事件。
潜行不参与模式切换，潜行右键沿用所在模式的普通右键操作。删除模式下，普通右键方块或空气选择并删除整跨；
成功、未命中和失败均保持删除模式，在途重复点击不能再次提交。左键方块或空气清除选点并回到铺设模式，
不需要方块表面坐标，也不调用 `Block.rayTrace`。
左键清除选择后，已提交的跨段创建照常完成；旧完成回调不能恢复已清除的选择，或覆盖后来新选的起点。
取消 wand 的方块/物品动作及破坏事件，保证选点不破坏挂点。
选点为每玩家内存状态，quit/world change/disable 清除；异步完成必须回 entity scheduler，
并核对 exact selection/world；相同 UUID 的替换 World 同样不能接受旧回调。
创建失败的原始异常连同 world UUID/start/end 只记录到服务端日志；玩家只收到固定简短重试提示。
退休回调仍保留真实失败诊断，世界退休的正常 CancellationException 不记警告。

铺设时每次点击的坐标吸附和状态处理为 O(1)，选择/模式内存随有状态的玩家数增长；生成与保存仍走原有 worker，
不增加 tick 轮询。持久化仍为自由坐标和既有 schema 1；只对新选点吸附，不改写已保存端点，资源与标记无迁移。
`WireWandCommandTest` 必须覆盖 A→B→C 连续铺设、保存成功前不能推进、在途重复点击、同步/异步失败重试、
左键方块/空气取消、取消后重选与旧成功/失败回调、生命周期清除、四侧面/正负坐标/中线吸附、忽略点击高度、上下表面拒绝且保留选点、
点击不同高度但吸附后同底面点的拒绝，以及后端返回抬升中心线后仍保留原底面点接续；
并保持主手/权限、线程归属及仅服务端记录原始错误的断言。

`WireWorldRuntime.createSpan` 的两个输入点为新跨段的底面参考，处理仍在既有 worker 上与初始 load 和其他编辑串行化。
先用捕获的 default JS 准备参考几何，不创建/提交任何句柄。默认脚本的首叶是居中的接触杆：+Y 长 1 格，X/Z 宽 1/16 格。
从该叶的原始 pose 四元数 q 和实际 X/Z scale 计算横截面沿世界 Y 的半厚度：
`lift=(abs(2*(qx*qy+qz*qw))*sx + abs(2*(qy*qz-qx*qw))*sz)/32`。
给两个底面点的 Y 同时加 lift，得到要保存的接触线中心线；不复制脚本线径常量，也不改变 X/Z 或坡度。
非零补偿时用最终中心线重新生成一次，然后才发布模型，确保读取绝对高度的脚本与重载时使用相同输入。
零补偿复用参考几何，空几何没有需抬升的横截面，不新增空输出禁令。
此计算使用横截面而非整段 Y 包围盒，因而水平、斜向、坡道、竖直杆均保持端部下缘贴合原底面参考。

连续铺设在玩家内存中保留原始底面终点作为下一跨的起点，不能将 future 返回的已抬升 span.end 当作新底面。
旧世界加载仍直接用存档中心线生成一次，不再次应用补偿，也不改写旧跨段；持久化保持既有 schema 1 和自由坐标形状。
一个新建操作最多生成两次该跨段，既有跨段不重新生成；没有 tick JS 或额外扫描。
第一轮/第二轮生成失败或保存接受前退休时，原世界与存档保持原状；测试必须用真实 JS/杆截面顶点断言四向、斜向、坡道、
竖直杆的两端下缘、实际脚本厚度、第二轮绝对高度输入、存档中心线/重载一致，以及第二轮失败时没有新句柄或写盘。

复用 prepareModels 和公开模型句柄。成功保留全部旧 spans/poles/handles，并用既有 schema 1 保存；
存档形状和版本不变。生成/create/submit/save 失败仅回滚新句柄；损坏初始文档不能当作空世界编辑。
生命周期锁内检查 exact world 并接受保存，磁盘 IO 在锁外执行。接受前退休立即使 pending future 失败，
并取消活动 guest；接受保存后即使卸载也允许该存档操作完成，替换世界在同 worker 后续加载中恢复，
但旧任务不能向新实例提交句柄。future 成功仅证明保存及公开 submit 接受，不证明实际实体已生成或客户端已显示。

### 整跨删除与模型选取（CURRENT）

Decorations 为每个生成的线缆叶模型提供局部 `ModelSelectionBox`。当前杆模型以原点为中心，Y 长 1 格、
X/Z 宽 1/16 格：半长为 `max(0.15, abs(scale.y)/2)`，X/Z 半宽为 `max(0.15, abs(scale.axis)/32)`。
0.15 格的最小半宽方便瞄准细线；选取体积随既有 root pose 旋转，不增加展示实体，也不改变外观或裁剪。
每个活动记录同时保存真实 objectId、所属 spanId 和 ModelHandle；柱体 spanId 为 null。
必须按该结构归属删除，不能从拼接字符串解析 span ID；允许 ID 自身包含分隔符。

删除右键在玩家 entity owner 捕获眼睛位置、单位朝向和 `BLOCK_INTERACTION_RANGE` 实际交互距离，构造只含值的
`ModelRay`。右键方块还要求事件的 `interactionPoint`，以该点击到眼睛的距离进一步限制射线；右键空气沿用实际交互距离。
非正距离表示没有可选射线。此路径不读取 live 世界方块或重做 `rayTraceBlocks`，不跨 Folia region 访问方块。
切换模式和铺设选点不读取眼睛射线；铺设仍只使用事件点击数据及上述中间竖线/底面参考规则。

`WireWorldRuntime.deleteSpan(worldId, worldIdentity, ray): CompletionStage<WireSpanDefinition?>`
在既有 worker 上调用公开 `ModelPresentationService.pick(owner, worldId, ray)`，其最近命中按活动记录映射到整跨。
没有命中、柱体命中、未知/已退休模型或已不存在的跨段返回 null，不保存、不清理。
有效命中先从 worker 独占的当前定义移除该跨段，保留其他 spans/poles，再接受保存并通过既有 store 写入。
保存失败保留原定义和全部句柄，允许重试；成功后才发布新定义、从活动记录取下该跨段全部句柄，并逐个关闭。
单个 close 抛错仍继续关闭其余句柄，聚合诊断记录到服务器；已提交的删除保持成功，不重新生成或恢复该跨段。
返回非 null 表示定义已保存且关闭请求已尝试，不代表客户端实体删除已确认；其余跨段不重新运行 JS 或提交模型。

创建与删除共用 `PendingEdit` 和同一 worker：排队按当前定义执行；保存接受前世界退休立即使 future 失败，
接受后允许该保存完成。旧世界的清理只能访问旧活动记录，不触碰同 UUID 的替换世界。
模式切换、左键、quit/world change/disable 退休当前玩家状态，迟到的删除结果不能改变新模式或发送过时反馈。
原始删除异常与 world UUID/捕获的 ray 只写服务器日志；玩家收到固定重试提示，正常世界退休取消不记警告。

一次删除触发一次公开模型选取；插件的活动记录扫描与定义筛选为 O(M+S)，其中 M 为当前世界本插件的活动模型数、
S 为跨段数，另加宿主选取和原 store 的保存开销；
仅在右键触发，没有 tick 扫描、持续高亮或 JS 重建。世界文档仍为现有 schema 1，自由坐标与资源输出格式均不改变，
启用时所有已存跨段按同一规则重新生成选取体积，无数据迁移或旧工具别名。
例如命中 A→B 的任意吊弦，只删除 A→B 的定义和模型，B→C 及独立柱体保持原样；磁盘失败时 A→B 仍可见且可重试。
`WireWorldRuntimeTest` 必须覆盖三类线段命中、选取盒坐标、无命中/柱体/旧 ID、带分隔符的真实归属、保存失败重试、
创建删除顺序、世界替换与保存接受前后退休、多个 close 失败继续清理。`WireWandCommandTest` 同时覆盖真实换手事件的 F 切换（当前主手、取消/重复事件、拒绝权限和关闭状态）、模式退出、
空气/方块射线及实际距离、在途去重、删除成功/未命中/失败后的模式保留，以及旧回调、权限和日志边界。

`DecorationsPlugin` 先发现可选服务，再注册 `decorations:display` provider，检查已有包失败并记录诊断；disable 先关闭注册，再关闭可选服务连接。DisplayPartConfig 严格校验 category/interior/width/height 和可选template，payload schema-version 为 1。template缺省null/省略保持类别默认；显式值必须为有效模板ID，并在validate/open对exact owning-car captured resources校验，未知或缺resources立即拒绝，不能回退掩盖错误。优先级屏幕template > 包类别default；两者均缺保持无生成内容。

manifest 的 `extensions.decorations:display.directory: decorations` 捕获目录下 `displays.yml` 与 `displays/*.xml`。DisplayResourceParser 只读不可变捕获 map，无磁盘 IO；严格拒绝重复键、未知字段、非法相对路径、无效 UTF-8（宿主捕获）、坏引用。templates/defaults 结构不变，模板 file 相对扩展目录。XML/JS 原文保留；可用的 SimpleDisplays 在 provider 校验中编译全部模板，拒绝坏 XML/布局/JS 语法，但不执行 JS。无可选服务时继续仅元数据校验。

OptionalSimpleDisplays 保持 API-free 加载边界：仅启用的命名 SimpleDisplays 插件存在时延迟加载 typed binding。binding 验证 Bukkit service owner 和 API 类身份。缺失/不兼容不阻止 Decorations 或列车加载。provider disable/service unregister/Decorations disable 释放连接和 listener；不自动重连，替换后需重启 Decorations。缺失 API 的独立 classloader 测试不能用 null service 替代。

CURRENT：provider 实现公开 PartExtensionRenderer，宿主 worker 调用 open/draw/close；Decorations 只返回 immutable PartExtensionFrame，不取得实体、World、Car 或 backend handle。实际挂载复用宿主 native/EntityLib 的 owner、观众与清理路径。测试命令：`:Decorations:test :Decorations:verifyPluginJar`；宿主改动另运行 BukkitPlugin 测试/打包。

定义及资源 schema 位于 Decorations/schemas，使用示例/构建说明见 Decorations/README.md。

## 模板编译缓存（CURRENT）

`OptionalSimpleDisplays.validateTemplates(String, DisplayResources)` 保持 API-free；实际 typed binding 通过 `DisplayService.compile` 编译，ABI 必须支持 `DisplayTemplate : AutoCloseable`。当前独立 API 基线 410af2e，不能只凭 SNAPSHOT 坐标推测产物版本。

每连接最多 64 项 exact-source LRU，当前无 icons 声明，源码相同才复用。缓存只记忆校验，不按 package-name 发布 active 状态，不供挂载直接持有；运行期不借用此缓存，每个挂载session独立持有一次compile的template并重复draw，退休后close。坏候选的部分成功编译可留在有界缓存，不改变已发布 snapshot。重复并发编译关闭 loser，退休后完成的对象关闭且不能安装。compile 和 close 都不能在 cache lock 下执行。

close/eviction 逐一尝试释放并聚合报告，不能因一个失败跳过后续对象，也不能关闭共享 DisplayService。service unregister、provider disable、Decorations disable 均清空缓存/引用。连接跨 reload worker/生命周期线程读取使用明确可见性。异常保留 package/template/file 和真实 cause；编译错误不能伪装成缺少服务。定向回归覆盖有界/LRU/重试/部分成功、并发 duplicate/retire、任意 callback 不持锁、API 缺失的新增入口和真实 Paper 语法拒绝/保留旧快照。

## 动态会话（CURRENT）

使用 exact owning-car source snapshot 的资源及 category default；不按引用 part 的 namespace 查找、不读当前磁盘、不按 package-name 覆盖来源。provider.open返回真实PartExtensionRenderSession，静态provider缺少服务/默认模板返回null；实际插件注入runtime store时，有captured catalog即建立路由，允许无默认屏幕由覆盖激活。每个有效选中模板按需私有compile一次，后续draw(DisplayContext(data,elapsedTicks))，不借validationLRU。输入Json递归转换为真实map/list/null/bool/finite number/string；typed ABI确认draw(DisplayContext)，API-free bridge不得暴露SimpleDisplays类型。

连接追踪拥有的sessions；退休立即disposed，拒绝late open/late draw，活动draw的finally承担延迟close，idle close在锁外执行。宿主串行worker上的session.close可以观察已开始的close完成或终态失败；生命周期caller不等待活动guest退出。每个模板实际close一次，保留原异常及suppressed清理失败，不关闭共享DisplayService。已退休session输出EMPTY；重新连接仍需重启Decorations。

等比居中：u=min(physicalWidth/logicalWidth,physicalHeight/logicalHeight)，x=(draw.x-logicalWidth/2)*u，y=(logicalHeight/2-draw.y-draw.size)*u，z=draw.zIndex/63*min(physicalWidth,physicalHeight)*0.01；glyph scale=draw.size*u*40/9（三轴一致）。logical/derived geometry必须有限且尺寸为正；最多1024文字。换算属于适配层，不由backend猜测。draw错误不关闭仍有效的session，后续输入可恢复。

宿主当前每10source ticks至多请求一次，ctx.data.train/car为同physics frame的基础值；XML使用trainId/trainName/trainType/carId/carNumber顶层string aliases。精确字段见Decorations/README。运营停站通过宿主只读投影提供。逐观看者挂载内容仍待实现；Bukkit PlaceholderAPI移出本任务。

## 实际运行线外关屏（CURRENT）

`DisplayPartProvider.open` 返回的所有 session 路径统一检查 detached 输入：
只有 `operational` 与其中 `currentRun` 均为 JSON object，才调用模板 `draw`。
没有实际运行线时返回 `PartExtensionFrame.EMPTY`，不执行 XML/JS，文字、图标与模板背景都没有生成输出。
仅有 active 运营车次或预先 BEGIN 的显示字段不足以亮屏；不通过模板自行判空实现这项规则。

关屏保持 session、unit 样式绑定、revision、视距策略及关闭委托；隐藏/off 时仍转交轻量 `update`，
再次进入 RUN 可复用 session。宿主在接收新的运营上下文采样时通过既有 context invalidation
取消旧 generation 的发布资格，保留成功画面至新的 EMPTY/正常帧提交；Decoration 不新增取消机制，不修改 SimpleDisplays 库、车身或原始子树。
清屏沿用现有采样/owner 应用时序，不承诺命令发出瞬间即完成。

回归必须同时覆盖 direct/routing 两条路径、静态和脚本式输出、active trip 保留而 currentRun 消失、
未知/null 输入、恢复、关屏期间样式修改及绑定保留。缺运行线时 delegate draw 次数不增长，返回帧必须为空；
不能仅断言字符串别名已清空。没有配置、持久化或版本变化。


## 车内视距（已实现，整体验证待统一执行）

Decorations/config.yml 的 displays.interior-distance.default-blocks/max-blocks 默认32/128，严格已知mapping/key和数字校验，0<=default<=max<=4096且max>0。不添加 schema version 或开发旧配置 reader。玩家 ConcurrentHashMap UUID 覆盖仅本次在线有效；quit/disable清空。/decorations display-distance [blocks|reset]，permission decorations.display-distance 默认true，命令在玩家 entity scheduler 执行，改值后调用注册句柄 refreshAudience(UUID)。

provider 只对 interior session 注入 PartExtensionAudiencePolicy，callback仅从线程安全设置读取UUID对应距离；车外返回 UNRESTRICTED。宿主负责玩家眼睛到屏幕最终位置的距离与 generated text audience，禁止附属插件导入 host render/util/private 类。原始 private template session 的 draw/close 仍委派给可选连接原owner；session wrapper 不接管共享service。

本批用户要求全部做完后统一验证，目前仅编译与准备回归案例，不宣称测试或Paper/Folia/client通过。Culling可行性评估记录在主任务research/interior-display-culling-assessment.md，未启用额外背面/视锥/遮挡规则。


## 固定单元样式覆盖（已实现，整体验证待统一执行）

DisplayStyleService 经 Bukkit ServicesManager 公开 immutable 查询及 set/reset；key 为 world UUID + actual input.data.unit.id + category，禁止 train name/car index 推断。RuntimeDisplayStyles 验证所有 matching captured catalogs 后原子 set；availableTemplates 为交集。无绑定不可新 set；最后解绑保留覆盖供重建继承，可 query/reset。反向/解编/重联保留；accepted world unload/disable/restart 清空，无持久化或版本变化。world epoch 拒绝旧 session 的晚绑定。

选择顺序：unit override > config.template > captured category default。RoutingDisplaySession.update 只读 detached unit 元数据，隐藏也绑定，不执行 JS；draw 按需打开 private template，真实选择改变时在同一 worker 关闭旧模板。新 catalog 缺失已选 override 必须局部诊断并允许 reset，不能默默回退。store callback 锁外调用 refreshRendering；仅 effective ID 改变增加该 binding revision。

/decorations display-style <unitId> <category> [<templateId>|reset]，permission decorations.display-style 默认 OP。玩家 world/权限/反馈在 entity scheduler；tab 不读 live player。quit 只清距离。MONITOR+ignoreCancelled world unload 清样式，cancelled unload 保留。命令与公开 API 共用 store，不改 SimpleATO 数据。

## 安装侧与有效开门侧（源码已实现，统一验收待执行）

DisplayPartConfig 可选 `door-side: left|right`，严格小写；省略表示未声明。基准固定为安装车辆/model 的 HEAD 左右，不随反向修改；payload schema-version 仍为 1。Decorations 在 typed SimpleDisplays draw 边界向 detached 数据添加 `ctx.data.display`，不修改输入、宿主公共结构或服务生命周期。字段为 `{doorSide: left|right|null, openingSide: this|opposite|both|none|null}`。

仅从 `operational.doorSide` 的 LEFT/RIGHT/BOTH/NONE/null 和 `car.operatingEnd` 的 head/tail/null 推导：LEFT/RIGHT 在 tail 时先交换为固定车体侧，再比较安装侧；缺少已知 end 或安装侧返回 null。BOTH 始终 both，NONE 始终 none，不要求安装侧或 end。未知值返回 null；不从 transform、车号、metadata 或未来停车站猜测。事实仅表示有效开门侧，不能证明门动画已打开。回归覆盖原始输入不变、反向前后同侧、相反安装侧、both/none/unknown 和真实 typed DisplayContext 交付；本批只准备测试源码，按用户要求暂不执行测试。


## 独立样式包与图元资源（已实现源码，统一验收待执行）

启用时从 `plugins/Decorations/styles/<bundle>/displays.yml` 与引用XML捕获不可变样式。复用DisplayResourceParser，目录包名限定小写字母数字/连字符/下划线，模板ID必须以 `<bundle>.` 开头，独立包不能声明类别默认；符号链接、非法UTF-8、非普通文件、过量条目/字节和坏引用拒绝。没有目录等于空catalog，不添加版本或开发旧格式reader。编辑文件后需重启Decorations，draw不读磁盘。

Provider在validate/open把该启用期catalog与owning-car captured资源合并，重复ID拒绝；config.template和runtime override均可显式选择外置ID，原包default仍由包本地定义。缺少SimpleDisplays仍保留资源与树；坏显式引用不能回退。S100门区显式引用 `cabin-route.route`，前显由车包内部XML提供。

矩形改用SimpleDisplays `<rect>` 输出的原版U+2588字形（`minecraft:include/default`），不用自定义矩形PNG。该原版ASCII字形可见8×8、advance9、ascent7，原生TextDisplay墨迹X[-0.0875,0.1125]、Y[0.025,0.225]格；尺寸0.2×0.2、中心偏移(0.0125,0.125)。SDL计算非等比scaleX/scaleY及原点补偿；Decorations保留这些独立轴缩放，不再强制XYZ一致。旧库缺少scale getters明确报告ABI不兼容，不静默压缩。普通span保持现有名义字号语义。圆环/圆点仍用自定义字体，中心偏移必须以size/9补偿，不能把provider advance当作墨迹宽度。详细原版证据见主任务research/vanilla-rectangle-metrics.md。

适配层透传draw.key，并按固定CSS z-index映射屏面正z，范围0..63；深度只由层级与屏幕尺寸决定，与帧元素数量/次序无关。同层重叠由模板作者处理。原始静态XML图元使用显式id或原始DOM路径，脚本新增图元必须有显式id；帧key必须唯一。typed ABI同时检查getKey/getZIndex，旧库应报告不兼容。车内下一站圆点持续保留节点，仅切换空文字；背景、线路、圆环、圆点和文字使用固定层级。客户端字体覆盖、最终深度精度、字形可读性和方向仍需游戏验收。构建脚本 `scripts/display-assets/package.py` 生成车包和独立样式包；客户端 overlay 由独立资源仓库构建，不部署服务器。

## 运营班次与模板语言周期（2026-11-12）

CURRENT：`operational.currentRun.isInService` 为 SimpleATO actual run 的必填 Boolean；
true/false 来自 WebUI 运行线“
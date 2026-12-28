# 更新日志

## 2.0.3

### Forge 1.20.1

- 跟进 Confluence 1.2.16（file 10650715）/ PortLib 1.4.0（file 10650679）。1.2.16 把重铸费用改为按 NPC 情绪计算：
  `PrefixUtils#getReforgeCost(Player, ItemStack)` 变成转发到新的三参重载
  `getReforgeCost(Player, ItemStack, NPCMood)`，基础价改由 `ValueComponent#getValueLong(ItemStack, int)`（long）
  读取，旧的两参路径不再调用 `ValueComponent#getValue(int)`。桥接的重铸报价 Redirect 因此找不到注入点
  （`require = 1`）并让 `PrefixUtils` 转换失败。现在同时覆盖两参旧路径与三参新路径（`require = 0`），
  1.2.15 与 1.2.16 都能用。
- 1.2.16 没有改动 NPC 交易链：`NPCTradeMenu#sellCarried / getSellPrice / settle`、`lambda$sellCarried$1`、
  `lambda$quickMoveStack$0`、`PlayerUtils#credit / creditFromInventory`、`BaseNPC#getMood`、
  `NPCTradeMenu$Buyback` 与 `refundablePurchases` 字段、`ExtraInventory`、`CoinItem`、`PlayerPiggyBankContainer`
  均保持原样；`BaseNPC` 的 `mood` 字段改成私有、构造器变了，但桥接只调 `getMood()`（反射，带异常兜底）。
- 1.2.16 在 `playerDropsMoney=false` 时改由 Confluence 自己把掉落的钱币放回玩家背包
  （`LivingEntityEvents#drops$Low` 用 `removeIf(lambda$drops$Low$0)` 把 COINS 掉落写回 `Inventory` 并移除掉落物），
  桥接原先只在 LOWEST 拦截掉落，此时掉落列表已被清空，复制出来的钱币会叠回身上（copy-drop 测试因此失败）。
  拦截逻辑现在同时挂在 HIGH（Confluence 的 LOW 监听之前）与 LOWEST，1.2.16 的还原路径不再能把钱币放回去。
- GameTest 在 Confluence 1.2.16 + PortLib 1.4.0 + QShop 2.2.0 + Sell Box 2.0.0 下 22/22 通过。

## 2.0.2

### Forge 1.20.1

- 跟进 Confluence 1.2.15（file 10248807）/ PortLib 1.3.4。1.2.15 把 NPC 交易的入账调用移进了新的结算 lambda：
  `NPCTradeMenu#sellCarried` 的铜币入账改在 `lambda$sellCarried$1(...)` 里执行，`creditFromInventory` 改在
  `lambda$quickMoveStack$0(...)` 里执行，二者都经 `settle(ServerPlayer, NPCTradeEvent$Transaction, BooleanSupplier)`
  触发。旧注入点因此找不到目标，`NPCTradeMenu` 转换失败，服务器启动即报
  `Failed to create mod instance. ModID: confluence`。两个交易注入现在同时覆盖旧路径与新 lambda，并都带
  `require = 0`，1.2.14 与 1.2.15 都能启动。
- `getSellPrice` 注入、`PlayerUtils`、`PrefixUtils#getReforgeCost`、`ValueComponent`、`CoinItem`、
  `ExtraInventory`、`PlayerPiggyBankContainer#of(Player) / getTotalMoney / setTotalMoney` 在 1.2.15 中没有变化。
- GameTest 在 Confluence 1.2.15 + PortLib 1.3.4 + QShop 2.2.0 + Sell Box 2.0.0 下 22/22 通过。

## 2.0.1

### Forge 1.20.1

- 跟进 Confluence 1.2.14 与 MesdagPortLib 1.3.4。桥接用到的 Confluence API 在 1.2.14 中全部保持原样：
  `PlayerUtils`、`PrefixUtils#getReforgeCost`、`NPCTradeMenu#sellCarried / getSellPrice`、`ValueComponent`、
  `CoinItem`、`ExtraInventory`，以及猪猪存钱罐的 `PlayerPiggyBankContainer#of(Player) / getTotalMoney /
  setTotalMoney`。唯一变化是 1.2.14 把 `PlayerPiggyBankContainer` 的无参构造与 `setOwner` 换成了
  `IPortAttachmentHolder` 构造注入，桥接没有用到这两个成员，所以代码无需改动。
- 编译坐标与开发运行时前置升级到 Confluence 1.2.14（file 10168196）/ PortLib 1.3.4（file 10077611），
  开发依赖跟随 QShop 2.2.0；`mods.toml` 仍声明 `confluence [1.2.13,)` 与 `qshop [2.0.0,3.0)`，
  1.2.13 与 1.2.14 都能运行。
- GameTest 在 Confluence 1.2.14 + PortLib 1.3.4 + QShop 2.2.0 + Sell Box 2.0.0 下 18/18 通过。

## 2.0.0

### Forge 1.20.1

- 全面适配 QShop 2.0.0：`ConfluenceWallet` 实现 `IWallet` 新增的 4 个动态价格交易量方法（`getDynamicVolume`、`addDynamicVolume`、`clearDynamicVolume`、`clearDynamicVolumesWithPrefix`），避免动态价格触发 `AbstractMethodError`。
- 适配 QShop Sell Box 2.0.0 的 `buildSoldMessage` 单/多货币出售提示，绑定货币继续以 Confluence 钱币面额格式显示。
- `qshop` 依赖范围更新为 `[2.0.0,3.0)`。

## 1.2.0

### Forge 1.20.1

- 商店价格改按 Confluence 面额显示：格子是紧凑形式（`18 银 60 铜`），悬停浮窗、交易面板的价格行与
  购买合计是完整形式（`18 银币 60 铜币`），不再是清一色的铜币数字。铂金币 / 金币 / 银币 / 铜币
  按 100:1 逐级拆分，数值与单位之间、各档之间都留空格，格子放不下时只省略更小的零头，
  浮窗始终给出精确值。
- 面额文字带 Confluence 自己的币种配色（金 `#C49F4C`、银 `#BAD5D7`、铜 `#C57035`、铂 `#B3C1C4`），
  与出售箱 tooltip 的卖价颜色同源，两处不会出现色差。为支持任意 RGB，显示钩子返回 `Component`。
- 格子价格的绘制倍数由本模组指定为 0.5（QShop 本体仍是 0.6），且**只对绑定的货币生效**：
  面额文本比「数字 + 货币名」宽，0.6 倍在最窄的 31px 格子里会把第二档的「铜」裁掉。没装本模组、
  或货币未绑定时，QShop 继续用 0.6 与原来的裁剪，画面与加入这套接口之前一致。
- 左下角余额也走同一套面额显示：按钮上是紧凑形式，悬停浮窗是完整形式。
- 展示走 QShop 1.9.0 新增的 `QShopAddonApi#registerPriceDisplay`，一次注册即覆盖格子、悬停、
  买卖提示、交易面板与合计五处显示点；不再需要为 QShop 的 GUI 写 Mixin。金额、余额与交易校验
  仍以铜币为单位，面额化只影响绘制，不会四舍五入价格或改变成交结果。
- 新增 `QShopPriceDisplayHook`：反射注册并先用 `ConfluenceSupport#priceDisplaySupported` 探测接口。
  服务器上装着旧版 QShop 时只记一条日志并保持原有铜币显示，不会因 `NoClassDefFoundError` 崩客户端。
- `gradle.properties` 的兄弟项目坐标改指向本机实际位置（`D:/DSH_workspace/MC_project/...`），
  QShop 依赖升级到 1.9.0、出售箱升级到 1.6.0。

## 1.1.8

### Forge 1.20.1

- 跟进 Confluence 1.2.13 与 MesdagPortLib 1.3.3。Confluence 1.2.13 把通用配置类从 `CommonConfigs`
  改名为 `ModCommonConfigs`（`PLAYER_DROPS_MONEY` 字段名未变），桥接原先只按旧类名反射读取，改名后
  静默回退到「按默认值掉落钱币」，死亡掉落相关的 4 个 GameTest 全部报
  `Confluence PLAYER_DROPS_MONEY was not found`。现在两个类名按顺序探测，同一个 jar 仍然服务
  1.2.12 及更旧版本。
- `mods.toml` 依赖范围同步为 `confluence [1.2.13,)`、可选 `portlib [1.3.3,)`，编译坐标与开发运行时
  前置升级到 Confluence 1.2.13（file 9774584）/ PortLib 1.3.3（file 9774619）。

## 1.1.7

### Forge 1.20.1

- 跟进 Confluence 1.2.12 与 MesdagPortLib 1.3.2。Confluence 1.2.12 的 `mods.toml` 强制要求
  `portlib >= 1.3.2`，旧的 1.2.7 开发依赖会让 Confluence 在加载期直接拒绝启动；编译坐标与开发运行时
  前置同步升级，`mods.toml` 的 Confluence 依赖范围提高到 `[1.2.12,)`，并把 PortLib 声明为可选前置，
  装了太低版本时能让报错直接指向它。
- 逐个核对过与新版 Confluence 的接缝，**运行时代码无需改动**：`NPCTradeMenu` 的 `npc`、
  `refundablePurchases`、`quickMoveStack`、`sellCarried`、`getSellPrice` 全部保留，
  `sellCarried` 内仍调用 `PlayerUtils.credit(Player, long)`（`require = 1` 的重定向继续成立），
  `NPCTradeMenu$Buyback` 的 `stack` / `price` 不变，`PrefixUtils#getReforgeCost` 仍调用
  `ValueComponent.getValue(ItemStack, int)`，`BaseNPC#getMood()` 与 `CommonConfigs` 也都还在。
- Confluence 1.2.12 新增的 NPC 卖价显示（`NPCTradeMenu#getDisplayedSellPrice` 走 `sellPrices`
  同步数据）取值来源就是本模组已经在改写的 `getSellPrice`，所以界面上显示的价格会继续跟随
  QShop 货币定价，不会出现「显示原生价、结算走 QShop 价」的错位。

## 1.1.6

### Forge 1.20.1

- 修复（实机复现）：`playerDropsMoney=false` 时死亡掉落的钱币**可能同时还在玩家身上**——实测某模组把
  携带的钱币**复制**进掉落而不是移走。1.1.3 会把这类掉落“放回随身”，于是同一笔钱出现两次，
  下一次对账把它当成新入账，**余额正好翻倍**（实机日志：`携带 10000000 铜（镜像 5000000）`，
  `总额 5000000 → 1.0E7`）。
  现在拦截后**不再放回身上**：只把“实际从玩家身上消失”的部分记回钱包，没消失的视为重复掉落直接丢弃，
  总额不会再被这种复制放大。
- 测试：新增 `interceptedDropOfCopiedCoinsDoesNotDouble`，GameTest **18 项**全过。

## 1.1.5

### Forge 1.20.1

- 修复：**Confluence 1.2.11 把死亡掉钱注册在 `LOWEST`，与桥接原来的对账优先级相同**，谁先执行取决于监听器注册顺序。用实例里的 1.2.11 跑 GameTest 时正好命中：总额 `1.0E12 → 1.0E12`，掉落完全没进账。1.2.8 的掉落注册在 `NORMAL`，所以之前的测试测不出来。
  死亡对账改到 **`MONITOR`**（Forge 总线最后一个优先级），无论 Confluence 是 1.2.8 还是 1.2.11 都排在掉落之后。
- 验证：直接拿实例的 jar 跑全部 GameTest——Confluence **1.2.11** + QShop **1.8.5** + SellBox **1.6.0** + PortLib **1.3.1**，**17/17 通过**；另用实例真实服务端无头启动一次，确认 1.1.x 正常加载并在日志里打印 `死亡掉落策略 playerDropsMoney=false`、`货币 'coins'（铜币）已绑定`。

## 1.1.4

### Forge 1.20.1

- 修复：**余额超过 4 × 9999 铂金币（≈399.96 亿铜）时，死亡掉落的钱会在重生瞬间被储备回填**，
  于是 `playerDropsMoney = true` 也像是“白死一次”。死亡、重生、登出与每 100 tick 的被动对账现在
  只做账目对账（`reconcileOnly`），**不再把钱包里的储备铸成钱币**；只有商店读写/收入这类主动操作
  才会重新铸币。实测：余额 1.0E12 → 死亡掉落 399.96 亿 → 重生后携带仍为 0、总额停在 9.60004E11。
- 修复：存钱罐的“是否计入”策略现在记在账本里（`piggy_scope`）。切换 `bridge.includePiggyBank`
  时按现有金额重新锚定镜像，而不再把整个存钱罐当成“新捡到的钱”再入账一次（余额全在存钱罐里时
  会正好翻倍）。
- 诊断：任何外部变动对账都会打一行 INFO（携带/镜像/差额、存钱罐/镜像/差额、总额前后），
  死亡相关的异常入账可以直接从日志定位。
- 测试：GameTest 15 → **17 项**（大额储备重生不回填、存钱罐策略切换不重复入账）。

## 1.1.3

### Forge 1.20.1

- 修复：**与 Confluence 的 `playerDropsMoney = false` 不同步**。那个开关只关掉 Confluence 自己的钱币
  掉落；而桥接在钱币槽放不下时会把多余的钱币塞进**主背包**，主背包里的钱币是普通物品，
  **原版死亡战利品不看 Confluence 的开关**，照样把它们掉出来。表现就是“钱币槽/背包里的钱没少，
  地上却多出一份钱”。
  现在桥接**只把实体钱币放进 Confluence 自己的钱币槽**（4 格），装不下的部分留在 QShop 钱包里作为
  储备，不再写入主背包；因此 `playerDropsMoney=false` 时尸体上不可能再出现任何钱币，
  `true` 时仍由 Confluence 正常掉落并扣款。
- 诊断：启动时打印 `死亡掉落策略 playerDropsMoney=…`；拦截钱币掉落时输出一行 INFO
  （放回随身多少铜、放不下记回钱包多少铜）。
- 说明：可携带上限随之变成 Confluence 钱币槽的容量（4 格 × 9999 × 100 万铜 ≈ **4.0e10 铜**），
  比原来把主背包也算进去的 4.0e11 小一个数量级；超出部分仍然是 QShop 余额（储备），
  随时会按空闲钱币槽回填，不会丢。
- 测试：GameTest 由 12 项增至 **15 项**：`playerDropsMoney=false` 不掉钱、`true` 照常掉落并扣款、
  溢出只留在钱包而不进主背包。

## 1.1.2

### Forge 1.20.1

- 修复（真因，GameTest 已复现）：**“钱币没丢，却又出现 9999 个铂金币”**。QShop 的死亡货币保留
  会遍历钱包里**每一个** key 并按保留系数缩放（`CurrencyService.set(..., SOURCE_DEATH)`），1.1.0 及
  以前的桥接只跳过绑定的显示 key `"coins"`，**没有跳过自己的内部账本 key**
  （`…bridge_v2.coins.cash` = 钱币镜像、`.version`、`.piggy`）。于是死亡把镜像和版本号一起缩放了：
  下一次读取发现“背包里的钱比镜像多”，把差额当成**刚捡到的现金再入账一次**（总额常常正好翻倍），
  随后 `rebalanceCash` 把这笔虚增**重新生成成真实钱币**放回背包 —— 掉落的钱币和新生成的钱币同时存在，
  商店余额当然不降。1.1.1 已经堵住这条路径（混入会跳过内部 key），但它**不能自愈已经被写坏的存档**，
  所以升级后现象照旧。
- 修复：桥接账本版本升到 **3**。读取到旧版本写过的钱包时，把现金/存钱罐镜像按玩家**实际携带**的钱币
  重新锚定，**不再重复入账**，QShop 余额保持不变（测试 `ledgerVersionReanchorKeepsBalance`）。
- 修复：死亡对账之前先比对“死亡瞬间实测的携带钱币”与镜像，不一致就按实测值修正再对账，因此掉落一定
  会被结算进余额（测试 `staleMirrorDoesNotDuplicateDroppedCoins`：余额归零、重生后不再拿到同样的钱币）。
- 修复：`rebalanceCash` 不再给处于死亡/倒地状态的玩家发放钱币；尸体不该接收新生成的钱币。
- 修复：死亡快照不再执行“会对账的读取”，否则诊断代码自己会先制造出它要检测的那笔虚增。
- 测试：GameTest 由 9 项增至 **12 项**（上述两项回归全部通过）。
- 说明：**复活后储备会不会变回钱币物品？** 会。玩家恢复 alive 后，桥接会把余额里“还能装进钱币槽”的部分
  重新生成成钱币物品，上限就是可用钱币槽容量；余额里剩下的仍然留在 QShop 商店，**总额不变**。
  实测（1.0e15 铜余额，钱币槽上限 399,960,000,000 铜）：
  死亡掉落 399,960,000,000 铜 → 倒地复活后又回填 399,960,000,000 铜，总额保持 9.9960004E14 不变
  （测试 `reserveRefillsCoinSlotsAfterRevive`）。真正的**重生**（respawn）如果装钱币的 curio 掉了，
  钱币槽数为 0，回填就是 0，这笔价值全部安全留在商店里，等玩家重新装上钱袋再取用。
- 说明：已经被翻倍的余额**不做自动修正**（桥接无法区分“重复入账”与合法储备），请用
  `/qshopconfluence set <玩家> <金额>` 校准；`/qshopconfluence status` 的 `ledger:` 行会显示
  `version=3.0`，可用来确认服务器加载的是哪个桥接构建（1.1.1 及以前是 `2.0`）。
- 说明：`/qshopconfluence status` 的 `ledger:` 行现在显示 `version=3.0`，可用来确认服务器加载的是
  哪个桥接构建（1.1.1 及以前是 `2.0`）。

## 1.1.1

### Forge 1.20.1

- 修复：死亡时没有显式同步 QShop 余额。Confluence 在 `LivingDeathEvent` 里扣掉随身钱币后，
  桥接现在会立即按实际现金差额对账，并在 `PlayerEvent.Clone`（死亡重生、QShop 复制钱包之后）
  再对账一次；死亡中的玩家不会被重新生成钱币，避免掉落物与余额重复。
- 兼容：PlayerRevive（`1.20` 分支）一类“取消死亡”的模组。它在 `LivingDeathEvent` 的
  `HIGHEST` 优先级取消事件并把血量恢复到 `bleedingHealth`，玩家进入倒地流血状态而不是重生。
  Confluence 的掉落监听器由 PortLib 以 `NORMAL + receiveCanceled=false` 注册，因此被取消的死亡
  不会掉落钱币；桥接的对账改为 `LOWEST + receiveCanceled=true`，这样在其它模组于更晚优先级取消
  死亡（护身符类）时也不会漏掉已经发生的钱币掉落。倒地期间不会有余额变化，真正死亡（流血致死、
  `bypassDamageSources`、二次致死伤害）时才掉落钱币并对账。PlayerRevive 还会在玩家登出时击杀
  倒地玩家，桥接现在会在玩家数据写盘前完成对账，避免下次登录余额“复活”。
- 诊断：`/qshopconfluence status` 增加两行输出。`ledger:` 显示桥接内部账本（`cashMirror` 物理现金
  镜像、`piggyMirror`、`version`、`reserve` = 余额中装不进钱币槽的储备部分），
  `state:` 显示 `health` / `isDeadOrDying` / `carriedCopper` / `coinSlots`。
  死亡对账同时会输出一行 INFO 日志（钱币前后值与 QShop 总额前后值），便于在服务器日志里定位。
- 说明：余额里“装不进钱币槽”的部分会作为储备留在 QShop 钱包中，死亡只掉落并扣除**可携带**那部分
  （实测满背包 + 钱币槽时可携带上限约 4.0e11 铜）。如果死亡后商店余额几乎不变，
  先看 `ledger:` 里的 `reserve=` 是否就是没掉的那部分。
- 修复：QShop 的死亡货币保留（`death.loseCurrencyOnDeath`）不再缩放桥接内部的
  `cash`/`version` 账本键，避免对账基线失真。
- 兼容：Confluence 依赖升级到 1.2.8（fileId 9099721）。1.2.8 的 `NPCTradeMenu` 新增
  `NPCServiceMenu`、`getReforgeCost` 末尾除以 3；现有 NPC 交易/重铸混入注入点仍然有效，
  启动时会主动加载 `NPCTradeMenu` 以尽早暴露上游重构。

## 1.1.0

### Forge 1.20.1

- NPC 交易界面的“卖出”提示显示当前 NPC 心情系数调整后的收购金额，与实际结算金额一致。
- 修复 Forge 1.20.1 下加载 Confluence NPC 交易界面时的启动错误。

## 1.0.0

首个版本，支持 Forge 1.20.1 与 NeoForge 1.21.1。

- 新增：把一个 QShop 货币 id 绑定到 Confluence 的钱币上。绑定货币的余额实时读取玩家
  身上的钱币（背包 + 钱币栏，可选包含存钱罐），QShop 的购买/出售/指令/任务奖励
  直接增删钱币，不再维护一份独立余额。
- 新增：出售箱显示绑定货币的价格时改用 Confluence 面额格式
  （例如 `1234567` 显示为 `1 铂金币 23 金币 45 银币 67 铜币`），
  自动出售与离线补发的提示消息同样处理。
- 新增：玩家离线时的绑定货币入账先记在服务器账面，登录时以钱币补发。
- 新增：`/qshopconfluence status` 自检指令，同时显示 Confluence 钱币与 QShop 读到的余额。
- 兼容：未安装 Confluence 或出售箱时模组仍可正常加载，对应功能自动关闭。
- 兼容：绑定货币默认不受 QShop 死亡货币留存规则影响，避免与 Confluence 自身的
  死亡掉落重复扣除。

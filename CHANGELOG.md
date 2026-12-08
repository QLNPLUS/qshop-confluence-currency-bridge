# 更新日志

## 2.0.0

### NeoForge 1.21.1

- 全面适配 QShop 2.0.0：`ConfluenceWallet` 实现 `IWallet` 新增的 4 个动态价格交易量方法（`getDynamicVolume`、`addDynamicVolume`、`clearDynamicVolume`、`clearDynamicVolumesWithPrefix`），避免动态价格触发 `AbstractMethodError`。
- 适配 QShop Sell Box 2.0.0 的 `buildSoldMessage` 单/多货币出售提示，绑定货币继续以 Confluence 钱币面额格式显示。
- `qshop` 依赖范围更新为 `[2.0.0,3.0)`。

## 1.2.0

### NeoForge 1.21.1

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
  买卖提示、交易面板、合计与余额六处显示点；不再需要为 QShop 的 GUI 写 Mixin。金额、余额与交易校验
  仍以铜币为单位，面额化只影响绘制，不会四舍五入价格或改变成交结果。
- 新增 `QShopPriceDisplayHook`：反射注册并先用 `ConfluenceSupport#priceDisplaySupported` 探测接口。
  服务器上装着旧版 QShop 时只记一条日志并保持原有铜币显示，不会因 `NoClassDefFoundError` 崩客户端。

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

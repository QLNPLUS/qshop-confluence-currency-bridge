package com.qshop.confluence;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * QShop × Confluence 货币互通。
 *
 * <p>把一个 QShop 货币 id 绑定到 Confluence 的钱币系统上：</p>
 * <ul>
 *   <li>QShop 保存绑定货币的总余额，背包可容纳的部分显示为 Confluence 钱币；</li>
 *   <li>钱币超出当前背包容量的部分作为 QShop 储备，离线交易也走同一总账；</li>
 *   <li>钱币相关背包操作后同步到 QShop 总余额，并定期兜底检查；</li>
 *   <li>出售箱显示该货币的价格时改用 Confluence 面额格式；</li>
 *   <li>商店价格按铂金币 / 金币 / 银币 / 铜币面额显示（走 QShop 的价格显示钩子）。</li>
 * </ul>
 *
 * <p>钱包与交易入口全部通过 Mixin 接入 QShop，不改动 QShop 的钱包实现。价格显示是唯一的例外：
 * 它注册到 QShop 公开的 {@code QShopAddonApi#registerPriceDisplay}，因为 QShop 需要知道
 * “这个货币有面额”才能把格子、悬停与交易面板一起画对；旧版 QShop 没有该接口时自动跳过。</p>
 */
@Mod(QShopConfluenceMod.MODID)
public class QShopConfluenceMod {

    public static final String MODID = "qshop_confluence";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QShopConfluenceMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(BridgeEvents::onConfigLoading);
        modBus.addListener(BridgeEvents::onConfigReloading);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BridgeConfig.SPEC,
                "qshop-confluence-common.toml");
        MinecraftForge.EVENT_BUS.register(BridgeEvents.class);
        QShopPriceDisplayHook.register();
        logStartupState();
    }

    private void logStartupState() {
        boolean confluence = ConfluenceSupport.isLoaded();
        boolean qshop = ConfluenceSupport.qshopPresent();
        boolean sellbox = ConfluenceSupport.sellboxPresent();
        LOGGER.info("QShop Confluence Bridge: qshop={}, confluence={}, sellbox={}, currencyId='{}', includePiggyBank={}",
                qshop, confluence, sellbox, BridgeConfig.currencyId(), BridgeConfig.includePiggyBank());
        if (!confluence) {
            LOGGER.warn("QShop Confluence Bridge: 未检测到 Confluence，货币绑定不生效，配置的货币 id 会退化成普通 QShop 钱包货币。");
        }
        if (!sellbox) {
            LOGGER.info("QShop Confluence Bridge: 未检测到出售箱，价格格式兼容不会启用。");
        }
        verifyMixinTargetsLoaded();
    }

    /**
     * 主动加载混入目标类，让混入在启动阶段就应用；同时校验混入插件当初的判断。
     *
     * <p>插件在 Mixin prepare 阶段只能用不加载类的方式探测模组是否存在，万一那种探测
     * 失效（例如类加载器结构特殊），混入会被静默跳过。这里在 Mixin 已经就绪之后再用
     * 类加载复核一次，不一致就明确告警，而不是让玩家遇到"钱不生效"却查不出原因。</p>
     */
    private void verifyMixinTargetsLoaded() {
        checkTarget("com.qshop.wallet.WalletCapability");
        checkTarget("com.qshop.api.CurrencyService");
        if (ConfluenceSupport.sellboxPresent()) {
            checkTarget("com.qshop.sellbox.PriceQuote");
            if (ConfluenceSupport.isLoaded()) {
                checkTarget("com.qshop.sellbox.SellBoxPrices");
                checkTarget("com.qshop.sellbox.SellBoxSaleService");
                // Confluence 1.2.8 added NPCServiceMenu; loading the menu here proves the
                // @Shadow fields and the sell-price injection points still resolve.
                checkTarget("org.confluence.mod.common.entity.npc.trade.NPCTradeMenu");
            }
        }
    }

    private void checkTarget(String className) {
        try {
            Class.forName(className, false, QShopConfluenceMod.class.getClassLoader());
        } catch (Throwable throwable) {
            LOGGER.warn("QShop Confluence Bridge: 混入目标类 {} 无法加载，相关功能不会生效", className, throwable);
        }
    }
}

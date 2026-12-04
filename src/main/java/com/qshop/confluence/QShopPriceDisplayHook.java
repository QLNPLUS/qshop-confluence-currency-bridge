package com.qshop.confluence;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * 把 Confluence 面额显示注册进 QShop，同时不因 QShop 版本过旧而报错。
 *
 * <p>{@link ConfluencePriceDisplay} 实现的接口是 QShop 新增的；服务器上若还装着旧版
 * QShop，直接静态引用那个类会在类加载阶段抛 {@code NoClassDefFoundError}。所以这里全程反射：
 * 先用 {@link ConfluenceSupport#priceDisplaySupported()} 确认方法存在，再加载实现类，
 * 任何一步失败都只记一条日志，商店退回 QShop 原来的铜币数字。</p>
 */
public final class QShopPriceDisplayHook {

    private static final Logger LOGGER = LogUtils.getLogger();

    private QShopPriceDisplayHook() {
    }

    public static void register() {
        if (!ConfluenceSupport.qshopPresent()) {
            return;
        }
        if (!ConfluenceSupport.priceDisplaySupported()) {
            LOGGER.info("QShop Confluence Bridge: 当前 QShop 版本没有价格显示钩子，商店仍显示单一的最小单位数字。");
            return;
        }
        try {
            ClassLoader loader = QShopPriceDisplayHook.class.getClassLoader();
            Class<?> displayType = Class.forName("com.qshop.confluence.ConfluencePriceDisplay", true, loader);
            Object display = displayType.getField("INSTANCE").get(null);
            Class<?> apiType = Class.forName("com.qshop.api.QShopAddonApi", true, loader);
            Class<?> displayInterface = Class.forName("com.qshop.api.CurrencyPriceDisplay", true, loader);
            apiType.getMethod("registerPriceDisplay", displayInterface).invoke(null, display);
            LOGGER.info("QShop Confluence Bridge: 商店价格改按铂金币 / 金币 / 银币 / 铜币面额显示。");
        } catch (Throwable throwable) {
            LOGGER.warn("QShop Confluence Bridge: 价格显示钩子注册失败，商店仍显示单一的最小单位数字。", throwable);
        }
    }
}

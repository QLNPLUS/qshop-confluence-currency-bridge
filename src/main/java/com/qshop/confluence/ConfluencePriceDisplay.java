package com.qshop.confluence;

import com.qshop.api.CurrencyPriceDisplay;
import net.minecraft.network.chat.Component;

/**
 * QShop 商店价格按 Confluence 面额显示。
 *
 * <p>QShop 默认把价格画成一个扁平的最小单位数字（2200 → {@code 2.2K 铜币}）。
 * 这里改画成面额：悬停浮窗与交易面板给完整文本（{@code 2 金币 2 银币}），
 * 窄格子给紧凑文本（{@code 22 银}），每档用自己币种的颜色（与 Confluence 的价格 tooltip 一致）。</p>
 *
 * <p><b>只影响绘制。</b>金额、余额与交易校验一律仍按最小单位（铜币）计算，
 * 所以面额化不会四舍五入任何价格，也不会改变一次交易的结果。</p>
 *
 * <p>该类由 {@link QShopPriceDisplayHook} 反射加载：它引用的接口只在较新的 QShop
 * 里存在，直接静态引用会让旧版 QShop 在启动期抛 {@code NoClassDefFoundError}。</p>
 */
public final class ConfluencePriceDisplay implements CurrencyPriceDisplay {

    /**
     * 格子价格用 0.5 倍绘制：面额文本（{@code 18 银 60 铜}）比 QShop 原来的
     * {@code 2.2K 铜币} 宽，0.6 倍在最窄的 31px 格子里放不下第二档，铜会被裁掉。
     * 这个倍数只对绑定的货币生效，其他货币仍走 QShop 自己的 0.6。
     */
    private static final float COMPACT_SCALE = 0.5f;

    public static final ConfluencePriceDisplay INSTANCE = new ConfluencePriceDisplay();

    private ConfluencePriceDisplay() {
    }

    @Override
    public Component format(String currencyId, double amount, boolean compact, int compactBudgetPx) {
        if (!ConfluenceCurrencyBridge.bound(currencyId)) {
            // 不是绑定的货币（例如点数）：返回 null 交回 QShop 的默认格式
            return null;
        }
        return compact
                ? ConfluenceCurrencyFormat.toCompactComponent(amount, compactBudgetPx)
                : ConfluenceCurrencyFormat.toFullComponent(amount);
    }

    @Override
    public float compactScale(String currencyId) {
        return ConfluenceCurrencyBridge.bound(currencyId) ? COMPACT_SCALE : 0f;
    }
}

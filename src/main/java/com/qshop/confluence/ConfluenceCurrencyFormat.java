package com.qshop.confluence;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Confluence 面额文本。
 *
 * <p>Confluence 的钱是一个以铜币为单位的整数，100 铜 = 1 银，100 银 = 1 金，
 * 100 金 = 1 铂金。这里把它拆成"n 铂金币 n 金币 n 银币 n 铜币"，
 * 币名直接取 Confluence 物品的翻译键，因此跟随客户端语言。</p>
 */
public final class ConfluenceCurrencyFormat {

    public static final long COPPER_PER_SILVER = 100L;
    public static final long COPPER_PER_GOLD = 100L * 100L;
    public static final long COPPER_PER_PLATINUM = 100L * 100L * 100L;

    /** 从大到小；与 Confluence 的 CoinItem 面额一一对应。 */
    private static final String[] UNIT_KEYS = {
            "block.confluence.platinum_coin",
            "block.confluence.gold_coin",
            "block.confluence.silver_coin",
            "block.confluence.copper_coin",
    };
    private static final long[] UNIT_VALUES = {
            COPPER_PER_PLATINUM,
            COPPER_PER_GOLD,
            COPPER_PER_SILVER,
            1L,
    };
    /** 面额简称的翻译键；紧凑文本用，跟随客户端语言。 */
    private static final String[] SHORT_KEYS = {
            "qshop_confluence.unit.platinum_short",
            "qshop_confluence.unit.gold_short",
            "qshop_confluence.unit.silver_short",
            "qshop_confluence.unit.copper_short",
    };
    /** 各面额的显示色，与 Confluence 价格 tooltip 的配色一致。 */
    private static final int[] UNIT_COLORS = {-4_996_668, -3_891_380, -4_532_777, -3_837_899};
    /** MC 默认字体里一个空格的宽度。 */
    private static final int SPACE_WIDTH_PX = 4;

    /** 极值保护：超过这个铜币数就不再是 long 能精确表示的范围。 */
    private static final double MAX_COPPER = 9.0E18D;

    private ConfluenceCurrencyFormat() {
    }

    /** double 金额 → 铜币整数（向下取整，负数与 NaN 归零）。 */
    public static long toCopper(double amount) {
        if (!(amount > 0.0D) || Double.isNaN(amount)) {
            return 0L;
        }
        if (amount >= MAX_COPPER) {
            return Long.MAX_VALUE;
        }
        return (long) Math.floor(amount);
    }

    /** 把铜币总额拆成 Confluence 面额文本（可实现本地化，用于聊天/提示消息）。 */
    public static Component toComponent(double amount) {
        long copper = toCopper(amount);
        MutableComponent result = Component.empty();
        long remaining = copper;
        boolean first = true;
        for (int i = 0; i < UNIT_VALUES.length; i++) {
            long unit = UNIT_VALUES[i];
            long count = remaining / unit;
            remaining -= count * unit;
            if (count <= 0) {
                continue;
            }
            if (!first) {
                result.append(Component.literal(" "));
            }
            first = false;
            result.append(Component.literal(Long.toString(count) + " "))
                    .append(Component.translatable(UNIT_KEYS[i]));
        }
        if (first) {
            // 总额为 0：只显示"0 铜币"
            result.append(Component.literal("0 ")).append(Component.translatable(UNIT_KEYS[3]));
        }
        return result;
    }

    /** Formats a sell-price line exactly like Confluence's tooltip price components. */
    public static Component formatSellPrice(long copper) {
        long[] values = {COPPER_PER_PLATINUM, COPPER_PER_GOLD, COPPER_PER_SILVER, 1L};
        String[] keys = {
                "tooltip.price.platinum", "tooltip.price.gold",
                "tooltip.price.silver", "tooltip.price.copper"
        };
        MutableComponent result = Component.empty();
        long remaining = Math.max(0L, copper);
        for (int index = 0; index < values.length; index++) {
            long count = remaining / values[index];
            remaining %= values[index];
            if (count > 0L) {
                Style style = Style.EMPTY.withColor(UNIT_COLORS[index]);
                result.append(Component.literal(count + " ").withStyle(style))
                        .append(Component.translatable(keys[index]).withStyle(style));
            }
        }
        return result;
    }

    /**
     * 纯文本版本，给只接受 String 的接口用（例如出售箱的 {@code PriceQuote#formattedPrice}）。
     * 在客户端调用会按客户端语言解析。
     */
    public static String toPlainString(double amount) {
        return toComponent(amount).getString();
    }

    /**
     * 把铜币总额拆成 铂 / 金 / 银 / 铜 四档数量，顺序与 {@link #UNIT_VALUES} 一致。
     *
     * <p>纯算术、不碰翻译：这是面额显示的唯一定义处，负数按 0 处理。</p>
     */
    public static long[] denominations(long copper) {
        long[] counts = new long[UNIT_VALUES.length];
        long remaining = Math.max(0L, copper);
        for (int index = 0; index < UNIT_VALUES.length; index++) {
            counts[index] = remaining / UNIT_VALUES[index];
            remaining %= UNIT_VALUES[index];
        }
        return counts;
    }

    /**
     * 完整面额组件，用于悬停浮窗与交易面板（{@code 2 金币 2 银币}）。
     *
     * <p>每一档用自己币种的颜色，与 Confluence 的价格 tooltip 一致。</p>
     */
    public static Component toFullComponent(double amount) {
        long[] counts = denominations(toCopper(amount));
        MutableComponent result = Component.empty();
        boolean first = true;
        for (int index = 0; index < counts.length; index++) {
            if (counts[index] <= 0L) {
                continue;
            }
            Style style = denominationStyle(index);
            if (!first) {
                result.append(Component.literal(" "));
            }
            result.append(Component.literal(counts[index] + " ").withStyle(style))
                    .append(Component.translatable(UNIT_KEYS[index]).withStyle(style));
            first = false;
        }
        if (first) {
            Style style = denominationStyle(UNIT_KEYS.length - 1);
            result.append(Component.literal("0 ").withStyle(style))
                    .append(Component.translatable(UNIT_KEYS[UNIT_KEYS.length - 1]).withStyle(style));
        }
        return result;
    }

    /**
     * 紧凑面额组件，用于窄格子：币名用简称，数值与单位之间、各档之间都留一个空格
     * （{@code 18 银 60 铜}），每档带自己的币种颜色。
     *
     * <p>从大面额开始逐级追加，若再加下一档会超出 {@code budgetPx} 像素宽就停下，保留已经放下的
     * 高位面额——格子里省掉的只是更小的零头，悬停浮窗仍给出完整值。</p>
     *
     * <p>宽度按 MC 默认字体估算：汉字 9px、半角数字 6px、空格 4px。预算由 QShop 按格子宽度给出，
     * 所以这里能跟着布局（7x3 / 8x4）一起收放。</p>
     */
    public static Component toCompactComponent(double amount, int budgetPx) {
        long[] counts = denominations(toCopper(amount));
        MutableComponent result = Component.empty();
        int used = 0;
        boolean first = true;
        for (int index = 0; index < counts.length; index++) {
            long count = counts[index];
            if (count <= 0L) {
                continue;
            }
            String unit = shortUnitName(index);
            int partWidth = estimatedWidth(Long.toString(count)) + SPACE_WIDTH_PX + estimatedWidth(unit);
            if (!first && used + SPACE_WIDTH_PX + partWidth > budgetPx) {
                break;
            }
            Style style = denominationStyle(index);
            if (!first) {
                result.append(Component.literal(" "));
                used += SPACE_WIDTH_PX;
            }
            result.append(Component.literal(count + " ").withStyle(style))
                    .append(Component.literal(unit).withStyle(style));
            used += partWidth;
            first = false;
        }
        if (first) {
            Style style = denominationStyle(counts.length - 1);
            result.append(Component.literal("0 ").withStyle(style))
                    .append(Component.literal(shortUnitName(counts.length - 1)).withStyle(style));
        }
        return result;
    }

    private static Style denominationStyle(int index) {
        return Style.EMPTY.withColor(UNIT_COLORS[index]);
    }

    /** 面额简称；取本模组的翻译键，因此跟随客户端语言。 */
    private static String shortUnitName(int index) {
        return Component.translatable(SHORT_KEYS[index]).getString();
    }

    private static int estimatedWidth(CharSequence text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += text.charAt(i) < 0x80 ? (text.charAt(i) == ' ' ? SPACE_WIDTH_PX : 6) : 9;
        }
        return width;
    }
}

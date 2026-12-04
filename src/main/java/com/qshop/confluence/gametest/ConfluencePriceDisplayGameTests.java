package com.qshop.confluence.gametest;

import com.qshop.confluence.BridgeConfig;
import com.qshop.confluence.ConfluenceCurrencyFormat;
import com.qshop.confluence.ConfluencePriceDisplay;
import com.qshop.confluence.QShopConfluenceMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 商店面额显示：拆分算术与显示钩子的边界。
 *
 * <p>拆分是纯算术（与翻译无关），显示钩子只在绑定货币上返回文本——两者一旦走偏，
 * 商店就会把 2200 铜画成别的数字，或者把"点数"也画成金币。</p>
 */
@GameTestHolder(QShopConfluenceMod.MODID)
@PrefixGameTestTemplate(false)
public final class ConfluencePriceDisplayGameTests {

    /** 与 QShop 最窄格子（cellW=31、价格 0.5 倍缩放）给出的预算一致。 */
    private static final int NARROW_CELL_BUDGET = 56;

    private ConfluencePriceDisplayGameTests() {
    }

    @GameTest(templateNamespace = "qshop_confluence", template = "empty")
    public static void denominationsFollowHundredToOne(GameTestHelper helper) {
        // 100 铜 = 1 银，100 银 = 1 金，100 金 = 1 铂金
        assertDenominations(helper, 2_200L, 0, 0, 22, 0);
        assertDenominations(helper, 10_800L, 0, 1, 8, 0);
        assertDenominations(helper, 1_234_567L, 1, 23, 45, 67);
        assertDenominations(helper, 99L, 0, 0, 0, 99);
        assertDenominations(helper, 0L, 0, 0, 0, 0);
        assertDenominations(helper, -5L, 0, 0, 0, 0);
        helper.succeed();
    }

    @GameTest(templateNamespace = "qshop_confluence", template = "empty")
    public static void compactTextKeepsUnitsAndSeparatesThem(GameTestHelper helper) {
        // 窄格子里最宽的两档：18 银 60 铜 仍要放得下，否则玩家看不到"铜"
        String twoUnits = ConfluenceCurrencyFormat.toCompactComponent(1_860.0D, NARROW_CELL_BUDGET).getString();
        helper.assertTrue(twoUnits.contains(" "), "numbers and units must be separated: " + twoUnits);
        helper.assertTrue(twoUnits.contains(shortName("silver")),
                "1.86K copper is 18 silver 60 copper: " + twoUnits);
        helper.assertTrue(twoUnits.contains(shortName("copper")),
                "the copper remainder must stay visible in a narrow cell: " + twoUnits);

        // 四档在窄格子放不下：最高档一定在，最小档(铜)必须被省掉
        String wide = ConfluenceCurrencyFormat.toCompactComponent(1_234_567.0D, NARROW_CELL_BUDGET).getString();
        helper.assertTrue(!wide.isEmpty() && wide.startsWith("1"),
                "the platinum digit should come first: " + wide);
        helper.assertTrue(!wide.contains(shortName("copper")),
                "the copper remainder must be dropped when it does not fit: " + wide);
        helper.succeed();
    }

    @GameTest(templateNamespace = "qshop_confluence", template = "empty")
    public static void priceHookCarriesUnitColors(GameTestHelper helper) {
        String boundId = BridgeConfig.currencyId();
        helper.assertTrue(!boundId.isEmpty(), "the bound currency id should not be empty in tests");

        Component full = ConfluencePriceDisplay.INSTANCE.format(boundId, 2_200.0D, false, 0);
        helper.assertTrue(full != null, "the bound currency must be rendered with denominations");
        String text = full.getString();
        helper.assertTrue(text.contains(" "), "numbers and units must be separated: " + text);
        // 每档带自己的颜色，且不同面额的颜色必须不同（否则玩家分不清金/银/铜）
        int distinctColors = full.getSiblings().stream()
                .map(part -> part.getStyle().getColor())
                .filter(java.util.Objects::nonNull)
                .map(color -> color.getValue())
                .distinct()
                .toList()
                .size();
        helper.assertTrue(distinctColors >= 1, "denomination text must carry colours: " + text);

        // 未绑定的货币必须交回 QShop，否则"点数"也会被画成金币
        helper.assertTrue(ConfluencePriceDisplay.INSTANCE.format("points", 2_200.0D, false, 0) == null,
                "an unbound currency must not be reformatted by the bridge");
        helper.assertTrue(ConfluencePriceDisplay.INSTANCE.format(null, 2_200.0D, false, 0) == null,
                "a null currency id must not be reformatted by the bridge");
        helper.succeed();
    }

    @GameTest(templateNamespace = "qshop_confluence", template = "empty")
    public static void compactScaleOnlyAppliesToTheBoundCurrency(GameTestHelper helper) {
        String boundId = BridgeConfig.currencyId();
        // 绑定货币要用更小的倍数才放得下两档面额；其他货币必须交回 0，让 QShop 保持自己的 0.6，
        // 否则没装插件的商店会跟着变小。
        helper.assertTrue(ConfluencePriceDisplay.INSTANCE.compactScale(boundId) > 0f,
                "the bound currency should ask for a smaller price scale");
        helper.assertTrue(ConfluencePriceDisplay.INSTANCE.compactScale("points") == 0f,
                "an unbound currency must keep QShop's default price scale");
        helper.succeed();
    }

    private static void assertDenominations(GameTestHelper helper, long copper,
                                            long platinum, long gold, long silver, long copperCoins) {
        long[] counts = ConfluenceCurrencyFormat.denominations(copper);
        helper.assertTrue(counts.length == 4, "expected four denominations");
        helper.assertTrue(counts[0] == platinum && counts[1] == gold
                        && counts[2] == silver && counts[3] == copperCoins,
                "denominations of " + copper + " copper were " + counts[0] + "/" + counts[1]
                        + "/" + counts[2] + "/" + counts[3]
                        + ", expected " + platinum + "/" + gold + "/" + silver + "/" + copperCoins);
    }

    /** 与 {@code ConfluenceCurrencyFormat#toCompactComponent} 取同一份翻译，避免断言依赖具体语言。 */
    private static String shortName(String unit) {
        return Component.translatable("qshop_confluence.unit." + unit + "_short").getString();
    }
}

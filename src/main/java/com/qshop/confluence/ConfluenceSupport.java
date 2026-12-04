package com.qshop.confluence;

/**
 * 模组存在性探测。
 *
 * <p><b>存在两条完全不同的探测路径，不要混用：</b></p>
 * <ul>
 *   <li>{@link #modPresent} — 给 Mixin 配置准备阶段用。它<em>不能</em>加载目标类：
 *       在 prepare 阶段把目标类定义出来，会让这个类在 Mixin 准备好之前就被加载，
 *       结果就是混入永远不会应用（而且不报错）。所以这里走资源查找/模组列表。</li>
 *   <li>{@link #classPresent} — 运行时用，直接类加载，结果会缓存。</li>
 * </ul>
 *
 * <p>Confluence / 出售箱都按“可选”处理：缺少时相关功能静默关闭，而不是启动崩溃。</p>
 */
public final class ConfluenceSupport {

    public static final String QSHOP_PROBE = "com/qshop/wallet/WalletCapability.class";
    public static final String SELLBOX_PROBE = "com/qshop/sellbox/PriceQuote.class";
    public static final String CONFLUENCE_PROBE = "org/confluence/mod/util/PlayerUtils.class";

    private static volatile Boolean confluenceLoaded;
    private static volatile Boolean qshopLoaded;
    private static volatile Boolean sellboxLoaded;

    private ConfluenceSupport() {
    }

    public static boolean isLoaded() {
        Boolean cached = confluenceLoaded;
        if (cached == null) {
            cached = classPresent("org.confluence.mod.util.PlayerUtils");
            confluenceLoaded = cached;
        }
        return cached;
    }

    public static boolean qshopPresent() {
        Boolean cached = qshopLoaded;
        if (cached == null) {
            cached = classPresent("com.qshop.wallet.WalletCapability");
            qshopLoaded = cached;
        }
        return cached;
    }

    public static boolean sellboxPresent() {
        Boolean cached = sellboxLoaded;
        if (cached == null) {
            cached = classPresent("com.qshop.sellbox.PriceQuote");
            sellboxLoaded = cached;
        }
        return cached;
    }

    /** 会加载类的探测，只允许在 Mixin 配置准备阶段之后调用。 */
    public static boolean classPresent(String className) {
        try {
            Class.forName(className, false, ConfluenceSupport.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 运行时探测 QShop 是否提供价格显示钩子。
     *
     * <p>不比对版本号，直接看方法在不在——版本号可能被改，方法签名不会骗人。
     * 旧版 QShop 缺这个方法时返回 {@code false}，调用方据此跳过注册，
     * 商店继续用 QShop 原来的铜币数字。</p>
     */
    public static boolean priceDisplaySupported() {
        try {
            ClassLoader loader = ConfluenceSupport.class.getClassLoader();
            Class<?> displayInterface = Class.forName("com.qshop.api.CurrencyPriceDisplay", false, loader);
            Class<?> apiType = Class.forName("com.qshop.api.QShopAddonApi", false, loader);
            apiType.getMethod("registerPriceDisplay", displayInterface);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 不会加载类的探测，可以安全地在 Mixin 配置准备阶段调用。
     *
     * <p>先查 Forge 的模组列表（最权威），拿不到时退回资源查找。</p>
     */
    public static boolean modPresent(String modId, String classResource) {
        Boolean byModList = modListCheck(modId);
        if (byModList != null) {
            return byModList;
        }
        return resourcePresent(classResource);
    }

    /** 只按资源路径查找 class 文件，不触发类加载。 */
    public static boolean resourcePresent(String classResource) {
        try {
            ClassLoader loader = ConfluenceSupport.class.getClassLoader();
            return loader != null && loader.getResource(classResource) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** @return 能确定时返回结果；模组列表尚未建立时返回 null。 */
    private static Boolean modListCheck(String modId) {
        try {
            net.minecraftforge.fml.ModList modList = net.minecraftforge.fml.ModList.get();
            if (modList != null) {
                return modList.getModContainerById(modId).isPresent();
            }
        } catch (Throwable ignored) {
            // ModList 还没建立，继续往下试
        }
        try {
            net.minecraftforge.fml.loading.LoadingModList loading = net.minecraftforge.fml.loading.LoadingModList.get();
            if (loading != null) {
                return loading.getModFileById(modId) != null;
            }
        } catch (Throwable ignored) {
            // 同上
        }
        return null;
    }

    /** Confluence 存放通用配置的类名，1.2.13 起从 {@code CommonConfigs} 改名为 {@code ModCommonConfigs}。 */
    private static final String[] COMMON_CONFIG_CLASSES = {
            "org.confluence.mod.common.ModCommonConfigs",
            "org.confluence.mod.common.CommonConfigs",
    };

    private static volatile Object playerDropsMoneyValue;
    private static volatile boolean playerDropsMoneyResolved;

    /**
     * Confluence 的 {@code playerDropsMoney}（默认 true）。
     *
     * <p>{@code false} 时 Confluence 自己在死亡里直接 return，但<b>原版死亡战利品不看这个开关</b>：
     * 主背包里的钱币照样会变成掉落物。桥接必须按同一个开关兜底，否则玩家会看到“钱还在身上，
     * 地上却多出一份”。读不到配置（旧版本或字段改名）时按 Confluence 的默认值 true 处理。</p>
     *
     * <p>Confluence 1.2.13 把 {@code CommonConfigs} 改名为 {@code ModCommonConfigs}（字段名未变），
     * 两个类名按顺序尝试，所以同一个 jar 仍能服务旧版本。</p>
     */
    /**
     * Confluence 的 {@code PLAYER_DROPS_MONEY} 配置项，读不到时返回 {@code null}。
     *
     * <p>类名候选见 {@link #COMMON_CONFIG_CLASSES}：字段名在 1.2.13 没变，只是外层配置类改了名。</p>
     */
    public static net.minecraftforge.common.ForgeConfigSpec.BooleanValue playerDropsMoneySetting() {
        for (String className : COMMON_CONFIG_CLASSES) {
            try {
                Class<?> type = Class.forName(className);
                Object value = type.getField("PLAYER_DROPS_MONEY").get(null);
                if (value instanceof net.minecraftforge.common.ForgeConfigSpec.BooleanValue booleanValue) {
                    return booleanValue;
                }
            } catch (Throwable ignored) {
                // 换成下一个候选类名。
            }
        }
        return null;
    }

    private static Object readPlayerDropsMoney() {
        return playerDropsMoneySetting();
    }

    public static boolean playerDropsMoney() {
        if (!playerDropsMoneyResolved) {
            synchronized (ConfluenceSupport.class) {
                if (!playerDropsMoneyResolved) {
                    playerDropsMoneyValue = readPlayerDropsMoney();
                    playerDropsMoneyResolved = true;
                }
            }
        }
        Object value = playerDropsMoneyValue;
        if (value == null) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(value.getClass().getMethod("get").invoke(value));
        } catch (Throwable ignored) {
            return true;
        }
    }
    }

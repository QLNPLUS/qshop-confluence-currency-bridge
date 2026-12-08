package com.qshop.confluence.mixin.sellbox;

import com.qshop.confluence.BridgeConfig;
import com.qshop.confluence.ConfluenceCurrencyBridge;
import com.qshop.confluence.ConfluenceCurrencyFormat;
import com.qshop.confluence.ConfluenceMessages;
import com.qshop.currency.CurrencyRegistry;
import com.qshop.sellbox.SellBoxSaleService;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * 出售箱自动出售后的聊天/物品栏提示，价格改用 Confluence 面额格式。
 */
@Mixin(value = SellBoxSaleService.class, remap = false)
public abstract class SellBoxSaleServiceMixin {

    @Redirect(method = "sellContents",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"),
            remap = false, require = 0)
    private static MutableComponent qshop_confluence$soldMessage(String key, Object[] args) {
        return ConfluenceMessages.rewrite(key, args, "qshop_sellbox.message.sold");
    }

    /** SellBox 2.0.0+ 统一通过 buildSoldMessage 构造单货币/多货币出售提示。 */
    @Inject(method = "buildSoldMessage", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void qshop_confluence$soldMessageV2(String singleKey, String multiKey,
                                                       int itemCount, Map<String, Double> earnings,
                                                       CallbackInfoReturnable<Component> cir) {
        if (!BridgeConfig.sellboxPriceFormat() || !ConfluenceCurrencyBridge.active()
                || earnings == null || earnings.isEmpty()) {
            return;
        }
        boolean hasBound = false;
        for (String id : earnings.keySet()) {
            if (ConfluenceCurrencyBridge.bound(id)) {
                hasBound = true;
                break;
            }
        }
        if (!hasBound) {
            return;
        }
        if (earnings.size() == 1) {
            Map.Entry<String, Double> first = earnings.entrySet().iterator().next();
            cir.setReturnValue(Component.translatable(singleKey, itemCount,
                    ConfluenceCurrencyFormat.toComponent(first.getValue()), ""));
            return;
        }
        MutableComponent summary = Component.empty();
        int i = 0;
        for (Map.Entry<String, Double> e : earnings.entrySet()) {
            if (i++ > 0) summary.append(Component.literal(", "));
            if (ConfluenceCurrencyBridge.bound(e.getKey())) {
                summary.append(ConfluenceCurrencyFormat.toComponent(e.getValue()));
            } else {
                summary.append(CurrencyRegistry.formatWithUnitComponent(e.getKey(), e.getValue(), false));
            }
        }
        cir.setReturnValue(Component.translatable(multiKey, itemCount, summary));
    }
}

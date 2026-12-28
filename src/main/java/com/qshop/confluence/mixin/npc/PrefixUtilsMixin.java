package com.qshop.confluence.mixin.npc;

import com.qshop.confluence.ConfluenceSellBoxPrices;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.util.PrefixUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Uses linked QShop prices as the Goblin Tinker's reforge-cost base. */
@Mixin(value = PrefixUtils.class, remap = false)
public abstract class PrefixUtilsMixin {

    // Confluence 1.2.15 and older read the reforge base through ValueComponent#getValue(int).
    // 1.2.16 moved the roll into the NPCMood-aware overload and reads a long via getValueLong;
    // both hooks carry require = 0 so either version takes its own path.
    @Redirect(method = "getReforgeCost(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)I",
            at = @At(value = "INVOKE", target = "Lorg/confluence/mod/common/component/ValueComponent;"
                    + "getValue(Lnet/minecraft/world/item/ItemStack;I)I"),
            remap = false, require = 0)
    private static int qshop_confluence$useLinkedPrice(ItemStack stack, int nativeFallback) {
        // The redirected argument is only getValue's default (5000), not its computed result.
        int nativePrice = ValueComponent.getValue(stack, nativeFallback);
        return ConfluenceSellBoxPrices.reforgeBasePrice(stack, nativePrice);
    }

    @Redirect(method = "getReforgeCost(Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/item/ItemStack;Lorg/confluence/mod/common/entity/npc/mood/NPCMood;)I",
            at = @At(value = "INVOKE", target = "Lorg/confluence/mod/common/component/ValueComponent;"
                    + "getValueLong(Lnet/minecraft/world/item/ItemStack;I)J"),
            remap = false, require = 0)
    private static long qshop_confluence$useLinkedPriceLong(ItemStack stack, int nativeFallback) {
        long nativePrice = ValueComponent.getValueLong(stack, nativeFallback);
        return ConfluenceSellBoxPrices.reforgeBasePrice(stack, (int) Math.min(Integer.MAX_VALUE, nativePrice));
    }
}

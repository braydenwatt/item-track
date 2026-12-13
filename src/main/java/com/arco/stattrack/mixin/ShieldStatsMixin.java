package com.arco.stattrack.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.arco.stattrack.util.statTrackLore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlocksAttacks.class)
abstract class ShieldStatsMixin {
    @Inject(method = "hurtBlockingItem", at = @At("HEAD"))
    private void stattrack$countBlockedDamage(Level level, ItemStack item, LivingEntity holder,
                                              InteractionHand hand, float damage, CallbackInfo info) {
        if (holder instanceof ServerPlayer player && item.is(Items.SHIELD)) {
            statTrackLore.onShieldDamageBlocked(player, item, damage);
        }
    }
}

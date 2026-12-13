package com.arco.stattrack.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import com.arco.stattrack.ItemLore;
import com.arco.stattrack.util.statTrackLore;

@Mixin(LivingEntity.class)
public class EntityDeathMixin {

    @Inject(method = "die", at = @At("HEAD"))
    private void onLivingDeath(DamageSource damageSource, CallbackInfo ci) {
        LivingEntity victim = (LivingEntity) (Object) this;

        if (damageSource.getEntity() instanceof ServerPlayer player) {
            statTrackLore.onEntityKilledWithLoredTool(player, player.level(), victim, player.getMainHandItem());
        }
    }
}
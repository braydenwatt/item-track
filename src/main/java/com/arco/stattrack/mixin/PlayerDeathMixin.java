package com.arco.stattrack.mixin;

import com.arco.stattrack.util.statTrackLore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import com.arco.stattrack.ItemLore;

@Mixin(ServerPlayer.class)
public class PlayerDeathMixin {

    @Inject(method = "die", at = @At("HEAD"))
    private void onPlayerDeath(DamageSource damageSource, CallbackInfo ci) {
        ServerPlayer victim = (ServerPlayer) (Object) this;

        if (damageSource.getEntity() instanceof ServerPlayer player) {
            statTrackLore.onEntityKilledWithLoredTool(player, player.level(), victim, player.getMainHandItem());
        }
    }
}
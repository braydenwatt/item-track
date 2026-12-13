package com.arco.stattrack.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.arco.stattrack.util.statTrackLore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class WalkingStatsMixin {
    @Inject(method = "awardStat(Lnet/minecraft/stats/Stat;I)V", at = @At("TAIL"))
    private void stattrack$countGroundTravel(Stat<?> stat, int amount, CallbackInfo info) {
        if (stat.getType() != Stats.CUSTOM) return;
        ServerPlayer player = (ServerPlayer) (Object) this;
        var boots = player.getItemBySlot(EquipmentSlot.FEET);

        if (Stats.JUMP.equals(stat.getValue())) {
            statTrackLore.onJumps(player, boots, amount);
        } else if (Stats.WALK_ONE_CM.equals(stat.getValue()) || Stats.SPRINT_ONE_CM.equals(stat.getValue())) {
            statTrackLore.onDistanceTraveled(player, boots, amount);
            statTrackLore.onDistanceTraveled(player, player.getItemBySlot(EquipmentSlot.LEGS), amount);
        }
    }
}

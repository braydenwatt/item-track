package com.arco.stattrack.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.arco.stattrack.util.statTrackLore;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LootTable.class)
abstract class FishingTreasureMixin {
    @ModifyVariable(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> stattrack$countTreasure(Consumer<ItemStack> output, LootContext context) {
        if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof FishingHook hook)
                || !(hook.getPlayerOwner() instanceof ServerPlayer player)
                || !(context.getOptional(LootContextParams.TOOL) instanceof ItemStack rod)
                || !rod.is(Items.FISHING_ROD)
                || (Object) this != context.getLevel().getServer().reloadableRegistries()
                        .getLootTable(BuiltInLootTables.FISHING_TREASURE)) return output;

        boolean[] counted = {false};
        return item -> {
            output.accept(item);
            if (!counted[0] && !item.isEmpty()) {
                counted[0] = true;
                statTrackLore.onTreasureCaught(player, rod);
            }
        };
    }
}

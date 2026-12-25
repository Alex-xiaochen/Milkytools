package com.milky.milkytools.features;

import com.milky.milkytools.config.Configs;
import com.milky.milkytools.network.ProjectionPickNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Litematica schematic middle-click integration for Carpet-HYW-Addition's fake-player mail
 * pickup.
 * <p>
 * When the player middle-clicks a schematic block and does not have the corresponding item
 * in the inventory, ask the server to fetch it from the storage. The schematic block is
 * client-side only, so the server's normal pick-block event never sees it.
 */
public final class ProjectionPickSupport {
    private ProjectionPickSupport() {
    }

    public static void onLitematicaPickBlock(ItemStack stack) {
        if (!Configs.PROJECTION_PICK_FROM_STORAGE.getBooleanValue()) {
            return;
        }
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null || client.level == null) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        if (player.getInventory().contains(s -> !s.isEmpty() && s.getItem() == stack.getItem())) {
            return;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        ProjectionPickNetwork.request(itemId);
    }
}

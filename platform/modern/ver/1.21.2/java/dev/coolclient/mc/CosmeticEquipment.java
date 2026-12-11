package dev.coolclient.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.UUID;

/**
 * Tells the cosmetics renderer whether a player already wears a helmet / chestplate.
 * Minecraft 1.21.2 and 1.21.3 render states do not carry the equipment yet, so this version
 * reads it from the player entity instead.
 */
public final class CosmeticEquipment {
    private CosmeticEquipment() {}

    public static boolean wearingHelmet(PlayerRenderState state, UUID id) {
        return wearing(id, EquipmentSlot.HEAD);
    }

    public static boolean wearingChestplate(PlayerRenderState state, UUID id) {
        return wearing(id, EquipmentSlot.CHEST);
    }

    private static boolean wearing(UUID id, EquipmentSlot slot) {
        if (Minecraft.getInstance().level == null) return false;
        AbstractClientPlayer player = Minecraft.getInstance().level.getPlayerByUUID(id);
        return player != null && !player.getItemBySlot(slot).isEmpty();
    }
}

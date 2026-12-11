package dev.coolclient.mc;

import net.minecraft.client.renderer.entity.state.PlayerRenderState;

import java.util.UUID;

/** Tells the cosmetics renderer whether a player already wears a helmet / chestplate. */
public final class CosmeticEquipment {
    private CosmeticEquipment() {}

    public static boolean wearingHelmet(PlayerRenderState state, UUID id) {
        return !state.headEquipment.isEmpty();
    }

    public static boolean wearingChestplate(PlayerRenderState state, UUID id) {
        return !state.chestEquipment.isEmpty();
    }
}

package dev.coolclient.mc;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.util.UUID;

/** Tells the cosmetics renderer whether a player already wears a helmet / chestplate. */
public final class CosmeticEquipment {
    private CosmeticEquipment() {}

    public static boolean wearingHelmet(AvatarRenderState state, UUID id) {
        return !state.headEquipment.isEmpty();
    }

    public static boolean wearingChestplate(AvatarRenderState state, UUID id) {
        return !state.chestEquipment.isEmpty();
    }
}

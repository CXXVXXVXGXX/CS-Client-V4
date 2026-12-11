package dev.coolclient.mc.mixin;

import dev.coolclient.mc.CoolPlayerState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.UUID;

@Mixin(AvatarRenderState.class)
public abstract class PlayerRenderStateMixin implements CoolPlayerState {
    @Unique private UUID cool$uuid;
    @Unique private boolean cool$flying;

    @Override public UUID cool$uuid() { return cool$uuid; }

    @Override public void cool$setUuid(UUID uuid) { cool$uuid = uuid; }

    @Override public boolean cool$flying() { return cool$flying; }

    @Override public void cool$setFlying(boolean flying) { cool$flying = flying; }
}

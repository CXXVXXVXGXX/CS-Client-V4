package dev.coolclient.mc;

import com.mojang.authlib.exceptions.AuthenticationException;
import dev.coolclient.core.api.Feature;
import dev.coolclient.core.api.GameState;
import dev.coolclient.core.api.Input;
import dev.coolclient.core.api.Platform;
import dev.coolclient.core.api.Textures;
import dev.coolclient.core.api.VanillaScreen;
import dev.coolclient.core.gui.UIScreen;
import dev.coolclient.core.util.Log;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.io.File;
import java.util.EnumSet;
import java.util.Set;

public final class PlatformImpl implements Platform {
    private static final Set<Feature> FEATURES = EnumSet.of(Feature.OFFHAND, Feature.TOTEMS, Feature.SHIELDS,
            Feature.COOLDOWNS, Feature.END_CRYSTALS, Feature.ELYTRA, Feature.TEXTURE_ANIMATIONS, Feature.MOTION_BLUR,
            Feature.ATTACK_COOLDOWN, Feature.SHULKER_BOXES);

    public static final TexturesImpl TEXTURES = new TexturesImpl();
    public static final RendererImpl RENDERER = new RendererImpl(TEXTURES);
    public static boolean textureAnimations = true;
    private final GameStateImpl game = new GameStateImpl();
    private final InputImpl input = new InputImpl();

    private static Minecraft mc() { return Minecraft.getInstance(); }

    @Override public String minecraftVersion() { return "1.21.4"; }

    @Override public boolean supports(Feature feature) { return FEATURES.contains(feature); }

    @Override public File gameDir() { return FabricLoader.getInstance().getGameDir().toFile(); }

    @Override public GameState game() { return game; }

    @Override public Textures textures() { return TEXTURES; }

    @Override public Input input() { return input; }

    @Override
    public void openScreen(UIScreen screen) {
        mc().gui.setScreen(screen == null ? null : new CoolScreen(screen));
    }

    @Override
    public boolean isLoading() {
        return mc().gui.overlay() != null;
    }

    @Override
    public UIScreen currentScreen() {
        Screen s = mc().gui.screen();
        return s instanceof CoolScreen ? ((CoolScreen) s).ui : null;
    }

    @Override public boolean anyScreenOpen() { return mc().gui.screen() != null; }

    @Override
    public void openVanilla(VanillaScreen screen, UIScreen parent) {
        Screen p = parent == null ? null : new CoolScreen(parent);
        Minecraft mc = mc();
        switch (screen) {
            case SINGLEPLAYER: mc.gui.setScreen(new SelectWorldScreen(p)); break;
            case MULTIPLAYER: mc.gui.setScreen(new JoinMultiplayerScreen(p)); break;
            case OPTIONS: mc.gui.setScreen(new OptionsScreen(p, mc.options, false)); break;
            case LANGUAGE: mc.gui.setScreen(new LanguageSelectScreen(p, mc.options, mc.getLanguageManager())); break;
            case CONTROLS: mc.gui.setScreen(new KeyBindsScreen(p, mc.options)); break;
            case RESOURCE_PACKS: mc.gui.setScreen(new OptionsScreen(p, mc.options, false)); break;
            default: mc.gui.setScreen(null); break;
        }
    }

    @Override public void quit() { mc().stop(); }

    @Override public String clipboard() { return mc().keyboardHandler.getClipboard(); }

    @Override public void setClipboard(String text) { mc().keyboardHandler.setClipboard(text); }

    @Override public void openUrl(String url) { // no OS opener on 26.x (SDL); link opening is unavailable }

    @Override public void openFolder(File folder) { // no OS opener on 26.x (SDL); folder opening is unavailable }

    @Override
    public void sendChat(String message) {
        if (mc().player == null) return;
        if (message.startsWith("/")) mc().player.connection.sendCommand(message.substring(1));
        else mc().player.connection.sendChat(message);
    }

    @Override
    public void showChat(String message) {
        mc().gui.hud.getChat().addMessage(Component.literal(message));
    }

    @Override
    public boolean joinSession(String serverId) {
        User u = mc().getUser();
        String token = u.getAccessToken();
        if (token == null || token.length() < 20) return false;
        try {
            mc().services().sessionService().joinServer(u.getProfileId(), token, serverId);
            return true;
        } catch (AuthenticationException e) {
            Log.warn("Mojang session join failed: " + e.getMessage());
            return false;
        }
    }

    @Override
    public void playClickSound() {
        mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override public void setTextureAnimations(boolean enabled) { textureAnimations = enabled; }

    /** The local player's selected stack. */
    public static dev.coolclient.core.api.ItemRef held() {
        return mc().player == null ? dev.coolclient.core.api.ItemRef.EMPTY : ItemRefImpl.of(mc().player.getMainHandItem());
    }

    /** The multiplayer server last joined, for Reconnect. */
    public static net.minecraft.client.multiplayer.ServerData lastServer;

    @Override public String gpuName() {
        String s = org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_RENDERER);
        return s == null ? "unknown" : s;
    }

    @Override
    public File singleplayerWorldDir() {
        net.minecraft.client.server.IntegratedServer s = mc().getSingleplayerServer();
        if (s == null) return null;
        return s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().toFile();
    }

    @Override public boolean canReconnect() { return lastServer != null; }

    @Override
    public void reconnect() {
        net.minecraft.client.multiplayer.ServerData d = lastServer;
        if (d == null) return;
        Screen parent = new JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen());
        net.minecraft.client.gui.screens.ConnectScreen.startConnecting(parent, mc(),
                net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(d.ip), d, false, null);
    }
}

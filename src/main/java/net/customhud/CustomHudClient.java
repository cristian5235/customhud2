package net.customhud;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

public class CustomHudClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.of("customhud", "hud"),
                (ctx, tick) -> HudRenderer.render(ctx, MinecraftClient.getInstance()));

        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, original -> (ctx, tick) -> {
            if (HudConfig.INSTANCE.customTabList) TabList.render(ctx, MinecraftClient.getInstance());
            else original.render(ctx, tick);
        });

        // hide vanilla top-right effect icons (we draw our own tiles); inventory effect cards stay vanilla
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, original -> (ctx, tick) -> {
            if (!HudConfig.INSTANCE.effectsEnabled) original.render(ctx, tick);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("hudedit").executes(c -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    mc.send(() -> mc.setScreen(new HudEditScreen()));
                    return Command.SINGLE_SUCCESS;
                })));

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            if (HudConfig.INSTANCE.forceGuiScale3) {
                mc.options.getGuiScale().setValue(3);
                mc.onResolutionChanged();
            }
        });
    }
}

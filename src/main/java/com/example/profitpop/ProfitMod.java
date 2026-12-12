package com.example.profitpop;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ProfitMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Server plugin messages (like shop/auction messages) usually arrive as "game" messages.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) ProfitTracker.onMessage(message.getString());
        });
        // Some servers send them as normal chat instead, so listen to both.
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) ->
                ProfitTracker.onMessage(message.getString()));

        HudElementRegistry.addLast(Identifier.of("profitpop", "popup"), ProfitAnimation::render);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("profit")
                        // /profit test  -> preview the animation
                        .then(ClientCommandManager.literal("test").executes(ctx -> {
                            ProfitAnimation.trigger(1_250_000, "Test Item");
                            return 1;
                        }))
                        // /profit debug -> prints every chat message to the log so you can fix the patterns
                        .then(ClientCommandManager.literal("debug").executes(ctx -> {
                            ProfitTracker.debug = !ProfitTracker.debug;
                            ctx.getSource().sendFeedback(Text.literal(
                                    "ProfitPop debug: " + (ProfitTracker.debug ? "ON" : "OFF")));
                            return 1;
                        }))
                        // /profit reset -> forget all tracked purchases
                        .then(ClientCommandManager.literal("reset").executes(ctx -> {
                            ProfitTracker.reset();
                            ctx.getSource().sendFeedback(Text.literal("ProfitPop: tracked purchases cleared."));
                            return 1;
                        }))));
    }
}

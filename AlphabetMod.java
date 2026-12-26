package ru.alphabet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class AlphabetMod implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(StartPayload.TYPE, StartPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(StartPayload.TYPE, (payload, context) -> {
            if (payload.rounds() == 0) Game.stop();
            else Game.start(context.player(), payload);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> Game.tick());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Game.leave(handler.player));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Game.stop());
    }
}

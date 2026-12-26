package ru.alphabet;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** rounds == 0 означает "остановить игру". */
public record StartPayload(int rounds, int seconds, boolean hint) implements CustomPacketPayload {
    public static final Type<StartPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("alphabetblocks", "start"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StartPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeVarInt(p.rounds); buf.writeVarInt(p.seconds); buf.writeBoolean(p.hint); },
            buf -> new StartPayload(buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

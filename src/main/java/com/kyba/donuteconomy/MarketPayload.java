package com.kyba.donuteconomy;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

public record MarketPayload(Map<String, Long> soldCounts) implements CustomPayload {
    public static final CustomPayload.Id<MarketPayload> ID =
            new CustomPayload.Id<>(Identifier.of("donuteconomy", "market_sync"));

    public static final PacketCodec<RegistryByteBuf, MarketPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.map(HashMap::new, PacketCodecs.STRING, PacketCodecs.VAR_LONG),
            MarketPayload::soldCounts,
            MarketPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

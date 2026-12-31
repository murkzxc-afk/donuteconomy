package com.kyba.donuteconomy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomyState extends PersistentState {
    private final Map<UUID, Long> balances = new HashMap<>();

    public static final Codec<EconomyState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                    .fieldOf("balances")
                    .forGetter(state -> {
                        Map<String, Long> map = new HashMap<>();
                        state.balances.forEach((uuid, bal) -> map.put(uuid.toString(), bal));
                        return map;
                    })
    ).apply(instance, map -> {
        EconomyState state = new EconomyState();
        map.forEach((key, val) -> state.balances.put(UUID.fromString(key), val));
        return state;
    }));

    public static final PersistentStateType<EconomyState> TYPE = new PersistentStateType<>(
            "donut_economy_data",
            EconomyState::new,
            CODEC,
            null
    );

    public static EconomyState getServerState(MinecraftServer server) {
        ServerWorld world = server.getWorld(World.OVERWORLD);
        if (world == null) return new EconomyState();
        return world.getPersistentStateManager().getOrCreate(TYPE);
    }

    public long getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 0L);
    }

    public void setBalance(UUID uuid, long amount) {
        balances.put(uuid, Math.max(0L, amount));
        markDirty();
    }

    public void addBalance(UUID uuid, long amount) {
        setBalance(uuid, getBalance(uuid) + amount);
    }

    public boolean subtractBalance(UUID uuid, long amount) {
        long current = getBalance(uuid);
        if (current < amount) return false;
        setBalance(uuid, current - amount);
        return true;
    }
}

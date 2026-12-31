package com.kyba.donuteconomy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EconomyState extends PersistentState {
    private final Map<UUID, Long> balances = new HashMap<>();
    private final Map<UUID, String> playerNames = new HashMap<>();

    public record PlayerBalanceEntry(UUID uuid, String name, long balance) {}

    public static final Codec<EconomyState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                    .fieldOf("balances")
                    .forGetter(state -> {
                        Map<String, Long> map = new HashMap<>();
                        state.balances.forEach((uuid, bal) -> map.put(uuid.toString(), bal));
                        return map;
                    }),
            Codec.unboundedMap(Codec.STRING, Codec.STRING)
                    .optionalFieldOf("names", Map.of())
                    .forGetter(state -> {
                        Map<String, String> map = new HashMap<>();
                        state.playerNames.forEach((uuid, name) -> map.put(uuid.toString(), name));
                        return map;
                    })
    ).apply(instance, (balMap, nameMap) -> {
        EconomyState state = new EconomyState();
        balMap.forEach((key, val) -> state.balances.put(UUID.fromString(key), val));
        nameMap.forEach((key, val) -> state.playerNames.put(UUID.fromString(key), val));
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

    public void registerPlayer(UUID uuid, String name) {
        boolean changed = false;
        if (!balances.containsKey(uuid)) {
            balances.put(uuid, 0L);
            changed = true;
        }
        if (name != null && !name.isEmpty() && !name.equals(playerNames.get(uuid))) {
            playerNames.put(uuid, name);
            changed = true;
        }
        if (changed) {
            markDirty();
        }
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

    public List<PlayerBalanceEntry> getSortedTopBalances() {
        List<PlayerBalanceEntry> list = new ArrayList<>();
        for (Map.Entry<UUID, Long> entry : balances.entrySet()) {
            UUID uuid = entry.getKey();
            String name = playerNames.getOrDefault(uuid, uuid.toString().substring(0, 8));
            list.add(new PlayerBalanceEntry(uuid, name, entry.getValue()));
        }
        list.sort((a, b) -> Long.compare(b.balance(), a.balance()));
        return list;
    }

    public long getTotalServerMoney() {
        long total = 0L;
        for (long bal : balances.values()) {
            total += bal;
        }
        return total;
    }
}

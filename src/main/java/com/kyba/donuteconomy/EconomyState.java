package com.kyba.donuteconomy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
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
    private final Map<String, Long> soldCounts = new HashMap<>();
    private boolean shopEnabled = true;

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
                    }),
            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                    .optionalFieldOf("sold_counts", Map.of())
                    .forGetter(state -> new HashMap<>(state.soldCounts)),
            Codec.BOOL
                    .optionalFieldOf("shop_enabled", true)
                    .forGetter(state -> state.shopEnabled)
    ).apply(instance, (balMap, nameMap, soldMap, shopFlag) -> {
        EconomyState state = new EconomyState();
        balMap.forEach((key, val) -> state.balances.put(UUID.fromString(key), val));
        nameMap.forEach((key, val) -> state.playerNames.put(UUID.fromString(key), val));
        state.soldCounts.putAll(soldMap);
        state.shopEnabled = shopFlag;
        PriceManager.updateMarketCache(state.soldCounts);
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

    public boolean isShopEnabled() {
        return shopEnabled;
    }

    public void setShopEnabled(boolean enabled) {
        this.shopEnabled = enabled;
        markDirty();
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

    public void recordSoldStack(ItemStack stack, int multiplier) {
        if (stack == null || stack.isEmpty() || !PriceManager.isSellableInSurvival(stack)) return;

        String id = Registries.ITEM.getId(stack.getItem()).toString();
        long addedCount = (long) stack.getCount() * multiplier;
        long current = soldCounts.getOrDefault(id, 0L);
        soldCounts.put(id, Math.min(100_000L, current + addedCount));

        ContainerComponent container = stack.get(DataComponentTypes.CONTAINER);
        if (container != null) {
            for (ItemStack inner : container.iterateNonEmpty()) {
                recordSoldStack(inner, stack.getCount() * multiplier);
            }
        }

        PriceManager.updateMarketCache(soldCounts);
        markDirty();
    }

    public boolean recoverMarketTick() {
        if (soldCounts.isEmpty()) return false;
        boolean changed = false;

        for (Map.Entry<String, Long> entry : soldCounts.entrySet()) {
            long val = entry.getValue();
            if (val > 0) {
                long next = Math.max(0L, val - 32L);
                entry.setValue(next);
                changed = true;
            } else if (val > -30L) {
                entry.setValue(val - 2L);
                changed = true;
            }
        }

        if (changed) {
            PriceManager.updateMarketCache(soldCounts);
            markDirty();
        }
        return changed;
    }

    public Map<String, Long> getSoldCounts() {
        return new HashMap<>(soldCounts);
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

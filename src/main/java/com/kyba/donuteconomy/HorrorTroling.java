package com.kyba.donuteconomy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class HorrorTroling implements ModInitializer {

    // --- НАСТРОЙКИ ИВЕНТА ---
    private static final double CHANCE_PER_DAY = 0.35; // Шанс срабатывания раз в игровой день (0.35 = 35%)
    private static final int EVENT_DURATION_TICKS = 1200; // Длительность: 1 минута (60 сек * 20 тиков)
    private static final double MOB_RADIUS = 32.0; // Радиус захвата новых мобов вокруг цели

    // --- ВНУТРЕННИЕ ПЕРЕМЕННЫЕ ---
    private static final Random RANDOM = new Random();
    private static long lastCheckedDay = -1;
    private static int remainingTicks = 0;

    // Список активных целей (игроков) и захваченных мобов
    private static final Set<UUID> targetPlayers = new HashSet<>();
    private static final Map<UUID, TrappedMobData> trappedMobs = new HashMap<>();

    private static class TrappedMobData {
        final UUID targetPlayerUuid;
        final Vec3d lockedPos;

        TrappedMobData(UUID targetPlayerUuid, Vec3d lockedPos) {
            this.targetPlayerUuid = targetPlayerUuid;
            this.lockedPos = lockedPos;
        }
    }

    @Override
    public void onInitialize() {
        register();
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(HorrorTroling::onServerTick);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("event")
                    .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                    .then(CommandManager.literal("MobsLooking")
                            // Вариант 1: /event MobsLooking (случайный игрок)
                            .executes(context -> {
                                if (isEventActive()) {
                                    sendAlreadyActiveMessage(context.getSource());
                                    return 0;
                                }
                                MinecraftServer server = context.getSource().getServer();
                                List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
                                if (players.isEmpty()) {
                                    context.getSource().sendFeedback(() -> Text.literal("§e[HorrorTroling] На сервере нет игроков."), false);
                                    return 0;
                                }
                                ServerPlayerEntity chosen = players.get(RANDOM.nextInt(players.size()));
                                startEventForPlayers(Collections.singletonList(chosen));
                                context.getSource().sendFeedback(() -> Text.literal("§c[HorrorTroling] Ивент MobsLooking запущен на случайного игрока (" + chosen.getName().getString() + ")!"), false);
                                return 1;
                            })
                            // Вариант 2: /event MobsLooking all (все игроки)
                            .then(CommandManager.literal("all")
                                    .executes(context -> {
                                        if (isEventActive()) {
                                            sendAlreadyActiveMessage(context.getSource());
                                            return 0;
                                        }
                                        MinecraftServer server = context.getSource().getServer();
                                        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
                                        if (players.isEmpty()) {
                                            context.getSource().sendFeedback(() -> Text.literal("§e[HorrorTroling] На сервере нет игроков."), false);
                                            return 0;
                                        }
                                        startEventForPlayers(players);
                                        context.getSource().sendFeedback(() -> Text.literal("§c[HorrorTroling] Ивент MobsLooking запущен на ВСЕХ игроков!"), false);
                                        return 1;
                                    })
                            )
                            // Вариант 3: /event MobsLooking <никнейм> (конкретный игрок)
                            .then(CommandManager.argument("target", EntityArgumentType.player())
                                    .executes(context -> {
                                        if (isEventActive()) {
                                            sendAlreadyActiveMessage(context.getSource());
                                            return 0;
                                        }
                                        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "target");
                                        startEventForPlayers(Collections.singletonList(target));
                                        context.getSource().sendFeedback(() -> Text.literal("§c[HorrorTroling] Ивент MobsLooking запущен на игрока " + target.getName().getString() + "!"), false);
                                        return 1;
                                    })
                            )
                    )
            );
        });
    }

    private static void sendAlreadyActiveMessage(ServerCommandSource source) {
        int secondsLeft = (remainingTicks + 19) / 20;
        source.sendFeedback(() -> Text.literal("§e[HorrorTroling] Ивент уже идет! Осталось: " + secondsLeft + " сек."), false);
    }

    private static void onServerTick(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        // 1. Автозапуск раз в игровой день с заданным шансом
        long currentDay = overworld.getTimeOfDay() / 24000L;
        if (currentDay != lastCheckedDay) {
            lastCheckedDay = currentDay;

            if (!isEventActive() && RANDOM.nextDouble() < CHANCE_PER_DAY) {
                List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
                if (!players.isEmpty()) {
                    ServerPlayerEntity chosen = players.get(RANDOM.nextInt(players.size()));
                    startEventForPlayers(Collections.singletonList(chosen));
                }
            }
        }

        // 2. Обработка активного ивента
        if (isEventActive()) {
            // Убираем вышедших или мертвых игроков из списка целей
            targetPlayers.removeIf(uuid -> {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(uuid);
                return p == null || !p.isAlive();
            });

            if (targetPlayers.isEmpty()) {
                stopEvent(server);
                return;
            }

            // Захватываем всех новых мобов в радиусе 32 блоков от каждой цели
            for (UUID targetUuid : targetPlayers) {
                ServerPlayerEntity targetPlayer = server.getPlayerManager().getPlayer(targetUuid);
                if (targetPlayer == null || !(targetPlayer.getEntityWorld() instanceof ServerWorld playerWorld)) continue;

                Box searchBox = targetPlayer.getBoundingBox().expand(MOB_RADIUS);
                List<MobEntity> nearbyMobs = playerWorld.getEntitiesByClass(
                        MobEntity.class,
                        searchBox,
                        mob -> mob.isAlive() && !mob.isRemoved()
                );

                for (MobEntity mob : nearbyMobs) {
                    if (!trappedMobs.containsKey(mob.getUuid())) {
                        // Фиксируем текущие координаты моба (фантомы останутся висеть в воздухе)
                        trappedMobs.put(mob.getUuid(), new TrappedMobData(targetUuid, new Vec3d(mob.getX(), mob.getY(), mob.getZ())));
                    }
                }
            }

            // Удерживаем всех захваченных мобов до самого конца ивента
            Iterator<Map.Entry<UUID, TrappedMobData>> iterator = trappedMobs.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, TrappedMobData> entry = iterator.next();
                UUID mobUuid = entry.getKey();
                TrappedMobData data = entry.getValue();

                MobEntity mob = findMobAcrossWorlds(server, mobUuid);
                if (mob == null || !mob.isAlive() || mob.isRemoved()) {
                    iterator.remove();
                    continue;
                }

                ServerPlayerEntity targetPlayer = server.getPlayerManager().getPlayer(data.targetPlayerUuid);
                if (targetPlayer == null || !targetPlayer.isAlive()) {
                    releaseMob(mob);
                    iterator.remove();
                    continue;
                }

                // Отключаем ИИ (враждебные не атакуют, криперы не взрываются, фантомы не падают)
if (!mob.isAiDisabled()) {
mob.setAiDisabled(true);
}
mob.setTarget(null);
mob.getNavigation().stop();
// Сбрасываем запал крипера, если он успел начать шипеть до захвата
if (mob instanceof CreeperEntity creeper) {
creeper.setFuseSpeed(-1);
}
// Поворачиваем моба ровно на игрока
mob.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, targetPlayer.getEyePos());
float yaw = mob.getYaw();
float pitch = mob.getPitch();
// Жестко фиксируем координаты и повороты, чтобы моба нельзя было сдвинуть
mob.setVelocity(Vec3d.ZERO);
mob.refreshPositionAndAngles(data.lockedPos.x, data.lockedPos.y, data.lockedPos.z, yaw, pitch);
mob.setHeadYaw(yaw);
mob.setBodyYaw(yaw);
}
remainingTicks--;
// Когда время вышло — освобождаем всех мобов
if (remainingTicks <= 0) {
stopEvent(server);
}
}
}
private static boolean isEventActive() {
return remainingTicks > 0 && !targetPlayers.isEmpty();
}
private static void startEventForPlayers(List players) {
targetPlayers.clear();
trappedMobs.clear();
for (ServerPlayerEntity p : players) {
if (p != null && p.isAlive()) {
targetPlayers.add(p.getUuid());
}
}
if (!targetPlayers.isEmpty()) {
remainingTicks = EVENT_DURATION_TICKS;
}
}
private static void stopEvent(MinecraftServer server) {
for (UUID mobUuid : trappedMobs.keySet()) {
MobEntity mob = findMobAcrossWorlds(server, mobUuid);
if (mob != null) {
releaseMob(mob);
}
}
trappedMobs.clear();
targetPlayers.clear();
remainingTicks = 0;
}
private static void releaseMob(MobEntity mob) {
mob.setAiDisabled(false);
mob.setVelocity(Vec3d.ZERO);
}
private static MobEntity findMobAcrossWorlds(MinecraftServer server, UUID uuid) {
for (ServerWorld world : server.getWorlds()) {
Entity entity = world.getEntity(uuid);
if (entity instanceof MobEntity mob) {
return mob;
}
}
return null;
}
}

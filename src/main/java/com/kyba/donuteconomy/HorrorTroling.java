package com.kyba.donuteconomy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.Random;
import java.util.UUID;

public class HorrorTroling implements ModInitializer {

    // --- НАСТРОЙКИ ИВЕНТА ---
    private static final double CHANCE_PER_DAY = 0.35; // Шанс срабатывания раз в игровой день (0.35 = 35%)
    private static final int EVENT_DURATION_TICKS = 1200; // Длительность: 1 минута (60 сек * 20 тиков)
    private static final double MOB_RADIUS = 32.0; // Радиус в блоках, в котором мобы смотрят на игрока

    // --- ВНУТРЕННИЕ ПЕРЕМЕННЫЕ ---
    private static final Random RANDOM = new Random();
    private static long lastCheckedDay = -1;
    private static UUID targetPlayerUuid = null;
    private static int remainingTicks = 0;

    @Override
    public void onInitialize() {
        register();
    }

    public static void register() {
        // Основной цикл сервера (срабатывает 20 раз в секунду)
        ServerTickEvents.END_SERVER_TICK.register(HorrorTroling::onServerTick);

        // Команда /event MobsLooking
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("event")
                    .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                    .then(CommandManager.literal("MobsLooking")
                            .executes(context -> {
                                // Проверка: если ивент уже идет, не даем запустить заново
                                if (isEventActive()) {
                                    int secondsLeft = (remainingTicks + 19) / 20;
                                    context.getSource().sendFeedback(
                                            () -> Text.literal("§e[HorrorTroling] Ивент уже идет! Осталось: " + secondsLeft + " сек."),
                                            false
                                    );
                                    return 0;
                                }

                                MinecraftServer server = context.getSource().getServer();
                                if (startRandomStareEvent(server)) {
                                    context.getSource().sendFeedback(
                                            () -> Text.literal("§c[HorrorTroling] Ивент MobsLooking запущен на случайного игрока!"),
                                            false
                                    );
                                    return 1;
                                } else {
                                    context.getSource().sendFeedback(
                                            () -> Text.literal("§e[HorrorTroling] На сервере нет игроков для запуска."),
                                            false
                                    );
                                    return 0;
                                }
                            })
                    )
            );
        });
    }

    private static void onServerTick(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        // 1. Проверка наступления нового игрового дня (1 день = 24000 тиков)
        long currentDay = overworld.getTimeOfDay() / 24000L;
        if (currentDay != lastCheckedDay) {
            lastCheckedDay = currentDay;

            // Если ивент сейчас не идет, бросаем кубик на шанс срабатывания
            if (!isEventActive() && RANDOM.nextDouble() < CHANCE_PER_DAY) {
                startRandomStareEvent(server);
            }
        }

        // 2. Обработка активного ивента
        if (isEventActive()) {
            ServerPlayerEntity targetPlayer = server.getPlayerManager().getPlayer(targetPlayerUuid);

            // Если жертва вышла с сервера или умерла — досрочно завершаем ивент
            if (targetPlayer == null || !targetPlayer.isAlive()) {
                stopEvent();
                return;
            }

            if (!(targetPlayer.getEntityWorld() instanceof ServerWorld playerWorld)) {
                return;
            }

            Box searchBox = targetPlayer.getBoundingBox().expand(MOB_RADIUS);

            // Находим всех живых мобов вокруг игрока
            List<MobEntity> nearbyMobs = playerWorld.getEntitiesByClass(
                    MobEntity.class,
                    searchBox,
                    mob -> mob.isAlive() && !mob.isRemoved()
            );

            for (MobEntity mob : nearbyMobs) {
                // Останавливаем движение и сбрасываем текущую цель атаки/следования
                mob.getNavigation().stop();
                mob.setTarget(null);
                mob.setVelocity(0.0, mob.getVelocity().y, 0.0);

                // Поворачиваем тело и голову моба ровно в глаза игроку
                mob.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, targetPlayer.getEyePos());
                mob.setHeadYaw(mob.getYaw());
                mob.setBodyYaw(mob.getYaw());
            }

            remainingTicks--;

            // Когда минута вышла, сбрасываем цель — мобы сами вернутся к обычному ИИ
            if (remainingTicks <= 0) {
                stopEvent();
            }
        }
    }

    private static boolean isEventActive() {
        return remainingTicks > 0 && targetPlayerUuid != null;
    }

    private static boolean startRandomStareEvent(MinecraftServer server) {
        if (isEventActive()) {
            return false;
        }

        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        if (players.isEmpty()) {
            return false;
        }

        ServerPlayerEntity chosen = players.get(RANDOM.nextInt(players.size()));
        targetPlayerUuid = chosen.getUuid();
        remainingTicks = EVENT_DURATION_TICKS;
        return true;
    }

    private static void stopEvent() {
        targetPlayerUuid = null;
        remainingTicks = 0;
    }
}

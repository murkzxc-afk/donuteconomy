package com.kyba.donuteconomy;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class DonutEconomyMod implements ModInitializer {
    private static final long DIAMOND_RATE = 500L; // $500 <-> 1 алмаз
    private static final long GOLD_RATE = 250L;    // $250 <-> 1 золотой слиток
    private static final int BALTOP_PAGE_SIZE = 10;
    private static int marketTickCounter = 0;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(BalancePayload.ID, BalancePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(MarketPayload.ID, MarketPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            EconomyState state = EconomyState.getServerState(server);
            state.registerPlayer(player.getUuid(), player.getName().getString());
            syncBalance(player);
            syncMarket(player);
        });

        // Каждые 5 минут (6000 тиков) рынок немного восстанавливает цены
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            marketTickCounter++;
            if (marketTickCounter >= 6000) {
                marketTickCounter = 0;
                EconomyState state = EconomyState.getServerState(server);
                if (state.recoverMarketTick()) {
                    broadcastMarket(server);
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // Команда /sell доступна всем игрокам
            dispatcher.register(CommandManager.literal("sell")
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                                (syncId, inv, p) -> new SellScreenHandler(syncId, inv),
                                Text.literal("Sell")
                        ));
                        return 1;
                    }));

            // Команда /pay <игрок> <сумма>
            dispatcher.register(CommandManager.literal("pay")
                    .then(CommandManager.argument("target", EntityArgumentType.player())
                            .then(CommandManager.argument("amount", LongArgumentType.longArg(1))
                                    .executes(context -> {
                                        ServerPlayerEntity sender = context.getSource().getPlayerOrThrow();
                                        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "target");
                                        long amount = LongArgumentType.getLong(context, "amount");

                                        if (sender.getUuid().equals(target.getUuid())) {
                                            sender.sendMessage(Text.literal("Нельзя перевести деньги самому себе.").formatted(Formatting.RED), false);
                                            return 0;
                                        }

                                        MinecraftServer server = context.getSource().getServer();
                                        EconomyState state = EconomyState.getServerState(server);
                                        state.registerPlayer(sender.getUuid(), sender.getName().getString());
                                        state.registerPlayer(target.getUuid(), target.getName().getString());

                                        if (!state.subtractBalance(sender.getUuid(), amount)) {
                                            sender.sendMessage(Text.literal("Недостаточно средств на балансе!").formatted(Formatting.RED), false);
                                            return 0;
                                        }

                                        state.addBalance(target.getUuid(), amount);
                                        syncBalance(sender);
                                        syncBalance(target);

                                        String formatted = PriceManager.formatMoney(amount);
                                        sender.sendMessage(
                                                Text.literal("Вы перевели ").formatted(Formatting.GREEN)
                                                        .append(Text.literal("$" + formatted).formatted(Formatting.WHITE, Formatting.BOLD))
                                                        .append(Text.literal(" игроку " + target.getName().getString()).formatted(Formatting.GREEN)),
                                                false
                                        );
                                        target.sendMessage(
                                                Text.literal("Вы получили ").formatted(Formatting.GREEN)
                                                        .append(Text.literal("$" + formatted).formatted(Formatting.WHITE, Formatting.BOLD))
                                                        .append(Text.literal(" от игрока " + sender.getName().getString()).formatted(Formatting.GREEN)),
                                                false
                                        );
                                        return 1;
                                    }))));

            // Команда /baltop [страница]
            dispatcher.register(CommandManager.literal("baltop")
                    .executes(context -> showBaltop(context.getSource().getPlayerOrThrow(), 1))
                    .then(CommandManager.argument("page", IntegerArgumentType.integer(1))
                            .executes(context -> showBaltop(
                                    context.getSource().getPlayerOrThrow(),
                                    IntegerArgumentType.getInteger(context, "page")
                            ))));

            // Команда /convert (двусторонний обмен алмазов и золота)
            dispatcher.register(CommandManager.literal("convert")
                    .then(CommandManager.literal("diamond")
                            .then(CommandManager.literal("buy")
                                    .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 2304))
                                            .executes(context -> buyItem(
                                                    context.getSource().getPlayerOrThrow(),
                                                    Items.DIAMOND,
                                                    "алм.",
                                                    Formatting.AQUA,
                                                    DIAMOND_RATE,
                                                    IntegerArgumentType.getInteger(context, "count")
                                            ))))
                            .then(CommandManager.literal("sell")
                                    .then(CommandManager.literal("all")
                                            .executes(context -> sellItem(
                                                    context.getSource().getPlayerOrThrow(),
                                                    Items.DIAMOND,
                                                    "алм.",
                                                    Formatting.AQUA,
                                                    DIAMOND_RATE,
                                                    Integer.MAX_VALUE
                                            )))
                                    .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 2304))
                                            .executes(context -> sellItem(
                                                    context.getSource().getPlayerOrThrow(),
                                                    Items.DIAMOND,
                                                    "алм.",
                                                    Formatting.AQUA,
                                                    DIAMOND_RATE,
                                                    IntegerArgumentType.getInteger(context, "count")
                                            )))))
                    .then(CommandManager.literal("gold")
                            .then(CommandManager.literal("buy")
                                    .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 2304))
                                            .executes(context -> buyItem(
                                                    context.getSource().getPlayerOrThrow(),
                                                    Items.GOLD_INGOT,
                                                    "зол. слитков",
                                                    Formatting.GOLD,

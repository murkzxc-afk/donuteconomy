package com.kyba.donuteconomy;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class DonutEconomyMod implements ModInitializer {

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(BalancePayload.ID, BalancePayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            syncBalance(handler.getPlayer());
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
        });
    }

    public static void syncBalance(ServerPlayerEntity player) {
        if (player == null) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        EconomyState state = EconomyState.getServerState(server);
        long balance = state.getBalance(player.getUuid());
        ServerPlayNetworking.send(player, new BalancePayload(balance));
    }
}

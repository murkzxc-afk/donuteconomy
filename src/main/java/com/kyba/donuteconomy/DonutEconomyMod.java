package com.kyba.donuteconomy;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.argument.EntityArgumentType;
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

public class DonutEconomyMod implements ModInitializer {
    private static final long DIAMOND_CONVERT_COST = 500L; // $500 = 1 алмаз
    private static final long GOLD_CONVERT_VALUE = 250L;   // 1 золотой слиток = $250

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

            // Команда /convert:
            // /convert diamond <количество>  ($500 = 1 алмаз)
            // /convert gold                  (1 золотой слиток = $250)
            dispatcher.register(CommandManager.literal("convert")
                    .then(CommandManager.literal("diamond")
                            .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 2304))
                                    .executes(context -> {
                                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                        int count = IntegerArgumentType.getInteger(context, "count");
                                        long totalCost = count * DIAMOND_CONVERT_COST;

                                        MinecraftServer server = context.getSource().getServer();
                                        EconomyState state = EconomyState.getServerState(server);

                                        if (!state.subtractBalance(player.getUuid(), totalCost)) {
                                            player.sendMessage(
                                                    Text.literal("Недостаточно денег! Нужно: ").formatted(Formatting.RED)
                                                            .append(Text.literal("$" + PriceManager.formatMoney(totalCost)).formatted(Formatting.WHITE, Formatting.BOLD)),
                                                    false
                                            );
                                            return 0;
                                        }

                                        syncBalance(player);

                                        int remaining = count;
                                        while (remaining > 0) {
                                            int batch = Math.min(64, remaining);
                                            ItemStack diamonds = new ItemStack(Items.DIAMOND, batch);
                                            if (!player.getInventory().insertStack(diamonds)) {
                                                player.dropItem(diamonds, false);
                                            }
                                            remaining -= batch;
                                        }

                                        player.getEntityWorld().playSound(
                                                null,
                                                player.getBlockPos(),
                                                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                                                SoundCategory.MASTER,
                                                1.0f,
                                                1.2f
                                        );

                                        player.sendMessage(
                                                Text.literal("Вы обменяли ").formatted(Formatting.GREEN)
                                                        .append(Text.literal("$" + PriceManager.formatMoney(totalCost)).formatted(Formatting.WHITE, Formatting.BOLD))
                                                        .append(Text.literal(" на ").formatted(Formatting.GREEN))
                                                        .append(Text.literal(count + " алм.").formatted(Formatting.AQUA, Formatting.BOLD)),
                                                false
                                        );
                                        return 1;
                                    })))
                    .then(CommandManager.literal("gold")
                            .executes(context -> {
                                ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                                int goldCount = 0;

                                for (int i = 0; i < player.getInventory().size(); i++) {
                                    ItemStack stack = player.getInventory().getStack(i);
                                    if (!stack.isEmpty() && stack.isOf(Items.GOLD_INGOT)) {
                                        goldCount += stack.getCount();
                                        player.getInventory().setStack(i, ItemStack.EMPTY);
                                    }
                                }

                                if (goldCount == 0) {
                                    player.sendMessage(Text.literal("У вас в инвентаре нет золотых слитков!").formatted(Formatting.RED), false);
                                    return 0;
                                }

                                long earned = goldCount * GOLD_CONVERT_VALUE;
MinecraftServer server = context.getSource().getServer();
EconomyState state = EconomyState.getServerState(server);
state.addBalance(player.getUuid(), earned);
syncBalance(player);
player.getEntityWorld().playSound(
null,
player.getBlockPos(),
SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
SoundCategory.MASTER,
1.0f,
1.2f
);
player.sendMessage(
Text.literal("Вы обменяли ").formatted(Formatting.GREEN)
.append(Text.literal(goldCount + " зол. слитков").formatted(Formatting.GOLD, Formatting.BOLD))
.append(Text.literal(" на ").formatted(Formatting.GREEN))
.append(Text.literal("$" + PriceManager.formatMoney(earned)).formatted(Formatting.WHITE, Formatting.BOLD)),
false
);
return 1;
})));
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

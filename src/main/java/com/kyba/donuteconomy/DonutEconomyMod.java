package com.kyba.donuteconomy;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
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

public class DonutEconomyMod implements ModInitializer {
    private static final long DIAMOND_RATE = 500L; // $500 <-> 1 алмаз
    private static final long GOLD_RATE = 250L;    // $250 <-> 1 золотой слиток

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
            // /convert diamond buy <кол-во>  — купить алмазы за деньги ($500 = 1 алмаз)
            // /convert diamond sell <кол-во> — обменять алмазы на деньги (1 алмаз = $500)
            // /convert diamond sell all      — обменять все алмазы на деньги
            // /convert gold buy <кол-во>     — купить золото за деньги ($250 = 1 слиток)
            // /convert gold sell <кол-во>    — обменять золото на деньги (1 слиток = $250)
            // /convert gold sell all         — обменять всё золото на деньги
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
                                                    GOLD_RATE,
                                                    IntegerArgumentType.getInteger(context, "count")
                                            ))))
                            .then(CommandManager.literal("sell")
                                    .then(CommandManager.literal("all")
                                            .executes(context -> sellItem(
                                                    context.getSource().getPlayerOrThrow(),
                                                    Items.GOLD_INGOT,
                                                    "зол. слитков",
                                                    Formatting.GOLD,
                                                    GOLD_RATE,
                                                    Integer.MAX_VALUE
                                            )))
                                    .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 2304))
                                            .executes(context -> sellItem(
                                                    context.getSource().getPlayerOrThrow(),
                                                    Items.GOLD_INGOT,
"зол. слитков",
Formatting.GOLD,
GOLD_RATE,
IntegerArgumentType.getInteger(context, "count")
))))));
});
}
private static int buyItem(ServerPlayerEntity player, Item item, String unitName, Formatting itemColor, long rate, int count) {
MinecraftServer server = player.getEntityWorld().getServer();
if (server == null) return 0;
long totalCost = count * rate;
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
ItemStack stack = new ItemStack(item, batch);
if (!player.getInventory().insertStack(stack)) {
player.dropItem(stack, false);
}
remaining -= batch;
}
playSuccessSound(player);
player.sendMessage(
Text.literal("Вы обменяли ").formatted(Formatting.GREEN)
.append(Text.literal("$" + PriceManager.formatMoney(totalCost)).formatted(Formatting.WHITE, Formatting.BOLD))
.append(Text.literal(" на ").formatted(Formatting.GREEN))
.append(Text.literal(count + " " + unitName).formatted(itemColor, Formatting.BOLD)),
false
);
return 1;
}
private static int sellItem(ServerPlayerEntity player, Item item, String unitName, Formatting itemColor, long rate, int maxCount) {
MinecraftServer server = player.getEntityWorld().getServer();
if (server == null) return 0;
int available = 0;
for (int i = 0; i < player.getInventory().size(); i++) {
ItemStack stack = player.getInventory().getStack(i);
if (!stack.isEmpty() && stack.isOf(item)) {
available += stack.getCount();
}
}
if (available == 0) {
player.sendMessage(Text.literal("У вас в инвентаре нет нужных предметов (" + unitName + ")!").formatted(Formatting.RED), false);
return 0;
}
int toRemove = Math.min(available, maxCount);
int leftToRemove = toRemove;
for (int i = 0; i < player.getInventory().size() && leftToRemove > 0; i++) {
ItemStack stack = player.getInventory().getStack(i);
if (!stack.isEmpty() && stack.isOf(item)) {
int take = Math.min(stack.getCount(), leftToRemove);
stack.decrement(take);
if (stack.isEmpty()) {
player.getInventory().setStack(i, ItemStack.EMPTY);
}
leftToRemove -= take;
}
}
long earned = toRemove * rate;
EconomyState state = EconomyState.getServerState(server);
state.addBalance(player.getUuid(), earned);
syncBalance(player);
playSuccessSound(player);
player.sendMessage(
Text.literal("Вы обменяли ").formatted(Formatting.GREEN)
.append(Text.literal(toRemove + " " + unitName).formatted(itemColor, Formatting.BOLD))
.append(Text.literal(" на ").formatted(Formatting.GREEN))
.append(Text.literal("$" + PriceManager.formatMoney(earned)).formatted(Formatting.WHITE, Formatting.BOLD)),
false
);
return 1;
}
private static void playSuccessSound(ServerPlayerEntity player) {
player.getEntityWorld().playSound(
null,
player.getBlockPos(),
SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
SoundCategory.MASTER,
1.0f,
1.2f
);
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

package com.kyba.donuteconomy;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;

public class DonutEconomyMod implements ModInitializer {
    private static final long DIAMOND_RATE = 500L;
    private static final long GOLD_RATE = 250L;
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

        // Настройка купленного спавнера (Скелет, Зомби, Свинья) сразу после установки в мир
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient()) return ActionResult.PASS;
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.SPAWNER)) return ActionResult.PASS;

            NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (customData == null) return ActionResult.PASS;

            NbtCompound nbt = customData.copyNbt();
            Optional<String> entityIdOpt = nbt.getString("DonutSpawnerEntity");
            if (entityIdOpt.isEmpty()) return ActionResult.PASS;

            Identifier entityId = Identifier.tryParse(entityIdOpt.get());
            if (entityId == null || !Registries.ENTITY_TYPE.containsId(entityId)) return ActionResult.PASS;

            EntityType<?> entityType = Registries.ENTITY_TYPE.get(entityId);
            BlockPos targetPos = hitResult.getBlockPos().offset(hitResult.getSide());

            MinecraftServer server = world.getServer();
            if (server != null) {
                server.execute(() -> {
                    BlockEntity be = world.getBlockEntity(targetPos);
                    if (be instanceof MobSpawnerBlockEntity spawner) {
                        spawner.setEntityType(entityType, world.getRandom());
                        spawner.markDirty();
                        world.updateListeners(targetPos, world.getBlockState(targetPos), world.getBlockState(targetPos), 3);
                    }
                });
            }
            return ActionResult.PASS;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("sell")
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                                (syncId, inv, p) -> new SellScreenHandler(syncId, inv),
                                Text.literal("Sell")
                        ));
                        return 1;
                    }));

            // Команда /shop (открывает магазин, если он включён)
            dispatcher.register(CommandManager.literal("shop")
                    .executes(context -> {
                        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                        MinecraftServer server = context.getSource().getServer();
                        EconomyState state = EconomyState.getServerState(server);

                        if (!state.isShopEnabled()) {
                            player.sendMessage(Text.literal("Магазин сейчас отключён создателем сервера.").formatted(Formatting.RED), false);
                            return 0;
                        }

                        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                                (syncId, inv, p) -> new ShopScreenHandler(syncId, inv),
                                Text.literal("Shop")
                        ));
                        return 1;
                    }));

            // Команда /shoptoggle — включает/выключает /shop (только для создателя мира / операторов)
            dispatcher.register(CommandManager.literal("shoptoggle")
                    .requires(source -> source.hasPermissionLevel(2))
                    .executes(context -> {
                        MinecraftServer server = context.getSource().getServer();
                        EconomyState state = EconomyState.getServerState(server);
                        boolean next = !state.isShopEnabled();
                        state.setShopEnabled(next);

                        Text status = next
                                ? Text.literal("ВКЛЮЧЁН").formatted(Formatting.GREEN, Formatting.BOLD)
                                : Text.literal("ВЫКЛЮЧЕН").formatted(Formatting.RED, Formatting.BOLD);

                        context.getSource().sendFeedback(
                                () -> Text.literal("Магазин /shop теперь ").formatted(Formatting.GRAY).append(status),
                                true
                        );
                        return 1;
                    }));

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
dispatcher.register(CommandManager.literal("baltop")
.executes(context -> showBaltop(context.getSource().getPlayerOrThrow(), 1))
.then(CommandManager.argument("page", IntegerArgumentType.integer(1))
.executes(context -> showBaltop(
context.getSource().getPlayerOrThrow(),
IntegerArgumentType.getInteger(context, "page")
))));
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
private static int showBaltop(ServerPlayerEntity player, int requestedPage) {
MinecraftServer server = player.getEntityWorld().getServer();
if (server == null) return 0;
EconomyState state = EconomyState.getServerState(server);
state.registerPlayer(player.getUuid(), player.getName().getString());
List<EconomyState.PlayerBalanceEntry> entries = state.getSortedTopBalances();
if (entries.isEmpty()) {
player.sendMessage(Text.literal("Список балансов пока пуст.").formatted(Formatting.GRAY), false);
return 1;
}
int totalPages = Math.max(1, (int) Math.ceil((double) entries.size() / BALTOP_PAGE_SIZE));
int page = Math.min(requestedPage, totalPages);
int startIndex = (page - 1) * BALTOP_PAGE_SIZE;
int endIndex = Math.min(startIndex + BALTOP_PAGE_SIZE, entries.size());
player.sendMessage(
Text.literal("=== ").formatted(Formatting.DARK_GRAY)
.append(Text.literal("Топ богачей ").formatted(Formatting.GREEN, Formatting.BOLD))
.append(Text.literal("(стр. " + page + "/" + totalPages + ")").formatted(Formatting.GRAY))
.append(Text.literal(" ===").formatted(Formatting.DARK_GRAY)),
false
);
player.sendMessage(
Text.literal("Всего в экономике: ").formatted(Formatting.GRAY)
.append(Text.literal("$" + PriceManager.formatMoney(state.getTotalServerMoney())).formatted(Formatting.WHITE, Formatting.BOLD)),
false
);
for (int i = startIndex; i < endIndex; i++) {
EconomyState.PlayerBalanceEntry entry = entries.get(i);
int rank = i + 1;
Formatting rankColor = switch (rank) {
case 1 -> Formatting.GOLD;
case 2 -> Formatting.YELLOW;
case 3 -> Formatting.AQUA;
default -> Formatting.GRAY;
};
boolean isSelf = entry.uuid().equals(player.getUuid());
Formatting nameColor = isSelf ? Formatting.GREEN : Formatting.WHITE;
player.sendMessage(
Text.literal("#" + rank + " ").formatted(rankColor, Formatting.BOLD)
.append(Text.literal(entry.name()).formatted(nameColor))
.append(Text.literal(" — ").formatted(Formatting.DARK_GRAY))
.append(Text.literal("$" + PriceManager.formatMoney(entry.balance())).formatted(Formatting.GREEN, Formatting.BOLD)),
false
);
}
if (totalPages > 1 && page < totalPages) {
player.sendMessage(
Text.literal("Следующая страница: ").formatted(Formatting.DARK_GRAY)
.append(Text.literal("/baltop " + (page + 1)).formatted(Formatting.GRAY)),
false
);
}
return 1;
}
private static int buyItem(ServerPlayerEntity player, Item item, String unitName, Formatting itemColor, long rate, int count) {
MinecraftServer server = player.getEntityWorld().getServer();
if (server == null) return 0;
long totalCost = count * rate;
EconomyState state = EconomyState.getServerState(server);
state.registerPlayer(player.getUuid(), player.getName().getString());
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
state.registerPlayer(player.getUuid(), player.getName().getString());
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
state.registerPlayer(player.getUuid(), player.getName().getString());
long balance = state.getBalance(player.getUuid());
ServerPlayNetworking.send(player, new BalancePayload(balance));
}
public static void syncMarket(ServerPlayerEntity player) {
if (player == null) return;
MinecraftServer server = player.getEntityWorld().getServer();
if (server == null) return;
EconomyState state = EconomyState.getServerState(server);
ServerPlayNetworking.send(player, new MarketPayload(state.getSoldCounts()));
}
public static void broadcastMarket(MinecraftServer server) {
if (server == null) return;
EconomyState state = EconomyState.getServerState(server);
MarketPayload payload = new MarketPayload(state.getSoldCounts());
for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
ServerPlayNetworking.send(player, payload);
}
}
}

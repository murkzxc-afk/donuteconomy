package com.kyba.donuteconomy;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class DonutEconomyClient implements ClientModInitializer {
    private static long clientBalance = 0L;
    private static boolean hudEnabled = true;
    private static boolean tooltipPriceEnabled = true;
    private static KeyBinding toggleHudKey;
    private static KeyBinding togglePriceKey;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BalancePayload.ID, (payload, context) -> {
            context.client().execute(() -> clientBalance = payload.balance());
        });

        ClientPlayNetworking.registerGlobalReceiver(MarketPayload.ID, (payload, context) -> {
            context.client().execute(() -> PriceManager.updateMarketCache(payload.soldCounts()));
        });

        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Переключить HUD баланса",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyBinding.Category.MISC
        ));

        togglePriceKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Переключить показ цен на предметах",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHudKey.wasPressed()) {
                toggleHud(client);
            }
            while (togglePriceKey.wasPressed()) {
                toggleTooltipPrice(client);
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("hudbalance")
                    .executes(context -> {
                        toggleHud(MinecraftClient.getInstance());
                        return 1;
                    }));

            dispatcher.register(ClientCommandManager.literal("hudprice")
                    .executes(context -> {
                        toggleTooltipPrice(MinecraftClient.getInstance());
                        return 1;
                    }));
        });

        HudElementRegistry.addLast(
                Identifier.of("donuteconomy", "balance_hud"),
                this::renderBalanceHud
        );

        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (!tooltipPriceEnabled) return;
            if (!PriceManager.isSellableInSurvival(stack)) return;

            MinecraftClient client = MinecraftClient.getInstance();
            if (client.currentScreen instanceof HandledScreen handledScreen) {
                String title = handledScreen.getTitle().getString();
                if ("Shop".equals(title) || "Sell".equals(title)) {
                    // В меню Shop и Sell скрываем цену продажи у предметов внутри системного контейнера
                    if (client.player != null && handledScreen.getScreenHandler() != null) {
                        for (Slot slot : handledScreen.getScreenHandler().slots) {
                            if (slot.getStack() == stack && slot.inventory != client.player.getInventory()) {
                                return;
                            }
                        }
                    }
                }
            }

            long totalPrice = PriceManager.getStackPrice(stack);
            if (totalPrice <= 0) return;

            long singleItemPrice = PriceManager.getSingleItemOnlyPrice(stack);
            double mult = PriceManager.getMarketMultiplier(stack);

            MutableText trendTag = Text.empty();
            if (mult > 1.01) {
                int pct = (int) Math.round((mult - 1.0) * 100);
                trendTag = Text.literal(" ▲+" + pct + "%").formatted(Formatting.AQUA);
            } else if (mult < 0.99) {
                int pct = (int) Math.round((1.0 - mult) * 100);
                trendTag = Text.literal(" ▼-" + pct + "%").formatted(Formatting.RED);
            }

            if (PriceManager.hasContainerContents(stack)) {
                lines.add(Text.literal("Цена (с содержимым): ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal("$" + PriceManager.formatMoney(totalPrice)).formatted(Formatting.GREEN, Formatting.BOLD)));
            } else if (stack.getCount() > 1) {
                lines.add(Text.literal("Цена: ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal("$" + PriceManager.formatMoney(totalPrice)).formatted(Formatting.GREEN, Formatting.BOLD))
                        .append(Text.literal(" ($" + PriceManager.formatMoney(singleItemPrice) + "/шт)").formatted(Formatting.DARK_GRAY))
                        .append(trendTag));
            } else {
                lines.add(Text.literal("Цена: ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal("$" + PriceManager.formatMoney(singleItemPrice)).formatted(Formatting.GREEN, Formatting.BOLD))
                        .append(trendTag));
            }
        });
    }

    private static void toggleHud(MinecraftClient client) {
        hudEnabled = !hudEnabled;
        if (client.player != null) {
            Text status = hudEnabled
                    ? Text.literal("включено").formatted(Formatting.GREEN, Formatting.BOLD)
                    : Text.literal("отключено").formatted(Formatting.RED, Formatting.BOLD);
            client.player.sendMessage(
                    Text.literal("Отображение баланса: ").formatted(Formatting.GRAY).append(status),
                    true
            );
        }
    }

    private static void toggleTooltipPrice(MinecraftClient client) {
        tooltipPriceEnabled = !tooltipPriceEnabled;
        if (client.player != null) {
            Text status = tooltipPriceEnabled
                    ? Text.literal("включено").formatted(Formatting.GREEN, Formatting.BOLD)
                    : Text.literal("отключено").formatted(Formatting.RED, Formatting.BOLD);
            client.player.sendMessage(
                    Text.literal("Отображение цен на предметах: ").formatted(Formatting.GRAY).append(status),
                    true
            );
        }
    }

    private void renderBalanceHud(DrawContext context, RenderTickCounter tickCounter) {
        if (!hudEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer textRenderer = client.textRenderer;
        Text hudText = Text.literal("$ ")
                .formatted(Formatting.GREEN, Formatting.BOLD)
                .append(Text.literal("Money ").formatted(Formatting.WHITE))
                .append(Text.literal(PriceManager.formatMoney(clientBalance)).formatted(Formatting.GREEN, Formatting.BOLD));

        int textWidth = textRenderer.getWidth(hudText);
        int textHeight = textRenderer.fontHeight;

        int paddingX = 6;
        int paddingY = 4;
        int boxWidth = textWidth + paddingX * 2;
        int boxHeight = textHeight + paddingY * 2;

        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        int x = screenWidth - boxWidth - 4;
        int y = (screenHeight - boxHeight) / 2;

        context.fill(x, y, x + boxWidth, y + boxHeight, 0x90000000);
        context.drawTextWithShadow(textRenderer, hudText, x + paddingX, y + paddingY, 0xFFFFFFFF);
    }
}

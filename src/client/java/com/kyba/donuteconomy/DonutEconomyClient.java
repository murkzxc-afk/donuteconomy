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
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class DonutEconomyClient implements ClientModInitializer {
    private static long clientBalance = 0L;
    private static boolean hudEnabled = true;
    private static KeyBinding toggleHudKey;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BalancePayload.ID, (payload, context) -> {
            context.client().execute(() -> clientBalance = payload.balance());
        });

        // Кнопка переключения HUD в настройках управления (по умолчанию не назначена, можно задать любую в меню)
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Переключить HUD баланса",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHudKey.wasPressed()) {
                toggleHud(client);
            }
        });

        // Клиентская команда /hudbalance для включения/выключения плашки баланса
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("hudbalance")
                    .executes(context -> {
                        toggleHud(MinecraftClient.getInstance());
                        return 1;
                    }));
        });

        // Новый API рендера HUD для Minecraft 1.21.11
        HudElementRegistry.addLast(
                Identifier.of("donuteconomy", "balance_hud"),
                this::renderBalanceHud
        );

        // Отображение цены при наведении на предмет
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (!PriceManager.isSellableInSurvival(stack)) return;

            long unitPrice = PriceManager.getUnitPrice(stack);
            if (unitPrice <= 0) return;

            long totalPrice = PriceManager.getStackPrice(stack);
            if (stack.getCount() > 1) {
                lines.add(Text.literal("Цена: ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal("$" + PriceManager.formatMoney(totalPrice)).formatted(Formatting.GREEN, Formatting.BOLD))
                        .append(Text.literal(" ($" + PriceManager.formatMoney(unitPrice) + "/шт)").formatted(Formatting.DARK_GRAY)));
            } else {
                lines.add(Text.literal("Цена: ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal("$" + PriceManager.formatMoney(unitPrice)).formatted(Formatting.GREEN, Formatting.BOLD)));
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

        // Полупрозрачный тёмный фон
        context.fill(x, y, x + boxWidth, y + boxHeight, 0x90000000);
        context.drawTextWithShadow(textRenderer, hudText, x + paddingX, y + paddingY, 0xFFFFFF);
    }
}

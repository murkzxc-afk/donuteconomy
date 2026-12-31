package com.kyba.donuteconomy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class SellScreenHandler extends GenericContainerScreenHandler {
    private static final int SELL_SLOT = 53;
    private final SimpleInventory sellInventory;

    public SellScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(54));
    }

    private SellScreenHandler(int syncId, PlayerInventory playerInventory, SimpleInventory inventory) {
        super(ScreenHandlerType.GENERIC_9X6, syncId, playerInventory, inventory, 6);
        this.sellInventory = inventory;
        updateSellButton();
    }

    private long calculateTotalValue() {
        long total = 0L;
        for (int i = 0; i < SELL_SLOT; i++) {
            ItemStack stack = sellInventory.getStack(i);
            if (!stack.isEmpty() && PriceManager.isSellableInSurvival(stack)) {
                total += PriceManager.getStackPrice(stack);
            }
        }
        return total;
    }

    private void updateSellButton() {
        long total = calculateTotalValue();
        ItemStack button = new ItemStack(Items.LIME_STAINED_GLASS_PANE);

        Text title = Text.literal("~$ ")
                .formatted(Formatting.GREEN, Formatting.BOLD)
                .append(Text.literal(PriceManager.formatMoney(total)).formatted(Formatting.WHITE, Formatting.BOLD));

        button.set(DataComponentTypes.CUSTOM_NAME, title);
        button.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("Click to sell").formatted(Formatting.GRAY)
        )));

        sellInventory.setStack(SELL_SLOT, button);
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (slotIndex == SELL_SLOT) {
            if (player instanceof ServerPlayerEntity serverPlayer) {
                long total = calculateTotalValue();
                MinecraftServer server = serverPlayer.getEntityWorld().getServer();
                if (total > 0 && server != null) {
                    EconomyState state = EconomyState.getServerState(server);

                    for (int i = 0; i < SELL_SLOT; i++) {
                        ItemStack stack = sellInventory.getStack(i);
                        if (!stack.isEmpty() && PriceManager.isSellableInSurvival(stack)) {
                            state.recordSoldStack(stack, 1);
                            sellInventory.setStack(i, ItemStack.EMPTY);
                        }
                    }

                    state.addBalance(serverPlayer.getUuid(), total);
                    DonutEconomyMod.syncBalance(serverPlayer);
                    DonutEconomyMod.broadcastMarket(server);

                    serverPlayer.sendMessage(
                            Text.literal("Продано на сумму: ").formatted(Formatting.GREEN)
                                    .append(Text.literal("$" + PriceManager.formatMoney(total)).formatted(Formatting.WHITE, Formatting.BOLD)),
                            false
                    );
                    serverPlayer.getEntityWorld().playSound(
                            null,
                            serverPlayer.getBlockPos(),
                            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                            SoundCategory.MASTER,
                            1.0f,
                            1.2f
                    );
                }
                updateSellButton();
            }
            return;
        }

        super.onSlotClick(slotIndex, button, actionType, player);
        updateSellButton();
    }

    @Override
    public void onClosed(PlayerEntity player) {
        sellInventory.setStack(SELL_SLOT, ItemStack.EMPTY);
        this.dropInventory(player, sellInventory);
        super.onClosed(player);
    }
}

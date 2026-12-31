package com.kyba.donuteconomy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PriceManager {
    private static final Map<Item, Long> CUSTOM_PRICES = new HashMap<>();
    private static final Set<Item> UNOBTAINABLE_ITEMS = new HashSet<>();

    static {
        // Недоступные в выживании предметы (ценность = 0, тултип не показывается)
        UNOBTAINABLE_ITEMS.add(Items.AIR);
        UNOBTAINABLE_ITEMS.add(Items.BARRIER);
        UNOBTAINABLE_ITEMS.add(Items.BEDROCK);
        UNOBTAINABLE_ITEMS.add(Items.COMMAND_BLOCK);
        UNOBTAINABLE_ITEMS.add(Items.CHAIN_COMMAND_BLOCK);
        UNOBTAINABLE_ITEMS.add(Items.REPEATING_COMMAND_BLOCK);
        UNOBTAINABLE_ITEMS.add(Items.COMMAND_BLOCK_MINECART);
        UNOBTAINABLE_ITEMS.add(Items.STRUCTURE_BLOCK);
        UNOBTAINABLE_ITEMS.add(Items.STRUCTURE_VOID);
        UNOBTAINABLE_ITEMS.add(Items.JIGSAW);
        UNOBTAINABLE_ITEMS.add(Items.LIGHT);
        UNOBTAINABLE_ITEMS.add(Items.DEBUG_STICK);
        UNOBTAINABLE_ITEMS.add(Items.KNOWLEDGE_BOOK);
        UNOBTAINABLE_ITEMS.add(Items.SPAWNER);
        UNOBTAINABLE_ITEMS.add(Items.TRIAL_SPAWNER);
        UNOBTAINABLE_ITEMS.add(Items.VAULT);
        UNOBTAINABLE_ITEMS.add(Items.END_PORTAL_FRAME);
        UNOBTAINABLE_ITEMS.add(Items.REINFORCED_DEEPSLATE);
        UNOBTAINABLE_ITEMS.add(Items.BUDDING_AMETHYST);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_STONE);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_COBBLESTONE);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_STONE_BRICKS);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_MOSSY_STONE_BRICKS);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_CRACKED_STONE_BRICKS);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_CHISELED_STONE_BRICKS);
        UNOBTAINABLE_ITEMS.add(Items.INFESTED_DEEPSLATE);
        UNOBTAINABLE_ITEMS.add(Items.PETRIFIED_OAK_SLAB);
        UNOBTAINABLE_ITEMS.add(Items.PLAYER_HEAD);
        UNOBTAINABLE_ITEMS.add(Items.FARMLAND);
        UNOBTAINABLE_ITEMS.add(Items.DIRT_PATH);
        UNOBTAINABLE_ITEMS.add(Items.FROGSPAWN);

        // Ценники в стиле DonutSMP
        CUSTOM_PRICES.put(Items.TOTEM_OF_UNDYING, 290_000L);
        CUSTOM_PRICES.put(Items.ELYTRA, 2_500_000L);
        CUSTOM_PRICES.put(Items.NETHERITE_INGOT, 450_000L);
        CUSTOM_PRICES.put(Items.NETHERITE_SCRAP, 100_000L);
        CUSTOM_PRICES.put(Items.ANCIENT_DEBRIS, 95_000L);
        CUSTOM_PRICES.put(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 350_000L);
        CUSTOM_PRICES.put(Items.BEACON, 1_200_000L);
        CUSTOM_PRICES.put(Items.NETHER_STAR, 1_000_000L);
        CUSTOM_PRICES.put(Items.ENCHANTED_GOLDEN_APPLE, 300_000L);
        CUSTOM_PRICES.put(Items.GOLDEN_APPLE, 12_000L);
        CUSTOM_PRICES.put(Items.SHULKER_BOX, 180_000L);
        CUSTOM_PRICES.put(Items.SHULKER_SHELL, 85_000L);
        CUSTOM_PRICES.put(Items.END_CRYSTAL, 45_000L);
        CUSTOM_PRICES.put(Items.RESPAWN_ANCHOR, 60_000L);
        CUSTOM_PRICES.put(Items.DRAGON_EGG, 15_000_000L);
        CUSTOM_PRICES.put(Items.DRAGON_HEAD, 500_000L);
        CUSTOM_PRICES.put(Items.HEAVY_CORE, 1_800_000L);
        CUSTOM_PRICES.put(Items.MACE, 2_200_000L);
        CUSTOM_PRICES.put(Items.TRIDENT, 250_000L);
        CUSTOM_PRICES.put(Items.HEART_OF_THE_SEA, 120_000L);
        CUSTOM_PRICES.put(Items.CONDUIT, 200_000L);
        CUSTOM_PRICES.put(Items.WITHER_SKELETON_SKULL, 110_000L);
        CUSTOM_PRICES.put(Items.DIAMOND_BLOCK, 13_500L);
        CUSTOM_PRICES.put(Items.DIAMOND, 1_500L);
        CUSTOM_PRICES.put(Items.EMERALD_BLOCK, 2_700L);
        CUSTOM_PRICES.put(Items.EMERALD, 300L);
        CUSTOM_PRICES.put(Items.GOLD_BLOCK, 4_500L);
        CUSTOM_PRICES.put(Items.GOLD_INGOT, 500L);
        CUSTOM_PRICES.put(Items.IRON_BLOCK, 1_800L);
        CUSTOM_PRICES.put(Items.IRON_INGOT, 200L);
        CUSTOM_PRICES.put(Items.BLAZE_ROD, 1_700L);
        CUSTOM_PRICES.put(Items.ENDER_PEARL, 400L);
        CUSTOM_PRICES.put(Items.EXPERIENCE_BOTTLE, 800L);
        CUSTOM_PRICES.put(Items.OBSIDIAN, 350L);
        CUSTOM_PRICES.put(Items.CRYING_OBSIDIAN, 1_200L);
        CUSTOM_PRICES.put(Items.COBWEB, 2_500L);
        CUSTOM_PRICES.put(Items.SPONGE, 15_000L);
        CUSTOM_PRICES.put(Items.WET_SPONGE, 14_000L);
    }

    public static boolean isSellableInSurvival(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();

        if (UNOBTAINABLE_ITEMS.contains(item) || item instanceof SpawnEggItem) {
            return false;
        }

        Identifier id = Registries.ITEM.getId(item);
        String path = id.getPath();
        if (path.contains("command_block") || path.contains("structure_")
                || path.contains("jigsaw") || path.contains("barrier")
                || path.contains("debug") || path.contains("spawner")
                || path.contains("infested_")) {
            return false;
        }

        return true;
    }

    public static long getUnitPrice(ItemStack stack) {
        if (!isSellableInSurvival(stack)) return 0L;
        Item item = stack.getItem();

        if (CUSTOM_PRICES.containsKey(item)) {
            return CUSTOM_PRICES.get(item);
        }

        Rarity rarity = stack.getOrDefault(DataComponentTypes.RARITY, Rarity.COMMON);
        long basePrice = switch (rarity) {
            case EPIC -> 150_000L;
            case RARE -> 25_000L;
            case UNCOMMON -> 2_500L;
            case COMMON -> (item instanceof BlockItem) ? 25L : 50L;
        };

        if (stack.hasEnchantments()) {
            basePrice += 5_000L;
        }

        return basePrice;
    }

    public static long getStackPrice(ItemStack stack) {
        return getUnitPrice(stack) * stack.getCount();
    }

    public static String formatMoney(long amount) {
        if (amount >= 1_000_000_000_000L) return formatUnit(amount, 1_000_000_000_000.0, "T");
        if (amount >= 1_000_000_000L) return formatUnit(amount, 1_000_000_000.0, "B");
        if (amount >= 1_000_000L) return formatUnit(amount, 1_000_000.0, "M");
        if (amount >= 1_000L) return formatUnit(amount, 1_000.0, "k");
        return String.valueOf(amount);
    }

    private static String formatUnit(long amount, double divisor, String suffix) {
        double val = amount / divisor;
        if (val == (long) val) {
            return String.format("%d%s", (long) val, suffix);
        }
        String formatted = String.format(java.util.Locale.US, "%.1f", val);
        if (formatted.endsWith(".0")) {
            formatted = formatted.substring(0, formatted.length() - 2);
        }
        return formatted + suffix;
    }
}

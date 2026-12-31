package com.kyba.donuteconomy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PriceManager {
    private static final Map<Item, Long> CUSTOM_PRICES = new HashMap<>();
    private static final Set<Item> UNOBTAINABLE_ITEMS = new HashSet<>();

    // Синхронизированная карта продаж (id предмета -> условный объём продаж)
    private static final Map<String, Long> CLIENT_SOLD_COUNTS = new ConcurrentHashMap<>();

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

        // Редкие предметы и экипировка
        CUSTOM_PRICES.put(Items.DRAGON_EGG, 50_000L);
        CUSTOM_PRICES.put(Items.ELYTRA, 25_000L);
        CUSTOM_PRICES.put(Items.MACE, 20_000L);
        CUSTOM_PRICES.put(Items.HEAVY_CORE, 18_000L);
        CUSTOM_PRICES.put(Items.BEACON, 10_000L);
        CUSTOM_PRICES.put(Items.NETHER_STAR, 8_500L);
        CUSTOM_PRICES.put(Items.DRAGON_HEAD, 5_000L);
        CUSTOM_PRICES.put(Items.ENCHANTED_GOLDEN_APPLE, 4_000L);
        CUSTOM_PRICES.put(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 3_500L);
        CUSTOM_PRICES.put(Items.TOTEM_OF_UNDYING, 3_000L);

        // Незерит (блок = 9 слитков)
        CUSTOM_PRICES.put(Items.NETHERITE_BLOCK, 22_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_INGOT, 2_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_SCRAP, 600L);
        CUSTOM_PRICES.put(Items.ANCIENT_DEBRIS, 550L);

        CUSTOM_PRICES.put(Items.TRIDENT, 2_500L);
        CUSTOM_PRICES.put(Items.CONDUIT, 2_000L);
        CUSTOM_PRICES.put(Items.SHULKER_BOX, 1_800L);
        CUSTOM_PRICES.put(Items.HEART_OF_THE_SEA, 1_200L);
        CUSTOM_PRICES.put(Items.WITHER_SKELETON_SKULL, 1_000L);
        CUSTOM_PRICES.put(Items.SHULKER_SHELL, 800L);
        CUSTOM_PRICES.put(Items.END_CRYSTAL, 450L);
        CUSTOM_PRICES.put(Items.RESPAWN_ANCHOR, 400L);
        CUSTOM_PRICES.put(Items.GOLDEN_APPLE, 350L);
        CUSTOM_PRICES.put(Items.SPONGE, 200L);
        CUSTOM_PRICES.put(Items.WET_SPONGE, 180L);

        // Руды и базовые ресурсы
        CUSTOM_PRICES.put(Items.DIAMOND_BLOCK, 2_250L);
        CUSTOM_PRICES.put(Items.DIAMOND, 250L);
        CUSTOM_PRICES.put(Items.GOLD_BLOCK, 2_250L);
        CUSTOM_PRICES.put(Items.GOLD_INGOT, 250L);
        CUSTOM_PRICES.put(Items.RAW_GOLD_BLOCK, 1_800L);
        CUSTOM_PRICES.put(Items.RAW_GOLD, 200L);
        CUSTOM_PRICES.put(Items.GOLD_NUGGET, 27L);
        CUSTOM_PRICES.put(Items.EMERALD_BLOCK, 450L);
        CUSTOM_PRICES.put(Items.EMERALD, 50L);
        CUSTOM_PRICES.put(Items.IRON_BLOCK, 360L);
        CUSTOM_PRICES.put(Items.IRON_INGOT, 40L);
        CUSTOM_PRICES.put(Items.RAW_IRON, 30L);
        CUSTOM_PRICES.put(Items.COPPER_BLOCK, 90L);
        CUSTOM_PRICES.put(Items.COPPER_INGOT, 10L);
        CUSTOM_PRICES.put(Items.LAPIS_BLOCK, 135L);
        CUSTOM_PRICES.put(Items.LAPIS_LAZULI, 15L);
        CUSTOM_PRICES.put(Items.REDSTONE_BLOCK, 90L);
        CUSTOM_PRICES.put(Items.REDSTONE, 10L);
        CUSTOM_PRICES.put(Items.COAL_BLOCK, 72L);
        CUSTOM_PRICES.put(Items.COAL, 8L);
        CUSTOM_PRICES.put(Items.CHARCOAL, 6L);
        CUSTOM_PRICES.put(Items.QUARTZ_BLOCK, 48L);
        CUSTOM_PRICES.put(Items.QUARTZ, 12L);

        // Мобы, фермы и полезные расходники
        CUSTOM_PRICES.put(Items.BLAZE_ROD, 35L);
        CUSTOM_PRICES.put(Items.BLAZE_POWDER, 15L);
        CUSTOM_PRICES.put(Items.ENDER_PEARL, 20L);
        CUSTOM_PRICES.put(Items.GHAST_TEAR, 80L);
        CUSTOM_PRICES.put(Items.PHANTOM_MEMBRANE, 45L);
        CUSTOM_PRICES.put(Items.SLIME_BALL, 15L);
        CUSTOM_PRICES.put(Items.MAGMA_CREAM, 20L);
        CUSTOM_PRICES.put(Items.GUNPOWDER, 12L);
        CUSTOM_PRICES.put(Items.BONE, 5L);
        CUSTOM_PRICES.put(Items.STRING, 4L);
        CUSTOM_PRICES.put(Items.LEATHER, 10L);
        CUSTOM_PRICES.put(Items.FEATHER, 4L);
        CUSTOM_PRICES.put(Items.EXPERIENCE_BOTTLE, 30L);
        CUSTOM_PRICES.put(Items.OBSIDIAN, 25L);
        CUSTOM_PRICES.put(Items.CRYING_OBSIDIAN, 60L);
        CUSTOM_PRICES.put(Items.COBWEB, 50L);
        CUSTOM_PRICES.put(Items.SUGAR_CANE, 3L);
        CUSTOM_PRICES.put(Items.BAMBOO, 1L);
        CUSTOM_PRICES.put(Items.CACTUS, 3L);
        CUSTOM_PRICES.put(Items.MELON_SLICE, 2L);
        CUSTOM_PRICES.put(Items.PUMPKIN, 4L);
        CUSTOM_PRICES.put(Items.WHEAT, 3L);
        CUSTOM_PRICES.put(Items.CARROT, 3L);
        CUSTOM_PRICES.put(Items.POTATO, 3L);
        CUSTOM_PRICES.put(Items.NETHER_WART, 5L);
    }

    public static void updateMarketCache(Map<String, Long> soldCounts) {
        CLIENT_SOLD_COUNTS.clear();
        CLIENT_SOLD_COUNTS.putAll(soldCounts);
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

    public static long getBaseUnitPrice(ItemStack stack) {
        if (!isSellableInSurvival(stack)) return 0L;
        Item item = stack.getItem();

        long basePrice;
        if (CUSTOM_PRICES.containsKey(item)) {
            basePrice = CUSTOM_PRICES.get(item);
        } else if (stack.isIn(ItemTags.SHULKER_BOXES)) {
            // Все 16 цветных шалкеров стоят как обычный шалкер
            basePrice = 1_800L;
        } else {
            Rarity rarity = stack.getOrDefault(DataComponentTypes.RARITY, Rarity.COMMON);
            basePrice = switch (rarity) {
                case EPIC -> 2_500L;
                case RARE -> 400L;
                case UNCOMMON -> 50L;
                case COMMON -> (item instanceof BlockItem) ? 2L : 5L;
            };
        }

        if (stack.hasEnchantments()) {
            basePrice += 150L;
        }

        return basePrice;
    }

    public static double getMarketMultiplier(ItemStack stack) {
        if (!isSellableInSurvival(stack)) return 1.0;
        String id = Registries.ITEM.getId(stack.getItem()).toString();
        long soldVolume = CLIENT_SOLD_COUNTS.getOrDefault(id, 0L);

        // Отрицательный soldVolume означает дефицит (цена до +50%), положительный — переизбыток (цена до -75%)
        if (soldVolume < 0) {
            double bonus = Math.min(0.50, Math.abs(soldVolume) * 0.01);
            return 1.0 + bonus;
        }

        // Каждые 64 проданных предмета снижают цену на 2%, минимум 25% от базовой
        double steps = soldVolume / 64.0;
        double reduction = steps * 0.02;
        return Math.max(0.25, 1.0 - reduction);
    }

    // Цена одного самого предмета (без содержимого внутри) с учётом динамического рынка
    public static long getSingleItemOnlyPrice(ItemStack stack) {
        long base = getBaseUnitPrice(stack);
        if (base <= 0) return 0L;
        double mult = getMarketMultiplier(stack);
        return Math.max(1L, Math.round(base * mult));
    }

    // Полная цена стака, включая все предметы внутри шалкеров/контейнеров
    public static long getStackPrice(ItemStack stack) {
        if (!isSellableInSurvival(stack)) return 0L;

        long shellTotal = getSingleItemOnlyPrice(stack) * stack.getCount();
        long contentsTotal = 0L;

        ContainerComponent container = stack.get(DataComponentTypes.CONTAINER);
if (container != null) {
for (ItemStack innerStack : container.iterateNonEmpty()) {
if (isSellableInSurvival(innerStack)) {
contentsTotal += getStackPrice(innerStack);
}
}
// Если сам шалкер сдублирован в стаке (>1 шт), умножаем содержимое на количество шалкеров
contentsTotal *= stack.getCount();
}
return shellTotal + contentsTotal;
}
public static boolean hasContainerContents(ItemStack stack) {
ContainerComponent container = stack.get(DataComponentTypes.CONTAINER);
if (container == null) return false;
for (ItemStack inner : container.iterateNonEmpty()) {
if (!inner.isEmpty()) return true;
}
return false;
}
public static String formatMoney(long amount) {
if (amount >= 1_000_000_000_000L) return formatUnit(amount, 1_000_000_000_000.0, "T");
if (amount >= 1_000_000_000L) return formatUnit(amount, 1_000_000_000.0, "B");
if (amount >= 1_000_000L) return formatUnit(amount, 1_000_000.0, "M");
if (amount >= 10_000L) return formatUnit(amount, 1_000.0, "k");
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

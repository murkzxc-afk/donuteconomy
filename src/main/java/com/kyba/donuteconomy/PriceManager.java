package com.kyba.donuteconomy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Rarity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PriceManager {
    private static final Map CUSTOM_PRICES = new HashMap();
    private static final Set UNOBTAINABLE_ITEMS = Set.of(
            Items.AIR, Items.BARRIER, Items.BEDROCK, Items.COMMAND_BLOCK,
            Items.CHAIN_COMMAND_BLOCK, Items.REPEATING_COMMAND_BLOCK,
            Items.COMMAND_BLOCK_MINECART, Items.STRUCTURE_BLOCK,
            Items.STRUCTURE_VOID, Items.JIGSAW, Items.LIGHT, Items.DEBUG_STICK,
            Items.KNOWLEDGE_BOOK, Items.SPAWNER, Items.TRIAL_SPAWNER,
            Items.VAULT, Items.END_PORTAL_FRAME, Items.REINFORCED_DEEPSLATE,
            Items.BUDDING_AMETHYST, Items.INFESTED_STONE, Items.INFESTED_COBBLESTONE,
            Items.INFESTED_STONE_BRICKS, Items.INFESTED_MOSSY_STONE_BRICKS,
            Items.INFESTED_CRACKED_STONE_BRICKS, Items.INFESTED_CHISELED_STONE_BRICKS,
            Items.INFESTED_DEEPSLATE, Items.PETRIFIED_OAK_SLAB, Items.PLAYER_HEAD,
            Items.FARMLAND, Items.DIRT_PATH, Items.FROGSPAWN
    );

    private static final Map CLIENT_SOLD_COUNTS = new ConcurrentHashMap();

    static {
        // Редкие артефакты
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

        // Незеритовые материалы
        CUSTOM_PRICES.put(Items.NETHERITE_BLOCK, 22_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_INGOT, 2_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_SCRAP, 600L);
        CUSTOM_PRICES.put(Items.ANCIENT_DEBRIS, 550L);

        // Незеритовая броня, инструменты и оружие
        CUSTOM_PRICES.put(Items.NETHERITE_CHESTPLATE, 4_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_LEGGINGS, 4_250L);
        CUSTOM_PRICES.put(Items.NETHERITE_HELMET, 3_750L);
        CUSTOM_PRICES.put(Items.NETHERITE_BOOTS, 3_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_PICKAXE, 3_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_AXE, 3_500L);
        CUSTOM_PRICES.put(Items.NETHERITE_SWORD, 3_250L);
        CUSTOM_PRICES.put(Items.NETHERITE_HOE, 3_250L);
        CUSTOM_PRICES.put(Items.NETHERITE_SHOVEL, 3_000L);

        // Алмазная броня, инструменты и оружие
        CUSTOM_PRICES.put(Items.DIAMOND_CHESTPLATE, 2_000L);
        CUSTOM_PRICES.put(Items.DIAMOND_LEGGINGS, 1_750L);
        CUSTOM_PRICES.put(Items.DIAMOND_HELMET, 1_250L);
        CUSTOM_PRICES.put(Items.DIAMOND_BOOTS, 1_000L);
        CUSTOM_PRICES.put(Items.DIAMOND_PICKAXE, 800L);
        CUSTOM_PRICES.put(Items.DIAMOND_AXE, 800L);
        CUSTOM_PRICES.put(Items.DIAMOND_SWORD, 550L);
        CUSTOM_PRICES.put(Items.DIAMOND_HOE, 550L);
        CUSTOM_PRICES.put(Items.DIAMOND_SHOVEL, 300L);

        // Железная броня, инструменты и оружие
        CUSTOM_PRICES.put(Items.IRON_CHESTPLATE, 320L);
        CUSTOM_PRICES.put(Items.IRON_LEGGINGS, 280L);
        CUSTOM_PRICES.put(Items.IRON_HELMET, 200L);
        CUSTOM_PRICES.put(Items.IRON_BOOTS, 160L);
        CUSTOM_PRICES.put(Items.IRON_PICKAXE, 130L);
        CUSTOM_PRICES.put(Items.IRON_AXE, 130L);
        CUSTOM_PRICES.put(Items.IRON_SWORD, 90L);
        CUSTOM_PRICES.put(Items.IRON_HOE, 90L);
        CUSTOM_PRICES.put(Items.IRON_SHOVEL, 50L);

        // Золотая броня и инструменты
        CUSTOM_PRICES.put(Items.GOLDEN_CHESTPLATE, 600L);
        CUSTOM_PRICES.put(Items.GOLDEN_LEGGINGS, 500L);
        CUSTOM_PRICES.put(Items.GOLDEN_HELMET, 400L);
        CUSTOM_PRICES.put(Items.GOLDEN_BOOTS, 350L);
        CUSTOM_PRICES.put(Items.GOLDEN_PICKAXE, 300L);
        CUSTOM_PRICES.put(Items.GOLDEN_AXE, 300L);
        CUSTOM_PRICES.put(Items.GOLDEN_SWORD, 250L);
        CUSTOM_PRICES.put(Items.GOLDEN_HOE, 250L);
        CUSTOM_PRICES.put(Items.GOLDEN_SHOVEL, 150L);

        // Кольчужная, кожаная, каменная и деревянная экипировка
        CUSTOM_PRICES.put(Items.CHAINMAIL_CHESTPLATE, 280L);
        CUSTOM_PRICES.put(Items.CHAINMAIL_LEGGINGS, 240L);
        CUSTOM_PRICES.put(Items.CHAINMAIL_HELMET, 180L);
        CUSTOM_PRICES.put(Items.CHAINMAIL_BOOTS, 150L);
        CUSTOM_PRICES.put(Items.TURTLE_HELMET, 600L);

        CUSTOM_PRICES.put(Items.LEATHER_CHESTPLATE, 60L);
        CUSTOM_PRICES.put(Items.LEATHER_LEGGINGS, 50L);
        CUSTOM_PRICES.put(Items.LEATHER_HELMET, 40L);
        CUSTOM_PRICES.put(Items.LEATHER_BOOTS, 35L);

        CUSTOM_PRICES.put(Items.STONE_PICKAXE, 15L);
        CUSTOM_PRICES.put(Items.STONE_AXE, 15L);
        CUSTOM_PRICES.put(Items.STONE_SWORD, 12L);
        CUSTOM_PRICES.put(Items.STONE_HOE, 12L);
        CUSTOM_PRICES.put(Items.STONE_SHOVEL, 10L);

        CUSTOM_PRICES.put(Items.WOODEN_PICKAXE, 8L);
        CUSTOM_PRICES.put(Items.WOODEN_AXE, 8L);
        CUSTOM_PRICES.put(Items.WOODEN_SWORD, 8L);
        CUSTOM_PRICES.put(Items.WOODEN_HOE, 8L);
        CUSTOM_PRICES.put(Items.WOODEN_SHOVEL, 6L);

        // Прочее оружие, щиты и конская броня
        CUSTOM_PRICES.put(Items.SHIELD, 60L);
        CUSTOM_PRICES.put(Items.BOW, 80L);
        CUSTOM_PRICES.put(Items.CROSSBOW, 120L);
        CUSTOM_PRICES.put(Items.FISHING_ROD, 40L);
        CUSTOM_PRICES.put(Items.SHEARS, 80L);
        CUSTOM_PRICES.put(Items.FLINT_AND_STEEL, 45L);
        CUSTOM_PRICES.put(Items.DIAMOND_HORSE_ARMOR, 1_500L);
        CUSTOM_PRICES.put(Items.GOLDEN_HORSE_ARMOR, 500L);
        CUSTOM_PRICES.put(Items.IRON_HORSE_ARMOR, 250L);
        CUSTOM_PRICES.put(Items.LEATHER_HORSE_ARMOR, 70L);

        // Специальные предметы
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

    @SuppressWarnings("unchecked")
    public static void updateMarketCache(Map soldCounts) {
        CLIENT_SOLD_COUNTS.clear();
        CLIENT_SOLD_COUNTS.putAll(soldCounts);
    }

    public static boolean isSellableInSurvival(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        if (UNOBTAINABLE_ITEMS.contains(item) || item instanceof SpawnEggItem) return false;

        String path = Registries.ITEM.getId(item).getPath();
return !path.contains("command_block") && !path.contains("structure_")
&& !path.contains("jigsaw") && !path.contains("barrier")
&& !path.contains("debug") && !path.contains("spawner")
&& !path.contains("infested_");
}
public static long getBaseUnitPrice(ItemStack stack) {
if (!isSellableInSurvival(stack)) return 0L;
Item item = stack.getItem();
long basePrice;
if (CUSTOM_PRICES.containsKey(item)) {
basePrice = (Long) CUSTOM_PRICES.get(item);
} else if (stack.isIn(ItemTags.SHULKER_BOXES)) {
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
// Бонус за каждое зачарование с учётом его уровня (+$150 за уровень)
ItemEnchantmentsComponent enchants = stack.get(DataComponentTypes.ENCHANTMENTS);
if (enchants != null && !enchants.isEmpty()) {
int totalLevels = 0;
for (var entry : enchants.getEnchantmentEntries()) {
totalLevels += entry.getIntValue();
}
basePrice += totalLevels * 150L;
}
// Бонус для зачарованных книг
ItemEnchantmentsComponent storedEnchants = stack.get(DataComponentTypes.STORED_ENCHANTMENTS);
if (storedEnchants != null && !storedEnchants.isEmpty()) {
int totalLevels = 0;
for (var entry : storedEnchants.getEnchantmentEntries()) {
totalLevels += entry.getIntValue();
}
basePrice += totalLevels * 200L;
}
return basePrice;
}
public static double getMarketMultiplier(ItemStack stack) {
if (!isSellableInSurvival(stack)) return 1.0;
String id = Registries.ITEM.getId(stack.getItem()).toString();
long soldVolume = (Long) CLIENT_SOLD_COUNTS.getOrDefault(id, 0L);
if (soldVolume < 0) {
return 1.0 + Math.min(0.50, Math.abs(soldVolume) * 0.01);
}
return Math.max(0.25, 1.0 - (soldVolume / 64.0) * 0.02);
}
public static long getSingleItemOnlyPrice(ItemStack stack) {
long base = getBaseUnitPrice(stack);
if (base <= 0) return 0L;
return Math.max(1L, Math.round(base * getMarketMultiplier(stack)));
}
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
if (amount >= 1_000_000_000_000_000L) return formatUnit(amount, 1_000_000_000_000_000.0, "q");
if (amount >= 1_000_000_000_000L) return formatUnit(amount, 1_000_000_000_000.0, "t");
if (amount >= 1_000_000_000L) return formatUnit(amount, 1_000_000_000.0, "b");
if (amount >= 1_000_000L) return formatUnit(amount, 1_000_000.0, "m");
if (amount >= 1_000L) return formatUnit(amount, 1_000.0, "k");
return String.valueOf(amount);
}
private static String formatUnit(long amount, double divisor, String suffix) {
double val = amount / divisor;
if (val == (long) val) return String.format("%d%s", (long) val, suffix);
String formatted = String.format(java.util.Locale.US, "%.1f", val);
if (formatted.endsWith(".0")) formatted = formatted.substring(0, formatted.length() - 2);
return formatted + suffix;
}
}

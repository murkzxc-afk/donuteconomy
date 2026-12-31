package com.kyba.donuteconomy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopScreenHandler extends GenericContainerScreenHandler {
    public enum Category {
        MAIN, WOOD, STONE, COLORS, NATURE, DECOR, RESOURCES, REDSTONE, POTIONS, ENCHANTS
    }

    private record ShopEntry(
            Item item,
            long unitPrice,
            int singleAmount,
            RegistryKey enchantKey,
            int enchantLevel,
            RegistryEntry potionEntry
    ) {
        ShopEntry(Item item, long unitPrice, int singleAmount) {
            this(item, unitPrice, singleAmount, null, 0, null);
        }

        static ShopEntry enchant(RegistryKey key, int level, long price) {
            return new ShopEntry(Items.ENCHANTED_BOOK, price, 1, key, level, null);
        }

        static ShopEntry potion(Item bottleItem, RegistryEntry potion, long price) {
            return new ShopEntry(bottleItem, price, 1, null, 0, potion);
        }
    }

    private static final EnumMap CATALOG = new EnumMap(Category.class);
    private static final int ITEMS_PER_PAGE = 28;

    static {
        // 1. Дерево и листва
        CATALOG.put(Category.WOOD, new ShopEntry[]{
                new ShopEntry(Items.OAK_LOG, 12L, 1),
                new ShopEntry(Items.OAK_PLANKS, 4L, 1),
                new ShopEntry(Items.OAK_LEAVES, 6L, 1),
                new ShopEntry(Items.SPRUCE_LOG, 12L, 1),
                new ShopEntry(Items.SPRUCE_PLANKS, 4L, 1),
                new ShopEntry(Items.SPRUCE_LEAVES, 6L, 1),
                new ShopEntry(Items.BIRCH_LOG, 12L, 1),
                new ShopEntry(Items.BIRCH_PLANKS, 4L, 1),
                new ShopEntry(Items.BIRCH_LEAVES, 6L, 1),
                new ShopEntry(Items.JUNGLE_LOG, 15L, 1),
                new ShopEntry(Items.JUNGLE_PLANKS, 5L, 1),
                new ShopEntry(Items.ACACIA_LOG, 15L, 1),
                new ShopEntry(Items.ACACIA_PLANKS, 5L, 1),
                new ShopEntry(Items.DARK_OAK_LOG, 15L, 1),
                new ShopEntry(Items.DARK_OAK_PLANKS, 5L, 1),
                new ShopEntry(Items.MANGROVE_LOG, 18L, 1),
                new ShopEntry(Items.MANGROVE_PLANKS, 6L, 1),
                new ShopEntry(Items.CHERRY_LOG, 18L, 1),
                new ShopEntry(Items.CHERRY_PLANKS, 6L, 1),
                new ShopEntry(Items.CHERRY_LEAVES, 8L, 1),
                new ShopEntry(Items.PALE_OAK_LOG, 20L, 1),
                new ShopEntry(Items.PALE_OAK_PLANKS, 6L, 1),
                new ShopEntry(Items.BAMBOO_BLOCK, 12L, 1),
                new ShopEntry(Items.BAMBOO_PLANKS, 4L, 1),
                new ShopEntry(Items.CRIMSON_STEM, 20L, 1),
                new ShopEntry(Items.CRIMSON_PLANKS, 6L, 1),
                new ShopEntry(Items.WARPED_STEM, 20L, 1),
                new ShopEntry(Items.WARPED_PLANKS, 6L, 1)
        });

        // 2. Камни и кирпичи
        CATALOG.put(Category.STONE, new ShopEntry[]{
                new ShopEntry(Items.COBBLESTONE, 4L, 1),
                new ShopEntry(Items.MOSSY_COBBLESTONE, 8L, 1),
                new ShopEntry(Items.STONE, 6L, 1),
                new ShopEntry(Items.SMOOTH_STONE, 10L, 1),
                new ShopEntry(Items.STONE_BRICKS, 8L, 1),
                new ShopEntry(Items.MOSSY_STONE_BRICKS, 10L, 1),
                new ShopEntry(Items.COBBLED_DEEPSLATE, 6L, 1),
                new ShopEntry(Items.DEEPSLATE_BRICKS, 10L, 1),
                new ShopEntry(Items.DEEPSLATE_TILES, 12L, 1),
                new ShopEntry(Items.TUFF, 8L, 1),
                new ShopEntry(Items.TUFF_BRICKS, 12L, 1),
                new ShopEntry(Items.ANDESITE, 6L, 1),
                new ShopEntry(Items.POLISHED_ANDESITE, 8L, 1),
                new ShopEntry(Items.DIORITE, 6L, 1),
                new ShopEntry(Items.POLISHED_DIORITE, 8L, 1),
                new ShopEntry(Items.GRANITE, 6L, 1),
                new ShopEntry(Items.POLISHED_GRANITE, 8L, 1),
                new ShopEntry(Items.CALCITE, 15L, 1),
                new ShopEntry(Items.DRIPSTONE_BLOCK, 12L, 1),
                new ShopEntry(Items.BLACKSTONE, 10L, 1),
                new ShopEntry(Items.POLISHED_BLACKSTONE_BRICKS, 14L, 1),
                new ShopEntry(Items.BASALT, 10L, 1),
                new ShopEntry(Items.SMOOTH_BASALT, 12L, 1),
                new ShopEntry(Items.NETHERRACK, 3L, 1),
                new ShopEntry(Items.NETHER_BRICKS, 10L, 1),
                new ShopEntry(Items.RED_NETHER_BRICKS, 14L, 1),
                new ShopEntry(Items.END_STONE, 12L, 1),
                new ShopEntry(Items.END_STONE_BRICKS, 16L, 1),
                new ShopEntry(Items.QUARTZ_BLOCK, 60L, 1),
                new ShopEntry(Items.QUARTZ_BRICKS, 65L, 1),
                new ShopEntry(Items.PRISMARINE, 20L, 1),
                new ShopEntry(Items.PRISMARINE_BRICKS, 25L, 1),
                new ShopEntry(Items.DARK_PRISMARINE, 30L, 1),
                new ShopEntry(Items.BRICKS, 16L, 1),
                new ShopEntry(Items.MUD_BRICKS, 14L, 1),
                new ShopEntry(Items.OBSIDIAN, 80L, 1),
                new ShopEntry(Items.CRYING_OBSIDIAN, 180L, 1)
        });

        // 3. Цветные блоки и стекло
        CATALOG.put(Category.COLORS, new ShopEntry[]{
                new ShopEntry(Items.GLASS, 10L, 1),
                new ShopEntry(Items.TINTED_GLASS, 35L, 1),
                new ShopEntry(Items.WHITE_STAINED_GLASS, 12L, 1),
                new ShopEntry(Items.BLACK_STAINED_GLASS, 12L, 1),
                new ShopEntry(Items.GRAY_STAINED_GLASS, 12L, 1),
                new ShopEntry(Items.LIGHT_BLUE_STAINED_GLASS, 12L, 1),
                new ShopEntry(Items.RED_STAINED_GLASS, 12L, 1),
                new ShopEntry(Items.WHITE_CONCRETE, 15L, 1),
                new ShopEntry(Items.LIGHT_GRAY_CONCRETE, 15L, 1),
                new ShopEntry(Items.GRAY_CONCRETE, 15L, 1),
                new ShopEntry(Items.BLACK_CONCRETE, 15L, 1),
                new ShopEntry(Items.RED_CONCRETE, 15L, 1),
                new ShopEntry(Items.ORANGE_CONCRETE, 15L, 1),
                new ShopEntry(Items.YELLOW_CONCRETE, 15L, 1),
                new ShopEntry(Items.LIME_CONCRETE, 15L, 1),
                new ShopEntry(Items.GREEN_CONCRETE, 15L, 1),
                new ShopEntry(Items.CYAN_CONCRETE, 15L, 1),
                new ShopEntry(Items.LIGHT_BLUE_CONCRETE, 15L, 1),
                new ShopEntry(Items.BLUE_CONCRETE, 15L, 1),
                new ShopEntry(Items.PURPLE_CONCRETE, 15L, 1),
                new ShopEntry(Items.MAGENTA_CONCRETE, 15L, 1),
                new ShopEntry(Items.PINK_CONCRETE, 15L, 1),
                new ShopEntry(Items.TERRACOTTA, 14L, 1),
                new ShopEntry(Items.WHITE_TERRACOTTA, 16L, 1),
                new ShopEntry(Items.CYAN_TERRACOTTA, 16L, 1),
                new ShopEntry(Items.WHITE_WOOL, 12L, 1),
                new ShopEntry(Items.BLACK_WOOL, 12L, 1),
                new ShopEntry(Items.RED_WOOL, 12L, 1)
        });

        // 4. Природа и фермерство
        CATALOG.put(Category.NATURE, new ShopEntry[]{
                new ShopEntry(Items.GRASS_BLOCK, 10L, 1),
                new ShopEntry(Items.DIRT, 4L, 1),
                new ShopEntry(Items.PODZOL, 12L, 1),
                new ShopEntry(Items.MYCELIUM, 20L, 1),
                new ShopEntry(Items.MOSS_BLOCK, 10L, 1),
                new ShopEntry(Items.SAND, 5L, 1),
                new ShopEntry(Items.RED_SAND, 8L, 1),
                new ShopEntry(Items.SANDSTONE, 12L, 1),
                new ShopEntry(Items.GRAVEL, 5L, 1),
                new ShopEntry(Items.CLAY, 15L, 1),
                new ShopEntry(Items.ICE, 12L, 1),
                new ShopEntry(Items.PACKED_ICE, 30L, 1),
                new ShopEntry(Items.BLUE_ICE, 90L, 1),
                new ShopEntry(Items.SNOW_BLOCK, 8L, 1),
                new ShopEntry(Items.SOUL_SAND, 15L, 1),
                new ShopEntry(Items.SOUL_SOIL, 15L, 1),
                new ShopEntry(Items.MAGMA_BLOCK, 20L, 1),
                new ShopEntry(Items.SUGAR_CANE, 15L, 1),
                new ShopEntry(Items.BAMBOO, 10L, 1),
                new ShopEntry(Items.CACTUS, 15L, 1),
                new ShopEntry(Items.KELP, 10L, 1),
                new ShopEntry(Items.WHEAT_SEEDS, 8L, 1),
                new ShopEntry(Items.CARROT, 12L, 1),
                new ShopEntry(Items.POTATO, 12L, 1),
                new ShopEntry(Items.MELON_SLICE, 10L, 1),
                new ShopEntry(Items.PUMPKIN, 15L, 1),
                new ShopEntry(Items.NETHER_WART, 25L, 1),
                new ShopEntry(Items.SWEET_BERRIES, 12L, 1)
        });

        // 5. Декор и освещение
        CATALOG.put(Category.DECOR, new ShopEntry[]{
                new ShopEntry(Items.TORCH, 5L, 16),
                new ShopEntry(Items.LANTERN, 25L, 1),
new ShopEntry(Items.SOUL_LANTERN, 30L, 1),
new ShopEntry(Items.GLOWSTONE, 45L, 1),
new ShopEntry(Items.SEA_LANTERN, 65L, 1),
new ShopEntry(Items.SHROOMLIGHT, 55L, 1),
new ShopEntry(Items.OCHRE_FROGLIGHT, 85L, 1),
new ShopEntry(Items.VERDANT_FROGLIGHT, 85L, 1),
new ShopEntry(Items.PEARLESCENT_FROGLIGHT, 85L, 1),
new ShopEntry(Items.END_ROD, 120L, 1),
new ShopEntry(Items.REDSTONE_LAMP, 65L, 1),
new ShopEntry(Items.BOOKSHELF, 45L, 1),
new ShopEntry(Items.CHISELED_BOOKSHELF, 55L, 1),
new ShopEntry(Items.BARREL, 18L, 1),
new ShopEntry(Items.CHEST, 20L, 1),
new ShopEntry(Items.ENDER_CHEST, 1_500L, 1),
new ShopEntry(Items.ANVIL, 1_200L, 1),
new ShopEntry(Items.ENCHANTING_TABLE, 3_500L, 1),
new ShopEntry(Items.BREWING_STAND, 450L, 1),
new ShopEntry(Items.IRON_CHAIN, 25L, 1),
new ShopEntry(Items.IRON_BARS, 20L, 1),
new ShopEntry(Items.SCAFFOLDING, 12L, 16),
new ShopEntry(Items.ITEM_FRAME, 25L, 1),
new ShopEntry(Items.GLOW_ITEM_FRAME, 45L, 1),
new ShopEntry(Items.PAINTING, 25L, 1),
new ShopEntry(Items.FLOWER_POT, 20L, 1),
new ShopEntry(Items.CANDLE, 20L, 1),
new ShopEntry(Items.BELL, 800L, 1)
});
// 6. Руды и редкие ресурсы
CATALOG.put(Category.RESOURCES, new ShopEntry[]{
new ShopEntry(Items.COAL, 20L, 1),
new ShopEntry(Items.COPPER_INGOT, 25L, 1),
new ShopEntry(Items.IRON_INGOT, 100L, 1),
new ShopEntry(Items.GOLD_INGOT, 250L, 1),
new ShopEntry(Items.LAPIS_LAZULI, 35L, 1),
new ShopEntry(Items.REDSTONE, 25L, 1),
new ShopEntry(Items.QUARTZ, 20L, 1),
new ShopEntry(Items.AMETHYST_SHARD, 30L, 1),
new ShopEntry(Items.EMERALD, 120L, 1),
new ShopEntry(Items.DIAMOND, 500L, 1),
new ShopEntry(Items.NETHERITE_INGOT, 7_500L, 1),
new ShopEntry(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 10_000L, 1),
new ShopEntry(Items.BLAZE_ROD, 110L, 1),
new ShopEntry(Items.GHAST_TEAR, 250L, 1),
new ShopEntry(Items.SLIME_BALL, 45L, 1),
new ShopEntry(Items.MAGMA_CREAM, 55L, 1),
new ShopEntry(Items.GUNPOWDER, 35L, 1),
new ShopEntry(Items.BONE, 15L, 1),
new ShopEntry(Items.STRING, 12L, 1),
new ShopEntry(Items.LEATHER, 30L, 1),
new ShopEntry(Items.FEATHER, 12L, 1),
new ShopEntry(Items.INK_SAC, 20L, 1),
new ShopEntry(Items.GLOW_INK_SAC, 40L, 1),
new ShopEntry(Items.PHANTOM_MEMBRANE, 180L, 1),
new ShopEntry(Items.SPONGE, 600L, 1),
new ShopEntry(Items.SHULKER_SHELL, 2_500L, 1),
new ShopEntry(Items.HEART_OF_THE_SEA, 4_500L, 1),
new ShopEntry(Items.BEACON, 35_000L, 1)
});
// 7. Редстоун и механизмы
CATALOG.put(Category.REDSTONE, new ShopEntry[]{
new ShopEntry(Items.REDSTONE, 25L, 16),
new ShopEntry(Items.REDSTONE_BLOCK, 225L, 1),
new ShopEntry(Items.REPEATER, 45L, 1),
new ShopEntry(Items.COMPARATOR, 60L, 1),
new ShopEntry(Items.PISTON, 65L, 1),
new ShopEntry(Items.STICKY_PISTON, 95L, 1),
new ShopEntry(Items.OBSERVER, 85L, 1),
new ShopEntry(Items.HOPPER, 260L, 1),
new ShopEntry(Items.DISPENSER, 75L, 1),
new ShopEntry(Items.DROPPER, 55L, 1),
new ShopEntry(Items.CRAFTER, 150L, 1),
new ShopEntry(Items.SLIME_BLOCK, 220L, 1),
new ShopEntry(Items.HONEY_BLOCK, 200L, 1),
new ShopEntry(Items.TARGET, 60L, 1),
new ShopEntry(Items.DAYLIGHT_DETECTOR, 80L, 1),
new ShopEntry(Items.LEVER, 10L, 1),
new ShopEntry(Items.STONE_BUTTON, 10L, 1),
new ShopEntry(Items.TRIPWIRE_HOOK, 25L, 1),
new ShopEntry(Items.RAIL, 15L, 16),
new ShopEntry(Items.POWERED_RAIL, 65L, 16),
new ShopEntry(Items.DETECTOR_RAIL, 50L, 16),
new ShopEntry(Items.ACTIVATOR_RAIL, 50L, 16),
new ShopEntry(Items.MINECART, 250L, 1),
new ShopEntry(Items.HOPPER_MINECART, 500L, 1),
new ShopEntry(Items.CHEST_MINECART, 280L, 1),
new ShopEntry(Items.TNT, 180L, 1)
});
// 8. Зелья, еда и PvP
CATALOG.put(Category.POTIONS, new ShopEntry[]{
new ShopEntry(Items.ENDER_PEARL, 60L, 16),
new ShopEntry(Items.EXPERIENCE_BOTTLE, 90L, 16),
new ShopEntry(Items.FIREWORK_ROCKET, 25L, 16),
new ShopEntry(Items.GOLDEN_CARROT, 30L, 16),
new ShopEntry(Items.COOKED_BEEF, 12L, 16),
new ShopEntry(Items.GOLDEN_APPLE, 1_000L, 1),
new ShopEntry(Items.ENCHANTED_GOLDEN_APPLE, 12_000L, 1),
new ShopEntry(Items.TOTEM_OF_UNDYING, 9_000L, 1),
new ShopEntry(Items.END_CRYSTAL, 1_500L, 1),
new ShopEntry(Items.RESPAWN_ANCHOR, 1_200L, 1),
new ShopEntry(Items.WIND_CHARGE, 45L, 16),
ShopEntry.potion(Items.POTION, Potions.STRONG_STRENGTH, 750L),
ShopEntry.potion(Items.POTION, Potions.STRONG_SWIFTNESS, 600L),
ShopEntry.potion(Items.POTION, Potions.LONG_FIRE_RESISTANCE, 500L),
ShopEntry.potion(Items.POTION, Potions.LONG_INVISIBILITY, 650L),
ShopEntry.potion(Items.POTION, Potions.LONG_NIGHT_VISION, 400L),
ShopEntry.potion(Items.POTION, Potions.LONG_WATER_BREATHING, 400L),
ShopEntry.potion(Items.SPLASH_POTION, Potions.STRONG_HEALING, 650L),
ShopEntry.potion(Items.SPLASH_POTION, Potions.STRONG_REGENERATION, 800L),
ShopEntry.potion(Items.SPLASH_POTION, Potions.STRONG_TURTLE_MASTER, 1_200L)
});
// 9. Все топовые зачарованные книги
CATALOG.put(Category.ENCHANTS, new ShopEntry[]{
ShopEntry.enchant(Enchantments.MENDING, 1, 6_500L),
ShopEntry.enchant(Enchantments.UNBREAKING, 3, 3_500L),
ShopEntry.enchant(Enchantments.PROTECTION, 4, 4_500L),
ShopEntry.enchant(Enchantments.FIRE_PROTECTION, 4, 2_500L),
ShopEntry.enchant(Enchantments.BLAST_PROTECTION, 4, 2_500L),
ShopEntry.enchant(Enchantments.PROJECTILE_PROTECTION, 4, 2_500L),
ShopEntry.enchant(Enchantments.FEATHER_FALLING, 4, 3_500L),
ShopEntry.enchant(Enchantments.DEPTH_STRIDER, 3, 3_000L),
ShopEntry.enchant(Enchantments.FROST_WALKER, 2, 2_500L),
ShopEntry.enchant(Enchantments.SOUL_SPEED, 3, 4_000L),
ShopEntry.enchant(Enchantments.SWIFT_SNEAK, 3, 4_500L),
ShopEntry.enchant(Enchantments.RESPIRATION, 3, 2_500L),
ShopEntry.enchant(Enchantments.AQUA_AFFINITY, 1, 2_000L),
ShopEntry.enchant(Enchantments.THORNS, 3, 3_000L),
ShopEntry.enchant(Enchantments.SHARPNESS, 5, 4_500L),
ShopEntry.enchant(Enchantments.SMITE, 5, 3_000L),
ShopEntry.enchant(Enchantments.BANE_OF_ARTHROPODS, 5, 2_000L),
ShopEntry.enchant(Enchantments.LOOTING, 3, 4_500L),
ShopEntry.enchant(Enchantments.FIRE_ASPECT, 2, 3_000L),
ShopEntry.enchant(Enchantments.SWEEPING_EDGE, 3, 3_000L),
ShopEntry.enchant(Enchantments.KNOCKBACK, 2, 2_000L),
ShopEntry.enchant(Enchantments.EFFICIENCY, 5, 4_500L),
ShopEntry.enchant(Enchantments.FORTUNE, 3, 5_000L),
ShopEntry.enchant(Enchantments.SILK_TOUCH, 1, 4_500L),
ShopEntry.enchant(Enchantments.POWER, 5, 4_000L),
ShopEntry.enchant(Enchantments.INFINITY, 1, 5_000L),
ShopEntry.enchant(Enchantments.FLAME, 1, 2_500L),
ShopEntry.enchant(Enchantments.PUNCH, 2, 2_000L),
ShopEntry.enchant(Enchantments.LOYALTY, 3, 3_000L),
ShopEntry.enchant(Enchantments.RIPTIDE, 3, 3_500L),
ShopEntry.enchant(Enchantments.CHANNELING, 1, 2_500L),
ShopEntry.enchant(Enchantments.IMPALING, 5, 3_000L),
ShopEntry.enchant(Enchantments.MULTISHOT, 1, 2_500L),
ShopEntry.enchant(Enchantments.PIERCING, 4, 2_500L),
ShopEntry.enchant(Enchantments.QUICK_CHARGE, 3, 3_000L),
ShopEntry.enchant(Enchantments.DENSITY, 5, 5_000L),
ShopEntry.enchant(Enchantments.BREACH, 4, 5_000L),
ShopEntry.enchant(Enchantments.WIND_BURST, 3, 6_000L),
ShopEntry.enchant(Enchantments.LURE, 3, 2_000L),
ShopEntry.enchant(Enchantments.LUCK_OF_THE_SEA, 3, 2_000L)
});
}
private final SimpleInventory shopInventory;
private final DynamicRegistryManager registryManager;
private Category currentCategory = Category.MAIN;
private int currentPage = 0;
private final Map activeSlotMap = new HashMap();
public ShopScreenHandler(int syncId, PlayerInventory playerInventory) {
this(syncId, playerInventory, new SimpleInventory(54));
}
private ShopScreenHandler(int syncId, PlayerInventory playerInventory, SimpleInventory inventory) {
super(ScreenHandlerType.GENERIC_9X6, syncId, playerInventory, inventory, 6);
this.shopInventory = inventory;
this.registryManager = playerInventory.player.getEntityWorld().getRegistryManager();
renderCurrentView();
}
private void renderCurrentView() {
shopInventory.clear();
activeSlotMap.clear();
ItemStack border = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
border.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
for (int i = 0; i < 54; i++) {
int row = i / 9;
int col = i % 9;
if (row == 0 || row == 5 || col == 0 || col == 8) {
shopInventory.setStack(i, border.copy());
}
}
if (currentCategory == Category.MAIN) {
shopInventory.setStack(10, createCategoryIcon(Items.OAK_LOG, "Дерево и листва", Formatting.GOLD, "Все породы брёвен, досок и листвы"));
shopInventory.setStack(12, createCategoryIcon(Items.STONE_BRICKS, "Камни и кирпичи", Formatting.AQUA, "Камень, сланец, туф, кварц, обсидиан"));
shopInventory.setStack(14, createCategoryIcon(Items.LIGHT_BLUE_CONCRETE, "Цветные блоки и стекло", Formatting.BLUE, "Бетон, терракота, шерсть, стекло"));
shopInventory.setStack(16, createCategoryIcon(Items.GRASS_BLOCK, "Природа и фермы", Formatting.GREEN, "Земля, мох, лёд, песок, семена, культуры"));
shopInventory.setStack(28, createCategoryIcon(Items.LANTERN, "Декор и освещение", Formatting.YELLOW, "Фонари, светящиеся блоки, полки, наковальни"));
shopInventory.setStack(30, createCategoryIcon(Items.DIAMOND, "Руды и ресурсы", Formatting.DARK_AQUA, "Слитки, алмазы, незерит, лут мобов, маяк"));
shopInventory.setStack(32, createCategoryIcon(Items.REDSTONE, "Редстоун и механизмы", Formatting.RED, "Поршни, воронки, наблюдатели, рельсы"));
shopInventory.setStack(34, createCategoryIcon(Items.POTION, "Зелья, еда и PvP", Formatting.LIGHT_PURPLE, "Зелья, золотые яблоки, тотемы, фейерверки"));
shopInventory.setStack(40, createCategoryIcon(Items.ENCHANTED_BOOK, "Зачарованные книги", Formatting.LIGHT_PURPLE, "Все максимальные чары (Починка, Защита IV...)"));
} else {
renderCategoryItems();
}
}
private ItemStack createCategoryIcon(Item item, String title, Formatting color, String description) {
ItemStack icon = new ItemStack(item);
icon.set(DataComponentTypes.CUSTOM_NAME, Text.literal(title).formatted(color, Formatting.BOLD));
icon.set(DataComponentTypes.LORE, new LoreComponent(List.of(
Text.literal(description).formatted(Formatting.GRAY),
Text.literal("Нажмите, чтобы открыть раздел").formatted(Formatting.YELLOW)
)));
return icon;
}
private void renderCategoryItems() {
ShopEntry[] items = (ShopEntry[]) CATALOG.getOrDefault(currentCategory, new ShopEntry[0]);
int totalPages = Math.max(1, (int) Math.ceil((double) items.length / ITEMS_PER_PAGE));
if (currentPage >= totalPages) currentPage = totalPages - 1;
if (currentPage < 0) currentPage = 0;
int startIdx = currentPage * ITEMS_PER_PAGE;
int endIdx = Math.min(startIdx + ITEMS_PER_PAGE, items.length);
int idx = startIdx;
for (int row = 1; row <= 4 && idx < endIdx; row++) {
for (int col = 1; col <= 7 && idx < endIdx; col++) {
int slot = row * 9 + col;
ShopEntry entry = items[idx++];
activeSlotMap.put(slot, entry);
shopInventory.setStack(slot, createShopItemDisplay(entry));
}
}
ItemStack backBtn = new ItemStack(Items.BARRIER);
backBtn.set(DataComponentTypes.CUSTOM_NAME, Text.literal("« Назад к категориям").formatted(Formatting.RED, Formatting.BOLD));
shopInventory.setStack(49, backBtn);
if (currentPage > 0) {
ItemStack prevBtn = new ItemStack(Items.ARROW);
prevBtn.set(DataComponentTypes.CUSTOM_NAME, Text.literal("← Предыдущая страница").formatted(Formatting.YELLOW));
shopInventory.setStack(48, prevBtn);
}
if (currentPage + 1 < totalPages) {
ItemStack nextBtn = new ItemStack(Items.ARROW);
nextBtn.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Следующая страница →").formatted(Formatting.YELLOW));
shopInventory.setStack(50, nextBtn);
}
}
@SuppressWarnings({"unchecked", "rawtypes"})
private ItemStack createBaseStack(ShopEntry entry, int amount) {
ItemStack stack = new ItemStack(entry.item(), amount);
if (entry.enchantKey() != null && registryManager != null) {
var registry = registryManager.getOrThrow(RegistryKeys.ENCHANTMENT);
var enchOpt = registry.getOptional(entry.enchantKey());
if (enchOpt.isPresent()) {
stack.addEnchantment((RegistryEntry) enchOpt.get(), entry.enchantLevel());
}
}
if (entry.potionEntry() != null) {
stack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(entry.potionEntry()));
}
return stack;
}
private ItemStack createShopItemDisplay(ShopEntry entry) {
ItemStack display = createBaseStack(entry, entry.singleAmount());
int maxStack = display.getMaxCount();
long batchPrice = entry.unitPrice() * entry.singleAmount();
long stackPrice = entry.unitPrice() * maxStack;
if (maxStack > entry.singleAmount()) {
display.set(DataComponentTypes.LORE, new LoreComponent(List.of(
Text.literal("Цена за 1 шт: ").formatted(Formatting.GRAY)
.append(Text.literal("$" + PriceManager.formatMoney(entry.unitPrice())).formatted(Formatting.GREEN, Formatting.BOLD)),
Text.literal("ЛКМ: ").formatted(Formatting.YELLOW)
.append(Text.literal("купить " + entry.singleAmount() + " шт ($" + PriceManager.formatMoney(batchPrice) + ")").formatted(Formatting.WHITE)),
Text.literal("ПКМ: ").formatted(Formatting.AQUA)
.append(Text.literal("купить стак " + maxStack + " шт ($" + PriceManager.formatMoney(stackPrice) + ")").formatted(Formatting.WHITE))
)));
} else {
display.set(DataComponentTypes.LORE, new LoreComponent(List.of(
Text.literal("Цена: ").formatted(Formatting.GRAY)
.append(Text.literal("$" + PriceManager.formatMoney(entry.unitPrice())).formatted(Formatting.GREEN, Formatting.BOLD)),
Text.literal("Нажмите, чтобы купить 1 шт").formatted(Formatting.YELLOW)
)));
}
return display;
}
@Override
public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
if (slotIndex >= 0 && slotIndex < 54) {
if (currentCategory == Category.MAIN) {
switch (slotIndex) {
case 10 -> { currentCategory = Category.WOOD; currentPage = 0; renderCurrentView(); }
case 12 -> { currentCategory = Category.STONE; currentPage = 0; renderCurrentView(); }
case 14 -> { currentCategory = Category.COLORS; currentPage = 0; renderCurrentView(); }
case 16 -> { currentCategory = Category.NATURE; currentPage = 0; renderCurrentView(); }
case 28 -> { currentCategory = Category.DECOR; currentPage = 0; renderCurrentView(); }
case 30 -> { currentCategory = Category.RESOURCES; currentPage = 0; renderCurrentView(); }
case 32 -> { currentCategory = Category.REDSTONE; currentPage = 0; renderCurrentView(); }
case 34 -> { currentCategory = Category.POTIONS; currentPage = 0; renderCurrentView(); }
case 40 -> { currentCategory = Category.ENCHANTS; currentPage = 0; renderCurrentView(); }
}
return;
}
if (slotIndex == 49) {
currentCategory = Category.MAIN;
currentPage = 0;
renderCurrentView();
return;
}
if (slotIndex == 48 && currentPage > 0) {
currentPage--;
renderCurrentView();
return;
}
if (slotIndex == 50) {
currentPage++;
renderCurrentView();
return;
}
if (player instanceof ServerPlayerEntity serverPlayer && activeSlotMap.containsKey(slotIndex)) {
ShopEntry entry = (ShopEntry) activeSlotMap.get(slotIndex);
ItemStack template = new ItemStack(entry.item());
int maxStack = template.getMaxCount();
int amountToBuy = (button == 1 && maxStack > entry.singleAmount())
? maxStack : entry.singleAmount();
long totalCost = entry.unitPrice() * amountToBuy;
MinecraftServer server = serverPlayer.getEntityWorld().getServer();
if (server != null) {
EconomyState state = EconomyState.getServerState(server);
if (!state.isShopEnabled()) {
serverPlayer.sendMessage(Text.literal("Магазин сейчас отключён администратором.").formatted(Formatting.RED), false);
serverPlayer.closeHandledScreen();
return;
}
if (!state.subtractBalance(serverPlayer.getUuid(), totalCost)) {
serverPlayer.sendMessage(
Text.literal("Недостаточно денег! Нужно: ").formatted(Formatting.RED)
.append(Text.literal("$" + PriceManager.formatMoney(totalCost)).formatted(Formatting.WHITE, Formatting.BOLD)),
false
);
serverPlayer.getEntityWorld().playSound(null, serverPlayer.getBlockPos(),
SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.MASTER, 1.0f, 1.0f);
return;
}
DonutEconomyMod.syncBalance(serverPlayer);
ItemStack purchased = createBaseStack(entry, amountToBuy);
// Запоминаем имя предмета ДО вставки в инвентарь, так как insertStack обнуляет count исходного стака до Air
Text itemName = purchased.getName().copy().formatted(Formatting.AQUA);
if (!serverPlayer.getInventory().insertStack(purchased)) {
serverPlayer.dropItem(purchased, false);
}
serverPlayer.getEntityWorld().playSound(null, serverPlayer.getBlockPos(),
SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 1.0f, 1.2f);
serverPlayer.sendMessage(
Text.literal("Куплено: ").formatted(Formatting.GREEN)
.append(Text.literal(amountToBuy + "x ").formatted(Formatting.WHITE, Formatting.BOLD))
.append(itemName)
.append(Text.literal(" за $" + PriceManager.formatMoney(totalCost)).formatted(Formatting.GREEN)),
false
);
}
}
return;
}
if (actionType == SlotActionType.QUICK_MOVE) return;
super.onSlotClick(slotIndex, button, actionType, player);
}
@Override
public ItemStack quickMove(PlayerEntity player, int slot) {
return ItemStack.EMPTY;
}
}

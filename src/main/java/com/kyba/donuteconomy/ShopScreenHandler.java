package com.kyba.donuteconomy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ShopScreenHandler extends GenericContainerScreenHandler {
    public enum Category {
        MAIN, WOOD, STONE, REDSTONE, POTIONS, ENCHANTS, SPAWNERS
    }

    private record ShopEntry(
            Item item,
            long unitPrice,
            int singleAmount,
            String spawnerEntityId,
            String customTitle,
            RegistryKey<Enchantment> enchantKey,
            int enchantLevel,
            RegistryEntry<Potion> potionEntry
    ) {
        ShopEntry(Item item, long unitPrice, int singleAmount) {
            this(item, unitPrice, singleAmount, null, null, null, 0, null);
        }

        static ShopEntry spawner(String entityId, String title, long price) {
            return new ShopEntry(Items.SPAWNER, price, 1, entityId, title, null, 0, null);
        }

        static ShopEntry enchant(RegistryKey<Enchantment> key, int level, long price) {
            return new ShopEntry(Items.ENCHANTED_BOOK, price, 1, null, null, key, level, null);
        }

        static ShopEntry potion(Item bottleItem, RegistryEntry<Potion> potion, long price) {
            return new ShopEntry(bottleItem, price, 1, null, null, null, 0, potion);
        }
    }

    private static final Map<Category, List<ShopEntry>> CATALOG = new HashMap<>();
    private static final int ITEMS_PER_PAGE = 28;

    static {
        // 1. Дерево и декор
        List<ShopEntry> wood = new ArrayList<>();
        wood.add(new ShopEntry(Items.OAK_LOG, 12L, 1));
        wood.add(new ShopEntry(Items.OAK_PLANKS, 4L, 1));
        wood.add(new ShopEntry(Items.SPRUCE_LOG, 12L, 1));
        wood.add(new ShopEntry(Items.SPRUCE_PLANKS, 4L, 1));
        wood.add(new ShopEntry(Items.BIRCH_LOG, 12L, 1));
        wood.add(new ShopEntry(Items.BIRCH_PLANKS, 4L, 1));
        wood.add(new ShopEntry(Items.JUNGLE_LOG, 15L, 1));
        wood.add(new ShopEntry(Items.JUNGLE_PLANKS, 5L, 1));
        wood.add(new ShopEntry(Items.ACACIA_LOG, 15L, 1));
        wood.add(new ShopEntry(Items.ACACIA_PLANKS, 5L, 1));
        wood.add(new ShopEntry(Items.DARK_OAK_LOG, 15L, 1));
        wood.add(new ShopEntry(Items.DARK_OAK_PLANKS, 5L, 1));
        wood.add(new ShopEntry(Items.MANGROVE_LOG, 18L, 1));
        wood.add(new ShopEntry(Items.MANGROVE_PLANKS, 6L, 1));
        wood.add(new ShopEntry(Items.CHERRY_LOG, 18L, 1));
        wood.add(new ShopEntry(Items.CHERRY_PLANKS, 6L, 1));
        wood.add(new ShopEntry(Items.PALE_OAK_LOG, 20L, 1));
        wood.add(new ShopEntry(Items.PALE_OAK_PLANKS, 6L, 1));
        wood.add(new ShopEntry(Items.BAMBOO_BLOCK, 12L, 1));
        wood.add(new ShopEntry(Items.BAMBOO_PLANKS, 4L, 1));
        wood.add(new ShopEntry(Items.CRIMSON_STEM, 20L, 1));
        wood.add(new ShopEntry(Items.CRIMSON_PLANKS, 6L, 1));
        wood.add(new ShopEntry(Items.WARPED_STEM, 20L, 1));
        wood.add(new ShopEntry(Items.WARPED_PLANKS, 6L, 1));
        wood.add(new ShopEntry(Items.BOOKSHELF, 45L, 1));
        wood.add(new ShopEntry(Items.LANTERN, 25L, 1));
        wood.add(new ShopEntry(Items.SOUL_LANTERN, 30L, 1));
        wood.add(new ShopEntry(Items.BARREL, 18L, 1));
        wood.add(new ShopEntry(Items.MOSS_BLOCK, 10L, 1));
        wood.add(new ShopEntry(Items.AZALEA_LEAVES, 8L, 1));
        CATALOG.put(Category.WOOD, wood);

        // 2. Камни и стройматериалы
        List<ShopEntry> stone = new ArrayList<>();
        stone.add(new ShopEntry(Items.COBBLESTONE, 4L, 1));
        stone.add(new ShopEntry(Items.STONE, 6L, 1));
        stone.add(new ShopEntry(Items.STONE_BRICKS, 8L, 1));
        stone.add(new ShopEntry(Items.MOSSY_STONE_BRICKS, 10L, 1));
        stone.add(new ShopEntry(Items.COBBLED_DEEPSLATE, 6L, 1));
        stone.add(new ShopEntry(Items.DEEPSLATE_BRICKS, 10L, 1));
        stone.add(new ShopEntry(Items.TUFF, 8L, 1));
        stone.add(new ShopEntry(Items.TUFF_BRICKS, 12L, 1));
        stone.add(new ShopEntry(Items.ANDESITE, 6L, 1));
        stone.add(new ShopEntry(Items.DIORITE, 6L, 1));
        stone.add(new ShopEntry(Items.GRANITE, 6L, 1));
        stone.add(new ShopEntry(Items.CALCITE, 15L, 1));
        stone.add(new ShopEntry(Items.BLACKSTONE, 10L, 1));
        stone.add(new ShopEntry(Items.POLISHED_BLACKSTONE_BRICKS, 14L, 1));
        stone.add(new ShopEntry(Items.NETHERRACK, 3L, 1));
        stone.add(new ShopEntry(Items.NETHER_BRICKS, 10L, 1));
        stone.add(new ShopEntry(Items.END_STONE, 12L, 1));
        stone.add(new ShopEntry(Items.END_STONE_BRICKS, 16L, 1));
        stone.add(new ShopEntry(Items.QUARTZ_BLOCK, 60L, 1));
        stone.add(new ShopEntry(Items.PRISMARINE_BRICKS, 25L, 1));
        stone.add(new ShopEntry(Items.DARK_PRISMARINE, 30L, 1));
        stone.add(new ShopEntry(Items.SAND, 5L, 1));
        stone.add(new ShopEntry(Items.SANDSTONE, 12L, 1));
        stone.add(new ShopEntry(Items.GRAVEL, 5L, 1));
        stone.add(new ShopEntry(Items.GLASS, 10L, 1));
        stone.add(new ShopEntry(Items.TINTED_GLASS, 35L, 1));
        stone.add(new ShopEntry(Items.WHITE_CONCRETE, 15L, 1));
        stone.add(new ShopEntry(Items.TERRACOTTA, 14L, 1));
        stone.add(new ShopEntry(Items.BRICKS, 16L, 1));
        stone.add(new ShopEntry(Items.GLOWSTONE, 45L, 1));
        stone.add(new ShopEntry(Items.SEA_LANTERN, 65L, 1));
        stone.add(new ShopEntry(Items.OBSIDIAN, 80L, 1));
        stone.add(new ShopEntry(Items.CRYING_OBSIDIAN, 180L, 1));
        CATALOG.put(Category.STONE, stone);

        // 3. Ресурсы, редстоун и фермы
        List<ShopEntry> redstone = new ArrayList<>();
        redstone.add(new ShopEntry(Items.COAL, 20L, 1));
        redstone.add(new ShopEntry(Items.COPPER_INGOT, 25L, 1));
        redstone.add(new ShopEntry(Items.IRON_INGOT, 100L, 1));
        redstone.add(new ShopEntry(Items.GOLD_INGOT, 250L, 1));
        redstone.add(new ShopEntry(Items.LAPIS_LAZULI, 35L, 1));
        redstone.add(new ShopEntry(Items.REDSTONE, 25L, 1));
        redstone.add(new ShopEntry(Items.EMERALD, 120L, 1));
        redstone.add(new ShopEntry(Items.DIAMOND, 500L, 1));
        redstone.add(new ShopEntry(Items.NETHERITE_INGOT, 7_500L, 1));
        redstone.add(new ShopEntry(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 10_000L, 1));
        redstone.add(new ShopEntry(Items.PISTON, 65L, 1));
        redstone.add(new ShopEntry(Items.STICKY_PISTON, 95L, 1));
        redstone.add(new ShopEntry(Items.OBSERVER, 85L, 1));
        redstone.add(new ShopEntry(Items.HOPPER, 260L, 1));
        redstone.add(new ShopEntry(Items.DISPENSER, 75L, 1));
        redstone.add(new ShopEntry(Items.DROPPER, 55L, 1));
        redstone.add(new ShopEntry(Items.REPEATER, 45L, 1));
        redstone.add(new ShopEntry(Items.COMPARATOR, 60L, 1));
        redstone.add(new ShopEntry(Items.SLIME_BLOCK, 220L, 1));
        redstone.add(new ShopEntry(Items.HONEY_BLOCK, 200L, 1));
        redstone.add(new ShopEntry(Items.BLAZE_ROD, 110L, 1));
        redstone.add(new ShopEntry(Items.GHAST_TEAR, 250L, 1));
        redstone.add(new ShopEntry(Items.GUNPOWDER, 35L, 1));
        redstone.add(new ShopEntry(Items.STRING, 12L, 1));
        redstone.add(new ShopEntry(Items.LEATHER, 30L, 1));
        redstone.add(new ShopEntry(Items.SPONGE, 600L, 1));
        redstone.add(new ShopEntry(Items.SHULKER_SHELL, 2_500L, 1));
        redstone.add(new ShopEntry(Items.BEACON, 35_000L, 1));
        CATALOG.put(Category.REDSTONE, redstone);

        // 4. Зелья, еда и расходники для PvP/путешествий
        List<ShopEntry> potions = new ArrayList<>();
        potions.add(new ShopEntry(Items.ENDER_PEARL, 60L, 16));
        potions.add(new ShopEntry(Items.EXPERIENCE_BOTTLE, 90L, 16));
        potions.add(new ShopEntry(Items.FIREWORK_ROCKET, 25L, 16));
        potions.add(new ShopEntry(Items.GOLDEN_CARROT, 30L, 16));
        potions.add(new ShopEntry(Items.COOKED_BEEF, 12L, 16));
        potions.add(new ShopEntry(Items.GOLDEN_APPLE, 1_000L, 1));
        potions.add(new ShopEntry(Items.ENCHANTED_GOLDEN_APPLE, 12_000L, 1));
        potions.add(new ShopEntry(Items.TOTEM_OF_UNDYING, 9_000L, 1));
        potions.add(new ShopEntry(Items.END_CRYSTAL, 1_500L, 1));
        potions.add(new ShopEntry(Items.RESPAWN_ANCHOR, 1_200L, 1));
        potions.add(ShopEntry.potion(Items.POTION, Potions.STRONG_STRENGTH, 750L));
        potions.add(ShopEntry.potion(Items.POTION, Potions.STRONG_SWIFTNESS, 600L));
        potions.add(ShopEntry.potion(Items.POTION, Potions.LONG_FIRE_RESISTANCE, 500L));
        potions.add(ShopEntry.potion(Items.POTION, Potions.LONG_INVISIBILITY, 650L));
potions.add(ShopEntry.potion(Items.POTION, Potions.LONG_NIGHT_VISION, 400L));
potions.add(ShopEntry.potion(Items.POTION, Potions.LONG_WATER_BREATHING, 400L));
potions.add(ShopEntry.potion(Items.SPLASH_POTION, Potions.STRONG_HEALING, 650L));
potions.add(ShopEntry.potion(Items.SPLASH_POTION, Potions.STRONG_REGENERATION, 800L));
potions.add(ShopEntry.potion(Items.SPLASH_POTION, Potions.STRONG_TURTLE_MASTER, 1_200L));
CATALOG.put(Category.POTIONS, potions);
// 5. Все топовые зачарования (Книги)
List enchants = new ArrayList<>();
enchants.add(ShopEntry.enchant(Enchantments.MENDING, 1, 6_500L));
enchants.add(ShopEntry.enchant(Enchantments.UNBREAKING, 3, 3_500L));
enchants.add(ShopEntry.enchant(Enchantments.PROTECTION, 4, 4_500L));
enchants.add(ShopEntry.enchant(Enchantments.FIRE_PROTECTION, 4, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.BLAST_PROTECTION, 4, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.PROJECTILE_PROTECTION, 4, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.FEATHER_FALLING, 4, 3_500L));
enchants.add(ShopEntry.enchant(Enchantments.DEPTH_STRIDER, 3, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.FROST_WALKER, 2, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.SOUL_SPEED, 3, 4_000L));
enchants.add(ShopEntry.enchant(Enchantments.SWIFT_SNEAK, 3, 4_500L));
enchants.add(ShopEntry.enchant(Enchantments.RESPIRATION, 3, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.AQUA_AFFINITY, 1, 2_000L));
enchants.add(ShopEntry.enchant(Enchantments.THORNS, 3, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.SHARPNESS, 5, 4_500L));
enchants.add(ShopEntry.enchant(Enchantments.SMITE, 5, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.BANE_OF_ARTHROPODS, 5, 2_000L));
enchants.add(ShopEntry.enchant(Enchantments.LOOTING, 3, 4_500L));
enchants.add(ShopEntry.enchant(Enchantments.FIRE_ASPECT, 2, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.SWEEPING_EDGE, 3, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.KNOCKBACK, 2, 2_000L));
enchants.add(ShopEntry.enchant(Enchantments.EFFICIENCY, 5, 4_500L));
enchants.add(ShopEntry.enchant(Enchantments.FORTUNE, 3, 5_000L));
enchants.add(ShopEntry.enchant(Enchantments.SILK_TOUCH, 1, 4_500L));
enchants.add(ShopEntry.enchant(Enchantments.POWER, 5, 4_000L));
enchants.add(ShopEntry.enchant(Enchantments.INFINITY, 1, 5_000L));
enchants.add(ShopEntry.enchant(Enchantments.FLAME, 1, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.PUNCH, 2, 2_000L));
enchants.add(ShopEntry.enchant(Enchantments.LOYALTY, 3, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.RIPTIDE, 3, 3_500L));
enchants.add(ShopEntry.enchant(Enchantments.CHANNELING, 1, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.IMPALING, 5, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.MULTISHOT, 1, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.PIERCING, 4, 2_500L));
enchants.add(ShopEntry.enchant(Enchantments.QUICK_CHARGE, 3, 3_000L));
enchants.add(ShopEntry.enchant(Enchantments.DENSITY, 5, 5_000L));
enchants.add(ShopEntry.enchant(Enchantments.BREACH, 4, 5_000L));
enchants.add(ShopEntry.enchant(Enchantments.WIND_BURST, 3, 6_000L));
enchants.add(ShopEntry.enchant(Enchantments.LURE, 3, 2_000L));
enchants.add(ShopEntry.enchant(Enchantments.LUCK_OF_THE_SEA, 3, 2_000L));
CATALOG.put(Category.ENCHANTS, enchants);
// 6. Спавнеры ($10,000 каждый)
List spawners = new ArrayList<>();
spawners.add(ShopEntry.spawner(Registries.ENTITY_TYPE.getId(EntityType.SKELETON).toString(), "Спавнер Скелетов", 10_000L));
spawners.add(ShopEntry.spawner(Registries.ENTITY_TYPE.getId(EntityType.ZOMBIE).toString(), "Спавнер Зомби", 10_000L));
spawners.add(ShopEntry.spawner(Registries.ENTITY_TYPE.getId(EntityType.PIG).toString(), "Спавнер Свиней", 10_000L));
CATALOG.put(Category.SPAWNERS, spawners);
}
private final SimpleInventory shopInventory;
private final DynamicRegistryManager registryManager;
private Category currentCategory = Category.MAIN;
private int currentPage = 0;
private final Map<Integer, ShopEntry> activeSlotMap = new HashMap<>();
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
shopInventory.setStack(11, createCategoryIcon(Items.OAK_LOG, "Дерево и декор", Formatting.GOLD, "Все виды брёвен, досок и декора"));
shopInventory.setStack(13, createCategoryIcon(Items.STONE_BRICKS, "Камни и блоки", Formatting.AQUA, "Камень, сланец, бетон, стекло, обсидиан"));
shopInventory.setStack(15, createCategoryIcon(Items.REDSTONE, "Ресурсы и механизмы", Formatting.RED, "Руды, слитки, поршни, воронки, маяки"));
shopInventory.setStack(29, createCategoryIcon(Items.ENCHANTED_BOOK, "Зачарованные книги", Formatting.LIGHT_PURPLE, "Все максимальные чары (Починка, Защита IV...)"));
shopInventory.setStack(31, createCategoryIcon(Items.POTION, "Зелья, еда и PvP", Formatting.GREEN, "Зелья силы/скорости, яблоки, фейерверки, тотемы"));
shopInventory.setStack(33, createCategoryIcon(Items.SPAWNER, "Спавнеры мобов", Formatting.YELLOW, "Скелет, Зомби, Свинья — по $10,000"));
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
List items = CATALOG.getOrDefault(currentCategory, List.of());
int totalPages = Math.max(1, (int) Math.ceil((double) items.size() / ITEMS_PER_PAGE));
if (currentPage >= totalPages) currentPage = totalPages - 1;
if (currentPage < 0) currentPage = 0;
int startIdx = currentPage * ITEMS_PER_PAGE;
int endIdx = Math.min(startIdx + ITEMS_PER_PAGE, items.size());
int idx = startIdx;
for (int row = 1; row <= 4 && idx < endIdx; row++) {
for (int col = 1; col <= 7 && idx < endIdx; col++) {
int slot = row * 9 + col;
ShopEntry entry = items.get(idx++);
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
private ItemStack createBaseStack(ShopEntry entry, int amount) {
ItemStack stack = new ItemStack(entry.item(), amount);
if (entry.customTitle() != null) {
stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(entry.customTitle()).formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD));
}
if (entry.spawnerEntityId() != null) {
NbtCompound tag = new NbtCompound();
tag.putString("DonutSpawnerEntity", entry.spawnerEntityId());
stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(tag));
}
if (entry.enchantKey() != null && registryManager != null) {
Optional<RegistryEntry.Reference> enchOpt = registryManager
.getOrThrow(RegistryKeys.ENCHANTMENT)
.getOptional(entry.enchantKey());
enchOpt.ifPresent(ench -> stack.addEnchantment(ench, entry.enchantLevel()));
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
if (entry.spawnerEntityId() == null && maxStack > entry.singleAmount()) {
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
case 11 -> { currentCategory = Category.WOOD; currentPage = 0; renderCurrentView(); }
case 13 -> { currentCategory = Category.STONE; currentPage = 0; renderCurrentView(); }
case 15 -> { currentCategory = Category.REDSTONE; currentPage = 0; renderCurrentView(); }
case 29 -> { currentCategory = Category.ENCHANTS; currentPage = 0; renderCurrentView(); }
case 31 -> { currentCategory = Category.POTIONS; currentPage = 0; renderCurrentView(); }
case 33 -> { currentCategory = Category.SPAWNERS; currentPage = 0; renderCurrentView(); }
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
ShopEntry entry = activeSlotMap.get(slotIndex);
ItemStack template = new ItemStack(entry.item());
int maxStack = template.getMaxCount();
int amountToBuy = (entry.spawnerEntityId() == null && button == 1 && maxStack > entry.singleAmount())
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
if (!serverPlayer.getInventory().insertStack(purchased)) {
serverPlayer.dropItem(purchased, false);
}
serverPlayer.getEntityWorld().playSound(null, serverPlayer.getBlockPos(),
SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 1.0f, 1.2f);
Text itemName = entry.customTitle() != null
? Text.literal(entry.customTitle()).formatted(Formatting.LIGHT_PURPLE)
: purchased.getName().copy().formatted(Formatting.AQUA);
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

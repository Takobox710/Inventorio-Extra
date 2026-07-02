package com.fix.inventoriosophisticatedfix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

import java.util.*;

/**
 * Inventory sorting algorithm adapted from Quark (SortingHandler.java).
 * Sorts items by type priority with type-specific comparators,
 * merges partial stacks, and writes back with rollback on failure.
 */
public final class SortingHandler {

    // ========================================================================
    // Comparators
    // ========================================================================

    private static final Comparator<ItemStack> FALLBACK_COMPARATOR = jointComparator(Arrays.asList(
            Comparator.comparingInt((ItemStack s) -> Item.getId(s.getItem())),
            SortingHandler::damageCompare,
            (ItemStack s1, ItemStack s2) -> s2.getCount() - s1.getCount(),
            (ItemStack s1, ItemStack s2) -> s2.hashCode() - s1.hashCode(),
            SortingHandler::fallbackNBTCompare));

    private static final Comparator<ItemStack> FOOD_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::foodHealCompare,
            SortingHandler::foodSaturationCompare));

    private static final Comparator<ItemStack> TOOL_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::toolPowerCompare,
            SortingHandler::enchantmentCompare,
            SortingHandler::damageCompare));

    private static final Comparator<ItemStack> SWORD_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::swordPowerCompare,
            SortingHandler::enchantmentCompare,
            SortingHandler::damageCompare));

    private static final Comparator<ItemStack> ARMOR_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::armorSlotAndToughnessCompare,
            SortingHandler::enchantmentCompare,
            SortingHandler::damageCompare));

    private static final Comparator<ItemStack> BOW_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::enchantmentCompare,
            SortingHandler::damageCompare));

    private static final Comparator<ItemStack> POTION_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::potionComplexityCompare,
            SortingHandler::potionTypeCompare));

    // ========================================================================
    // Public API
    // ========================================================================

    /**
     * Sort the vanilla main inventory (slots 9-35, the 3 non-hotbar rows).
     * Uses InvWrapper for safe IItemHandler-based sorting.
     */
    public static void sortMainInventory(Player player) {
        InvWrapper wrapper = new InvWrapper(player.getInventory());
        sortInventory(wrapper, 9, 36, null);
    }

    /**
     * Sort Deep Pockets rows via screen handler slot access.
     * Each group of 3 rows is sorted independently.
     */
    public static void sortDeepPockets(List<Slot> deepPocketSlots, int availableSlotCount) {
        if (availableSlotCount <= 0) return;

        // Process in groups of 9 (one row = 9 slots)
        // Sort each group of up to 3 rows (27 slots) independently
        int rows = availableSlotCount / 9;
        for (int groupStart = 0; groupStart < rows; groupStart += 3) {
            int groupEnd = Math.min(groupStart + 3, rows);
            int slotStart = groupStart * 9;
            int slotEnd = groupEnd * 9;

            List<ItemStack> stacks = new ArrayList<>();
            List<ItemStack> restore = new ArrayList<>();

            for (int i = slotStart; i < slotEnd; i++) {
                Slot slot = deepPocketSlots.get(i);
                ItemStack stackAt = slot.getItem().copy();
                restore.add(stackAt);
                if (!stackAt.isEmpty()) {
                    stacks.add(stackAt);
                }
            }

            mergeStacks(stacks);
            sortStackList(stacks);

            // Write back directly
            boolean success = true;
            for (int i = slotStart; i < slotEnd; i++) {
                int j = i - slotStart;
                Slot slot = deepPocketSlots.get(i);
                ItemStack target = j >= stacks.size() ? ItemStack.EMPTY : stacks.get(j);
                slot.set(target);
                slot.setChanged();
            }
        }
    }

    // ========================================================================
    // Core Sorting (adapted from Quark)
    // ========================================================================

    private static void sortInventory(IItemHandler handler, int iStart, int iEnd, int[] lockedSlots) {
        List<ItemStack> stacks = new ArrayList<>();
        List<ItemStack> restore = new ArrayList<>();

        for (int i = iStart; i < iEnd; i++) {
            ItemStack stackAt = handler.getStackInSlot(i);
            restore.add(stackAt.copy());
            if (!isLocked(i, lockedSlots) && !stackAt.isEmpty())
                stacks.add(stackAt.copy());
        }

        mergeStacks(stacks);
        sortStackList(stacks);

        if (setInventory(handler, stacks, iStart, iEnd, lockedSlots) == InteractionResult.FAIL)
            setInventory(handler, restore, iStart, iEnd, lockedSlots);
    }

    private static InteractionResult setInventory(IItemHandler inventory, List<ItemStack> stacks, int iStart, int iEnd, int[] lockedSlots) {
        int skipped = 0;
        for (int i = iStart; i < iEnd; i++) {
            if (isLocked(i, lockedSlots)) {
                skipped++;
                continue;
            }
            int j = i - iStart - skipped;
            ItemStack stack = j >= stacks.size() ? ItemStack.EMPTY : stacks.get(j);
            ItemStack stackInSlot = inventory.getStackInSlot(i);
            if (!stackInSlot.isEmpty()) {
                ItemStack extractTest = inventory.extractItem(i, inventory.getSlotLimit(i), true);
                if (extractTest.isEmpty() || extractTest.getCount() != stackInSlot.getCount())
                    return InteractionResult.PASS;
            }
            if (!stack.isEmpty() && !inventory.isItemValid(i, stack))
                return InteractionResult.PASS;
        }

        for (int i = iStart; i < iEnd; i++) {
            if (isLocked(i, lockedSlots))
                continue;
            inventory.extractItem(i, inventory.getSlotLimit(i), false);
        }

        skipped = 0;
        for (int i = iStart; i < iEnd; i++) {
            if (isLocked(i, lockedSlots)) {
                skipped++;
                continue;
            }
            int j = i - iStart - skipped;
            ItemStack stack = j >= stacks.size() ? ItemStack.EMPTY : stacks.get(j);
            if (!stack.isEmpty())
                if (!inventory.insertItem(i, stack, false).isEmpty())
                    return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean isLocked(int slot, int[] locked) {
        if (locked == null) return false;
        for (int i : locked)
            if (slot == i) return true;
        return false;
    }

    // ========================================================================
    // Stack Merging
    // ========================================================================

    public static void mergeStacks(List<ItemStack> list) {
        for (int i = 0; i < list.size(); i++) {
            ItemStack set = mergeStackWithOthers(list, i);
            list.set(i, set);
        }
        list.removeIf((ItemStack stack) -> stack.isEmpty() || stack.getCount() == 0);
    }

    private static ItemStack mergeStackWithOthers(List<ItemStack> list, int index) {
        ItemStack stack = list.get(index);
        if (stack.isEmpty()) return stack;

        for (int i = 0; i < list.size(); i++) {
            if (i == index) continue;
            ItemStack stackAt = list.get(i);
            if (stackAt.isEmpty()) continue;

            if (stackAt.getCount() < stackAt.getMaxStackSize()
                    && ItemStack.isSameItem(stack, stackAt)
                    && ItemStack.isSameItemSameTags(stack, stackAt)) {
                int setSize = stackAt.getCount() + stack.getCount();
                int carryover = Math.max(0, setSize - stackAt.getMaxStackSize());
                stackAt.setCount(carryover);
                stack.setCount(setSize - carryover);
                if (stack.getCount() == stack.getMaxStackSize())
                    return stack;
            }
        }
        return stack;
    }

    // ========================================================================
    // Stack Comparison
    // ========================================================================

    public static void sortStackList(List<ItemStack> list) {
        list.sort(SortingHandler::stackCompare);
    }

    private static int stackCompare(ItemStack stack1, ItemStack stack2) {
        if (stack1 == stack2) return 0;
        if (stack1.isEmpty()) return -1;
        if (stack2.isEmpty()) return 1;

        ItemType type1 = getType(stack1);
        ItemType type2 = getType(stack2);

        if (type1 == type2)
            return type1.comparator.compare(stack1, stack2);

        return type1.ordinal() - type2.ordinal();
    }

    private static ItemType getType(ItemStack stack) {
        for (ItemType type : ItemType.values())
            if (type.fitsInType(stack))
                return type;
        return ItemType.ANY;
    }

    // ========================================================================
    // Item Type Classification (19 types from Quark)
    // ========================================================================

    private enum ItemType {
        FOOD(ItemStack::isEdible, FOOD_COMPARATOR),
        TORCH(list(Blocks.TORCH)),
        TOOL_PICKAXE(classPredicate(PickaxeItem.class), TOOL_COMPARATOR),
        TOOL_SHOVEL(classPredicate(ShovelItem.class), TOOL_COMPARATOR),
        TOOL_AXE(classPredicate(AxeItem.class), TOOL_COMPARATOR),
        TOOL_SWORD(classPredicate(SwordItem.class), SWORD_COMPARATOR),
        TOOL_GENERIC(classPredicate(DiggerItem.class), TOOL_COMPARATOR),
        ARMOR(classPredicate(ArmorItem.class), ARMOR_COMPARATOR),
        BOW(classPredicate(BowItem.class), BOW_COMPARATOR),
        CROSSBOW(classPredicate(CrossbowItem.class), BOW_COMPARATOR),
        TRIDENT(classPredicate(TridentItem.class), BOW_COMPARATOR),
        ARROWS(classPredicate(ArrowItem.class)),
        POTION(classPredicate(PotionItem.class), POTION_COMPARATOR),
        TIPPED_ARROW(classPredicate(TippedArrowItem.class), POTION_COMPARATOR),
        MINECART(classPredicate(MinecartItem.class)),
        RAIL(list(Blocks.RAIL, Blocks.POWERED_RAIL, Blocks.DETECTOR_RAIL, Blocks.ACTIVATOR_RAIL)),
        DYE(classPredicate(DyeItem.class)),
        ANY(inverseClassPredicate(BlockItem.class)),
        BLOCK(classPredicate(BlockItem.class));

        private final java.util.function.Predicate<ItemStack> predicate;
        private final Comparator<ItemStack> comparator;

        ItemType(List<Item> list) {
            this(itemPredicate(list), jointComparator(listOrderComparator(list), new ArrayList<>()));
        }

        ItemType(java.util.function.Predicate<ItemStack> predicate) {
            this(predicate, FALLBACK_COMPARATOR);
        }

        ItemType(java.util.function.Predicate<ItemStack> predicate, Comparator<ItemStack> comparator) {
            this.predicate = predicate;
            this.comparator = comparator;
        }

        public boolean fitsInType(ItemStack stack) {
            return predicate.test(stack);
        }
    }

    // ========================================================================
    // Predicate/Comparator Helpers
    // ========================================================================

    private static java.util.function.Predicate<ItemStack> classPredicate(Class<? extends Item> clazz) {
        return (ItemStack s) -> !s.isEmpty() && clazz.isInstance(s.getItem());
    }

    private static java.util.function.Predicate<ItemStack> inverseClassPredicate(Class<? extends Item> clazz) {
        return classPredicate(clazz).negate();
    }

    private static java.util.function.Predicate<ItemStack> itemPredicate(List<Item> list) {
        return (ItemStack s) -> !s.isEmpty() && list.contains(s.getItem());
    }

    private static Comparator<ItemStack> jointComparator(List<Comparator<ItemStack>> comparators) {
        return jointComparatorFallback((ItemStack s1, ItemStack s2) -> {
            for (Comparator<ItemStack> comparator : comparators) {
                if (comparator == null) continue;
                int compare = comparator.compare(s1, s2);
                if (compare != 0) return compare;
            }
            return 0;
        }, FALLBACK_COMPARATOR);
    }

    private static Comparator<ItemStack> jointComparator(Comparator<ItemStack> finalComparator, List<Comparator<ItemStack>> otherComparators) {
        if (otherComparators == null)
            return jointComparator(List.of(finalComparator));
        List<Comparator<ItemStack>> newList = new ArrayList<>(otherComparators);
        newList.add(finalComparator);
        return jointComparator(newList);
    }

    private static Comparator<ItemStack> jointComparatorFallback(Comparator<ItemStack> comparator, Comparator<ItemStack> fallback) {
        return (ItemStack s1, ItemStack s2) -> {
            int compare = comparator.compare(s1, s2);
            return compare != 0 ? compare : (fallback == null ? 0 : fallback.compare(s1, s2));
        };
    }

    private static Comparator<ItemStack> listOrderComparator(List<Item> list) {
        return (ItemStack stack1, ItemStack stack2) -> {
            Item i1 = stack1.getItem();
            Item i2 = stack2.getItem();
            if (list.contains(i1)) {
                if (list.contains(i2))
                    return list.indexOf(i1) - list.indexOf(i2);
                return 1;
            }
            if (list.contains(i2))
                return -1;
            return 0;
        };
    }

    private static List<Item> list(Object... items) {
        List<Item> itemList = new ArrayList<>();
        for (Object o : items)
            if (o != null) {
                if (o instanceof Item item)
                    itemList.add(item);
                else if (o instanceof Block block)
                    itemList.add(block.asItem());
                else if (o instanceof ItemStack stack)
                    itemList.add(stack.getItem());
                else if (o instanceof String s) {
                    Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(s));
                    if (item != Items.AIR)
                        itemList.add(item);
                }
            }
        return itemList;
    }

    // ========================================================================
    // Individual Comparators
    // ========================================================================

    private static int nutrition(FoodProperties properties) {
        return properties == null ? 0 : properties.getNutrition();
    }

    private static int foodHealCompare(ItemStack s1, ItemStack s2) {
        return nutrition(s2.getItem().getFoodProperties()) - nutrition(s1.getItem().getFoodProperties());
    }

    private static float saturation(FoodProperties properties) {
        if (properties == null) return 0;
        return Math.min(20, properties.getNutrition() * properties.getSaturationModifier() * 2);
    }

    private static int foodSaturationCompare(ItemStack s1, ItemStack s2) {
        return (int) (saturation(s2.getItem().getFoodProperties()) - saturation(s1.getItem().getFoodProperties()));
    }

    private static int enchantmentCompare(ItemStack s1, ItemStack s2) {
        return enchantmentPower(s2) - enchantmentPower(s1);
    }

    private static int enchantmentPower(ItemStack stack) {
        if (!stack.isEnchanted()) return 0;
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
        int total = 0;
        for (Integer i : enchantments.values())
            total += i;
        return total;
    }

    private static int toolPowerCompare(ItemStack s1, ItemStack s2) {
        Tier mat1 = ((DiggerItem) s1.getItem()).getTier();
        Tier mat2 = ((DiggerItem) s2.getItem()).getTier();
        return (int) (mat2.getSpeed() * 100 - mat1.getSpeed() * 100);
    }

    private static int swordPowerCompare(ItemStack s1, ItemStack s2) {
        Tier mat1 = ((SwordItem) s1.getItem()).getTier();
        Tier mat2 = ((SwordItem) s2.getItem()).getTier();
        return (int) (mat2.getAttackDamageBonus() * 100 - mat1.getAttackDamageBonus() * 100);
    }

    private static int armorSlotAndToughnessCompare(ItemStack s1, ItemStack s2) {
        ArmorItem a1 = (ArmorItem) s1.getItem();
        ArmorItem a2 = (ArmorItem) s2.getItem();
        EquipmentSlot slot1 = a1.getEquipmentSlot();
        EquipmentSlot slot2 = a2.getEquipmentSlot();
        if (slot1 == slot2)
            return a2.getMaterial().getDefenseForType(a2.getType()) - a1.getMaterial().getDefenseForType(a1.getType());
        return slot2.getIndex() - slot1.getIndex();
    }

    public static int damageCompare(ItemStack s1, ItemStack s2) {
        return s1.getDamageValue() - s2.getDamageValue();
    }

    public static int fallbackNBTCompare(ItemStack s1, ItemStack s2) {
        boolean hasTag1 = s1.hasTag();
        boolean hasTag2 = s2.hasTag();
        if (hasTag2 && !hasTag1) return -1;
        if (hasTag1 && !hasTag2) return 1;
        if (!hasTag1) return 0;
        return s2.getTag().toString().hashCode() - s1.getTag().toString().hashCode();
    }

    public static int potionComplexityCompare(ItemStack s1, ItemStack s2) {
        List<MobEffectInstance> effects1 = PotionUtils.getCustomEffects(s1);
        List<MobEffectInstance> effects2 = PotionUtils.getCustomEffects(s2);
        int total1 = 0, total2 = 0;
        for (MobEffectInstance inst : effects1)
            total1 += inst.getAmplifier() * inst.getDuration();
        for (MobEffectInstance inst : effects2)
            total2 += inst.getAmplifier() * inst.getDuration();
        return total2 - total1;
    }

    public static int potionTypeCompare(ItemStack s1, ItemStack s2) {
        Potion p1 = PotionUtils.getPotion(s1);
        Potion p2 = PotionUtils.getPotion(s2);
        return BuiltInRegistries.POTION.getId(p2) - BuiltInRegistries.POTION.getId(p1);
    }
}

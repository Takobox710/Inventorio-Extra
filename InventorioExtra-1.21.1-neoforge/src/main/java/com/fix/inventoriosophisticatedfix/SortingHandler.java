package com.fix.inventoriosophisticatedfix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.*;

/**
 * Inventory sorting algorithm adapted from Quark (SortingHandler.java).
 * Simplified for 1.21.1 compatibility.
 */
public final class SortingHandler {

    private static final Comparator<ItemStack> FALLBACK_COMPARATOR = jointComparator(Arrays.asList(
            Comparator.comparingInt((ItemStack s) -> Item.getId(s.getItem())),
            SortingHandler::damageCompare,
            (s1, s2) -> s2.getCount() - s1.getCount(),
            (s1, s2) -> s2.hashCode() - s1.hashCode(),
            SortingHandler::componentCompare));

    private static final Comparator<ItemStack> TOOL_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::toolPowerCompare, SortingHandler::enchantmentCompare, SortingHandler::damageCompare));
    private static final Comparator<ItemStack> SWORD_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::swordPowerCompare, SortingHandler::enchantmentCompare, SortingHandler::damageCompare));
    private static final Comparator<ItemStack> ARMOR_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::armorSlotCompare, SortingHandler::enchantmentCompare, SortingHandler::damageCompare));
    private static final Comparator<ItemStack> BOW_COMPARATOR = jointComparator(Arrays.asList(
            SortingHandler::enchantmentCompare, SortingHandler::damageCompare));

    public static void sortMainInventory(Player player) {
        Inventory inv = player.getInventory();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 9; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) stacks.add(s.copy());
        }
        mergeStacks(stacks);
        sortStackList(stacks);
        for (int i = 9; i < 36; i++) {
            int j = i - 9;
            inv.setItem(i, j >= stacks.size() ? ItemStack.EMPTY : stacks.get(j));
        }
    }

    public static void sortDeepPockets(List<Slot> slots, int count) {
        if (count <= 0) return;
        int rows = count / 9;
        for (int g = 0; g < rows; g += 3) {
            int end = Math.min(g + 3, rows);
            List<ItemStack> stacks = new ArrayList<>();
            for (int i = g * 9; i < end * 9; i++) {
                ItemStack s = slots.get(i).getItem();
                if (!s.isEmpty()) stacks.add(s.copy());
            }
            mergeStacks(stacks);
            sortStackList(stacks);
            for (int i = g * 9; i < end * 9; i++) {
                int j = i - g * 9;
                slots.get(i).set(j >= stacks.size() ? ItemStack.EMPTY : stacks.get(j));
                slots.get(i).setChanged();
            }
        }
    }

    public static void mergeStacks(List<ItemStack> list) {
        for (int i = 0; i < list.size(); i++) list.set(i, mergeWith(list, i));
        list.removeIf(s -> s.isEmpty() || s.getCount() == 0);
    }

    private static ItemStack mergeWith(List<ItemStack> list, int idx) {
        ItemStack s = list.get(idx);
        if (s.isEmpty()) return s;
        for (int i = 0; i < list.size(); i++) {
            if (i == idx) continue;
            ItemStack o = list.get(i);
            if (o.isEmpty()) continue;
            if (o.getCount() < o.getMaxStackSize() && ItemStack.isSameItemSameComponents(s, o)) {
                int total = o.getCount() + s.getCount();
                int carry = Math.max(0, total - o.getMaxStackSize());
                o.setCount(carry);
                s.setCount(total - carry);
                if (s.getCount() == s.getMaxStackSize()) return s;
            }
        }
        return s;
    }

    public static void sortStackList(List<ItemStack> list) {
        list.sort(SortingHandler::stackCompare);
    }

    private static int stackCompare(ItemStack a, ItemStack b) {
        if (a == b) return 0;
        if (a.isEmpty()) return -1;
        if (b.isEmpty()) return 1;
        ItemType ta = getType(a), tb = getType(b);
        if (ta == tb) return ta.comparator.compare(a, b);
        return ta.ordinal() - tb.ordinal();
    }

    private static ItemType getType(ItemStack s) {
        for (ItemType t : ItemType.values()) if (t.fits(s)) return t;
        return ItemType.ANY;
    }

    private enum ItemType {
        FOOD(s -> false),
        TORCH(list(Blocks.TORCH)),
        TOOL_PICKAXE(cls(PickaxeItem.class), TOOL_COMPARATOR),
        TOOL_SHOVEL(cls(ShovelItem.class), TOOL_COMPARATOR),
        TOOL_AXE(cls(AxeItem.class), TOOL_COMPARATOR),
        TOOL_SWORD(cls(SwordItem.class), SWORD_COMPARATOR),
        TOOL_GENERIC(cls(DiggerItem.class), TOOL_COMPARATOR),
        ARMOR(cls(ArmorItem.class), ARMOR_COMPARATOR),
        BOW(cls(BowItem.class), BOW_COMPARATOR),
        CROSSBOW(cls(CrossbowItem.class), BOW_COMPARATOR),
        TRIDENT(cls(TridentItem.class), BOW_COMPARATOR),
        ARROWS(cls(ArrowItem.class)),
        POTION(cls(PotionItem.class)),
        TIPPED_ARROW(cls(TippedArrowItem.class)),
        MINECART(cls(MinecartItem.class)),
        RAIL(list(Blocks.RAIL, Blocks.POWERED_RAIL, Blocks.DETECTOR_RAIL, Blocks.ACTIVATOR_RAIL)),
        DYE(cls(DyeItem.class)),
        ANY(cls(BlockItem.class).negate()),
        BLOCK(cls(BlockItem.class));

        final java.util.function.Predicate<ItemStack> pred;
        final Comparator<ItemStack> comparator;

        ItemType(java.util.function.Predicate<ItemStack> p) { this(p, FALLBACK_COMPARATOR); }
        ItemType(java.util.function.Predicate<ItemStack> p, Comparator<ItemStack> c) { pred = p; comparator = c; }
        ItemType(List<Item> l) { this(s -> !s.isEmpty() && l.contains(s.getItem()), FALLBACK_COMPARATOR); }
        boolean fits(ItemStack s) { return pred.test(s); }
    }

    private static java.util.function.Predicate<ItemStack> cls(Class<? extends Item> c) {
        return s -> !s.isEmpty() && c.isInstance(s.getItem());
    }

    private static List<Item> list(Object... items) { List<Item> r = new ArrayList<>(); for (Object o : items) { if (o instanceof Item i) r.add(i); else if (o instanceof Block b) r.add(b.asItem()); } return r; }

    private static Comparator<ItemStack> jointComparator(List<Comparator<ItemStack>> list) {
        return (a, b) -> {
            for (Comparator<ItemStack> c : list) { if (c != null) { int r = c.compare(a, b); if (r != 0) return r; } }
            return FALLBACK_COMPARATOR.compare(a, b);
        };
    }

    private static int enchantPower(ItemStack s) {
        try {
            java.lang.reflect.Method m = net.minecraft.world.item.enchantment.EnchantmentHelper.class.getMethod("getEnchantmentsForCrafting", ItemStack.class);
            java.util.Map<?, ?> map = (java.util.Map<?, ?>) m.invoke(null, s);
            int t = 0; for (Object v : map.values()) t += (Integer) v; return t;
        } catch (Exception e) { return 0; }
    }
    private static int enchantmentCompare(ItemStack a, ItemStack b) { return enchantPower(b) - enchantPower(a); }
    private static int toolPowerCompare(ItemStack a, ItemStack b) {
        return (int)(((DiggerItem)b.getItem()).getTier().getSpeed() * 100 - ((DiggerItem)a.getItem()).getTier().getSpeed() * 100);
    }
    private static int swordPowerCompare(ItemStack a, ItemStack b) {
        return (int)(((SwordItem)b.getItem()).getTier().getAttackDamageBonus() * 100 - ((SwordItem)a.getItem()).getTier().getAttackDamageBonus() * 100);
    }
    private static int armorSlotCompare(ItemStack a, ItemStack b) {
        return ((ArmorItem)b.getItem()).getEquipmentSlot().getIndex() - ((ArmorItem)a.getItem()).getEquipmentSlot().getIndex();
    }
    public static int damageCompare(ItemStack a, ItemStack b) { return a.getDamageValue() - b.getDamageValue(); }
    public static int componentCompare(ItemStack a, ItemStack b) { return b.getComponents().hashCode() - a.getComponents().hashCode(); }
}

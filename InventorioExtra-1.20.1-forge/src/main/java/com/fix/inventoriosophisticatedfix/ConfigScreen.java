package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ConfigScreen extends Screen {

    private final Screen parent;
    private WhitelistList list;
    private final List<String> entries = new ArrayList<>();
    private String statusMessage = "";
    private int statusColor = 0xFFFFFF;
    private int statusTimer = 0;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("inventorio_sophisticated_fix.config.title"));
        this.parent = parent;
        entries.addAll(ModConfig.SERVER.toolReplacementWhitelist.get().stream()
                .map(String::valueOf).toList());
    }

    @Override
    protected void init() {
        // Two buttons: inventory-only picker and global search picker
        int btnY = 30;
        addRenderableWidget(Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.pick_from_inventory"), btn -> {
            try {
                minecraft.setScreen(new InventoryPickerScreen(this));
            } catch (Exception e) {
                e.printStackTrace();
                showStatus("§c打开物品栏失败", 0xFF5555);
            }
        }).bounds(width / 2 - 155, btnY, 150, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.global_search"), btn -> {
            try {
                minecraft.setScreen(new ItemPickerScreen(this));
            } catch (Exception e) {
                e.printStackTrace();
                showStatus("§c打开搜索失败", 0xFF5555);
            }
        }).bounds(width / 2 + 5, btnY, 150, 20).build());

        // Whitelist entries list
        list = new WhitelistList();
        addRenderableWidget(list);

        // Done button
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> {
            saveAndClose();
        }).bounds(width / 2 - 100, height - 30, 200, 20).build());
    }

    private void addEntry(String id) {
        if (!entries.contains(id)) {
            entries.add(id);
            rebuildList();
            showStatus("§a+ " + id, 0x55FF55);
        } else {
            showStatus("§e已在白名单中", 0xFFFF55);
        }
    }

    boolean isInWhitelist(String itemId) {
        return entries.contains(itemId);
    }

    /* Called by ItemPickerScreen / InventoryPickerScreen when an item is selected */
    void addItemFromPicker(String itemId) {
        addEntry(itemId);
    }

    private void showStatus(String msg, int color) {
        this.statusMessage = msg;
        this.statusColor = color;
        this.statusTimer = 200; // ~10 seconds (long enough to survive picker screen visit)
    }

    private void rebuildList() {
        if (list != null) removeWidget(list);
        list = new WhitelistList();
        addRenderableWidget(list);
    }

    private void saveAndClose() {
        ModConfig.SERVER.toolReplacementWhitelist.set(new ArrayList<>(entries));
        ModConfig.SERVER_SPEC.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        gui.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);

        // Status message
        if (statusTimer > 0) {
            gui.drawCenteredString(font, statusMessage, width / 2, height - 50, statusColor);
            statusTimer--;
        }

        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        saveAndClose();
    }

    // ==================== Whitelist Entry List ====================

    private class WhitelistList extends ObjectSelectionList<WhitelistList.Entry> {
        WhitelistList() {
            super(ConfigScreen.this.minecraft, ConfigScreen.this.width,
                    ConfigScreen.this.height, 58, ConfigScreen.this.height - 42, 26);
            for (int i = 0; i < entries.size(); i++) {
                addEntry(new Entry(i, entries.get(i)));
            }
        }

        @Override
        public int getRowWidth() { return 340; }

        @Override
        protected int getScrollbarPosition() {
            return getRowRight() + 6;
        }

        @Override
        protected void renderBackground(GuiGraphics gui) {
            ConfigScreen.this.renderBackground(gui);
        }

        private class Entry extends ObjectSelectionList.Entry<Entry> {
            private final int index;
            private final String value;

            Entry(int index, String value) {
                this.index = index;
                this.value = value;
            }

            @Override
            public void render(GuiGraphics gui, int entryIdx, int top, int left,
                               int entryWidth, int entryHeight, int mouseX, int mouseY,
                               boolean isMouseOver, float partialTick) {
                // Show item icon if it's a valid item ID
                String displayName = value;
                ItemStack stack = ItemStack.EMPTY;
                if (value.contains(":") && !value.startsWith("#")) {
                    try {
                        String[] parts = value.split(":", 2);
                        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(parts[0], parts[1]));
                        if (item != null) {
                            stack = new ItemStack(item);
                            displayName = NameUtil.getDisplayName(value) + " §7(" + value + ")";
                        }
                    } catch (Exception ignored) {}
                }

                // Render item icon + name
                if (!stack.isEmpty()) {
                    gui.renderItem(stack, left + 4, top + 3);
                    gui.drawString(font, displayName, left + 26, top + 7, 0xFFFFFF);
                } else {
                    gui.drawString(font, value, left + 5, top + 7, 0xFFFFFF);
                }

                // Remove button - positioned away from scrollbar
                int btnW = 46;
                int btnX = left + entryWidth - btnW - 4;
                int btnY = top + 3;
                int btnH = entryHeight - 6;
                if (isMouseOver && mouseX >= btnX && mouseX < btnX + btnW
                        && mouseY >= btnY && mouseY < btnY + btnH) {
                    gui.fill(btnX, btnY, btnX + btnW, btnY + btnH, 0x80FF0000);
                }
                gui.drawCenteredString(font,
                        Component.translatable("inventorio_sophisticated_fix.config.remove").getString(),
                        btnX + btnW / 2, top + 7, 0xFFFFFF);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (button == 0) {
                    int btnW = 46;
                    int btnX = getRowLeft() + getRowWidth() - btnW - 4;
                    if (mouseX >= btnX && mouseX < btnX + btnW) {
                        entries.remove(index);
                        rebuildList();
                        return true;
                    }
                }
                return false;
            }

            @Override
            public Component getNarration() { return Component.literal(value); }
        }
    }

    // ==================== Inventory Picker Screen (no search) ====================

    public static class InventoryPickerScreen extends Screen {
        private final ConfigScreen parent;
        private List<ItemEntry> items = new ArrayList<>();
        private int scrollOffset = 0;
        private static final int COLS = 9;
        private static final int CELL_W = 38;
        private static final int CELL_H = 30;
        private static final int GRID_TOP = 35;

        public InventoryPickerScreen(ConfigScreen parent) {
            super(Component.translatable("inventorio_sophisticated_fix.config.pick_from_inventory"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            loadInventoryItems();
        }

        private void loadInventoryItems() {
            items.clear();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            java.util.Set<String> added = new java.util.HashSet<>();
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (!stack.isEmpty()) {
                    String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                    if (!added.contains(id)) {
                        added.add(id);
                        items.add(new ItemEntry(stack.copy(), id, NameUtil.getDisplayName(id)));
                    }
                }
            }
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            renderBackground(gui);
            gui.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);

            int gridWidth = COLS * CELL_W;
            int startX = (width - gridWidth) / 2;
            int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
            int maxVisible = maxVisibleRows * COLS;

            for (int i = 0; i < maxVisible && i + scrollOffset < items.size(); i++) {
                ItemEntry entry = items.get(i + scrollOffset);
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * CELL_W;
                int y = GRID_TOP + row * CELL_H;

                // Highlight on hover
                boolean hovered = mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H;
                if (hovered) {
                    gui.fill(x, y, x + CELL_W, y + CELL_H, 0x40FFFFFF);
                }

                // Green badge for items already in whitelist
                if (parent.isInWhitelist(entry.id)) {
                    gui.fill(x, y, x + CELL_W, y + 2, 0xFF55FF55);
                }

                // Item icon
                gui.renderItem(entry.stack, x + (CELL_W - 16) / 2, y + 2);

                // Short name below icon — max 4 chars to prevent overlap
                String shortName = entry.displayName;
                if (shortName.length() > 4) shortName = shortName.substring(0, 4);
                gui.drawCenteredString(font, shortName, x + CELL_W / 2, y + 20, 0xCCCCCC);
            }

            // Tooltip on hover
            for (int i = 0; i < maxVisible && i + scrollOffset < items.size(); i++) {
                ItemEntry entry = items.get(i + scrollOffset);
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * CELL_W;
                int y = GRID_TOP + row * CELL_H;

                if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H) {
                    gui.renderTooltip(font, entry.stack, mouseX, mouseY);
                    boolean inList = parent.isInWhitelist(entry.id);
                    String hint = inList
                            ? "§e" + entry.displayName + " §7- §a已在白名单中"
                            : "§a" + entry.displayName + " §7- §f点击添加到白名单";
                    gui.drawCenteredString(font, hint, width / 2, height - 18, 0xFFFFFF);
                    break;
                }
            }

            // Bottom help
            gui.drawString(font, "§7点击物品添加到白名单 | ESC返回",
                    10, height - 12, 0xAAAAAA);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseY >= GRID_TOP && mouseY < height - 20) {
                int gridWidth = COLS * CELL_W;
                int startX = (width - gridWidth) / 2;
                int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
                int maxVisible = maxVisibleRows * COLS;

                for (int i = 0; i < maxVisible && i + scrollOffset < items.size(); i++) {
                    ItemEntry entry = items.get(i + scrollOffset);
                    int col = i % COLS;
                    int row = i / COLS;
                    int x = startX + col * CELL_W;
                    int y = GRID_TOP + row * CELL_H;

                    if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H) {
                        parent.addItemFromPicker(entry.id);
                        // Show feedback toast
                        parent.showStatus("§a✔ " + entry.displayName + " §a已添加", 0x55FF55);
                        return true;
                    }
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
            int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
            int maxVisible = maxVisibleRows * COLS;
            int maxScroll = Math.max(0, items.size() - maxVisible);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int)(delta * COLS)));
            return true;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }

    // ==================== Global Search Item Picker Screen ====================

    public static class ItemPickerScreen extends Screen {
        private final ConfigScreen parent;
        private EditBox searchBox;
        private List<ItemEntry> inventoryItems = new ArrayList<>();
        private List<ItemEntry> registryItems = new ArrayList<>();
        private List<ItemEntry> filteredItems = new ArrayList<>();
        private int scrollOffset = 0;
        private static final int COLS = 9;
        private static final int CELL_W = 38;
        private static final int CELL_H = 30;
        private static final int GRID_TOP = 55;

        public ItemPickerScreen(ConfigScreen parent) {
            super(Component.translatable("inventorio_sophisticated_fix.config.select_item"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            searchBox = new EditBox(font, 10, 30, width - 20, 20,
                    Component.translatable("inventorio_sophisticated_fix.config.search_hint"));
            searchBox.setHint(Component.translatable("inventorio_sophisticated_fix.config.search_hint"));
            searchBox.setResponder(this::applyFilter);
            addRenderableWidget(searchBox);
            setInitialFocus(searchBox);

            try {
                loadItems();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void loadItems() {
            inventoryItems.clear();
            registryItems.clear();

            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                java.util.Set<String> added = new java.util.HashSet<>();
                for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = mc.player.getInventory().getItem(i);
                    if (!stack.isEmpty()) {
                        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        if (!added.contains(id)) {
                            added.add(id);
                            inventoryItems.add(new ItemEntry(stack.copy(), id, NameUtil.getDisplayName(id), true));                        }
                    }
                }
            }

            java.util.Set<String> invIds = inventoryItems.stream()
                    .map(e -> e.id).collect(Collectors.toSet());
            for (Item item : BuiltInRegistries.ITEM) {
                ResourceLocation rl = BuiltInRegistries.ITEM.getKey(item);
                if (rl == null) continue;
                String id = rl.toString();
                if (!invIds.contains(id)) {
                    registryItems.add(new ItemEntry(new ItemStack(item), id, NameUtil.getDisplayName(id)));
                }
            }

            applyFilter("");
        }

        private void applyFilter(String query) {
            String q = query.trim().toLowerCase();
            filteredItems.clear();

            if (q.isEmpty()) {
                // Default view: show only registry (non-inventory) items
                filteredItems.addAll(registryItems);
            } else {
                // Searching: show matching inventory items first, then registry items
                for (ItemEntry e : inventoryItems) {
                    if (e.matches(q)) filteredItems.add(e);
                }
                for (ItemEntry e : registryItems) {
                    if (e.matches(q)) filteredItems.add(e);
                }
            }
            scrollOffset = 0;
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            renderBackground(gui);
            gui.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);

            String searchQuery = searchBox != null ? searchBox.getValue().trim() : "";
            boolean isSearching = !searchQuery.isEmpty();

            int gridWidth = COLS * CELL_W;
            int startX = (width - gridWidth) / 2;
            int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
            int maxVisible = maxVisibleRows * COLS;

            super.render(gui, mouseX, mouseY, partialTick);

            // Render grid
            boolean dividerDrawn = false;

            for (int i = 0; i < maxVisible && i + scrollOffset < filteredItems.size(); i++) {
                int idx = i + scrollOffset;
                ItemEntry entry = filteredItems.get(idx);
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * CELL_W;
                int y = GRID_TOP + row * CELL_H;

                // Divider between inventory matches and registry matches (only when searching)
                if (isSearching && !dividerDrawn && idx > 0
                        && !entry.fromInventory && filteredItems.get(idx - 1).fromInventory) {
                    int divY = y - 2;
                    gui.fill(startX, divY, startX + gridWidth, divY + 1, 0xFF555555);
                    gui.drawString(font, "§e" + Component.translatable("inventorio_sophisticated_fix.config.all_items").getString(),
                            startX, divY + 3, 0xFFFF55);
                    y += 12;
                    dividerDrawn = true;
                }

                // Highlight on hover
                boolean hovered = mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H;
                if (hovered) {
                    gui.fill(x, y, x + CELL_W, y + CELL_H, 0x40FFFFFF);
                }

                // Green badge for items already in whitelist
                if (parent.isInWhitelist(entry.id)) {
                    gui.fill(x, y, x + CELL_W, y + 2, 0xFF55FF55);
                }

                // Inventory badge (green top line) — only when searching
                if (isSearching && entry.fromInventory && !parent.isInWhitelist(entry.id)) {
                    gui.fill(x, y, x + CELL_W, y + 1, 0xFF55FF55);
                }

                // Item icon
                gui.renderItem(entry.stack, x + (CELL_W - 16) / 2, y + 2);

                // Short name below icon — max 4 chars to prevent overlap
                String shortName = entry.displayName;
                if (shortName.length() > 4) shortName = shortName.substring(0, 4);
                gui.drawCenteredString(font, shortName, x + CELL_W / 2, y + 20, 0xCCCCCC);
            }

            // Tooltip on hover
            for (int i = 0; i < maxVisible && i + scrollOffset < filteredItems.size(); i++) {
                ItemEntry entry = filteredItems.get(i + scrollOffset);
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * CELL_W;
                int y = GRID_TOP + row * CELL_H;

                if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H) {
                    gui.renderTooltip(font, entry.stack, mouseX, mouseY);
                    boolean inList = parent.isInWhitelist(entry.id);
                    String hint = inList
                            ? "§e" + entry.displayName + " §7- §a已在白名单中"
                            : "§a" + entry.displayName + " §7- §f点击添加到白名单";
                    gui.drawCenteredString(font, hint, width / 2, height - 18, 0xFFFFFF);
                    break;
                }
            }

            // Bottom help
            gui.drawString(font, "§7" + (isSearching
                            ? "搜索中... 点击物品添加到白名单 | ESC返回"
                            : "输入名称搜索物品 | 点击添加"),
                    10, height - 12, 0xAAAAAA);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseY >= GRID_TOP && mouseY < height - 20) {
                int gridWidth = COLS * CELL_W;
                int startX = (width - gridWidth) / 2;
                int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
                int maxVisible = maxVisibleRows * COLS;

                for (int i = 0; i < maxVisible && i + scrollOffset < filteredItems.size(); i++) {
                    ItemEntry entry = filteredItems.get(i + scrollOffset);
                    int col = i % COLS;
                    int row = i / COLS;
                    int x = startX + col * CELL_W;
                    int y = GRID_TOP + row * CELL_H;

                    if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H) {
                        parent.addItemFromPicker(entry.id);
                        parent.showStatus("§a✔ " + entry.displayName + " §a已添加", 0x55FF55);
                        return true;
                    }
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
            int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
            int maxVisible = maxVisibleRows * COLS;
            int maxScroll = Math.max(0, filteredItems.size() - maxVisible);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int)(delta * COLS)));
            return true;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }

    // ==================== Shared Item Entry ====================

    private static class ItemEntry {
        final ItemStack stack;
        final String id;
        final String displayName;
        final boolean fromInventory;

        ItemEntry(ItemStack stack, String id, String displayName) {
            this(stack, id, displayName, false);
        }

        ItemEntry(ItemStack stack, String id, String displayName, boolean fromInventory) {
            this.stack = stack;
            this.id = id;
            this.displayName = displayName;
            this.fromInventory = fromInventory;
        }

        boolean matches(String query) {
            return id.toLowerCase().contains(query)
                    || displayName.toLowerCase().contains(query);
        }
    }
}

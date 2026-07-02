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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BlockConfigScreen extends Screen {

    private final Screen parent;
    private WhitelistList list;
    private final List<String> entries = new ArrayList<>();
    private String statusMessage = "";
    private int statusColor = 0xFFFFFF;
    private int statusTimer = 0;

    public BlockConfigScreen(Screen parent) {
        super(Component.translatable("inventorio_sophisticated_fix.config.block_title"));
        this.parent = parent;
        entries.addAll(ModConfig.SERVER.blockMiningWhitelist.get().stream()
                .map(String::valueOf).toList());
    }

    @Override
    protected void init() {
        int btnY = 30;
        addRenderableWidget(Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.pick_pointed_block"), btn -> {
            try {
                minecraft.setScreen(new PointedBlockPickerScreen(this));
            } catch (Exception e) {
                e.printStackTrace();
                showStatus("§c打开指向方块选择失败", 0xFF5555);
            }
        }).bounds(width / 2 - 155, btnY, 150, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.global_search"), btn -> {
            try {
                minecraft.setScreen(new BlockSearchPickerScreen(this));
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

    boolean isInWhitelist(String blockId) {
        return entries.contains(blockId);
    }

    /* Called by picker screens when a block is selected */
    void addBlockFromPicker(String blockId) {
        addEntry(blockId);
    }

    private void showStatus(String msg, int color) {
        this.statusMessage = msg;
        this.statusColor = color;
        this.statusTimer = 200;
    }

    private void rebuildList() {
        if (list != null) removeWidget(list);
        list = new WhitelistList();
        addRenderableWidget(list);
    }

    private void saveAndClose() {
        ModConfig.SERVER.blockMiningWhitelist.set(new ArrayList<>(entries));
        ModConfig.SERVER_SPEC.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        gui.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);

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
            super(BlockConfigScreen.this.minecraft, BlockConfigScreen.this.width,
                    BlockConfigScreen.this.height, 58, BlockConfigScreen.this.height - 42, 26);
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
            BlockConfigScreen.this.renderBackground(gui);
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
                String displayName = value;
                ItemStack stack = ItemStack.EMPTY;
                if (value.contains(":") && !value.startsWith("#")) {
                    try {
                        String[] parts = value.split(":", 2);
                        Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(parts[0], parts[1]));
                        if (block != null) {
                            stack = new ItemStack(block);
                            displayName = NameUtil.getBlockDisplayName(value) + " §7(" + value + ")";
                        }
                    } catch (Exception ignored) {}
                }

                if (!stack.isEmpty()) {
                    gui.renderItem(stack, left + 4, top + 3);
                    gui.drawString(font, displayName, left + 26, top + 7, 0xFFFFFF);
                } else {
                    gui.drawString(font, value, left + 5, top + 7, 0xFFFFFF);
                }

                // Remove button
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

    // ==================== Pointed Block Picker Screen ====================

    public static class PointedBlockPickerScreen extends Screen {
        private final BlockConfigScreen parent;
        private String targetedBlockId = null;
        private String targetedBlockName = null;
        private ItemStack targetedStack = ItemStack.EMPTY;
        private boolean hasTarget = false;

        public PointedBlockPickerScreen(BlockConfigScreen parent) {
            super(Component.translatable("inventorio_sophisticated_fix.config.pick_pointed_block"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || mc.hitResult == null) return;

            if (mc.hitResult.getType() == HitResult.Type.BLOCK) {
                BlockHitResult blockHit = (BlockHitResult) mc.hitResult;
                BlockState blockState = mc.level.getBlockState(blockHit.getBlockPos());
                Block block = blockState.getBlock();
                targetedBlockId = BuiltInRegistries.BLOCK.getKey(block).toString();
                targetedBlockName = NameUtil.getBlockDisplayName(targetedBlockId);
                targetedStack = new ItemStack(block);
                hasTarget = true;
            }
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            renderBackground(gui);
            gui.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);

            if (!hasTarget) {
                gui.drawCenteredString(font,
                        Component.translatable("inventorio_sophisticated_fix.config.no_block_targeted").getString(),
                        width / 2, height / 2 - 10, 0xFF5555);
                gui.drawCenteredString(font,
                        "§7ESC返回",
                        width / 2, height / 2 + 10, 0xAAAAAA);
                return;
            }

            // Draw the targeted block in the center
            int centerX = width / 2;
            int centerY = height / 2 - 20;

            // Large block icon
            gui.renderItem(targetedStack, centerX - 8, centerY - 8);

            // Block name
            gui.drawCenteredString(font, "§f" + targetedBlockName, centerX, centerY + 16, 0xFFFFFF);
            gui.drawCenteredString(font, "§7" + targetedBlockId, centerX, centerY + 28, 0xAAAAAA);

            // Status
            boolean inList = parent.isInWhitelist(targetedBlockId);
            if (inList) {
                gui.drawCenteredString(font,
                        "§e已在白名单中",
                        centerX, centerY + 48, 0xFFFF55);
            } else {
                gui.drawCenteredString(font,
                        "§a点击添加到白名单",
                        centerX, centerY + 48, 0x55FF55);
            }

            // Hover effect on the block icon area
            int iconSize = 32;
            int ix = centerX - iconSize / 2;
            int iy = centerY - iconSize / 2;
            if (mouseX >= ix && mouseX < ix + iconSize && mouseY >= iy && mouseY < iy + iconSize) {
                gui.fill(ix, iy, ix + iconSize, iy + iconSize, 0x40FFFFFF);
                gui.renderTooltip(font, targetedStack, mouseX, mouseY);
            }

            gui.drawString(font, "§7点击方块图标添加到白名单 | ESC返回",
                    10, height - 12, 0xAAAAAA);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && hasTarget) {
                int centerX = width / 2;
                int centerY = height / 2 - 20;
                int iconSize = 32;
                int ix = centerX - iconSize / 2;
                int iy = centerY - iconSize / 2;
                if (mouseX >= ix && mouseX < ix + iconSize && mouseY >= iy && mouseY < iy + iconSize) {
                    parent.addBlockFromPicker(targetedBlockId);
                    parent.showStatus("§a✔ " + targetedBlockName + " §a已添加", 0x55FF55);
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }

    // ==================== Block Search Picker Screen ====================

    public static class BlockSearchPickerScreen extends Screen {
        private final BlockConfigScreen parent;
        private EditBox searchBox;
        private List<BlockEntry> allBlocks = new ArrayList<>();
        private List<BlockEntry> filteredBlocks = new ArrayList<>();
        private int scrollOffset = 0;
        private static final int COLS = 9;
        private static final int CELL_W = 38;
        private static final int CELL_H = 30;
        private static final int GRID_TOP = 55;

        public BlockSearchPickerScreen(BlockConfigScreen parent) {
            super(Component.translatable("inventorio_sophisticated_fix.config.select_block"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            searchBox = new EditBox(font, 10, 30, width - 20, 20,
                    Component.translatable("inventorio_sophisticated_fix.config.block_search_hint"));
            searchBox.setHint(Component.translatable("inventorio_sophisticated_fix.config.block_search_hint"));
            searchBox.setResponder(this::applyFilter);
            addRenderableWidget(searchBox);
            setInitialFocus(searchBox);

            try {
                loadBlocks();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void loadBlocks() {
            allBlocks.clear();
            for (Block block : BuiltInRegistries.BLOCK) {
                ResourceLocation rl = BuiltInRegistries.BLOCK.getKey(block);
                if (rl == null) continue;
                String id = rl.toString();
                String displayName = NameUtil.getBlockDisplayName(id);
                ItemStack stack = new ItemStack(block);
                allBlocks.add(new BlockEntry(block, id, displayName, stack));
            }
            applyFilter("");
        }

        private void applyFilter(String query) {
            String q = query.trim().toLowerCase();
            filteredBlocks.clear();

            if (q.isEmpty()) {
                filteredBlocks.addAll(allBlocks);
            } else {
                for (BlockEntry e : allBlocks) {
                    if (e.matches(q)) filteredBlocks.add(e);
                }
            }
            scrollOffset = 0;
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            renderBackground(gui);
            gui.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);

            int gridWidth = COLS * CELL_W;
            int startX = (width - gridWidth) / 2;
            int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
            int maxVisible = maxVisibleRows * COLS;

            super.render(gui, mouseX, mouseY, partialTick);

            // Render grid
            for (int i = 0; i < maxVisible && i + scrollOffset < filteredBlocks.size(); i++) {
                BlockEntry entry = filteredBlocks.get(i + scrollOffset);
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * CELL_W;
                int y = GRID_TOP + row * CELL_H;

                boolean hovered = mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H;
                if (hovered) {
                    gui.fill(x, y, x + CELL_W, y + CELL_H, 0x40FFFFFF);
                }

                if (parent.isInWhitelist(entry.id)) {
                    gui.fill(x, y, x + CELL_W, y + 2, 0xFF55FF55);
                }

                // Block icon (may be empty for blocks without item form)
                if (!entry.renderStack.isEmpty()) {
                    gui.renderItem(entry.renderStack, x + (CELL_W - 16) / 2, y + 2);
                }

                String shortName = entry.displayName;
                if (shortName.length() > 4) shortName = shortName.substring(0, 4);
                gui.drawCenteredString(font, shortName, x + CELL_W / 2, y + 20, 0xCCCCCC);
            }

            // Tooltip on hover
            for (int i = 0; i < maxVisible && i + scrollOffset < filteredBlocks.size(); i++) {
                BlockEntry entry = filteredBlocks.get(i + scrollOffset);
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * CELL_W;
                int y = GRID_TOP + row * CELL_H;

                if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H) {
                    if (!entry.renderStack.isEmpty()) {
                        gui.renderTooltip(font, entry.renderStack, mouseX, mouseY);
                    }
                    boolean inList = parent.isInWhitelist(entry.id);
                    String hint = inList
                            ? "§e" + entry.displayName + " §7- §a已在白名单中"
                            : "§a" + entry.displayName + " §7- §f点击添加到白名单";
                    gui.drawCenteredString(font, hint, width / 2, height - 18, 0xFFFFFF);
                    break;
                }
            }

            String searchQuery = searchBox != null ? searchBox.getValue().trim() : "";
            gui.drawString(font, "§7" + (searchQuery.isEmpty()
                            ? "输入名称搜索方块 | 点击添加"
                            : "搜索中... 点击方块添加到白名单 | ESC返回"),
                    10, height - 12, 0xAAAAAA);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseY >= GRID_TOP && mouseY < height - 20) {
                int gridWidth = COLS * CELL_W;
                int startX = (width - gridWidth) / 2;
                int maxVisibleRows = (height - GRID_TOP - 20) / CELL_H;
                int maxVisible = maxVisibleRows * COLS;

                for (int i = 0; i < maxVisible && i + scrollOffset < filteredBlocks.size(); i++) {
                    BlockEntry entry = filteredBlocks.get(i + scrollOffset);
                    int col = i % COLS;
                    int row = i / COLS;
                    int x = startX + col * CELL_W;
                    int y = GRID_TOP + row * CELL_H;

                    if (mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H) {
                        parent.addBlockFromPicker(entry.id);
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
            int maxScroll = Math.max(0, filteredBlocks.size() - maxVisible);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int)(delta * COLS)));
            return true;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(parent);
        }
    }

    // ==================== Shared Block Entry ====================

    private static class BlockEntry {
        final Block block;
        final String id;
        final String displayName;
        final ItemStack renderStack;

        BlockEntry(Block block, String id, String displayName, ItemStack renderStack) {
            this.block = block;
            this.id = id;
            this.displayName = displayName;
            this.renderStack = renderStack;
        }

        boolean matches(String query) {
            return id.toLowerCase().contains(query)
                    || displayName.toLowerCase().contains(query);
        }
    }
}

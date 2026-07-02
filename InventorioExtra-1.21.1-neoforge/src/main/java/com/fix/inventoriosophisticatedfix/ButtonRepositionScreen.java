package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class ButtonRepositionScreen extends Screen {

    private final Screen parent;
    private boolean combinedMode;
    private boolean previewInventorio;

    // Toggle button state
    private int toggleX, toggleY;
    private boolean toggleDragging = false;
    private double toggleDragOffX, toggleDragOffY;

    // Sort button state
    private int sortX, sortY;
    private boolean sortDragging = false;
    private double sortDragOffX, sortDragOffY;

    private static final int TOGGLE_W = 13;
    private static final int TOGGLE_H = 6;
    private static final int SORT_SIZE = 10;

    private static final int BG_W_VANILLA = 176;
    private static final int BG_W_INVENTORIO = 198;
    private static final int BG_H = 166;

    private static final ResourceLocation INVENTORY_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/inventory.png");
    private static final ResourceLocation INVENTORIO_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("inventorio", "textures/gui/player_inventory.png");

    private static final int TOGGLE_UV_X = 243;
    private static final int TOGGLE_UV_Y_OFF = 120;
    private static final int TOGGLE_UV_Y_ON = 114;
    private static final int TOGGLE_HOVER_SHIFT = 12;

    private static final int DEFAULT_TOGGLE_X = 157;
    private static final int DEFAULT_TOGGLE_Y = 5;
    private static final int DEFAULT_SORT_X = 154;
    private static final int DEFAULT_SORT_Y = 68;

    private static final ResourceLocation SORT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("inventorio_sophisticated_fix", "textures/gui/sort_button.png");
    private static final ResourceLocation SORT_TEXTURE_HOVER =
            ResourceLocation.fromNamespaceAndPath("inventorio_sophisticated_fix", "textures/gui/sort_button_hover.png");

    // Which button is being dragged: 0=none, 1=toggle, 2=sort
    private int dragTarget = 0;

    public ButtonRepositionScreen(Screen parent) {
        super(Component.translatable("inventorio_sophisticated_fix.config.reposition_title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        combinedMode = ModConfig.SERVER.combinedButtonMode.get();
        previewInventorio = false;
        loadPositions();

        // Row 1: Toggle button mode
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("inventorio_sophisticated_fix.config.combined"),
                        Component.translatable("inventorio_sophisticated_fix.config.split"))
                .withInitialValue(combinedMode)
                .create(width / 2 - 75, 28, 150, 20,
                        Component.translatable("inventorio_sophisticated_fix.config.toggle_button_mode"),
                        (btn, value) -> {
                            combinedMode = value;
                            loadPositions();
                        }));

        // Row 2: Preview screen toggle
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("inventorio_sophisticated_fix.config.preview_vanilla"),
                        Component.translatable("inventorio_sophisticated_fix.config.preview_inventorio"))
                .withInitialValue(previewInventorio)
                .create(width / 2 - 75, 52, 150, 20,
                        Component.translatable("inventorio_sophisticated_fix.config.preview_screen"),
                        (btn, value) -> {
                            savePositions();
                            previewInventorio = value;
                            loadPositions();
                        }));

        // Reset
        addRenderableWidget(Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.reset_position"),
                btn -> {
                    int bgX = (width - getBgW()) / 2;
                    int bgY = (height - BG_H) / 2;
                    toggleX = bgX + DEFAULT_TOGGLE_X;
                    toggleY = bgY + DEFAULT_TOGGLE_Y;
                    sortX = bgX + DEFAULT_SORT_X;
                    sortY = bgY + DEFAULT_SORT_Y;
                }
        ).bounds(width / 2 - 110, height - 30, 100, 20).build());

        // Done
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> saveAndClose())
                .bounds(width / 2 + 10, height - 30, 100, 20).build());
    }

    private int getBgW() {
        return previewInventorio ? BG_W_INVENTORIO : BG_W_VANILLA;
    }

    private void loadPositions() {
        int bgX = (width - getBgW()) / 2;
        int bgY = (height - BG_H) / 2;

        // Toggle button
        if (previewInventorio && !combinedMode) {
            int cx = ModConfig.SERVER.inventorioToggleOffsetX.get();
            int cy = ModConfig.SERVER.inventorioToggleOffsetY.get();
            toggleX = bgX + (cx >= 0 ? cx : DEFAULT_TOGGLE_X);
            toggleY = bgY + (cy >= 0 ? cy : DEFAULT_TOGGLE_Y);
        } else {
            int cx = ModConfig.SERVER.vanillaToggleOffsetX.get();
            int cy = ModConfig.SERVER.vanillaToggleOffsetY.get();
            toggleX = bgX + (cx >= 0 ? cx : DEFAULT_TOGGLE_X);
            toggleY = bgY + (cy >= 0 ? cy : DEFAULT_TOGGLE_Y);
        }

        // Sort button
        int sx = ModConfig.SERVER.sortButtonOffsetX.get();
        int sy = ModConfig.SERVER.sortButtonOffsetY.get();
        sortX = bgX + (sx >= 0 ? sx : DEFAULT_SORT_X);
        sortY = bgY + (sy >= 0 ? sy : DEFAULT_SORT_Y);
    }

    private void savePositions() {
        int bgX = (width - getBgW()) / 2;
        int bgY = (height - BG_H) / 2;

        if (previewInventorio && !combinedMode) {
            ModConfig.SERVER.inventorioToggleOffsetX.set(toggleX - bgX);
            ModConfig.SERVER.inventorioToggleOffsetY.set(toggleY - bgY);
        } else {
            ModConfig.SERVER.vanillaToggleOffsetX.set(toggleX - bgX);
            ModConfig.SERVER.vanillaToggleOffsetY.set(toggleY - bgY);
        }

        ModConfig.SERVER.sortButtonOffsetX.set(sortX - bgX);
        ModConfig.SERVER.sortButtonOffsetY.set(sortY - bgY);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        gui.fill(0, 0, width, height, 0xC0101010);  // semi-transparent dark background, no blur
        gui.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);

        int bgW = getBgW();
        int bgX = (width - bgW) / 2;
        int bgY = (height - BG_H) / 2;

        // Background
        if (previewInventorio) {
            gui.blit(INVENTORIO_TEXTURE, bgX, bgY, 0, 0, BG_W_INVENTORIO, BG_H, 256, 256);
        } else {
            gui.blit(INVENTORY_TEXTURE, bgX, bgY, 0, 0, BG_W_VANILLA, BG_H, 256, 256);
        }

        // Toggle button
        boolean toggleHover = isHovering(toggleX, toggleY, mouseX, mouseY, TOGGLE_W, TOGGLE_H);
        if (previewInventorio) {
            int uvY = toggleHover ? TOGGLE_UV_Y_ON + TOGGLE_HOVER_SHIFT : TOGGLE_UV_Y_ON;
            gui.blit(INVENTORIO_TEXTURE, toggleX, toggleY, TOGGLE_UV_X, uvY, TOGGLE_W, TOGGLE_H, 256, 256);
        } else {
            int uvY = toggleHover ? TOGGLE_UV_Y_OFF + TOGGLE_HOVER_SHIFT : TOGGLE_UV_Y_OFF;
            gui.blit(INVENTORIO_TEXTURE, toggleX, toggleY, TOGGLE_UV_X, uvY, TOGGLE_W, TOGGLE_H, 256, 256);
        }

        // Sort button (only in Inventorio preview)
        if (previewInventorio) {
            boolean sortHover = isHovering(sortX, sortY, mouseX, mouseY, SORT_SIZE, SORT_SIZE);
            ResourceLocation tex = sortHover ? SORT_TEXTURE_HOVER : SORT_TEXTURE;
            gui.blit(tex, sortX, sortY, 0, 0, SORT_SIZE, SORT_SIZE, SORT_SIZE, SORT_SIZE);
        }

        // Coordinate info
        int toggleOffX = toggleX - bgX;
        int toggleOffY = toggleY - bgY;
        gui.drawString(font, "§e" + Component.translatable("inventorio_sophisticated_fix.config.toggle_button").getString()
                + " §7(" + toggleOffX + ", " + toggleOffY + ")",
                width / 2 - 100, height - 55, 0xCCCCCC);

        if (previewInventorio) {
            int sortOffX = sortX - bgX;
            int sortOffY = sortY - bgY;
            gui.drawString(font, "§b" + Component.translatable("inventorio_sophisticated_fix.config.sort_button").getString()
                    + " §7(" + sortOffX + ", " + sortOffY + ")",
                    width / 2 - 100, height - 45, 0xCCCCCC);
        }

        gui.drawCenteredString(font,
                Component.translatable("inventorio_sophisticated_fix.config.drag_to_move"),
                width / 2, height - 65, 0xAAAAAA);

        // Render Done/Reset buttons manually (super.render triggers renderBackground blur in 1.21)
        for (var child : children()) {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget w) {
                w.render(gui, mouseX, mouseY, partialTick);
            }
        }
    }

    private boolean isHovering(int x, int y, int mx, int my, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Check sort button first (only in Inventorio preview)
            if (previewInventorio && isHovering(sortX, sortY, (int) mouseX, (int) mouseY, SORT_SIZE, SORT_SIZE)) {
                dragTarget = 2;
                sortDragging = true;
                sortDragOffX = mouseX - sortX;
                sortDragOffY = mouseY - sortY;
                return true;
            }
            // Check toggle button
            if (isHovering(toggleX, toggleY, (int) mouseX, (int) mouseY, TOGGLE_W, TOGGLE_H)) {
                dragTarget = 1;
                toggleDragging = true;
                toggleDragOffX = mouseX - toggleX;
                toggleDragOffY = mouseY - toggleY;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragTarget == 1) {
            toggleX = (int) Math.max(0, Math.min(width - TOGGLE_W, mouseX - toggleDragOffX));
            toggleY = (int) Math.max(0, Math.min(height - TOGGLE_H, mouseY - toggleDragOffY));
            return true;
        } else if (dragTarget == 2) {
            sortX = (int) Math.max(0, Math.min(width - SORT_SIZE, mouseX - sortDragOffX));
            sortY = (int) Math.max(0, Math.min(height - SORT_SIZE, mouseY - sortDragOffY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragTarget = 0;
        toggleDragging = false;
        sortDragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void saveAndClose() {
        savePositions();
        ModConfig.SERVER.combinedButtonMode.set(combinedMode);
        if (combinedMode) {
            int vx = ModConfig.SERVER.vanillaToggleOffsetX.get();
            int vy = ModConfig.SERVER.vanillaToggleOffsetY.get();
            ModConfig.SERVER.inventorioToggleOffsetX.set(vx);
            ModConfig.SERVER.inventorioToggleOffsetY.set(vy);
        }
        ModConfig.SERVER_SPEC.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        saveAndClose();
    }
}

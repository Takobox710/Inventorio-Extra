package com.fix.inventoriosophisticatedfix;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

public class MainMenuScreen extends Screen {

    private final Screen parent;
    private Button toolWhitelistButton;
    private Button blockWhitelistButton;
    private Button repositionButton;

    public MainMenuScreen(Screen parent) {
        super(Component.translatable("inventorio_sophisticated_fix.config.main_title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int startY = 35;
        int rowHeight = 26;
        int btnWidth = 250;
        int idx = 0;

        // 1. Tool replacement master switch
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("inventorio_sophisticated_fix.config.enabled"),
                        Component.translatable("inventorio_sophisticated_fix.config.disabled"))
                .withInitialValue(ModConfig.SERVER.toolReplacementEnabled.get())
                .create(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20,
                        Component.translatable("inventorio_sophisticated_fix.config.tool_replacement_enabled"),
                        (cycleButton, value) -> ModConfig.SERVER.toolReplacementEnabled.set(value)));
        idx++;

        // 2. Replace when empty-handed
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("inventorio_sophisticated_fix.config.enabled"),
                        Component.translatable("inventorio_sophisticated_fix.config.disabled"))
                .withInitialValue(ModConfig.SERVER.replaceWhenEmptyHanded.get())
                .create(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20,
                        Component.translatable("inventorio_sophisticated_fix.config.replace_when_empty"),
                        (cycleButton, value) -> ModConfig.SERVER.replaceWhenEmptyHanded.set(value)));
        idx++;

        // 3. Replace when holding tool
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("inventorio_sophisticated_fix.config.enabled"),
                        Component.translatable("inventorio_sophisticated_fix.config.disabled"))
                .withInitialValue(ModConfig.SERVER.replaceWhenHoldingTool.get())
                .create(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20,
                        Component.translatable("inventorio_sophisticated_fix.config.replace_when_holding"),
                        (cycleButton, value) -> ModConfig.SERVER.replaceWhenHoldingTool.set(value)));
        idx++;

        // 4. Show sort button toggle
        addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("inventorio_sophisticated_fix.config.enabled"),
                        Component.translatable("inventorio_sophisticated_fix.config.disabled"))
                .withInitialValue(ModConfig.SERVER.showSortButton.get())
                .create(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20,
                        Component.translatable("inventorio_sophisticated_fix.config.show_sort_button"),
                        (cycleButton, value) -> ModConfig.SERVER.showSortButton.set(value)));
        idx++;

        // 5. Tool whitelist sub-menu
        toolWhitelistButton = Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.open_tool_whitelist"),
                btn -> minecraft.setScreen(new ConfigScreen(this))
        ).bounds(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20).build();
        addRenderableWidget(toolWhitelistButton);
        idx++;

        // 6. Block whitelist sub-menu
        blockWhitelistButton = Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.open_block_whitelist"),
                btn -> minecraft.setScreen(new BlockConfigScreen(this))
        ).bounds(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20).build();
        addRenderableWidget(blockWhitelistButton);
        idx++;

        // 7. Button reposition sub-menu
        repositionButton = Button.builder(
                Component.translatable("inventorio_sophisticated_fix.config.reposition_buttons"),
                btn -> minecraft.setScreen(new ButtonRepositionScreen(this))
        ).bounds(centerX - btnWidth / 2, startY + idx * rowHeight, btnWidth, 20).build();
        addRenderableWidget(repositionButton);
        idx++;


        // Done button
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> {
            saveAndClose();
        }).bounds(centerX - 100, height - 30, 200, 20).build());
    }

    private void saveAndClose() {
        ModConfig.SERVER_SPEC.save();
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        gui.drawCenteredString(font, title, width / 2, 15, 0xFFFFFF);
        super.render(gui, mouseX, mouseY, partialTick);

        // Tooltips for whitelist buttons
        if (toolWhitelistButton != null && toolWhitelistButton.isHovered()) {
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(
                    Component.translatable("inventorio_sophisticated_fix.config.open_tool_whitelist.tooltip"),
                    250);
            gui.renderTooltip(font, lines, mouseX, mouseY);
        }
        if (blockWhitelistButton != null && blockWhitelistButton.isHovered()) {
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(
                    Component.translatable("inventorio_sophisticated_fix.config.open_block_whitelist.tooltip"),
                    250);
            gui.renderTooltip(font, lines, mouseX, mouseY);
        }
        if (repositionButton != null && repositionButton.isHovered()) {
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(
                    Component.translatable("inventorio_sophisticated_fix.config.reposition_buttons.tooltip"),
                    250);
            gui.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public void onClose() {
        saveAndClose();
    }
}

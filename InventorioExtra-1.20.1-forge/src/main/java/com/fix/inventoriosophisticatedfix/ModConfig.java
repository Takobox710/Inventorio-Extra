package com.fix.inventoriosophisticatedfix;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Arrays;
import java.util.List;

public class ModConfig {

    public static final ServerConfig SERVER;
    public static final ForgeConfigSpec SERVER_SPEC;

    static {
        Pair<ServerConfig, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder().configure(ServerConfig::new);
        SERVER = pair.getLeft();
        SERVER_SPEC = pair.getRight();
    }

    public static class ServerConfig {
        // Tool replacement toggles
        public final ForgeConfigSpec.BooleanValue toolReplacementEnabled;
        public final ForgeConfigSpec.BooleanValue replaceWhenEmptyHanded;
        public final ForgeConfigSpec.BooleanValue replaceWhenHoldingTool;

        // Whitelist
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> toolReplacementWhitelist;

        // Block mining whitelist
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blockMiningWhitelist;

        // Button position
        public final ForgeConfigSpec.BooleanValue combinedButtonMode;
        public final ForgeConfigSpec.IntValue vanillaToggleOffsetX;
        public final ForgeConfigSpec.IntValue vanillaToggleOffsetY;
        public final ForgeConfigSpec.IntValue inventorioToggleOffsetX;
        public final ForgeConfigSpec.IntValue inventorioToggleOffsetY;
        public final ForgeConfigSpec.IntValue sortButtonOffsetX;
        public final ForgeConfigSpec.IntValue sortButtonOffsetY;
        public final ForgeConfigSpec.BooleanValue showSortButton;

        public ServerConfig(ForgeConfigSpec.Builder builder) {
            // === Tool replacement settings ===
            builder.push("tool_replacement");

            toolReplacementEnabled = builder
                    .comment("替换工具总开关 (Master switch for tool replacement)",
                            "关闭后，所有自动工具替换功能将被禁用",
                            "When OFF, all auto tool replacement is disabled",
                            "Default: true")
                    .define("enabled", true);

            replaceWhenEmptyHanded = builder
                    .comment("空手时替换工具 (Replace when empty-handed)",
                            "开启后，空手时也会自动替换为工具栏中的工具",
                            "When ON, empty hand triggers tool replacement",
                            "Default: false")
                    .define("replace_when_empty_handed", true);

            replaceWhenHoldingTool = builder
                    .comment("手拿工具时自动替换工具 (Replace when holding a tool)",
                            "开启后，即使手持工具也会用工具栏中更好的工具替换",
                            "When ON, bypass Inventorio's guard - replace current tool with a better one",
                            "Default: false")
                    .define("replace_when_holding_tool", false);

            builder.pop();

            // === Whitelist ===
            builder.push("tool_replacement_whitelist");

            toolReplacementWhitelist = builder
                    .comment(
                            "=============================================================",
                            "  工具替换白名单 (Tool Replacement Whitelist)",
                            "=============================================================",
                            "",
                            "  功能说明:",
                            "    Inventorio模组会在你挖掘方块/攻击生物时，自动将手中的物品",
                            "    替换成工具栏中对应的工具（如镐、剑等）。",
                            "    将物品添加到此白名单后，手持该物品时将不会触发自动替换。",
                            "",
                            "  支持的格式:",
                            "    1. 精确物品ID: 'minecraft:compass'",
                            "    2. 标签引用: '#forge:tools'",
                            "    3. 模组通配符: 'modname:*'",
                            "",
                            "  推荐使用游戏内的配置界面添加物品",
                            "============================================================="
                    )
                    .defineList("items",
                            Arrays.asList(),
                            entry -> entry instanceof String
                    );

            builder.pop();

            // === Block mining whitelist ===
            builder.push("block_mining_whitelist");

            blockMiningWhitelist = builder
                    .comment(
                            "=============================================================",
                            "  免替换挖掘方块白名单 (Block Mining Whitelist)",
                            "=============================================================",
                            "",
                            "  功能说明:",
                            "    挖掘此白名单中的方块时，不会触发自动工具替换。",
                            "    注意：此白名单检测的是被挖掘的方块，而非手中的物品。",
                            "",
                            "  支持的格式:",
                            "    1. 精确方块ID: 'minecraft:stone'",
                            "    2. 标签引用: '#minecraft:base_stone_overworld'",
                            "    3. 模组通配符: 'modname:*'",
                            "",
                            "  推荐使用游戏内的配置界面添加方块",
                            "============================================================="
                    )
                    .defineList("blocks",
                            Arrays.asList(),
                            entry -> entry instanceof String
                    );

            builder.pop();

            // === Button position ===
            builder.push("button_position");

            combinedButtonMode = builder
                    .comment("合并按钮模式 (Combined button mode)",
                            "开启时两个界面共用一个按钮位置",
                            "关闭时原版和模组界面各有独立按钮位置",
                            "When ON, both screens share one button position",
                            "When OFF, each screen has its own button position",
                            "Default: true")
                    .define("combined_mode", true);

            vanillaToggleOffsetX = builder
                    .comment("原版界面切换按钮X偏移 (-1=默认位置)")
                    .defineInRange("vanilla_toggle_x", -1, -1, 1000);

            vanillaToggleOffsetY = builder
                    .comment("原版界面切换按钮Y偏移 (-1=默认位置)")
                    .defineInRange("vanilla_toggle_y", -1, -1, 1000);

            inventorioToggleOffsetX = builder
                    .comment("Inventorio界面切换按钮X偏移 (-1=默认位置)")
                    .defineInRange("inventorio_toggle_x", -1, -1, 1000);

            inventorioToggleOffsetY = builder
                    .comment("Inventorio界面切换按钮Y偏移 (-1=默认位置)")
                    .defineInRange("inventorio_toggle_y", -1, -1, 1000);

            sortButtonOffsetX = builder
                    .comment("Inventorio界面整理按钮X偏移 (-1=默认位置)")
                    .defineInRange("sort_button_x", -1, -1, 1000);

            sortButtonOffsetY = builder
                    .comment("Inventorio界面整理按钮Y偏移 (-1=默认位置)")
                    .defineInRange("sort_button_y", -1, -1, 1000);

            showSortButton = builder
                    .comment("显示整理物品栏按钮 (Show sort inventory button)", "Default: true")
                    .define("show_sort_button", true);

            builder.pop();
        }
    }

    public static void register() {
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(
                net.minecraftforge.fml.config.ModConfig.Type.SERVER,
                SERVER_SPEC,
                "inventorio_sophisticated_fix-server.toml"
        );
    }
}

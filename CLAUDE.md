# CLAUDE.md — Inventorio Mods Development Guide

## Project Overview

This workspace contains the Inventorio main mod source and four builds of the Inventorio Extras companion mod:

| Item | Description |
|------|-------------|
| `Inventorio-1.20/` | Inventorio source code (v1.9.2, by LizardOfOz) — Architectury multi-loader (Forge + Fabric) |
| `Inventorio-1.20.2/` | Inventorio 1.20.2 source (if present) |
| `InventorioExtra-1.20-forge/` | Inventorio Extras v1.4.0 — **Forge 1.20.1** (Java 17, ForgeGradle) |
| `InventorioExtra-1.21.1-neoforge/` | Inventorio Extras v1.4.0 — **NeoForge 1.21.1** (Java 21, NeoGradle 2.0) |
| `InventorioExtra-1.20.1-fabric/` | Inventorio Extras v1.4.0 — **Fabric 1.20.1** (Java 17, Fabric Loom 1.7) |
| `InventorioExtra-1.21.1-fabric/` | Inventorio Extras v1.4.0 — **Fabric 1.21.1** (Java 21, Fabric Loom 1.13) |

**Pre-built Inventorio JARs (reference):**

| JAR | Version |
|-----|---------|
| `inventorio-mc1.20.1-forge-v1.10.4.jar` | Forge 1.20.1, package `de.rubixdev.inventorio` |
| `inventorio-mc1.20.1-fabric-v1.10.4.jar` | Fabric 1.20.1, package `de.rubixdev.inventorio` |
| `inventorio-mc1.21.1-neoforge-v1.11.0.jar` | NeoForge 1.21.1, package `de.rubixdev.inventorio` |
| `inventorio-mc1.21.1-fabric-v1.11.0.jar` | Fabric 1.21.1, package `de.rubixdev.inventorio` |

**Important:** All directories are **separate Gradle projects** with no shared build configuration. All four Extras versions share the same mod ID (`inventorio_sophisticated_fix`) and similar Java source, adapted per platform.

---

## Version Discrepancy

- `Inventorio-1.20/` source is **v1.9.2** — package namespace is `me.lizardofoz.inventorio`
- The `.jar` file is **v1.10.4** — package namespace changed to `de.rubixdev.inventorio`
- `InventorioSophisticatedFix` (Inventorio Extras) was written against the **v1.10+** codebase and targets `de.rubixdev.inventorio` classes via Mixin
- The fix mod's (Inventorio Extras) `ForgeTickHandler` includes fallback reflection to support both package namespaces (`de.rubixdev` and `me.lizardofoz`)

---

## Inventorio (Main Mod)

### What It Does

A comprehensive inventory enhancement mod — the author's "vision of the Inventory Update." Core features:

- **Tool Belt** — Auto-equip slots (pickaxe, sword, axe, shovel, hoe + modded). Automatically selects the best tool when mining or attacking. Mending works across tool belt items.
- **Utility Belt** — Replaces the vanilla offhand with a scrollable 4-slot (8 with Deep Pockets) hotbar. Selected utility displays in offhand position.
- **Deep Pockets Enchantment** — Leggings enchantment, max level 3. Each level adds one inventory row (up to 27 extra slots). Level 1 also expands Utility Belt from 4 to 8 slots.
- **Expanded Ender Chest** — Doubles capacity (27 -> 54 slots), controlled by GlobalSettings.
- **Infinity Bow Fix** — Fixes vanilla bug requiring arrows for Infinity bows.
- **Totem from Utility Belt** — Totem activates from any utility belt slot.
- **Swapped Hands Mode** — Assign vanilla hotbar to offhand, utility belt to main hand.
- **Segmented Hotbar** — Two-step hotbar selection for slots 6-9.
- **Firework Rocket Boost** — Dedicated button to fire rockets while elytra flying.

### Build System

**Architectury Loom** (v0.12.0.301) + architectury-plugin (v3.4.143). Java 17, Kotlin 1.7.22.

```
Inventorio-1.20/
  build.gradle              # Root build — Architectury plugin, Shadow
  gradle.properties         # All version numbers and metadata
  common/                   # Platform-agnostic code (Java + Kotlin)
    build.gradle
    src/main/java/          # API, Mixins, MixinPlugin
    src/main/kotlin/        # Core logic, config, client UI, networking, slots
    src/main/resources/     # Mixin config, textures, lang files, recipes
  fabric/                   # Fabric-specific
    build.gradle
    src/main/kotlin/        # Entry point, networking, ModMenu integration
    src/main/resources/     # fabric.mod.json
  forge/                    # Forge-specific
    build.gradle
    gradle.properties       # loom.platform=forge
    src/main/kotlin/        # Entry point, events, networking
    src/main/resources/     # mods.toml
```

**Build commands:** `./gradlew build` (produces Forge + Fabric jars). Use `./gradlew :fabric:build` or `./gradlew :forge:build` for single platform.

### Dependencies

| Platform | Dependency | Version |
|----------|-----------|---------|
| Both | Minecraft | 1.20.1 |
| Both | Cloth Config | 11.0.99 |
| Fabric | Fabric Loader | 0.14.21 |
| Fabric | Fabric API | 0.84.0+1.20.1 |
| Fabric | Fabric Language Kotlin | 1.9.6+kotlin.1.8.22 |
| Forge | Forge | 47.0.35 |
| Forge | Kotlin for Forge | 4.3.0 |

### Entry Points

- **Fabric:** `InventorioFabric.kt` implements `ModInitializer` — `me.lizardofoz.inventorio.InventorioFabric`
- **Forge:** `InventorioForge.kt` annotated `@Mod("inventorio")` — `me.lizardofoz.inventorio.InventorioForge`

Both set platform-specific singletons for `ScreenTypeProvider` and `InventorioNetworking` at init time.

### Player Inventory Inheritance Chain

This is the core architecture — a 6-layer class hierarchy extending `SimpleInventory`:

```
SimpleInventory (vanilla)
  -> PlayerInventoryExtension   Storage, utility scrolling, tool belt finding, S2C sync
    -> PlayerInventoryInjects   Mending, arrow lookup, item insertion logic
      -> PlayerInventoryHandFeatures   Hand display, swapped hands, utility display
        -> PlayerInventoryExtraStuff   Auto-tool selection, auto-weapon, rocket boost
          -> PlayerInventoryAddon      Tick management, tool belt templates, client state
```

All classes are in `common/src/main/kotlin/me/lizardofoz/inventorio/player/inventory/`.

### Key Packages

| Package | Purpose |
|---------|---------|
| `api` | Public API for third-party mods (`InventorioAPI.java`, `ToolBeltSlotTemplate.kt`) |
| `player` | `PlayerInventoryAddon`, `PlayerAddonSerializer`, `InventorioScreenHandler` |
| `player/inventory` | The 6-layer inheritance chain |
| `slot` | Custom slot types: `ToolBeltSlot`, `DeepPocketsSlot`, `ArmorSlot`, `BlockedSlot` |
| `client/ui` | `InventorioScreen` (inventory UI), `HotbarHUDRenderer` (HUD overlay) |
| `client/control` | Keybindings (`InventorioControls`), input handling (`InventorioKeyHandler`) |
| `client/configscreen` | Player and Global settings screens |
| `config` | `GlobalSettings` (server-wide), `PlayerSettings` (per-player client) |
| `enchantment` | `DeepPocketsEnchantment`, `DeepPocketsBookRecipe` |
| `packet` | Network packets — abstracted via `InventorioNetworking` interface |
| `mixin` | All Mixin classes + `InventorioMixinPlugin` (conditional mixin loading) |
| `util` | Constants, helpers (`GeneralConstants`, `MixinHelpers`, `UIConstants`) |
| `integration` | Mod integration framework (`ClumpsIntegration`) |

### Configuration System (Two-Tier)

- **GlobalSettings** — Server-wide, stored in `config/inventorio_shared.json`, synced to joining players. Controls: `expandedEnderChest`, `infinityBowNeedsNoArrow`, `totemFromUtilityBelt`, `allowSwappedHands`, `toolBeltMode`, `utilityBeltShortDefaultSize`, `deepPocketsBookCraft`, etc.
- **PlayerSettings** — Per-player client-side. Controls: `swappedHands`, `segmentedHotbar`, `scrollWheelUtilityBelt`, `darkTheme`, etc.

### Networking

Abstracted via `InventorioNetworking` interface with platform implementations (`InventorioNetworkingFabric`, `InventorioNetworkingForge`).

Key packets:
- **S2C:** `selectUtilitySlot`, `globalSettings`, `updateAddonStacks`
- **C2S:** `selectUtilitySlot`, `useBoostRocket`, `setSwappedHandsMode`, `moveItemToUtilityBelt`, `openInventorioScreen`, `swapItemsInHands`

### Mixin Strategy

Config: `inventorio.mixins.json` (in `common/src/main/resources/`).

**Server/Common mixins:** `PlayerEntityMixin`, `PlayerInventoryMixin`, `PlayerManagerMixin`, `ServerPlayNetworkHandlerMixin`, `ExperienceOrbEntityMixin`

**Optional mixins** (controlled by `InventorioMixinPlugin` + GlobalSettings):
- `optional.enderchest.*` — Doubles ender chest capacity
- `optional.bowfix.*` — Infinity bow no-arrow fix
- `optional.totem.*` — Totem from utility belt

**Client mixins:** `InventoryScreenMixin` (replaces vanilla screen), `InGameHudMixinHP/LP` (HUD overlay), `MinecraftClientMixin`, `HandledScreenMixin`, etc.

### Public API (InventorioAPI)

For third-party mods to integrate with Inventorio:
- `registerToolBeltSlotIfNotExists()` — Add custom tool belt slots
- `findFittingToolBeltStack()` / `findFittingToolBeltIndex()` — Find tool belt items
- `registerInventoryTickHandler()` — Custom tick handlers on addon items
- Slot name constants: `SLOT_PICKAXE`, `SLOT_SWORD`, `SLOT_AXE`, `SLOT_SHOVEL`, `SLOT_HOE`

**Do NOT use** `InventorioModIntegration` / `ModIntegration` — those are for Inventorio to integrate WITH other mods, not the reverse.

### Tool Belt Item Acceptance

- Vanilla tool class inheritance (e.g. `PickaxeItem` -> pickaxe slot)
- Item tags: `inventorio:pickaxes`, `inventorio:swords`, etc.
- Blacklist tags: `inventorio:pickaxes_blacklist`
- Fabric: also accepts `fabric:pickaxes` tags
- Forge: also accepts `ToolActions` / `ToolType`

---

## Inventorio Extras (InventorioSophisticatedFix)

### What It Does

A cross-platform companion mod (display name: "Inventorio Extra") that adds inventory sorting, configurable tool/block replacement whitelists, keybindings, and HUD notifications. Available for all four major mod loaders:

| Platform | Project Directory | Java | Build Tool | Mod Loader |
|----------|------------------|------|------------|------------|
| Forge 1.20.1 | `InventorioExtra-1.20-forge/` | 17 | ForgeGradle 6 | Forge 47+ |
| NeoForge 1.21.1 | `InventorioExtra-1.21.1-neoforge/` | 21 | NeoGradle 2.0 | NeoForge 21.1+ |
| Fabric 1.20.1 | `InventorioExtra-1.20.1-fabric/` | 17 | Fabric Loom 1.7 | Fabric Loader 0.15+ |
| Fabric 1.21.1 | `InventorioExtra-1.21.1-fabric/` | 21 | Fabric Loom 1.13 | Fabric Loader 0.16+ |

- **Mod ID:** `inventorio_sophisticated_fix`
- **Display Name:** Inventorio Extra (English/Chinese)
- **Version:** 1.4.0
- **Archive Name:** `InventorioExtra-1.4.0.jar`
- **License:** MIT
- **Language:** Java only (no Kotlin)
- **UI:** Bilingual (English + Chinese)

### Bug Fixes

#### Bug 1: Items Disappearing During Auto-Feeding (v1.0.0)

**Root cause:** SophisticatedBackpacks' `FeedingUpgradeWrapper.tryFeedingStack()` calls `player.getMainHandItem()`. Inventorio's mixin on `PlayerInventory.getMainHandStack()` intercepts this and returns `displayTool` (a direct reference to a tool belt ItemStack). The feeding code then writes this reference into the hotbar slot, overwriting the real item — causing item loss and phantom duplicates.

**Fix:** `FeedingUpgradeWrapperMixin` uses `@Redirect` to replace `getMainHandItem()` calls with direct inventory slot access (`player.getInventory().items.get(player.getInventory().selected)`), bypassing Inventorio's interception entirely.

#### Bug 2: Unwanted Tool Swapping for Whitelisted Items (v1.1.0)

**Root cause:** Inventorio automatically swaps the held item to a better tool when mining (pickaxe) or attacking (sword). This is annoying when holding items like compasses, clocks, maps, or Create wrenches.

**Fix:** Dual-layer approach:
1. `PlayerInventoryExtraStuffMixin` — Injects into Inventorio's `getMiningSpeedMultiplier` and `prePlayerAttack` to cancel tool replacement for whitelisted items.
2. `ForgeTickHandler` — Listens to `PlayerTickEvent` and clears `displayTool` when the player holds a whitelisted item (belt-and-suspenders).

### New Features

#### Tool Replacement Whitelist (v1.1.0)

Configurable whitelist with in-game GUI (accessible from Forge mod list screen).

**Whitelist entry formats:**
- Exact item ID: `"minecraft:compass"`
- Tag reference: `"#minecraft:pickaxes"`
- Mod wildcard: `"create:*"`

**Default whitelist:** compass, clock, map, recovery_compass

**Config file:** `inventorio_sophisticated_fix-server.toml`

#### Tool Replacement Controls (v1.2.0)

Master switch and fine-grained control over Inventorio's auto tool replacement:

- **替换工具总开关** (`toolReplacementEnabled`, default: `true`) — When OFF, all auto tool replacement (mining + attack) is completely disabled.
- **空手时替换工具** (`replaceWhenEmptyHanded`, default: `true`) — When OFF, empty hand won't trigger tool replacement.
- **手拿工具时自动替换工具** (`replaceWhenHoldingTool`, default: `false`) — When ON, bypasses Inventorio's guard that prevents replacing a tool already in hand. Searches the tool belt for a faster tool.
- **白名单始终优先** — Check order: master switch → whitelist → empty hand → holding tool.

#### Show Sort Button Toggle (v1.4.0)

- **显示整理物品栏按钮** (`showSortButton`, default: `true`) — When OFF, the sort button is hidden from the Inventorio inventory screen and the R key sort shortcut is disabled. Configurable via the main settings screen CycleButton.

#### Offhand Utility Belt Toggle (v1.2.0, experimental)

- **副手栏更改生效** (`offhandUtilityBeltEnabled`, default: `true`) — When ON, Inventorio's 4-slot utility belt replaces the vanilla offhand. When OFF, restores vanilla 1-slot offhand.
- Implementation: `OffhandMixin` injects into `Player.getEquippedStack()` at HEAD with priority 1100.
- **Known issue:** Feature may not fully take effect at runtime — the `@Inject(HEAD)` with higher priority should override Inventorio's return value, but this needs further testing.

#### Toggle Button & Sort Button Repositioning (v1.2.0, expanded v1.4.0)

- **更改界面按钮位置** — Config option opens a drag-and-drop screen to reposition BOTH the toggle button and the sort button.
- **合并/分体模式** (`combinedButtonMode`, default: `true`) — Combined mode: both screens share one toggle button position. Split mode: vanilla and Inventorio screens have independent toggle button positions.
- Toggle button config offsets: `vanillaToggleOffsetX/Y`, `inventorioToggleOffsetX/Y` (default: `-1` = use Inventorio's default).
- Sort button config offsets: `sortButtonOffsetX/Y` (default: `-1` = 154, 68).
- Sort button only visible in Inventorio preview (not vanilla preview).
- Both buttons shown with coordinate info in the preview screen.
- Implementation: `InventorioRepositionMixin` uses two `@Inject` hooks:
  - Static injection into `addToggleButton()` (companion object method) — sets initial position for both screens.
  - Instance injection into `drawBackground()` (SRG: `m_7286_`) at RETURN — re-applies offset every frame for InventorioScreen (which repositions the button each frame).
- All field access via reflection (cached) because `@Shadow` cannot access inherited fields from parent classes (`AbstractContainerScreen.leftPos/topPos`).
- In the SRG runtime environment, field names are obfuscated (`leftPos` → `f_97735_`, `topPos` → `f_97736_`) and access modifiers may change. Reflection uses a three-layer fallback: dev name → SRG name → field-index lookup among all non-static int fields.

### Design Principles

1. **Zero hard dependencies** — Compiles without Inventorio or SophisticatedCore on classpath. Forge/NeoForge uses `targets="..."` string-based mixin targets. Fabric uses `modCompileOnly` for Inventorio JAR (Loom remaps intermediary→Mojang).
2. **Graceful degradation** — If reflection fails, ForgeTickHandler permanently disables itself. If mixin targets don't exist, they silently no-op (`defaultRequire: 0`).
3. **Dual-layer enforcement** — Whitelist checked at both mixin level and tick event level.
4. **Critical: never use `player.getMainHandItem()` to read the raw item** — Inventorio's `PlayerInventoryMixin` hijacks `getMainHandStack()` and returns `displayTool` instead. Always use `player.getInventory().getItem(player.getInventory().selected)` to read the actual hotbar slot.

### Known Pitfalls: Inventorio Intercepts `getMainHandItem()`

This is the #1 gotcha when writing code that interacts with Inventorio.

Inventorio's `PlayerInventoryMixin` injects into `PlayerInventory.getMainHandStack()` at RETURN and replaces the result with `getDisplayedMainHandStack()` (which returns `displayTool` when active). This means:

```java
// WRONG — returns displayTool (e.g. pickaxe), NOT the actual item (e.g. compass)
player.getMainHandItem()

// CORRECT — returns the real item from the hotbar slot, bypasses Inventorio
player.getInventory().getItem(player.getInventory().selected)
```

This affected both `ForgeTickHandler.getRawMainHandItem()` and `PlayerInventoryExtraStuffMixin.getRawMainHandItem()`. The original code used reflection with SRG names that silently failed, then fell back to `player.getMainHandItem()`, which returned the wrong item and caused the whitelist check to always fail.

The fix (applied in v1.1.0) replaced all reflection with direct `Inventory.getItem(selected)` calls. Inventorio only hijacks `getMainHandStack()`, NOT `Container.getItem(int)`, so this bypasses the interception cleanly.

### ConfigScreen UI Structure

The in-game config GUI is a two-level menu system (entry: Forge mod list → Config):

**Main menu (MainMenuScreen.java):**
- CycleButton toggles: master switch, empty-hand, holding-tool, show-sort-button
- Sub-menu buttons: "免替换使用工具白名单..." → tool whitelist editor (with hover tooltip), "免替换挖掘方块白名单..." → block whitelist editor (with hover tooltip), "更改界面按钮位置..." → drag screen (with hover tooltip)
- Done button, auto-saves on close

**Whitelist editor (ConfigScreen.java):**
- Two buttons at top: "物品栏选择" (inventory picker) and "全局搜索" (global search)
- Whitelist entries list with item icons, names, and "移除" (Remove) buttons
- "完成" (Done) button at bottom, auto-saves on close

**Inventory Picker (InventoryPickerScreen):**
- Grid of items from player's inventory only, no search box
- 9 columns, cell size 35×30, item names truncated to 4 chars
- Click to add to whitelist (stays on screen, shows green badge for already-added items)

**Global Search (ItemPickerScreen):**
- Search box at top, shows all registered items
- Default view: registry items only (no inventory items)
- When searching: inventory matches shown first with green top-line badge, then registry matches

**Block Whitelist editor (BlockConfigScreen.java):**
- Two buttons at top: "指向物品选择" (pointed block picker) and "全局搜索" (block global search)
- Whitelist entries list with block icons, names, and "移除" (Remove) buttons
- "完成" (Done) button at bottom, auto-saves on close

**Pointed Block Picker (PointedBlockPickerScreen):**
- Reads `Minecraft.getInstance().hitResult` to get the block the player is looking at
- Displays targeted block with icon + name, click to add
- If no valid target: shows "未指向方块" message

**Block Global Search (BlockSearchPickerScreen):**
- Search box at top, shows all registered blocks from `BuiltInRegistries.BLOCK`
- Same 9-column, 35×30 cell grid layout as ItemPickerScreen
- Click to add, ESC returns to BlockConfigScreen

**Button Reposition (ButtonRepositionScreen.java):**
- Top: CycleButton for toggle button display mode (combined/split), CycleButton for vanilla/Inventorio preview toggle
- Shows inventory background with:
  - Draggable toggle button (using Inventorio's real texture, ON/OFF states per preview)
  - Draggable sort button (10×10 Quark icon, only visible in Inventorio preview)
- Vanilla preview: 176px wide. Inventorio preview: 198px wide (includes tool belt)
- Combined mode: toggle button shared position. Split mode: separate toggle positions per screen
- Sort button position is independent of toggle button mode
- Coordinate info displayed below: toggle button (yellow) and sort button (blue, Inventorio preview only)
- Drag to reposition, reset to restore defaults, Done to save
- Saves `combinedButtonMode`, per-screen toggle offsets, and sort button offset to config
- **1.21.1 rendering note:** `super.render()` triggers `renderBackground()` which applies a blur/dark overlay. Use `gui.fill(0, 0, width, height, 0xC0101010)` instead, and render widgets manually via `children()` iteration.

#### Block Mining Whitelist (v1.3.0)

A separate whitelist that checks **the block being mined**, not the held item. When the targeted block is in this whitelist, tool replacement is NOT triggered during mining.

**Whitelist entry formats:** Same as tool whitelist — exact block ID, `#tag`, `mod:*` wildcard.

**Config:** `blockMiningWhitelist` in `inventorio_sophisticated_fix-server.toml` under `block_mining_whitelist.blocks`.

**Implementation:** `BlockWhitelistUtil.isBlockWhitelisted(BlockState)` — checked in `PlayerInventoryExtraStuffMixin.getMiningSpeedMultiplier` after master switch, before item whitelist. Only affects mining, NOT attacks.

#### Keybindings (v1.3.0)

Six keybindings registered via platform-specific events:

| Default Key | Action | Config Key |
|-------------|--------|------------|
| `[` | Toggle held item in tool whitelist (add/remove) | `key.inventorio_sophisticated_fix.add_tool_to_whitelist` |
| `]` | Toggle targeted block in block whitelist (add/remove) | `key.inventorio_sophisticated_fix.add_block_to_whitelist` |
| (unbound) | Open tool whitelist config screen | `key.inventorio_sophisticated_fix.open_tool_whitelist_screen` |
| (unbound) | Open block whitelist config screen | `key.inventorio_sophisticated_fix.open_block_whitelist_screen` |
| (unbound) | Toggle tool replacement master switch | `key.inventorio_sophisticated_fix.toggle_master_switch` |
| (unbound) | Open main config screen | `key.inventorio_sophisticated_fix.open_config_screen` |
| `R` | Sort inventory (Inventorio screen only) | `key.inventorio_sophisticated_fix.sort_inventory` |

Category: `key.category.inventorio_sophisticated_fix`

**Implementation per platform:**
- **Forge/NeoForge:** `KeyBindings.java` — static `KeyMapping` fields, `register(RegisterKeyMappingsEvent)` on mod bus, `onClientTick` on Forge/NeoForge event bus
- **Fabric:** `KeyBindings.java` — same fields, `KeyBindingHelper.registerKeyBinding()` in `FabricClientMod`, `ClientTickEvents.END_CLIENT_TICK` for handling

Toggle behavior: if item/block is already in whitelist, pressing key removes it (red notification); otherwise adds it (green notification).

#### HUD Notification Overlay (v1.3.0)

Displays transient text notifications at the bottom of the screen (y = screenHeight - 75) with fade-out effect.

- Transparent background, color-coded text: green for add, red for remove, white for neutral
- 80-tick duration (~4 seconds), fade-out in last 20 ticks
- **Important:** Timer must be decremented in game-tick callbacks (20/s), NOT render-frame callbacks (60+/s). Render callbacks cause 3x faster countdown.
- Platform event wiring:
  - **Forge/NeoForge:** Timer in `TickEvent.ClientTickEvent` / `ClientTickEvent.Post`, render in `RenderGuiOverlayEvent.Post` / `RenderGuiEvent.Post`
  - **Fabric:** Timer in `ClientTickEvents.END_CLIENT_TICK`, render in `HudRenderCallback.EVENT`

#### Inventory Sorting (v1.4.0)

Sorts items in the Inventorio inventory screen by type, adapted from Quark's `SortingHandler.java`. Button and R key only work on the Inventorio screen — not vanilla inventory, not chests.

**What gets sorted:**
- Vanilla main inventory rows (slots 9-35, 3 rows of 9) — sorted as one group
- Deep Pockets extra rows (if enchantment active) — each group of 3 rows sorted independently

**What does NOT get sorted:** Hotbar, tool belt, utility belt, armor slots, 2×2 crafting grid

**Sorting algorithm (19 item types from Quark):**
Food → Torch → Pickaxe → Shovel → Axe → Sword → Generic Tool → Armor → Bow → Crossbow → Trident → Arrow → Potion → Tipped Arrow → Minecart → Rail → Dye → Any → Block

Within each type: type-specific comparator (tool tier speed, armor defense, food nutrition, enchantment power). Fallback: item registry ID → damage → count (desc) → hashCode → component hashCode.

Stacks are merged before sorting (partial stacks of the same item combined).

**Sort button:** 10×10 pixel button using Quark's `general_icons.png` sprite. Position configurable via drag-and-drop in "更改界面按钮位置" screen (default: 154, 68 relative to GUI origin). Tooltip on hover.

**R key:** Detected via GLFW polling in `containerTick()` injection (edge detection: triggers once per press). Only active when InventorioScreen is open.

**Networking (server-side sorting required for persistence):**

| Platform | Implementation |
|----------|---------------|
| Forge 1.20.1 | `SimpleChannel` — `SortNetworkHandler` + `SortInventoryMessage` |
| NeoForge 1.21.1 | `PayloadRegistrar` + `CustomPacketPayload` — `SortNetworkHandler` |
| Fabric 1.20.1 | `ClientPlayNetworking.send(ResourceLocation, FriendlyByteBuf)` — `SortNetworkHandler` |
| Fabric 1.21.1 | `PayloadTypeRegistry.playC2S().register()` + `ClientPlayNetworking.send(CustomPacketPayload)` |

Server performs the actual sort; Minecraft's vanilla inventory sync propagates changes to client.

**Key implementation files:**
- `SortingHandler.java` — Sort algorithm (shared across all versions, adapted per platform for 1.21 API changes)
- `SortNetworkHandler.java` — Platform-specific networking (not present in Forge 1.20.1, which uses `SortInventoryMessage.java`)
- `SortInventoryMessage.java` — Forge 1.20.1 only (SimpleChannel message)
- `InventorySortMixin.java` — Client-side UI: draws sort button in `renderBg`, handles clicks in `mouseClicked`, checks R key in `containerTick`

### Config System (Platform-Specific)

| Platform | Config Type | File |
|----------|-----------|------|
| Forge 1.20.1 | `ForgeConfigSpec` (TOML) | `inventorio_sophisticated_fix-server.toml` |
| NeoForge 1.21.1 | `ModConfigSpec` (TOML) | `inventorio_sophisticated_fix-server.toml` |
| Fabric 1.20.1 | Manual JSON (JsonObject) | `config/inventorio_sophisticated_fix.json` |
| Fabric 1.21.1 | Gson singleton (JSON) | `config/inventorio_sophisticated_fix.json` |

**Gson pitfall (Fabric 1.21.1):** Must use `excludeFieldsWithModifiers(Modifier.TRANSIENT, Modifier.STATIC)` — without `Modifier.STATIC`, Gson tries to serialize `ThreadLocal` internals on Java 21, causing `JsonIOException`.

### Mod Menu Integration (Fabric)

Both Fabric versions include `ModMenuApiImpl.java` implementing `com.terraformersmc.modmenu.api.ModMenuApi`:
- Registered as `"modmenu"` entrypoint in `fabric.mod.json`
- `modCompileOnly` dependency on ModMenu (not bundled — optional at runtime)
- ModMenu 7.2.2 for Fabric 1.20.1, ModMenu 11.0.4 for Fabric 1.21.1

### Source Structure

All four versions share the same Java package `com.fix.inventoriosophisticatedfix` with platform-specific entry points:

```
InventorioExtra-{version}/
  build.gradle
  gradle.properties
  settings.gradle
  libs/                          # Inventorio JAR (modCompileOnly for Fabric)
  src/main/java/com/fix/inventoriosophisticatedfix/
    # Entry points (platform-specific):
    InventorioSophisticatedFix.java    # Forge/NeoForge: @Mod constructor
    FabricMod.java                     # Fabric: ModInitializer
    FabricClientMod.java               # Fabric: ClientModInitializer
    ModMenuApiImpl.java                # Fabric: ModMenu integration (optional)
    # Common screens:
    MainMenuScreen.java                # Main settings menu
    ButtonRepositionScreen.java        # Drag-and-drop button reposition
    ConfigScreen.java                  # Tool whitelist editor + picker screens
    BlockConfigScreen.java             # Block whitelist editor + picker screens
    # Logic:
    ForgeTickHandler.java              # Tick handler (displayTool clearing)
    WhitelistUtil.java                 # Tool whitelist matching (items)
    BlockWhitelistUtil.java            # Block whitelist matching (blocks)
    NameUtil.java                      # Item/block name lookup
    ModConfig.java                     # Config (platform-specific implementation)
    KeyBindings.java                   # 7 keybindings (6 original + sort)
    NotificationOverlay.java           # HUD text notification
    SortingHandler.java                # Inventory sorting algorithm (from Quark)
    SortNetworkHandler.java            # Networking: client→server sort request (NeoForge/Fabric)
    SortInventoryMessage.java          # Networking: Forge 1.20.1 SimpleChannel message
    mixin/
      FeedingUpgradeWrapperMixin.java          # Auto-feeding fix (Forge/NeoForge only)
      PlayerInventoryExtraStuffMixin.java      # Tool replacement control
      InventorioRepositionMixin.java           # Toggle button repositioning
      InventorySortMixin.java                  # Sort button UI + click/key handling (client only)
  src/main/resources/
    # Forge/NeoForge: inventoriosophisticatedfix.mixins.json / inventorio_sophisticated_fix.mixins.json
    # Fabric: inventorio_sophisticated_fix.mixins.json
    # Forge: META-INF/mods.toml
    # NeoForge: META-INF/neoforge.mods.toml
    # Fabric: fabric.mod.json
    assets/inventorio_sophisticated_fix/lang/
      en_us.json / zh_cn.json
```

### Mixin Differences by Platform

| Mixin | Forge/NeoForge | Fabric |
|-------|---------------|--------|
| `FeedingUpgradeWrapperMixin` | ✓ (SRG/intermediary target) | ✗ Removed (SophisticatedCore unavailable) |
| `PlayerInventoryExtraStuffMixin` | `targets="..."` + `remap=false` | `value=Class.class` extends `PlayerInventoryHandFeatures` |
| `InventorioRepositionMixin` | `targets="..."` + SRG name `m_7286_` | `value=Class.class` extends `AbstractContainerScreen`, uses `@Shadow` |
| `InventorySortMixin` | `targets="..."` + SRG names `m_7286_`, `m_6375_`, `m_181908_` | `method="renderBg"/"mouseClicked"/"containerTick"` with `remap=true` |

**Fabric mixin hierarchy requirement:** When using `value=ClassName.class`, the mixin class must extend a class in the target's hierarchy (not `Object`). Use `@Shadow` for fields instead of reflection where possible.

**Fabric `modCompileOnly`:** The Inventorio JAR uses intermediary names. `modCompileOnly` (not `compileOnly`) lets Loom remap it to Mojang mappings for compilation. The JAR must be built with a compatible Loom version (Loom 1.7 for 1.20.1, Loom 1.13 for 1.21.1).

### Mixin Targets (External Classes)

| Mixin | Target Class | Interaction |
|-------|-------------|-------------|
| `FeedingUpgradeWrapperMixin` | `net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper` | `@Redirect` on `getMainHandItem()` |
| `PlayerInventoryExtraStuffMixin` | `de.rubixdev.inventorio.player.inventory.PlayerInventoryExtraStuff` | `@Inject` at HEAD of `getMiningSpeedMultiplier` and `prePlayerAttack` |
| `InventorioRepositionMixin` | `de.rubixdev.inventorio.client.ui.InventorioScreen` | `@Inject` at RETURN of `addToggleButton` (static) and `drawBackground`/`m_7286_` (instance) |
| `InventorySortMixin` | `de.rubixdev.inventorio.client.ui.InventorioScreen` | `@Inject` in `renderBg`/`m_7286_` (draw button), `mouseClicked`/`m_6375_` (click handling), `containerTick`/`m_181908_` (R key via GLFW) |

### Reflection Targets (in ForgeTickHandler)

- `PlayerInventoryAddon.getInventoryAddon(player)` — tries `de.rubixdev.inventorio.player` then `me.lizardofoz.inventorio.player`
- `PlayerInventoryAddon.getDisplayTool()` / `setDisplayTool()` — searched up class hierarchy
- Reading raw main hand item: `player.getInventory().getItem(player.getInventory().selected)` — no reflection needed

### Inventorio Toggle Button Texture Reference

The toggle button sprite is part of Inventorio's texture atlas (`inventorio:textures/gui/player_inventory.png`, 256×256):

| Constant | Value | Description |
|----------|-------|-------------|
| `CANVAS_TOGGLE_BUTTON_ON` | (243, 114) | UV origin for ON state (shown on InventorioScreen) |
| `CANVAS_TOGGLE_BUTTON_OFF` | (243, 120) | UV origin for OFF state (shown on vanilla InventoryScreen) |
| `CANVAS_TOGGLE_BUTTON_HOVER_SHIFT` | 12 | Vertical pixel shift for hover state |
| `GUI_TOGGLE_BUTTON_OFFSET` | (-19, 5, 13, 6) | Position offset (x, y, w, h) from background right edge |

Sprite size: 13×6 pixels. Hover variant: UV y += 12.

**Inventorio inventory background layout (same texture):**
- `GUI_INVENTORY_TOP` = (0, 0, 198, 79) — top part, 198px wide (includes tool belt area)
- `GUI_INVENTORY_MAIN` = (0, 79+, 198, 87) — main rows
- `CANVAS_TOOL_BELT_UI_EXTENSION` = (198, 0, 27, 166) — tool belt column extension
- `GUI_TOOL_BELT_UI_EXTENSION` = (191, 0) — drawn at x=191 on screen

---

## Forge 1.20.1 API Reference (Mojang Mappings)

Forge 1.20.1 uses **official Mojang mappings**. The class/method names are NOT the same as Fabric/Yarn or old SRG names. This caused multiple compilation failures during development.

### Class Name Differences

| Concept | Fabric/Yarn | Forge 1.20.1 (Mojang) | Old SRG |
|---------|-------------|----------------------|---------|
| Player inventory class | `net.minecraft.entity.player.PlayerInventory` | **`net.minecraft.world.entity.player.Inventory`** | `net.minecraft.world.entity.player.Inventory` |
| Player class | `net.minecraft.entity.player.PlayerEntity` | `net.minecraft.world.entity.player.Player` | `net.minecraft.world.entity.player.Player` |

**`PlayerInventory` does not exist in Forge 1.20.1.** The class is called `Inventory`.

### Field/Method Name Differences (on `Inventory`)

| Concept | Fabric/Yarn | Forge 1.20.1 (Mojang) | SRG |
|---------|-------------|----------------------|-----|
| Selected slot index | `selectedSlot` | **`selected`** | `f_35977_` |
| Get item at slot | `getStack(int)` | **`getItem(int)`** | `m_8020_` |
| Get selected item | `getMainHandStack()` | **`getSelected()`** | `m_36056_()` |
| Main inventory list | `main` | **`items`** | `f_35974_` |

### How to Verify Class/Method Names

The mapped Forge JAR used for compilation is at:
```
~/.gradle/caches/forge_gradle/minecraft_user_repo/net/minecraftforge/forge/1.20.1-47.2.0_mapped_official_1.20.1/forge-1.20.1-47.2.0_mapped_official_1.20.1.jar
```

Use `javap` to inspect:
```bash
javap -p -cp "<path-to-mapped-jar>" net.minecraft.world.entity.player.Inventory
```

---

## Build & Development

### Building Inventorio

```bash
cd Inventorio-1.20
./gradlew build                  # Both platforms
./gradlew :forge:build           # Forge only
./gradlew :fabric:build          # Fabric only
```

Output: `forge/build/libs/` and `fabric/build/libs/`

### Building Inventorio Extras (InventorioSophisticatedFix)

**Prerequisites:** Place the SophisticatedCore JAR into `InventorioSophisticatedFix/libs/` (download from CurseForge). Currently the `libs/` directory is empty — the build works without it because the fix mod accesses SophisticatedCore via Mixin by string name (no compile dependency).

```bash
cd InventorioSophisticatedFix
./gradlew build
```

Output: `build/libs/InventorioExtra-1.4.0.jar`
Reobfuscated JAR: `build/reobfJar/output.jar` (for distribution — this is what goes into Minecraft's `mods/` folder)

### Building (per platform)

```bash
# Forge 1.20.1
cd InventorioExtra-1.20-forge && ./gradlew build

# NeoForge 1.21.1 (requires Java 21)
cd InventorioExtra-1.21.1-neoforge && JAVA_HOME="/path/to/jdk-21" ./gradlew build

# Fabric 1.20.1
cd InventorioExtra-1.20.1-fabric && ./gradlew build

# Fabric 1.21.1 (requires Java 21 + Gradle 8.14+)
cd InventorioExtra-1.21.1-fabric && JAVA_HOME="/path/to/jdk-21" ./gradlew build
```

### Build Pitfalls (Lessons Learned)

These are compilation errors encountered during development. Documenting them to avoid repeating the same debugging cycle.

#### 1. `PlayerInventory` does not exist

```
error: cannot find symbol: class PlayerInventory in package net.minecraft.world.entity.player
```

**Cause:** Using Fabric/Yarn class name `PlayerInventory` in a Forge mod.  
**Fix:** Use `net.minecraft.world.entity.player.Inventory` instead.  
**Verify:** `javap -p -cp <mapped-jar> net.minecraft.world.entity.player.Inventory`

#### 2. `getStack(int)` does not exist on `Inventory`

```
error: cannot find symbol: method getStack(int) in Inventory
```

**Cause:** Using Fabric/Yarn method name `getStack()` in a Forge mod.  
**Fix:** Use `getItem(int)` instead. This is the Mojang mapping for `SimpleContainer.getItem()`.  
**Verify:** `javap -p -cp <mapped-jar> net.minecraft.world.entity.player.Inventory | grep getItem`

#### 3. Reflection with SRG names silently fails

Using `invClass.getField("f_35977_")` or `invClass.getField("selected")` via reflection may fail silently at runtime if the Forge environment remaps field names differently. The fallback to `player.getMainHandItem()` then returns Inventorio's `displayTool` instead of the raw item, breaking any whitelist/compat logic.

**Fix:** Don't use reflection for vanilla Minecraft classes. Use direct field/method access: `inv.getItem(inv.selected)`.

#### 4. Mixin `required: false` + `defaultRequire: 0` hides failures

The mixin config has `"required": false` and `"defaultRequire": 0`. If a mixin injection target is not found, it silently skips without any error. This makes debugging very difficult — always add log statements to verify your mixin is actually being applied.

#### 5. `@Shadow` cannot access inherited fields from parent classes

```
@Shadow field leftPos was not located in the target class de.rubixdev.inventorio.client.ui.InventorioScreen
```

**Cause:** `@Shadow` only resolves fields declared directly on the target class (`InventorioScreen`), not inherited fields from parent classes (`AbstractContainerScreen.leftPos`).  
**Fix:** Use Java reflection to access inherited fields. Cache `Field` objects for performance.

#### 6. SRG reobfuscation changes field access modifiers and order

The SRG reobfuscation step can change field access modifiers (e.g., `protected` → non-protected) and completely scramble field declaration order. This breaks:
- Reflection by field name (SRG renames `leftPos` → `f_97735_`)
- Reflection by field index/order (field order differs between dev and SRG environments)
- Reflection by access modifier (`protected int` filter may miss renamed fields)

**Fix:** Use a three-layer fallback for reflection:
1. Try by dev field name (`getDeclaredField("leftPos")`)
2. Try by known SRG name (`getDeclaredField("f_97735_")`)
3. Fall back to field-index among all non-static int fields (leftPos=7th, topPos=8th by source order)

**Verify SRG names:** Check `build/reobfJar/mappings.tsrg` for exact SRG field names.

#### 7. Mod event bus vs Forge event bus class registration crash

```
IllegalArgumentException: Method KeyBindings.onClientTick has @SubscribeEvent annotation,
but takes an argument that is not a subtype of IModBusEvent: TickEvent$ClientTickEvent
```

**Cause:** Registering a class on the **mod event bus** (`getModEventBus().register(Class)`) scans ALL `@SubscribeEvent` methods in that class. If the class contains handlers for both mod bus events (`RegisterKeyMappingsEvent`) and Forge bus events (`TickEvent.ClientTickEvent`), the mod bus rejects the Forge bus handlers.

**Fix:** Use `addListener(MethodReference)` on the mod event bus for individual mod bus handlers, and `register(Class)` on the Forge event bus for Forge bus handlers. Never register the same class on both buses.

#### 8. Keybinding translation keys: segment order matters

```
KeyMapping uses: "key.inventorio_sophisticated_fix.add_tool_to_whitelist"
Language file had: "inventorio_sophisticated_fix.key.add_tool_to_whitelist"  ← WRONG
Correct format:    "key.inventorio_sophisticated_fix.add_tool_to_whitelist"  ← CORRECT
```

**Cause:** The `KeyMapping` constructor's `name` parameter IS the translation key. The format is `key.<modid>.<keyname>`, NOT `<modid>.key.<keyname>`. The `key.` prefix comes first.

**Fix:** Always use `key.` prefix followed by mod ID: `"key.inventorio_sophisticated_fix.add_tool_to_whitelist"`. Same for category: `"key.category.inventorio_sophisticated_fix"`.

#### 9. SRG name for `init()` is `m_7856_`, NOT `m_96605_`

The correct SRG name for `Screen.init()` (no-arg, void) is `m_7856_`. Using the wrong name causes the Mixin injection to silently fail (`defaultRequire: 0`). Verified from `build/reobfJar/mappings.tsrg`.

**Key SRG names for InventorioScreen:**

| Method | SRG Name | Mojang Name |
|--------|----------|-------------|
| `init()` | `m_7856_` | `init` |
| `renderBg()` | `m_7286_` | `renderBg` / `drawBackground` |
| `mouseClicked()` | `m_6375_` | `mouseClicked` |
| `containerTick()` | `m_181908_` | `containerTick` / `handledScreenTick` |

**Verify:** `grep -A200 "^net/minecraft/client/gui/screens/Screen " build/reobfJar/mappings.tsrg | grep "init\|renderBg"`

#### 10. `mouseClicked` returns `boolean` — needs `CallbackInfoReturnable`

Mixin injection into `mouseClicked` must use `CallbackInfoReturnable<Boolean>`, not `CallbackInfo`. Using `CallbackInfo` causes `InvalidInjectionException: CallbackInfoReturnable is required!`.

#### 11. `ResourceLocation` constructor is private in 1.21.1

In Minecraft 1.21.1, `new ResourceLocation(namespace, path)` is private. Use `ResourceLocation.fromNamespaceAndPath(namespace, path)` instead. For single-string paths like `"textures/gui/container/inventory.png"`, split into `("minecraft", "textures/gui/container/inventory.png")`.

#### 12. 1.21.1 `renderBackground()` applies blur overlay

In Minecraft 1.21.1, `Screen.renderBackground()` applies a dark blur overlay. `super.render()` internally calls `renderBackground()`. This causes any texture drawn before `super.render()` to appear blurred/dimmed.

**Fix for config preview screens:** Replace `renderBackground()` with `gui.fill(0, 0, width, height, 0xC0101010)` (semi-transparent dark). Render widgets manually via `children()` iteration instead of calling `super.render()`.

**Note:** `renderBackground` cannot be overridden in 1.21.1 (method signature mismatch or final).

#### 13. Fabric networking API differences between 1.20.1 and 1.21.1

| API | Fabric 1.20.1 | Fabric 1.21.1 |
|-----|--------------|--------------|
| Register receiver | `ServerPlayNetworking.registerGlobalReceiver(ResourceLocation, handler)` | `PayloadTypeRegistry.playC2S().register(type, codec)` + `ServerPlayNetworking.registerGlobalReceiver(type, handler)` |
| Send packet | `ClientPlayNetworking.send(ResourceLocation, FriendlyByteBuf)` | `ClientPlayNetworking.send(CustomPacketPayload)` |
| Package | `net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking` | Same |
| Payload class | Not needed | Must implement `CustomPacketPayload` with `Type` and `StreamCodec` |

#### 14. `SortingHandler` needs per-platform adaptation for 1.21

1.21 broke several APIs used in the sorting algorithm:
- `ItemStack.isSameItemSameTags` → `ItemStack.isSameItemSameComponents`
- `PotionUtils` class removed → `PotionContents` (different API)
- `ItemStack.hasTag()`/`getTag()` → replaced by components
- `EnchantmentHelper.getEnchantments()` → `EnchantmentHelper.getEnchantmentsForCrafting()` (may need reflection)
- `ArmorItem.getMaterial().getDefenseForType()` → removed
- `FoodProperties.getNutrition()` → accessor changed
- `ItemStack::isEdible` method reference may not compile → use lambda

**Strategy for 1.21 SortingHandler:** Simplify by removing potion-specific comparators, using `FALLBACK_COMPARATOR` for food/potion types, and wrapping enchantment access in try-catch with reflection.

### Runtime Dependencies

Both mods require Java 17.

**Inventorio (Forge):** Forge 47+, Kotlin for Forge, Cloth Config
**Inventorio (Fabric):** Fabric Loader, Fabric API, Fabric Language Kotlin, Cloth Config
**InventorioSophisticatedFix (Inventorio Extras):** Forge 47+. No hard dependency on Inventorio or SophisticatedCore (safe to install without them).

**Version compatibility:** 1.20.1 mods only work on 1.20 and 1.20.1. NOT compatible with 1.20.2+ (breaking changes in Minecraft code). The `mods.toml` `versionRange` should be `[1.20,1.20.2)` not `[1.20.1,1.21)`.

---

## Key Files Quick Reference

### Inventorio (`Inventorio-1.20/`)

| File | Path |
|------|------|
| Root build | `build.gradle` |
| Properties | `gradle.properties` |
| Public API | `common/src/main/java/me/lizardofoz/inventorio/api/InventorioAPI.java` |
| Player addon | `common/src/main/kotlin/me/lizardofoz/inventorio/player/PlayerInventoryAddon.kt` |
| Inventory extension | `common/src/main/kotlin/me/lizardofoz/inventorio/player/inventory/PlayerInventoryExtension.kt` |
| Hand features | `common/src/main/kotlin/me/lizardofoz/inventorio/player/inventory/PlayerInventoryHandFeatures.kt` |
| Auto-tool logic | `common/src/main/kotlin/me/lizardofoz/inventorio/player/inventory/PlayerInventoryExtraStuff.kt` |
| Screen handler | `common/src/main/kotlin/me/lizardofoz/inventorio/player/InventorioScreenHandler.kt` |
| Inventory screen | `common/src/main/kotlin/me/lizardofoz/inventorio/client/ui/InventorioScreen.kt` |
| HUD renderer | `common/src/main/kotlin/me/lizardofoz/inventorio/client/ui/HotbarHUDRenderer.kt` |
| Global settings | `common/src/main/kotlin/me/lizardofoz/inventorio/config/GlobalSettings.kt` |
| Player settings | `common/src/main/kotlin/me/lizardofoz/inventorio/config/PlayerSettings.kt` |
| Mixin plugin | `common/src/main/java/me/lizardofoz/inventorio/mixin/InventorioMixinPlugin.java` |
| Mixin config | `common/src/main/resources/inventorio.mixins.json` |
| Networking interface | `common/src/main/kotlin/me/lizardofoz/inventorio/packet/InventorioNetworking.kt` |
| Forge entry | `forge/src/main/kotlin/me/lizardofoz/inventorio/InventorioForge.kt` |
| Fabric entry | `fabric/src/main/kotlin/me/lizardofoz/inventorio/InventorioFabric.kt` |
| Constants | `common/src/main/kotlin/me/lizardofoz/inventorio/util/GeneralConstants.kt` |
| Enchantment | `common/src/main/kotlin/me/lizardofoz/inventorio/enchantment/DeepPocketsEnchantment.kt` |

### Inventorio Extras (`InventorioExtra-{version}/`)

| File | Path |
|------|------|
| Build config | `build.gradle` |
| Properties | `gradle.properties` |
| Entry point (Forge/NeoForge) | `src/main/java/com/fix/inventoriosophisticatedfix/InventorioSophisticatedFix.java` |
| Entry point (Fabric common) | `src/main/java/com/fix/inventoriosophisticatedfix/FabricMod.java` |
| Entry point (Fabric client) | `src/main/java/com/fix/inventoriosophisticatedfix/FabricClientMod.java` |
| Feeding fix mixin | `src/main/java/com/fix/inventoriosophisticatedfix/mixin/FeedingUpgradeWrapperMixin.java` |
| Tool swap fix mixin | `src/main/java/com/fix/inventoriosophisticatedfix/mixin/PlayerInventoryExtraStuffMixin.java` |
| Toggle button reposition mixin | `src/main/java/com/fix/inventoriosophisticatedfix/mixin/InventorioRepositionMixin.java` |
| Sort button mixin | `src/main/java/com/fix/inventoriosophisticatedfix/mixin/InventorySortMixin.java` |
| Sort algorithm | `src/main/java/com/fix/inventoriosophisticatedfix/SortingHandler.java` |
| Sort networking (Forge) | `src/main/java/com/fix/inventoriosophisticatedfix/SortNetworkHandler.java` |
| Sort networking (NeoForge/Fabric) | `src/main/java/com/fix/inventoriosophisticatedfix/SortNetworkHandler.java` |
| Sort message (Forge 1.20.1) | `src/main/java/com/fix/inventoriosophisticatedfix/SortInventoryMessage.java` |
| Tick handler | `src/main/java/com/fix/inventoriosophisticatedfix/ForgeTickHandler.java` |
| Tool whitelist logic | `src/main/java/com/fix/inventoriosophisticatedfix/WhitelistUtil.java` |
| Block whitelist logic | `src/main/java/com/fix/inventoriosophisticatedfix/BlockWhitelistUtil.java` |
| Config | `src/main/java/com/fix/inventoriosophisticatedfix/ModConfig.java` |
| Tool whitelist GUI | `src/main/java/com/fix/inventoriosophisticatedfix/ConfigScreen.java` |
| Block whitelist GUI | `src/main/java/com/fix/inventoriosophisticatedfix/BlockConfigScreen.java` |
| Keybindings | `src/main/java/com/fix/inventoriosophisticatedfix/KeyBindings.java` |
| HUD notifications | `src/main/java/com/fix/inventoriosophisticatedfix/NotificationOverlay.java` |
| Main menu GUI | `src/main/java/com/fix/inventoriosophisticatedfix/MainMenuScreen.java` |
| Button reposition GUI | `src/main/java/com/fix/inventoriosophisticatedfix/ButtonRepositionScreen.java` |
| Name utilities | `src/main/java/com/fix/inventoriosophisticatedfix/NameUtil.java` |
| Sort button texture | `src/main/resources/assets/inventorio_sophisticated_fix/textures/gui/sort_button.png` |
| Sort button hover texture | `src/main/resources/assets/inventorio_sophisticated_fix/textures/gui/sort_button_hover.png` |
| Mod icon | `src/main/resources/assets/inventorio_sophisticated_fix/icon.png` |
| Mixin config | `src/main/resources/inventoriosophisticatedfix.mixins.json` (Forge) / `inventorio_sophisticated_fix.mixins.json` (NeoForge/Fabric) |
| Mod descriptor | `src/main/resources/META-INF/mods.toml` (Forge) / `neoforge.mods.toml` (NeoForge) / `fabric.mod.json` (Fabric) |

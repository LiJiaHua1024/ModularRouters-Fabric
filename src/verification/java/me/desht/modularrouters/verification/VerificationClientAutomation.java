package me.desht.modularrouters.verification;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.client.gui.ModularRouterScreen;
import me.desht.modularrouters.client.gui.filter.BulkItemFilterScreen;
import me.desht.modularrouters.client.gui.filter.RegexFilterScreen;
import me.desht.modularrouters.client.gui.module.BreakerModuleScreen;
import me.desht.modularrouters.client.gui.module.EnergyDistributorModuleScreen;
import me.desht.modularrouters.client.gui.module.FluidModuleScreen;
import me.desht.modularrouters.client.gui.module.ModuleScreen;
import me.desht.modularrouters.client.gui.module.VacuumModuleScreen;
import me.desht.modularrouters.client.gui.widgets.textfield.IntegerTextField;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.Range;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** End-to-end in-world client verification; inert unless explicitly enabled by system property. */
public final class VerificationClientAutomation {
    public static final String PROPERTY = "modularrouters.verify.client";
    public static final String TITLE_PROPERTY = "modularrouters.verify.clientTitle";
    private static final Path ROOT_DIR = FabricLoader.getInstance().getGameDir().getParent();
    private static final Path STATUS_FILE = ROOT_DIR.resolve("verification").resolve("client_automation_status.txt");
    private static final Path SHOT_DIR = ROOT_DIR.resolve("verification").resolve("screenshots");

    private static int phase = -1;
    private static int ticks;
    private static boolean finished;
    private static boolean failed;
    private static boolean titleStopRequested;
    private static boolean captureInitiated;
    private static int captureSettleTicks;
    private static boolean emiActivated;
    private static int extruderEditStart = -1;

    private VerificationClientAutomation() {
    }

    public static boolean enabled() {
        return Boolean.getBoolean(PROPERTY) || Boolean.getBoolean(TITLE_PROPERTY);
    }

    public static void register() {
        if (!enabled()) return;
        if (Boolean.getBoolean(TITLE_PROPERTY) && !Boolean.getBoolean(PROPERTY)) {
            ClientTickEvents.END_CLIENT_TICK.register(mc -> {
                if (!titleStopRequested && mc.screen instanceof TitleScreen) {
                    titleStopRequested = true;
                    ModularRouters.LOGGER.info("[MR_VERIFY] client title reached");
                    mc.stop();
                }
            });
            return;
        }
        ClientTickEvents.END_CLIENT_TICK.register(VerificationClientAutomation::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] client play join"));
    }

    private static void tick(Minecraft mc) {
        if (finished || failed) return;
        ticks++;
        try {
            if (phase == -1) {
                connect(mc);
            } else if (phase == 0) {
                waitForWorld(mc);
            } else {
                runWorldVerification(mc);
            }
        } catch (Throwable t) {
            fail(mc, t.toString());
        }
    }

    private static void connect(Minecraft mc) {
        if (mc.screen instanceof TitleScreen) {
            ServerAddress address = ServerAddress.parseString("127.0.0.1:25565");
            ServerData data = new ServerData("ModularRoutersVerify", "127.0.0.1:25565", ServerData.Type.OTHER);
            ConnectScreen.startConnecting(mc.screen, mc, address, data, false, null);
            advance(0);
        }
        timeout(6000, "title screen did not load");
    }

    private static void waitForWorld(Minecraft mc) {
        if (mc.screen instanceof DisconnectedScreen disconnected) {
            throw new IllegalStateException("disconnected while joining: " + disconnectReason(disconnected));
        }
        if (mc.player != null && mc.level != null && mc.gameMode != null && mc.screen == null && ticks > 100) {
            verifyIntegerTextField(mc);
            advance(1);
        }
        timeout(3600, "client world did not load; current screen=" + (mc.screen == null ? "<none>" : mc.screen.getClass().getName()));
    }

    private static void runWorldVerification(Minecraft mc) {
        switch (phase) {
            case 1 -> openRouter(mc);
            case 2 -> interactRouter(mc);
            case 3 -> openModule(mc, 0, ModuleScreen.class, 4);
            case 4 -> interactSender(mc);
            case 5 -> openSenderSubFilter(mc, 1, BulkItemFilterScreen.class, 6);
            case 6 -> interactBulkFilter(mc);
            case 7 -> openSenderSubFilter(mc, 0, RegexFilterScreen.class, 8);
            case 8 -> interactRegex(mc);
            case 9 -> closeModuleToRouter(mc, 10);
            case 10 -> openModule(mc, 1, FluidModuleScreen.class, 11);
            case 11 -> interactFluid(mc);
            case 12 -> openModule(mc, 2, EnergyDistributorModuleScreen.class, 13);
            case 13 -> captureThenEscape(mc, "module_energy.png", 14);
            case 14 -> openModule(mc, 3, BreakerModuleScreen.class, 15);
            case 15 -> interactBreaker(mc);
            case 16 -> openModule(mc, 4, ModuleScreen.class, 17);
            case 17 -> interactExtruder(mc);
            case 18 -> openModule(mc, 5, VacuumModuleScreen.class, 19);
            case 19 -> interactVacuum(mc);
            case 20 -> closeRouterToWorld(mc);
            case 21 -> captureWorld(mc, "world_camo_stone_glass.png", 22);
            case 22 -> captureWorld(mc, "world_beam_extruder.png", 23);
            case 23 -> captureJade(mc);
            case 24 -> {
                if (FabricLoader.getInstance().isModLoaded("emi")) {
                    verifyEmi(mc);
                } else {
                    advance(25);
                }
            }
            case 25 -> {
                if (FabricLoader.getInstance().isModLoaded("patchouli")) {
                    verifyPatchouli(mc);
                } else {
                    advance(26);
                }
            }
            case 26 -> finish(mc, "OK");
        }
        if (phase > 0) timeout(1200, "verification phase timed out: " + phase + " screen=" + (mc.screen == null ? "<none>" : mc.screen.getClass().getName()));
    }

    private static void verifyIntegerTextField(Minecraft mc) {
        IntegerTextField field = new IntegerTextField(mc.font, 0, 0, 20, 12, Range.of(0, Integer.MAX_VALUE));
        field.insertText("999999999999999999999999");
        if (!field.getValue().isEmpty()) {
            throw new IllegalStateException("out-of-range integer text was accepted: " + field.getValue());
        }
        field.insertText(Integer.toString(Integer.MAX_VALUE));
        field.keyPressed(GLFW.GLFW_KEY_UP, 0, 0);
        if (!Integer.toString(Integer.MAX_VALUE).equals(field.getValue())) {
            throw new IllegalStateException("integer adjustment overflowed: " + field.getValue());
        }
        ModularRouters.LOGGER.info("[MR_VERIFY] integerTextFieldMalformedAndOverflowInputSafe: PASS");
    }

    private static void openRouter(Minecraft mc) {
        if (ticks == 1 || ticks % 20 == 0) {
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(VerificationServerSetup.ROUTER_POS), Direction.SOUTH, VerificationServerSetup.ROUTER_POS, false);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        }
        if (mc.screen instanceof ModularRouterScreen) advance(2);
    }

    private static void interactRouter(Minecraft mc) {
        if (!(mc.screen instanceof ModularRouterScreen screen)) return;
        if (ticks == 2 || ticks == 4) clickWidget(screen, 152, 10, 16, 16, 0); // ALWAYS -> LOW -> HIGH
        if (ticks == 7) clickSlot(screen, 0, 0);                       // pick up energy upgrade
        if (ticks == 10) clickSlot(screen, 46, 0);                     // router upgrade slot 0
        if (ticks >= 15 && capture(mc, "router_main_after_edit.png", 8)) advance(3);
    }

    private static void openModule(Minecraft mc, int moduleSlot, Class<? extends ModuleScreen> screenClass, int next) {
        if (mc.screen instanceof ModularRouterScreen routerScreen) {
            if (ticks == 1 || ticks % 20 == 0) clickSlot(routerScreen, 37 + moduleSlot, 2);
            timeout(200, "still in router GUI opening module slot " + moduleSlot);
            return;
        }
        if (screenClass.isInstance(mc.screen) && (screenClass != ModuleScreen.class || mc.screen.getClass() == ModuleScreen.class)) {
            ModuleScreen module = (ModuleScreen) mc.screen;
            if (module.getMenu().getLocator().routerSlot() == moduleSlot) advance(next);
            return;
        }
        if (mc.screen instanceof ModuleScreen && (ticks == 1 || ticks % 20 == 0)) {
            pressEscape(mc);
        }
    }

    private static void interactSender(Minecraft mc) {
        if (!(mc.screen instanceof ModuleScreen screen)) return;
        if (ticks == 2) clickWidget(screen, 7, 75, 16, 16, 0);          // whitelist
        if (ticks == 5 || ticks == 7) clickWidget(screen, 170, 93, 16, 16, 0); // ALWAYS -> LOW -> HIGH
        if (ticks == 8) clickWidget(screen, 25, 93, 16, 16, 0);       // match item tags (not components)
        if (ticks == 10) clickSlot(screen, 41, 0);                      // hotbar bulk filter
        if (ticks == 13) clickSlot(screen, 1, 0);                       // ghost filter slot 1
        if (ticks == 16) clickSlot(screen, 41, 0);                      // restore carried item
        if (ticks == 18 && FabricLoader.getInstance().isModLoaded("emi")) {
            testEmiGhostDrop(screen, 2, net.minecraft.world.item.Items.GOLD_INGOT);
            ModularRouters.LOGGER.info("[MR_VERIFY] emiModuleFilterGhostDrop: PASS");
        } else if (ticks == 18 && FabricLoader.getInstance().isModLoaded("jei")) {
            testJeiGhostDrop(screen, 2, net.minecraft.world.item.Items.GOLD_INGOT);
            ModularRouters.LOGGER.info("[MR_VERIFY] jeiModuleFilterGhostDrop: PASS");
        }
        if (ticks >= 22 && capture(mc, "module_sender_after_edit.png", 8)) advance(5);
    }

    private static void openSenderSubFilter(Minecraft mc, int filterSlot, Class<?> screenClass, int next) {
        if (mc.screen instanceof ModuleScreen screen) {
            if (ticks == 1 || ticks % 20 == 0) clickSlot(screen, filterSlot, 2);
            timeout(240, "filter GUI did not open from sender slot " + filterSlot + "; current=" + mc.screen.getClass().getName());
        } else if (screenClass.isInstance(mc.screen)) {
            advance(next);
        }
    }

    private static void interactBulkFilter(Minecraft mc) {
        if (!(mc.screen instanceof BulkItemFilterScreen screen)) return;
        if (ticks == 2 && FabricLoader.getInstance().isModLoaded("emi")) {
            testEmiGhostDrop(screen, 0, net.minecraft.world.item.Items.IRON_INGOT);
            ModularRouters.LOGGER.info("[MR_VERIFY] emiBulkFilterGhostDrop: PASS");
        } else if (ticks == 2 && FabricLoader.getInstance().isModLoaded("jei")) {
            testJeiGhostDrop(screen, 0, net.minecraft.world.item.Items.IRON_INGOT);
            ModularRouters.LOGGER.info("[MR_VERIFY] jeiBulkFilterGhostDrop: PASS");
        }
        if (ticks >= 6 && capture(mc, "filter_bulk.png", 8)) {
            pressEscape(mc);
            advance(7);
        }
    }

    private static void testEmiGhostDrop(AbstractContainerScreen<?> screen, int filterSlotIndex, net.minecraft.world.item.Item item) {
        try {
            Slot slot = screen.getMenu().slots.get(filterSlotIndex);
            Class<?> emiStackClass = Class.forName("dev.emi.emi.api.stack.EmiStack");
            Class<?> emiIngredientClass = Class.forName("dev.emi.emi.api.stack.EmiIngredient");
            Object emiStack = emiStackClass.getMethod("of", net.minecraft.world.item.ItemStack.class)
                    .invoke(null, new net.minecraft.world.item.ItemStack(item));
            Class<?> handlersClass = Class.forName("dev.emi.emi.registry.EmiDragDropHandlers");
            boolean handled = (Boolean) handlersClass
                    .getMethod("dropStack", net.minecraft.client.gui.screens.Screen.class, emiIngredientClass, int.class, int.class)
                    .invoke(null, screen, emiStack, left(screen) + slot.x + 8, top(screen) + slot.y + 8);
            if (!handled) {
                throw new IllegalStateException("EMI drag-drop handler rejected drop on " + screen.getClass().getSimpleName() + " slot " + filterSlotIndex);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to invoke EMI drag-drop handler", e);
        }
    }

    private static void testJeiGhostDrop(AbstractContainerScreen<?> screen, int filterSlotIndex, net.minecraft.world.item.Item item) {
        try {
            Class<?> ghostClass = screen instanceof ModuleScreen
                    ? Class.forName("me.desht.modularrouters.integration.jei.ModuleScreenGhost")
                    : Class.forName("me.desht.modularrouters.integration.jei.BulkFilterScreenGhost");
            var ctor = ghostClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            Object handler = ctor.newInstance();
            Class<?> handlerIface = Class.forName("mezz.jei.api.gui.handlers.IGhostIngredientHandler");
            Class<?> targetIface = Class.forName("mezz.jei.api.gui.handlers.IGhostIngredientHandler$Target");
            Class<?> vanillaTypes = Class.forName("mezz.jei.api.constants.VanillaTypes");
            Object itemStackType = vanillaTypes.getField("ITEM_STACK").get(null);
            Class<?> typedIngredientClass = Class.forName("mezz.jei.api.ingredients.ITypedIngredient");
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item);
            Object typed = java.lang.reflect.Proxy.newProxyInstance(
                    typedIngredientClass.getClassLoader(),
                    new Class<?>[]{typedIngredientClass},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getType" -> itemStackType;
                        case "getIngredient" -> stack;
                        case "getItemStack" -> java.util.Optional.of(stack);
                        default -> null;
                    });
            List<?> targets = (List<?>) handlerIface
                    .getMethod("getTargetsTyped", net.minecraft.client.gui.screens.Screen.class, typedIngredientClass, boolean.class)
                    .invoke(handler, screen, typed, true);
            Slot slot = screen.getMenu().slots.get(filterSlotIndex);
            int expectedX = left(screen) + slot.x;
            int expectedY = top(screen) + slot.y;
            Object matched = null;
            Method getArea = targetIface.getMethod("getArea");
            for (Object target : targets) {
                net.minecraft.client.renderer.Rect2i area = (net.minecraft.client.renderer.Rect2i) getArea.invoke(target);
                if (area.getX() == expectedX && area.getY() == expectedY) {
                    matched = target;
                    break;
                }
            }
            if (matched == null) {
                throw new IllegalStateException("JEI ghost target not found for " + screen.getClass().getSimpleName() + " slot " + filterSlotIndex);
            }
            targetIface.getMethod("accept", Object.class).invoke(matched, stack);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to invoke JEI ghost handler: " + e, e);
        }
    }

    private static void captureThenEscape(Minecraft mc, String file, int next) {
        if (capture(mc, file, 8)) {
            pressEscape(mc);
            advance(next);
        }
    }

    private static void interactRegex(Minecraft mc) {
        if (!(mc.screen instanceof RegexFilterScreen screen)) return;
        int xPos = (screen.width - 176) / 2;
        int yPos = (screen.height - 186) / 2;
        if (ticks == 1) clickRaw(screen, xPos + 15, yPos + 32, 0);
        if (ticks >= 3 && ticks < 3 + "^stone".length()) {
            screen.charTyped("^stone".charAt(ticks - 3), 0);
        }
        if (ticks == 10) screen.keyPressed(GLFW.GLFW_KEY_E, 0, 0); // must type in the focused editor, not close the filter GUI
        if (ticks == 12) screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
        if (ticks >= 22 && capture(mc, "filter_regex_after_edit.png", 8)) {
            ModularRouters.LOGGER.info("[MR_VERIFY] regexEditorInventoryKeyStaysOpen: PASS");
            pressEscape(mc);
            advance(9);
        }
    }

    private static void closeModuleToRouter(Minecraft mc, int next) {
        if (mc.screen instanceof ModuleScreen) {
            if (ticks == 1 || ticks % 20 == 0) pressEscape(mc);
        } else if (mc.screen instanceof ModularRouterScreen) {
            advance(next);
        }
    }

    private static void interactFluid(Minecraft mc) {
        if (!(mc.screen instanceof FluidModuleScreen screen)) return;
        if (ticks == 1) clickWidget(screen, 152, 23, 34, 12, 0);
        if (ticks == 2) screen.keyPressed(GLFW.GLFW_KEY_END, 0, 0);
        if (ticks >= 3 && ticks <= 10) screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
        if (ticks >= 12 && ticks < 15) screen.charTyped("500".charAt(ticks - 12), 0);
        if (ticks >= 21 && capture(mc, "module_fluid_500.png", 8)) {
            pressEscape(mc);
            advance(12);
        }
    }

    private static void interactBreaker(Minecraft mc) {
        if (!(mc.screen instanceof BreakerModuleScreen screen)) return;
        if (ticks == 1) clickWidget(screen, 147, 20, 20, 20, 0);
        if (ticks >= 8 && capture(mc, "module_breaker.png", 8)) {
            pressEscape(mc);
            advance(16);
        }
    }

    private static void interactExtruder(Minecraft mc) {
        if (!(mc.screen instanceof ModuleScreen screen) || mc.screen.getClass() != ModuleScreen.class) return;
        if (ticks == 1) clickWidget(screen, 7, 75, 16, 16, 0);
        if (extruderEditStart < 0 && ticks >= 8 && capture(mc, "module_extruder.png", 8)) {
            extruderEditStart = ticks + 1;
        }
        if (extruderEditStart >= 0) {
            if (ticks == extruderEditStart) clickWidget(screen, 166, 75, 20, 12, 0);
            if (ticks == extruderEditStart + 1) {
                screen.keyPressed(GLFW.GLFW_KEY_END, 0, 0);
                screen.keyPressed(GLFW.GLFW_KEY_BACKSPACE, 0, 0);
            }
            if (ticks == extruderEditStart + 2) screen.charTyped('3', 0);
            if (ticks == extruderEditStart + 3) {
                pressEscape(mc);
                advance(18);
            }
        }
    }

    private static void interactVacuum(Minecraft mc) {
        if (!(mc.screen instanceof VacuumModuleScreen)) return;
        if (ticks >= 8 && capture(mc, "module_vacuum.png", 8)) {
            ModularRouters.LOGGER.info("[MR_VERIFY] vacuumModuleGuiOpensWithoutNpe: PASS");
            pressEscape(mc);
            advance(20);
        }
    }

    private static void closeRouterToWorld(Minecraft mc) {
        if (mc.screen instanceof ModularRouterScreen) {
            if (ticks == 1 || ticks % 20 == 0) pressEscape(mc);
        } else if (mc.screen == null) {
            mc.player.setYRot(180.0f);
            mc.player.setXRot(14.0f);
            advance(21);
        }
    }

    private static void captureWorld(Minecraft mc, String file, int next) {
        if (mc.screen != null) return;
        mc.player.setYRot(180.0f);
        mc.player.setXRot(14.0f);
        if (mc.level != null && mc.level.getBlockEntity(VerificationServerSetup.ROUTER_POS) instanceof me.desht.modularrouters.block.tile.ModularRouterBlockEntity router) {
            ModularRouters.LOGGER.info("[MR_VERIFY] client beam count before {} capture: {}", file, router.beams.size());
        }
        if (capture(mc, file, 15)) advance(next);
    }

    private static void captureJade(Minecraft mc) {
        mc.player.setYRot(180.0f);
        mc.player.setXRot(17.0f);
        if (ticks > 10 && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = ((BlockHitResult) mc.hitResult).getBlockPos();
            ModularRouters.LOGGER.info("[MR_VERIFY] crosshair block before Jade capture: {}", pos);
        }
        if (capture(mc, "jade_router_hud.png", 20)) {
            if (FabricLoader.getInstance().isModLoaded("jade")) {
                try {
                    String tooltip = Files.readString(ROOT_DIR.resolve("verification").resolve("jade_router_tooltip.txt"), StandardCharsets.UTF_8);
                    if (!tooltip.contains("Modules:") || !tooltip.contains("Redstone Mode")) {
                        throw new IllegalStateException("Jade tooltip missing router module/redstone data: " + tooltip.replace('\n', '|'));
                    }
                    ModularRouters.LOGGER.info("[MR_VERIFY] jadeHudShowsRouterModuleAndRedstone: PASS");
                } catch (IOException e) {
                    throw new IllegalStateException("Jade tooltip callback did not capture router data", e);
                }
            }
            advance(24);
        }
    }

    private static void verifyEmi(Minecraft mc) {
        if (!(mc.screen instanceof InventoryScreen)) {
            if (ticks == 1) mc.setScreen(new InventoryScreen(mc.player));
            return;
        }
        if (ticks == 20 && !emiActivated) {
            emiActivated = activateEmiSearch();
            if (!emiActivated) throw new IllegalStateException("EMI search API unavailable");
        }
        if (emiActivated && ticks > 25 && ticks % 20 == 0) {
            int count = emiResultCount();
            ModularRouters.LOGGER.info("[MR_VERIFY] EMI modularrouters search result count: {}", count);
            if (count > 0 && capture(mc, "emi_search_modularrouters.png", 5)) {
                mc.player.closeContainer();
                advance(25);
            }
        }
    }

    private static void verifyPatchouli(Minecraft mc) {
        if (mc.screen == null) {
            if (ticks == 1 || ticks % 20 == 0) {
                mc.player.getInventory().selected = 2;
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }
            timeout(240, "Patchouli guide book screen did not open");
            return;
        }
        if (mc.screen.getClass().getName().startsWith("vazkii.patchouli.")) {
            if (capture(mc, "patchouli_guide_book.png", 8)) {
                ModularRouters.LOGGER.info("[MR_VERIFY] patchouliGuideBookScreenOpen: PASS ({})", mc.screen.getClass().getName());
                pressEscape(mc);
                advance(26);
            }
        } else {
            throw new IllegalStateException("Unexpected screen when opening Patchouli book: " + mc.screen.getClass().getName());
        }
    }

    private static boolean activateEmiSearch() {
        try {
            Class<?> manager = Class.forName("dev.emi.emi.screen.EmiScreenManager");
            Object searchWidget = manager.getField("search").get(null);
            invokeCompatible(searchWidget, new String[]{"setValue", "method_25365"}, "@modularrouters");
            Class<?> search = Class.forName("dev.emi.emi.search.EmiSearch");
            search.getMethod("search", String.class).invoke(null, "@modularrouters");
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            ModularRouters.LOGGER.warn("[MR_VERIFY] EMI reflection activation failed", e);
            return false;
        }
    }

    private static int emiResultCount() {
        try {
            Object stacks = Class.forName("dev.emi.emi.search.EmiSearch").getField("stacks").get(null);
            return stacks instanceof List<?> list ? list.size() : 0;
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    private static void invokeCompatible(Object target, String[] names, String value) throws ReflectiveOperationException {
        for (String name : names) {
            try {
                Method method = target.getClass().getMethod(name, String.class);
                method.invoke(target, value);
                return;
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException("no compatible setValue method on " + target.getClass().getName());
    }

    private static void clickWidget(AbstractContainerScreen<?> screen, int relX, int relY, int width, int height, int button) {
        clickRaw(screen, left(screen) + relX + width / 2, top(screen) + relY + height / 2, button);
    }

    private static void clickSlot(AbstractContainerScreen<?> screen, int menuSlot, int button) {
        Slot slot = screen.getMenu().slots.get(menuSlot);
        setHoveredSlot(screen, slot);
        clickRaw(screen, left(screen) + slot.x + 8, top(screen) + slot.y + 8, button);
    }

    private static void clickRaw(net.minecraft.client.gui.screens.Screen screen, int x, int y, int button) {
        screen.mouseClicked(x, y, button);
        screen.mouseReleased(x, y, button);
    }

    private static void pressEscape(Minecraft mc) {
        if (mc.screen != null) mc.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0);
    }

    private static int left(AbstractContainerScreen<?> screen) {
        return fieldInt(screen, "leftPos");
    }

    private static int top(AbstractContainerScreen<?> screen) {
        return fieldInt(screen, "topPos");
    }

    private static int fieldInt(AbstractContainerScreen<?> screen, String name) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setHoveredSlot(AbstractContainerScreen<?> screen, Slot slot) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField("hoveredSlot");
            field.setAccessible(true);
            field.set(screen, slot);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean capture(Minecraft mc, String fileName, int initialDelay) {
        if (!captureInitiated) {
            if (ticks < initialDelay) return false;
            captureInitiated = true;
            captureSettleTicks = 0;
            SHOT_DIR.toFile().mkdirs();
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(false);
            return false;
        }
        if (captureSettleTicks < 2) {
            captureSettleTicks++;
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(false);
            return false;
        }
        if (captureSettleTicks == 2) {
            captureSettleTicks++;
            Screenshot.grab(ROOT_DIR.resolve("verification").toFile(), fileName, mc.getMainRenderTarget(), component -> { });
            return false;
        }
        if (ticks > initialDelay + 15 && Files.exists(SHOT_DIR.resolve(fileName))) {
            captureInitiated = false;
            captureSettleTicks = 0;
            return true;
        }
        return false;
    }

    private static String disconnectReason(DisconnectedScreen screen) {
        try {
            Field field = DisconnectedScreen.class.getDeclaredField("details");
            field.setAccessible(true);
            Object details = field.get(screen);
            Object reason = details.getClass().getMethod("reason").invoke(details);
            return reason.toString();
        } catch (ReflectiveOperationException e) {
            return "<unavailable: " + e + ">";
        }
    }

    private static void advance(int next) {
        phase = next;
        ticks = 0;
        captureInitiated = false;
        captureSettleTicks = 0;
        if (next <= 17) extruderEditStart = -1;
    }

    private static void timeout(int maxTicks, String message) {
        if (ticks > maxTicks) throw new IllegalStateException(message);
    }

    private static void finish(Minecraft mc, String result) {
        writeStatus(result);
        if (mc.getConnection() != null) {
            mc.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("verification complete"));
        }
        finished = true;
        mc.stop();
    }

    private static void fail(Minecraft mc, String message) {
        ModularRouters.LOGGER.error("[MR_VERIFY] client automation failed: {}", message);
        writeStatus("FAILED: " + message);
        failed = true;
        mc.stop();
    }

    private static void writeStatus(String result) {
        try {
            Files.createDirectories(STATUS_FILE.getParent());
            Files.writeString(STATUS_FILE, result + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ModularRouters.LOGGER.error("[MR_VERIFY] could not write client automation status", e);
        }
    }
}

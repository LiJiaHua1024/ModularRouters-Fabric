package me.desht.modularrouters.verification;

import me.desht.modularrouters.ModularRouters;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import me.desht.modularrouters.client.gui.ModularRouterScreen;
import me.desht.modularrouters.client.gui.module.ModuleScreen;
import me.desht.modularrouters.client.gui.module.FluidModuleScreen;
import me.desht.modularrouters.client.gui.module.EnergyDistributorModuleScreen;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** End-to-end client smoke automation; inert unless explicitly enabled by system property. */
public final class VerificationClientAutomation {
    public static final String PROPERTY = "modularrouters.verify.client";
    public static final String TITLE_PROPERTY = "modularrouters.verify.clientTitle";
    private static final Path ROOT_DIR = FabricLoader.getInstance().getGameDir().getParent();
    private static final Path STATUS_FILE = ROOT_DIR.resolve("verification").resolve("client_automation_status.txt");

    private enum State {
        CONNECT,
        WAIT_FOR_WORLD,
        OPEN_ROUTER,
        WAIT_ROUTER_SCREEN,
        CAPTURE_ROUTER,
        OPEN_SENDER,
        WAIT_SENDER_SCREEN,
        CAPTURE_SENDER,
        OPEN_FLUID,
        WAIT_FLUID_SCREEN,
        CAPTURE_FLUID,
        OPEN_ENERGY,
        WAIT_ENERGY_SCREEN,
        CAPTURE_ENERGY,
        FINISH,
        FAILED
    }

    private static State state = State.CONNECT;
    private static int ticks;
    private static boolean captureInitiated;
    private static int captureSettleTicks;
    private static boolean titleStopRequested;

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
        ClientLoginConnectionEvents.INIT.register((handler, client) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] client login init"));
        ClientConfigurationConnectionEvents.START.register((handler, client) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] client configuration start"));
        ClientConfigurationConnectionEvents.COMPLETE.register((handler, client) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] client configuration complete"));
        ClientPlayConnectionEvents.INIT.register((handler, client) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] client play init"));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] client play join"));
    }

    private static void tick(Minecraft mc) {
        if (state == State.FINISH || state == State.FAILED) return;
        ticks++;

        try {
            switch (state) {
                case CONNECT -> {
                    if (mc.screen instanceof TitleScreen) {
                        ServerAddress address = ServerAddress.parseString("127.0.0.1:25565");
                        ServerData data = new ServerData("ModularRoutersVerify", "127.0.0.1:25565", ServerData.Type.OTHER);
                        ConnectScreen.startConnecting(mc.screen, mc, address, data, false, null);
                        advance(State.WAIT_FOR_WORLD);
                    }
                    timeout(6000, "title screen did not load");
                }
                case WAIT_FOR_WORLD -> {
                    if (mc.screen instanceof DisconnectedScreen disconnected) {
                        throw new IllegalStateException("disconnected while joining: " + disconnectReason(disconnected));
                    }
                    if (ticksInState() % 200 == 0) {
                        ModularRouters.LOGGER.info("[MR_VERIFY] waiting for world: screen={} connection={}",
                                mc.screen == null ? "<none>" : mc.screen.getClass().getName(), mc.getConnection());
                    }
                    if (mc.player != null && mc.level != null && mc.gameMode != null && mc.screen == null && ticksInState() > 100) {
                        advance(State.OPEN_ROUTER);
                    }
                    timeout(3600, "client world did not load; current screen=" + (mc.screen == null ? "<none>" : mc.screen.getClass().getName()));
                }
                case OPEN_ROUTER -> {
                    BlockPos pos = VerificationServerSetup.ROUTER_POS;
                    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
                    advance(State.WAIT_ROUTER_SCREEN);
                }
                case WAIT_ROUTER_SCREEN -> waitForScreen(mc, ModularRouterScreen.class, "router", State.CAPTURE_ROUTER);
                case CAPTURE_ROUTER -> capture(mc, "router_main.png", State.OPEN_SENDER);
                case OPEN_SENDER -> useModule(mc, 0, State.WAIT_SENDER_SCREEN);
                case WAIT_SENDER_SCREEN -> waitForScreen(mc, ModuleScreen.class, "sender module", State.CAPTURE_SENDER);
                case CAPTURE_SENDER -> capture(mc, "module_sender.png", State.OPEN_FLUID);
                case OPEN_FLUID -> useModule(mc, 1, State.WAIT_FLUID_SCREEN);
                case WAIT_FLUID_SCREEN -> waitForScreen(mc, FluidModuleScreen.class, "fluid module", State.CAPTURE_FLUID);
                case CAPTURE_FLUID -> capture(mc, "module_fluid.png", State.OPEN_ENERGY);
                case OPEN_ENERGY -> useModule(mc, 2, State.WAIT_ENERGY_SCREEN);
                case WAIT_ENERGY_SCREEN -> waitForScreen(mc, EnergyDistributorModuleScreen.class, "energy distributor module", State.CAPTURE_ENERGY);
                case CAPTURE_ENERGY -> capture(mc, "module_energy_distributor.png", State.FINISH);
                case FINISH -> finish(mc, "OK");
                case FAILED -> {
                }
            }
        } catch (Throwable t) {
            fail(mc, t.toString());
        }
    }

    private static void useModule(Minecraft mc, int slot, State next) {
        if (ticks == 1) {
            mc.player.setYRot(180.0f);
            mc.player.setXRot(-80.0f);
        }
        if (ticks < 15) return;
        mc.player.getInventory().selected = slot;
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        advance(next);
    }

    private static void waitForScreen(Minecraft mc, Class<? extends net.minecraft.client.gui.screens.Screen> screenClass, String description, State next) {
        if (screenClass.isInstance(mc.screen)) {
            advance(next);
        }
        timeout(400, description + " screen did not open; current=" + (mc.screen == null ? "<none>" : mc.screen.getClass().getName()));
    }

    private static void capture(Minecraft mc, String fileName, State next) {
        Path outputDir = ROOT_DIR.resolve("verification");
        Path screenshots = outputDir.resolve("screenshots");
        if (!captureInitiated) {
            int initialDelay = fileName.equals("router_main.png") ? 60 : 10;
            if (ticksInState() < initialDelay) return;
            captureInitiated = true;
            captureSettleTicks = 0;
            screenshots.toFile().mkdirs();
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(false);
        } else if (captureSettleTicks < 2) {
            captureSettleTicks++;
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(false);
        } else if (captureSettleTicks == 2) {
            captureSettleTicks++;
            Screenshot.grab(outputDir.toFile(), fileName, mc.getMainRenderTarget(), component -> { });
        } else if (ticksInState() > 20 && Files.exists(screenshots.resolve(fileName))) {
            mc.player.closeContainer();
            ticks = 0;
            captureInitiated = false;
            captureSettleTicks = 0;
            if (next == State.FINISH) {
                finish(mc, "OK");
            } else {
                state = next;
            }
        }
        timeout(600, "screenshot timed out: " + fileName);
    }


    private static String disconnectReason(DisconnectedScreen screen) {
        try {
            java.lang.reflect.Field field = DisconnectedScreen.class.getDeclaredField("details");
            field.setAccessible(true);
            Object details = field.get(screen);
            Object reason = details.getClass().getMethod("reason").invoke(details);
            return reason.toString();
        } catch (ReflectiveOperationException e) {
            return "<unavailable: " + e + ">";
        }
    }

    private static int ticksInState() {
        return ticks;
    }

    private static void advance(State next) {
        state = next;
        ticks = 0;
        if (state == State.FINISH) {
            // handled on next tick
        }
    }

    private static void timeout(int maxTicks, String message) {
        if (ticksInState() > maxTicks) {
            throw new IllegalStateException(message);
        }
    }

    private static void finish(Minecraft mc, String result) {
        writeStatus(result);
        if (mc.getConnection() != null) {
            mc.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("verification complete"));
        }
        state = State.FINISH;
        mc.stop();
    }

    private static void fail(Minecraft mc, String message) {
        ModularRouters.LOGGER.error("[MR_VERIFY] client automation failed: {}", message);
        writeStatus("FAILED: " + message);
        state = State.FAILED;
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

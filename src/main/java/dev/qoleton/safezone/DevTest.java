package dev.qoleton.safezone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
//#if MC >= 1.20.5
import net.minecraft.client.gui.screens.options.OptionsScreen;
//#else
import net.minecraft.client.gui.screens.OptionsScreen;
//#endif

import java.lang.reflect.Method;

/**
 * Development check only, off unless the game is started with -Dhudsafezone.devtest=true.
 * Once the first screen (title or first-launch screen) is up it opens Options squeezed into the frame, saves
 * screenshots/hudsafezone-devtest.png, then moves the cursor onto the shifted "Video Settings..." button
 * and clicks through the game's own mouse handler, logs which screen opened, and quits.
 * Only works in a development run (it calls the mouse handler by its development name).
 */
public final class DevTest {
    private static final boolean ENABLED = Boolean.getBoolean("hudsafezone.devtest");
    private static boolean done;

    private DevTest() {
    }

    public static void onInit(Screen screen) {
        if (!ENABLED || done || screen instanceof SafeZoneScreen) {
            return;
        }
        done = true;
        SafeZone.LOGGER.info("[devtest] first screen seen");
        Minecraft mc = Minecraft.getInstance();
        Thread t = new Thread(() -> {
            sleep(3000); // the loading overlay may not be up yet when the first screen appears
            while (Compat.overlay(mc) != null) {
                sleep(500);
            }
            sleep(1000);
            //#if MC >= 26.1 && MC < 26.3
            mc.execute(() -> Compat.setScreen(mc, new OptionsScreen(screen, mc.options, false)));
            //#else
            mc.execute(() -> Compat.setScreen(mc, new OptionsScreen(screen, mc.options)));
            //#endif
            sleep(3000);
            mc.execute(() -> {
                //#if MC >= 26.2
                net.minecraft.client.Screenshot.grab(mc.gameDirectory, "hudsafezone-devtest.png", mc.gameRenderer.mainRenderTarget(), 1, msg -> { });
                //#elif MC >= 1.21.6
                net.minecraft.client.Screenshot.grab(mc.gameDirectory, "hudsafezone-devtest.png", mc.getMainRenderTarget(), 1, msg -> { });
                //#elif MC >= 1.17
                net.minecraft.client.Screenshot.grab(mc.gameDirectory, "hudsafezone-devtest.png", mc.getMainRenderTarget(), msg -> { });
                //#else
                net.minecraft.client.Screenshot.grab(mc.gameDirectory, "hudsafezone-devtest.png",
                        mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(), msg -> { });
                //#endif
            });
            sleep(1500);
            mc.execute(() -> moveCursorTo(mc, "Video Settings"));
            sleep(1000);
            mc.execute(() -> click(mc));
            sleep(1500);
            Screen now = Compat.screen(mc);
            SafeZone.LOGGER.info("[devtest] after click the screen is {}", now == null ? null : now.getClass().getSimpleName());
            mc.execute(mc::stop);
        }, "HUD Safezone dev test");
        t.setDaemon(true);
        t.start();
    }

    /** Put the OS cursor on the centre of the button whose label starts with the given text. */
    private static void moveCursorTo(Minecraft mc, String label) {
        Screen s = Compat.screen(mc);
        for (GuiEventListener l : s.children()) {
            if (l instanceof AbstractWidget && ((AbstractWidget) l).getMessage().getString().startsWith(label)) {
                AbstractWidget w = (AbstractWidget) l;
                //#if MC >= 1.19.3
                int x = w.getX() + w.getWidth() / 2, y = w.getY() + w.getHeight() / 2;
                //#else
                int x = w.x + w.getWidth() / 2, y = w.y + 10;
                //#endif
                // Widget positions are inside the zone: add the zone offset to get real GUI coordinates.
                SafeZoneState.Rect r = SafeZoneState.constrains(s) ? SafeZoneState.computeCurrent() : new SafeZoneState.Rect(0, 0, 0, 0);
                double scale = mc.getWindow().getGuiScale();
                double px = (x + r.x) * scale, py = (y + r.y) * scale;
                SafeZone.LOGGER.info("[devtest] '{}' at zone ({}, {}) -> window px ({}, {})", label, x, y, px, py);
                // Through MouseHandler.onMove, the path real movement takes (twice: the first move can be ignored).
                try {
                    //#if MC >= 26.3
                    // 26.3: onMove(window, x, y, dx, dy); dx/dy only turn the camera.
                    Method onMove5 = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class, double.class, double.class);
                    onMove5.invoke(mc.mouseHandler, window(mc), px, py, 0.0, 0.0);
                    onMove5.invoke(mc.mouseHandler, window(mc), px, py, 0.0, 0.0);
                    if (true) return;
                    //#endif
                    Method onMove = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
                    onMove.setAccessible(true);
                    onMove.invoke(mc.mouseHandler, window(mc), px, py);
                    onMove.invoke(mc.mouseHandler, window(mc), px, py);
                } catch (Exception e) {
                    SafeZone.LOGGER.error("[devtest] move failed", e);
                }
                return;
            }
        }
        SafeZone.LOGGER.warn("[devtest] no '{}' button on {}", label, s);
    }

    /** Left click through MouseHandler.onPress, the same path a real click takes. */
    private static void click(Minecraft mc) {
        try {
            long window = window(mc);
            SafeZone.LOGGER.info("[devtest] clicking; cursor is at window px ({}, {}), window active: {}",
                    mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), mc.isWindowActive());
            //#if MC >= 1.21.9
            Method onButton = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onButton", long.class,
                    net.minecraft.client.input.MouseButtonInfo.class, int.class);
            onButton.setAccessible(true);
            // The left button's number changed in 26.3 (0 -> 1): use the game's own constant.
            int left = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
            onButton.invoke(mc.mouseHandler, window, new net.minecraft.client.input.MouseButtonInfo(left, 0), 1);
            onButton.invoke(mc.mouseHandler, window, new net.minecraft.client.input.MouseButtonInfo(left, 0), 0);
            //#else
            Method onPress = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
            onPress.setAccessible(true);
            onPress.invoke(mc.mouseHandler, window, 0, 1, 0);
            onPress.invoke(mc.mouseHandler, window, 0, 0, 0);
            //#endif
        } catch (Exception e) {
            SafeZone.LOGGER.error("[devtest] click failed", e);
        }
    }

    private static long window(Minecraft mc) {
        //#if MC >= 1.21.9
        return mc.getWindow().handle();
        //#else
        return mc.getWindow().getWindow();
        //#endif
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}

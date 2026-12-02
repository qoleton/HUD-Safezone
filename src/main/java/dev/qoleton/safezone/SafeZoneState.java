package dev.qoleton.safezone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tracks whether we are currently "inside" the safe zone. While inside, {@code Window#getGuiScaledWidth/Height}
 * report the zone size (see WindowMixin). A stack lets full-screen parts (crosshair, vignette, menu
 * backgrounds...) temporarily step back out to the real screen.
 */
public final class SafeZoneState {
    public static final class Rect {
        public final int x, y, w, h;

        public Rect(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private static final class Frame {
        final Rect rect; // null = real screen
        final GfxCtx gfx;

        Frame(Rect rect, GfxCtx gfx) {
            this.rect = rect;
            this.gfx = gfx;
        }
    }

    private static final Deque<Frame> STACK = new ArrayDeque<>();

    private SafeZoneState() {
    }

    /** Zone for a GUI of the given (real) scaled size. */
    public static Rect compute(int screenW, int screenH, double horizontal, double vertical) {
        int x = (int) Math.round(screenW * horizontal);
        int y = (int) Math.round(screenH * vertical);
        int w = Math.max(16, screenW - 2 * x);
        int h = Math.max(16, screenH - 2 * y);
        return new Rect(x, y, w, h);
    }

    /** Zone for the current window, using the saved config. */
    public static Rect computeCurrent() {
        int[] real = realSize();
        SafeZoneConfig c = SafeZoneConfig.get();
        return compute(real[0], real[1], c.horizontal, c.vertical);
    }

    /** Real GUI size {width, height}, even while entered. */
    public static int[] realSize() {
        com.mojang.blaze3d.platform.Window window = Minecraft.getInstance().getWindow();
        STACK.push(new Frame(null, null));
        try {
            return new int[]{window.getGuiScaledWidth(), window.getGuiScaledHeight()};
        } finally {
            STACK.pop();
        }
    }

    public static boolean isEntered() {
        Frame top = STACK.peek();
        return top != null && top.rect != null;
    }

    /** The zone we are drawing in, or null when on the real screen. */
    public static Rect current() {
        Frame top = STACK.peek();
        return top == null ? null : top.rect;
    }

    /** The draw context the current zone was entered with (null for input handling, or before 1.20). */
    public static GfxCtx gfx() {
        Frame top = STACK.peek();
        return top == null ? null : top.gfx;
    }

    /** How far the current drawing is shifted from the real screen (0 when not entered). */
    public static int offsetX() {
        Rect r = current();
        return r == null ? 0 : r.x;
    }

    public static int offsetY() {
        Rect r = current();
        return r == null ? 0 : r.y;
    }

    public static void enter(Rect r, GfxCtx gfx) {
        STACK.push(new Frame(r, gfx));
    }

    /** Temporarily report the real screen size again (e.g. for the crosshair). */
    public static void enterReal(GfxCtx gfx) {
        STACK.push(new Frame(null, gfx));
    }

    public static void exit() {
        if (!STACK.isEmpty()) {
            STACK.pop();
        }
    }

    // ------------------------------------------------------------------ menus

    /** Whether this menu is squeezed into the zone. */
    public static boolean constrains(Screen screen) {
        return screen != null
                && SafeZoneConfig.get().menusActive()
                && !(screen instanceof SafeZoneScreen)
                && !(screen instanceof TitleScreen);
    }
}

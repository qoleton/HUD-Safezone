package dev.qoleton.safezone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Draws a menu squeezed into the safe zone (used by the normal menu draw and by the loading overlay). */
public final class MenuDraw {
    public interface Draw {
        void draw(int mouseX, int mouseY);
    }

    private MenuDraw() {
    }

    public static void draw(Screen screen, GfxCtx g, int mouseX, int mouseY, boolean clearOutside, Draw draw) {
        if (!SafeZoneState.constrains(screen)) {
            draw.draw(mouseX, mouseY);
            return;
        }
        SafeZoneState.Rect r = SafeZoneState.computeCurrent();
        //#if MC < 1.20.5
        if (clearOutside && Minecraft.getInstance().level == null) {
            // No world behind the menu and (before 1.20.5) no panorama either: nothing else paints outside
            // the zone, so clear it. From 1.20.5 the full-screen panorama covers it.
            int[] real = SafeZoneState.realSize();
            Compat.fill(g, 0, 0, real[0], real[1], 0xFF000000);
        }
        //#endif
        Compat.pushShift(g, r.x, r.y);
        SafeZoneState.enter(r, g);
        try {
            draw.draw(mouseX - r.x, mouseY - r.y);
        } finally {
            SafeZoneState.exit();
            Compat.popShift(g);
        }
    }
}

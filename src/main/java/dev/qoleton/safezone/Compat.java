package dev.qoleton.safezone;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
//#if MC >= 1.19.3
import net.minecraft.client.gui.components.Tooltip;
//#endif
//#if MC < 1.20
import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC >= 1.17 && MC < 1.20
import com.mojang.blaze3d.vertex.PoseStack;
//#endif

import java.util.function.Consumer;

/** Small wrappers over the parts of the game's API that changed between versions. */
public final class Compat {
    private Compat() {
    }

    /** The open menu (26.2 moved it from Minecraft to Minecraft.gui). */
    public static net.minecraft.client.gui.screens.Screen screen(net.minecraft.client.Minecraft mc) {
        //#if MC >= 26.2
        return mc.gui.screen();
        //#else
        return mc.screen;
        //#endif
    }

    public static void setScreen(net.minecraft.client.Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
        //#if MC >= 26.2
        mc.gui.setScreen(screen);
        //#else
        mc.setScreen(screen);
        //#endif
    }

    /** The loading overlay, or null. */
    public static Object overlay(net.minecraft.client.Minecraft mc) {
        //#if MC >= 26.2
        return mc.gui.overlay();
        //#else
        return mc.getOverlay();
        //#endif
    }

    public static Component text(String s) {
        //#if MC >= 1.19
        return Component.literal(s);
        //#else
        return new net.minecraft.network.chat.TextComponent(s);
        //#endif
    }

    /** A plain button. The tooltip is only shown on 1.19.3+ (older versions have no simple tooltip API). */
    public static Button button(int x, int y, int w, int h, String label, String tooltip, Consumer<Button> onPress) {
        //#if MC >= 1.19.3
        Button.Builder b = Button.builder(text(label), onPress::accept).bounds(x, y, w, h);
        if (tooltip != null) {
            b.tooltip(Tooltip.create(text(tooltip)));
        }
        return b.build();
        //#else
        return new Button(x, y, w, h, text(label), onPress::accept);
        //#endif
    }

    public static void setTooltip(net.minecraft.client.gui.components.AbstractWidget w, String tooltip) {
        //#if MC >= 1.19.3
        w.setTooltip(Tooltip.create(text(tooltip)));
        //#endif
    }

    /**
     * Shift everything drawn after this call by (dx, dy) GUI pixels, until {@link #popShift}.
     * Before 1.20 that has to be the global model-view matrix, since item icons and some HUD parts ignore the
     * PoseStack they are given; from 1.20 everything goes through the GuiGraphics pose.
     */
    public static void pushShift(GfxCtx g, int dx, int dy) {
        //#if MC >= 1.21.6
        g.pose().pushMatrix();
        g.pose().translate((float) dx, (float) dy);
        //#elif MC >= 1.20
        g.pose().pushPose();
        g.pose().translate((float) dx, (float) dy, 0.0F);
        //#elif MC >= 1.17
        PoseStack mv = RenderSystem.getModelViewStack();
        mv.pushPose();
        mv.translate(dx, dy, 0.0);
        RenderSystem.applyModelViewMatrix();
        //#else
        RenderSystem.pushMatrix();
        RenderSystem.translatef((float) dx, (float) dy, 0.0F);
        //#endif
    }

    public static void popShift(GfxCtx g) {
        //#if MC >= 1.21.6
        g.pose().popMatrix();
        //#elif MC >= 1.20
        g.pose().popPose();
        //#elif MC >= 1.17
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
        //#else
        RenderSystem.popMatrix();
        //#endif
    }

    public static void fill(GfxCtx g, int x0, int y0, int x1, int y1, int color) {
        //#if MC >= 1.20
        g.fill(x0, y0, x1, y1, color);
        //#else
        net.minecraft.client.gui.GuiComponent.fill(g, x0, y0, x1, y1, color);
        //#endif
    }

    /** Whether a draw context is available to shift (always true before 1.20, where the shift is global). */
    public static boolean canShift(GfxCtx g) {
        //#if MC >= 1.20
        return g != null;
        //#else
        return true;
        //#endif
    }
}

//#if MC >= 1.20
package dev.qoleton.safezone.mixin;

import dev.qoleton.safezone.SafeZoneState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Scissor rectangles (scrolling lists) inside the shifted safe zone.
 * Up to 1.21.4 scissor rectangles ignore the pose matrix, so a list drawn inside the zone would be clipped at
 * its unshifted position: shift the rectangle by the zone offset. From 1.21.5 the game applies the pose itself.
 * The "is this point inside the scissor" check (1.20.5+) never applies the pose, but is given positions inside
 * the zone (the mouse), so the point is always shifted.
 */
@Mixin(GfxCtx.class)
public abstract class GuiGraphicsMixin {

    //#if MC < 1.21.5
    @ModifyVariable(method = "enableScissor", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int safezone$minX(int v) {
        return v + SafeZoneState.offsetX();
    }

    @ModifyVariable(method = "enableScissor", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int safezone$minY(int v) {
        return v + SafeZoneState.offsetY();
    }

    @ModifyVariable(method = "enableScissor", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int safezone$maxX(int v) {
        return v + SafeZoneState.offsetX();
    }

    @ModifyVariable(method = "enableScissor", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private int safezone$maxY(int v) {
        return v + SafeZoneState.offsetY();
    }
    //#endif

    //#if MC >= 1.21.6
    // "Picture in picture" elements (the player doll in the inventory, skin previews, books, banners, signs, the
    // F3 profiler chart) are drawn separately, into the box given by their last four int arguments (x0, y0, x1,
    // y1), which the game uses as-is without the pose: move that box into the zone.
    //#if MC >= 26.2
    //#define SZ_PIP {"entity", "skin", "book", "bannerPattern", "profilerChart"}
    //#elif MC >= 26.1
    //#define SZ_PIP {"entity", "skin", "book", "bannerPattern", "sign", "profilerChart"}
    //#else
    //#define SZ_PIP {"submitEntityRenderState", "submitSkinRenderState", "submitBookModelRenderState", "submitBannerPatternRenderState", "submitSignRenderState", "submitProfilerChartRenderState"}
    //#endif
    @ModifyVariable(method = SZ_PIP, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int safezone$pipX0(int v) {
        return v + SafeZoneState.offsetX();
    }

    @ModifyVariable(method = SZ_PIP, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int safezone$pipY0(int v) {
        return v + SafeZoneState.offsetY();
    }

    @ModifyVariable(method = SZ_PIP, at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int safezone$pipX1(int v) {
        return v + SafeZoneState.offsetX();
    }

    @ModifyVariable(method = SZ_PIP, at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private int safezone$pipY1(int v) {
        return v + SafeZoneState.offsetY();
    }
    //#endif

    //#if MC >= 1.20.5
    @ModifyVariable(method = "containsPointInScissor", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int safezone$pointX(int v) {
        return v + SafeZoneState.offsetX();
    }

    @ModifyVariable(method = "containsPointInScissor", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int safezone$pointY(int v) {
        return v + SafeZoneState.offsetY();
    }
    //#endif
}
//#endif

package dev.qoleton.safezone.mixin;

import dev.qoleton.safezone.Compat;
import dev.qoleton.safezone.SafeZoneState;
//#if MC >= 26.2
import net.minecraft.client.gui.Hud;
//#else
import net.minecraft.client.gui.Gui;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;

/**
 * HUD parts that must keep covering the whole screen or stay dead-centre (crosshair, vignette, pumpkin /
 * powder snow, portal, spyglass...) step back out of the safe zone while they draw.
 */
//#if MC >= 26.2
@Mixin(Hud.class)
//#else
@Mixin(Gui.class)
//#endif
public abstract class GuiMixin {
    /** One entry per overlay call in progress: whether that call stepped out of the zone. */
    @Unique
    private static final ArrayDeque<Boolean> safezone$steppedOut = new ArrayDeque<>();

    //#if MC < 1.20.5
    // Before 1.20.5 the HUD caches the screen size once per frame (the zone size, since the HUD is drawn
    // inside the zone) and centres the crosshair / sizes the overlays from it. Swap in the real size while
    // stepped out, or the crosshair ends up centred on the zone width from the screen's left edge.
    @Shadow
    private int screenWidth;
    @Shadow
    private int screenHeight;
    @Unique
    private static final ArrayDeque<int[]> safezone$savedSize = new ArrayDeque<>();
    //#endif

    //#if MC >= 26.1
    @Inject(method = {"extractCrosshair", "extractCameraOverlays", "extractVignette", "extractTextureOverlay",
            "extractPortalOverlay", "extractSpyglassOverlay"}, at = @At("HEAD"))
    //#elif MC >= 1.20.5
    @Inject(method = {"renderCrosshair", "renderCameraOverlays", "renderVignette", "renderTextureOverlay",
            "renderPortalOverlay", "renderSpyglassOverlay"}, at = @At("HEAD"))
    //#elif MC >= 1.17
    @Inject(method = {"renderCrosshair", "renderVignette", "renderTextureOverlay", "renderPortalOverlay",
            "renderSpyglassOverlay"}, at = @At("HEAD"))
    //#else
    @Inject(method = {"renderCrosshair", "renderVignette", "renderPumpkin", "renderPortalOverlay"}, at = @At("HEAD"))
    //#endif
    private void safezone$fullScreenStart(CallbackInfo ci) {
        SafeZoneState.Rect r = SafeZoneState.current();
        GfxCtx g = SafeZoneState.gfx();
        if (r == null || !Compat.canShift(g)) {
            safezone$steppedOut.push(Boolean.FALSE);
            return;
        }
        Compat.pushShift(g, -r.x, -r.y);
        SafeZoneState.enterReal(g);
        safezone$steppedOut.push(Boolean.TRUE);
        //#if MC < 1.20.5
        int[] real = SafeZoneState.realSize();
        safezone$savedSize.push(new int[]{screenWidth, screenHeight});
        screenWidth = real[0];
        screenHeight = real[1];
        //#endif
    }

    //#if MC >= 26.1
    @Inject(method = {"extractCrosshair", "extractCameraOverlays", "extractVignette", "extractTextureOverlay",
            "extractPortalOverlay", "extractSpyglassOverlay"}, at = @At("RETURN"))
    //#elif MC >= 1.20.5
    @Inject(method = {"renderCrosshair", "renderCameraOverlays", "renderVignette", "renderTextureOverlay",
            "renderPortalOverlay", "renderSpyglassOverlay"}, at = @At("RETURN"))
    //#elif MC >= 1.17
    @Inject(method = {"renderCrosshair", "renderVignette", "renderTextureOverlay", "renderPortalOverlay",
            "renderSpyglassOverlay"}, at = @At("RETURN"))
    //#else
    @Inject(method = {"renderCrosshair", "renderVignette", "renderPumpkin", "renderPortalOverlay"}, at = @At("RETURN"))
    //#endif
    private void safezone$fullScreenEnd(CallbackInfo ci) {
        Boolean stepped = safezone$steppedOut.poll();
        if (Boolean.TRUE.equals(stepped)) {
            //#if MC < 1.20.5
            int[] saved = safezone$savedSize.poll();
            if (saved != null) {
                screenWidth = saved[0];
                screenHeight = saved[1];
            }
            //#endif
            GfxCtx g = SafeZoneState.gfx();
            SafeZoneState.exit();
            Compat.popShift(g);
        }
    }
}

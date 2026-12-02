package dev.qoleton.safezone.mixin;

import dev.qoleton.safezone.Compat;
import dev.qoleton.safezone.SafeZoneConfig;
import dev.qoleton.safezone.SafeZoneState;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;

/**
 * 1. Menus squeezed into the safe zone are laid out as if the window were only as big as the zone.
 * 2. Their dark/blurred background follows the "Menu background" setting: whole screen (FULL), the zone
 *    only (FRAME) or none (OFF). The title-screen panorama always covers the whole screen.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow
    public int width;
    @Shadow
    public int height;

    // ---------------------------------------------------------------- size

    //#if MC >= 1.21.11
    //#define SZ_SIZED {"init(II)V", "resize(II)V"}
    //#else
    //#define SZ_SIZED {"init(Lnet/minecraft/client/Minecraft;II)V", "resize(Lnet/minecraft/client/Minecraft;II)V"}
    //#endif

    @ModifyVariable(method = SZ_SIZED, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int safezone$width(int w) {
        dev.qoleton.safezone.DevTest.onInit((Screen) (Object) this);
        if (SafeZoneState.constrains((Screen) (Object) this)) {
            return SafeZoneState.computeCurrent().w;
        }
        // Opened from inside a constrained menu (e.g. the HUD Safezone button on Options): the window
        // reported the zone size, but this screen should use the whole screen.
        return SafeZoneState.isEntered() ? SafeZoneState.realSize()[0] : w;
    }

    @ModifyVariable(method = SZ_SIZED, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int safezone$height(int h) {
        if (SafeZoneState.constrains((Screen) (Object) this)) {
            return SafeZoneState.computeCurrent().h;
        }
        return SafeZoneState.isEntered() ? SafeZoneState.realSize()[1] : h;
    }

    // ---------------------------------------------------------- background

    /** One entry per background call in progress: the saved {width, height} if it stepped out, else null. */
    @Unique
    private static final ArrayDeque<int[]> safezone$saved = new ArrayDeque<>();
    @Unique
    private static final int[] safezone$NOTHING = new int[0];

    //#if MC >= 26.1
    @Inject(method = {"extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", "extractTransparentBackground"},
            at = @At("HEAD"), cancellable = true)
    //#elif MC >= 1.20.5
    @Inject(method = {"renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", "renderTransparentBackground"},
            at = @At("HEAD"), cancellable = true)
    //#elif MC >= 1.20.2
    @Inject(method = {"renderTransparentBackground", "renderDirtBackground"}, at = @At("HEAD"), cancellable = true)
    //#elif MC >= 1.20
    @Inject(method = {"renderBackground", "renderDirtBackground"}, at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"renderBackground(Lcom/mojang/blaze3d/vertex/PoseStack;I)V", "renderDirtBackground"},
            at = @At("HEAD"), cancellable = true)
    //#endif
    private void safezone$backgroundStart(CallbackInfo ci) {
        if (!SafeZoneState.isEntered()) {
            safezone$saved.push(safezone$NOTHING);
            return;
        }
        switch (SafeZoneConfig.get().menuBackground) {
            case OFF:
                ci.cancel(); // the RETURN injection won't run, so nothing is pushed
                return;
            case FRAME:
                safezone$saved.push(safezone$NOTHING);
                return;
            default:
                safezone$stepOut();
        }
    }

    //#if MC >= 26.1
    @Inject(method = {"extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", "extractTransparentBackground"},
            at = @At("RETURN"))
    //#elif MC >= 1.20.5
    @Inject(method = {"renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", "renderTransparentBackground"},
            at = @At("RETURN"))
    //#elif MC >= 1.20.2
    @Inject(method = {"renderTransparentBackground", "renderDirtBackground"}, at = @At("RETURN"))
    //#elif MC >= 1.20
    @Inject(method = {"renderBackground", "renderDirtBackground"}, at = @At("RETURN"))
    //#else
    @Inject(method = {"renderBackground(Lcom/mojang/blaze3d/vertex/PoseStack;I)V", "renderDirtBackground"}, at = @At("RETURN"))
    //#endif
    private void safezone$backgroundEnd(CallbackInfo ci) {
        safezone$stepBack();
    }

    //#if MC >= 26.1
    //#define SZ_BLUR "extractBlurredBackground"
    //#define SZ_PANORAMA "extractPanorama"
    //#else
    //#define SZ_BLUR "renderBlurredBackground"
    //#define SZ_PANORAMA "renderPanorama"
    //#endif
    //#if MC >= 1.20.5
    @Inject(method = SZ_BLUR, at = @At("HEAD"), cancellable = true)
    private void safezone$blur(CallbackInfo ci) {
        if (SafeZoneState.isEntered() && SafeZoneConfig.get().menuBackground == SafeZoneConfig.MenuBackground.OFF) {
            ci.cancel();
        }
    }

    @Inject(method = SZ_PANORAMA, at = @At("HEAD"))
    private void safezone$panoramaStart(CallbackInfo ci) {
        if (SafeZoneState.isEntered()) {
            safezone$stepOut();
        } else {
            safezone$saved.push(safezone$NOTHING);
        }
    }

    @Inject(method = SZ_PANORAMA, at = @At("RETURN"))
    private void safezone$panoramaEnd(CallbackInfo ci) {
        safezone$stepBack();
    }
    //#endif

    /** Draw as if this screen covered the real, whole screen, until {@link #safezone$stepBack}. */
    @Unique
    private void safezone$stepOut() {
        GfxCtx g = SafeZoneState.gfx();
        SafeZoneState.Rect r = SafeZoneState.current();
        if (r == null || !Compat.canShift(g)) {
            safezone$saved.push(safezone$NOTHING);
            return;
        }
        int[] real = SafeZoneState.realSize();
        safezone$saved.push(new int[]{width, height});
        Compat.pushShift(g, -r.x, -r.y);
        SafeZoneState.enterReal(g);
        width = real[0];
        height = real[1];
    }

    @Unique
    private void safezone$stepBack() {
        int[] saved = safezone$saved.poll();
        if (saved == null || saved.length == 0) {
            return;
        }
        GfxCtx g = SafeZoneState.gfx();
        width = saved[0];
        height = saved[1];
        SafeZoneState.exit();
        Compat.popShift(g);
    }
}

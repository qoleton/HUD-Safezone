package dev.qoleton.safezone.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import dev.qoleton.safezone.SafeZoneState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mouse input for menus squeezed into the safe zone: the menu (and everything the loader or other mods hook
 * into it, like EMI/JEI) gets mouse positions relative to the zone, and sees the zone size while handling them.
 * Works the same on every loader because it changes the numbers at the source.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    // SZ_EVENTS: methods that hand a mouse event to the open menu.
    // SZ_FIELD_READERS: those that convert the stored cursor position (xpos/ypos) to GUI units (up to 1.21.4;
    // from 1.21.5 they call getScaledXPos/getScaledYPos instead).
    //#if MC >= 1.21.9
    //#define SZ_EVENTS {"onButton", "handleAccumulatedMovement", "onScroll"}
    //#elif MC >= 1.21.5
    //#define SZ_EVENTS {"onPress", "handleAccumulatedMovement", "onScroll"}
    //#elif MC >= 1.20.5
    //#define SZ_EVENTS {"onPress", "handleAccumulatedMovement", "onScroll"}
    //#define SZ_FIELD_READERS {"onPress", "handleAccumulatedMovement", "onScroll"}
    //#else
    //#define SZ_EVENTS {"onPress", "onMove", "onScroll"}
    //#define SZ_FIELD_READERS {"onPress", "onScroll"}
    //#endif

    @Shadow
    @Final
    private Minecraft minecraft;

    /** Non-null while handling an event for a constrained menu. One frame per (possibly nested) event. */
    @Unique
    private static final java.util.ArrayDeque<SafeZoneState.Rect> safezone$events = new java.util.ArrayDeque<>();
    @Unique
    private static final SafeZoneState.Rect safezone$NONE = new SafeZoneState.Rect(0, 0, 0, 0);

    @Unique
    private static SafeZoneState.Rect safezone$zone() {
        SafeZoneState.Rect r = safezone$events.peek();
        return r == safezone$NONE ? null : r;
    }

    @Inject(method = SZ_EVENTS, at = @At("HEAD"))
    private void safezone$begin(CallbackInfo ci) {
        if (SafeZoneState.constrains(dev.qoleton.safezone.Compat.screen(minecraft))) {
            SafeZoneState.Rect r = SafeZoneState.computeCurrent();
            safezone$events.push(r);
            SafeZoneState.enter(r, null);
        } else {
            safezone$events.push(safezone$NONE);
        }
    }

    @Inject(method = SZ_EVENTS, at = @At("RETURN"))
    private void safezone$end(CallbackInfo ci) {
        SafeZoneState.Rect r = safezone$events.poll();
        if (r != null && r != safezone$NONE) {
            SafeZoneState.exit();
        }
    }

    //#if MC >= 1.21.5
    // The cursor position in GUI units: work it out against the real screen, then make the zone's corner (0, 0).
    @WrapOperation(method = SZ_EVENTS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D"))
    private double safezone$scaledX(MouseHandler self, Window window, Operation<Double> original) {
        SafeZoneState.Rect r = safezone$zone();
        return r == null ? original.call(self, window) : safezone$real(() -> original.call(self, window)) - r.x;
    }

    @WrapOperation(method = SZ_EVENTS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MouseHandler;getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D"))
    private double safezone$scaledY(MouseHandler self, Window window, Operation<Double> original) {
        SafeZoneState.Rect r = safezone$zone();
        return r == null ? original.call(self, window) : safezone$real(() -> original.call(self, window)) - r.y;
    }

    // Drag distances: convert window pixels to GUI units with the real GUI size too (no offset, it is a distance).
    @WrapOperation(method = SZ_EVENTS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D"))
    private double safezone$scaledDX(Window window, double d, Operation<Double> original) {
        return safezone$zone() == null ? original.call(window, d) : safezone$real(() -> original.call(window, d));
    }

    @WrapOperation(method = SZ_EVENTS, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MouseHandler;getScaledYPos(Lcom/mojang/blaze3d/platform/Window;D)D"))
    private double safezone$scaledDY(Window window, double d, Operation<Double> original) {
        return safezone$zone() == null ? original.call(window, d) : safezone$real(() -> original.call(window, d));
    }

    /** Run with the window reporting its real GUI size. */
    @Unique
    private static double safezone$real(java.util.function.DoubleSupplier f) {
        SafeZoneState.enterReal(null);
        try {
            return f.getAsDouble();
        } finally {
            SafeZoneState.exit();
        }
    }
    //#else
    // The handler converts window pixels to GUI units using the GUI size: that must be the REAL size.
    @WrapOperation(method = SZ_EVENTS,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getGuiScaledWidth()I"))
    private int safezone$realWidth(Window window, Operation<Integer> original) {
        if (safezone$zone() == null) {
            return original.call(window);
        }
        return SafeZoneState.realSize()[0];
    }

    @WrapOperation(method = SZ_EVENTS,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getGuiScaledHeight()I"))
    private int safezone$realHeight(Window window, Operation<Integer> original) {
        if (safezone$zone() == null) {
            return original.call(window);
        }
        return SafeZoneState.realSize()[1];
    }

    // Clicks and scrolls (and, from 1.20.5, movement) use the stored cursor position: move it so the zone's corner becomes (0, 0).
    @WrapOperation(method = SZ_FIELD_READERS,
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/MouseHandler;xpos:D", opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private double safezone$clickX(MouseHandler self, Operation<Double> original) {
        SafeZoneState.Rect r = safezone$zone();
        double x = original.call(self);
        if (r == null) {
            return x;
        }
        Window w = minecraft.getWindow();
        return x - r.x * (double) w.getScreenWidth() / SafeZoneState.realSize()[0];
    }

    @WrapOperation(method = SZ_FIELD_READERS,
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/MouseHandler;ypos:D", opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private double safezone$clickY(MouseHandler self, Operation<Double> original) {
        SafeZoneState.Rect r = safezone$zone();
        double y = original.call(self);
        if (r == null) {
            return y;
        }
        Window w = minecraft.getWindow();
        return y - r.y * (double) w.getScreenHeight() / SafeZoneState.realSize()[1];
    }
    //#endif

    //#if MC < 1.20.5
    // Before 1.20.5 movement uses the new position passed in: shift the converted GUI position (3rd and 4th double locals,
    // after the two double parameters).
    @ModifyVariable(method = "onMove", at = @At("STORE"), ordinal = 2)
    private double safezone$moveX(double x) {
        SafeZoneState.Rect r = safezone$zone();
        return r == null ? x : x - r.x;
    }

    @ModifyVariable(method = "onMove", at = @At("STORE"), ordinal = 3)
    private double safezone$moveY(double y) {
        SafeZoneState.Rect r = safezone$zone();
        return r == null ? y : y - r.y;
    }
    //#endif
}

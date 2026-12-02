package dev.qoleton.safezone.mixin;

import dev.qoleton.safezone.Compat;
import dev.qoleton.safezone.SafeZoneScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 1.20.5
import net.minecraft.client.gui.screens.options.OptionsScreen;
//#else
import net.minecraft.client.gui.screens.OptionsScreen;
//#endif

/** Adds the "HUD Safezone..." button to the top-left corner of the Options screen. */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void safezone$addButton(CallbackInfo ci) {
        Screen self = this;
        //#if MC >= 1.17
        addRenderableWidget(
        //#else
        addButton(
        //#endif
                Compat.button(6, 6, 104, 20, "HUD Safezone...", "Keep the HUD and menus inside a frame.",
                        b -> Compat.setScreen(minecraft, new SafeZoneScreen(self))));
    }
}

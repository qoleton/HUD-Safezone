package dev.qoleton.safezone.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.qoleton.safezone.Compat;
import dev.qoleton.safezone.MenuDraw;
import dev.qoleton.safezone.SafeZoneConfig;
import dev.qoleton.safezone.SafeZoneState;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//#if MC >= 1.21
import net.minecraft.client.DeltaTracker;
//#endif

/**
 * Wraps the whole HUD draw and the whole menu draw so they happen inside the safe zone.
 * Priority is above Gnetum's (1500) so the HUD wrapper sits OUTSIDE Gnetum's HUD caching: every pass Gnetum
 * renders, cached or not, happens inside the safe zone.
 */
@Mixin(value = GameRenderer.class, priority = 2000)
public abstract class GameRendererMixin {

    // ------------------------------------------------------------------ HUD

    //#if MC >= 1.21
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private void safezone$wrapHud(Gui gui, GfxCtx g, DeltaTracker tick, Operation<Void> original) {
    //#elif MC >= 1.20
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V"))
    private void safezone$wrapHud(Gui gui, GfxCtx g, float tick, Operation<Void> original) {
    //#else
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lcom/mojang/blaze3d/vertex/PoseStack;F)V"))
    private void safezone$wrapHud(Gui gui, GfxCtx g, float tick, Operation<Void> original) {
    //#endif
        if (!SafeZoneConfig.get().hudActive()) {
            original.call(gui, g, tick);
            return;
        }
        SafeZoneState.Rect r = SafeZoneState.computeCurrent();
        Compat.pushShift(g, r.x, r.y);
        SafeZoneState.enter(r, g);
        try {
            original.call(gui, g, tick);
        } finally {
            SafeZoneState.exit();
            Compat.popShift(g);
        }
    }

    // ---------------------------------------------------------------- menus

    // The call that draws the open menu. On Forge/NeoForge that is the loader's hook, which also fires the
    // render events where EMI/JEI draw, so those land inside the zone too.
    //#if NEOFORGE
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    //#elif FORGE && MC >= 1.20
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    //#elif FORGE
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V"))
    //#elif MC >= 1.20
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;renderWithTooltip(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    //#else
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;render(Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V"))
    //#endif
    private void safezone$wrapMenu(Screen screen, GfxCtx g, int mouseX, int mouseY, float partialTick, Operation<Void> original) {
        MenuDraw.draw(screen, g, mouseX, mouseY, true, (mx, my) -> original.call(screen, g, mx, my, partialTick));
    }
}

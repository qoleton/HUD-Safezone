package dev.qoleton.safezone.neoforge;

import dev.qoleton.safezone.SafeZone;
import dev.qoleton.safezone.SafeZoneScreen;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.common.Mod;
//#if MC >= 1.20.5
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
//#else
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.ConfigScreenHandler;
//#endif

/** Everything the mod does is in client mixins; this only adds the Mods list "Config" button. */
//#if MC >= 1.20.5
@Mod(value = SafeZone.MODID, dist = Dist.CLIENT)
//#else
@Mod(SafeZone.MODID)
//#endif
public class SafeZoneNeoForge {
    //#if MC >= 1.20.5
    public SafeZoneNeoForge(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, new IConfigScreenFactory() {
            @Override
            public Screen createScreen(ModContainer modContainer, Screen parent) {
                return new SafeZoneScreen(parent);
            }
        });
    }
    //#else
    public SafeZoneNeoForge() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SafeZoneScreen(parent)));
    }
    //#endif
}

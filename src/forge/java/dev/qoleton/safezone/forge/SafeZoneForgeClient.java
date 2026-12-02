package dev.qoleton.safezone.forge;

import dev.qoleton.safezone.SafeZoneScreen;
import net.minecraftforge.fml.ModLoadingContext;
//#if MC >= 1.19
import net.minecraftforge.client.ConfigScreenHandler;
//#elif MC >= 1.18
import net.minecraftforge.client.ConfigGuiHandler;
//#else
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
//#endif
//#if MC >= 1.18 && MC < 1.20
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.network.NetworkConstants;
//#endif

final class SafeZoneForgeClient {
    private SafeZoneForgeClient() {
    }

    static void init() {
        ModLoadingContext ctx = ModLoadingContext.get();
        //#if MC >= 1.19
        ctx.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SafeZoneScreen(parent)));
        //#elif MC >= 1.18
        ctx.registerExtensionPoint(ConfigGuiHandler.ConfigGuiFactory.class,
                () -> new ConfigGuiHandler.ConfigGuiFactory((mc, parent) -> new SafeZoneScreen(parent)));
        //#else
        ctx.registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY, () -> (mc, parent) -> new SafeZoneScreen(parent));
        // Client-only: don't mark servers without the mod as incompatible.
        ctx.registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (version, fromServer) -> true));
        //#endif
        //#if MC >= 1.18 && MC < 1.20
        ctx.registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (version, fromServer) -> true));
        //#endif
    }
}

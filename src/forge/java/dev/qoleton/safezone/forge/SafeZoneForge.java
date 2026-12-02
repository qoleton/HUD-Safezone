package dev.qoleton.safezone.forge;

import dev.qoleton.safezone.SafeZone;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Everything the mod does is in client mixins; this only adds the Mods list "Config" button. */
@Mod(SafeZone.MODID)
public class SafeZoneForge {
    public SafeZoneForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            SafeZoneForgeClient.init();
        }
    }
}

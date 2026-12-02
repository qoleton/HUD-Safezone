package dev.qoleton.safezone.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.qoleton.safezone.SafeZoneScreen;

/** "Config" button in Mod Menu opens the editor. Only loaded when Mod Menu is installed. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SafeZoneScreen::new;
    }
}

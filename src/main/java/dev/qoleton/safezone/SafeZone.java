package dev.qoleton.safezone;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Shared constants. Each loader has its own small entry class (src/fabric, src/forge, src/neoforge). */
public final class SafeZone {
    public static final String MODID = "hudsafezone";
    public static final Logger LOGGER = LogManager.getLogger("HUD Safezone");

    private SafeZone() {
    }
}

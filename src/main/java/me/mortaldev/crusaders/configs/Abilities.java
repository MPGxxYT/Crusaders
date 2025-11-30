package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.Config;
import me.mortaldev.config2.ConfigSection;
import me.mortaldev.config2.ConfigManager;
import java.util.List;

/**
 * Type-safe wrapper for abilities config.
 * AUTO-GENERATED - DO NOT EDIT!
 *
 * Generated at: Sat Nov 29 20:24:11 CST 2025
 */
public final class Abilities {
    private static final String CONFIG_NAME = "abilities";

    public static class WraithWater {
        private static ConfigSection section;

        /** Invisibility duration in seconds */
        public static int duration() {
            return section().getInt("duration");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "wraith-water");
            }
            return section;
        }

        static void reload() { section = null; }
    }

    public static class Keraunos {
        private static ConfigSection section;

        /** Knockback horizontal strength */
        public static double horizontalStrength() {
            return section().getDouble("horizontal-strength");
        }

        /** Cooldown in seconds */
        public static int cooldown() {
            return section().getInt("cooldown");
        }

        /** Knockback vertical strength */
        public static double verticalStrength() {
            return section().getDouble("vertical-strength");
        }

        /** Effect radius in blocks */
        public static double radius() {
            return section().getDouble("radius");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "keraunos");
            }
            return section;
        }

        static void reload() { section = null; }
    }

    public static class Medkit {
        private static ConfigSection section;

        /** Range to target allies */
        public static int targetRange() {
            return section().getInt("target-range");
        }

        /** Cooldown in seconds */
        public static int cooldown() {
            return section().getInt("cooldown");
        }

        /** Total charges before depletion */
        public static int totalCharges() {
            return section().getInt("total-charges");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "medkit");
            }
            return section;
        }

        static void reload() { section = null; }
    }

    /**
     * Reloads all cached config sections.
     * Call this after reloading the config.
     */
    public static void reload() {
        WraithWater.reload();
        Keraunos.reload();
        Medkit.reload();
    }
}

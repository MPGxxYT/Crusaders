package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.Config;
import me.mortaldev.config2.ConfigSection;
import me.mortaldev.config2.ConfigManager;
import java.util.List;

/**
 * Type-safe wrapper for ctf config.
 * AUTO-GENERATED - DO NOT EDIT!
 *
 * Generated at: Sat Nov 29 20:24:11 CST 2025
 */
public final class CTF {
    private static final String CONFIG_NAME = "ctf";

    public static class Messages {
        private static ConfigSection section;

        /** Time warning message */
        public static String timeWarning() {
            return section().getString("time-warning");
        }

        /** Message when a player takes a flag */
        public static String flagTaken() {
            return section().getString("flag-taken");
        }

        /** Message when a player captures a flag */
        public static String flagCaptured() {
            return section().getString("flag-captured");
        }

        /** Message when the game ends in a draw */
        public static String gameDraw() {
            return section().getString("game-draw");
        }

        /** Message when a flag is returned */
        public static String flagReturned() {
            return section().getString("flag-returned");
        }

        /** Message when a team wins */
        public static String teamWin() {
            return section().getString("team-win");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "messages");
            }
            return section;
        }

        static void reload() { section = null; }
    }

    public static class Game {
        private static ConfigSection section;

        /** Minimum players needed to play */
        public static int minPlayers() {
            return section().getInt("min-players");
        }

        /** Allow teammates to damage eachother */
        public static boolean allowFriendlyFire() {
            return section().getBoolean("allow-friendly-fire");
        }

        /** Maximum players allowed in the game */
        public static int maxPlayers() {
            return section().getInt("max-players");
        }

        /** Maximum players per team */
        public static int maxPlayersPerTeam() {
            return section().getInt("max-players-per-team");
        }

        /** Total game time in SECONDS */
        public static int length() {
            return section().getInt("length");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "game");
            }
            return section;
        }

        static void reload() { section = null; }
    }

    public static class Debug {
        private static ConfigSection section;

        /** Enable verbose debug logging */
        public static boolean verboseLogging() {
            return section().getBoolean("verbose-logging");
        }

        /** Log when game phases change */
        public static boolean logPhaseTransitions() {
            return section().getBoolean("log-phase-transitions");
        }

        /** Log flag pickup/drop events */
        public static boolean logFlagEvents() {
            return section().getBoolean("log-flag-events");
        }

        /** Log flag capture events */
        public static boolean logCaptureEvents() {
            return section().getBoolean("log-capture-events");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "debug");
            }
            return section;
        }

        static void reload() { section = null; }
    }

    public static class Visuals {
        private static ConfigSection section;

        /** Enable sound effects */
        public static boolean soundEffects() {
            return section().getBoolean("sound-effects");
        }

        /** Enable particle effects */
        public static boolean particleEffects() {
            return section().getBoolean("particle-effects");
        }

        /** Radius of glowing spawn blocks. */
        public static int spawnGlowRadius() {
            return section().getInt("spawn-glow-radius");
        }

        private static ConfigSection section() {
            if (section == null) {
                section = ConfigManager.getInstance().getSection(CONFIG_NAME, "visuals");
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
        Messages.reload();
        Game.reload();
        Debug.reload();
        Visuals.reload();
    }
}

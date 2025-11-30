package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig
@GenerateWrapper
public class CTFConfigSchema extends ConfigSchema {

  public CTFConfigSchema() {
    super("ctf");

    header(
        """
            ====================================================================
                               CTF (Capture The Flag) - Shared Configuration
            ====================================================================
            This file contains ONLY shared game settings that don't belong to
            specific components. Component-specific settings are in:
              - resources/components/*.yml
              - resources/phases.yml
            ====================================================================""");

    section("game")
        .header("General Game Settings")
        .intValue("length", 900, Validator.min(0), "Total game time in SECONDS")
        .intValue("min-players", 2, Validator.min(1), "Minimum players needed to play")
        .intValue("max-players", 12, Validator.min(1), "Maximum players allowed in the game")
        .intValue("max-players-per-team", 6, Validator.min(1), "Maximum players per team")
        .boolValue("allow-friendly-fire", false, "Allow teammates to damage eachother");

    section("visuals")
        .header("Visual & Audio (General)")
        .intValue("spawn-glow-radius", 1, Validator.min(0), "Radius of glowing spawn blocks.")
        .boolValue("particle-effects", true, "Enable particle effects")
        .boolValue("sound-effects", true, "Enable sound effects");

    section("messages")
        .header(
            "Game Messages (Placeholders: {team_color}, {player_name}, {team}, {opposing_team_color}, {opposing_team}, {time})")
        .stringValue(
            "flag-taken",
            "{team_color}&l{player_name} &fhas taken the {opposing_team_color}&l{opposing_team} Flag",
            Validator.notNull(),
            "Message when a player takes a flag")
        .stringValue(
            "flag-returned",
            "{team_color}&l{team} Flag&f has been &2&lRETURNED&f.",
            Validator.notNull(),
            "Message when a flag is returned")
        .stringValue(
            "flag-captured",
            "{team_color}&l{player_name} &fhas captured the {opposing_team_color}&l{opposing_team} Flag",
            Validator.notNull(),
            "Message when a player captures a flag")
        .stringValue(
            "team-win",
            "&f&lGame Over! {team_color}{team} Team has won!",
            Validator.notNull(),
            "Message when a team wins")
        .stringValue(
            "game-draw",
            "&f&lGame Over! &3It's a draw!",
            Validator.notNull(),
            "Message when the game ends in a draw")
        .stringValue(
            "time-warning", "&e{time} remaining!", Validator.notNull(), "Time warning message");

    section("debug")
        .header("Debug Settings")
        .boolValue("log-phase-transitions", true, "Log when game phases change")
        .boolValue("log-flag-events", true, "Log flag pickup/drop events")
        .boolValue("log-capture-events", true, "Log flag capture events")
        .boolValue("verbose-logging", false, "Enable verbose debug logging");
  }
}

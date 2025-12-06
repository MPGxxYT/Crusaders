package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

import java.util.List;

@RegisterConfig
@GenerateWrapper
public class SidebarConfigSchema extends ConfigSchema {

  public SidebarConfigSchema() {
    super("sidebar");

    header(
        """
            ====================================================================
                                 Sidebar Configuration
            ====================================================================
            Configuration for scoreboard sidebars in different game states.
            Placeholders available:
              - %player_level%, %player_coins%, %player_credits%
              - %gamemode%, %map_name%, %player_count%, %max_players%
              - %player_team%, %updating_message%
              - %red_score%, %blue_score%, %red_flag_status%, %blue_flag_status%
              - %capture_point_type_X%, %capture_point_status_X%
            ====================================================================""");

    section("spawn-sidebar")
        .header("Spawn Lobby Sidebar")
        .stringValue("title", "&2&lCrusaders", Validator.notNull(), "Sidebar title")
        .stringListValue(
            "text",
            List.of(
                "&7&7&l&m                         &7",
                "&7&7&7&7",
                "&6&lLevel:&f %player_level%",
                "&7&7&7",
                "&e&lCoins:&f %player_coins%",
                "&7&7",
                "&3&lCredits:&f %player_credits%",
                "&7",
                "&7&l&m                         &7",
                "&f       womp-womp.net"),
            Validator.notNull(),
            "Sidebar lines");

    section("lobby-sidebar")
        .header("Game Lobby Sidebar")
        .stringValue("title", "&2&l%gamemode%", Validator.notNull(), "Sidebar title")
        .stringListValue(
            "text",
            List.of(
                "&7&7&l&m                         &7",
                "&7&o         Map: %map_name%",
                "&6&lPlayers:&7 %player_count%/%max_players%",
                "&7&7",
                "%updating_message%",
                "&7",
                "&7&l&m                         &7",
                "&f       womp-womp.net"),
            Validator.notNull(),
            "Sidebar lines");

    section("ctf-build-sidebar")
        .header("CTF Build Phase Sidebar")
        .stringValue("title", "&2&lCapture The Flag", Validator.notNull(), "Sidebar title")
        .stringListValue(
            "text",
            List.of(
                "&7&7&l&m                         &7",
                "&7&o         Map: %map_name%",
                "&6&lTeam:&7 %player_team%",
                "&7&7",
                "&6&lBuild Mode: %updating_message%",
                "&7",
                "&7&l&m                         &7",
                "&f       womp-womp.net"),
            Validator.notNull(),
            "Sidebar lines");

    section("ctf-pvp-sidebar")
        .header("CTF PvP Phase Sidebar")
        .stringValue("title", "&2&lCapture The Flag", Validator.notNull(), "Sidebar title")
        .stringListValue(
            "text",
            List.of(
                "&7&7&l&m                         &7",
                "&7&o         Map: %map_name%",
                "&c&lRed: %red_score%",
                "&9&lBlue: %blue_score%",
                "&7&7",
                "&c&lRed Flag: %red_flag_status%",
                "&9&lBlue Flag: %blue_flag_status%",
                "&7&c",
                "&6&l%capture_point_type_1%:&f %capture_point_status_1%",
                "&6&l%capture_point_type_2%:&f %capture_point_status_2%",
                "&7&a",
                "&7&l&m                         &7",
                "&f       womp-womp.net"),
            Validator.notNull(),
            "Sidebar lines");
  }
}

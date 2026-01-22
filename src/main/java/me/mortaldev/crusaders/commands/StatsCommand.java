package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import java.util.Map;
import java.util.Set;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.profile.stats.Category;
import me.mortaldev.crusaders.modules.profile.stats.StatHolder;
import me.mortaldev.crusaders.modules.profile.stats.StatType;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Command for viewing player statistics.
 *
 * <p>Usage:
 *
 * <ul>
 *   <li>/stats - View your own global stats
 *   <li>/stats {@literal <}player{@literal >} - View another player's global stats
 *   <li>/stats {@literal <}gamemode{@literal >} - View your stats for a specific gamemode
 *   <li>/stats {@literal <}player{@literal >} {@literal <}gamemode{@literal >} - View another player's stats for a gamemode
 * </ul>
 */
@CommandAlias("stats")
public class StatsCommand extends BaseCommand {
  
  private final ProfileManager profileManager;
  private final ClassesManager classesManager;

  public StatsCommand(ProfileManager profileManager, ClassesManager classesManager) {
    this.profileManager = profileManager;
    this.classesManager = classesManager;
  }

  /**
   * View your own global stats.
   */
  @Default
  public void onStats(Player player) {
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cCould not load your profile."));
      return;
    }

    displayGlobalStats(player, player.getName(), profile);
  }

  /**
   * View another player's global stats or your stats for a specific gamemode.
   */
  @Default
  @CommandCompletion("@allPlayers|CTF|KOTH|TDM @nothing")
  public void onStatsTarget(Player player, String target) {
    // Check if target is a gamemode
    Gamemode gamemode = parseGamemode(target);
    if (gamemode != null) {
      Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
      if (profile == null) {
        player.sendMessage(TextUtil.format("&cCould not load your profile."));
        return;
      }
      displayGamemodeStats(player, player.getName(), profile, gamemode);
      return;
    }

    // Otherwise treat as player name
    OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(target);
    if (!targetPlayer.hasPlayedBefore() && !targetPlayer.isOnline()) {
      player.sendMessage(TextUtil.format("&cPlayer not found: " + target));
      return;
    }

    Profile profile = profileManager.getByIDCreate(targetPlayer.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cThat player has no stats yet."));
      return;
    }

    displayGlobalStats(player, targetPlayer.getName(), profile);
  }

  /**
   * View stats for a specific gamemode (self or other player).
   */
  @Default
  @CommandCompletion("@allPlayers CTF|KOTH|TDM @nothing")
  public void onStatsTargetGamemode(Player player, String target, String gamemodeName) {
    Gamemode gamemode = parseGamemode(gamemodeName);
    if (gamemode == null) {
      player.sendMessage(TextUtil.format("&cInvalid gamemode. Use: CTF, KOTH, or TDM"));
      return;
    }

    OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(target);
    if (!targetPlayer.hasPlayedBefore() && !targetPlayer.isOnline()) {
      player.sendMessage(TextUtil.format("&cPlayer not found: " + target));
      return;
    }

    Profile profile = profileManager.getByIDCreate(targetPlayer.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cThat player has no stats yet."));
      return;
    }

    displayGamemodeStats(player, targetPlayer.getName(), profile, gamemode);
  }

  /**
   * View class stats for yourself.
   */
  @Subcommand("class")
  @CommandCompletion("@nothing")
  public void onClassStats(Player player) {
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cCould not load your profile."));
      return;
    }

    displayAllClassStats(player, player.getName(), profile);
  }

  /**
   * View class stats for a specific class or player.
   */
  @Subcommand("class")
  @CommandCompletion("@allPlayers @nothing")
  public void onClassStatsTarget(Player player, String target) {
    // Check if target is a class ID
    if (classesManager.getByID(target).isPresent()) {
      Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
      if (profile == null) {
        player.sendMessage(TextUtil.format("&cCould not load your profile."));
        return;
      }
      displayClassStats(player, player.getName(), profile, target);
      return;
    }

    // Otherwise treat as player name
    OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(target);
    if (!targetPlayer.hasPlayedBefore() && !targetPlayer.isOnline()) {
      player.sendMessage(TextUtil.format("&cPlayer or class not found: " + target));
      return;
    }

    Profile profile = profileManager.getByIDCreate(targetPlayer.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cThat player has no stats yet."));
      return;
    }

    displayAllClassStats(player, targetPlayer.getName(), profile);
  }

  /**
   * View class stats for a specific player and class.
   */
  @Subcommand("class")
  @CommandCompletion("@allPlayers @nothing")
  public void onClassStatsTargetClass(Player player, String target, String classId) {
    OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(target);
    if (!targetPlayer.hasPlayedBefore() && !targetPlayer.isOnline()) {
      player.sendMessage(TextUtil.format("&cPlayer not found: " + target));
      return;
    }

    Profile profile = profileManager.getByIDCreate(targetPlayer.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cThat player has no stats yet."));
      return;
    }

    displayClassStats(player, targetPlayer.getName(), profile, classId);
  }

  private Gamemode parseGamemode(String name) {
    try {
      return Gamemode.valueOf(name.toUpperCase());
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  private void displayGlobalStats(Player viewer, String targetName, Profile profile) {
    StatHolder global = profile.getStats().getGlobal();

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
    viewer.sendMessage(TextUtil.format("&6&l" + targetName + "'s Global Stats"));
    viewer.sendMessage(TextUtil.format("&8&m                                           "));

    // Combat stats
    viewer.sendMessage(TextUtil.format("&c&lCombat"));
    viewer.sendMessage(TextUtil.format("  &7Kills: &f" + global.getInt(StatType.KILLS)));
    viewer.sendMessage(TextUtil.format("  &7Deaths: &f" + global.getInt(StatType.DEATHS)));
    viewer.sendMessage(TextUtil.format("  &7Assists: &f" + global.getInt(StatType.ASSISTS)));
    viewer.sendMessage(TextUtil.format("  &7K/D Ratio: &f" + String.format("%.2f", global.getKDRatio())));
    viewer.sendMessage(TextUtil.format("  &7Damage Dealt: &f" + String.format("%.0f", global.getDouble(StatType.DAMAGE_DEALT))));

    // General stats
    viewer.sendMessage(TextUtil.format("&e&lGeneral"));
    viewer.sendMessage(TextUtil.format("  &7Games Played: &f" + global.getInt(StatType.GAMES_PLAYED)));
    viewer.sendMessage(TextUtil.format("  &7Wins: &f" + global.getInt(StatType.WINS)));
    viewer.sendMessage(TextUtil.format("  &7Losses: &f" + global.getInt(StatType.LOSSES)));
    viewer.sendMessage(TextUtil.format("  &7Win Rate: &f" + String.format("%.1f%%", global.getWinRate())));

    // Building stats
    viewer.sendMessage(TextUtil.format("&b&lBuilding"));
    viewer.sendMessage(TextUtil.format("  &7Blocks Placed: &f" + global.getInt(StatType.BLOCKS_PLACED)));
    viewer.sendMessage(TextUtil.format("  &7Blocks Broken: &f" + global.getInt(StatType.BLOCKS_BROKEN)));

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
    viewer.sendMessage(TextUtil.format("&7Use &f/stats <gamemode> &7for specific mode stats."));
  }

  private void displayGamemodeStats(Player viewer, String targetName, Profile profile, Gamemode gamemode) {
    StatHolder stats = profile.getStats(gamemode);

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
    viewer.sendMessage(TextUtil.format("&6&l" + targetName + "'s " + gamemode.getDisplayName() + " Stats"));
    viewer.sendMessage(TextUtil.format("&8&m                                           "));

    // Combat stats
    viewer.sendMessage(TextUtil.format("&c&lCombat"));
    viewer.sendMessage(TextUtil.format("  &7Kills: &f" + stats.getInt(StatType.KILLS)));
    viewer.sendMessage(TextUtil.format("  &7Deaths: &f" + stats.getInt(StatType.DEATHS)));
    viewer.sendMessage(TextUtil.format("  &7Assists: &f" + stats.getInt(StatType.ASSISTS)));
    viewer.sendMessage(TextUtil.format("  &7K/D Ratio: &f" + String.format("%.2f", stats.getKDRatio())));
    viewer.sendMessage(TextUtil.format("  &7Damage Dealt: &f" + String.format("%.0f", stats.getDouble(StatType.DAMAGE_DEALT))));
    viewer.sendMessage(TextUtil.format("  &7Damage Taken: &f" + String.format("%.0f", stats.getDouble(StatType.DAMAGE_TAKEN))));

    // Objective stats (gamemode specific)
    if (gamemode == Gamemode.CTF) {
      viewer.sendMessage(TextUtil.format("&d&lObjective"));
      viewer.sendMessage(TextUtil.format("  &7Flags Captured: &f" + stats.getInt(StatType.FLAGS_CAPTURED)));
      viewer.sendMessage(TextUtil.format("  &7Flags Taken: &f" + stats.getInt(StatType.FLAGS_TAKEN)));
      viewer.sendMessage(TextUtil.format("  &7Flags Returned: &f" + stats.getInt(StatType.FLAGS_RETURNED)));
    } else if (gamemode == Gamemode.KOTH) {
      viewer.sendMessage(TextUtil.format("&d&lObjective"));
      viewer.sendMessage(TextUtil.format("  &7Points Captured: &f" + stats.getInt(StatType.POINTS_CAPTURED)));
      long captureTimeSeconds = stats.getLong(StatType.CAPTURE_TIME) / 1000;
      viewer.sendMessage(TextUtil.format("  &7Capture Time: &f" + formatTime(captureTimeSeconds)));
    }

    // General stats
    viewer.sendMessage(TextUtil.format("&e&lGeneral"));
    viewer.sendMessage(TextUtil.format("  &7Games Played: &f" + stats.getInt(StatType.GAMES_PLAYED)));
    viewer.sendMessage(TextUtil.format("  &7Wins: &f" + stats.getInt(StatType.WINS)));
    viewer.sendMessage(TextUtil.format("  &7Losses: &f" + stats.getInt(StatType.LOSSES)));
    viewer.sendMessage(TextUtil.format("  &7Win Rate: &f" + String.format("%.1f%%", stats.getWinRate())));
    long timePlayedSeconds = stats.getLong(StatType.TIME_PLAYED) / 1000;
    viewer.sendMessage(TextUtil.format("  &7Time Played: &f" + formatTime(timePlayedSeconds)));

    // Building stats
    viewer.sendMessage(TextUtil.format("&b&lBuilding"));
    viewer.sendMessage(TextUtil.format("  &7Blocks Placed: &f" + stats.getInt(StatType.BLOCKS_PLACED)));
    viewer.sendMessage(TextUtil.format("  &7Blocks Broken: &f" + stats.getInt(StatType.BLOCKS_BROKEN)));

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
  }

  private void displayAllClassStats(Player viewer, String targetName, Profile profile) {
    Set<String> classIds = profile.getStats().getAllClassIds();

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
    viewer.sendMessage(TextUtil.format("&6&l" + targetName + "'s Class Stats"));
    viewer.sendMessage(TextUtil.format("&8&m                                           "));

    if (classIds.isEmpty()) {
      viewer.sendMessage(TextUtil.format("&7No class stats recorded yet."));
      viewer.sendMessage(TextUtil.format("&8&m                                           "));
      return;
    }

    for (String classId : classIds) {
      StatHolder global = profile.getStats().getClassStatsGlobal(classId);
      String className = getClassName(classId);

      viewer.sendMessage(TextUtil.format("&a&l" + className));
      viewer.sendMessage(TextUtil.format("  &7K/D/A: &f" + global.getInt(StatType.KILLS) +
          "/" + global.getInt(StatType.DEATHS) + "/" + global.getInt(StatType.ASSISTS)));
      viewer.sendMessage(TextUtil.format("  &7K/D Ratio: &f" + String.format("%.2f", global.getKDRatio())));
      viewer.sendMessage(TextUtil.format("  &7Damage Dealt: &f" + String.format("%.0f", global.getDouble(StatType.DAMAGE_DEALT))));
    }

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
    viewer.sendMessage(TextUtil.format("&7Use &f/stats class <classId> &7for detailed stats."));
  }

  private void displayClassStats(Player viewer, String targetName, Profile profile, String classId) {
    String className = getClassName(classId);
    StatHolder global = profile.getStats().getClassStatsGlobal(classId);

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
    viewer.sendMessage(TextUtil.format("&6&l" + targetName + "'s " + className + " Stats"));
    viewer.sendMessage(TextUtil.format("&8&m                                           "));

    // Global class stats
    viewer.sendMessage(TextUtil.format("&e&lGlobal (All Gamemodes)"));
    viewer.sendMessage(TextUtil.format("  &7Kills: &f" + global.getInt(StatType.KILLS)));
    viewer.sendMessage(TextUtil.format("  &7Deaths: &f" + global.getInt(StatType.DEATHS)));
    viewer.sendMessage(TextUtil.format("  &7Assists: &f" + global.getInt(StatType.ASSISTS)));
    viewer.sendMessage(TextUtil.format("  &7K/D Ratio: &f" + String.format("%.2f", global.getKDRatio())));
    viewer.sendMessage(TextUtil.format("  &7Damage Dealt: &f" + String.format("%.0f", global.getDouble(StatType.DAMAGE_DEALT))));
    viewer.sendMessage(TextUtil.format("  &7Damage Taken: &f" + String.format("%.0f", global.getDouble(StatType.DAMAGE_TAKEN))));

    // Per-gamemode breakdown
    for (Gamemode gamemode : Gamemode.values()) {
      StatHolder modeStats = profile.getStats().getClassStats(gamemode, classId);
      int kills = modeStats.getInt(StatType.KILLS);
      int deaths = modeStats.getInt(StatType.DEATHS);

      // Only show gamemodes with activity
      if (kills > 0 || deaths > 0) {
        viewer.sendMessage(TextUtil.format("&c&l" + gamemode.getDisplayName()));
        viewer.sendMessage(TextUtil.format("  &7K/D/A: &f" + kills + "/" + deaths + "/" + modeStats.getInt(StatType.ASSISTS)));
        viewer.sendMessage(TextUtil.format("  &7K/D Ratio: &f" + String.format("%.2f", modeStats.getKDRatio())));

        // Show objective stats for this gamemode
        if (gamemode == Gamemode.CTF) {
          int flags = modeStats.getInt(StatType.FLAGS_CAPTURED);
          if (flags > 0) {
            viewer.sendMessage(TextUtil.format("  &7Flags Captured: &f" + flags));
          }
        }
      }
    }

    viewer.sendMessage(TextUtil.format("&8&m                                           "));
  }

  private String getClassName(String classId) {
    return classesManager
        .getByID(classId)
        .map(Classes::getName)
        .orElse(classId);
  }

  private String formatTime(long totalSeconds) {
    if (totalSeconds < 60) {
      return totalSeconds + "s";
    } else if (totalSeconds < 3600) {
      long minutes = totalSeconds / 60;
      long seconds = totalSeconds % 60;
      return minutes + "m " + seconds + "s";
    } else {
      long hours = totalSeconds / 3600;
      long minutes = (totalSeconds % 3600) / 60;
      return hours + "h " + minutes + "m";
    }
  }
}

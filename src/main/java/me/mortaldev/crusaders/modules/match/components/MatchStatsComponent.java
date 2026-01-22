package me.mortaldev.crusaders.modules.match.components;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.profile.stats.StatHolder;
import me.mortaldev.crusaders.modules.profile.stats.StatType;
import org.bukkit.entity.Player;

/**
 * Tracks player statistics during a match. Stats are stored per-player and can be merged into
 * player profiles when the match ends.
 */
public class MatchStatsComponent<T extends MatchContext> extends AbstractMatchComponent<T> {

  private final Map<UUID, StatHolder> playerStats = new HashMap<>();
  private final Map<UUID, StatHolder> playerClassStats = new HashMap<>();
  private final Map<UUID, String> playerClasses = new HashMap<>();
  private final Gamemode gamemode;

  public MatchStatsComponent(Gamemode gamemode) {
    this.gamemode = gamemode;
  }

  /**
   * Sets the class a player is using for this match.
   * Should be called when the player spawns/respawns with their class.
   *
   * @param player The player
   * @param classId The class ID
   */
  public void setPlayerClass(Player player, String classId) {
    if (player != null && classId != null) {
      playerClasses.put(player.getUniqueId(), classId);
    }
  }

  /**
   * Gets the class a player is using for this match.
   *
   * @param player The player
   * @return The class ID, or null if not set
   */
  public String getPlayerClass(Player player) {
    return player != null ? playerClasses.get(player.getUniqueId()) : null;
  }

  /**
   * Gets the class stat holder for a player. Creates one if it doesn't exist.
   *
   * @param player The player
   * @return The player's class stats for this match
   */
  public StatHolder getClassStats(Player player) {
    return playerClassStats.computeIfAbsent(player.getUniqueId(), k -> new StatHolder());
  }

  // ========== Stat Operations ==========

  /**
   * Gets the stat holder for a player. Creates one if it doesn't exist.
   *
   * @param player The player
   * @return The player's match stats
   */
  public StatHolder getStats(Player player) {
    return playerStats.computeIfAbsent(player.getUniqueId(), k -> new StatHolder());
  }

  /**
   * Gets the stat holder for a player by UUID. Creates one if it doesn't exist.
   *
   * @param uuid The player's UUID
   * @return The player's match stats
   */
  public StatHolder getStats(UUID uuid) {
    return playerStats.computeIfAbsent(uuid, k -> new StatHolder());
  }

  /**
   * Adds to a stat for a player.
   *
   * @param player The player
   * @param type The stat type
   * @param amount The amount to add
   */
  public void add(Player player, StatType type, Number amount) {
    getStats(player).add(type, amount);
  }

  /**
   * Increments a stat by 1 for a player.
   *
   * @param player The player
   * @param type The stat type
   */
  public void increment(Player player, StatType type) {
    getStats(player).increment(type);
  }

  /**
   * Gets a specific stat value for a player.
   *
   * @param player The player
   * @param type The stat type
   * @return The stat value
   */
  public int getInt(Player player, StatType type) {
    return getStats(player).getInt(type);
  }

  /**
   * Gets a specific stat value for a player.
   *
   * @param player The player
   * @param type The stat type
   * @return The stat value
   */
  public double getDouble(Player player, StatType type) {
    return getStats(player).getDouble(type);
  }

  /**
   * Gets a specific stat value for a player.
   *
   * @param player The player
   * @param type The stat type
   * @return The stat value
   */
  public long getLong(Player player, StatType type) {
    return getStats(player).getLong(type);
  }

  // ========== Convenience Methods ==========

  /**
   * Records a kill for the killer and a death for the victim.
   *
   * @param killer The player who got the kill
   * @param victim The player who died
   */
  public void recordKill(Player killer, Player victim) {
    if (killer != null) {
      increment(killer, StatType.KILLS);
      getClassStats(killer).increment(StatType.KILLS);
    }
    if (victim != null) {
      increment(victim, StatType.DEATHS);
      getClassStats(victim).increment(StatType.DEATHS);
    }
  }

  /**
   * Records an assist for a player.
   *
   * @param player The player who assisted
   */
  public void recordAssist(Player player) {
    if (player != null) {
      increment(player, StatType.ASSISTS);
      getClassStats(player).increment(StatType.ASSISTS);
    }
  }

  /**
   * Records damage dealt and taken.
   *
   * @param attacker The player who dealt damage
   * @param victim The player who took damage
   * @param damage The amount of damage
   */
  public void recordDamage(Player attacker, Player victim, double damage) {
    if (attacker != null) {
      add(attacker, StatType.DAMAGE_DEALT, damage);
      getClassStats(attacker).add(StatType.DAMAGE_DEALT, damage);
    }
    if (victim != null) {
      add(victim, StatType.DAMAGE_TAKEN, damage);
      getClassStats(victim).add(StatType.DAMAGE_TAKEN, damage);
    }
  }

  /**
   * Records a flag capture.
   *
   * @param player The player who captured the flag
   */
  public void recordFlagCapture(Player player) {
    if (player != null) {
      increment(player, StatType.FLAGS_CAPTURED);
      getClassStats(player).increment(StatType.FLAGS_CAPTURED);
    }
  }

  /**
   * Records a flag pickup.
   *
   * @param player The player who picked up the flag
   */
  public void recordFlagTaken(Player player) {
    if (player != null) {
      increment(player, StatType.FLAGS_TAKEN);
      getClassStats(player).increment(StatType.FLAGS_TAKEN);
    }
  }

  /**
   * Records a flag return.
   *
   * @param player The player who returned the flag
   */
  public void recordFlagReturn(Player player) {
    if (player != null) {
      increment(player, StatType.FLAGS_RETURNED);
      getClassStats(player).increment(StatType.FLAGS_RETURNED);
    }
  }

  /**
   * Records a block placement.
   *
   * @param player The player who placed the block
   */
  public void recordBlockPlace(Player player) {
    if (player != null) {
      increment(player, StatType.BLOCKS_PLACED);
    }
  }

  /**
   * Records a block break.
   *
   * @param player The player who broke the block
   */
  public void recordBlockBreak(Player player) {
    if (player != null) {
      increment(player, StatType.BLOCKS_BROKEN);
    }
  }

  /**
   * Records a win for a player.
   *
   * @param player The player who won
   */
  public void recordWin(Player player) {
    if (player != null) {
      increment(player, StatType.WINS);
      increment(player, StatType.GAMES_PLAYED);
    }
  }

  /**
   * Records a loss for a player.
   *
   * @param player The player who lost
   */
  public void recordLoss(Player player) {
    if (player != null) {
      increment(player, StatType.LOSSES);
      increment(player, StatType.GAMES_PLAYED);
    }
  }

  /**
   * Adds time played for a player.
   *
   * @param player The player
   * @param milliseconds The time in milliseconds
   */
  public void addTimePlayed(Player player, long milliseconds) {
    if (player != null) {
      add(player, StatType.TIME_PLAYED, milliseconds);
    }
  }

  // ========== Profile Integration ==========

  /**
   * Merges all tracked match stats into player profiles. Should be called when the match ends.
   */
  public void mergeToProfiles() {
    ProfileManager profileManager = Main.getInstance().getServices().profiles();

    for (Map.Entry<UUID, StatHolder> entry : playerStats.entrySet()) {
      UUID playerId = entry.getKey();
      StatHolder matchStats = entry.getValue();

      Profile profile = profileManager.getByIDCreate(playerId.toString());
      if (profile != null) {
        // Merge gamemode stats
        profile.getStats(gamemode).merge(matchStats);

        // Merge class stats
        String classId = playerClasses.get(playerId);
        StatHolder classStats = playerClassStats.get(playerId);
        if (classId != null && classStats != null) {
          profile.getStats().getClassStats(gamemode, classId).merge(classStats);
        }

        profileManager.update(profile);
      }
    }
  }

  /**
   * Merges a single player's stats into their profile.
   *
   * @param player The player
   */
  public void mergeToProfile(Player player) {
    if (player == null) {
      return;
    }

    ProfileManager profileManager = Main.getInstance().getServices().profiles();
    UUID playerId = player.getUniqueId();
    StatHolder matchStats = playerStats.get(playerId);

    if (matchStats != null) {
      Profile profile = profileManager.getByIDCreate(playerId.toString());
      if (profile != null) {
        // Merge gamemode stats
        profile.getStats(gamemode).merge(matchStats);

        // Merge class stats
        String classId = playerClasses.get(playerId);
        StatHolder classStats = playerClassStats.get(playerId);
        if (classId != null && classStats != null) {
          profile.getStats().getClassStats(gamemode, classId).merge(classStats);
        }

        profileManager.update(profile);
      }
    }
  }

  // ========== Utility ==========

  /**
   * Gets the gamemode this component is tracking stats for.
   *
   * @return The gamemode
   */
  public Gamemode getGamemode() {
    return gamemode;
  }

  /**
   * Gets all player stats.
   *
   * @return Map of player UUID to their stats
   */
  public Map<UUID, StatHolder> getAllStats() {
    return new HashMap<>(playerStats);
  }

  /**
   * Checks if a player has any stats tracked.
   *
   * @param player The player
   * @return True if the player has stats
   */
  public boolean hasStats(Player player) {
    return playerStats.containsKey(player.getUniqueId());
  }

  /**
   * Clears all tracked stats.
   */
  public void clearAll() {
    playerStats.clear();
    playerClassStats.clear();
    playerClasses.clear();
  }

  /**
   * Clears stats for a specific player.
   *
   * @param player The player
   */
  public void clearPlayer(Player player) {
    if (player != null) {
      playerStats.remove(player.getUniqueId());
      playerClassStats.remove(player.getUniqueId());
      playerClasses.remove(player.getUniqueId());
    }
  }

  // ========== IMatchComponent Implementation ==========

  @Override
  public void initialize(T context) {
    // No initialization needed
  }

  @Override
  public void start(T context) {
    // Clear any leftover stats
    clearAll();
  }

  @Override
  public void end(T context) {
    // Merge stats to profiles when match ends
    mergeToProfiles();
  }

  @Override
  public void cleanup(T context) {
    // Clear all data
    clearAll();
  }

  @Override
  public String getComponentId() {
    return "match_stats";
  }
}

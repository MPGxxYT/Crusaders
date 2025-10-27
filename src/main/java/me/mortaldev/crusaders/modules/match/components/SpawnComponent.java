package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Generic spawn management component. Handles respawn timers, spawn locations, and spectator mode.
 *
 * @param <T> The team enum type
 */
public class SpawnComponent<T extends Enum<T>> extends AbstractMatchComponent<MatchContext> {

  private final Class<T> teamClass;
  private final int respawnDelay;
  private final boolean enableSpectatorMode;

  private final Map<T, Location> teamSpawnLocations;
  private final Map<UUID, T> playerTeams = new ConcurrentHashMap<>();
  private final Map<UUID, BukkitTask> respawnTimers = new ConcurrentHashMap<>();
  private final Set<UUID> deadPlayers = ConcurrentHashMap.newKeySet();

  private RespawnCallback<T> respawnCallback;
  private DeathCallback<T> deathCallback;

  public SpawnComponent(Class<T> teamClass, int respawnDelay, boolean enableSpectatorMode) {
    this.teamClass = teamClass;
    this.respawnDelay = respawnDelay;
    this.enableSpectatorMode = enableSpectatorMode;
    this.teamSpawnLocations = new EnumMap<>(teamClass);
  }

  @Override
  public String getComponentId() {
    return "spawn";
  }

  @Override
  public void initialize(MatchContext context) {
    // Initialize team spawn locations from context data
    for (T team : teamClass.getEnumConstants()) {
      Location spawnLoc = context.getData("spawn_" + team.name()).orElse(null);
      if (spawnLoc != null) {
        teamSpawnLocations.put(team, spawnLoc);
      }
    }
  }

  @Override
  public void start(MatchContext context) {
    // Nothing to do on start
  }

  @Override
  public void end(MatchContext context) {
    // Cancel all respawn timers
    for (BukkitTask task : respawnTimers.values()) {
      task.cancel();
    }
    respawnTimers.clear();

    // Respawn any dead players
    for (UUID uuid : deadPlayers) {
      Player player = Bukkit.getPlayer(uuid);
      if (player != null) {
        respawnPlayer(player);
      }
    }
    deadPlayers.clear();
  }

  @Override
  public void cleanup(MatchContext context) {
    teamSpawnLocations.clear();
    playerTeams.clear();
    respawnTimers.clear();
    deadPlayers.clear();
  }

  // ========== Spawn Location API ==========

  /**
   * Sets the spawn location for a team.
   *
   * @param team The team
   * @param location The spawn location
   */
  public void setTeamSpawnLocation(T team, Location location) {
    teamSpawnLocations.put(team, location);
  }

  /**
   * Gets the spawn location for a team.
   *
   * @param team The team
   * @return The spawn location, or null if not set
   */
  public Location getTeamSpawnLocation(T team) {
    return teamSpawnLocations.get(team);
  }

  /**
   * Gets the spawn location for a player based on their team.
   *
   * @param player The player
   * @return The spawn location, or null if player has no team or team has no spawn
   */
  public Location getPlayerSpawnLocation(Player player) {
    T team = playerTeams.get(player.getUniqueId());
    if (team == null) {
      return null;
    }
    return teamSpawnLocations.get(team);
  }

  /**
   * Sets the team for a player (required for spawn location lookup).
   *
   * @param player The player
   * @param team The team
   */
  public void setPlayerTeam(Player player, T team) {
    playerTeams.put(player.getUniqueId(), team);
  }

  // ========== Respawn API ==========

  /**
   * Handles player death. Starts respawn timer or enables spectator mode.
   *
   * @param player The player who died
   */
  public void handleDeath(Player player) {
    UUID uuid = player.getUniqueId();
    T team = playerTeams.get(uuid);

    if (team == null) {
      Main.log("Warning: Player " + player.getName() + " died but has no team assigned");
      return;
    }

    deadPlayers.add(uuid);

    // Notify death callback
    if (deathCallback != null) {
      deathCallback.onDeath(player, team);
    }

    // Enable spectator mode during respawn timer
    if (enableSpectatorMode) {
      player.setGameMode(GameMode.SPECTATOR);
    }

    // Start respawn timer
    BukkitTask task =
        Bukkit.getScheduler()
            .runTaskLater(
                Main.getInstance(),
                () -> {
                  respawnTimers.remove(uuid);
                  deadPlayers.remove(uuid);
                  respawnPlayer(player);
                },
                respawnDelay * 20L);

    respawnTimers.put(uuid, task);

    Main.log(
        "Player "
            + player.getName()
            + " will respawn in "
            + respawnDelay
            + " seconds on team "
            + team.name());
  }

  /**
   * Respawns a player at their team's spawn location.
   *
   * @param player The player to respawn
   */
  public void respawnPlayer(Player player) {
    UUID uuid = player.getUniqueId();
    T team = playerTeams.get(uuid);

    if (team == null) {
      Main.log("Warning: Cannot respawn " + player.getName() + " - no team assigned");
      return;
    }

    Location spawnLoc = teamSpawnLocations.get(team);
    if (spawnLoc == null) {
      Main.log(
          "Warning: Cannot respawn "
              + player.getName()
              + " - no spawn location for team "
              + team.name());
      return;
    }

    // Teleport to spawn
    player.teleport(spawnLoc);
    player.setGameMode(GameMode.SURVIVAL);
    player.setHealth(player.getMaxHealth());
    player.setFoodLevel(20);
    player.setSaturation(20f);

    // Notify respawn callback
    if (respawnCallback != null) {
      respawnCallback.onRespawn(player, team);
    }

    Main.log("Player " + player.getName() + " respawned on team " + team.name());
  }

  /**
   * Cancels a player's respawn timer and respawns them immediately.
   *
   * @param player The player
   */
  public void cancelRespawnTimer(Player player) {
    UUID uuid = player.getUniqueId();
    BukkitTask task = respawnTimers.remove(uuid);
    if (task != null) {
      task.cancel();
      deadPlayers.remove(uuid);
      respawnPlayer(player);
    }
  }

  /**
   * Checks if a player is currently dead (waiting to respawn).
   *
   * @param player The player
   * @return true if the player is dead
   */
  public boolean isPlayerDead(Player player) {
    return deadPlayers.contains(player.getUniqueId());
  }

  /**
   * Gets the remaining respawn time for a player in seconds.
   *
   * @param player The player
   * @return Remaining seconds, or 0 if not respawning
   */
  public int getRemainingRespawnTime(Player player) {
    BukkitTask task = respawnTimers.get(player.getUniqueId());
    if (task == null) {
      return 0;
    }
    // Bukkit doesn't provide a way to get remaining time, so we return the full delay
    // This could be improved with a custom timer system
    return respawnDelay;
  }

  // ========== Callbacks ==========

  /**
   * Sets the callback for when a player respawns.
   *
   * @param callback The callback
   */
  public void setRespawnCallback(RespawnCallback<T> callback) {
    this.respawnCallback = callback;
  }

  /**
   * Sets the callback for when a player dies.
   *
   * @param callback The callback
   */
  public void setDeathCallback(DeathCallback<T> callback) {
    this.deathCallback = callback;
  }

  // ========== Callback Interfaces ==========

  /** Callback for when a player respawns. */
  @FunctionalInterface
  public interface RespawnCallback<T> {
    void onRespawn(Player player, T team);
  }

  /** Callback for when a player dies. */
  @FunctionalInterface
  public interface DeathCallback<T> {
    void onDeath(Player player, T team);
  }
}

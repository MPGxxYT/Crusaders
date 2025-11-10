package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.SpawnComponentConfig;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Generic spawn management component. Handles respawn timers, spawn locations, and spectator mode.
 *
 * @param <T> The team enum type
 * @param <C> The match context type
 */
public class SpawnComponent<T extends Enum<T>, C extends MatchContext>
    extends AbstractMatchComponent<C> {

  private final Class<T> teamClass;
  private final SpawnComponentConfig config;

  private final Map<T, Location> teamSpawnLocations;
  private final Map<UUID, T> playerTeams = new ConcurrentHashMap<>();
  private final Map<UUID, BukkitTask> respawnTimers = new ConcurrentHashMap<>();
  private final Set<UUID> deadPlayers = ConcurrentHashMap.newKeySet();

  private RespawnCallback<T> respawnCallback;
  private DeathCallback<T> deathCallback;
  private SpectatorCheckProvider spectatorCheckProvider;
  private GameTimeProvider gameTimeProvider;

  public SpawnComponent(Class<T> teamClass, SpawnComponentConfig config) {
    this.teamClass = teamClass;
    this.config = config;
    this.teamSpawnLocations = new EnumMap<>(teamClass);
  }

  @Override
  public String getComponentId() {
    return "spawn";
  }

  @Override
  public void initialize(C context) {
    // Initialize team spawn locations from context data
    for (T team : teamClass.getEnumConstants()) {
      context
          .<Location>getData("spawn_" + team.name())
          .ifPresent(spawnLoc -> teamSpawnLocations.put(team, spawnLoc));
    }
  }

  @Override
  public void start(C context) {
    // Nothing to do on start
  }

  @Override
  public void end(C context) {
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
  public void cleanup(C context) {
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
   * Calculates the respawn delay based on game time.
   *
   * @return The respawn delay in seconds
   */
  public int calculateRespawnDelay() {
    int baseDelay = config.getRespawnDelay();

    // If scaling is disabled or no game time provider, use base delay
    if (!config.isScalingEnabled() || gameTimeProvider == null) {
      return baseDelay;
    }

    // Get elapsed game time in seconds
    int elapsedSeconds = gameTimeProvider.getElapsedGameTimeSeconds();

    // Calculate time elapsed in minutes (as a double for precision)
    double elapsedMinutes = elapsedSeconds / 60.0;

    // Get interval configuration
    double intervalMinutes = config.getScalingIntervalMinutes();
    double secondsPerInterval = config.getScalingSecondsPerInterval();

    // Calculate how many intervals have passed
    double intervalsPassed = Math.floor(elapsedMinutes / intervalMinutes);

    // Calculate additional delay
    double additionalDelay = intervalsPassed * secondsPerInterval;

    // Round final result to nearest integer
    return (int) Math.round(baseDelay + additionalDelay);
  }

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
    if (config.isSpectatorMode()) {
      player.setGameMode(GameMode.SPECTATOR);
    }

    // Calculate scaled respawn delay
    int respawnDelay = calculateRespawnDelay();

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

    Main.debugLog(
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

    spawnPlayer(player, team);

    // Notify respawn callback
    if (respawnCallback != null) {
      respawnCallback.onRespawn(player, team);
    }

    Main.log("Player " + player.getName() + " respawned on team " + team.name());
  }

  public void spawnPlayer(Player player, T team) {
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
    player.setHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
    player.setFoodLevel(20);
    player.setSaturation(20f);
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
   * Checks if a player is dead or spectating.
   *
   * @param player The player
   * @return true if the player is dead or spectating
   */
  private boolean isPlayerDeadOrSpectating(Player player) {
    if (isPlayerDead(player)) {
      return true;
    }
    if (spectatorCheckProvider != null) {
      return spectatorCheckProvider.isSpectating(player);
    }
    return false;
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
    return config.getRespawnDelay();
  }

  /**
   * Handles a player falling below the death floor.
   * If player is dead or PVP is disabled, teleports to spawn.
   * Otherwise, kills the player.
   *
   * @param player The player who fell
   * @param allowPVP Whether PVP is currently allowed
   */
  public void handleDeathFloorFall(Player player, boolean allowPVP) {
    // Check if player is already dead/spectating to prevent repeated death triggers
    if (isPlayerDeadOrSpectating(player)) {
      return;
    }

    if (!allowPVP) {
      // Teleport to spawn if PVP is disabled
      Location spawnLoc = getPlayerSpawnLocation(player);
      if (spawnLoc != null) {
        player.teleport(spawnLoc);
      } else {
        Main.warn("Cannot teleport " + player.getName() + " - no spawn location set");
      }
    } else {
      // Kill the player if PVP is enabled
      player.setHealth(0);
    }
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

  /**
   * Sets the provider for checking if a player is spectating.
   *
   * @param provider The provider
   */
  public void setSpectatorCheckProvider(SpectatorCheckProvider provider) {
    this.spectatorCheckProvider = provider;
  }

  /**
   * Sets the provider for getting elapsed game time.
   *
   * @param provider The provider
   */
  public void setGameTimeProvider(GameTimeProvider provider) {
    this.gameTimeProvider = provider;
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

  /** Provider for checking if a player is spectating. */
  @FunctionalInterface
  public interface SpectatorCheckProvider {
    boolean isSpectating(Player player);
  }

  /** Provider for getting elapsed game time in seconds. */
  @FunctionalInterface
  public interface GameTimeProvider {
    /**
     * Gets the elapsed game time in seconds.
     *
     * @return The elapsed game time in seconds
     */
    int getElapsedGameTimeSeconds();
  }
}

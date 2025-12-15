package me.mortaldev.crusaders.modules.spectator;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.spectate.SpectatorTargetMenu;
import me.mortaldev.crusaders.menus.classes.ClassSelectionMenu;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Central manager for all spectator functionality.
 *
 * <p>This singleton manages spectator sessions, camera modes, target switching, and integrates all
 * spectator-related components. It provides a unified API for starting/stopping spectator mode and
 * handles all spectator state.
 */
public class SpectatorManager {

  private static SpectatorManager instance;

  // Session tracking (raw type since we manage sessions with different team types)
  @SuppressWarnings("rawtypes")
  private final Map<UUID, SpectatorSession> sessions = new ConcurrentHashMap<>();

  // Update tasks
  private final Map<UUID, BukkitTask> updateTasks = new ConcurrentHashMap<>();
  private final Map<UUID, BukkitTask> actionBarTasks = new ConcurrentHashMap<>();

  // Camera controller
  private final PlayerCameraController cameraController;

  private SpectatorManager() {
    this.cameraController = new PlayerCameraController();
  }

  public static SpectatorManager getInstance() {
    if (instance == null) {
      instance = new SpectatorManager();
    }
    return instance;
  }

  // ========== Session Management ==========

  /**
   * Starts spectating as a DEAD_PLAYER (restricted to teammates).
   *
   * @param spectator The player who died
   * @param match The match they're in
   * @param team Their team (for filtering targets)
   * @param respawnTimeSeconds Time until respawn in seconds
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public <T extends Enum<T> & me.mortaldev.crusaders.modules.match.components.TeamComponent.ITeamData>
      void spectateAsDeadPlayer(
          Player spectator, Match<?> match, T team, int respawnTimeSeconds) {
    if (spectator == null || match == null) {
      Main.warn("Cannot start spectating: spectator or match is null");
      return;
    }

    Main.debugLog(
        "Starting DEAD_PLAYER spectating for "
            + spectator.getName()
            + " with respawn time: "
            + respawnTimeSeconds
            + "s");

    // Create session
    SpectatorSession session =
        new SpectatorSession(spectator.getUniqueId(), SpectatorType.DEAD_PLAYER, match);
    session.setPlayerTeam(team);
    session.setRespawnTime(System.currentTimeMillis() + (respawnTimeSeconds * 1000L));

    // Save player state
    session.savePlayerState(spectator);

    // Get valid targets (teammates only)
    Set<Player> validTargets = TargetFilter.getValidTargets(session);

    if (validTargets.isEmpty()) {
      // No teammates available - use fallback mode
      Main.debugLog(
          "No teammates available for "
              + spectator.getName()
              + ", using fallback spectator mode");
      startFallbackMode(spectator, session);
      return;
    }

    // Pick first valid target
    Player target = validTargets.iterator().next();
    session.setCurrentTarget(target);

    // Store session
    sessions.put(spectator.getUniqueId(), session);

    // Set up spectator mode
    cameraController.setupSpectatorMode(spectator);
    cameraController.lockCamera(spectator, target);

    // Hide spectator from all players in the match
    match.getLobby().getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), spectator));

    // Start update and action bar tasks
    startUpdateTask(spectator);
    startActionBarTask(spectator);

    Main.debugLog(
        "Started DEAD_PLAYER spectating for "
            + spectator.getName()
            + ", target: "
            + target.getName());
  }

  /**
   * Starts spectating as a NON_PARTICIPANT (can see all players).
   *
   * @param spectator The player spectating
   * @param match The match to spectate
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void spectateAsNonParticipant(Player spectator, Match<?> match) {
    if (spectator == null || match == null) {
      Main.warn("Cannot start spectating: spectator or match is null");
      return;
    }

    Main.debugLog("Starting NON_PARTICIPANT spectating for " + spectator.getName());

    // Create session (no team restriction for non-participants)
    SpectatorSession session =
        new SpectatorSession(spectator.getUniqueId(), SpectatorType.NON_PARTICIPANT, match);

    // Save player state
    session.savePlayerState(spectator);

    // Get valid targets (all players)
    Set<Player> validTargets = TargetFilter.getValidTargets(session);

    if (validTargets.isEmpty()) {
      // No players available - use fallback mode
      Main.debugLog("No players available, using fallback spectator mode");
      startFallbackMode(spectator, session);
      return;
    }

    // Pick first valid target
    Player target = validTargets.iterator().next();
    session.setCurrentTarget(target);

    // Store session
    sessions.put(spectator.getUniqueId(), session);

    // Set up spectator mode
    cameraController.setupSpectatorMode(spectator);
    cameraController.lockCamera(spectator, target);

    // Hide spectator from all players in the match
    match.getLobby().getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), spectator));

    // Start update and action bar tasks
    startUpdateTask(spectator);
    startActionBarTask(spectator);

    Main.debugLog(
        "Started NON_PARTICIPANT spectating for "
            + spectator.getName()
            + ", target: "
            + target.getName());
  }

  /**
   * Starts spectating as EXTERNAL (from outside match, can see all players).
   *
   * @param spectator The player spectating
   * @param match The match to spectate
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void spectateAsExternal(Player spectator, Match<?> match) {
    if (spectator == null || match == null) {
      Main.warn("Cannot start spectating: spectator or match is null");
      return;
    }

    Main.debugLog("Starting EXTERNAL spectating for " + spectator.getName());

    // Create session (no team restriction for external spectators)
    SpectatorSession session =
        new SpectatorSession(spectator.getUniqueId(), SpectatorType.EXTERNAL, match);

    // Save player state
    session.savePlayerState(spectator);

    // Get valid targets (all players)
    Set<Player> validTargets = TargetFilter.getValidTargets(session);

    if (validTargets.isEmpty()) {
      spectator.sendMessage(TextUtil.format("&cNo players available to spectate in that match."));
      return;
    }

    // Pick first valid target
    Player target = validTargets.iterator().next();
    session.setCurrentTarget(target);

    // Store session
    sessions.put(spectator.getUniqueId(), session);

    // Teleport to match world if needed
    if (!spectator.getWorld().equals(match.getLobby().getWorld())) {
      spectator.teleport(match.getLobby().getWorld().getSpawnLocation());
    }

    // Set up spectator mode
    cameraController.setupSpectatorMode(spectator);
    cameraController.lockCamera(spectator, target);

    // Hide spectator from all players in the match
    match.getLobby().getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), spectator));

    // Start update and action bar tasks
    startUpdateTask(spectator);
    startActionBarTask(spectator);

    spectator.sendMessage(
        TextUtil.format(
            "&7You are now spectating &e"
                + match.getLobby().getId()
                + "&7. Press &eF &7for player menu."));

    Main.debugLog(
        "Started EXTERNAL spectating for "
            + spectator.getName()
            + ", target: "
            + target.getName());
  }

  /**
   * Starts spectating as EXTERNAL with a specific target player.
   *
   * <p>This method allows you to specify which player to spectate, with an optional delay before
   * the camera locks to the target.
   *
   * @param spectator The player who will spectate
   * @param target The player to spectate
   * @param delayTicks Delay in ticks before locking camera (5-10 ticks recommended)
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void spectateAsExternal(Player spectator, Player target, int delayTicks) {
    if (spectator == null || target == null) {
      Main.warn("Cannot start spectating: spectator or target is null");
      return;
    }

    // Get the target's match
    Match<?> match = getMatchFromPlayer(target);
    if (match == null) {
      spectator.sendMessage(TextUtil.format("&cThat player is not in a match."));
      return;
    }

    spectateAsExternal(spectator, target, match, delayTicks);
  }

  /**
   * Starts spectating as EXTERNAL with a specific target player and match.
   *
   * <p>This method allows you to specify which player to spectate and which match, with an
   * optional delay before the camera locks to the target.
   *
   * @param spectator The player who will spectate
   * @param target The player to spectate
   * @param match The match to spectate
   * @param delayTicks Delay in ticks before locking camera (5-10 ticks recommended)
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public void spectateAsExternal(Player spectator, Player target, Match<?> match, int delayTicks) {
    if (spectator == null || target == null || match == null) {
      Main.warn("Cannot start spectating: spectator, target, or match is null");
      return;
    }

    Main.debugLog(
        "Starting EXTERNAL spectating for "
            + spectator.getName()
            + " targeting "
            + target.getName()
            + " with "
            + delayTicks
            + " tick delay");

    // Create session (no team restriction for external spectators)
    SpectatorSession session =
        new SpectatorSession(spectator.getUniqueId(), SpectatorType.EXTERNAL, match);

    // Save player state
    session.savePlayerState(spectator);

    // Validate that target is in the match and alive
    Set<Player> validTargets = TargetFilter.getValidTargets(session);
    if (!validTargets.contains(target)) {
      spectator.sendMessage(
          TextUtil.format("&cThat player cannot be spectated (offline, dead, or spectating)."));
      return;
    }

    // Set target
    session.setCurrentTarget(target);

    // Store session
    sessions.put(spectator.getUniqueId(), session);

    spectator.sendMessage(
        TextUtil.format(
            "&7Preparing to spectate &e"
                + target.getName()
                + "&7 in &e"
                + match.getLobby().getId()
                + "&7..."));

    // Teleport to match world if needed, then set up after teleport completes
    boolean needsTeleport = !spectator.getWorld().equals(match.getLobby().getWorld());

    if (needsTeleport) {
      spectator.teleport(match.getLobby().getWorld().getSpawnLocation());
      // Wait for teleport to complete before setting up spectator mode
      org.bukkit.Bukkit.getScheduler()
          .runTaskLater(
              Main.getInstance(),
              () -> {
                if (spectator.isOnline() && sessions.containsKey(spectator.getUniqueId())) {
                  setupExternalSpectator(spectator, target, match, session, delayTicks);
                }
              },
              20L); // Wait 20 ticks (1 second) for teleport to complete
    } else {
      // Already in same world, set up immediately
      setupExternalSpectator(spectator, target, match, session, delayTicks);
    }

    Main.debugLog(
        "Started EXTERNAL spectating for "
            + spectator.getName()
            + ", target: "
            + target.getName()
            + " (delayed "
            + delayTicks
            + " ticks)");
  }

  /**
   * Helper method to set up external spectator after teleportation.
   */
  @SuppressWarnings("rawtypes")
  private void setupExternalSpectator(
      Player spectator, Player target, Match<?> match, SpectatorSession session, int delayTicks) {

    // Set up spectator mode
    cameraController.setupSpectatorMode(spectator);

    // Hide spectator from all players in the match
    match.getLobby().getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), spectator));

    // Lock camera after delay
    Bukkit.getScheduler()
        .runTaskLater(
            Main.getInstance(),
            () -> {
              // Verify spectator is still online and still spectating
              if (spectator.isOnline() && sessions.containsKey(spectator.getUniqueId())) {
                // Verify target is still valid
                Set<Player> currentValidTargets = TargetFilter.getValidTargets(session);
                if (currentValidTargets.contains(target)) {
                  cameraController.lockCamera(spectator, target);
                  spectator.sendMessage(
                      TextUtil.format("&7Now spectating: &e" + target.getName()));
                } else {
                  // Target no longer valid - find another
                  if (!currentValidTargets.isEmpty()) {
                    Player fallbackTarget = currentValidTargets.iterator().next();
                    session.setCurrentTarget(fallbackTarget);
                    cameraController.lockCamera(spectator, fallbackTarget);
                    spectator.sendMessage(
                        TextUtil.format(
                            "&7Target unavailable. Now spectating: &e" + fallbackTarget.getName()));
                  } else {
                    spectator.sendMessage(TextUtil.format("&cNo players available to spectate."));
                    stopSpectating(spectator);
                    return;
                  }
                }

                // Start update and action bar tasks
                startUpdateTask(spectator);
                startActionBarTask(spectator);
              }
            },
            delayTicks);
  }

  /**
   * Gets the match a player is currently in.
   *
   * @param player The player to check
   * @return The match the player is in, or null if not in a match
   */
  private Match<?> getMatchFromPlayer(Player player) {
    me.mortaldev.crusaders.modules.lobby.Lobby lobby =
        me.mortaldev.crusaders.modules.lobby.LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null) {
      return null;
    }
    return lobby.getMatch();
  }

  /**
   * Stops spectating and returns the player to normal state.
   *
   * @param spectator The spectator to stop
   */
  public void stopSpectating(Player spectator) {
    if (spectator == null) {
      return;
    }

    UUID spectatorId = spectator.getUniqueId();
    SpectatorSession session = sessions.remove(spectatorId);

    if (session == null) {
      return; // Not spectating
    }

    Main.debugLog("Stopping spectating for " + spectator.getName());

    // Stop tasks
    stopTasks(spectatorId);

    // Clean up camera
    cameraController.cleanup(spectator);

    // Restore player state
    session.restorePlayerState(spectator);

    // Show spectator to all players again
    session
        .getMatch()
        .getLobby()
        .getPlayers()
        .forEach(p -> p.showPlayer(Main.getInstance(), spectator));

    // Clear action bar
    spectator.sendActionBar(Component.empty());

    Main.debugLog("Stopped spectating for " + spectator.getName());
  }

  // ========== Camera Mode Management ==========

  /**
   * Sets the camera mode for a spectator.
   *
   * @param spectator The spectator
   * @param mode The camera mode to set
   */
  public void setCameraMode(Player spectator, CameraMode mode) {
    SpectatorSession session = getSession(spectator);
    if (session == null) {
      return;
    }

    // Check if player can use this mode
    if (mode == CameraMode.FREE_CAM && !session.canUseFreeCam()) {
      spectator.sendMessage(
          TextUtil.format("&cYou cannot use free cam while waiting to respawn!"));
      return;
    }

    // Apply camera mode
    session.setCameraMode(mode);

    if (mode == CameraMode.PLAYER_CAM) {
      // Switch to player cam
      Player target = session.getCurrentTarget();
      if (target == null) {
        // No target - find one
        Set<Player> validTargets = TargetFilter.getValidTargets(session);
        if (!validTargets.isEmpty()) {
          target = validTargets.iterator().next();
          session.setCurrentTarget(target);
        }
      }

      if (target != null) {
        cameraController.setupSpectatorMode(spectator);
        cameraController.lockCamera(spectator, target);
        spectator.sendMessage(
            TextUtil.format("&7Locked camera to &e" + target.getName()));
      }

    } else {
      // Switch to free cam
      cameraController.setupFreeCamMode(spectator);
      session.setCurrentTarget(null);
      spectator.sendMessage(TextUtil.format("&d&lFree Cam Mode &aenabled!"));
    }

    Main.debugLog(
        "Set camera mode for " + spectator.getName() + " to " + mode);
  }

  // ========== Target Management ==========

  /**
   * Sets the current spectate target.
   *
   * @param spectator The spectator
   * @param target The player to spectate
   */
  public void setTarget(Player spectator, Player target) {
    SpectatorSession session = getSession(spectator);
    if (session == null) {
      return;
    }

    // Validate target
    if (!TargetFilter.canSpectate(session, target)) {
      spectator.sendMessage(TextUtil.format("&cYou cannot spectate that player."));
      return;
    }

    // Switch to PLAYER_CAM if in FREE_CAM
    if (session.getCameraMode() == CameraMode.FREE_CAM) {
      setCameraMode(spectator, CameraMode.PLAYER_CAM);
    }

    // Update target
    session.setCurrentTarget(target);
    cameraController.lockCamera(spectator, target);

    Main.debugLog(
        "Set spectate target for " + spectator.getName() + " to " + target.getName());
  }

  /**
   * Switches to the next valid target.
   *
   * @param spectator The spectator
   */
  public void switchToNextTarget(Player spectator) {
    SpectatorSession session = getSession(spectator);
    if (session == null) {
      return;
    }

    // Only works in PLAYER_CAM mode
    if (session.getCameraMode() != CameraMode.PLAYER_CAM) {
      return;
    }

    Set<Player> validTargets = TargetFilter.getValidTargets(session);

    if (validTargets.isEmpty()) {
      // No valid targets
      if (session.getType() == SpectatorType.DEAD_PLAYER) {
        // Dead players can't use free cam - use fallback
        startFallbackMode(spectator, session);
      } else {
        // Others can switch to free cam
        setCameraMode(spectator, CameraMode.FREE_CAM);
      }
      return;
    }

    // Get current target
    Player currentTarget = session.getCurrentTarget();
    List<Player> targetList = new ArrayList<>(validTargets);

    // Find next target
    int currentIndex = targetList.indexOf(currentTarget);
    int nextIndex = (currentIndex + 1) % targetList.size();
    Player nextTarget = targetList.get(nextIndex);

    // Update target
    session.setCurrentTarget(nextTarget);
    cameraController.lockCamera(spectator, nextTarget);

    Main.debugLog(
        "Switched spectate target for "
            + spectator.getName()
            + " to "
            + nextTarget.getName());
  }

  // ========== Query Methods ==========

  /**
   * Checks if a player is currently spectating.
   *
   * @param player The player to check
   * @return true if the player is spectating
   */
  public boolean isSpectating(Player player) {
    return player != null && sessions.containsKey(player.getUniqueId());
  }

  /**
   * Gets the spectator session for a player.
   *
   * @param player The player
   * @return The spectator session, or null if not spectating
   */
  @SuppressWarnings("rawtypes")
  public SpectatorSession getSession(Player player) {
    return player != null ? sessions.get(player.getUniqueId()) : null;
  }

  /**
   * Opens the appropriate menu for a spectator based on their type.
   *
   * @param spectator The spectator
   */
  public void openSpectatorMenu(Player spectator) {
    SpectatorSession session = getSession(spectator);
    if (session == null) {
      return;
    }

    if (session.getType() == SpectatorType.DEAD_PLAYER) {
      // Open class selection for dead players
      GUIManager.getInstance().openGUI(new ClassSelectionMenu(), spectator);
    } else {
      // Open player selection for non-participants and external
      GUIManager.getInstance().openGUI(new SpectatorTargetMenu(session.getMatch()), spectator);
    }
  }

  // ========== Helper Methods ==========

  /** Fallback mode when no valid targets are available. */
  @SuppressWarnings("rawtypes")
  private void startFallbackMode(Player spectator, SpectatorSession session) {
    Main.log("Using fallback spectator mode for " + spectator.getName());

    // Store session if not already stored
    if (!sessions.containsKey(spectator.getUniqueId())) {
      sessions.put(spectator.getUniqueId(), session);
    }

    // Set to free cam mode so they can move around
    session.setCameraMode(CameraMode.FREE_CAM);
    session.setCurrentTarget(null);
    cameraController.setupFreeCamMode(spectator);

    // Hide from all players
    session
        .getMatch()
        .getLobby()
        .getPlayers()
        .forEach(p -> p.hidePlayer(Main.getInstance(), spectator));

    // Start update task to check for new targets becoming available
    if (!updateTasks.containsKey(spectator.getUniqueId())) {
      startUpdateTask(spectator);
    }

    // Start action bar task
    if (!actionBarTasks.containsKey(spectator.getUniqueId())) {
      startActionBarTask(spectator);
    }

    spectator.sendMessage(
        TextUtil.format("&7No teammates available to spectate. Using free cam until respawn..."));
  }

  /** Starts the update task that monitors target validity. */
  private void startUpdateTask(Player spectator) {
    UUID spectatorId = spectator.getUniqueId();

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!spectator.isOnline() || !sessions.containsKey(spectatorId)) {
              this.cancel();
              updateTasks.remove(spectatorId);
              return;
            }

            SpectatorSession session = sessions.get(spectatorId);
            if (session == null) {
              this.cancel();
              updateTasks.remove(spectatorId);
              return;
            }

            // Validate current target
            validateTarget(session);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Check every 0.25 seconds

    updateTasks.put(spectatorId, task);
  }

  /** Validates and updates target if necessary. */
  @SuppressWarnings("rawtypes")
  private void validateTarget(SpectatorSession session) {
    Player spectator = org.bukkit.Bukkit.getPlayer(session.getSpectatorId());
    if (spectator == null) {
      return;
    }

    Set<Player> validTargets = TargetFilter.getValidTargets(session);

    // Check current mode
    if (session.getCameraMode() == CameraMode.PLAYER_CAM) {
      // In PLAYER_CAM mode - validate current target
      Player currentTarget = session.getCurrentTarget();

      if (currentTarget == null || !validTargets.contains(currentTarget)) {
        // Find new target
        if (validTargets.isEmpty()) {
          // No valid targets
          if (session.getType() == SpectatorType.DEAD_PLAYER) {
            startFallbackMode(spectator, session);
          } else {
            setCameraMode(spectator, CameraMode.FREE_CAM);
          }
        } else {
          // Switch to next valid target
          Player newTarget = validTargets.iterator().next();
          session.setCurrentTarget(newTarget);
          cameraController.lockCamera(spectator, newTarget);
        }
      }
    } else if (session.getCameraMode() == CameraMode.FREE_CAM && session.getType() == SpectatorType.DEAD_PLAYER) {
      // In FREE_CAM fallback mode - check if teammates became available
      if (!validTargets.isEmpty()) {
        // Teammates available! Switch back to PLAYER_CAM
        Player newTarget = validTargets.iterator().next();
        session.setCurrentTarget(newTarget);
        session.setCameraMode(CameraMode.PLAYER_CAM);
        cameraController.setupSpectatorMode(spectator);
        cameraController.lockCamera(spectator, newTarget);
        spectator.sendMessage(
            TextUtil.format("&7Teammate available! Now spectating: &e" + newTarget.getName()));
      }
    }
  }

  /** Starts the action bar task. */
  private void startActionBarTask(Player spectator) {
    UUID spectatorId = spectator.getUniqueId();

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!spectator.isOnline() || !sessions.containsKey(spectatorId)) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
              return;
            }

            SpectatorSession session = sessions.get(spectatorId);
            if (session == null) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
              return;
            }

            // Build and send action bar
            String message = buildActionBarMessage(session);
            spectator.sendActionBar(TextUtil.format(message));

            // Stop if respawn time expired
            if (session.hasRespawnTimer() && session.isRespawnTimeExpired()) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 10L); // Update every 0.5 seconds

    actionBarTasks.put(spectatorId, task);
  }

  /** Builds the action bar message based on session state. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private String buildActionBarMessage(SpectatorSession session) {
    Player spectator = org.bukkit.Bukkit.getPlayer(session.getSpectatorId());
    if (spectator == null) {
      return "";
    }

    StringBuilder message = new StringBuilder();

    // Spectating info with team color
    Player target = session.getCurrentTarget();
    if (target != null && target.isOnline()) {
      message.append("&7Spectating: ");

      // Get team component and format with team color
      var teamComponent = session.getMatch().getContext().getComponent("team").orElse(null);
      if (teamComponent instanceof me.mortaldev.crusaders.modules.match.components.TeamComponent) {
        var tc = (me.mortaldev.crusaders.modules.match.components.TeamComponent) teamComponent;
        var team = tc.getPlayerTeam(target);

        if (team instanceof me.mortaldev.crusaders.modules.match.components.TeamComponent.ITeamData) {
          var teamData = (me.mortaldev.crusaders.modules.match.components.TeamComponent.ITeamData) team;
          String teamColor = teamData.getColorCode();
          String teamName = teamData.getDisplayName();

          message.append(teamColor).append("&l").append(teamName)
                 .append(teamColor).append(" ").append(target.getName()).append(" &8| ");
        } else {
          // No team data - just show player name
          message.append("&e").append(target.getName()).append(" &8| ");
        }
      } else {
        // No team component - just show player name
        message.append("&e").append(target.getName()).append(" &8| ");
      }
    }

    // Controls based on type
    if (session.getType() == SpectatorType.DEAD_PLAYER) {
      message.append("&eF &7for class menu &8| &7Shift to switch");
      // Add respawn timer
      if (session.hasRespawnTimer()) {
        int seconds = session.getRespawnTimeSeconds();
        message.append(" &8| &eRespawning in &6").append(seconds).append("s");
      }
    } else {
      message.append("&eF &7for player menu &8| &7Shift to switch");
    }

    return message.toString();
  }

  /** Stops all tasks for a spectator. */
  private void stopTasks(UUID spectatorId) {
    // Stop update task
    BukkitTask updateTask = updateTasks.remove(spectatorId);
    if (updateTask != null && !updateTask.isCancelled()) {
      updateTask.cancel();
    }

    // Stop action bar task
    BukkitTask actionBarTask = actionBarTasks.remove(spectatorId);
    if (actionBarTask != null && !actionBarTask.isCancelled()) {
      actionBarTask.cancel();
    }
  }

  /** Cleans up all spectator sessions. Called on plugin disable. */
  public void cleanup() {
    Main.log("Cleaning up all spectator sessions...");

    // Stop all spectators
    new ArrayList<>(sessions.keySet())
        .forEach(
            uuid -> {
              Player player = org.bukkit.Bukkit.getPlayer(uuid);
              if (player != null) {
                stopSpectating(player);
              }
            });

    sessions.clear();
    updateTasks.clear();
    actionBarTasks.clear();

    Main.log("Spectator cleanup complete.");
  }
}

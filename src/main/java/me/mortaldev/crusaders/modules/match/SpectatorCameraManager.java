package me.mortaldev.crusaders.modules.match;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Manages spectator camera system for dead players. Uses ProtocolLib to lock camera to teammates.
 * Generic implementation that works with any match type.
 */
public class SpectatorCameraManager {

  private final Lobby lobby;
  private final ProtocolManager protocolManager;
  private final Function<Player, Set<Player>> teammateProvider;
  private final Function<Player, Location> spawnProvider;
  private final Function<Player, String> teamInfoProvider;

  // Maps dead player UUID -> current spectated target
  private final Map<UUID, Player> spectatorTargets = new ConcurrentHashMap<>();

  // Maps dead player UUID -> update task
  private final Map<UUID, BukkitTask> updateTasks = new ConcurrentHashMap<>();

  // Fallback mode tracking
  private final Set<UUID> fallbackMode = ConcurrentHashMap.newKeySet();

  // Track held item slot before spectating
  private final Map<UUID, Integer> previousHeldSlots = new ConcurrentHashMap<>();

  // Track respawn times and action bar tasks
  private final Map<UUID, Long> respawnTimes = new ConcurrentHashMap<>();
  private final Map<UUID, BukkitTask> actionBarTasks = new ConcurrentHashMap<>();

  /**
   * Creates a spectator camera manager.
   *
   * @param lobby The lobby where the match is taking place
   * @param teammateProvider Function that returns a set of teammates for a given player (excluding
   *     the player themselves)
   * @param spawnProvider Function that returns the spawn location for a player
   * @param teamInfoProvider Function that returns formatted team info for a player in the format
   *     "{TeamColor}&l{TeamDisplayName} {TeamColor}{PlayerName}" (nullable - returns
   *     "&7{PlayerName}" if no team)
   */
  public SpectatorCameraManager(
      Lobby lobby,
      Function<Player, Set<Player>> teammateProvider,
      Function<Player, Location> spawnProvider,
      Function<Player, String> teamInfoProvider) {
    this.lobby = lobby;
    this.teammateProvider = teammateProvider;
    this.spawnProvider = spawnProvider;
    this.teamInfoProvider = teamInfoProvider;
    this.protocolManager = ProtocolLibrary.getProtocolManager();
  }

  /**
   * Starts spectating mode for a dead player.
   *
   * @param deadPlayer The player who died
   * @param respawnTimeSeconds Time until respawn in seconds
   */
  public void startSpectating(Player deadPlayer, int respawnTimeSeconds) {
    if (deadPlayer == null || !deadPlayer.isOnline()) {
      return;
    }

    try {
      // Set respawn time first (needed for both normal and fallback mode)
      long respawnTimeMillis = System.currentTimeMillis() + (respawnTimeSeconds * 1000L);
      respawnTimes.put(deadPlayer.getUniqueId(), respawnTimeMillis);

      Main.debugLog("Starting spectating for " + deadPlayer.getName() + " with respawn time: " + respawnTimeSeconds + "s");

      // Get alive teammates
      Set<Player> teammates = teammateProvider.apply(deadPlayer);
      if (teammates == null) {
        teammates = new HashSet<>();
      }
      teammates.remove(deadPlayer);

      Main.debugLog("Teammates available for " + deadPlayer.getName() + ": " + teammates.size());

      if (teammates.isEmpty()) {
        // No teammates to spectate, use fallback mode
        Main.debugLog("No teammates found, using fallback mode for " + deadPlayer.getName());
        startFallbackMode(deadPlayer);
        return;
      }

      // Pick first alive teammate
      Player target = teammates.iterator().next();

      // Save current held slot
      previousHeldSlots.put(deadPlayer.getUniqueId(), deadPlayer.getInventory().getHeldItemSlot());

      // Clear inventory (no items needed, right-click opens class selector)
      deadPlayer.getInventory().clear();

      // Lock hotbar to slot 4 (empty slot, so no hand is visible)
      deadPlayer.getInventory().setHeldItemSlot(4);

      // Set to survival mode with flight
      deadPlayer.setGameMode(GameMode.SURVIVAL);
      deadPlayer.setAllowFlight(true);
      deadPlayer.setFlying(true);

      // Add invisibility effect to hide hand
      deadPlayer.addPotionEffect(
          new PotionEffect(
              PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

      // Hide from all players
      lobby.getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), deadPlayer));

      // Lock camera to teammate
      lockCameraToTarget(deadPlayer, target);
      spectatorTargets.put(deadPlayer.getUniqueId(), target);

      // Start action bar task
      Main.debugLog("Starting regular action bar task (with respawn timer) for " + deadPlayer.getName());
      startActionBarTask(deadPlayer);

      // Start update task to handle target changes (if target dies, switch to next teammate)
      startUpdateTask(deadPlayer);

    } catch (Exception e) {
      Main.severe("Error starting spectator mode for " + deadPlayer.getName() + ", using fallback");
      e.printStackTrace();
      startFallbackMode(deadPlayer);
    }
  }

  /**
   * Stops spectating mode and returns player to normal state.
   *
   * @param player The player to stop spectating
   */
  public void stopSpectating(Player player) {
    if (player == null) {
      return;
    }

    UUID playerId = player.getUniqueId();

    try {
      // Stop update task
      BukkitTask task = updateTasks.remove(playerId);
      if (task != null && !task.isCancelled()) {
        task.cancel();
      }

      // Stop action bar task
      BukkitTask actionBarTask = actionBarTasks.remove(playerId);
      if (actionBarTask != null && !actionBarTask.isCancelled()) {
        actionBarTask.cancel();
      }

      // Unlock camera
      unlockCamera(player);

      // Remove from tracking
      spectatorTargets.remove(playerId);
      fallbackMode.remove(playerId);
      respawnTimes.remove(playerId);

      // Restore held slot
      Integer previousSlot = previousHeldSlots.remove(playerId);
      if (previousSlot != null && previousSlot >= 0 && previousSlot < 9) {
        player.getInventory().setHeldItemSlot(previousSlot);
      }

      // Remove invisibility effect
      player.removePotionEffect(PotionEffectType.INVISIBILITY);

      // Show player to everyone again
      lobby.getPlayers().forEach(p -> p.showPlayer(Main.getInstance(), player));

      // Disable flight and set back to survival mode
      player.setFlying(false);
      player.setAllowFlight(false);
      player.setGameMode(GameMode.SURVIVAL);
      player.sendActionBar(Component.empty());

    } catch (Exception e) {
      Main.severe("Error stopping spectator mode for " + player.getName());
      e.printStackTrace();
    }
  }

  /** Cleans up all spectator states. */
  public void cleanup() {
    // Stop all update tasks
    updateTasks
        .values()
        .forEach(
            task -> {
              if (task != null && !task.isCancelled()) {
                task.cancel();
              }
            });

    // Stop all action bar tasks
    actionBarTasks
        .values()
        .forEach(
            task -> {
              if (task != null && !task.isCancelled()) {
                task.cancel();
              }
            });

    // Unlock all cameras
    spectatorTargets
        .keySet()
        .forEach(
            uuid -> {
              Player player = org.bukkit.Bukkit.getPlayer(uuid);
              if (player != null && player.isOnline()) {
                unlockCamera(player);
                player.setFlying(false);
                player.setAllowFlight(false);
                player.setGameMode(GameMode.SURVIVAL);
                lobby.getPlayers().forEach(p -> p.showPlayer(Main.getInstance(), player));
              }
            });

    updateTasks.clear();
    actionBarTasks.clear();
    spectatorTargets.clear();
    fallbackMode.clear();
    previousHeldSlots.clear();
    respawnTimes.clear();
  }

  /** Locks a player's camera to a target using ProtocolLib. */
  private void lockCameraToTarget(Player spectator, Player target) {
    PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.CAMERA);
    packet.getIntegers().write(0, target.getEntityId());
    protocolManager.sendServerPacket(spectator, packet);
  }

  /** Unlocks a player's camera. */
  private void unlockCamera(Player spectator) {
    PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.CAMERA);
    packet.getIntegers().write(0, spectator.getEntityId());
    protocolManager.sendServerPacket(spectator, packet);
  }

  /** Starts a task to display action bar messages to spectators. */
  private void startActionBarTask(Player spectator) {
    UUID spectatorId = spectator.getUniqueId();

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!spectator.isOnline() || !isSpectating(spectator)) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
              return;
            }

            Long respawnTime = respawnTimes.get(spectatorId);
            if (respawnTime == null) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
              return;
            }

            long timeLeft = respawnTime - System.currentTimeMillis();
            int secondsLeft = Math.max(0, (int) (timeLeft / 1000));

            // Get spectated player info
            Player target = spectatorTargets.get(spectatorId);
            String spectatingInfo = "";
            if (target != null && target.isOnline()) {
              String teamInfo = getPlayerTeamInfo(target);
              spectatingInfo = "&7Spectating: " + teamInfo + " &8| ";
            }

            // Build action bar message
            String message =
                spectatingInfo
                    + "&7Press &eF &7to change class &8| &7Shift to switch view &8| &eRespawning in &6"
                    + secondsLeft
                    + "s";
            Component actionBar = TextUtil.format(message);
            spectator.sendActionBar(actionBar);

            // Stop when time is up
            if (secondsLeft <= 0) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 10L); // Update every 0.5 seconds

    actionBarTasks.put(spectatorId, task);
  }

  /** Starts a task to monitor spectator state and update targets. */
  private void startUpdateTask(Player spectator) {
    UUID spectatorId = spectator.getUniqueId();

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!spectator.isOnline() || !spectatorTargets.containsKey(spectatorId)) {
              this.cancel();
              updateTasks.remove(spectatorId);
              return;
            }

            Player currentTarget = spectatorTargets.get(spectatorId);

            // Check if current target is still valid
            if (currentTarget == null || !currentTarget.isOnline() || currentTarget.isDead()) {
              // Find new target
              Set<Player> teammates = teammateProvider.apply(spectator);
              if (teammates == null) {
                teammates = new HashSet<>();
              }
              teammates.remove(spectator);

              if (teammates.isEmpty()) {
                // No more teammates, use fallback
                // First unlock camera and clear spectator target
                unlockCamera(spectator);
                spectatorTargets.remove(spectatorId);

                // Then start fallback mode
                startFallbackMode(spectator);
                this.cancel();
                updateTasks.remove(spectatorId);
                return;
              }

              // Switch to next alive teammate
              Player newTarget = teammates.iterator().next();
              lockCameraToTarget(spectator, newTarget);
              spectatorTargets.put(spectatorId, newTarget);
            }
          }
        }.runTaskTimer(
            Main.getInstance(), 0L, 5L); // Check every 0.25 seconds for instant switching

    updateTasks.put(spectatorId, task);
  }

  /** Fallback to simple spectator mode without camera lock. */
  private void startFallbackMode(Player player) {
    Main.log("Using fallback spectator mode for " + player.getName());

    UUID playerId = player.getUniqueId();
    fallbackMode.add(playerId);

    // Save current held slot if not already saved
    previousHeldSlots.putIfAbsent(playerId, player.getInventory().getHeldItemSlot());

    // Clear inventory (no items needed, right-click opens class selector)
    player.getInventory().clear();

    // Lock hotbar to slot 4 (empty slot, so no hand is visible)
    player.getInventory().setHeldItemSlot(4);

    // Set to survival mode with flight
    player.setGameMode(GameMode.SURVIVAL);
    player.setAllowFlight(true);
    player.setFlying(true);

    // Add invisibility effect to hide hand
    player.addPotionEffect(
        new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

    lobby.getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), player));

    // Teleport to spawn for spectating
    Location spawnLocation = spawnProvider.apply(player);
    if (spawnLocation != null) {
      player.teleport(spawnLocation);
    }

    // Start action bar task if not already running
    // Note: respawnTime should already be set by startSpectating()
    if (!actionBarTasks.containsKey(playerId)) {
      startActionBarTask(player);
    }
  }

  /**
   * Switches spectator to the next alive teammate.
   *
   * @param spectator The spectating player
   */
  public void switchToNextTeammate(Player spectator) {
    if (spectator == null || !spectatorTargets.containsKey(spectator.getUniqueId())) {
      return;
    }

    try {
      // Get current teammates
      Set<Player> teammates = teammateProvider.apply(spectator);
      if (teammates == null) {
        teammates = new HashSet<>();
      }
      teammates.remove(spectator);

      if (teammates.isEmpty()) {
        return; // No teammates to switch to
      }

      Player currentTarget = spectatorTargets.get(spectator.getUniqueId());

      // Convert to list for easier iteration
      List<Player> teammateList = new ArrayList<>(teammates);

      // Find current target index
      int currentIndex = teammateList.indexOf(currentTarget);

      // Get next target (wrap around if at the end)
      int nextIndex = (currentIndex + 1) % teammateList.size();
      Player nextTarget = teammateList.get(nextIndex);

      // Lock camera to new target
      lockCameraToTarget(spectator, nextTarget);
      spectatorTargets.put(spectator.getUniqueId(), nextTarget);

    } catch (Exception e) {
      Main.severe("Error switching spectate target for " + spectator.getName());
      e.printStackTrace();
    }
  }

  /**
   * Checks if a player is currently spectating (either camera locked or fallback mode).
   *
   * @param player The player to check
   * @return true if the player is spectating
   */
  public boolean isSpectating(Player player) {
    if (player == null) {
      return false;
    }
    UUID playerId = player.getUniqueId();
    return spectatorTargets.containsKey(playerId) || fallbackMode.contains(playerId);
  }

  /** Checks if a player is in fallback mode. */
  public boolean isInFallbackMode(Player player) {
    return player != null && fallbackMode.contains(player.getUniqueId());
  }

  /**
   * Checks if a spectating player has a respawn timer (i.e., they're a dead player, not a
   * non-participant spectator).
   *
   * @param player The player to check
   * @return true if the player is spectating with a respawn timer
   */
  public boolean hasRespawnTimer(Player player) {
    return player != null && respawnTimes.containsKey(player.getUniqueId());
  }

  /**
   * Starts spectating mode for a non-participant (no respawn timer). Allows spectating any player
   * in the lobby.
   *
   * @param spectator The player who wants to spectate
   */
  public void startNonParticipantSpectating(Player spectator) {
    if (spectator == null || !spectator.isOnline()) {
      return;
    }

    try {
      // Get all alive players in the lobby
      Set<Player> alivePlayers =
          lobby.getPlayers().stream()
              .filter(p -> !isSpectating(p))
              .collect(java.util.stream.Collectors.toSet());

      if (alivePlayers.isEmpty()) {
        // No one to spectate, use fallback mode
        startFallbackMode(spectator);
        return;
      }

      // Pick first alive player
      Player target = alivePlayers.iterator().next();

      // Save current held slot
      previousHeldSlots.put(spectator.getUniqueId(), spectator.getInventory().getHeldItemSlot());

      // Clear inventory
      spectator.getInventory().clear();

      // Lock hotbar to slot 4
      spectator.getInventory().setHeldItemSlot(4);

      // Set to survival mode with flight
      spectator.setGameMode(GameMode.SURVIVAL);
      spectator.setAllowFlight(true);
      spectator.setFlying(true);

      // Add invisibility effect to hide hand
      spectator.addPotionEffect(
          new PotionEffect(
              PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

      // Hide from all players
      lobby.getPlayers().forEach(p -> p.hidePlayer(Main.getInstance(), spectator));

      // Lock camera to target
      lockCameraToTarget(spectator, target);
      spectatorTargets.put(spectator.getUniqueId(), target);

      // Start action bar task (no respawn time for non-participants)
      Main.debugLog("Starting non-participant action bar task (no respawn timer) for " + spectator.getName());
      startNonParticipantActionBarTask(spectator);

      // Start update task to handle target changes
      startUpdateTask(spectator);

    } catch (Exception e) {
      Main.severe(
          "Error starting non-participant spectator mode for "
              + spectator.getName()
              + ", using fallback");
      e.printStackTrace();
      startFallbackMode(spectator);
    }
  }

  /** Starts a task to display action bar messages to non-participant spectators. */
  private void startNonParticipantActionBarTask(Player spectator) {
    UUID spectatorId = spectator.getUniqueId();

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!spectator.isOnline() || !isSpectating(spectator)) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
              return;
            }

            Player target = spectatorTargets.get(spectatorId);
            if (target == null || !target.isOnline()) {
              this.cancel();
              actionBarTasks.remove(spectatorId);
              return;
            }

            // Get target's team info if they're in a match
            String teamInfo = getPlayerTeamInfo(target);

            // Build action bar message
            String message =
                "&7Spectating: " + teamInfo + " &8| &7Shift to switch view";
            Component actionBar = TextUtil.format(message);
            spectator.sendActionBar(actionBar);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 10L); // Update every 0.5 seconds

    actionBarTasks.put(spectatorId, task);
  }

  /**
   * Gets formatted team info for a player using the team info provider.
   *
   * @param player The player to get team info for
   * @return Formatted string like "{TeamColor}&l{TeamDisplayName} {TeamColor}{Player}"
   */
  private String getPlayerTeamInfo(Player player) {
    if (teamInfoProvider != null) {
      String teamInfo = teamInfoProvider.apply(player);
      if (teamInfo != null && !teamInfo.isEmpty()) {
        return teamInfo;
      }
    }
    // Fallback if no team info provider or it returns null
    return "&7" + player.getName();
  }
}

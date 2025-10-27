package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/**
 * Generic ultimate spawning component. Manages ultimate item spawning at fixed locations with
 * configurable spawn times.
 */
public class UltimateComponent extends AbstractMatchComponent<MatchContext> {

  private final List<Location> spawnLocations;
  private final int spawnInterval;
  private final Material ultimateMaterial;
  private final String ultimateName;

  private final Map<Location, ArmorStand> activeUltimates = new ConcurrentHashMap<>();
  private final Set<UUID> playersWithUltimate = ConcurrentHashMap.newKeySet();
  private BukkitTask spawnTask;

  private UltimatePickupCallback pickupCallback;
  private UltimateSpawnCallback spawnCallback;

  public UltimateComponent(
      List<Location> spawnLocations,
      int spawnInterval,
      Material ultimateMaterial,
      String ultimateName) {
    this.spawnLocations = new ArrayList<>(spawnLocations);
    this.spawnInterval = spawnInterval;
    this.ultimateMaterial = ultimateMaterial;
    this.ultimateName = ultimateName;
  }

  @Override
  public String getComponentId() {
    return "ultimate";
  }

  @Override
  public void initialize(MatchContext context) {
    // Nothing to initialize
  }

  @Override
  public void start(MatchContext context) {
    // Spawn initial ultimates immediately
    for (Location loc : spawnLocations) {
      spawnUltimate(loc);
    }

    // Start periodic spawning task
    if (spawnInterval > 0) {
      spawnTask =
          Bukkit.getScheduler()
              .runTaskTimer(
                  Main.getInstance(),
                  () -> {
                    for (Location loc : spawnLocations) {
                      // Only spawn if no ultimate is currently at this location
                      if (!activeUltimates.containsKey(loc)) {
                        spawnUltimate(loc);
                      }
                    }
                  },
                  spawnInterval * 20L,
                  spawnInterval * 20L);
    }
  }

  @Override
  public void end(MatchContext context) {
    // Cancel spawn task
    if (spawnTask != null) {
      spawnTask.cancel();
      spawnTask = null;
    }

    // Remove all active ultimates
    for (ArmorStand stand : activeUltimates.values()) {
      if (stand != null && stand.isValid()) {
        stand.remove();
      }
    }
    activeUltimates.clear();
  }

  @Override
  public void cleanup(MatchContext context) {
    playersWithUltimate.clear();
  }

  // ========== Ultimate Spawn API ==========

  /**
   * Spawns an ultimate item at a specific location.
   *
   * @param location The location to spawn at
   */
  public void spawnUltimate(Location location) {
    // Remove existing ultimate at this location if present
    ArmorStand existing = activeUltimates.get(location);
    if (existing != null && existing.isValid()) {
      existing.remove();
    }

    // Spawn new armor stand with ultimate item
    ArmorStand stand =
        location
            .getWorld()
            .spawn(
                location,
                ArmorStand.class,
                as -> {
                  as.setVisible(false);
                  as.setGravity(false);
                  as.setInvulnerable(true);
                  as.setMarker(true);
                  as.setCustomName(ultimateName);
                  as.setCustomNameVisible(true);
                  as.getEquipment().setHelmet(new ItemStack(ultimateMaterial));
                });

    activeUltimates.put(location, stand);

    // Notify spawn callback
    if (spawnCallback != null) {
      spawnCallback.onUltimateSpawn(location);
    }

    Main.log("Ultimate spawned at " + formatLocation(location));
  }

  /**
   * Removes an ultimate item from a location.
   *
   * @param location The location to remove from
   */
  public void removeUltimate(Location location) {
    ArmorStand stand = activeUltimates.remove(location);
    if (stand != null && stand.isValid()) {
      stand.remove();
    }
  }

  /**
   * Handles a player picking up an ultimate.
   *
   * @param player The player who picked up the ultimate
   * @param location The location of the ultimate
   */
  public void handlePickup(Player player, Location location) {
    // Check if ultimate exists at location
    if (!activeUltimates.containsKey(location)) {
      return;
    }

    // Remove the ultimate
    removeUltimate(location);

    // Mark player as having ultimate
    playersWithUltimate.add(player.getUniqueId());

    // Give player the ultimate item
    player.getInventory().addItem(new ItemStack(ultimateMaterial, 1));

    // Notify pickup callback
    if (pickupCallback != null) {
      pickupCallback.onUltimatePickup(player, location);
    }

    Main.log("Player " + player.getName() + " picked up ultimate at " + formatLocation(location));
  }

  /**
   * Removes ultimate status from a player (e.g., when used).
   *
   * @param player The player
   */
  public void removePlayerUltimate(Player player) {
    playersWithUltimate.remove(player.getUniqueId());
  }

  // ========== Query API ==========

  /**
   * Checks if a player currently has an ultimate.
   *
   * @param player The player
   * @return true if the player has an ultimate
   */
  public boolean hasUltimate(Player player) {
    return playersWithUltimate.contains(player.getUniqueId());
  }

  /**
   * Checks if an ultimate is active at a location.
   *
   * @param location The location
   * @return true if an ultimate is at that location
   */
  public boolean hasUltimateAtLocation(Location location) {
    return activeUltimates.containsKey(location);
  }

  /**
   * Gets all active ultimate locations.
   *
   * @return Set of locations with active ultimates
   */
  public Set<Location> getActiveUltimateLocations() {
    return new HashSet<>(activeUltimates.keySet());
  }

  /**
   * Gets all configured spawn locations.
   *
   * @return List of spawn locations
   */
  public List<Location> getSpawnLocations() {
    return new ArrayList<>(spawnLocations);
  }

  /**
   * Adds a spawn location.
   *
   * @param location The location to add
   */
  public void addSpawnLocation(Location location) {
    spawnLocations.add(location);
  }

  /**
   * Removes a spawn location.
   *
   * @param location The location to remove
   */
  public void removeSpawnLocation(Location location) {
    spawnLocations.remove(location);
    removeUltimate(location);
  }

  // ========== Callbacks ==========

  /**
   * Sets the callback for when a player picks up an ultimate.
   *
   * @param callback The callback
   */
  public void setPickupCallback(UltimatePickupCallback callback) {
    this.pickupCallback = callback;
  }

  /**
   * Sets the callback for when an ultimate spawns.
   *
   * @param callback The callback
   */
  public void setSpawnCallback(UltimateSpawnCallback callback) {
    this.spawnCallback = callback;
  }

  // ========== Callback Interfaces ==========

  /** Callback for when a player picks up an ultimate. */
  @FunctionalInterface
  public interface UltimatePickupCallback {
    void onUltimatePickup(Player player, Location location);
  }

  /** Callback for when an ultimate spawns. */
  @FunctionalInterface
  public interface UltimateSpawnCallback {
    void onUltimateSpawn(Location location);
  }

  // ========== Helper Methods ==========

  private String formatLocation(Location loc) {
    return String.format(
        "(%d, %d, %d)", (int) loc.getX(), (int) loc.getY(), (int) loc.getZ());
  }
}

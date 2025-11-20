package me.mortaldev.crusaders.modules.match.components.flag;

import java.util.Objects;
import java.util.UUID;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.FlagComponentConfig;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Manages player-specific tracking for flag carriers. Handles: - Safe location tracking (for flag
 * drops) - Sneak-to-return progress - Task lifecycle management
 *
 * <p>This class is responsible for tracking a single player's interactions with flags, particularly
 * their ability to return dropped flags by sneaking.
 */
public class FlagCarrier {

  private final Player player;
  private final UUID playerId;
  private final FlagComponentConfig config;

  // Safe location tracking
  private Location lastSafeLocation;
  private BukkitTask safeLocationTracker;

  // Sneak-to-return state
  private int sneakTicks;
  private BukkitTask sneakTask;
  private Location sneakTargetLocation;

  /**
   * Creates a new FlagCarrier for a player.
   *
   * @param player The player
   * @param config The flag component configuration
   */
  public FlagCarrier(Player player, FlagComponentConfig config) {
    this.player = Objects.requireNonNull(player, "Player cannot be null");
    this.playerId = player.getUniqueId();
    this.config = Objects.requireNonNull(config, "Config cannot be null");
    this.sneakTicks = 0;
  }

  // ========== Safe Location Tracking ==========

  /**
   * Starts tracking safe locations for this player. Safe locations are where the flag can be
   * dropped safely (solid ground, not in void/lava/water).
   */
  public void startTracking() {
    stopTracking(); // Clean up any existing tracker

    safeLocationTracker =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!player.isOnline()) {
              this.cancel();
              safeLocationTracker = null;
              return;
            }

            Location loc = player.getLocation();
            if (isSafeLocation(loc)) {
              lastSafeLocation = loc.clone();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L);
  }

  /** Stops tracking safe locations for this player. */
  public void stopTracking() {
    if (safeLocationTracker != null && !safeLocationTracker.isCancelled()) {
      safeLocationTracker.cancel();
    }
    safeLocationTracker = null;
    lastSafeLocation = null;
  }

  /**
   * Checks if a location is safe for dropping a flag.
   *
   * @param loc The location to check
   * @return true if the location is safe
   */
  private boolean isSafeLocation(Location loc) {
    if (loc == null || loc.getWorld() == null) {
      return false;
    }

    Block blockBelow = loc.clone().subtract(0, 1, 0).getBlock();
    Material blockType = blockBelow.getType();

    return blockType.isSolid()
        && blockType != Material.WATER
        && blockType != Material.LAVA
        && loc.getY() > 0;
  }

  /**
   * Gets the last safe location for this player.
   *
   * @return The last safe location, or player's current location if none recorded
   */
  public Location getLastSafeLocation() {
    if (lastSafeLocation != null) {
      return lastSafeLocation.clone();
    }
    return player.getLocation();
  }

  // ========== Sneak-to-Return Progress ==========

  /**
   * Starts the sneak-to-return progress for this player.
   *
   * @param flagLocation The location of the dropped flag
   * @param teamColorCode The team color code for progress bar
   * @param teamColor The team color for particles
   * @param animator The animator for visual feedback
   * @param onComplete Callback when sneak duration is complete
   */
  public void startSneakProgress(
      Location flagLocation,
      String teamColorCode,
      Color teamColor,
      FlagAnimator animator,
      Runnable onComplete) {

    if (isSneaking()) {
      return; // Already sneaking
    }

    this.sneakTargetLocation = flagLocation;
    this.sneakTicks = 0;

    int requiredTicks = config.getSneakReturnTime() * 20; // Convert seconds to ticks
    int totalBars = 12; // Visual progress bars

    sneakTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            // Validation checks
            if (!player.isOnline()
                || !player.isSneaking()
                || player.getLocation().distance(sneakTargetLocation)
                    > config.getSneakReturnRadius()) {
              cancelSneakProgress();
              this.cancel();
              return;
            }

            sneakTicks += 5; // Increment by 5 ticks (0.25 seconds)

            // Calculate progress
            int filledBars = (sneakTicks * totalBars) / requiredTicks;
            filledBars = Math.min(filledBars, totalBars);

            // Show visual feedback
            if (filledBars < totalBars) {
              animator.showSneakProgress(player, filledBars, totalBars, teamColorCode);
              animator.showSneakParticles(player, teamColor);
            }

            // Check if complete
            if (sneakTicks >= requiredTicks) {
              onComplete.run();
              cancelSneakProgress();
              this.cancel();
            }
          }
        }.runTaskTimer(Main.getInstance(), 5L, 5L);
  }

  /** Cancels the current sneak-to-return progress. */
  public void cancelSneakProgress() {
    if (sneakTask != null && !sneakTask.isCancelled()) {
      sneakTask.cancel();
    }
    sneakTask = null;
    sneakTicks = 0;
    sneakTargetLocation = null;
  }

  /**
   * Gets the current sneak progress in ticks.
   *
   * @return The sneak progress in ticks
   */
  public int getSneakTicks() {
    return sneakTicks;
  }

  /**
   * Checks if this carrier is currently sneaking to return a flag.
   *
   * @return true if sneaking
   */
  public boolean isSneaking() {
    return sneakTask != null && !sneakTask.isCancelled();
  }

  // ========== Cleanup ==========

  /** Performs full cleanup of this FlagCarrier. Cancels all tasks and clears state. */
  public void cleanup() {
    stopTracking();
    cancelSneakProgress();
  }

  // ========== Getters ==========

  /**
   * Gets the player associated with this carrier.
   *
   * @return The player
   */
  public Player getPlayer() {
    return player;
  }

  /**
   * Gets the player's unique ID.
   *
   * @return The player UUID
   */
  public UUID getPlayerId() {
    return playerId;
  }
}

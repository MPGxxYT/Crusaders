package me.mortaldev.crusaders.modules.match.components.flag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.wrappers.FlagComponentWrapper;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Represents a single flag in the game. Manages all state and behavior for one team's flag
 * including: - Flag placement and location tracking - Carrier management - Visual displays (carried
 * and dropped) - Auto-return timer - State transitions
 *
 * @param <T> The team enum type
 */
public class FlagObject<T extends Enum<T> & FlagComponent.IFlagTeamData & TeamComponent.ITeamData> {

  private final T team;
  private final Location spawnLocation;
  private final World world;

  // Current state
  private Location currentLocation;
  private FlagComponent.FlagStatus status;
  private FlagCarrier carrier;

  // Visual elements
  private BlockDisplay carriedDisplay;
  private BukkitTask carriedDisplayTask;
  private TextDisplay droppedDisplay;
  private BukkitTask carrierActionBarTask;

  // Auto-return
  private AtomicInteger autoReturnTimer;
  private BukkitTask autoReturnTask;
  private Location droppedLocation;

  // Task tracking for cleanup
  private final List<BukkitTask> activeTasks;

  /**
   * Creates a new FlagObject.
   *
   * @param team The team this flag belongs to
   * @param spawnLocation The spawn location (home base) for this flag
   * @param world The world the flag exists in
   */
  public FlagObject(T team, Location spawnLocation, World world) {
    this.team = Objects.requireNonNull(team, "Team cannot be null");
    this.spawnLocation =
        Objects.requireNonNull(spawnLocation, "Spawn location cannot be null").clone();
    this.world = Objects.requireNonNull(world, "World cannot be null");

    this.currentLocation = this.spawnLocation.clone();
    this.status = FlagComponent.FlagStatus.SAFE;
    this.activeTasks = new ArrayList<>();
  }

  // ========== Flag Placement ==========

  /**
   * Places the flag at its spawn location.
   *
   * @param face The direction the flag should face
   */
  public void placeAtSpawn(BlockFace face) {
    placeAt(spawnLocation.clone(), face);
    this.currentLocation = spawnLocation.clone();
  }

  /**
   * Places the flag at a specific location.
   *
   * @param location The location to place the flag
   * @param face The direction the flag should face
   */
  public void placeAt(Location location, BlockFace face) {
    BlockData blockData =
        Bukkit.createBlockData(
            team.getFlagMaterial(),
            (oldData) -> {
              if (oldData instanceof Rotatable data) {
                data.setRotation(face);
              }
            });
    location.getBlock().setBlockData(blockData);
    this.currentLocation = location.clone();
  }

  // ========== Flag Lifecycle Operations ==========

  /**
   * Handles a player picking up this flag.
   *
   * @param carrier The FlagCarrier picking up the flag
   * @param animator The animator for visual effects
   */
  public void pickup(FlagCarrier carrier, FlagAnimator animator) {
    transitionTo(FlagComponent.FlagStatus.TAKEN);

    this.carrier = carrier;
    carrier.startTracking();

    // Clear any dropped state
    clearDroppedBlock();
    clearDroppedDisplay(animator);
    cancelAutoReturnTimer();
    droppedLocation = null;

    // Create carried display
    createCarriedDisplay(animator);

    // Play pickup effect
    animator.playPickupEffect(currentLocation, team.getColor(), world);
    animator.playPickupSound(currentLocation, world);

    this.currentLocation = carrier.getPlayer().getLocation();
  }

  /**
   * Drops the flag at a specific location.
   *
   * @param dropLocation The location to drop the flag
   * @param face The direction the flag should face
   * @param animator The animator for visual effects
   * @param teamPlayers Players on this flag's team (for display visibility)
   */
  public void drop(
      Location dropLocation,
      BlockFace face,
      FlagAnimator animator,
      Collection<Player> teamPlayers) {
    transitionTo(FlagComponent.FlagStatus.DROPPED);

    // Clear carried state
    clearCarriedDisplay(animator);
    if (carrier != null) {
      carrier.stopTracking();
      carrier = null;
    }

    // Place flag block
    placeAt(dropLocation.clone(), face);
    this.droppedLocation = dropLocation.clone();
    this.currentLocation = dropLocation.clone();

    // Create dropped display
    createDroppedDisplay(animator, teamPlayers);

    // Play drop effect
    animator.playDropEffect(dropLocation, team.getColor(), world);
    animator.playDropSound(dropLocation, world);
  }

  /**
   * Returns the flag to its spawn location.
   *
   * @param spawnFace The direction the flag should face at spawn
   * @param animator The animator for visual effects
   */
  public void returnToSpawn(BlockFace spawnFace, FlagAnimator animator) {
    transitionTo(FlagComponent.FlagStatus.SAFE);

    // Clear dropped state
    clearDroppedBlock();
    clearDroppedDisplay(animator);
    cancelAutoReturnTimer();

    // Clear carried state (in case flag was captured)
    clearCarriedDisplay(animator);
    if (carrier != null) {
      carrier.stopTracking();
      carrier = null;
    }

    // Place at spawn
    placeAt(spawnLocation, spawnFace);
    this.currentLocation = spawnLocation.clone();
    this.droppedLocation = null;

    // Play return effects
    animator.playReturnAnimation(spawnLocation, team.getColor(), world);
    animator.playReturnSound(spawnLocation, world);
  }

  // ========== Display Management ==========

  /**
   * Creates the carried display (flag on player's back).
   * Uses velocity-based positioning for accurate placement.
   * The flag is hidden from the carrier and they receive an action bar message instead.
   *
   * @param animator The animator
   */
  private void createCarriedDisplay(FlagAnimator animator) {
    if (carrier == null) {
      return;
    }

    clearCarriedDisplay(animator);

    carriedDisplay =
        animator.createCarriedDisplay(carrier.getPlayer(), team.getFlagMaterial(), world);
    if (carriedDisplay != null) {
      // Hide the flag from the carrier
      carrier.getPlayer().hideEntity(Main.getInstance(), carriedDisplay);

      carriedDisplayTask =
          animator.startCarriedDisplayUpdateTask(carriedDisplay, carrier.getPlayer());
      if (carriedDisplayTask != null) {
        activeTasks.add(carriedDisplayTask);
      }
    }

    // Start action bar task for the carrier
    startCarrierActionBar();
  }

  /**
   * Clears the carried display.
   * Removes passenger and cleans up entity.
   *
   * @param animator The animator
   */
  private void clearCarriedDisplay(FlagAnimator animator) {
    if (carriedDisplayTask != null) {
      animator.cancelTask(carriedDisplayTask);
      activeTasks.remove(carriedDisplayTask);
      carriedDisplayTask = null;
    }
    if (carriedDisplay != null) {
      // Remove from passenger before clearing
      if (carrier != null && carrier.getPlayer().isOnline()) {
        carrier.getPlayer().removePassenger(carriedDisplay);
      }
      animator.clearDisplay(carriedDisplay);
      carriedDisplay = null;
    }

    // Stop action bar task
    stopCarrierActionBar();
  }

  /**
   * Refreshes the carried display. Used when player invisibility state changes.
   * Removes and recreates the display based on current invisibility.
   *
   * @param animator The animator
   */
  public void refreshCarriedDisplay(FlagAnimator animator) {
    if (carrier == null) {
      return;
    }

    // Clear existing display
    clearCarriedDisplay(animator);

    // Recreate display (will check invisibility automatically)
    createCarriedDisplay(animator);
  }

  /**
   * Creates the dropped display (text above flag).
   *
   * @param animator The animator
   * @param teamPlayers Players on this flag's team
   */
  private void createDroppedDisplay(FlagAnimator animator, Collection<Player> teamPlayers) {
    clearDroppedDisplay(animator);

    if (currentLocation != null) {
      droppedDisplay = animator.createDroppedDisplay(currentLocation, world);
      if (droppedDisplay != null) {
        // Update visibility for team members
        Collection<Player> allPlayers = world.getPlayers();
        animator.updateTextDisplayVisibility(droppedDisplay, teamPlayers, allPlayers);
      }
    }
  }

  /**
   * Clears the dropped display.
   *
   * @param animator The animator
   */
  private void clearDroppedDisplay(FlagAnimator animator) {
    if (droppedDisplay != null) {
      animator.clearDisplay(droppedDisplay);
      droppedDisplay = null;
    }
  }

  // ========== Auto-Return Timer ==========

  /**
   * Starts the auto-return timer for this dropped flag.
   *
   * @param seconds Seconds until auto-return
   * @param animator The animator for visual feedback
   * @param teamPlayers Players on this flag's team (for ground circle visibility)
   * @param onComplete Callback when timer completes
   */
  public void startAutoReturnTimer(
      int seconds, FlagAnimator animator, Collection<Player> teamPlayers, Runnable onComplete) {
    cancelAutoReturnTimer();

    final int returnTimeTicks = seconds * 20;
    autoReturnTimer = new AtomicInteger(returnTimeTicks);

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            int currentTicksLeft = autoReturnTimer.get();
            int secondsLeft = currentTicksLeft / 20;

            // Show ground circle if enough time remains
            if (secondsLeft >= FlagComponentWrapper.Flags.preventSneakReturnFinalSeconds()) {
              animator.showReturnGroundCircle(currentLocation, team.getColor(), teamPlayers);
            }

            // Show countdown particles every second
            if (currentTicksLeft % 20 == 0) {
              animator.showReturnCountdownParticles(
                  currentLocation, team.getParticleType(), secondsLeft, world);
              animator.playWarningSound(currentLocation, world, secondsLeft);
            }

            // Check if timer complete
            if (currentTicksLeft <= 0) {
              onComplete.run();
              this.cancel();
              activeTasks.remove(this);
              autoReturnTask = null;
              autoReturnTimer = null;
              return;
            }

            autoReturnTimer.addAndGet(-10);
          }
        }.runTaskTimer(Main.getInstance(), 10L, 10L);

    autoReturnTask = task;
    activeTasks.add(task);
  }

  /** Cancels the auto-return timer. */
  public void cancelAutoReturnTimer() {
    if (autoReturnTask != null && !autoReturnTask.isCancelled()) {
      autoReturnTask.cancel();
      activeTasks.remove(autoReturnTask);
    }
    autoReturnTask = null;
    autoReturnTimer = null;
  }

  /**
   * Gets the seconds remaining on the auto-return timer.
   *
   * @return Seconds remaining, or -1 if no timer active
   */
  public int getAutoReturnSecondsRemaining() {
    if (autoReturnTimer == null) {
      return -1;
    }
    return autoReturnTimer.get() / 20;
  }

  /**
   * Checks if enough time remains on auto-return for sneak-to-return.
   *
   * @return true if sneak-to-return is allowed
   */
  public boolean canSneakReturn() {
    int secondsRemaining = getAutoReturnSecondsRemaining();
    return secondsRemaining == -1 || secondsRemaining >= FlagComponentWrapper.Flags.preventSneakReturnFinalSeconds();
  }

  // ========== State Management ==========

  /**
   * Transitions the flag to a new status with validation.
   *
   * @param newStatus The new status
   */
  private void transitionTo(FlagComponent.FlagStatus newStatus) {
    // Validate state transitions
    switch (status) {
      case SAFE -> {
        if (newStatus != FlagComponent.FlagStatus.TAKEN) {
          throw new IllegalStateException(
              "Safe flag can only be picked up (SAFE -> TAKEN), attempted: " + newStatus);
        }
      }
      case TAKEN -> {
        if (newStatus != FlagComponent.FlagStatus.DROPPED
            && newStatus != FlagComponent.FlagStatus.SAFE) {
          throw new IllegalStateException(
              "Carried flag can only be dropped or returned (TAKEN -> DROPPED/SAFE), attempted: "
                  + newStatus);
        }
      }
      case DROPPED -> {
        if (newStatus == FlagComponent.FlagStatus.DROPPED) {
          throw new IllegalStateException("Flag is already dropped");
        }
      }
    }
    this.status = newStatus;
  }

  // ========== Carrier Action Bar ==========

  /**
   * Starts the repeating action bar task for the carrier.
   * Shows them they are carrying the flag with team color.
   */
  private void startCarrierActionBar() {
    if (carrier == null) {
      return;
    }

    stopCarrierActionBar();

    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (carrier == null || !carrier.getPlayer().isOnline()) {
              this.cancel();
              activeTasks.remove(this);
              carrierActionBarTask = null;
              return;
            }

            // Format: "&fYou are carrying &c&lRed Team's&f Flag!"
            String teamColorCode = team.getColorCode();
            String teamName = team.getDisplayName();
            String message =
                String.format(
                    "&fYou are carrying %s&l%s Team's&f Flag!", teamColorCode, teamName);

            carrier.getPlayer().sendActionBar(TextUtil.format(message));
          }
        }.runTaskTimer(Main.getInstance(), 0L, 20L); // Update every second

    carrierActionBarTask = task;
    activeTasks.add(task);
  }

  /**
   * Stops the carrier action bar task.
   */
  private void stopCarrierActionBar() {
    if (carrierActionBarTask != null && !carrierActionBarTask.isCancelled()) {
      carrierActionBarTask.cancel();
      activeTasks.remove(carrierActionBarTask);
    }
    carrierActionBarTask = null;
  }

  // ========== Helper Methods ==========

  /** Clears the dropped flag block from the world. */
  private void clearDroppedBlock() {
    if (droppedLocation != null && droppedLocation.getWorld() != null) {
      Block droppedBlock = droppedLocation.getBlock();
      if (droppedBlock.getType() == team.getFlagMaterial()) {
        droppedBlock.setType(Material.AIR);
      }
    }
  }

  // ========== Cleanup ==========

  /**
   * Performs full cleanup of this flag. Cancels all tasks and removes all displays.
   *
   * @param animator The animator for display cleanup
   */
  public void cleanup(FlagAnimator animator) {
    // Cancel all active tasks
    for (BukkitTask task : new ArrayList<>(activeTasks)) {
      if (task != null && !task.isCancelled()) {
        task.cancel();
      }
    }
    activeTasks.clear();

    // Clear displays
    clearCarriedDisplay(animator);
    clearDroppedDisplay(animator);

    // Clear auto-return
    cancelAutoReturnTimer();

    // Clear carrier
    if (carrier != null) {
      carrier.stopTracking();
      carrier = null;
    }
  }

  // ========== Getters & State Queries ==========

  public T getTeam() {
    return team;
  }

  public FlagComponent.FlagStatus getStatus() {
    return status;
  }

  public Location getCurrentLocation() {
    return currentLocation != null ? currentLocation.clone() : null;
  }

  public Location getSpawnLocation() {
    return spawnLocation.clone();
  }

  public Location getDroppedLocation() {
    return droppedLocation != null ? droppedLocation.clone() : null;
  }

  public FlagCarrier getCarrier() {
    return carrier;
  }

  public boolean isHeldBy(Player player) {
    return carrier != null && carrier.getPlayer().equals(player);
  }

  public boolean isSafe() {
    return status == FlagComponent.FlagStatus.SAFE;
  }

  public boolean isTaken() {
    return status == FlagComponent.FlagStatus.TAKEN;
  }

  public boolean isDropped() {
    return status == FlagComponent.FlagStatus.DROPPED;
  }
}

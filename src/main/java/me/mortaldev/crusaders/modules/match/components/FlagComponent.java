package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.modules.match.ctf.FlagStatus;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Generic flag component for CTF-style game modes. Handles flag capture, dropping, returning, and
 * visual effects.
 *
 * @param <T> The team enum type
 */
public class FlagComponent<T extends Enum<T> & FlagComponent.IFlagTeamData>
    extends AbstractMatchComponent<MatchContext> {

  // Configuration
  private final Class<T> teamClass;
  private final double flagDisplayHeight;
  private final boolean enableAutoReturn;
  private final int autoReturnTime;
  private final int sneakReturnTime;
  private final double sneakReturnRadius;
  private final int preventSneakReturnFinalSeconds;

  // State tracking
  private final Map<T, FlagStatus> flagStatuses = new EnumMap<>(teamClass);
  private final Map<T, Player> flagHolders = new EnumMap<>(teamClass);
  private final Map<T, Location> droppedFlagLocations = new EnumMap<>(teamClass);
  private final Map<UUID, Location> lastSafeLocations = new HashMap<>();

  // Visual effects
  private final Map<T, BlockDisplay> flagDisplays = new EnumMap<>(teamClass);
  private final Map<T, BukkitTask> flagDisplayTasks = new EnumMap<>(teamClass);
  private final Map<T, org.bukkit.entity.TextDisplay> droppedFlagTextDisplays =
      new EnumMap<>(teamClass);

  // Auto-return mechanics
  private final Map<T, BukkitTask> flagAutoReturnTasks = new EnumMap<>(teamClass);
  private final Map<T, AtomicInteger> flagAutoReturnTimers = new EnumMap<>(teamClass);
  private final Map<UUID, Integer> playerSneakTimers = new HashMap<>();
  private final Map<UUID, BukkitTask> playerSneakTasks = new HashMap<>();
  private BukkitTask flagReturnCheckTask;

  // Tracking
  private final Map<UUID, BukkitTask> flagHolderTrackers = new HashMap<>();
  private BukkitTask flagIdleAnimationTask;

  // Callbacks (to be set by match implementation)
  private FlagCaptureCallback<T> captureCallback;
  private TeamComponent<T> teamComponent;

  public FlagComponent(
      Class<T> teamClass,
      double flagDisplayHeight,
      boolean enableAutoReturn,
      int autoReturnTime,
      int sneakReturnTime,
      double sneakReturnRadius,
      int preventSneakReturnFinalSeconds) {
    this.teamClass = teamClass;
    this.flagDisplayHeight = flagDisplayHeight;
    this.enableAutoReturn = enableAutoReturn;
    this.autoReturnTime = autoReturnTime;
    this.sneakReturnTime = sneakReturnTime;
    this.sneakReturnRadius = sneakReturnRadius;
    this.preventSneakReturnFinalSeconds = preventSneakReturnFinalSeconds;
  }

  @Override
  public String getComponentId() {
    return "flag";
  }

  @Override
  public void initialize(MatchContext context) {
    // Initialize flag statuses
    for (T team : teamClass.getEnumConstants()) {
      flagStatuses.put(team, FlagStatus.SAFE);
    }

    // Get team component reference
    context.getComponent("team").ifPresent(comp -> this.teamComponent = (TeamComponent<T>) comp);
  }

  @Override
  public void start(MatchContext context) {
    // Place flags at their spawn locations
    for (T team : teamClass.getEnumConstants()) {
      Location flagSpawn = getFlagSpawnLocation(team, context);
      if (flagSpawn != null) {
        placeFlag(flagSpawn, team);
      }
    }

    // Start idle animation
    startFlagIdleAnimation(context);

    // Start return check task if auto-return is enabled
    if (enableAutoReturn) {
      startFlagReturnCheckTask(context);
    }
  }

  @Override
  public void end(MatchContext context) {
    // Cancel all tasks
    if (flagIdleAnimationTask != null && !flagIdleAnimationTask.isCancelled()) {
      flagIdleAnimationTask.cancel();
    }
    if (flagReturnCheckTask != null && !flagReturnCheckTask.isCancelled()) {
      flagReturnCheckTask.cancel();
    }

    // Cancel all flag holder trackers
    flagHolderTrackers.values().forEach(task -> {
      if (task != null && !task.isCancelled()) {
        task.cancel();
      }
    });

    // Cancel all auto-return tasks
    flagAutoReturnTasks.values().forEach(task -> {
      if (task != null && !task.isCancelled()) {
        task.cancel();
      }
    });

    // Cancel all sneak tasks
    playerSneakTasks.values().forEach(task -> {
      if (task != null && !task.isCancelled()) {
        task.cancel();
      }
    });

    // Clear all displays
    for (T team : teamClass.getEnumConstants()) {
      clearFlagDisplay(team);
      removeDroppedFlagTextDisplay(team);
    }
  }

  @Override
  public void cleanup(MatchContext context) {
    flagStatuses.clear();
    flagHolders.clear();
    droppedFlagLocations.clear();
    lastSafeLocations.clear();
    flagDisplays.clear();
    flagDisplayTasks.clear();
    droppedFlagTextDisplays.clear();
    flagAutoReturnTasks.clear();
    flagAutoReturnTimers.clear();
    playerSneakTimers.clear();
    playerSneakTasks.clear();
    flagHolderTrackers.clear();
  }

  // ========== Flag Holder Management ==========

  /**
   * Sets a player as the flag holder for the opposing team.
   *
   * @param player The player who picked up the flag
   * @param team The team whose flag was picked up
   */
  public void setFlagHolder(Player player, T team) {
    flagHolders.put(team, player);
    setFlagStatus(team, FlagStatus.TAKEN);
    startTrackingFlagHolder(player);
    setFlagDisplay(player, team);
    removeDroppedFlagTextDisplay(team);
    droppedFlagLocations.remove(team);
    cancelFlagAutoReturnTimer(team);
  }

  /**
   * Clears the flag holder for a team.
   *
   * @param team The team whose flag holder to clear
   */
  public void clearFlagHolder(T team) {
    Player holder = flagHolders.remove(team);
    if (holder != null) {
      stopTrackingFlagHolder(holder);
    }
    clearFlagDisplay(team);
  }

  /**
   * Drops the flag at the player's last safe location.
   *
   * @param player The player dropping the flag
   */
  public void dropFlag(Player player) {
    Optional<T> flagTeam = getFlagHeldByPlayer(player);
    if (flagTeam.isEmpty()) {
      return;
    }

    T team = flagTeam.get();
    Location dropLocation =
        lastSafeLocations.getOrDefault(player.getUniqueId(), player.getLocation()).clone();
    float yaw = dropLocation.getYaw();
    BlockFace face = getBlockFaceFromYaw(yaw);

    clearFlagDisplay(team);
    clearFlagHolder(team);
    setFlagStatus(team, FlagStatus.DROPPED);
    placeFlag(dropLocation.clone(), face, team);
    createDroppedFlagTextDisplay(team, dropLocation.clone());

    if (enableAutoReturn) {
      startFlagAutoReturnTimer(team, dropLocation.clone());
    }
  }

  /**
   * Returns the flag to its spawn location.
   *
   * @param team The team whose flag to return
   * @param sendMessage Whether to send a message to players
   */
  public void returnFlag(T team, boolean sendMessage, MatchContext context) {
    setFlagStatus(team, FlagStatus.SAFE);
    Location flagSpawn = getFlagSpawnLocation(team, context);

    if (flagSpawn == null) {
      Main.warn("Cannot return flag - spawn location not found for team " + team.name());
      return;
    }

    if (sendMessage && context.getWorld() != null) {
      String message = getReturnMessage(team);
      context.getWorld().sendMessage(TextUtil.format(message));
      playFlagReturnSound(flagSpawn);
      playFlagReturnAnimation(flagSpawn, team);
    }

    // Clear old dropped flag block
    Location droppedLocation = droppedFlagLocations.get(team);
    if (droppedLocation != null && droppedLocation.getWorld() != null) {
      Block droppedBlock = droppedLocation.getBlock();
      if (droppedBlock.getType() == team.getFlagMaterial()) {
        droppedBlock.setType(Material.AIR);
      }
    }

    removeDroppedFlagTextDisplay(team);
    placeFlag(flagSpawn, team);
    droppedFlagLocations.remove(team);
    cancelFlagAutoReturnTimer(team);
  }

  // ========== Flag Placement ==========

  /**
   * Places a flag at a location.
   *
   * @param location The location to place the flag
   * @param team The team whose flag to place
   */
  public void placeFlag(Location location, T team) {
    BlockData blockData =
        Bukkit.createBlockData(
            team.getFlagMaterial(),
            (oldData) -> {
              if (oldData instanceof Rotatable data) {
                BlockFace blockFaceFromYaw = getBlockFaceFromYaw(location.getYaw());
                data.setRotation(blockFaceFromYaw);
              }
            });
    location.getBlock().setBlockData(blockData);
  }

  /**
   * Places a flag at a location with a specific facing direction.
   *
   * @param location The location to place the flag
   * @param face The direction the flag should face
   * @param team The team whose flag to place
   */
  public void placeFlag(Location location, BlockFace face, T team) {
    BlockData blockData =
        Bukkit.createBlockData(
            team.getFlagMaterial(),
            (oldData) -> {
              if (oldData instanceof Rotatable data) {
                data.setRotation(face);
              }
            });
    location.getBlock().setBlockData(blockData);
  }

  // ========== Flag Display (On Player's Back) ==========

  private void setFlagDisplay(Player player, T team) {
    if (player == null || team == null) {
      return;
    }

    clearFlagDisplay(team);

    World world = player.getWorld();
    Location spawnLoc = player.getLocation();

    // Calculate position behind player
    float bodyYaw = player.getBodyYaw();
    double angle = Math.toRadians(bodyYaw + 90);
    double offsetX = Math.cos(angle) * -0.3;
    double offsetZ = Math.sin(angle) * -0.3;
    spawnLoc.add(offsetX, flagDisplayHeight, offsetZ);

    BlockDisplay flagDisplay =
        world.spawn(
            spawnLoc,
            BlockDisplay.class,
            display -> {
              BlockData blockData = Bukkit.createBlockData(team.getFlagMaterial());
              display.setBlock(blockData);

              Vector3f scale = new Vector3f(1.0f, 1.0f, 0.1f);
              Vector3f translation = new Vector3f(-0.5f, 0f, -0.05f);
              AxisAngle4f leftRotation = new AxisAngle4f(0, 0, 0, 1);
              AxisAngle4f rightRotation = new AxisAngle4f(0, 0, 0, 1);

              Transformation transformation =
                  new Transformation(translation, leftRotation, scale, rightRotation);
              display.setTransformation(transformation);
              display.setBrightness(new Display.Brightness(15, 15));
              display.setViewRange(64.0f);
            });

    flagDisplays.put(team, flagDisplay);

    // Update task to follow player
    BukkitTask updateTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!player.isOnline() || flagDisplay.isDead()) {
              this.cancel();
              flagDisplayTasks.remove(team);
              return;
            }

            Location playerLoc = player.getLocation().clone();
            playerLoc.setPitch(0);
            playerLoc.setYaw(player.getBodyYaw());

            double angle = Math.toRadians(player.getBodyYaw() + 90);
            double offsetX = Math.cos(angle) * -0.3;
            double offsetZ = Math.sin(angle) * -0.3;

            playerLoc.add(offsetX, flagDisplayHeight, offsetZ);
            flagDisplay.teleport(playerLoc);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);

    flagDisplayTasks.put(team, updateTask);
  }

  private void clearFlagDisplay(T team) {
    BukkitTask task = flagDisplayTasks.remove(team);
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }

    BlockDisplay display = flagDisplays.remove(team);
    if (display != null && !display.isDead()) {
      display.remove();
    }
  }

  // ========== Flag Tracking ==========

  private void startTrackingFlagHolder(Player player) {
    if (player == null) {
      return;
    }

    UUID playerId = player.getUniqueId();
    stopTrackingFlagHolder(player);

    BukkitTask tracker =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!player.isOnline()) {
              this.cancel();
              flagHolderTrackers.remove(playerId);
              return;
            }

            Location loc = player.getLocation();
            if (isSafeLocation(loc)) {
              lastSafeLocations.put(playerId, loc.clone());
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L);

    flagHolderTrackers.put(playerId, tracker);
  }

  private void stopTrackingFlagHolder(Player player) {
    if (player == null) {
      return;
    }

    UUID playerId = player.getUniqueId();
    BukkitTask tracker = flagHolderTrackers.remove(playerId);
    if (tracker != null && !tracker.isCancelled()) {
      tracker.cancel();
    }
    lastSafeLocations.remove(playerId);
  }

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

  // ========== Auto-Return Mechanics ==========

  private void startFlagAutoReturnTimer(T team, Location dropLocation) {
    cancelFlagAutoReturnTimer(team);

    if (dropLocation == null || dropLocation.getWorld() == null) {
      return;
    }

    droppedFlagLocations.put(team, dropLocation);

    final int returnTimeTicks = autoReturnTime * 20;
    final AtomicInteger ticksRemaining = new AtomicInteger(returnTimeTicks);
    flagAutoReturnTimers.put(team, ticksRemaining);

    BukkitTask autoReturnTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            int currentTicksLeft = ticksRemaining.get();
            int secondsLeft = currentTicksLeft / 20;

            if (secondsLeft >= 3) {
              showFlagReturnGroundCircle(team, dropLocation);
            }

            if (currentTicksLeft % 20 == 0) {
              showFlagReturnTopParticles(team, dropLocation, secondsLeft);
            }

            if (currentTicksLeft <= 0) {
              // Return flag - need context, so store it
              MatchContext context = getContextFromData(team);
              if (context != null) {
                returnFlag(team, true, context);
              }
              this.cancel();
              flagAutoReturnTasks.remove(team);
              flagAutoReturnTimers.remove(team);
            }

            ticksRemaining.addAndGet(-10);
          }
        }.runTaskTimer(Main.getInstance(), 10L, 10L);

    flagAutoReturnTasks.put(team, autoReturnTask);
  }

  private void cancelFlagAutoReturnTimer(T team) {
    BukkitTask task = flagAutoReturnTasks.remove(team);
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }
    flagAutoReturnTimers.remove(team);
  }

  // ========== Visual Effects ==========

  private void createDroppedFlagTextDisplay(T team, Location flagLocation) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    removeDroppedFlagTextDisplay(team);

    World world = flagLocation.getWorld();
    Location textLocation = flagLocation.clone().add(0.5, 2.5, 0.5);

    org.bukkit.entity.TextDisplay textDisplay =
        world.spawn(
            textLocation,
            org.bukkit.entity.TextDisplay.class,
            display -> {
              display.text(TextUtil.format("&7&o[hold sneak to return]"));
              display.setBillboard(Display.Billboard.CENTER);
              display.setAlignment(org.bukkit.entity.TextDisplay.TextAlignment.CENTER);
              display.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
              display.setSeeThrough(false);
              display.setViewRange(32.0f);
              display.setBrightness(new Display.Brightness(15, 15));
            });

    droppedFlagTextDisplays.put(team, textDisplay);
  }

  private void removeDroppedFlagTextDisplay(T team) {
    org.bukkit.entity.TextDisplay textDisplay = droppedFlagTextDisplays.remove(team);
    if (textDisplay != null && !textDisplay.isDead()) {
      textDisplay.remove();
    }
  }

  private void showFlagReturnGroundCircle(T team, Location flagLocation) {
    // Implementation for ground circle particles
    // (Simplified - full implementation would match CTFPVPPhase)
  }

  private void showFlagReturnTopParticles(T team, Location flagLocation, int secondsRemaining) {
    // Implementation for top particles
    // (Simplified - full implementation would match CTFPVPPhase)
  }

  private void playFlagReturnSound(Location location) {
    if (location == null || location.getWorld() == null) {
      return;
    }
    World world = location.getWorld();
    world.playSound(location, Sound.ITEM_TRIDENT_RETURN, 1.2f, 1.0f);
    world.playSound(location, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
  }

  private void playFlagReturnAnimation(Location location, T team) {
    // Implementation for return animation
    // (Simplified - full implementation would match CTFPVPPhase)
  }

  private void startFlagIdleAnimation(MatchContext context) {
    // Implementation for idle flag animation
    // (Simplified - full implementation would match CTFPVPPhase)
  }

  private void startFlagReturnCheckTask(MatchContext context) {
    // Implementation for sneak-to-return check
    // (Simplified - full implementation would match CTFPVPPhase)
  }

  // ========== Helpers ==========

  private BlockFace getBlockFaceFromYaw(double yaw) {
    yaw = yaw % 360;
    if (yaw < 0) yaw += 360;

    if (yaw >= 348.75 || yaw < 11.25) return BlockFace.SOUTH;
    else if (yaw < 33.75) return BlockFace.SOUTH_SOUTH_WEST;
    else if (yaw < 56.25) return BlockFace.SOUTH_WEST;
    else if (yaw < 78.75) return BlockFace.WEST_SOUTH_WEST;
    else if (yaw < 101.25) return BlockFace.WEST;
    else if (yaw < 123.75) return BlockFace.WEST_NORTH_WEST;
    else if (yaw < 146.25) return BlockFace.NORTH_WEST;
    else if (yaw < 168.75) return BlockFace.NORTH_NORTH_WEST;
    else if (yaw < 191.25) return BlockFace.NORTH;
    else if (yaw < 213.75) return BlockFace.NORTH_NORTH_EAST;
    else if (yaw < 236.25) return BlockFace.NORTH_EAST;
    else if (yaw < 258.75) return BlockFace.EAST_NORTH_EAST;
    else if (yaw < 281.25) return BlockFace.EAST;
    else if (yaw < 303.75) return BlockFace.EAST_SOUTH_EAST;
    else if (yaw < 326.25) return BlockFace.SOUTH_EAST;
    else return BlockFace.SOUTH_SOUTH_EAST;
  }

  private Location getFlagSpawnLocation(T team, MatchContext context) {
    // Override in subclass or use template system
    return null;
  }

  private String getReturnMessage(T team) {
    return team.getFlagReturnMessage();
  }

  private MatchContext getContextFromData(T team) {
    // Helper to get context - would be stored during start()
    return null;
  }

  // ========== Public API ==========

  /**
   * Gets the status of a team's flag.
   *
   * @param team The team
   * @return The flag status
   */
  public FlagStatus getFlagStatus(T team) {
    return flagStatuses.getOrDefault(team, FlagStatus.SAFE);
  }

  /**
   * Sets the status of a team's flag.
   *
   * @param team The team
   * @param status The new status
   */
  public void setFlagStatus(T team, FlagStatus status) {
    flagStatuses.put(team, status);
  }

  /**
   * Checks if a player is holding a flag.
   *
   * @param player The player to check
   * @return Optional containing the team whose flag the player is holding
   */
  public Optional<T> getFlagHeldByPlayer(Player player) {
    return flagHolders.entrySet().stream()
        .filter(entry -> entry.getValue().equals(player))
        .map(Map.Entry::getKey)
        .findFirst();
  }

  /**
   * Gets the player holding a specific team's flag.
   *
   * @param team The team
   * @return Optional containing the flag holder
   */
  public Optional<Player> getFlagHolder(T team) {
    return Optional.ofNullable(flagHolders.get(team));
  }

  /**
   * Sets the callback for when a flag is captured.
   *
   * @param callback The callback
   */
  public void setCaptureCallback(FlagCaptureCallback<T> callback) {
/**   * Gets the location where a flag was dropped.   *   * @param team The team   * @return The dropped flag location, or null if not dropped   */  public Location getDroppedFlagLocation(T team) {    return droppedFlagLocations.get(team);  }  /**   * Handles a player picking up a flag.   *   * @param player The player picking up the flag   * @param team The team whose flag is being picked up   */  public void pickupFlag(Player player, T team) {    setFlagHolder(player, team);    droppedFlagLocations.remove(team);    // Cancel auto-return timer if running    BukkitTask autoReturnTask = autoReturnTasks.remove(team);    if (autoReturnTask != null && !autoReturnTask.isCancelled()) {      autoReturnTask.cancel();    }    // Remove text display if exists    org.bukkit.entity.TextDisplay textDisplay = droppedFlagTextDisplays.remove(team);    if (textDisplay != null && textDisplay.isValid()) {      textDisplay.remove();    }    // Notify pickup callback    if (pickupCallback != null) {      pickupCallback.onFlagPickup(team, player);    }  }
    this.captureCallback = callback;
  }

  // ========== Enums ==========

  public enum FlagStatus {
    SAFE("Safe", "&2"),
    TAKEN("Taken", "&c"),
    DROPPED("Dropped", "&6");

    private final String name;
    private final String colorCode;

    FlagStatus(String name, String colorCode) {
      this.name = name;
      this.colorCode = colorCode;
    }

    public String getName() {
      return name;
    }

    public String getColorCode() {
      return colorCode;
    }
  }

  // ========== Interfaces ==========

  /** Interface for teams to provide flag-specific data. */
  public interface IFlagTeamData {
    Material getFlagMaterial();

    String getFlagReturnMessage();

    Color getColor();
  }

  /** Callback interface for flag captures. */
  @FunctionalInterface
  public interface FlagCaptureCallback<T> {
    void onFlagCaptured(Player player, T team);
  }
}

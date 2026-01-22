package me.mortaldev.crusaders.modules.match.components.flag;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.wrappers.FlagComponentWrapper;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplatePoint;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Generic flag component for CTF-style game modes. Orchestrates flag management by coordinating
 * FlagObject, FlagCarrier, and FlagAnimator.
 *
 * @param <T> The team enum type
 * @param <C> The match context type
 */
public class FlagComponent<
        T extends Enum<T> & FlagComponent.IFlagTeamData & TeamComponent.ITeamData,
        C extends MatchContext>
    extends AbstractMatchComponent<C> {

  // FlagComponentWrapperuration
  private final Class<T> teamClass;

  // Core management
  private final Map<T, FlagObject<T>> flags;
  private final Map<UUID, FlagCarrier> carriers;
  private final FlagAnimator animator;

  // Global tasks
  private BukkitTask flagIdleAnimationTask;
  private BukkitTask flagReturnCheckTask;

  // Dependencies
  private TeamComponent<T, C> teamComponent;
  private C context;

  // Callbacks (to be set by match implementation)
  private FlagCaptureCallback<T> captureCallback;
  private FlagDropCallback<T> dropCallback;
  private FlagReturnCallback<T> returnCallback;
  private FlagPickupCallback<T> pickupCallback;

  public FlagComponent(Class<T> teamClass) {
    this.teamClass = teamClass;
    this.flags = new EnumMap<>(teamClass);
    this.carriers = new HashMap<>();
    this.animator = new FlagAnimator();
  }

  @Override
  public String getComponentId() {
    return "flag";
  }

  @Override
  public void initialize(C context) {
    this.context = context;

    // Get team component reference
    context.<TeamComponent<T, C>>getComponent("team").ifPresent(comp -> this.teamComponent = comp);

    // Get world reference
    World world = context.getWorld();
    if (world == null) {
      Main.warn("Cannot initialize FlagComponent - world is null");
      return;
    }

    // Initialize flag objects for each team
    for (T team : teamClass.getEnumConstants()) {
      Location flagSpawn = getFlagSpawnLocation(team, context);
      if (flagSpawn != null) {
        FlagObject<T> flag = new FlagObject<>(team, flagSpawn, world);
        flags.put(team, flag);
      } else {
        Main.warn("Cannot initialize flag for team " + team.name() + " - spawn location not found");
      }
    }
  }

  @Override
  public void start(C context) {
    // Place flags at their spawn locations
    for (T team : teamClass.getEnumConstants()) {
      FlagObject<T> flag = flags.get(team);
      if (flag != null) {
        Location flagSpawn = flag.getSpawnLocation();
        BlockFace face = getBlockFaceFromYaw(flagSpawn.getYaw());
        flag.placeAtSpawn(face);
      }
    }

    // Start idle animation
    startFlagIdleAnimation();

    // Start sneak-return check task if enabled
    if (FlagComponentWrapper.Flags.enableSneakReturn()) {
      startFlagReturnCheckTask();
    }
  }

  @Override
  public void end(C context) {
    // Cancel global tasks
    if (flagIdleAnimationTask != null && !flagIdleAnimationTask.isCancelled()) {
      flagIdleAnimationTask.cancel();
    }
    if (flagReturnCheckTask != null && !flagReturnCheckTask.isCancelled()) {
      flagReturnCheckTask.cancel();
    }

    // Cleanup all flags
    for (FlagObject<T> flag : flags.values()) {
      flag.cleanup(animator);
    }

    // Cleanup all carriers
    for (FlagCarrier carrier : carriers.values()) {
      carrier.cleanup();
    }
  }

  @Override
  public void cleanup(MatchContext context) {
    flags.clear();
    carriers.clear();
  }

  // ========== Public API ==========

  public FlagObject<T> getFlag(T team) {
    return flags.get(team);
  }

  /**
   * Handles a player picking up a flag.
   *
   * @param player The player picking up the flag
   * @param team The team whose flag is being picked up
   */
  public void pickupFlag(Player player, T team) {
    FlagObject<T> flag = flags.get(team);
    if (flag == null) {
      Main.warn("Cannot pickup flag - flag not found for team " + team.name());
      return;
    }

    // Cancel any ongoing sneak progress for this flag
    for (FlagCarrier carrier : carriers.values()) {
      if (carrier.isSneaking()) {
        carrier.cancelSneakProgress();
      }
    }

    // Get or create carrier
    FlagCarrier carrier =
        carriers.computeIfAbsent(player.getUniqueId(), id -> new FlagCarrier(player));

    // Have flag handle pickup
    flag.pickup(carrier, animator);

    // Trigger callback
    if (pickupCallback != null) {
      pickupCallback.onFlagPickedUp(team, player);
    }
  }

  public Location getLastSafeLocation(Player player) {
    FlagCarrier flagCarrier = carriers.get(player.getUniqueId());
    if (flagCarrier == null) {
      return player.getLocation();
    }
    return flagCarrier.getLastSafeLocation();
  }

  /**
   * Drops the flag the player is holding at their last safe location.
   *
   * @param player The player dropping the flag
   */
  public void dropFlag(Player player) {
    Optional<T> flagTeam = getFlagHeldByPlayer(player);
    if (flagTeam.isEmpty()) {
      return;
    }

    T team = flagTeam.get();
    FlagObject<T> flag = flags.get(team);
    FlagCarrier carrier = carriers.get(player.getUniqueId());

    if (flag == null || carrier == null) {
      return;
    }

    Location dropLocation = carrier.getLastSafeLocation();
    BlockFace face = getBlockFaceFromYaw(dropLocation.getYaw());

    // Get team players for display visibility
    Collection<Player> teamPlayers = getTeamPlayers(team);

    // Have flag handle drop
    flag.drop(dropLocation, face, animator, teamPlayers);

    // Trigger callback
    if (dropCallback != null) {
      dropCallback.onFlagDropped(team, player, dropLocation);
    }

    // Start auto-return timer if enabled
    if (FlagComponentWrapper.Flags.autoReturnEnabled()) {
      flag.startAutoReturnTimer(
          FlagComponentWrapper.Flags.autoReturnTime(), animator, teamPlayers, () -> returnFlag(team, true, context));
    }
  }

  /**
   * Drops the flag at a specific location.
   *
   * @param location The location to drop the flag
   * @param player The player dropping the flag
   */
  public void dropFlag(Location location, Player player) {
    Optional<T> flagTeam = getFlagHeldByPlayer(player);
    if (flagTeam.isEmpty()) {
      return;
    }

    T team = flagTeam.get();
    FlagObject<T> flag = flags.get(team);

    if (flag == null) {
      return;
    }

    BlockFace face = getBlockFaceFromYaw(location.getYaw());
    Collection<Player> teamPlayers = getTeamPlayers(team);

    // Have flag handle drop
    flag.drop(location, face, animator, teamPlayers);

    // Trigger callback
    if (dropCallback != null) {
      dropCallback.onFlagDropped(team, player, location);
    }

    // Start auto-return timer if enabled
    if (FlagComponentWrapper.Flags.autoReturnEnabled()) {
      flag.startAutoReturnTimer(
          FlagComponentWrapper.Flags.autoReturnTime(), animator, teamPlayers, () -> returnFlag(team, true, context));
    }
  }

  /**
   * Returns the flag to its spawn location.
   *
   * @param team The team whose flag to return
   * @param sendMessage Whether to send a message to players
   * @param context The match context
   */
  public void returnFlag(T team, boolean sendMessage, MatchContext context) {
    FlagObject<T> flag = flags.get(team);
    if (flag == null) {
      Main.warn("Cannot return flag - flag not found for team " + team.name());
      return;
    }

    Location flagSpawn = flag.getSpawnLocation();
    BlockFace face = getBlockFaceFromYaw(flagSpawn.getYaw());

    // Have flag handle return
    flag.returnToSpawn(face, animator);

    // Trigger callback
    if (returnCallback != null) {
      returnCallback.onFlagReturned(team, sendMessage);
    }
  }

  // ========== State Queries ==========

  /**
   * Gets the status of a team's flag.
   *
   * @param team The team
   * @return The flag status
   */
  public FlagStatus getFlagStatus(T team) {
    FlagObject<T> flag = flags.get(team);
    return flag != null ? flag.getStatus() : FlagStatus.SAFE;
  }

  /**
   * Sets the status of a team's flag.
   *
   * @param team The team
   * @param status The new status
   */
  @Deprecated
  public void setFlagStatus(T team, FlagStatus status) {
    // This method is now deprecated - state is managed internally by FlagObject
    // Kept for backward compatibility
    Main.warn("setFlagStatus is deprecated - flag status is managed internally");
  }

  /**
   * Checks if a player is holding a flag.
   *
   * @param player The player to check
   * @return Optional containing the team whose flag the player is holding
   */
  public Optional<T> getFlagHeldByPlayer(Player player) {
    return flags.entrySet().stream()
        .filter(entry -> entry.getValue().isHeldBy(player))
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
    FlagObject<T> flag = flags.get(team);
    if (flag != null && flag.getCarrier() != null) {
      return Optional.of(flag.getCarrier().getPlayer());
    }
    return Optional.empty();
  }

  /**
   * Refreshes the flag display for a player. Used when invisibility state changes.
   * Removes and recreates the flag display based on current invisibility.
   *
   * @param player The player carrying the flag
   * @param team The team whose flag is being carried
   */
  public void refreshFlagDisplay(Player player, T team) {
    FlagObject<T> flag = flags.get(team);
    if (flag == null || flag.getCarrier() == null) {
      return;
    }

    // Refresh the display (will check invisibility and create/remove accordingly)
    flag.refreshCarriedDisplay(animator);
  }

  /**
   * Gets the location where a flag was dropped.
   *
   * @param team The team
   * @return The dropped flag location, or null if not dropped
   */
  public Location getDroppedFlagLocation(T team) {
    FlagObject<T> flag = flags.get(team);
    return flag != null ? flag.getDroppedLocation() : null;
  }

  // ========== Callbacks ==========

  public void setCaptureCallback(FlagCaptureCallback<T> callback) {
    this.captureCallback = callback;
  }

  public void setDropCallback(FlagDropCallback<T> callback) {
    this.dropCallback = callback;
  }

  public void setPickupCallback(FlagPickupCallback<T> callback) {
    this.pickupCallback = callback;
  }

  public void setReturnCallback(FlagReturnCallback<T> callback) {
    this.returnCallback = callback;
  }

  @Deprecated
  public void setFlagLocation(T team, Location loc) {
    // Deprecated - location is managed by FlagObject
    Main.warn("setFlagLocation is deprecated - location is managed internally");
  }

  // ========== Global Tasks ==========

  /** Starts the idle animation task for all flags at home base. */
  private void startFlagIdleAnimation() {
    if (flagIdleAnimationTask != null && !flagIdleAnimationTask.isCancelled()) {
      flagIdleAnimationTask.cancel();
    }

    if (!FlagComponentWrapper.Flags.showIdleAnimation()) {
      return;
    }

    World world = context.getWorld();
    if (world == null) {
      return;
    }

    flagIdleAnimationTask =
        new BukkitRunnable() {
          int tick = 0;

          @Override
          public void run() {
            tick++;

            // Animate flags in their home base
            for (FlagObject<T> flag : flags.values()) {
              if (flag.isSafe()) {
                animator.playIdleAnimation(
                    flag.getCurrentLocation(), flag.getTeam().getColor(), world, tick);
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L);
  }

  /** Starts the task that checks for players sneaking near dropped flags to return them. */
  private void startFlagReturnCheckTask() {
    if (flagReturnCheckTask != null && !flagReturnCheckTask.isCancelled()) {
      flagReturnCheckTask.cancel();
    }

    if (context == null || context.getWorld() == null || teamComponent == null) {
      return;
    }

    flagReturnCheckTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            World world = context.getWorld();
            if (world == null) {
              return;
            }

            // Check each team's dropped flag
            for (T team : teamClass.getEnumConstants()) {
              FlagObject<T> flag = flags.get(team);
              if (flag == null || !flag.isDropped()) {
                continue;
              }

              Location flagLocation = flag.getDroppedLocation();
              if (flagLocation == null) {
                continue;
              }

              // Check if enough time remains for sneak-to-return
              if (!flag.canSneakReturn()) {
                // Cancel any ongoing sneak progress for this flag
                for (FlagCarrier carrier : carriers.values()) {
                  if (carrier.isSneaking()) {
                    carrier.cancelSneakProgress();
                  }
                }
                continue;
              }

              // Check for sneaking teammates near the flag
              for (Player player : world.getPlayers()) {
                FlagCarrier carrier = carriers.get(player.getUniqueId());

                // Prevent spectators from returning flag
                if (Main.getInstance().getServices().require(SpectatorManager.class).isSpectating(player)) {
                  continue;
                }

                // Handle players who stopped sneaking or moved away
                if (!player.isOnline()
                    || !player.isSneaking()
                    || player.getLocation().distance(flagLocation)
                        > FlagComponentWrapper.Flags.sneakReturnRadius()) {
                  if (carrier != null && carrier.isSneaking()) {
                    carrier.cancelSneakProgress();
                  }
                  continue;
                }

                // Get player's team
                T playerTeam = teamComponent.getPlayerTeam(player);
                if (playerTeam == null || playerTeam != team) {
                  continue; // Not their team's flag
                }

                // Start or continue sneak progress
                if (carrier == null) {
                  carrier = new FlagCarrier(player);
                  carriers.put(player.getUniqueId(), carrier);
                }

                if (!carrier.isSneaking()) {
                  carrier.startSneakProgress(
                      flagLocation,
                      team.getColorCode(),
                      team.getColor(),
                      animator,
                      () -> {
                        // Only return if flag is still dropped (prevents return if picked up during
                        // sneak)
                        if (flag.isDropped()) {
                          returnFlag(team, true, context);
                        }
                      });
                }
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L);
  }

  // ========== Helper Methods ==========

  /**
   * Gets the flag spawn location for a team.
   *
   * @param team The team
   * @param context The match context
   * @return The flag spawn location
   */
  public Location getFlagSpawnLocation(T team, MatchContext context) {
    Lobby lobby = context.getLobby();
    World world = lobby.getWorld();
    Template template = lobby.getMap().getTemplate();
    Location location =
        template
            .getPointWithWorld(team.getDisplayName().toLowerCase() + "Flag", world)
            .getLocation();
    TemplatePoint ultSpawn = template.getPointWithWorld("ultSpawn", lobby.getWorld());
    if (location == null) {
      Main.warn("Cannot find flag spawn location for team " + team.name() + ".");
      return null;
    }
    Location ultLocation = ultSpawn.getLocation();
    location.setYaw(getYawFromDirection(ultLocation, location));
    return location;
  }

  /** Gets the yaw angle from one location to another. */
  private float getYawFromDirection(Location location1, Location location) {
    double dx = location1.getX() - location.getX();
    double dz = location1.getZ() - location.getZ();

    double yaw = Math.toDegrees(Math.atan2(-dx, dz));

    if (yaw < 0) {
      yaw += 360;
    }

    return (float) yaw;
  }

  /** Converts a yaw angle to a BlockFace direction. */
  public static BlockFace getBlockFaceFromYaw(double yaw) {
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

  /** Gets all players on a specific team. */
  private Collection<Player> getTeamPlayers(T team) {
    if (teamComponent == null || context == null || context.getWorld() == null) {
      return Collections.emptyList();
    }

    List<Player> teamPlayers = new ArrayList<>();
    for (Player player : context.getWorld().getPlayers()) {
      T playerTeam = teamComponent.getPlayerTeam(player);
      if (playerTeam != null && playerTeam == team) {
        teamPlayers.add(player);
      }
    }
    return teamPlayers;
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
  public interface IFlagTeamData extends TeamComponent.ITeamData {
    Material getFlagMaterial();

    String getFlagReturnMessage();

    Color getColor();

    Particle getParticleType();
  }

  /** Callback interface for flag captures. */
  @FunctionalInterface
  public interface FlagCaptureCallback<T> {
    void onFlagCaptured(T attackingTeam, T defendingTeam, Player carrier);
  }

  @FunctionalInterface
  public interface FlagDropCallback<T> {
    void onFlagDropped(T droppedTeam, Player player, Location location);
  }

  @FunctionalInterface
  public interface FlagPickupCallback<T> {
    void onFlagPickedUp(T team, Player player);
  }

  @FunctionalInterface
  public interface FlagReturnCallback<T> {
    void onFlagReturned(T team, boolean sendMessage);
  }
}

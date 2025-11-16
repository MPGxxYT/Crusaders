package me.mortaldev.crusaders.modules.match.components.flag;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.FlagComponentConfig;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplatePoint;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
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
 * @param <C> The match context type
 */
public class FlagComponent<
        T extends Enum<T> & FlagComponent.IFlagTeamData & TeamComponent.ITeamData,
        C extends MatchContext>
    extends AbstractMatchComponent<C> {

  // Configuration
  private final Class<T> teamClass;
  private final FlagComponentConfig config;

  // State tracking
  private final Map<T, FlagStatus> flagStatuses;
  private final Map<T, Player> flagHolders;
  private final Map<T, Location> droppedFlagLocations;
  private final Map<UUID, Location> lastSafeLocations = new HashMap<>();

  // Visual effects
  private final Map<T, BlockDisplay> flagDisplays;
  private final Map<T, BukkitTask> flagDisplayTasks;
  private final Map<T, TextDisplay> droppedFlagTextDisplays;

  // Auto-return mechanics
  private final Map<T, BukkitTask> flagAutoReturnTasks;
  private final Map<T, AtomicInteger> flagAutoReturnTimers;
  private final Map<UUID, Integer> playerSneakTimers = new HashMap<>();
  private final Map<UUID, BukkitTask> playerSneakTasks = new HashMap<>();
  private BukkitTask flagReturnCheckTask;

  // Tracking
  private final Map<UUID, BukkitTask> flagHolderTrackers = new HashMap<>();
  private BukkitTask flagIdleAnimationTask;

  // Callbacks (to be set by match implementation)
  private FlagCaptureCallback<T> captureCallback;
  private FlagDropCallback<T> dropCallback;
  private FlagReturnCallback<T> returnCallback;
  private TeamComponent<T, C> teamComponent;
  private FlagPickupCallback<T> pickupCallback;
  private C context;

  // TODO: Possible refactor. Make FLAG it's own object and store it's data there instead of here
  // This is to reduce clutter and reduce the size of this component.
  // FlagObject
  //

  public FlagComponent(Class<T> teamClass, FlagComponentConfig config) {
    this.teamClass = teamClass;
    this.config = config;

    // Initialize EnumMaps after teamClass is set
    this.flagStatuses = new EnumMap<>(teamClass);
    this.flagHolders = new EnumMap<>(teamClass);
    this.droppedFlagLocations = new EnumMap<>(teamClass);
    this.flagDisplays = new EnumMap<>(teamClass);
    this.flagDisplayTasks = new EnumMap<>(teamClass);
    this.droppedFlagTextDisplays = new EnumMap<>(teamClass);
    this.flagAutoReturnTasks = new EnumMap<>(teamClass);
    this.flagAutoReturnTimers = new EnumMap<>(teamClass);
  }

  @Override
  public String getComponentId() {
    return "flag";
  }

  @Override
  public void initialize(C context) {
    // Initialize flag statuses
    for (T team : teamClass.getEnumConstants()) {
      flagStatuses.put(team, FlagStatus.SAFE);
    }

    this.context = context;

    // Get team component reference
    context.<TeamComponent<T, C>>getComponent("team").ifPresent(comp -> this.teamComponent = comp);
  }

  @Override
  public void start(C context) {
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
    if (config.isAutoReturnEnabled()) {
      startFlagReturnCheckTask(context);
    }
  }

  @Override
  public void end(C context) {
    // Cancel all tasks
    if (flagIdleAnimationTask != null && !flagIdleAnimationTask.isCancelled()) {
      flagIdleAnimationTask.cancel();
    }
    if (flagReturnCheckTask != null && !flagReturnCheckTask.isCancelled()) {
      flagReturnCheckTask.cancel();
    }

    // Cancel all flag holder trackers
    flagHolderTrackers
        .values()
        .forEach(
            task -> {
              if (task != null && !task.isCancelled()) {
                task.cancel();
              }
            });

    // Cancel all auto-return tasks
    flagAutoReturnTasks
        .values()
        .forEach(
            task -> {
              if (task != null && !task.isCancelled()) {
                task.cancel();
              }
            });

    // Cancel all sneak tasks
    playerSneakTasks
        .values()
        .forEach(
            task -> {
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
    placeFlag(dropLocation.clone(), face, team);
    createDroppedFlagTextDisplay(team, dropLocation.clone());
    dropCallback.onFlagDropped(team, player, dropLocation.clone());

    if (config.isAutoReturnEnabled()) {
      startFlagAutoReturnTimer(team, dropLocation.clone());
    }
  }

  /**
   * Drops the flag at the player's last safe location.
   *
   * @param player The player dropping the flag
   */
  public void dropFlag(Location location, Player player) {
    Optional<T> flagTeam = getFlagHeldByPlayer(player);
    if (flagTeam.isEmpty()) {
      return;
    }

    T team = flagTeam.get();
    Location dropLocation = location.clone();
    float yaw = dropLocation.getYaw();
    BlockFace face = getBlockFaceFromYaw(yaw);

    clearFlagDisplay(team);
    clearFlagHolder(team);
    placeFlag(dropLocation.clone(), face, team);
    createDroppedFlagTextDisplay(team, dropLocation.clone());
    dropCallback.onFlagDropped(team, player, dropLocation.clone());

    if (config.isAutoReturnEnabled()) {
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
    Location flagSpawn = getFlagSpawnLocation(team, context);

    if (flagSpawn == null) {
      Main.warn("Cannot return flag - spawn location not found for team " + team.name());
      return;
    }

    playFlagReturnSound(flagSpawn);
    playFlagReturnAnimation(flagSpawn, team);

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
    returnCallback.onFlagReturned(team, sendMessage);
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
    spawnLoc.add(offsetX, config.getDisplayHeight(), offsetZ);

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

            playerLoc.add(offsetX, config.getDisplayHeight(), offsetZ);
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

    final int returnTimeTicks = config.getAutoReturnTime() * 20;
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
              display.setAlignment(TextDisplay.TextAlignment.CENTER);
              display.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
              display.setSeeThrough(false);
              display.setViewRange(32.0f);
              display.setBrightness(new Display.Brightness(15, 15));
            });

    droppedFlagTextDisplays.put(team, textDisplay);

    // Make text display visible only to the team that owns the flag
    if (teamComponent != null && context != null && context.getWorld() != null) {
      updateTextDisplayVisibility(textDisplay, team);
    }
  }

  private void removeDroppedFlagTextDisplay(T team) {
    TextDisplay textDisplay = droppedFlagTextDisplays.remove(team);
    if (textDisplay != null && !textDisplay.isDead()) {
      textDisplay.remove();
    }
  }

  private void showFlagReturnGroundCircle(T team, Location flagLocation) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    if (teamComponent == null || context == null || context.getWorld() == null) {
      return;
    }

    World world = flagLocation.getWorld();
    // Draw a circle at the base showing the sneak radius (2 blocks)
    Location baseLoc = flagLocation.clone().add(0.5, 0.1, 0.5);
    double sneakRadius = 2.0;
    int circlePoints = 20;

    // Only show particles to team members
    for (Player player : context.getWorld().getPlayers()) {
      T playerTeam = teamComponent.getPlayerTeam(player);
      if (playerTeam != null && playerTeam == team) {
        for (int i = 0; i < circlePoints; i++) {
          double angle = (i / (double) circlePoints) * 2 * Math.PI;
          double x = baseLoc.getX() + Math.cos(angle) * sneakRadius;
          double z = baseLoc.getZ() + Math.sin(angle) * sneakRadius;
          Location circleLoc = new Location(world, x, baseLoc.getY(), z);

          // Use team color for the sneak radius indicator
          player.spawnParticle(
              Particle.DUST,
              circleLoc,
              1,
              0,
              0,
              0,
              0,
              new Particle.DustOptions(team.getColor(), 1));
        }
      }
    }
  }

  private void showFlagReturnTopParticles(T team, Location flagLocation, int secondsRemaining) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    World world = flagLocation.getWorld();

    // Use team color to determine particle type
    Particle particleType = team.getParticleType();
    Location particleLoc = flagLocation.clone().add(0.5, 1.8, 0.5);

    // Create a tight ring of 15 particles, one disappears each second
    double topRadius = 0.6; // Smaller and tighter radius
    for (int i = 0; i < secondsRemaining; i++) {
      double angle = (i / 15.0) * 2 * Math.PI;
      double x = particleLoc.getX() + Math.cos(angle) * topRadius;
      double z = particleLoc.getZ() + Math.sin(angle) * topRadius;
      Location ringLoc = new Location(world, x, particleLoc.getY(), z);

      // Show particles to all players (timer is useful for everyone)
      world.spawnParticle(particleType, ringLoc, 3, 0.02, 0.02, 0.02, 0);
    }

    // Play warning sound when time is running low
    if (secondsRemaining > 0 && secondsRemaining <= 5) {
      world.playSound(
          flagLocation, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.0f + (5 - secondsRemaining) * 0.2f);
    }
  }

  private void updateTextDisplayVisibility(TextDisplay textDisplay, T team) {
    if (teamComponent == null || context == null || context.getWorld() == null) {
      return;
    }

    // Set visibility for all players based on their team
    for (Player player : context.getWorld().getPlayers()) {
      T playerTeam = teamComponent.getPlayerTeam(player);
      // Only show to players on the same team as the flag
      if (playerTeam != null && playerTeam == team) {
        player.showEntity(Main.getInstance(), textDisplay);
      } else {
        player.hideEntity(Main.getInstance(), textDisplay);
      }
    }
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
    if (location == null || location.getWorld() == null) {
      return;
    }

    World world = location.getWorld();
    Location center = location.clone().add(0.5, 0, 0.5);
    Color teamColor = team.getColor();

    // Create an upward spiral of particles
    new BukkitRunnable() {
      int ticks = 0;
      final int maxTicks = 30; // 1.5 seconds

      @Override
      public void run() {
        if (ticks >= maxTicks) {
          // Final burst at the end
          for (int i = 0; i < 20; i++) {
            double angle = (i / 20.0) * 2 * Math.PI;
            double radius = 1.0;
            double x = center.getX() + Math.cos(angle) * radius;
            double z = center.getZ() + Math.sin(angle) * radius;
            Location burstLoc = new Location(world, x, center.getY() + 1, z);

            world.spawnParticle(
                Particle.DUST,
                burstLoc,
                3,
                0.1,
                0.1,
                0.1,
                new Particle.DustOptions(teamColor, 1.2f));
          }
          world.spawnParticle(
              Particle.FIREWORK, center.clone().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.1);

          this.cancel();
          return;
        }

        // Spiral particles moving upward
        double height = (ticks / (double) maxTicks) * 2.5;
        double angle = ticks * 0.5;

        for (int i = 0; i < 2; i++) {
          double spiralAngle = angle + (i * Math.PI);
          double radius = 0.5 + (height * 0.2);
          double x = center.getX() + Math.cos(spiralAngle) * radius;
          double z = center.getZ() + Math.sin(spiralAngle) * radius;
          Location spiralLoc = new Location(world, x, center.getY() + height, z);

          world.spawnParticle(
              Particle.DUST,
              spiralLoc,
              1,
              0.05,
              0.05,
              0.05,
              new Particle.DustOptions(teamColor, 1.0f));
        }

        ticks++;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private void startFlagIdleAnimation(MatchContext context) {
    if (flagIdleAnimationTask != null && !flagIdleAnimationTask.isCancelled()) {
      flagIdleAnimationTask.cancel();
    }

    flagIdleAnimationTask =
        new BukkitRunnable() {
          int tick = 0;

          @Override
          public void run() {
            tick++;

            // Animate flags in their home base
            for (T team : teamClass.getEnumConstants()) {
              FlagStatus flagStatus = flagStatuses.get(team);

              // Only animate if flag is safe (at home base)
              if (flagStatus == FlagStatus.SAFE) {
                animateFlagAtHome(team, tick, context);
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Run every 5 ticks
  }

  private void animateFlagAtHome(T team, int tick, MatchContext context) {
    // Get flag spawn location from context
    Location flagLocation = getFlagSpawnLocation(team, context);
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    World world = flagLocation.getWorld();

    // Create a gentle swirling particle effect around the flag
    double angle = tick * 0.15;
    double radius = 0.8;
    double heightOffset = Math.sin(tick * 0.1) * 0.2; // Gentle up/down motion

    Location center = flagLocation.clone().add(0.5, 1.5 + heightOffset, 0.5);

    // Spiral particles around the flag
    for (int i = 0; i < 3; i++) {
      double spiralAngle = angle + (i * (2 * Math.PI / 3));
      double x = center.getX() + Math.cos(spiralAngle) * radius;
      double z = center.getZ() + Math.sin(spiralAngle) * radius;
      Location particleLoc = new Location(world, x, center.getY(), z);

      Color color = team.getColor();
      world.spawnParticle(
          Particle.DUST,
          particleLoc,
          1,
          0.05,
          0.05,
          0.05,
          0,
          new Particle.DustOptions(color, 1.0f));
    }

    // Add a subtle sparkle effect every second
    if (tick % 20 == 0) {
      world.spawnParticle(Particle.END_ROD, center, 3, 0.3, 0.3, 0.3, 0.02);
    }
  }

  private void startFlagReturnCheckTask(MatchContext context) {
    if (flagReturnCheckTask != null && !flagReturnCheckTask.isCancelled()) {
      flagReturnCheckTask.cancel();
    }

    flagReturnCheckTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            // Check each team's dropped flag
            for (T team : teamClass.getEnumConstants()) {
              Location flagLocation = droppedFlagLocations.get(team);
              if (flagLocation == null) {
                continue;
              }

              FlagStatus flagStatus = flagStatuses.get(team);

              // Only check if flag is actually dropped
              if (flagStatus != FlagStatus.DROPPED) {
                continue;
              }

              // Get team component to check player teams
              if (teamComponent == null || context.getWorld() == null) {
                continue;
              }

              // Check for sneaking teammates near the flag
              for (Player player : context.getWorld().getPlayers()) {
                if (!player.isOnline() || !player.isSneaking()) {
                  // Player stopped sneaking, reset their timer
                  if (playerSneakTimers.containsKey(player.getUniqueId())) {
                    cancelPlayerSneakTimer(player);
                  }
                  continue;
                }

                // Get player's team
                T playerTeam = teamComponent.getPlayerTeam(player);
                if (playerTeam == null || playerTeam != team) {
                  // Not their team's flag
                  continue;
                }

                // Check remaining time on auto-return timer
                AtomicInteger timerRef = flagAutoReturnTimers.get(team);
                if (timerRef != null) {
                  int ticksRemaining = timerRef.get();
                  int secondsRemaining = ticksRemaining / 20;

                  // Prevent sneak returning if less than 3 seconds remain
                  if (secondsRemaining < 3) {
                    // Cancel any ongoing sneak timer
                    if (playerSneakTimers.containsKey(player.getUniqueId())) {
                      cancelPlayerSneakTimer(player);
                    }
                    continue;
                  }
                }

                // Check if player is close enough to the flag (2 block radius)
                double distance = player.getLocation().distance(flagLocation);
                if (distance <= 2.0) {
                  startPlayerSneakTimer(player, team, flagLocation, context);
                } else {
                  // Player moved away, cancel their timer
                  if (playerSneakTimers.containsKey(player.getUniqueId())) {
                    cancelPlayerSneakTimer(player);
                  }
                }
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Check every 5 ticks
  }

  private void startPlayerSneakTimer(
      Player player, T team, Location flagLocation, MatchContext context) {
    UUID playerId = player.getUniqueId();

    // Initialize timer if not already tracking
    if (!playerSneakTimers.containsKey(playerId)) {
      playerSneakTimers.put(playerId, 0);

      // Start a task to increment the timer
      BukkitTask timerTask =
          new BukkitRunnable() {
            @Override
            public void run() {
              if (!player.isOnline()
                  || !player.isSneaking()
                  || player.getLocation().distance(flagLocation) > 2.0) {
                // Player stopped sneaking or moved away, cancel timer
                cancelPlayerSneakTimer(player);
                this.cancel();
                return;
              }

              int currentTime = playerSneakTimers.getOrDefault(playerId, 0);
              currentTime += 5; // Increment by 5 ticks (0.25 seconds)
              playerSneakTimers.put(playerId, currentTime);

              // Show progress with action bar progress bar and particles
              // 3 seconds * 4 blocks per second = 12 total blocks
              // Fills 1 block every 5 ticks (quarter second)
              int totalBars = 12;
              int filledBars = currentTime / 5; // Every 5 ticks = 1 filled bar
              int emptyBars = totalBars - filledBars;

              StringBuilder progressBar = new StringBuilder();
              if (filledBars < totalBars) {
                // Create progress bar with format: &f[(team color)████████████&7████&f]
                progressBar.append("&f[");
                progressBar.append(team.getColorCode()); // Team color for filled bars
                for (int i = 0; i < filledBars; i++) {
                  progressBar.append("█");
                }
                progressBar.append("&7"); // Gray color for empty bars
                for (int i = 0; i < emptyBars; i++) {
                  progressBar.append("█");
                }
                progressBar.append("&f]");

                player.sendActionBar(TextUtil.format(progressBar.toString()));

                // Spawn progress particles
                Color color = team.getColor();
                Location particleLoc = player.getLocation().add(0, 1, 0);
                player
                    .getWorld()
                    .spawnParticle(
                        Particle.DUST,
                        particleLoc,
                        3,
                        0.3,
                        0.3,
                        0.3,
                        new Particle.DustOptions(color, 0.8f));
              }

              // Check if 3 seconds have passed (60 ticks)
              if (currentTime >= 60) {
                // Return the flag!
                player.sendActionBar(TextUtil.format(progressBar.toString()));
                returnFlag(team, true, context);
                cancelPlayerSneakTimer(player);
                this.cancel();
              }
            }
          }.runTaskTimer(Main.getInstance(), 5L, 5L); // Run every 5 ticks

      playerSneakTasks.put(playerId, timerTask);
    }
  }

  private void cancelPlayerSneakTimer(Player player) {
    UUID playerId = player.getUniqueId();
    playerSneakTimers.remove(playerId);

    BukkitTask task = playerSneakTasks.remove(playerId);
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }
  }

  // ========== Helpers ==========

  private float getYawFromDirection(Location location1, Location location) {
    double dx = location1.getX() - location.getX();
    double dz = location1.getZ() - location.getZ();

    double yaw = Math.toDegrees(Math.atan2(-dx, dz));

    if (yaw < 0) {
      yaw += 360;
    }

    return (float) yaw;
  }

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

  private String getReturnMessage(T team) {
    return team.getFlagReturnMessage();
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

  public void setFlagLocation(T team, Location loc) {
    // figured out later
  }

  /**
   * Gets the location where a flag was dropped.
   *
   * @param team The team
   * @return The dropped flag location, or null if not dropped
   */
  public Location getDroppedFlagLocation(T team) {
    return droppedFlagLocations.get(team);
  }

  /**
   * Handles a player picking up a flag.
   *
   * @param player The player picking up the flag
   * @param team The team whose flag is being picked up
   */
  public void pickupFlag(Player player, T team) {
    setFlagHolder(player, team);
    droppedFlagLocations.remove(team);

    // Cancel auto-return timer if running
    BukkitTask autoReturnTask = flagAutoReturnTasks.remove(team);
    if (autoReturnTask != null && !autoReturnTask.isCancelled()) {
      autoReturnTask.cancel();
    }

    // Remove text display if exists
    org.bukkit.entity.TextDisplay textDisplay = droppedFlagTextDisplays.remove(team);
    if (textDisplay != null && !textDisplay.isDead()) {
      textDisplay.remove();
    }
    pickupCallback.onFlagPickedUp(team, player);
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

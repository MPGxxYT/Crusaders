package me.mortaldev.crusaders.modules.match.components.flag;

import java.util.Collection;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.wrappers.FlagComponentWrapper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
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
 * Handles all visual effects and animations for flags. This class is responsible for: - Display
 * entity creation and management (carried flags, dropped flag text) - Particle effects (idle,
 * return, countdown, sneak progress) - Sound effects - Animation tasks
 *
 * <p>This class is stateful (holds config reference) but does not manage task lifecycle. Task
 * references are returned to the caller for proper cleanup.
 */
public class FlagAnimator {

  public static final Vector3f SCALE = new Vector3f(1.0f, 1.0f, 1.0f);
  public static final float TRANSLATION_X = -0.5f;
  public static final float TRANSLATION_OFFSET_Y = -0.75f;
  public static final float TRANSLATION_Z = 0.85f;

  // ========== Display Entity Management ==========

  /**
   * Rotates offset coordinates around the Y-axis based on yaw.
   * Used to position the flag correctly relative to player rotation.
   *
   * @param offsetX The X offset
   * @param offsetZ The Z offset
   * @param yaw The yaw angle in degrees
   * @return Array containing [rotatedX, rotatedZ]
   */
  private float[] rotateOffset(float offsetX, float offsetZ, float yaw) {
    float normalizedYaw = normalizeYaw(yaw);
    double angleRad = Math.toRadians(normalizedYaw);

    float rotatedX = (float) (offsetX * Math.cos(angleRad) - offsetZ * Math.sin(angleRad));
    float rotatedZ = (float) (offsetX * Math.sin(angleRad) + offsetZ * Math.cos(angleRad));

    return new float[]{rotatedX, rotatedZ};
  }

  /**
   * Normalizes yaw to the range -180 to 180 degrees.
   * bodyYaw() continuously increases/decreases, so we need to wrap it to the standard range.
   *
   * @param yaw The raw yaw value
   * @return Normalized yaw in range [-180, 180]
   */
  private float normalizeYaw(float yaw) {
    // Normalize to -180 to 180 range
    float normalized = yaw % 360;
    if (normalized > 180) {
      normalized -= 360;
    } else if (normalized < -180) {
      normalized += 360;
    }
    return normalized;
  }

  /**
   * Creates a transformation for the flag that rotates it around the player.
   * The flag orbits the player based on their body yaw and always faces the same direction as the player.
   *
   * @param yaw The player's body yaw
   * @return The transformation
   */
  private Transformation createFlagTransformation(float yaw) {
    float normalizedYaw = normalizeYaw(yaw);

    // Rotate the offset position around the player
    // Start with the base offset (behind the player at 0 yaw)
    float[] rotated = rotateOffset(TRANSLATION_X, -TRANSLATION_Z, normalizedYaw);

    Vector3f translation = new Vector3f(rotated[0], TRANSLATION_OFFSET_Y, rotated[1]);

    // Rotate the flag itself to match the player's facing direction
    // Negate the yaw because the rotation direction needs to be inverted for proper facing
    float yawRad = (float) Math.toRadians(-normalizedYaw);
    AxisAngle4f leftRotation = new AxisAngle4f(yawRad, 0, 1, 0); // Rotate around Y-axis
    AxisAngle4f rightRotation = new AxisAngle4f(0, 0, 0, 1);

    return new Transformation(translation, leftRotation, SCALE, rightRotation);
  }

  /**
   * Creates a flag display on a player's back using passenger mounting. The display is mounted as a
   * passenger with offset positioning via transformation.
   *
   * @param player The player carrying the flag
   * @param flagMaterial The flag material to display
   * @param world The world to spawn the display in
   * @return The created BlockDisplay entity
   */
  public BlockDisplay createCarriedDisplay(Player player, Material flagMaterial, World world) {
    if (!FlagComponentWrapper.Flags.displayOnBack()) {
      return null;
    }

    // Don't create display if player is invisible
    if (player.isInvisible()) {
      return null;
    }

    Location spawnLoc = player.getLocation().clone();
    spawnLoc.setPitch(0);
    spawnLoc.setYaw(player.getBodyYaw());

    BlockDisplay display =
        world.spawn(
            spawnLoc,
            BlockDisplay.class,
            d -> {
              BlockData blockData = Bukkit.createBlockData(flagMaterial);
              d.setBlock(blockData);

              // Create transformation with zero rotation (will be updated immediately by task)
              d.setTransformation(createFlagTransformation(0));
              d.setBrightness(new Display.Brightness(15, 15));
              d.setViewRange(64.0f);
            });

    // Mount as passenger for position sync
    player.addPassenger(display);

    return display;
  }

  /**
   * Creates a task to update the carried display rotation using transformation matrix. Position is
   * handled by passenger mounting, rotation via transformation updates.
   *
   * @param display The BlockDisplay to update
   * @param player The player to follow
   * @return The BukkitTask that updates rotation (caller must cancel on cleanup)
   */
  public BukkitTask startCarriedDisplayUpdateTask(BlockDisplay display, Player player) {
    if (display == null) {
      return null;
    }

    return new BukkitRunnable() {
      private final float initialYaw = player.getBodyYaw(); // Store initial yaw as baseline
      private float lastYaw = player.getBodyYaw(); // Initialize with player's current yaw
      private float lastUsedYaw = player.getBodyYaw(); // Track the actual yaw being used
      private float lastBodyYaw = player.getBodyYaw(); // Track last known bodyYaw value
      private Location lastLocation = player.getLocation().clone(); // Track movement

      @Override
      public void run() {
        if (!player.isOnline() || display.isDead() || !player.getPassengers().contains(display)) {
          this.cancel();
          return;
        }

        Location currentLocation = player.getLocation();
        float currentBodyYaw = player.getBodyYaw();

        // Check if player is moving (position changed)
        boolean isMoving = currentLocation.distanceSquared(lastLocation) > 0.0001;

        float currentYaw;
        if (isMoving) {
          // Player is moving - use head yaw (accurate movement direction)
          currentYaw = currentLocation.getYaw();
          lastLocation = currentLocation.clone();
          lastUsedYaw = currentYaw; // Store this as the last known good yaw
          // Update lastBodyYaw even while moving so we can track if it changes
          lastBodyYaw = currentBodyYaw;
        } else {
          // Player is stationary - check if bodyYaw has actually updated since last check
          // Only use bodyYaw if it has actually changed from the last bodyYaw value
          if (Math.abs(normalizeYaw(currentBodyYaw - lastBodyYaw)) > 1.0f) {
            // bodyYaw has changed, use it
            currentYaw = currentBodyYaw;
            lastUsedYaw = currentYaw;
            lastBodyYaw = currentBodyYaw;
          } else {
            // bodyYaw hasn't changed, keep using the last known accurate yaw
            currentYaw = lastUsedYaw;
          }
        }

        // Only update if yaw changed significantly (reduce updates)
        if (Math.abs(currentYaw - lastYaw) < 1.0f) {
          return;
        }
        lastYaw = currentYaw;

        // Calculate delta from initial yaw to get relative rotation
        float deltaYaw = currentYaw - initialYaw;

        // Update transformation based on delta yaw (relative to spawn orientation)
        display.setTransformation(createFlagTransformation(deltaYaw));
      }
    }.runTaskTimer(Main.getInstance(), 0L, 2L); // Update every 2 ticks
  }

  /**
   * Creates a text display above a dropped flag.
   *
   * @param location The location of the dropped flag
   * @param world The world to spawn the display in
   * @return The created TextDisplay entity
   */
  public TextDisplay createDroppedDisplay(Location location, World world) {
    Location textLocation = location.clone().add(0.5, 2.5, 0.5);

    return world.spawn(
        textLocation,
        TextDisplay.class,
        display -> {
          display.text(TextUtil.format("&7&o[hold sneak to return]"));
          display.setBillboard(Display.Billboard.CENTER);
          display.setAlignment(TextDisplay.TextAlignment.CENTER);
          display.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
          display.setSeeThrough(false);
          display.setViewRange(32.0f);
          display.setBrightness(new Display.Brightness(15, 15));
        });
  }

  /**
   * Updates the visibility of a text display for specific team players.
   *
   * @param display The TextDisplay to update
   * @param teamPlayers Players who should see the display (their team's flag)
   * @param allPlayers All players in the world
   */
  public void updateTextDisplayVisibility(
      TextDisplay display, Collection<Player> teamPlayers, Collection<Player> allPlayers) {
    if (display == null || display.isDead()) {
      return;
    }

    for (Player player : allPlayers) {
      if (teamPlayers.contains(player)) {
        player.showEntity(Main.getInstance(), display);
      } else {
        player.hideEntity(Main.getInstance(), display);
      }
    }
  }

  /**
   * Clears a BlockDisplay entity.
   *
   * @param display The BlockDisplay to remove
   */
  public void clearDisplay(BlockDisplay display) {
    if (display != null && !display.isDead()) {
      display.remove();
    }
  }

  /**
   * Clears a TextDisplay entity.
   *
   * @param display The TextDisplay to remove
   */
  public void clearDisplay(TextDisplay display) {
    if (display != null && !display.isDead()) {
      display.remove();
    }
  }

  /**
   * Cancels a BukkitTask safely.
   *
   * @param task The task to cancel
   */
  public void cancelTask(BukkitTask task) {
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }
  }

  // ========== Animation Effects ==========

  /**
   * Plays the idle animation for a flag at its home base.
   *
   * @param flagLocation The location of the flag
   * @param teamColor The team color
   * @param world The world
   * @param tick The current animation tick (for continuous motion)
   */
  public void playIdleAnimation(Location flagLocation, Color teamColor, World world, int tick) {
    if (!FlagComponentWrapper.Flags.showIdleAnimation() || flagLocation == null || world == null) {
      return;
    }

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

      world.spawnParticle(
          Particle.DUST,
          particleLoc,
          1,
          0.05,
          0.05,
          0.05,
          0,
          new Particle.DustOptions(teamColor, 1.0f));
    }

    // Add a subtle sparkle effect every second
    if (tick % 20 == 0) {
      world.spawnParticle(Particle.END_ROD, center, 3, 0.3, 0.3, 0.3, 0.02);
    }
  }

  /**
   * Plays a spiral return animation when a flag is returned.
   *
   * @param location The location where the flag is returning
   * @param teamColor The team color
   * @param world The world
   */
  public void playReturnAnimation(Location location, Color teamColor, World world) {
    if (location == null || world == null) {
      return;
    }

    Location center = location.clone().add(0.5, 0, 0.5);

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

  /**
   * Plays a pickup effect when a flag is picked up.
   *
   * @param location The pickup location
   * @param teamColor The team color
   * @param world The world
   */
  public void playPickupEffect(Location location, Color teamColor, World world) {
    if (location == null || world == null) {
      return;
    }

    Location center = location.clone().add(0.5, 0.5, 0.5);
    world.spawnParticle(
        Particle.DUST, center, 20, 0.3, 0.3, 0.3, new Particle.DustOptions(teamColor, 1.2f));
    world.spawnParticle(Particle.FIREWORK, center, 5, 0.2, 0.2, 0.2, 0.05);
  }

  /**
   * Plays a drop effect when a flag is dropped.
   *
   * @param location The drop location
   * @param teamColor The team color
   * @param world The world
   */
  public void playDropEffect(Location location, Color teamColor, World world) {
    if (location == null || world == null) {
      return;
    }

    Location center = location.clone().add(0.5, 0.5, 0.5);
    world.spawnParticle(
        Particle.DUST, center, 15, 0.2, 0.2, 0.2, new Particle.DustOptions(teamColor, 1.0f));
  }

  // ========== Auto-Return Visual Feedback ==========

  /**
   * Shows a ground circle around a dropped flag indicating the sneak-to-return radius.
   *
   * @param flagLocation The location of the dropped flag
   * @param teamColor The team color
   * @param teamPlayers Players on the team (only they see the circle)
   */
  public void showReturnGroundCircle(
      Location flagLocation, Color teamColor, Collection<Player> teamPlayers) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    World world = flagLocation.getWorld();
    Location baseLoc = flagLocation.clone().add(0.5, 0.1, 0.5);
    double sneakRadius = FlagComponentWrapper.Flags.sneakReturnRadius();
    int circlePoints = 20;

    // Only show particles to team members
    for (Player player : teamPlayers) {
      for (int i = 0; i < circlePoints; i++) {
        double angle = (i / (double) circlePoints) * 2 * Math.PI;
        double x = baseLoc.getX() + Math.cos(angle) * sneakRadius;
        double z = baseLoc.getZ() + Math.sin(angle) * sneakRadius;
        Location circleLoc = new Location(world, x, baseLoc.getY(), z);

        player.spawnParticle(
            Particle.DUST, circleLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(teamColor, 1));
      }
    }
  }

  /**
   * Shows countdown particles above a dropped flag.
   *
   * @param flagLocation The location of the dropped flag
   * @param particleType The particle type based on team
   * @param secondsRemaining Seconds until auto-return
   * @param world The world
   */
  public void showReturnCountdownParticles(
      Location flagLocation, Particle particleType, int secondsRemaining, World world) {
    if (flagLocation == null || world == null) {
      return;
    }

    Location particleLoc = flagLocation.clone().add(0.5, 1.8, 0.5);

    // Create a tight ring of 15 particles, one disappears each second
    double topRadius = 0.6;
    for (int i = 0; i < secondsRemaining; i++) {
      double angle = (i / 15.0) * 2 * Math.PI;
      double x = particleLoc.getX() + Math.cos(angle) * topRadius;
      double z = particleLoc.getZ() + Math.sin(angle) * topRadius;
      Location ringLoc = new Location(world, x, particleLoc.getY(), z);

      world.spawnParticle(particleType, ringLoc, 3, 0.02, 0.02, 0.02, 0);
    }
  }

  /**
   * Shows sneak progress bar to a player.
   *
   * @param player The player sneaking to return the flag
   * @param filledBars Number of filled progress bars
   * @param totalBars Total number of progress bars
   * @param teamColorCode The team color code (e.g., "&c" for red)
   */
  public void showSneakProgress(
      Player player, int filledBars, int totalBars, String teamColorCode) {
    if (filledBars >= totalBars) {
      return; // Don't show when complete
    }

    int emptyBars = totalBars - filledBars;

    StringBuilder progressBar = new StringBuilder();
    progressBar.append("&f[");
    progressBar.append(teamColorCode);
    for (int i = 0; i < filledBars; i++) {
      progressBar.append("█");
    }
    progressBar.append("&7");
    for (int i = 0; i < emptyBars; i++) {
      progressBar.append("█");
    }
    progressBar.append("&f]");

    player.sendActionBar(TextUtil.format(progressBar.toString()));
  }

  /**
   * Spawns progress particles around a player during sneak-to-return.
   *
   * @param player The player
   * @param teamColor The team color
   */
  public void showSneakParticles(Player player, Color teamColor) {
    if (player == null || !player.isOnline()) {
      return;
    }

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
            new Particle.DustOptions(teamColor, 0.8f));
  }

  // ========== Sound Effects ==========

  /**
   * Plays the return sound effect.
   *
   * @param location The location to play the sound
   * @param world The world
   */
  public void playReturnSound(Location location, World world) {
    if (location == null || world == null) {
      return;
    }
    world.playSound(location, Sound.ITEM_TRIDENT_RETURN, 1.2f, 1.0f);
    world.playSound(location, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
  }

  /**
   * Plays the pickup sound effect.
   *
   * @param location The location to play the sound
   * @param world The world
   */
  public void playPickupSound(Location location, World world) {
    if (location == null || world == null) {
      return;
    }
    world.playSound(location, Sound.ENTITY_ITEM_PICKUP, 1.0f, 0.8f);
    world.playSound(location, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.5f, 1.5f);
  }

  /**
   * Plays the drop sound effect.
   *
   * @param location The location to play the sound
   * @param world The world
   */
  public void playDropSound(Location location, World world) {
    if (location == null || world == null) {
      return;
    }
    world.playSound(location, Sound.ENTITY_ITEM_PICKUP, 0.8f, 0.5f);
  }

  /**
   * Plays a warning sound for low auto-return time.
   *
   * @param location The location to play the sound
   * @param world The world
   * @param secondsRemaining Seconds remaining
   */
  public void playWarningSound(Location location, World world, int secondsRemaining) {
    if (location == null || world == null || secondsRemaining > 5) {
      return;
    }
    world.playSound(
        location, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.0f + (5 - secondsRemaining) * 0.2f);
  }
}

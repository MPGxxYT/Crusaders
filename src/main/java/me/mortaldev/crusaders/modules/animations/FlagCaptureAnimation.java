package me.mortaldev.crusaders.modules.animations;

import java.util.function.Consumer;
import me.mortaldev.crusaders.Main;
import org.bukkit.*;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * Epic flag capture animation that plays when a player scores. Features: - Explosion of team-colored
 * particles - Rising spiral effect - Ground shockwave - Fireworks burst - Victory beam
 */
public class FlagCaptureAnimation implements IAnimation {

  private BukkitTask animationTask;
  private final Color teamColor;
  private final Player scorer;

  public FlagCaptureAnimation(Color teamColor, Player scorer) {
    this.teamColor = teamColor;
    this.scorer = scorer;
  }

  @Override
  public void startAnimation(Location location, ItemStack itemStack, Consumer<Item> onItemLanded) {
    startAnimation(location);
  }

  /** Start the flag capture animation at the scoring location */
  public void startAnimation(Location location) {
    if (location == null || location.getWorld() == null) {
      return;
    }

    Location center = location.clone().toCenterLocation();
    World world = center.getWorld();

    // Play initial sound
    world.playSound(center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 2.0f, 1.0f);
    world.playSound(center, Sound.ENTITY_PLAYER_LEVELUP, 2.0f, 1.2f);

    // Start the multi-stage animation
    playInitialBurst(center);
    playRisingSpiral(center);
    playGroundShockwave(center);
    playVictoryBeam(center);
    playFireworksBurst(center);
  }

  @Override
  public void cancel() {
    if (animationTask != null && !animationTask.isCancelled()) {
      animationTask.cancel();
      animationTask = null;
    }
  }

  // ========== Initial Burst ==========

  private void playInitialBurst(Location center) {
    World world = center.getWorld();
    if (world == null) return;

    // Explosive burst of team-colored particles
    for (int i = 0; i < 50; i++) {
      double angle = Math.random() * 2 * Math.PI;
      double pitch = Math.random() * Math.PI;
      double speed = 0.3 + Math.random() * 0.5;

      double x = Math.sin(pitch) * Math.cos(angle) * speed;
      double y = Math.cos(pitch) * speed;
      double z = Math.sin(pitch) * Math.sin(angle) * speed;

      world.spawnParticle(
          Particle.DUST,
          center.clone().add(0, 1, 0),
          0,
          x,
          y,
          z,
          1,
          new Particle.DustOptions(teamColor, 2.0f));
    }

    // Add some sparkles
    world.spawnParticle(Particle.END_ROD, center.clone().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.15);
    world.spawnParticle(
        Particle.FIREWORK, center.clone().add(0, 1, 0), 20, 0.3, 0.3, 0.3, 0.1);
  }

  // ========== Rising Spiral ==========

  private void playRisingSpiral(Location center) {
    World world = center.getWorld();
    if (world == null) return;

    new BukkitRunnable() {
      int ticks = 0;
      final int maxTicks = 40; // 2 seconds

      @Override
      public void run() {
        if (ticks >= maxTicks) {
          this.cancel();
          return;
        }

        double height = (ticks / (double) maxTicks) * 5.0; // Rise 5 blocks
        double angle = ticks * 0.5; // Rotation speed

        // Create double helix
        for (int i = 0; i < 2; i++) {
          double spiralAngle = angle + (i * Math.PI);
          double radius = 1.0 + (height * 0.1);
          double x = center.getX() + Math.cos(spiralAngle) * radius;
          double z = center.getZ() + Math.sin(spiralAngle) * radius;
          Location spiralLoc = new Location(world, x, center.getY() + height, z);

          world.spawnParticle(
              Particle.DUST,
              spiralLoc,
              2,
              0.05,
              0.05,
              0.05,
              0,
              new Particle.DustOptions(teamColor, 1.5f));

          // Add white sparkles
          if (ticks % 3 == 0) {
            world.spawnParticle(Particle.END_ROD, spiralLoc, 1, 0, 0, 0, 0.02);
          }
        }

        ticks++;
      }
    }.runTaskTimer(Main.getInstance(), 5L, 1L);
  }

  // ========== Ground Shockwave ==========

  private void playGroundShockwave(Location center) {
    World world = center.getWorld();
    if (world == null) return;

    new BukkitRunnable() {
      double radius = 0;
      final double maxRadius = 8.0;

      @Override
      public void run() {
        if (radius > maxRadius) {
          this.cancel();
          return;
        }

        // Draw expanding ring on ground
        for (int i = 0; i < 360; i += 10) {
          double angle = Math.toRadians(i);
          double x = center.getX() + Math.cos(angle) * radius;
          double z = center.getZ() + Math.sin(angle) * radius;
          Location ringLoc = new Location(world, x, center.getY() + 0.1, z);

          world.spawnParticle(
              Particle.DUST,
              ringLoc,
              1,
              0,
              0,
              0,
              0,
              new Particle.DustOptions(teamColor, 1.2f));

          // Add sweep attack particles
          if (i % 30 == 0) {
            world.spawnParticle(Particle.SWEEP_ATTACK, ringLoc, 1, 0, 0, 0, 0);
          }
        }

        // Play sound at expanding edge
        if (radius % 2 == 0) {
          world.playSound(center, Sound.ENTITY_WARDEN_HEARTBEAT, 0.5f, 1.5f + (float) radius * 0.1f);
        }

        radius += 0.5;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 2L);
  }

  // ========== Victory Beam ==========

  private void playVictoryBeam(Location center) {
    World world = center.getWorld();
    if (world == null) return;

    new BukkitRunnable() {
      int ticks = 0;
      final int duration = 60; // 3 seconds

      @Override
      public void run() {
        if (ticks >= duration) {
          this.cancel();
          return;
        }

        // Beam of light shooting upward
        for (double y = 0; y < 20; y += 0.5) {
          Location beamLoc = center.clone().add(0, y, 0);

          // Rotating beam particles
          double angle = ticks * 0.2;
          for (int i = 0; i < 3; i++) {
            double rotAngle = angle + (i * (2 * Math.PI / 3));
            double offsetX = Math.cos(rotAngle) * 0.3;
            double offsetZ = Math.sin(rotAngle) * 0.3;

            world.spawnParticle(
                Particle.DUST,
                beamLoc.clone().add(offsetX, 0, offsetZ),
                1,
                0,
                0,
                0,
                0,
                new Particle.DustOptions(teamColor, 1.0f));
          }

          // White core
          if (y % 1.0 < 0.5) {
            world.spawnParticle(
                Particle.DUST,
                beamLoc,
                1,
                0,
                0,
                0,
                0,
                new Particle.DustOptions(Color.WHITE, 1.5f));
          }
        }

        ticks++;
      }
    }.runTaskTimer(Main.getInstance(), 10L, 1L);
  }

  // ========== Fireworks Burst ==========

  private void playFireworksBurst(Location center) {
    World world = center.getWorld();
    if (world == null) return;

    // Schedule multiple firework bursts
    for (int delay = 0; delay < 40; delay += 10) {
      new BukkitRunnable() {
        @Override
        public void run() {
          Location burstLoc = center.clone().add(0, 3 + Math.random() * 2, 0);

          // Large burst of particles
          world.spawnParticle(
              Particle.FIREWORK,
              burstLoc,
              50,
              0.5,
              0.5,
              0.5,
              0.15);

          for (int i = 0; i < 30; i++) {
            double angle = (i / 30.0) * 2 * Math.PI;
            double radius = 2.0;
            double x = burstLoc.getX() + Math.cos(angle) * radius;
            double z = burstLoc.getZ() + Math.sin(angle) * radius;
            Location starLoc = new Location(world, x, burstLoc.getY(), z);

            world.spawnParticle(
                Particle.DUST,
                starLoc,
                1,
                0.1,
                0.1,
                0.1,
                0,
                new Particle.DustOptions(teamColor, 1.5f));
          }

          // Sound
          world.playSound(burstLoc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.5f, 1.0f);
          world.playSound(burstLoc, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.5f, 1.2f);
        }
      }.runTaskLater(Main.getInstance(), delay);
    }
  }
}

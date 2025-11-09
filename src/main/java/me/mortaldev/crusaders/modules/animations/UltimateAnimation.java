package me.mortaldev.crusaders.modules.animations;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import me.mortaldev.crusaders.Main;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * Handles the complete ultimate item spawn animation sequence. Can be used standalone without any
 * match context.
 */
public class UltimateAnimation implements IAnimation {

  // Configuration
  private final int itemFallDurationTicks;
  private final double spawnAnimationHeight;
  private final double ringFallSpeed;
  private final double beamRingRadius;
  private final int beamRingSpawnInterval;

  // Animation state
  private BukkitTask spawnTask;
  private BukkitTask beamRingTask;
  private BukkitTask idleTask;
  private Item spawnedItem;

  public UltimateAnimation() {
    this(125, 30.0, 2.5, 0.25, 10);
  }

  public UltimateAnimation(
      int itemFallDurationTicks,
      double spawnAnimationHeight,
      double ringFallSpeed,
      double beamRingRadius,
      int beamRingSpawnInterval) {
    this.itemFallDurationTicks = itemFallDurationTicks;
    this.spawnAnimationHeight = spawnAnimationHeight;
    this.ringFallSpeed = ringFallSpeed;
    this.beamRingRadius = beamRingRadius;
    this.beamRingSpawnInterval = beamRingSpawnInterval;
  }

  /** Start the complete animation sequence at the given location */
  public void startAnimation(Location location, ItemStack itemStack) {
    startAnimation(location, itemStack, null);
  }

  /** Start the complete animation sequence with a callback when the item lands */
  @Override
  public void startAnimation(Location location, ItemStack itemStack, Consumer<Item> onItemLanded) {
    Location centered = location.clone().toCenterLocation();
    playSpawnAnimation(centered, () -> dropUltimateItem(centered, itemStack, onItemLanded));
  }

  /** Cancel all active animations */
  @Override
  public void cancel() {
    if (spawnTask != null) {
      spawnTask.cancel();
      spawnTask = null;
    }
    if (beamRingTask != null) {
      beamRingTask.cancel();
      beamRingTask = null;
    }
    if (idleTask != null) {
      idleTask.cancel();
      idleTask = null;
    }
    if (spawnedItem != null && spawnedItem.isValid()) {
      spawnedItem.remove();
      spawnedItem = null;
    }
  }

  public Item getSpawnedItem() {
    return spawnedItem;
  }

  // ========== Spawn Animation ==========

  private void playSpawnAnimation(Location location, Runnable onComplete) {
    World world = location.getWorld();
    if (world == null) return;

    world.playSound(location, Sound.BLOCK_BEACON_POWER_SELECT, 2.0F, 0.5F);

    final Particle.DustOptions whiteDust = new Particle.DustOptions(Color.WHITE, 1.5F);

    // Start the beam ring animation that continues throughout
    startBeamRingAnimation(location);

    spawnTask =
        new BukkitRunnable() {
          private double ringY = location.getY() + spawnAnimationHeight;
          private final double groundY = location.getY();

          @Override
          public void run() {
            // Check if main ring has landed
            if (ringY <= groundY) {
              world.playSound(location, Sound.ENTITY_WARDEN_SONIC_BOOM, 2.0F, 1F);
              playShockwave(location);
              onComplete.run();
              this.cancel();
              return;
            }

            // Draw the main falling ring
            renderRing(world, location, ringY, 2.0, whiteDust);
            ringY -= ringFallSpeed;
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private void startBeamRingAnimation(Location location) {
    World world = location.getWorld();
    if (world == null) return;

    final List<FallingRing> beamRings = new ArrayList<>();
    final Particle.DustOptions blueDust =
        new Particle.DustOptions(Color.fromRGB(0, 150, 255), 1.2F);
    final Particle.DustOptions whiteDust = new Particle.DustOptions(Color.WHITE, 1.2F);
    final boolean[] pickDust = {true};
    final int[] ticksLength = {0};

    beamRingTask =
        new BukkitRunnable() {
          private int ticks = 0;

          @Override
          public void run() {

            // Spawn beam rings periodically
            if (ticks % beamRingSpawnInterval == 0) {
              beamRings.add(
                  new FallingRing(spawnAnimationHeight, pickDust[0] ? blueDust : whiteDust));
              pickDust[0] = !pickDust[0];
            }

            // Update and render beam rings
            beamRings.removeIf(
                ring -> {
                  if (ring.getYOffset() < -1.0) {
                    //                    System.out.println(ticks); // debug for timing
                    return true;
                  }
                  return false;
                });
            for (FallingRing ring : beamRings) {
              ring.update();
              renderRing(world, location, ring, beamRingRadius);
            }

            ticks++;
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private void renderRing(World world, Location center, FallingRing ring, double radius) {
    for (int i = 0; i < 360; i += 45) {
      double angle = Math.toRadians(i);
      double x = radius * Math.cos(angle);
      double z = radius * Math.sin(angle);
      world.spawnParticle(
          Particle.DUST,
          center.getX() + x,
          center.getY() + ring.getYOffset(),
          center.getZ() + z,
          1,
          0,
          0,
          0,
          0,
          ring.getDustOptions());
    }
  }

  private void renderRing(
      World world, Location center, double y, double radius, Particle.DustOptions dust) {
    for (int i = 0; i < 360; i += 15) {
      double angle = Math.toRadians(i);
      double x = radius * Math.cos(angle);
      double z = radius * Math.sin(angle);
      world.spawnParticle(
          Particle.DUST, center.getX() + x, y, center.getZ() + z, 1, 0, 0, 0, 0, dust);
    }
  }

  // ========== Shockwave Effect ==========

  private void playShockwave(Location location) {
    World world = location.getWorld();
    if (world == null) return;

    new BukkitRunnable() {
      private double currentRadius = 0;
      private final double maxRadius = 30.0;

      @Override
      public void run() {
        if (currentRadius > maxRadius) {
          this.cancel();
          return;
        }

        for (int i = 0; i < 360; i += 10) {
          double angle = Math.toRadians(i);
          double x = currentRadius * Math.cos(angle);
          double z = currentRadius * Math.sin(angle);
          Location particleLoc = location.clone().add(x, 0, z);

          Block groundBlock = findGroundBlock(world, particleLoc);
          if (groundBlock != null) {
            Location particleSpawn = groundBlock.getLocation().add(0.5, 1.2, 0.5);
            world.spawnParticle(Particle.SWEEP_ATTACK, particleSpawn, 1, 0, 0, 0, 0);
          }
        }
        currentRadius += 0.75;
      }
    }.runTaskTimer(Main.getInstance(), 2L, 1L);
  }

  private Block findGroundBlock(World world, Location location) {
    for (int y = location.getBlockY() + 5; y > location.getBlockY() - 10; y--) {
      Block block = world.getBlockAt(location.getBlockX(), y, location.getBlockZ());
      if (block.getType().isSolid()) {
        return block;
      }
    }
    return null;
  }

  // ========== Item Drop and Animation ==========

  private void dropUltimateItem(
      Location groundLocation, ItemStack itemStack, Consumer<Item> onItemLanded) {
    Location finalItemLocation = groundLocation.clone().add(0, 2, 0);

    double beamHeight = calculateBeamHeight(finalItemLocation, spawnAnimationHeight);
    Location startItemLocation = finalItemLocation.clone().add(0, beamHeight, 0);

    Item itemEntity =
        groundLocation
            .getWorld()
            .dropItem(
                startItemLocation,
                itemStack,
                item -> {
                  item.setVelocity(new Vector(0, 0, 0));
                  item.setGravity(false);
                  item.setWillAge(false);
                });

    itemEntity.setPickupDelay(itemFallDurationTicks + 20); // Fall duration + 1s buffer
    itemEntity.setGlowing(true);
    this.spawnedItem = itemEntity;

    animateItemDescent(itemEntity, finalItemLocation, beamHeight, groundLocation, onItemLanded);
  }

  private double calculateBeamHeight(Location location, double maxHeight) {
    for (int i = 0; i < maxHeight; i++) {
      if (location.clone().add(0, i, 0).getBlock().getType() != Material.AIR) {
        return i - 1;
      }
    }
    return maxHeight;
  }

  private void animateItemDescent(
      Item itemEntity,
      Location finalLocation,
      double startHeight,
      Location groundLocation,
      Consumer<Item> onItemLanded) {
    double speedPerTick = startHeight / itemFallDurationTicks;
    Vector descentVelocity = new Vector(0, -speedPerTick, 0);

    new BukkitRunnable() {
      @Override
      public void run() {
        if (itemEntity.getLocation().getY() <= finalLocation.getY() || !itemEntity.isValid()) {
          if (itemEntity.isValid()) {
            itemEntity.setVelocity(new Vector(0, 0, 0));
            itemEntity.teleport(finalLocation);
            playIdleAnimation(itemEntity, groundLocation);
            if (onItemLanded != null) {
              onItemLanded.accept(itemEntity);
            }
          }
          this.cancel();
          return;
        }
        itemEntity.setVelocity(descentVelocity);
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  // ========== Idle Animation ==========

  private void playIdleAnimation(Item itemEntity, Location groundLocation) {
    idleTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (itemEntity == null || !itemEntity.isValid()) {
              beamRingTask.cancel();
              this.cancel();
              return;
            }

            World world = itemEntity.getWorld();
            Location itemLocation = itemEntity.getLocation();

            playAmbientSounds(world, itemLocation);

            spawnAuraParticles(world, itemLocation);
            spawnTwinklingSparks(world, groundLocation, itemEntity);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private void playAmbientSounds(World world, Location location) {
    world.playSound(location, Sound.BLOCK_CONDUIT_AMBIENT_SHORT, 0.5F, 0.5F);
    world.playSound(location, Sound.BLOCK_BEACON_AMBIENT, 0.5F, 0.5F);
  }

  private void spawnAuraParticles(World world, Location itemLocation) {
    Vector direction =
        new Vector(
            (Math.random() - 0.5) * 4, (Math.random() - 0.5) * 2 + 1, (Math.random() - 0.5) * 4);

    world.spawnParticle(
        Particle.END_ROD,
        itemLocation.clone().add(direction),
        0,
        -direction.getX() / 15,
        -direction.getY() / 15,
        -direction.getZ() / 15,
        0.5);
  }

  private void spawnTwinklingSparks(World world, Location groundLocation, Item itemEntity) {
    int radius = 15;
    new BukkitRunnable() {
      @Override
      public void run() {
        if (!itemEntity.isValid()) {
          this.cancel();
          return;
        }

        int sparkCount = (int) (Math.random() * 30);
        for (int i = 0; i < sparkCount; i++) {
          double offsetX = (Math.random() - 0.5) * (radius * 2);
          double offsetY = Math.random() * (radius * 0.5);
          double offsetZ = (Math.random() - 0.5) * (radius * 2);

          world.spawnParticle(
              Particle.ELECTRIC_SPARK,
              groundLocation.clone().add(offsetX, offsetY, offsetZ),
              1,
              0,
              0,
              0,
              0);
        }
      }
    }.runTaskLater(Main.getInstance(), (long) (Math.random() * 10));
  }

  // ========== Helper Class ==========

  private static class FallingRing {
    private final Particle.DustOptions dustOptions;
    private double yOffset;

    public FallingRing(double startYOffset, Particle.DustOptions dustOptions) {
      this.yOffset = startYOffset;
      this.dustOptions = dustOptions;
    }

    public double getYOffset() {
      return yOffset;
    }

    public void update() {
      this.yOffset -= 0.25;
    }

    public Particle.DustOptions getDustOptions() {
      return dustOptions;
    }
  }
}

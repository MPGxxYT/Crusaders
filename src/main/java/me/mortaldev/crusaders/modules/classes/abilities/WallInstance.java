package me.mortaldev.crusaders.modules.classes.abilities;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class WallInstance {
  private final Set<Block> wallBlocks;
  private final Set<Block> brokenBlocks;
  private final Map<Block, BlockBreakProgress> breakProgress;
  private final Location centerLocation;
  private final BlockFace direction;
  private final Player owner;
  private final int totalBlocks;
  private boolean isDestroyed;
  private BukkitRunnable expirationTask;

  public WallInstance(Location center, BlockFace direction, Player owner) {
    this.wallBlocks = new HashSet<>();
    this.brokenBlocks = new HashSet<>();
    this.breakProgress = new HashMap<>();
    this.centerLocation = center.clone();
    this.direction = direction;
    this.owner = owner;
    this.totalBlocks = AbilitiesWrapper.Garrison.wallWidth() * AbilitiesWrapper.Garrison.wallHeight();
    this.isDestroyed = false;
  }

  public void addBlock(Block block) {
    wallBlocks.add(block);
  }

  public Set<Block> getWallBlocks() {
    return new HashSet<>(wallBlocks);
  }

  public boolean containsBlock(Block block) {
    return wallBlocks.contains(block);
  }

  public void onBlockBroken(Block block) {
    if (!wallBlocks.contains(block) || isDestroyed) {
      return;
    }

    brokenBlocks.add(block);
    wallBlocks.remove(block); // Remove from wall blocks so it's no longer tracked
    breakProgress.remove(block);

    // Check if damage threshold exceeded
    double damagePercent = (double) brokenBlocks.size() / totalBlocks;
    if (damagePercent >= AbilitiesWrapper.Garrison.damageThreshold()) {
      collapse();
    }
  }

  public void startBreaking(Block block, Player player) {
    if (!wallBlocks.contains(block) || isDestroyed) {
      return;
    }

    BlockBreakProgress progress = breakProgress.computeIfAbsent(block, b -> new BlockBreakProgress(block, player));
    progress.start();
  }

  public void stopBreaking(Block block, Player player) {
    BlockBreakProgress progress = breakProgress.get(block);
    if (progress != null && progress.player.equals(player)) {
      breakProgress.remove(block);
      progress.cancel();
    }
  }

  public void startExpirationTimer() {
    int durationTicks = AbilitiesWrapper.Garrison.duration() * 20;
    expirationTask = new BukkitRunnable() {
      @Override
      public void run() {
        if (!isDestroyed) {
          expire();
        }
      }
    };
    expirationTask.runTaskLater(Main.getPlugin(Main.class), durationTicks);
  }

  private void collapse() {
    if (isDestroyed) {
      return;
    }
    isDestroyed = true;

    // Cancel expiration timer
    if (expirationTask != null && !expirationTask.isCancelled()) {
      expirationTask.cancel();
    }

    // Cancel all break progress
    for (BlockBreakProgress progress : breakProgress.values()) {
      progress.cancel();
    }
    breakProgress.clear();

    // Play crumble animation with collapse sound (from damage)
    playCrumbleAnimation(true);
  }

  private void expire() {
    if (isDestroyed) {
      return;
    }
    isDestroyed = true;

    // Cancel all break progress
    for (BlockBreakProgress progress : breakProgress.values()) {
      progress.cancel();
    }
    breakProgress.clear();

    // Play crumble animation with expire sound (natural timeout)
    playCrumbleAnimation(false);
  }

  private void playCrumbleAnimation(boolean isCollapse) {
    int animationTicks = AbilitiesWrapper.Garrison.crumbleAnimationTicks();

    // Make collapse animation 2x faster than natural expiration
    if (isCollapse) {
      animationTicks = Math.max(1, animationTicks / 2);
    }

    List<Block> remainingBlocks = new ArrayList<>(wallBlocks);
    remainingBlocks.removeAll(brokenBlocks);

    if (remainingBlocks.isEmpty()) {
      cleanup();
      return;
    }

    // Play initial sound at center location based on destruction type
    if (!remainingBlocks.isEmpty()) {
      Location centerSound = remainingBlocks.get(0).getLocation().add(0.5, 0.5, 0.5);
      if (isCollapse) {
        // Wall collapsed from damage - dramatic crash sound
        centerSound.getWorld().playSound(centerSound, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, 1.5f, 0.6f);
        centerSound.getWorld().playSound(centerSound, Sound.BLOCK_ANVIL_LAND, 0.8f, 1.2f);
      } else {
        // Wall expired naturally - softer crumbling sound
        centerSound.getWorld().playSound(centerSound, Sound.BLOCK_GRAVEL_BREAK, 1.0f, 0.7f);
      }
    }

    // Shuffle for random crumbling effect
    Collections.shuffle(remainingBlocks);

    int blocksPerTick = Math.max(1, remainingBlocks.size() / animationTicks);

    new BukkitRunnable() {
      int currentIndex = 0;

      @Override
      public void run() {
        if (currentIndex >= remainingBlocks.size()) {
          cleanup();
          cancel();
          return;
        }

        int endIndex = Math.min(currentIndex + blocksPerTick, remainingBlocks.size());
        for (int i = currentIndex; i < endIndex; i++) {
          Block block = remainingBlocks.get(i);
          Location loc = block.getLocation().add(0.5, 0.5, 0.5);

          // Particle effects
          block.getWorld().spawnParticle(Particle.BLOCK, loc, 10, 0.3, 0.3, 0.3, 0.1, block.getBlockData());
          block.getWorld().spawnParticle(Particle.CLOUD, loc, 5, 0.2, 0.2, 0.2, 0.05);

          // Sound effect
          block.getWorld().playSound(loc, Sound.BLOCK_WOOD_BREAK, 0.5f, 0.8f);

          // Remove block
          block.setType(Material.AIR);
        }

        currentIndex = endIndex;
      }
    }.runTaskTimer(Main.getPlugin(Main.class), 0, 1);
  }

  private void cleanup() {
    wallBlocks.clear();
    brokenBlocks.clear();
    breakProgress.clear();
    Garrison.getInstance().removeWall(this);
  }

  public boolean isDestroyed() {
    return isDestroyed;
  }

  public Player getOwner() {
    return owner;
  }

  /**
   * Inner class to track block breaking progress
   */
  private class BlockBreakProgress {
    private final Block block;
    private final Player player;
    private BukkitRunnable task;
    private int ticksElapsed;
    private int requiredTicks;

    public BlockBreakProgress(Block block, Player player) {
      this.block = block;
      this.player = player;
      this.ticksElapsed = 0;
      this.requiredTicks = calculateBreakTicks(player);
    }

    private int calculateBreakTicks(Player player) {
      ItemStack tool = player.getInventory().getItemInMainHand();

      // Base break time from config
      int baseTicks = AbilitiesWrapper.Garrison.baseBreakTime();

      // Get mining speed from gear attributes
      double miningSpeed = 1.0; // Default
      AttributeSet attributeSet = AttributeSet.readFromPDC(tool);
      if (attributeSet != null) {
        miningSpeed = attributeSet.get(ItemAttribute.MINING_SPEED);
      }

      // Get efficiency level
      int efficiencyLevel = tool.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.EFFICIENCY);

      // Calculate speed multiplier from efficiency
      // Efficiency formula: Each level adds 30% speed
      double efficiencyMultiplier = 1.0 + (efficiencyLevel * 0.3); // Each level = 30% faster

      // Apply haste/mining fatigue effects
      double effectMultiplier = 1.0;
      if (player.hasPotionEffect(org.bukkit.potion.PotionEffectType.HASTE)) {
        int hasteLevel = player.getPotionEffect(org.bukkit.potion.PotionEffectType.HASTE).getAmplifier() + 1;
        effectMultiplier *= (1.0 + (hasteLevel * 0.2)); // Each haste level = 20% faster
      }
      if (player.hasPotionEffect(org.bukkit.potion.PotionEffectType.MINING_FATIGUE)) {
        int fatigueLevel = player.getPotionEffect(org.bukkit.potion.PotionEffectType.MINING_FATIGUE).getAmplifier() + 1;
        effectMultiplier *= (1.0 / (1.0 + fatigueLevel)); // Slowdown from fatigue
      }

      // Calculate final ticks: base time divided by all speed multipliers
      // Mining speed is a multiplier (1.0 = normal, 2.0 = 2x faster, etc.)
      double totalMultiplier = miningSpeed * efficiencyMultiplier * effectMultiplier;
      int adjustedTicks = (int) (baseTicks / totalMultiplier);

      return Math.max(5, adjustedTicks); // Minimum 5 ticks (0.25s)
    }

    public void start() {
      if (task != null && !task.isCancelled()) {
        // Recalculate in case tool changed
        int newRequiredTicks = calculateBreakTicks(player);
        if (newRequiredTicks != requiredTicks) {
          requiredTicks = newRequiredTicks;
        }
        return;
      }

      ticksElapsed = 0;
      requiredTicks = calculateBreakTicks(player);

      task = new BukkitRunnable() {
        @Override
        public void run() {
          // Check if player is still online and in the same world
          if (!player.isOnline() || !player.getWorld().equals(block.getWorld())) {
            breakProgress.remove(block);
            cancel();
            return;
          }

          ticksElapsed++;

          // Show breaking progress (0-10 stages)
          int stage = Math.min(9, (int) ((ticksElapsed / (float) requiredTicks) * 10));

          // Send block damage to all nearby players for better visuals
          block.getWorld().getNearbyPlayers(block.getLocation(), 32).forEach(p ->
              p.sendBlockDamage(block.getLocation(), stage / 10f, 31416) // Use consistent ID for all players
          );

          // Check if broken
          if (ticksElapsed >= requiredTicks) {
            Location loc = block.getLocation().add(0.5, 0.5, 0.5);

            // Particle effects
            block.getWorld().spawnParticle(Particle.BLOCK, loc, 20, 0.3, 0.3, 0.3, 0.1, block.getBlockData());

            // Sound effect
            block.getWorld().playSound(loc, Sound.BLOCK_WOOD_BREAK, 1.0f, 1.0f);

            // Remove block
            block.setType(Material.AIR);

            // Notify wall
            breakProgress.remove(block);
            onBlockBroken(block);
            cancel();
          }
        }
      };

      task.runTaskTimer(Main.getPlugin(Main.class), 0, 1);
    }

    public void cancel() {
      if (task != null && !task.isCancelled()) {
        task.cancel();

        // Reset block damage for all nearby players
        block.getWorld().getNearbyPlayers(block.getLocation(), 32).forEach(p ->
            p.sendBlockDamage(block.getLocation(), 0.0f, 31416)
        );
      }
    }
  }
}

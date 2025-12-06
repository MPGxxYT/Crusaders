package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.wrappers.UltimateComponentWrapper;
import me.mortaldev.crusaders.modules.animations.UltimateAnimation;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplatePoint;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * Generic ultimate spawning component. Manages ultimate item spawning at fixed locations with
 * configurable spawn times.
 *
 * @param <C> The match context type
 */
public class UltimateComponent<C extends MatchContext> extends AbstractMatchComponent<C> {

  private UUID ultimateHolder;
  private BukkitTask ultimateHolderTask;
  private BukkitTask ultimateTask;
  private BukkitTask safeLocationTracker;
  private BukkitTask droppedItemParticleTask;
  private UltimateAnimation currentAnimation;
  private Match<C> match;
  private UltimatePickupCallback ultimatePickupCallback;
  private UltimateSpawnCallback ultimateSpawnCallback;
  private Location lastSafeLocation;

  // ========== Initial Functions ==========

  @Override
  public String getComponentId() {
    return "ultimate";
  }

  @Override
  public void initialize(C context) {
    if (!UltimateComponentWrapper.Ultimate.enabled()) {
      return;
    }
    context
        .<Match<C>>getData("match")
        .ifPresentOrElse(
            cMatch -> this.match = cMatch,
            () -> Main.warn("Match not found in context for UltimateComponent"));
  }

  // ========== Methods ==========

  public void startUltimateTimer() {

    if (!UltimateComponentWrapper.Ultimate.enabled()) {
      return;
    }
    clearUltimateHolder();

    if (ultimateTask != null) {
      ultimateTask.cancel();
    }

    AtomicInteger secondsCounter =
        new AtomicInteger(UltimateComponentWrapper.Ultimate.spawnInterval());

    ultimateTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (secondsCounter.getAndDecrement() <= 0) {
              spawnUltimate();
              this.cancel();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20L);
  }

  @Override
  public void cleanup(C context) {
    clearUltimateHolder();
    if (ultimateTask != null) {
      ultimateTask.cancel();
    }
    if (currentAnimation != null) {
      currentAnimation.cancel();
      currentAnimation = null;
    }
    if (droppedItemParticleTask != null) {
      droppedItemParticleTask.cancel();
      droppedItemParticleTask = null;
    }
    match = null;
  }

  public void spawnUltimate() {
    try {
      if (match == null || match.getLobby() == null) {
        Main.warn("Cannot spawn ultimate - match or lobby is null");
        return;
      }

      World world = match.getLobby().getWorld();
      if (world == null) {
        Main.warn("Cannot spawn ultimate - world is null");
        return;
      }

      Template template = match.getLobby().getMap().getTemplate();
      if (template == null) {
        Main.warn("Cannot spawn ultimate - template is null");
        return;
      }

      var point = getUltSpawn(template, world);
      if (point == null) {
        Main.warn("Cannot spawn ultimate - ultSpawn point not found in template");
        return;
      }

      Location ultSpawn = point.getLocation();
      if (ultSpawn == null) {
        Main.warn("Cannot spawn ultimate - ultSpawn location is null");
        return;
      }

      ultimateTask.cancel();

      // Get the ultimate item
      ItemStack itemStack = getUltimateItemStack();
      if (itemStack == null) return;

      // Cancel any existing animation
      if (currentAnimation != null) {
        currentAnimation.cancel();
      }

      if (UltimateComponentWrapper.Ultimate.showSpawnAnimation()) {
        currentAnimation = new UltimateAnimation();
        currentAnimation.startAnimation(ultSpawn.clone(), itemStack, item -> announceSpawn());
      } else {
        world.dropItem(
            ultSpawn.clone().add(0, 2, 0),
            itemStack,
            item -> {
              item.setVelocity(new Vector(0, 0, 0));
              item.setGlowing(true);
              item.setGravity(false);
              item.setWillAge(false);
            });
        announceSpawn();
      }

      // Create and start new animation
    } catch (Exception e) {
      Main.severe("Error spawning ultimate.");
      e.printStackTrace();
    }
  }

  public TemplatePoint getUltSpawn(Template template, World world) {
    return template.getPointWithWorld(UltimateComponentWrapper.Ultimate.spawnPoint(), world);
  }

  private void announceSpawn() {
    if (!UltimateComponentWrapper.Ultimate.announceSpawn()) {
      return;
    }
    World world = match.getLobby().getWorld();
    UltimateComponentWrapper.Ultimate.spawnMessages()
        .forEach(message -> world.sendMessage(TextUtil.format(message)));
  }

  private ItemStack getUltimateItemStack() {
    ItemStack itemStack = match.getLobby().getButtonManager().getIcon("ultDiamond", null);
    if (itemStack == null) {
      Main.warn("Cannot get ultimate item - ultDiamond button icon is null");
      return null;
    }
    return itemStack;
  }

  public boolean isUltimateHolder(Player player) {
    return ultimateHolder != null && ultimateHolder.equals(player.getUniqueId());
  }

  public void dropUltimate() {
    if (ultimateHolder == null) {
      return;
    }
    Optional<Player> ultimateHolderAsPlayer = getUltimateHolderAsPlayer();
    Location safeLocation = lastSafeLocation;
    clearUltimateHolder();
    if (ultimateHolderAsPlayer.isEmpty()) {
      return;
    }
    Player player = ultimateHolderAsPlayer.get();
    // Use last safe location if available, otherwise fall back to player location
    Location dropLocation = safeLocation != null ? safeLocation : player.getLocation();
    ItemStack ultimateItemStack = getUltimateItemStack();
    if (ultimateItemStack == null) {
      Main.warn("Failed to drop ultimate - item stack is null");
      return;
    }

    // Cancel any existing dropped item particle task
    if (droppedItemParticleTask != null) {
      droppedItemParticleTask.cancel();
      droppedItemParticleTask = null;
    }

    Item droppedItem =
        player
            .getWorld()
            .dropItem(
                dropLocation,
                ultimateItemStack,
                item -> {
                  item.setGlowing(true);
                  item.setWillAge(false);
                });

    // Start particle effects after 10 seconds
    startDroppedItemParticles(droppedItem);
  }

  private void startDroppedItemParticles(Item item) {
    droppedItemParticleTask =
        new BukkitRunnable() {
          private int ticksElapsed = 0;
          private final int delayTicks = 20; // 10 seconds

          @Override
          public void run() {
            if (item == null || !item.isValid()) {
              this.cancel();
              droppedItemParticleTask = null;
              return;
            }

            ticksElapsed++;

            // Only show particles after 10 seconds
            if (ticksElapsed < delayTicks) {
              return;
            }

            World world = item.getWorld();
            Location itemLocation = item.getLocation();

            // Ambient humming sounds (matches spawn animation)
            if (ticksElapsed % 20 == 0) {
              world.playSound(itemLocation, Sound.BLOCK_CONDUIT_AMBIENT_SHORT, 0.5F, 0.5F);
              world.playSound(itemLocation, Sound.BLOCK_BEACON_AMBIENT, 0.5F, 0.5F);
            }

            // Subtle END_ROD particles floating upward (matches ultimate theme)
            if (ticksElapsed % 5 == 0) {
              world.spawnParticle(
                  Particle.END_ROD, itemLocation.clone().add(0, 0.3, 0), 1, 0.2, 0.1, 0.2, 0.02);
            }

            // Occasional blue/white dust particles in a small ring
            if (ticksElapsed % 20 == 0) {
              for (int i = 0; i < 8; i++) {
                double angle = (i / 8.0) * 2 * Math.PI;
                double x = 0.5 * Math.cos(angle);
                double z = 0.5 * Math.sin(angle);
                world.spawnParticle(
                    Particle.DUST,
                    itemLocation.clone().add(x, 0.2, z),
                    1,
                    0,
                    0,
                    0,
                    0,
                    new Particle.DustOptions(Color.fromRGB(0, 150, 255), 0.8f));
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  // ========== Safe Location Tracking ==========

  private void startSafeLocationTracking(Player player) {
    stopSafeLocationTracking();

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

  private void stopSafeLocationTracking() {
    if (safeLocationTracker != null && !safeLocationTracker.isCancelled()) {
      safeLocationTracker.cancel();
    }
    safeLocationTracker = null;
    lastSafeLocation = null;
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

  public Optional<Player> getUltimateHolderAsPlayer() {
    if (ultimateHolder == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(Bukkit.getPlayer(ultimateHolder));
  }

  public UUID getUltimateHolder() {
    return ultimateHolder;
  }

  public void clearUltimateHolder() {
    if (ultimateHolder != null) {
      getUltimateHolderAsPlayer()
          .ifPresent(
              player -> match.getLobby().getButtonManager().untrackButton(player, "ultDiamond"));
    }
    this.ultimateHolder = null;

    if (ultimateHolderTask != null) {
      ultimateHolderTask.cancel();
      ultimateHolderTask = null;
    }

    stopSafeLocationTracking();
  }

  public void setUltimateHolder(Player ultimateHolder) {
    this.ultimateHolder = ultimateHolder.getUniqueId();

    if (ultimateHolderTask != null) {
      ultimateHolderTask.cancel();
    }

    // Cancel dropped item particles when someone picks up the ultimate
    if (droppedItemParticleTask != null) {
      droppedItemParticleTask.cancel();
      droppedItemParticleTask = null;
    }

    // Start tracking safe locations for the holder
    startSafeLocationTracking(ultimateHolder);

    ultimateHolderTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!ultimateHolder.isOnline()) {
              this.cancel();
              return;
            }
            ultimateHolder
                .getWorld()
                .spawnParticle(
                    Particle.END_ROD, ultimateHolder.getLocation().add(0, 0.5, 0), 1, 0, 0, 0, 0);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 10L);
  }

  // ========== Handle Methods ==========

  public void handlePickup(Player player) {
    match.getLobby().getButtonManager().trackButton(player, "ultDiamond");
    player.playSound(
        player.getLocation(), Sound.BLOCK_CHISELED_BOOKSHELF_PICKUP_ENCHANTED, 2.0f, 0.75f);
    player.sendMessage(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
    player.sendActionBar(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
    setUltimateHolder(player);
  }

  public void handleUltimateExecution() {
    startUltimateTimer();
  }

  // ========== Callback ==========

  public void setPickupCallback(UltimatePickupCallback onUltimatePickup) {
    this.ultimatePickupCallback = onUltimatePickup;
  }

  public void setSpawnCallback(UltimateSpawnCallback onUltimateSpawn) {
    this.ultimateSpawnCallback = onUltimateSpawn;
  }

  public UltimateSpawnCallback getUltimateSpawnCallback() {
    return ultimateSpawnCallback;
  }

  public UltimatePickupCallback getUltimatePickupCallback() {
    return ultimatePickupCallback;
  }

  @FunctionalInterface
  public interface UltimatePickupCallback {
    void onUltimatePickup(Player player, Location location);
  }

  @FunctionalInterface
  public interface UltimateSpawnCallback {
    void onUltimateSpawn(Location location);
  }
}

package me.mortaldev.crusaders.modules.classes.passives;

import java.util.*;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.PassivesWrapper;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

public class Unbroken extends Passive implements Listen {

  private static final Unbroken instance = new Unbroken();

  // Store UUIDs of players who currently have the passive active.
  private final transient Set<UUID> activePlayers = new HashSet<>();
  // Track players who currently have the buff (sharpness) active
  private final transient Set<UUID> buffActivePlayers = new HashSet<>();
  // Track particle tasks for each player
  private final transient Map<UUID, BukkitTask> particleTasks = new HashMap<>();

  private final transient Enchantment enchantment = Enchantment.SHARPNESS; // Sharpness

  private Unbroken() {}

  public static Unbroken getInstance() {
    return instance;
  }

  @Override
  public String getDefaultName() {
    return "Unbroken";
  }

  @Override
  public String getDefaultDescription() {
    return "Grants Sharpness " + PassivesWrapper.Unbroken.enchantmentLevel() + " when your Health is less than " + (int)(PassivesWrapper.Unbroken.healthThreshold() * 100) + "%.";
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    activePlayers.add(player.getUniqueId());
    checkAndUpdate(player);
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    activePlayers.remove(player.getUniqueId());
    buffActivePlayers.remove(player.getUniqueId());
    stopParticles(player);
    updateSword(player, false);
  }

  @Override
  public void cleanup(Lobby lobby) {
    activePlayers.forEach(
        uuid -> {
          Player player = Objects.requireNonNull(Bukkit.getPlayer(uuid));
          remove(lobby, player);
        });
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlayerDamage(EntityDamageEvent event) {
    Entity entity = event.getEntity();

    if (entity instanceof Player player && activePlayers.contains(player.getUniqueId())) {
      checkAndUpdate(player);
    }
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlayerRegen(EntityRegainHealthEvent event) {
    Entity entity = event.getEntity();

    if (entity instanceof Player player && activePlayers.contains(player.getUniqueId())) {
      // Schedule check for next tick after health is regained
      Bukkit.getScheduler().runTask(Main.getInstance(), () -> checkAndUpdate(player));
    }
  }

  /** Checks the player's health and applies or removes the enchantment. */
  private void checkAndUpdate(Player player) {
    double health = player.getHealth();
    double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
    UUID playerId = player.getUniqueId();

    boolean conditionMet = health <= (maxHealth * PassivesWrapper.Unbroken.healthThreshold());
    boolean wasActive = buffActivePlayers.contains(playerId);

    if (conditionMet && !wasActive) {
      // Activate buff for the first time
      buffActivePlayers.add(playerId);
      updateSword(player, true);
      playActivationEffects(player);
      startParticles(player);
    } else if (conditionMet) {
      // Condition still met, keep buff active
      updateSword(player, true);
    } else if (wasActive) {
      // Condition no longer met, remove buff
      buffActivePlayers.remove(playerId);
      updateSword(player, false);
      stopParticles(player);
    }
  }

  /** Applies or removes the sharpness enchantment from all swords in player's inventory. */
  private void updateSword(Player player, boolean addEnchant) {
    // Check all items in inventory
    for (ItemStack item : player.getInventory().getContents()) {
      if (item == null) {
        continue;
      }

      if (Tag.ITEMS_SWORDS.isTagged(item.getType())) {
        if (addEnchant) {
          if (item.getEnchantmentLevel(enchantment) < PassivesWrapper.Unbroken.enchantmentLevel()) {
            item.addUnsafeEnchantment(enchantment, PassivesWrapper.Unbroken.enchantmentLevel());
          }
        } else {
          if (item.getEnchantmentLevel(enchantment) == PassivesWrapper.Unbroken.enchantmentLevel()) {
            item.removeEnchantment(enchantment);
          }
        }
      }
    }
  }

  /** Plays activation sound and initial particle burst. */
  private void playActivationEffects(Player player) {
    // Play activation sound - sword sharpening/metal sound
    player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 0.5f, 1.3f);

    // Play initial particle burst
    Location loc = player.getLocation().add(0, 1, 0);
    player.getWorld().spawnParticle(Particle.CRIT, loc, 20, 0.4, 0.5, 0.4, 0.1);
  }

  /** Starts a repeating particle effect while the buff is active. */
  private void startParticles(Player player) {
    UUID playerId = player.getUniqueId();

    // Cancel existing task if any
    stopParticles(player);

    // Create repeating particle task (every 20 ticks = 1 second)
    BukkitTask task =
        Bukkit.getScheduler()
            .runTaskTimer(
                Main.getInstance(),
                () -> {
                  if (!buffActivePlayers.contains(playerId) || !player.isOnline()) {
                    stopParticles(player);
                    return;
                  }

                  // Spawn subtle crit particles around player
                  Location loc = player.getLocation().add(0, 0.5, 0);
                  player.getWorld().spawnParticle(Particle.CRIT, loc, 3, 0.3, 0.3, 0.3, 0.02);
                },
                0L,
                PassivesWrapper.Unbroken.particleInterval());

    particleTasks.put(playerId, task);
  }

  /** Stops the particle effect for a player. */
  private void stopParticles(Player player) {
    UUID playerId = player.getUniqueId();
    BukkitTask task = particleTasks.remove(playerId);
    if (task != null) {
      task.cancel();
    }
  }
}

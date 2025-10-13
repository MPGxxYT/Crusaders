package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class LowHealthSharpness extends Passive implements Listen {

  private static final LowHealthSharpness instance = new LowHealthSharpness();

  // Store UUIDs of players who currently have the passive active.
  private transient final Set<UUID> activePlayers = new HashSet<>();
  private transient final Enchantment enchantment = Enchantment.SHARPNESS; // Sharpness
  private static final int ENCHANTMENT_LEVEL = 1;

  private LowHealthSharpness() {}

  public static LowHealthSharpness getInstance() {
    return instance;
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    activePlayers.add(player.getUniqueId());
    // Initial check in case the player spawns with low health.
    checkAndUpdate(player);
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    activePlayers.remove(player.getUniqueId());
    updateSword(player, false);
  }

  @EventHandler
  public void onPlayerDamage(EntityDamageEvent event) {
    Entity entity = event.getEntity();

    // Check if the damaged entity is a player and has this passive.
    if (entity instanceof Player player) {
      if (activePlayers.contains(player.getUniqueId())) {
        // We run this on a 1-tick delay because the player's health
        // hasn't been updated yet when this event fires.
        player
            .getServer()
            .getScheduler()
            .runTaskLater(Main.getInstance(), () -> checkAndUpdate(player), 1L);
      }
    }
  }

  /**
   * Checks the player's health and applies or removes the enchantment.
   */
  private void checkAndUpdate(Player player) {
    double health = player.getHealth();
    double maxHealth = player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue();

    // Condition: at or below half health.
    boolean conditionMet = health <= (maxHealth / 2.0);
    updateSword(player, conditionMet);
  }

  /**
   * Applies or removes the sharpness enchantment from the player's held sword.
   */
  private void updateSword(Player player, boolean addEnchant) {
    ItemStack item = player.getInventory().getItemInMainHand();

    // Check if they are holding a sword.
    if (item.getType().name().endsWith("_SWORD")) {
      if (addEnchant) {
        // Add enchantment if it's not already there.
        if (item.getEnchantmentLevel(enchantment) < ENCHANTMENT_LEVEL) {
          item.addUnsafeEnchantment(enchantment, ENCHANTMENT_LEVEL);
        }
      } else {
        // Remove enchantment if it's there.
        if (item.getEnchantmentLevel(enchantment) == ENCHANTMENT_LEVEL) {
          item.removeEnchantment(enchantment);
        }
      }
    }
  }
}
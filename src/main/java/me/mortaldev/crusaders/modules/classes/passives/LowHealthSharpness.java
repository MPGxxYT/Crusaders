package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.Tag;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class LowHealthSharpness extends Passive implements Listen {

  private static final LowHealthSharpness instance = new LowHealthSharpness();

  // Store UUIDs of players who currently have the passive active.
  private final transient Set<UUID> activePlayers = new HashSet<>();
  private final transient Enchantment enchantment = Enchantment.SHARPNESS; // Sharpness
  private static final int ENCHANTMENT_LEVEL = 1;

  private LowHealthSharpness() {}

  public static LowHealthSharpness getInstance() {
    return instance;
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    activePlayers.add(player.getUniqueId());
    checkAndUpdate(player);
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    activePlayers.remove(player.getUniqueId());
    updateSword(player, false);
  }

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onPlayerDamage(EntityDamageEvent event) {
    Entity entity = event.getEntity();

    if (entity instanceof Player player && activePlayers.contains(player.getUniqueId())) {
      checkAndUpdate(player);
    }
  }

  /** Checks the player's health and applies or removes the enchantment. */
  private void checkAndUpdate(Player player) {
    double health = player.getHealth();
    double maxHealth =
        player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue();

    boolean conditionMet = health <= (maxHealth / 2.0);
    updateSword(player, conditionMet);
  }

  /** Applies or removes the sharpness enchantment from the player's held sword. */
  private void updateSword(Player player, boolean addEnchant) {
    ItemStack item = player.getInventory().getItemInMainHand();

    if (Tag.ITEMS_SWORDS.isTagged(item.getType())) {
      if (addEnchant) {
        if (item.getEnchantmentLevel(enchantment) < ENCHANTMENT_LEVEL) {
          item.addUnsafeEnchantment(enchantment, ENCHANTMENT_LEVEL);
        }
      } else {
        if (item.getEnchantmentLevel(enchantment) == ENCHANTMENT_LEVEL) {
          item.removeEnchantment(enchantment);
        }
      }
    }
  }
}

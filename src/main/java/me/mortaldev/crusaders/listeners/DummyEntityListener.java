package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.menus.dummy.DummyEntityMenu;
import me.mortaldev.crusaders.modules.dummy.DummyEntity;
import me.mortaldev.crusaders.modules.dummy.DummyEntityManager;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;

/**
 * Listener for handling dummy entity interactions and damage tracking.
 */
public class DummyEntityListener implements Listener {

  private final DummyEntityManager manager;

  public DummyEntityListener(DummyEntityManager dummyEntityManager) {
    this.manager = dummyEntityManager;
  }

  /**
   * Handles right-click interaction with dummy entities to open the edit menu.
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onPlayerInteractAtEntity(PlayerInteractAtEntityEvent event) {
    Entity entity = event.getRightClicked();

    if (!(entity instanceof ArmorStand)) {
      return;
    }

    manager.getByEntity(entity).ifPresent(dummy -> {
      event.setCancelled(true);
      Player player = event.getPlayer();
      GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
    });
  }

  /**
   * Handles damage dealt to dummy entities by players.
   * Calculates damage with armor reduction and records it.
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
    Entity entity = event.getEntity();

    if (!(entity instanceof ArmorStand)) {
      return;
    }

    manager.getByEntity(entity).ifPresent(dummy -> {
      // Get base damage from the event - this includes critical hits
      double baseDamage = event.getDamage();

      // Calculate damage reduction from dummy's equipped class
      double finalDamage = calculateDamageWithArmor(dummy, baseDamage);

      // Record the damage
      dummy.takeDamage(finalDamage);

      // Cancel the event so the armor stand doesn't get destroyed
      event.setCancelled(true);
    });
  }

  /**
   * Calculates damage after applying armor reduction from the dummy's attributes.
   */
  private double calculateDamageWithArmor(DummyEntity dummy, double damage) {
    // Get armor and toughness from dummy (uses custom or class values)
    double totalArmor = dummy.getArmor();
    double totalToughness = dummy.getArmorToughness();

    // Apply Minecraft's armor damage reduction formula
    // damage = damage * (1 - min(20, max(armor/5, armor - damage/(2 + toughness/4))) / 25)
    if (totalArmor > 0) {
      double reduction = Math.min(20, Math.max(totalArmor / 5, totalArmor - damage / (2 + totalToughness / 4)));
      damage = damage * (1 - reduction / 25);
    }

    return Math.max(0, damage);
  }
}

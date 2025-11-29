package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

public class AttributeListener implements Listener {

  private static final NamespacedKey ARROW_DAMAGE_KEY = new NamespacedKey(Main.getInstance(), "arrow_damage");
  private static final NamespacedKey ARROW_KNOCKBACK_KEY = new NamespacedKey(Main.getInstance(), "arrow_knockback");
  private static final NamespacedKey ARROW_CRIT_KEY = new NamespacedKey(Main.getInstance(), "arrow_crit");
  private static final NamespacedKey ARROW_LIFESTEAL_KEY = new NamespacedKey(Main.getInstance(), "arrow_lifesteal");

  @EventHandler(priority = EventPriority.NORMAL)
  public void onBowShoot(EntityShootBowEvent event) {
    if (!(event.getEntity() instanceof Player shooter)) {
      return;
    }

    if (!(event.getProjectile() instanceof AbstractArrow arrow)) {
      return;
    }

    ItemStack bow = event.getBow();
    if (bow == null || bow.isEmpty()) {
      return;
    }

    // Read bow attributes and store them on the arrow
    AttributeSet bowAttrs = AttributeSet.readFromPDC(bow);
    if (bowAttrs == null) {
      return;
    }

    PersistentDataContainer pdc = arrow.getPersistentDataContainer();

    // Store arrow damage
    if (bowAttrs.has(ItemAttribute.ARROW_DAMAGE)) {
      pdc.set(ARROW_DAMAGE_KEY, PersistentDataType.DOUBLE, bowAttrs.get(ItemAttribute.ARROW_DAMAGE));
    }

    // Store arrow knockback
    if (bowAttrs.has(ItemAttribute.ARROW_KNOCKBACK)) {
      pdc.set(ARROW_KNOCKBACK_KEY, PersistentDataType.DOUBLE, bowAttrs.get(ItemAttribute.ARROW_KNOCKBACK));
    }

    // Store crit multiplier for arrows
    if (bowAttrs.has(ItemAttribute.CRIT_MULTIPLIER)) {
      pdc.set(ARROW_CRIT_KEY, PersistentDataType.DOUBLE, bowAttrs.get(ItemAttribute.CRIT_MULTIPLIER));
    }

    // Store lifesteal for arrows
    if (bowAttrs.has(ItemAttribute.LIFESTEAL)) {
      pdc.set(ARROW_LIFESTEAL_KEY, PersistentDataType.DOUBLE, bowAttrs.get(ItemAttribute.LIFESTEAL));
    }
  }

  @EventHandler(priority = EventPriority.NORMAL)
  public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
    // Handle arrow damage
    if (event.getDamager() instanceof AbstractArrow arrow) {
      handleArrowDamage(event, arrow);
      return;
    }

    // Handle melee damage
    if (event.getDamager() instanceof Player attacker) {
      handleMeleeDamage(event, attacker);
    }
  }

  private void handleArrowDamage(EntityDamageByEntityEvent event, AbstractArrow arrow) {
    PersistentDataContainer pdc = arrow.getPersistentDataContainer();

    // Check if this arrow has custom attributes
    if (!pdc.has(ARROW_DAMAGE_KEY, PersistentDataType.DOUBLE)) {
      return;
    }

    double arrowDamage = pdc.getOrDefault(ARROW_DAMAGE_KEY, PersistentDataType.DOUBLE, 1.0);
    double arrowKnockback = pdc.getOrDefault(ARROW_KNOCKBACK_KEY, PersistentDataType.DOUBLE, 1.0);
    double critMultiplier = pdc.getOrDefault(ARROW_CRIT_KEY, PersistentDataType.DOUBLE, 1.5);
    double lifesteal = pdc.getOrDefault(ARROW_LIFESTEAL_KEY, PersistentDataType.DOUBLE, 0.0);

    // Calculate damage - use arrow damage as base
    double damage = arrowDamage;

    // Apply crit multiplier if critical (fully charged shot)
    if (arrow.isCritical()) {
      damage *= critMultiplier;
    }

    // Apply defender's armor damage reduction
    if (event.getEntity() instanceof Player defender) {
      double damageReduction = calculateArmorReduction(defender);
      damage *= (1 - damageReduction);
    }

    // Set the final damage
    event.setDamage(damage);

    // Apply custom knockback
    if (arrowKnockback != 1.0 && event.getEntity() != null) {
      // Schedule knockback modification for next tick (after vanilla knockback is applied)
      org.bukkit.Bukkit.getScheduler().runTask(Main.getInstance(), () -> {
        if (event.getEntity().isDead()) return;
        Vector velocity = event.getEntity().getVelocity();
        // Scale the knockback
        velocity.multiply(arrowKnockback);
        event.getEntity().setVelocity(velocity);
      });
    }

    // Handle lifesteal
    if (lifesteal > 0 && arrow.getShooter() instanceof Player shooter) {
      double healAmount = damage * lifesteal;
      double currentHealth = shooter.getHealth();
      double maxHealth = shooter.getAttribute(Attribute.MAX_HEALTH).getValue();
      shooter.setHealth(Math.min(maxHealth, currentHealth + healAmount));
    }
  }

  private void handleMeleeDamage(EntityDamageByEntityEvent event, Player attacker) {
    // Get the weapon in main hand
    ItemStack weapon = attacker.getInventory().getItemInMainHand();
    if (weapon.isEmpty()) {
      return;
    }

    // Read attributes from PDC
    AttributeSet attackerAttrs = AttributeSet.readFromPDC(weapon);
    if (attackerAttrs == null) {
      return; // Not a custom weapon
    }

    // Get the base damage (already calculated by Minecraft from native attributes)
    double damage = event.getDamage();

    // Apply crit multiplier if this is a critical hit
    if (event.isCritical()) {
      double critMultiplier = attackerAttrs.get(ItemAttribute.CRIT_MULTIPLIER);
      if (critMultiplier > 1.0) {
        // Minecraft already applies 1.5x for crits, so we adjust relative to that
        damage = damage / 1.5 * critMultiplier;
      }
    }

    // Apply defender's armor damage reduction
    if (event.getEntity() instanceof Player defender) {
      double damageReduction = calculateArmorReduction(defender);
      damage *= (1 - damageReduction);
    }

    // Set the final damage
    event.setDamage(damage);

    // Handle lifesteal
    double lifesteal = attackerAttrs.get(ItemAttribute.LIFESTEAL);
    if (lifesteal > 0) {
      double healAmount = damage * lifesteal;
      double currentHealth = attacker.getHealth();
      double maxHealth = attacker.getAttribute(Attribute.MAX_HEALTH).getValue();
      attacker.setHealth(Math.min(maxHealth, currentHealth + healAmount));
    }
  }

  private double calculateArmorReduction(Player player) {
    double totalReduction = 0.0;

    // Check each armor slot
    ItemStack[] armorContents = player.getInventory().getArmorContents();
    int totalArmors = 0;
    for (ItemStack armor : armorContents) {
      if (armor != null && !armor.isEmpty()) {
        AttributeSet armorAttrs = AttributeSet.readFromPDC(armor);
        totalArmors++;
        if (armorAttrs != null) {
          totalReduction += armorAttrs.get(ItemAttribute.DAMAGE_REDUCTION);
        }
      }
    }
    if (totalArmors > 0) {
      totalReduction /= totalArmors;
    }

    // Cap at 80% reduction to prevent invincibility
    return Math.min(0.8, totalReduction);
  }
}

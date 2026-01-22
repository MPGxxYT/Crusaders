package me.mortaldev.crusaders.modules.dummy;

import java.util.UUID;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import me.mortaldev.crusaders.modules.holos.HoloAPI;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.holos.HologramRow;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Represents a dummy entity for testing combat attributes.
 * Uses an ArmorStand entity that tracks virtual health and damage.
 * The dummy displays its health and damage taken via a hologram.
 */
public class DummyEntity {
  private final String id;
  private final UUID entityUUID;
  private final UUID ownerUUID;
  private String holoId;
  private Classes equippedClass;
  private double lastDamageTaken;
  private double totalDamageTaken;
  private double currentHealth;
  private double maxHealth;
  private final AttributeSet customAttributes;

  public DummyEntity(String id, UUID entityUUID, UUID ownerUUID) {
    this.id = id;
    this.entityUUID = entityUUID;
    this.ownerUUID = ownerUUID;
    this.lastDamageTaken = 0;
    this.totalDamageTaken = 0;
    this.currentHealth = 20.0;
    this.maxHealth = 20.0;
    this.customAttributes = new AttributeSet();
  }

  /**
   * Gets the custom attribute set for this dummy.
   * These override class attributes for testing.
   *
   * @return The custom attribute set
   */
  public AttributeSet getCustomAttributes() {
    return customAttributes;
  }

  /**
   * Gets the effective armor value (custom or from class).
   *
   * @return The armor value
   */
  public double getArmor() {
    if (customAttributes.has(ItemAttribute.ARMOR)) {
      return customAttributes.get(ItemAttribute.ARMOR);
    }
    return getClassArmor();
  }

  /**
   * Gets the effective armor toughness value (custom or from class).
   *
   * @return The armor toughness value
   */
  public double getArmorToughness() {
    if (customAttributes.has(ItemAttribute.ARMOR_TOUGHNESS)) {
      return customAttributes.get(ItemAttribute.ARMOR_TOUGHNESS);
    }
    return getClassArmorToughness();
  }

  /**
   * Gets armor value from the equipped class.
   */
  private double getClassArmor() {
    if (equippedClass == null) {
      return 0;
    }
    double total = 0;
    for (GearSlot gearSlot : equippedClass.getGear()) {
      AttributeSet attrs = gearSlot.getAttributes();
      if (attrs != null && attrs.has(ItemAttribute.ARMOR)) {
        total += attrs.get(ItemAttribute.ARMOR);
      }
    }
    return total;
  }

  /**
   * Gets armor toughness from the equipped class.
   */
  private double getClassArmorToughness() {
    if (equippedClass == null) {
      return 0;
    }
    double total = 0;
    for (GearSlot gearSlot : equippedClass.getGear()) {
      AttributeSet attrs = gearSlot.getAttributes();
      if (attrs != null && attrs.has(ItemAttribute.ARMOR_TOUGHNESS)) {
        total += attrs.get(ItemAttribute.ARMOR_TOUGHNESS);
      }
    }
    return total;
  }

  public String getId() {
    return id;
  }

  public UUID getEntityUUID() {
    return entityUUID;
  }

  public UUID getOwnerUUID() {
    return ownerUUID;
  }

  public String getHoloId() {
    return holoId;
  }

  public void setHoloId(String holoId) {
    this.holoId = holoId;
  }

  public Classes getEquippedClass() {
    return equippedClass;
  }

  public void setEquippedClass(Classes equippedClass) {
    this.equippedClass = equippedClass;
    applyClassEquipment();
  }

  public double getLastDamageTaken() {
    return lastDamageTaken;
  }

  /**
   * Records damage taken by this dummy.
   * This is virtual damage - the armor stand itself is invulnerable.
   *
   * @param damage The damage amount
   */
  public void takeDamage(double damage) {
    this.lastDamageTaken = damage;
    this.totalDamageTaken += damage;
    this.currentHealth = Math.max(0.1, this.currentHealth - damage);
    updateHologram();
  }

  public double getTotalDamageTaken() {
    return totalDamageTaken;
  }

  public void resetDamageStats() {
    this.lastDamageTaken = 0;
    this.totalDamageTaken = 0;
    this.currentHealth = this.maxHealth;
    updateHologram();
  }

  /**
   * Gets the ArmorStand entity associated with this dummy.
   *
   * @return The ArmorStand entity, or null if not found
   */
  public ArmorStand getEntity() {
    var entity = Bukkit.getEntity(entityUUID);
    if (entity instanceof ArmorStand armorStand) {
      return armorStand;
    }
    return null;
  }

  /**
   * Gets the current (virtual) health of the dummy.
   *
   * @return The current health
   */
  public double getHealth() {
    return currentHealth;
  }

  /**
   * Sets the current (virtual) health of the dummy.
   *
   * @param health The new health value
   */
  public void setHealth(double health) {
    this.currentHealth = Math.max(0.1, Math.min(health, maxHealth));
    updateHologram();
  }

  /**
   * Gets the maximum (virtual) health of the dummy.
   *
   * @return The max health
   */
  public double getMaxHealth() {
    return maxHealth;
  }

  /**
   * Sets the maximum (virtual) health of the dummy.
   *
   * @param maxHealth The new max health value
   */
  public void setMaxHealth(double maxHealth) {
    this.maxHealth = maxHealth;
    if (this.currentHealth > maxHealth) {
      this.currentHealth = maxHealth;
    }
    updateHologram();
  }

  /**
   * Heals the dummy to full health.
   */
  public void heal() {
    this.currentHealth = this.maxHealth;
    updateHologram();
  }

  /**
   * Sets the equipment in a specific slot.
   *
   * @param slot The equipment slot
   * @param item The item to equip
   */
  public void setEquipment(EquipmentSlot slot, ItemStack item) {
    ArmorStand entity = getEntity();
    if (entity != null) {
      entity.getEquipment().setItem(slot, item);
    }
  }

  /**
   * Gets the equipment in a specific slot.
   *
   * @param slot The equipment slot
   * @return The item in the slot, or null
   */
  public ItemStack getEquipment(EquipmentSlot slot) {
    ArmorStand entity = getEntity();
    if (entity != null) {
      return entity.getEquipment().getItem(slot);
    }
    return null;
  }

  /**
   * Applies the equipped class's loadout and gear to this dummy.
   */
  private void applyClassEquipment() {
    ArmorStand entity = getEntity();
    if (entity == null || equippedClass == null) {
      return;
    }

    // Clear current equipment
    for (EquipmentSlot slot : EquipmentSlot.values()) {
      entity.getEquipment().setItem(slot, null);
    }

    // Apply gear slots (new attribute-based system)
    for (GearSlot gearSlot : equippedClass.getGear()) {
      ItemStack itemStack = Main.getInstance().getServices().gearBuilder().build(gearSlot, null, equippedClass);

      if (gearSlot.getGearType().isArmor()) {
        // Armor goes in armor slots
        EquipmentSlot armorSlot = gearSlot.getGearType().getArmorSlot();
        if (armorSlot != null) {
          entity.getEquipment().setItem(armorSlot, itemStack);
        }
      } else {
        // Non-armor gear - determine slot from material
        EquipmentSlot slot = getSlotForItem(itemStack);
        if (slot != null) {
          entity.getEquipment().setItem(slot, itemStack);
        }
      }
    }

    // Apply legacy loadout items
    for (LoadoutItem loadoutItem : equippedClass.getLoadout()) {
      ItemStack item = loadoutItem.getAdjustedStack();
      if (item == null) continue;

      // Determine the appropriate slot based on material
      EquipmentSlot slot = getSlotForItem(item);
      if (slot != null) {
        // Don't overwrite if already equipped from gear slots
        ItemStack current = entity.getEquipment().getItem(slot);
        if (current == null || current.getType().isAir()) {
          entity.getEquipment().setItem(slot, item.clone());
        }
      }
    }

    // Apply global attributes (health bonus, etc.)
    applyAttributes();
    updateHologram();
  }

  /**
   * Determines the equipment slot for an item based on its material.
   */
  private EquipmentSlot getSlotForItem(ItemStack item) {
    String name = item.getType().name();
    if (name.endsWith("_HELMET") || name.equals("PLAYER_HEAD") || name.equals("CARVED_PUMPKIN")) {
      return EquipmentSlot.HEAD;
    } else if (name.endsWith("_CHESTPLATE") || name.equals("ELYTRA")) {
      return EquipmentSlot.CHEST;
    } else if (name.endsWith("_LEGGINGS")) {
      return EquipmentSlot.LEGS;
    } else if (name.endsWith("_BOOTS")) {
      return EquipmentSlot.FEET;
    } else if (name.equals("SHIELD")) {
      return EquipmentSlot.OFF_HAND;
    } else if (name.endsWith("_SWORD") || name.endsWith("_AXE") || name.endsWith("_BOW")
        || name.endsWith("_CROSSBOW") || name.endsWith("_TRIDENT")) {
      return EquipmentSlot.HAND;
    }
    return null;
  }

  /**
   * Applies attribute bonuses from the equipped class.
   */
  private void applyAttributes() {
    // Reset to default health
    double baseHealth = 20.0;

    // Apply health bonus from class if equipped
    if (equippedClass != null && equippedClass.getGlobalAttributes() != null) {
      double healthBonus = equippedClass.getGlobalAttributes()
          .get(ItemAttribute.HEALTH_BONUS);
      baseHealth += healthBonus;
    }

    this.maxHealth = baseHealth;
    this.currentHealth = baseHealth;
  }

  /**
   * Creates and spawns the hologram above this dummy.
   */
  public void spawnHologram() {
    ArmorStand entity = getEntity();
    if (entity == null) {
      return;
    }

    Location holoLoc = entity.getLocation().clone().add(0, 2.5, 0);
    holoId = "dummy_" + id;

    Hologram holo = HoloAPI.create(holoId)
        .at(holoLoc)
        .billboard(Display.Billboard.CENTER)
        .scale(1.0f)
        .persistent(false)
        .addText("&6&lDummy: &f" + id)
        .addText(getHealthDisplay())
        .addText(getDamageDisplay())
        .spawn();
  }

  /**
   * Updates the hologram with current stats.
   */
  public void updateHologram() {
    if (holoId == null) {
      return;
    }

    Hologram holo = HoloAPI.get(holoId);
    if (holo == null) {
      return;
    }

    holo.setRow(1, HologramRow.text(getHealthDisplay()));
    holo.setRow(2, HologramRow.text(getDamageDisplay()));
    Main.getInstance().getServices().require(HologramManager.class).refresh(holo);
  }

  /**
   * Gets the formatted health display string.
   */
  private String getHealthDisplay() {
    return String.format("&c❤ Health: &f%.1f&7/&f%.1f", currentHealth, maxHealth);
  }

  /**
   * Gets the formatted damage display string.
   */
  private String getDamageDisplay() {
    String className = equippedClass != null ? equippedClass.getName() : "None";
    return String.format("&e⚔ Last: &f%.1f &7| &e Total: &f%.1f &7| &bClass: &f%s",
        lastDamageTaken, totalDamageTaken, className);
  }

  /**
   * Despawns the hologram.
   */
  public void despawnHologram() {
    if (holoId != null) {
      HoloAPI.despawn(holoId);
      holoId = null;
    }
  }

  /**
   * Removes this dummy entity completely.
   */
  public void remove() {
    despawnHologram();
    ArmorStand entity = getEntity();
    if (entity != null) {
      entity.remove();
    }
  }

  /**
   * Spawns a new dummy entity at the specified location.
   *
   * @param id The unique identifier for this dummy
   * @param location The spawn location
   * @param ownerUUID The UUID of the player who spawned this dummy
   * @return The created DummyEntity
   */
  public static DummyEntity spawn(String id, Location location, UUID ownerUUID) {
    ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);

    // Configure the armor stand
    armorStand.setCustomName("§6Dummy: §f" + id);
    armorStand.setCustomNameVisible(true);
    armorStand.setGravity(false);
    armorStand.setArms(true);
    armorStand.setBasePlate(false);
    armorStand.setCanMove(false);
    armorStand.setCanTick(true);

    // Not invulnerable - we track damage in the listener and cancel the event
    armorStand.setInvulnerable(false);

    // Make it visible and interactable
    armorStand.setVisible(true);
    armorStand.setMarker(false);

    DummyEntity dummy = new DummyEntity(id, armorStand.getUniqueId(), ownerUUID);
    dummy.spawnHologram();

    return dummy;
  }
}

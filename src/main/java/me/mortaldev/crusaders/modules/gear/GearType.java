package me.mortaldev.crusaders.modules.gear;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;

public enum GearType implements MenuData.IDisplayName {
  // Weapons
  SWORD(Material.WOODEN_SWORD, null, "Sword"),
  BOW(Material.BOW, null, "Bow"),
  SHIELD(Material.SHIELD, null, "Shield"),
  TRIDENT(Material.TRIDENT, null, "Trident"),
  CROSSBOW(Material.CROSSBOW, null, "Crossbow"),

  // Tools
  PICKAXE(Material.WOODEN_PICKAXE, null, "Pickaxe"),
  AXE(Material.WOODEN_AXE, null, "Axe"),
  SHOVEL(Material.WOODEN_SHOVEL, null, "Shovel"),

  // Armor
  HELMET(Material.LEATHER_HELMET, EquipmentSlot.HEAD, "Helmet"),
  CHESTPLATE(Material.LEATHER_CHESTPLATE, EquipmentSlot.CHEST, "Chestplate"),
  LEGGINGS(Material.LEATHER_LEGGINGS, EquipmentSlot.LEGS, "Leggings"),
  BOOTS(Material.LEATHER_BOOTS, EquipmentSlot.FEET, "Boots");

  private final Material baseMaterial;
  private final EquipmentSlot armorSlot;
  private final String displayName;

  GearType(Material baseMaterial, EquipmentSlot armorSlot, String displayName) {
    this.baseMaterial = baseMaterial;
    this.armorSlot = armorSlot;
    this.displayName = displayName;
  }

  public Material getBaseMaterial() {
    return baseMaterial;
  }

  public EquipmentSlot getArmorSlot() {
    return armorSlot;
  }

  public String getDisplayName() {
    return displayName;
  }

  public boolean isArmor() {
    return armorSlot != null;
  }

  public boolean isWeapon() {
    return switch (this) {
      case SWORD, BOW, AXE, SHIELD, TRIDENT, CROSSBOW -> true;
      default -> false;
    };
  }

  public boolean isTool() {
    return switch (this) {
      case PICKAXE, AXE, SHOVEL -> true;
      default -> false;
    };
  }
}

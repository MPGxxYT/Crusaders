package me.mortaldev.crusaders.utils;

import org.bukkit.Material;
import org.bukkit.Tag;

/**
 * Categorizes items into functional groups for inventory organization.
 * Used to determine hotbar placement priority.
 */
public enum ItemCategory {
  WEAPON(1),
  TOOL(2),
  BLOCK(3),
  AMMO(4),
  OTHER(5);

  private final int priority;

  ItemCategory(int priority) {
    this.priority = priority;
  }

  public int getPriority() {
    return priority;
  }

  /**
   * Determines the category of a material based on its type.
   *
   * @param material The material to categorize
   * @return The appropriate ItemCategory
   */
  public static ItemCategory categorize(Material material) {
    // Weapons (priority 1)
    if (isWeapon(material)) {
      return WEAPON;
    }

    // Tools (priority 2)
    if (isTool(material)) {
      return TOOL;
    }

    // Blocks (priority 3)
    if (material.isBlock() && material.isSolid()) {
      return BLOCK;
    }

    // Ammo (priority 4)
    if (isAmmo(material)) {
      return AMMO;
    }

    // Everything else (priority 5)
    return OTHER;
  }

  /**
   * Checks if a material is a weapon.
   * Includes swords, axes, bows, crossbows, tridents, and maces.
   */
  private static boolean isWeapon(Material material) {
    // Swords
    if (Tag.ITEMS_SWORDS.isTagged(material)) {
      return true;
    }

    // Axes
    if (Tag.ITEMS_AXES.isTagged(material)) {
      return true;
    }

    // Ranged weapons
    return material == Material.BOW
        || material == Material.CROSSBOW
        || material == Material.TRIDENT
        || material == Material.MACE;
  }

  /**
   * Checks if a material is a tool.
   * Includes pickaxes and shovels.
   */
  private static boolean isTool(Material material) {
    // Pickaxes
    if (Tag.ITEMS_PICKAXES.isTagged(material)) {
      return true;
    }

    // Shovels
    return Tag.ITEMS_SHOVELS.isTagged(material);
  }

  /**
   * Checks if a material is ammunition.
   * Includes arrows and custom ammo types.
   */
  private static boolean isAmmo(Material material) {
    return material == Material.ARROW
        || material == Material.SPECTRAL_ARROW
        || material == Material.TIPPED_ARROW
        || material.name().contains("ARROW"); // Catch any custom arrow types
  }

  /**
   * Gets the sub-priority within weapons category.
   * Lower numbers = higher priority (earlier in hotbar).
   */
  public static int getWeaponSubPriority(Material material) {
    if (Tag.ITEMS_SWORDS.isTagged(material)) {
      return 1; // Sword first
    }
    if (Tag.ITEMS_AXES.isTagged(material)) {
      return 2; // Axe second
    }
    if (material == Material.BOW) {
      return 3; // Bow third
    }
    return 4; // Any other weapon
  }

  /**
   * Gets the sub-priority within tools category.
   * Lower numbers = higher priority (earlier in hotbar).
   */
  public static int getToolSubPriority(Material material) {
    if (Tag.ITEMS_PICKAXES.isTagged(material)) {
      return 1; // Pickaxe first
    }
    if (Tag.ITEMS_SHOVELS.isTagged(material)) {
      return 2; // Shovel second
    }
    return 3; // Any other tool
  }

  /**
   * Gets the sub-priority within blocks category.
   * Lower numbers = higher priority (earlier in hotbar).
   */
  public static int getBlockSubPriority(Material material) {
    // Concrete blocks first
    if (material.name().contains("CONCRETE") && !material.name().contains("POWDER")) {
      return 1;
    }
    return 2; // Everything else
  }
}
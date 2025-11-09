package me.mortaldev.crusaders.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Utility class for organizing player inventory based on item categories.
 * Handles hotbar placement with predetermined ordering:
 * - Slots 0-8: weapons, tools, blocks (left to right)
 * - Slots 9-35: ammo (starting from slot 35, working backwards)
 * - Overflow items go into main inventory
 */
public class InventoryOrganizer {

  /**
   * Represents an item with its category and sub-priority for sorting.
   */
  private static class CategorizedItem {
    final ItemStack itemStack;
    final ItemCategory category;
    final int subPriority;

    CategorizedItem(ItemStack itemStack) {
      this.itemStack = itemStack;
      this.category = ItemCategory.categorize(itemStack.getType());
      this.subPriority = calculateSubPriority(itemStack.getType(), category);
    }

    private static int calculateSubPriority(Material material, ItemCategory category) {
      return switch (category) {
        case WEAPON -> ItemCategory.getWeaponSubPriority(material);
        case TOOL -> ItemCategory.getToolSubPriority(material);
        case BLOCK -> ItemCategory.getBlockSubPriority(material);
        default -> 0;
      };
    }
  }

  /**
   * Organizes items in a player's inventory according to the default hotbar layout.
   *
   * @param player The player whose inventory to organize
   * @param items List of items to place in inventory (does not include armor)
   */
  public static void organizeInventory(Player player, List<ItemStack> items) {
    PlayerInventory inventory = player.getInventory();

    // Categorize and sort all items
    List<CategorizedItem> categorizedItems = new ArrayList<>();
    for (ItemStack item : items) {
      if (item != null && item.getType() != Material.AIR) {
        categorizedItems.add(new CategorizedItem(item));
      }
    }

    // Sort by category priority, then sub-priority
    categorizedItems.sort(
        Comparator.comparingInt((CategorizedItem ci) -> ci.category.getPriority())
            .thenComparingInt(ci -> ci.subPriority));

    // Separate items by category
    List<ItemStack> hotbarItems = new ArrayList<>(); // weapons, tools, blocks
    List<ItemStack> ammoItems = new ArrayList<>(); // arrows and ammo

    for (CategorizedItem ci : categorizedItems) {
      if (ci.category == ItemCategory.AMMO) {
        ammoItems.add(ci.itemStack);
      } else {
        hotbarItems.add(ci.itemStack);
      }
    }

    // Place hotbar items (slots 0-8)
    int hotbarSlot = 0;
    for (ItemStack item : hotbarItems) {
      if (hotbarSlot < 9) {
        inventory.setItem(hotbarSlot, item);
        hotbarSlot++;
      } else {
        // Overflow to main inventory
        inventory.addItem(item);
      }
    }

    // Place ammo items starting from slot 35 (last inventory slot) working backwards
    int ammoSlot = 35;
    for (ItemStack ammo : ammoItems) {
      if (ammoSlot >= 9) {
        inventory.setItem(ammoSlot, ammo);
        ammoSlot--;
      } else {
        // If we've filled all the way to slot 9, add to any available slot
        inventory.addItem(ammo);
      }
    }
  }

  /**
   * Organizes items with a specific item forced into a slot.
   * Useful for forcing team blocks into a specific position during build phase.
   *
   * @param player The player whose inventory to organize
   * @param items List of items to place in inventory
   * @param forcedItem Item to force into a specific slot
   * @param forcedSlot The slot to place the forced item
   */
  public static void organizeInventoryWithForcedSlot(
      Player player, List<ItemStack> items, ItemStack forcedItem, int forcedSlot) {

    // First organize normally
    organizeInventory(player, items);

    // Then place the forced item
    if (forcedItem != null && forcedItem.getType() != Material.AIR) {
      player.getInventory().setItem(forcedSlot, forcedItem);
    }
  }

  /**
   * Gets the next available slot after organizing hotbar items.
   * Useful for legacy code that needs to know where to place additional items.
   *
   * @param items List of items (excluding ammo)
   * @return The next available hotbar slot, or 9 if hotbar is full
   */
  public static int getNextAvailableHotbarSlot(List<ItemStack> items) {
    int count = 0;
    for (ItemStack item : items) {
      if (item != null && item.getType() != Material.AIR) {
        ItemCategory category = ItemCategory.categorize(item.getType());
        if (category != ItemCategory.AMMO) {
          count++;
        }
      }
    }
    return Math.min(count, 9);
  }
}
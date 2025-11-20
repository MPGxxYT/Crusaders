package me.mortaldev.crusaders.modules.itemsadder;

import dev.lone.itemsadder.api.CustomStack;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class ItemsAdderAPI {
  public static final String NAMESPACE = "crusaders";

  public static ItemStack getCustomStack(String id, ItemStack ifNull) {
    String namespacedId = NAMESPACE + ":" + id;
    if (!CustomStack.isInRegistry(namespacedId)) {
      return ifNull.clone();
    }
    return CustomStack.getInstance(namespacedId).getItemStack().clone();
  }

  public static ItemStack getCustomStack(String id, Material ifNull) {
    String namespacedId = NAMESPACE + ":" + id;
    if (!CustomStack.isInRegistry(namespacedId)) {
      return ItemStack.of(ifNull);
    }
    return CustomStack.getInstance(namespacedId).getItemStack().clone();
  }

  public static ItemStack getEmpty() {
    String namespacedId = NAMESPACE + ":" + "empty";
    if (!CustomStack.isInRegistry(namespacedId)) {
      return ItemStack.of(Material.AIR);
    }
    return CustomStack.getInstance(namespacedId).getItemStack().clone();
  }

  public static String getNamespace() {
    return NAMESPACE;
  }
}

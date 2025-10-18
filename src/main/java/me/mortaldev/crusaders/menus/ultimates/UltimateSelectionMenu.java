package me.mortaldev.crusaders.menus.ultimates;

import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class UltimateSelectionMenu extends InventoryGUI {

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Ultimates"));
  }

  @Override
  public void decorate(Player player) {

    super.decorate(player);
  }
}

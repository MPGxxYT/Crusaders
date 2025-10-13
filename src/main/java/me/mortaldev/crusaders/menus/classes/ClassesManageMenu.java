package me.mortaldev.crusaders.menus.classes;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class ClassesManageMenu extends InventoryGUI {
  private final Classes classes;
  private final MenuData menuData;

  public ClassesManageMenu(Classes classes, MenuData menuData) {
    this.classes = classes;
    this.menuData = menuData;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 3 * 9, TextUtil.format("Editing class: " + classes.getId()));
  }

  @Override
  public void decorate(Player player) {
    addButton(0, BackButton());
    super.decorate(player);
  }

  private InventoryButton BackButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Click to return to previous page.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new ClassesMenu(menuData), player);
            });
  }
}

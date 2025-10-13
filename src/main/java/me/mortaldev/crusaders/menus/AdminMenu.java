package me.mortaldev.crusaders.menus;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.classes.ClassesMenu;
import me.mortaldev.crusaders.menus.lobbies.LobbiesMenu;
import me.mortaldev.crusaders.menus.maps.MapsMenu;
import me.mortaldev.crusaders.menus.template.TemplatesMenu;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class AdminMenu extends InventoryGUI {
  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Crusader Admin"));
  }

  @Override
  public void decorate(Player player) {
    addButton(10, MapsButton());
    addButton(12, LobbiesButton());
    addButton(14, TemplatesButton());
    addButton(16, ClassesButton());
    super.decorate(player);
  }

  private InventoryButton ClassesButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.NETHER_STAR)
                    .name("&3&lClasses")
                    .addLore("&7Edit and manage classes.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new ClassesMenu(new MenuData()), player);
            });
  }

  private InventoryButton MapsButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.MAP)
                    .name("&3&lMaps")
                    .addLore("&7Click to edit and setup maps.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new MapsMenu(new MenuData()), player);
            });
  }

  private InventoryButton LobbiesButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.SHULKER_BOX)
                    .name("&3&lLobbies")
                    .addLore("&7Click to manage lobbies.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new LobbiesMenu(new MenuData()), player);
            });
  }

  private InventoryButton TemplatesButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.OAK_SIGN)
                    .name("&3&lTemplates")
                    .addLore("&7Click to edit and create templates.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new TemplatesMenu(new MenuData()), player);
            });
  }
}

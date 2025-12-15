package me.mortaldev.crusaders.menus.skins;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class SkinsAdminMenu extends InventoryGUI {

  private final MenuData menuData;

  public SkinsAdminMenu(MenuData menuData) {
    this.menuData = menuData;
  }

  @Override
  public void decorate(Player player) {
    // Skins management
    addButton(11, skinsButton());

    // Skin sets management
    addButton(13, skinSetsButton());

    // Reload button
    addButton(15, reloadButton());

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 9 * 3, TextUtil.format("&3&lSkins Admin"));
  }

  private InventoryButton skinsButton() {
    return new InventoryButton()
        .creator(
            player -> {
              int count = SkinRegistry.getInstance().getSet().size();
              return ItemStackHelper.builder(Material.LEATHER_CHESTPLATE)
                  .name("&3&lManage Skins")
                  .addLore("&7Create, edit, and delete individual skins.")
                  .addLore()
                  .addLore("&3Total Skins: &f" + count)
                  .addLore()
                  .addLore("&7( click to manage )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new SkinsListMenu(menuData), player);
            });
  }

  private InventoryButton skinSetsButton() {
    return new InventoryButton()
        .creator(
            player -> {
              int count = SkinSetRegistry.getInstance().getSet().size();
              return ItemStackHelper.builder(Material.ARMOR_STAND)
                  .name("&3&lManage Skin Sets")
                  .addLore("&7Create, edit, and delete skin sets.")
                  .addLore("&7Skin sets are collections of 4 armor pieces")
                  .addLore("&7for a specific class.")
                  .addLore()
                  .addLore("&3Total Sets: &f" + count)
                  .addLore()
                  .addLore("&7( click to manage )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new SkinSetsListMenu(menuData), player);
            });
  }

  private InventoryButton reloadButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.HOPPER)
                    .name("&e&lReload")
                    .addLore("&7Reload skins and skin sets from disk.")
                    .addLore()
                    .addLore("&7( click to reload )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              SkinRegistry.getInstance().load();
              SkinSetRegistry.getInstance().load();
              player.sendMessage(TextUtil.format("&aReloaded skins and skin sets!"));
              // Refresh the menu
              GUIManager.getInstance().openGUI(new SkinsAdminMenu(menuData), player);
            });
  }
}

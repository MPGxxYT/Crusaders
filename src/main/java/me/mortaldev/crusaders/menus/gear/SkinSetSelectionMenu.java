package me.mortaldev.crusaders.menus.gear;

import java.util.List;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.classes.ClassesManageMenu;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.skins.SkinSet;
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

public class SkinSetSelectionMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final ClassesManager classesManager = Main.getInstance().getServices().classesManager();

  public SkinSetSelectionMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Clear button (set to none)
    addButton(4, clearButton());

    // Get all skin sets for this class
    List<SkinSet> classSets = Main.getInstance().getServices().require(SkinSetRegistry.class).getByClass(classes.getId());

    int slot = 9;
    for (SkinSet skinSet : classSets) {
      if (slot >= 54) break; // Don't overflow the inventory
      addButton(slot, skinSetButton(skinSet));
      slot++;
    }

    // If no sets available, show message
    if (classSets.isEmpty()) {
      addButton(22, noSetsButton());
    }

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 9 * 6, TextUtil.format("Select Default Skin Set"));
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to class menu")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new ClassesManageMenu(menuData, classes), player);
            });
  }

  private InventoryButton clearButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BARRIER)
                    .name("&c&lClear Default Set")
                    .addLore("&7Remove the default skin set.")
                    .addLore("&7Players will use individual skins.")
                    .addLore()
                    .addLore("&7( click to clear )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              classes.setDefaultSkinSetId(null);
              classesManager.update(classes);
              player.sendMessage(TextUtil.format("&aCleared default skin set."));
              player.closeInventory();
            });
  }

  private InventoryButton skinSetButton(SkinSet skinSet) {
    return new InventoryButton()
        .creator(
            player -> {
              boolean isSelected = skinSet.getId().equals(classes.getDefaultSkinSetId());

              Material displayMaterial =
                  isSelected ? Material.LEATHER_CHESTPLATE : Material.IRON_CHESTPLATE;

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(displayMaterial)
                      .name("&3&l" + skinSet.getDisplayName())
                      .addLore("&7" + skinSet.getDescription())
                      .addLore()
                      .addLore("&eRarity: &f" + skinSet.getRarity().name())
                      .addLore("&ePieces: &f" + skinSet.getPieceCount() + "/4");

              if (isSelected) {
                builder.addLore().addLore("&a&l✓ Currently Selected");
              } else {
                builder.addLore().addLore("&7( click to select )");
              }

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              classes.setDefaultSkinSetId(skinSet.getId());
              classesManager.update(classes);
              player.sendMessage(
                  TextUtil.format("&aSet default skin set to: &f" + skinSet.getDisplayName()));

              // Refresh the menu to show updated selection
              GUIManager.getInstance().openGUI(new SkinSetSelectionMenu(menuData, classes), player);
            });
  }

  private InventoryButton noSetsButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BARRIER)
                    .name("&c&lNo Skin Sets Available")
                    .addLore("&7There are no skin sets configured")
                    .addLore("&7for this class yet.")
                    .addLore()
                    .addLore("&7Create skin sets in /skinsets/")
                    .build())
        .consumer(
            event -> {
              // No action
            });
  }
}

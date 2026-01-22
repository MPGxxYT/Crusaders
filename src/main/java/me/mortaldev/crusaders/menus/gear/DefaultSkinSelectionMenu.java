package me.mortaldev.crusaders.menus.gear;

import java.util.List;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class DefaultSkinSelectionMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final GearSlot gearSlot;

  public DefaultSkinSelectionMenu(MenuData menuData, Classes classes, GearSlot gearSlot) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Clear button (set to none)
    addButton(4, clearButton());

    // Get all skins for this gear type
    List<Skin> compatibleSkins =
        Main.getInstance().getServices().require(SkinRegistry.class).getSet().stream()
            .filter(skin -> skin.getGearType() == gearSlot.getGearType())
            .filter(skin -> skin.isUniversal() || skin.getClassId().equals(classes.getId()))
            .toList();

    int slot = 9;
    for (Skin skin : compatibleSkins) {
      if (slot >= 54) break; // Don't overflow the inventory
      addButton(slot, skinButton(skin));
      slot++;
    }

    // If no skins available, show message
    if (compatibleSkins.isEmpty()) {
      addButton(22, noSkinsButton());
    }

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 9 * 6, TextUtil.format("Select Default Skin: " + gearSlot.getDisplayName()));
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to gear slot menu")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton clearButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.BARRIER)
                      .name("&c&lClear Default Skin")
                      .addLore("&7Remove the default skin.")
                      .addLore("&7Item will use vanilla appearance.");

              if (gearSlot.isLockedSkin()) {
                builder
                    .addLore()
                    .addLore("&c&l⚠ WARNING:")
                    .addLore("&7This will also unlock the skin!");
              }

              return builder.addLore().addLore("&7( click to clear )").build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              gearSlot.setDefaultSkinId(null);
              if (gearSlot.isLockedSkin()) {
                gearSlot.setLockedSkin(false);
              }
              Main.getInstance().getServices().classesManager().update(classes);
              player.sendMessage(TextUtil.format("&aCleared default skin."));
              GUIManager.getInstance()
                  .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton skinButton(Skin skin) {
    return new InventoryButton()
        .creator(
            player -> {
              boolean isSelected = skin.getId().equals(gearSlot.getDefaultSkinId());

              ItemStack customStack =
                  ItemsAdderAPI.getCustomStack(
                      skin.getCustomStackId(), gearSlot.getGearType().getBaseMaterial());

              String classInfo =
                  skin.isUniversal()
                      ? "&7Universal (any class)"
                      : "&7Class: &f" + skin.getClassId();

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(customStack)
                      .name("&3&l" + skin.getDisplayName())
                      .addLore("&7ID: &f" + skin.getId())
                      .addLore("&7Rarity: &f" + skin.getRarity().name())
                      .addLore(classInfo);

              if (isSelected) {
                builder.addLore().addLore("&a&l✓ Currently Selected");
                if (gearSlot.isLockedSkin()) {
                  builder.addLore("&c&l🔒 LOCKED - Players cannot change");
                }
              } else {
                builder.addLore().addLore("&7( click to select )");
              }

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              gearSlot.setDefaultSkinId(skin.getId());
              Main.getInstance().getServices().classesManager().update(classes);
              player.sendMessage(
                  TextUtil.format("&aSet default skin to: &f" + skin.getDisplayName()));

              // Refresh the menu to show updated selection
              GUIManager.getInstance()
                  .openGUI(new DefaultSkinSelectionMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton noSkinsButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BARRIER)
                    .name("&c&lNo Skins Available")
                    .addLore("&7There are no skins configured")
                    .addLore("&7for " + gearSlot.getGearType().getDisplayName() + " yet.")
                    .addLore()
                    .addLore("&7Create skins with /crusader skins")
                    .build())
        .consumer(
            event -> {
              // No action
            });
  }
}

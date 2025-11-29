package me.mortaldev.crusaders.menus.gear;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class GearTypeSelectMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;

  public GearTypeSelectMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(
        0,
        new InventoryButton()
            .creator(
                p ->
                    ItemStackHelper.builder(org.bukkit.Material.ARROW)
                        .name("&c&lBack")
                        .addLore("&7Return to gear list")
                        .build())
            .consumer(
                event -> {
                  Player whoClicked = (Player) event.getWhoClicked();
                  GUIManager.getInstance().openGUI(new GearListMenu(menuData, classes), player);
                }));

    // Create buttons for each gear type in a centered layout
    // Row 2: 9 slots for 9 gear types
    int[] slots = {9, 10, 11, 12, 13, 14, 15, 16, 17};
    GearType[] types = GearType.values();
    for (int i = 0; i < types.length && i < slots.length; i++) {
      addButton(slots[i], createTypeButton(types[i]));
    }
    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 9 * 3, TextUtil.format("Select Gear Type"));
  }

  private InventoryButton createTypeButton(GearType type) {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(type.getBaseMaterial())
                    .name("&3&l" + type.getDisplayName())
                    .addLore("&7Click to create a " + type.getDisplayName().toLowerCase() + " slot")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              // Generate unique ID and create the new gear slot
              String id = GearBuilder.generateUniqueId(type, classes);
              GearSlot newSlot = GearSlot.create(id, type);
              classes.addGearSlot(newSlot);
              ClassesManager.getInstance().update(classes);

              // Open the edit menu for the new slot
              GUIManager.getInstance()
                  .openGUI(new GearSlotManageMenu(menuData, classes, newSlot), player);
            });
  }
}

package me.mortaldev.crusaders.menus.classes;

import java.util.ArrayList;
import java.util.List;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class PowersEditMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;

  public PowersEditMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  @Override
  protected Inventory createInventory() {
    int totalTraits = classes.getConfiguredAbilities().size() + classes.getConfiguredPassives().size();
    int rows = Math.max(3, (int) Math.ceil((totalTraits + 1) / 9.0) + 1);
    rows = Math.min(rows, 6);
    return Bukkit.createInventory(null, rows * 9, TextUtil.format("Powers: " + classes.getName()));
  }

  @Override
  public void decorate(Player player) {
    addButton(0, backButton());

    List<ConfiguredTrait> abilities = classes.getConfiguredAbilities();
    List<ConfiguredTrait> passives = classes.getConfiguredPassives();

    int slot = 9;

    for (ConfiguredTrait ability : abilities) {
      if (slot >= getInventory().getSize()) break;
      addButton(slot, traitButton(ability, true));
      slot++;
    }

    for (ConfiguredTrait passive : passives) {
      if (slot >= getInventory().getSize()) break;
      addButton(slot, traitButton(passive, false));
      slot++;
    }

    super.decorate(player);
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to class editor")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new ClassesManageMenu(menuData, classes), player);
            });
  }

  private InventoryButton traitButton(ConfiguredTrait trait, boolean isAbility) {
    return new InventoryButton()
        .creator(
            player -> {
              Material icon = isAbility ? Material.BLAZE_POWDER : Material.HEART_OF_THE_SEA;
              String typeLabel = isAbility ? "&6Ability" : "&9Passive";

              ItemStackHelper.Builder builder = ItemStackHelper.builder(icon)
                  .name("&3&l" + trait.getName())
                  .addLore("&7Type: " + typeLabel)
                  .addLore("&7ID: &8" + trait.getType())
                  .addLore()
                  .addLore("&3Description:")
                  .addLore(" &f" + (trait.getDescription().isEmpty() ? "<none>" : trait.getDescription()))
                  .addLore()
                  .addLore("&7( left-click to edit name )")
                  .addLore("&7( right-click to edit description )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              ClassesManager classesManager = Main.getInstance().getServices().require(ClassesManager.class);
              if (event.isLeftClick()) {
                player.closeInventory();
                Component message =
                    TextUtil.format(
                        "&7(Lasts 30s) &3Enter the new name for this " + (isAbility ? "ability" : "passive") + ": ##&7[Original]##sgt:"
                            + trait.getName()
                            + "##ttp:&7Click for original.");
                player.sendMessage(message);
                ChatPromptListener.makeRequest(
                    player,
                    30 * 20L,
                    string -> {
                      trait.setName(string);
                      classesManager.update(classes);
                      GUIManager.getInstance().openGUI(new PowersEditMenu(menuData, classes), player);
                    });
              } else if (event.isRightClick()) {
                player.closeInventory();
                Component message =
                    TextUtil.format(
                        "&7(Lasts 30s) &3Enter the new description for this " + (isAbility ? "ability" : "passive") + ": ##&7[Original]##sgt:"
                            + trait.getDescription()
                            + "##ttp:&7Click for original.");
                player.sendMessage(message);
                ChatPromptListener.makeRequest(
                    player,
                    30 * 20L,
                    string -> {
                      trait.setDescription(string);
                      classesManager.update(classes);
                      GUIManager.getInstance().openGUI(new PowersEditMenu(menuData, classes), player);
                    });
              }
            });
  }
}

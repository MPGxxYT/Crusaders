package me.mortaldev.crusaders.menus.gear;

import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.kyori.adventure.text.Component;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class GearSlotManageMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final GearSlot gearSlot;

  public GearSlotManageMenu(MenuData menuData, Classes classes, GearSlot gearSlot) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Display name button
    addButton(10, displayNameButton());

    // Description button
    addButton(11, descriptionButton());

    // Attributes button
    addButton(13, attributesButton());

    // Inventory slot button (only for non-armor)
    if (!gearSlot.getGearType().isArmor()) {
      addButton(14, inventorySlotButton());
    }

    // Default skin button
    addButton(16, defaultSkinButton());

    // Preview item
    addButton(31, previewButton());
    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 9 * 4, TextUtil.format("Edit: " + gearSlot.getDisplayName()));
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to gear list")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new GearListMenu(menuData, classes), player);
            });
  }

  private InventoryButton displayNameButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.NAME_TAG)
                    .name("&3&lDisplay Name")
                    .addLore("&7The name shown on the item.")
                    .addLore()
                    .addLore("&3Current: &f" + gearSlot.getDisplayName())
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              player.closeInventory();
              Component message =
                  TextUtil.format(
                      "&7(Lasts 30s) &3Enter the new display name: ##&7[Original]##sgt:"
                          + gearSlot.getDisplayName()
                          + "##ttp:&7Click for original.");
              player.sendMessage(message);
              ChatPromptListener.makeRequest(
                  player,
                  30 * 20L,
                  (string) -> {
                    gearSlot.setDisplayName(string);
                    ClassesManager.getInstance().update(classes);
                    GUIManager.getInstance()
                        .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
                  });
            });
  }

  private InventoryButton descriptionButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.PAPER)
                    .name("&3&lDescription")
                    .addLore("&7The lore description of the item.")
                    .addLore()
                    .addLore(
                        "&3Current: &f"
                            + (gearSlot.getDescription().isEmpty()
                                ? "<none>"
                                : gearSlot.getDescription()))
                    .addLore()
                    .addLore("&7Use ';;' for line breaks")
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              player.closeInventory();
              Component message =
                  TextUtil.format(
                      "&7(Lasts 30s) &3Enter the new description (use ;; for line breaks): ##&7[Original]##sgt:"
                          + gearSlot.getDescription()
                          + "##ttp:&7Click for original.");
              player.sendMessage(message);
              ChatPromptListener.makeRequest(
                  player,
                  30 * 20L,
                  (string) -> {
                    gearSlot.setDescription(string);
                    ClassesManager.getInstance().update(classes);
                    GUIManager.getInstance()
                        .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
                  });
            });
  }

  private InventoryButton attributesButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.DIAMOND)
                      .name("&3&lAttributes")
                      .addLore("&7Configure the item's stats.")
                      .addLore();

              if (gearSlot.getAttributes().isEmpty()) {
                builder.addLore("&7No attributes set.");
              } else {
                builder.addLore(gearSlot.getAttributes().toLoreDev());
              }

              return builder.addLore().addLore("&7( click to edit )").build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new AttributeEditMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton inventorySlotButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.CHEST)
                    .name("&3&lInventory Slot")
                    .addLore("&7The hotbar slot (0-8) for this item.")
                    .addLore()
                    .addLore("&3Current: &f" + gearSlot.getInventorySlot())
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Inventory Slot (0-8)")
                  .itemLeft(
                      ItemStackHelper.builder(Material.CHEST)
                          .name(String.valueOf(gearSlot.getInventorySlot()))
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText().trim();
                          Pattern pattern = Pattern.compile("^[0-8]$");
                          Matcher matcher = pattern.matcher(textEntry);
                          if (!matcher.matches()) {
                            player.sendMessage(TextUtil.format("&cPlease enter a number 0-8."));
                            player.playSound(
                                player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                          } else {
                            gearSlot.setInventorySlot(Integer.parseInt(textEntry));
                            ClassesManager.getInstance().update(classes);
                          }
                          GUIManager.getInstance()
                              .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton defaultSkinButton() {
    return new InventoryButton()
        .creator(
            player -> {
              String skinName = "None";
              if (gearSlot.getDefaultSkinId() != null) {
                Skin skin = SkinRegistry.getInstance().get(gearSlot.getDefaultSkinId());
                skinName = skin != null ? skin.getDisplayName() : gearSlot.getDefaultSkinId();
              }

              return ItemStackHelper.builder(Material.LEATHER_CHESTPLATE)
                  .name("&3&lDefault Skin")
                  .addLore("&7The fallback skin when player has none.")
                  .addLore()
                  .addLore("&3Current: &f" + skinName)
                  .addLore()
                  .addLore("&7( click to change )")
                  .addLore("&7( type 'none' to clear )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Default Skin ID")
                  .itemLeft(
                      ItemStackHelper.builder(Material.LEATHER_CHESTPLATE)
                          .name(gearSlot.getDefaultSkinId() != null ? gearSlot.getDefaultSkinId() : "none")
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText().trim();
                          if (textEntry.equalsIgnoreCase("none") || textEntry.isEmpty()) {
                            gearSlot.setDefaultSkinId(null);
                          } else {
                            gearSlot.setDefaultSkinId(textEntry);
                          }
                          ClassesManager.getInstance().update(classes);
                          GUIManager.getInstance()
                              .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton previewButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(gearSlot.getGearType().getBaseMaterial())
                      .name("&e&lPreview")
                      .addLore("&7This is how the item will look.")
                      .addLore();

              // Add description
              if (gearSlot.getDescription() != null && !gearSlot.getDescription().isEmpty()) {
                for (String line : gearSlot.getDescription().split(";;")) {
                  builder.addLore("&7" + line);
                }
                builder.addLore();
              }

              // Add attributes
              if (!gearSlot.getAttributes().isEmpty()) {
                builder.addLore(gearSlot.getAttributes().toLore());
              }

              return builder.build();
            })
        .consumer(
            event -> {
              // No action, just preview
            });
  }
}

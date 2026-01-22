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
  private final ClassesManager classesManager;

  public GearSlotManageMenu(MenuData menuData, Classes classes, GearSlot gearSlot) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
    this.classesManager = Main.getInstance().getServices().classesManager();
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Display name button
    addButton(10, displayNameButton());

    // Description button
    addButton(11, descriptionButton());

    // Enchantments button
    addButton(12, enchantmentsButton());

    // Attributes button
    addButton(13, attributesButton());

    // Inventory slot button (only for non-armor)
    if (!gearSlot.getGearType().isArmor()) {
      addButton(14, inventorySlotButton());
    }

    // Default skin button
    addButton(15, defaultSkinButton());

    // Lock skin button (only show if default skin is set)
    if (gearSlot.getDefaultSkinId() != null) {
      addButton(16, lockSkinButton());
    }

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
                    classesManager.update(classes);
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
                    classesManager.update(classes);
                    GUIManager.getInstance()
                        .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
                  });
            });
  }

  private InventoryButton enchantmentsButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.ENCHANTED_BOOK)
                      .name("&5&lEnchantments")
                      .addLore("&7Add enchantments to this item.")
                      .addLore();

              if (gearSlot.getEnchantments().isEmpty()) {
                builder.addLore("&7No enchantments set.");
              } else {
                builder.addLore("&7Current enchantments:");
                gearSlot.getEnchantments().getEnchantmentsMap().forEach((enchant, level) -> {
                  String name = enchant.getKey().getKey().replace("_", " ");
                  String[] words = name.split(" ");
                  StringBuilder formatted = new StringBuilder();
                  for (String word : words) {
                    if (formatted.length() > 0) formatted.append(" ");
                    formatted.append(word.substring(0, 1).toUpperCase());
                    formatted.append(word.substring(1).toLowerCase());
                  }
                  builder.addLore("&5  " + formatted + " " + level);
                });
              }

              return builder.addLore().addLore("&7( click to edit )").build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new EnchantmentEditMenu(menuData, classes, gearSlot), player);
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
                            classesManager.update(classes);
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
              String skinName = "None (Vanilla)";
              if (gearSlot.getDefaultSkinId() != null) {
                Skin skin = Main.getInstance().getServices().require(SkinRegistry.class).get(gearSlot.getDefaultSkinId());
                skinName = skin != null ? skin.getDisplayName() : gearSlot.getDefaultSkinId();
              }

              return ItemStackHelper.builder(Material.PAINTING)
                  .name("&3&lDefault Skin")
                  .addLore("&7The default cosmetic appearance.")
                  .addLore()
                  .addLore("&3Current: &f" + skinName)
                  .addLore()
                  .addLore("&7( click to change )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new DefaultSkinSelectionMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton lockSkinButton() {
    return new InventoryButton()
        .creator(
            player -> {
              boolean isLocked = gearSlot.isLockedSkin();
              Material material = isLocked ? Material.IRON_BARS : Material.TRIPWIRE_HOOK;

              ItemStackHelper.Builder builder = ItemStackHelper.builder(material)
                  .name(isLocked ? "&c&lSkin Locked" : "&a&lSkin Unlocked")
                  .addLore("&7Prevents players from changing")
                  .addLore("&7this gear's cosmetic skin.")
                  .addLore();

              if (isLocked) {
                builder.addLore("&c&l✖ Players CANNOT customize")
                    .addLore("&7Skin is forced to default")
                    .addLore()
                    .addLore("&7( click to unlock )");
              } else {
                builder.addLore("&a&l✔ Players CAN customize")
                    .addLore("&7Players can choose their skin")
                    .addLore()
                    .addLore("&7( click to lock )");
              }

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              gearSlot.setLockedSkin(!gearSlot.isLockedSkin());
              classesManager.update(classes);

              String message = gearSlot.isLockedSkin()
                  ? "&cSkin locked! Players cannot change this skin."
                  : "&aSkin unlocked! Players can now customize this skin.";
              player.sendMessage(TextUtil.format(message));

              // Refresh menu
              GUIManager.getInstance().openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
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

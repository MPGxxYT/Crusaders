package me.mortaldev.crusaders.menus.classes;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.gear.GearListMenu;
import me.mortaldev.crusaders.menus.gear.SkinSetSelectionMenu;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import me.mortaldev.crusaders.modules.skins.SkinSet;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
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

public class ClassesManageMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final ClassesManager classesManager;
  private final SkinSetRegistry skinSetRegistry;


  public ClassesManageMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
    this.classesManager = Main.getInstance().getServices().require(ClassesManager.class);
    this.skinSetRegistry = Main.getInstance().getServices().require(SkinSetRegistry.class);
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 5 * 9, TextUtil.format("Editing: " + classes.getName()));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Row 1: Basic info
    addButton(10, iconButton());
    addButton(12, nameAndDescriptionButton());
    addButton(14, costButton());
    addButton(16, powersButton());

    // Row 2: Content
    addButton(28, skinSetButton());
    addButton(30, loadoutButton());
    addButton(32, gearButton());
    addButton(34, globalAttributesButton());

    super.decorate(player);
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to classes list")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new ClassesMenu(menuData), player);
            });
  }

  private InventoryButton iconButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(classes.getIcon())
                    .name("&3&lIcon")
                    .addLore("&7The display material for this class.")
                    .addLore()
                    .addLore("&3Current: &f" + classes.getIcon().name())
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Change Icon")
                  .itemLeft(
                      ItemStackHelper.builder(Material.ITEM_FRAME)
                          .name(classes.getIcon().name())
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText().trim();
                          if (!textEntry.isEmpty()) {
                            try {
                              Material material = Material.valueOf(textEntry.toUpperCase());
                              classes.setIcon(material);
                              classesManager.update(classes);
                            } catch (IllegalArgumentException e) {
                              player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                            }
                          }
                          GUIManager.getInstance()
                              .openGUI(new ClassesManageMenu(menuData, classes), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton nameAndDescriptionButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.NAME_TAG)
                    .name("&3&lName & Description")
                    .addLore("&7Edit the class name and description.")
                    .addLore()
                    .addLore("&3Name: &f" + classes.getName())
                    .addLore("&3Description:")
                    .addLore(" &f" + (classes.getDescription().isEmpty() ? "<none>" : classes.getDescription()))
                    .addLore()
                    .addLore("&7( left-click to edit name )")
                    .addLore("&7( right-click to edit description )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (event.isLeftClick()) {
                player.closeInventory();
                Component message =
                    TextUtil.format(
                        "&7(Lasts 30s) &3Enter the new name for the class: ##&7[Original]##sgt:"
                            + classes.getName()
                            + "##ttp:&7Click for original.");
                player.sendMessage(message);
                ChatPromptListener.makeRequest(
                    player,
                    30 * 20L,
                    string -> {
                      classes.setName(string);
                      classesManager.update(classes);
                      GUIManager.getInstance()
                          .openGUI(new ClassesManageMenu(menuData, classes), player);
                    });
              } else if (event.isRightClick()) {
                new AnvilGUI.Builder()
                    .plugin(Main.getInstance())
                    .title("Edit Description")
                    .itemLeft(
                        ItemStackHelper.builder(Material.PAPER)
                            .name(classes.getDescription().isEmpty() ? " " : classes.getDescription())
                            .build())
                    .onClick(
                        (slot, stateSnapshot) -> {
                          if (slot == 2) {
                            String textEntry = stateSnapshot.getText().trim();
                            if (!textEntry.isEmpty()) {
                              classes.setDescription(textEntry);
                              classesManager.update(classes);
                            }
                            GUIManager.getInstance()
                                .openGUI(new ClassesManageMenu(menuData, classes), player);
                          }
                          return Collections.emptyList();
                        })
                    .open(player);
              }
            });
  }

  private InventoryButton costButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.SUNFLOWER)
                    .name("&3&lCost")
                    .addLore("&7The cost to purchase this class.")
                    .addLore()
                    .addLore("&3Current: &f" + classes.getCost() + " Coins")
                    .addLore()
                    .addLore("&7( click to change )")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              new AnvilGUI.Builder()
                  .plugin(Main.getInstance())
                  .title("Cost")
                  .itemLeft(
                      ItemStackHelper.builder(Material.SUNFLOWER)
                          .name(String.valueOf(classes.getCost()))
                          .build())
                  .onClick(
                      (slot, stateSnapshot) -> {
                        if (slot == 2) {
                          String textEntry = stateSnapshot.getText().trim();
                          String pattern = "^[0-9]\\d*$";
                          Pattern regex = Pattern.compile(pattern);
                          Matcher matcher = regex.matcher(textEntry);
                          if (matcher.matches() && !textEntry.isBlank()) {
                            classes.setCost(Integer.parseInt(textEntry));
                            classesManager.update(classes);
                          } else {
                            player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                          }
                          GUIManager.getInstance()
                              .openGUI(new ClassesManageMenu(menuData, classes), player);
                        }
                        return Collections.emptyList();
                      })
                  .open(player);
            });
  }

  private InventoryButton loadoutButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder = ItemStackHelper.builder(Material.CHEST)
                  .name("&3&lLoadout")
                  .addLore("&7Items given to the player.")
                  .addLore()
                  .addLore("&3Items: &f" + classes.getLoadout().size());

              return builder
                  .addLore()
                  .addLore("&7( click to manage )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new LoadoutItemsMenu(menuData, classes), player);
            });
  }

  private InventoryButton gearButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder = ItemStackHelper.builder(Material.IRON_SWORD)
                  .name("&3&lGear")
                  .addLore("&7Equipment with custom attributes.")
                  .addLore()
                  .addLore("&3Slots: &f" + classes.getGear().size());

              if (!classes.getGear().isEmpty()) {
                builder.addLore();
                for (GearSlot slot : classes.getGear()) {
                  builder.addLore("&7- &f" + slot.getDisplayName() + " &7(" + slot.getGearType().getDisplayName() + ")");
                }
              }

              return builder
                  .addLore()
                  .addLore("&7( click to manage )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new GearListMenu(menuData, classes), player);
            });
  }

  private InventoryButton globalAttributesButton() {
    return new InventoryButton()
        .creator(
            player -> {
              AttributeSet globalAttrs = classes.getGlobalAttributes();
              ItemStackHelper.Builder builder = ItemStackHelper.builder(Material.NETHER_STAR)
                  .name("&3&lGlobal Attributes")
                  .addLore("&7Class-wide bonuses applied to player.")
                  .addLore();

              if (globalAttrs != null && !globalAttrs.isEmpty()) {
                for (ItemAttribute attr : ItemAttribute.values()) {
                  if (globalAttrs.has(attr)) {
                    double value = globalAttrs.get(attr);
                    builder.addLore(
                        "<" + toHex(attr.getColor()) + ">" + attr.getIcon() + " &f"
                            + attr.getDisplayName() + ": " + attr.formatValue(value));
                  }
                }
              } else {
                builder.addLore("&7No attributes set.");
              }

              return builder
                  .addLore()
                  .addLore("&7( click to manage )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new GlobalAttributeEditMenu(menuData, classes), player);
            });
  }

  private InventoryButton powersButton() {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(Material.BLAZE_POWDER)
                      .name("&3&lPowers")
                      .addLore("&7Abilities & passives of this class.")
                      .addLore();

              int abilityCount = classes.getConfiguredAbilities().size();
              int passiveCount = classes.getConfiguredPassives().size();

              builder.addLore("&3Abilities: &f" + abilityCount);
              builder.addLore("&3Passives: &f" + passiveCount);

              if (abilityCount > 0 || passiveCount > 0) {
                builder.addLore();
                for (ConfiguredTrait ability : classes.getConfiguredAbilities()) {
                  builder.addLore("&7- &f" + ability.getName());
                }
                for (ConfiguredTrait passive : classes.getConfiguredPassives()) {
                  builder.addLore("&7- &f" + passive.getName());
                }
              }

              return builder
                  .addLore()
                  .addLore("&7( click to edit )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new PowersEditMenu(menuData, classes), player);
            });
  }

  private InventoryButton skinSetButton() {
    return new InventoryButton()
        .creator(
            player -> {
              String setName = "None";
              if (classes.getDefaultSkinSetId() != null) {
                SkinSet skinSet = skinSetRegistry.get(classes.getDefaultSkinSetId());
                setName = skinSet != null ? skinSet.getDisplayName() : classes.getDefaultSkinSetId();
              }

              return ItemStackHelper.builder(Material.LEATHER_CHESTPLATE)
                  .name("&3&lDefault Skin Set")
                  .addLore("&7The visual appearance of this class.")
                  .addLore()
                  .addLore("&3Current: &f" + setName)
                  .addLore()
                  .addLore("&7( click to change )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new SkinSetSelectionMenu(menuData, classes), player);
            });
  }

  private String toHex(net.kyori.adventure.text.format.TextColor color) {
    return String.format("#%06X", color.value());
  }
}

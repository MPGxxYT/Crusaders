package me.mortaldev.crusaders.menus.gear;

import java.util.Collections;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.kyori.adventure.text.format.TextColor;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class AttributeEditMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final GearSlot gearSlot;

  public AttributeEditMenu(MenuData menuData, Classes classes, GearSlot gearSlot) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 5 * 9, TextUtil.format("Attributes: " + gearSlot.getDisplayName()));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Match vanilla item button
    addButton(8, matchVanillaItemButton());

    // Create buttons for each attribute type
    int slot = 10;
    for (ItemAttribute attr : ItemAttribute.values()) {
      // Filter attributes based on gear type
      if (!isAttributeValidForGear(attr, gearSlot)) {
        continue;
      }

      addButton(slot, createAttributeButton(attr));
      slot++;

      // Skip to next row after 7 items
      if (slot == 17) slot = 19;
      if (slot == 26) slot = 28;
    }
    super.decorate(player);
  }

  private boolean isAttributeValidForGear(ItemAttribute attr, GearSlot slot) {
    ItemAttribute.AttributeCategory category = attr.getCategory();
    GearType gearType = slot.getGearType();

    // Special case: BOW has specific attribute requirements
    if (gearType == GearType.BOW) {
      // Bows can have DAMAGE (physical hit), ARROW_DAMAGE, and other offensive attributes
      // but exclude SWEEPING_DAMAGE which doesn't make sense for bows
      return category == ItemAttribute.AttributeCategory.OFFENSIVE
          && attr != ItemAttribute.SWEEPING_DAMAGE;
    }

    // For items that can be multiple types (like AXE which is both weapon and tool),
    // check ALL applicable categories and return true if ANY match
    boolean isValid = false;

    if (gearType.isWeapon()) {
      // Weapons can have offensive attributes except ARROW_DAMAGE (unless it's a bow)
      if (category == ItemAttribute.AttributeCategory.OFFENSIVE
          && attr != ItemAttribute.ARROW_DAMAGE) {
        isValid = true;
      }
    }

    if (gearType.isArmor()) {
      // Armor can have defensive and mobility attributes
      if (category == ItemAttribute.AttributeCategory.DEFENSIVE
          || category == ItemAttribute.AttributeCategory.MOBILITY) {
        isValid = true;
      }
    }

    if (gearType.isTool()) {
      // Tools can have tool attributes and some offensive (damage, attack speed)
      if (category == ItemAttribute.AttributeCategory.TOOL
          || attr == ItemAttribute.DAMAGE
          || attr == ItemAttribute.ATTACK_SPEED) {
        isValid = true;
      }
    }

    // Fallback: if not a weapon, tool, or armor, allow all attributes
    if (!gearType.isWeapon() && !gearType.isTool() && !gearType.isArmor()) {
      isValid = true;
    }

    return isValid;
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to gear slot editor")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new GearSlotManageMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton matchVanillaItemButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.COMPARATOR)
                    .name("&6&lMatch Vanilla Item")
                    .addLore("&7Copy attributes from a vanilla")
                    .addLore("&7item type with enchantments.")
                    .addLore()
                    .addLore("&eExample: Stone Sword with Sharpness 2")
                    .addLore("&eExample: Golden Chestplate with Protection 3")
                    .addLore()
                    .addLore("&aClick to select item type")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new VanillaItemMatchMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton createAttributeButton(ItemAttribute attr) {
    return new InventoryButton()
        .creator(
            player -> {
              AttributeSet attrs = gearSlot.getAttributes();
              boolean hasValue = attrs.has(attr);
              double currentValue = attrs.get(attr);
              boolean isHidden = attrs.isHidden(attr);

              Material material = hasValue ? Material.LIME_DYE : Material.GRAY_DYE;
              material = isHidden ? Material.PURPLE_DYE : material;

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(material)
                      .name(
                          "<"
                              + toHex(attr.getColor())
                              + ">"
                              + attr.getIcon()
                              + " &l"
                              + attr.getDisplayName())
                      .addLore("&7" + getAttributeDescription(attr))
                      .addLore();

              if (hasValue) {
                builder.addLore("&3Current: &f" + attr.formatValue(currentValue));
                builder.addLore("&3Visible: " + (isHidden ? "&cNo" : "&aYes"));
              } else {
                builder.addLore("&7Default: &f" + attr.formatValue(attr.getDefaultValue()));
              }

              builder
                  .addLore()
                  .addLore("&7( left-click to set value )")
                  .addLore("&7( right-click to remove )");

              if (hasValue) {
                builder.addLore("&7( shift-click to toggle visibility )");
              }

              return builder.build();
            })
        .consumer(
            event -> {
              ClassesManager classesManager = Main.getInstance().getServices().classesManager();
              Player player = (Player) event.getWhoClicked();
              if (event.getClick().isShiftClick()) {
                if (gearSlot.getAttributes().has(attr)) {
                  gearSlot.getAttributes().toggleVisibility(attr);
                  classesManager.update(classes);
                  GUIManager.getInstance()
                      .openGUI(new AttributeEditMenu(menuData, classes, gearSlot), player);
                }
              } else if (event.isRightClick()) {
                // Remove attribute
                gearSlot.getAttributes().remove(attr);
                classesManager.update(classes);
                GUIManager.getInstance()
                    .openGUI(new AttributeEditMenu(menuData, classes, gearSlot), player);

              } else if (event.isLeftClick()) {
                // Set value with anvil
                double currentValue = gearSlot.getAttributes().get(attr);

                new AnvilGUI.Builder()
                    .plugin(Main.getInstance())
                    .title(attr.getDisplayName())
                    .itemLeft(
                        ItemStackHelper.builder(Material.PAPER)
                            .name(String.valueOf(currentValue))
                            .build())
                    .onClick(
                        (slot, stateSnapshot) -> {
                          if (slot == 2) {
                            String textEntry = stateSnapshot.getText().trim();
                            try {
                              double value = Double.parseDouble(textEntry);

                              // Validate ranges
                              if (attr.isPercentage() && (value < 0 || value > 1)) {
                                player.sendMessage(
                                    TextUtil.format(
                                        "&cPercentage must be between 0 and 1 (e.g., 0.25 for 25%)."));
                                player.playSound(
                                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                              } else if (value < 0) {
                                player.sendMessage(TextUtil.format("&cValue cannot be negative."));
                                player.playSound(
                                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                              } else {
                                gearSlot.getAttributes().set(attr, value);
                                classesManager.update(classes);
                              }
                            } catch (NumberFormatException e) {
                              player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                              player.playSound(
                                  player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                            }
                            GUIManager.getInstance()
                                .openGUI(
                                    new AttributeEditMenu(menuData, classes, gearSlot), player);
                          }
                          return Collections.emptyList();
                        })
                    .open(player);
              }
            });
  }

  private String toHex(TextColor color) {
    return String.format("#%06X", color.value());
  }

  private String getAttributeDescription(ItemAttribute attr) {
    return attr.getDescription();
  }
}

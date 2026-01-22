package me.mortaldev.crusaders.menus.classes;

import java.util.Collections;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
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

public class GlobalAttributeEditMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;

  public GlobalAttributeEditMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 4 * 9, TextUtil.format("Global Attributes: " + classes.getName()));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Create buttons for global-applicable attributes
    int slot = 10;
    for (ItemAttribute attr : ItemAttribute.values()) {
      // Only show attributes that make sense as global modifiers
      if (!isGlobalAttribute(attr)) {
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

  private boolean isGlobalAttribute(ItemAttribute attr) {
    // Global attributes are ones that can be applied directly to the player
    return attr == ItemAttribute.MOVEMENT_SPEED
        || attr == ItemAttribute.JUMP_STRENGTH
        || attr == ItemAttribute.HEALTH_BONUS
        || attr == ItemAttribute.KNOCKBACK_RESISTANCE
        || attr == ItemAttribute.ATTACK_SPEED
        || attr == ItemAttribute.BLOCK_REACH
        || attr == ItemAttribute.ENTITY_REACH
        || attr == ItemAttribute.GRAVITY;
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
              GUIManager.getInstance()
                  .openGUI(new ClassesManageMenu(menuData, classes), player);
            });
  }

  private InventoryButton createAttributeButton(ItemAttribute attr) {
    return new InventoryButton()
        .creator(
            player -> {
              AttributeSet attrs = classes.getGlobalAttributes();
              boolean hasValue = attrs.has(attr);
              double currentValue = attrs.get(attr);

              Material material = hasValue ? Material.LIME_DYE : Material.GRAY_DYE;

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
              } else {
                builder.addLore("&7Default: &f" + attr.formatValue(attr.getDefaultValue()));
              }

              builder
                  .addLore()
                  .addLore("&7( left-click to set value )")
                  .addLore("&7( right-click to remove )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              ClassesManager classesManager = Main.getInstance().getServices().require(ClassesManager.class);

              if (event.isRightClick()) {
                // Remove attribute
                classes.getGlobalAttributes().remove(attr);
                classesManager.update(classes);
                GUIManager.getInstance()
                    .openGUI(new GlobalAttributeEditMenu(menuData, classes), player);
              } else if (event.isLeftClick()) {
                // Set value with anvil
                double currentValue = classes.getGlobalAttributes().get(attr);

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
                                classes.getGlobalAttributes().set(attr, value);
                                classesManager.update(classes);
                              }
                            } catch (NumberFormatException e) {
                              player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                              player.playSound(
                                  player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                            }
                            GUIManager.getInstance()
                                .openGUI(
                                    new GlobalAttributeEditMenu(menuData, classes), player);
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

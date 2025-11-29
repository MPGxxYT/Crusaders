package me.mortaldev.crusaders.menus.dummy;

import java.util.Collections;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.dummy.DummyEntity;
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

/**
 * Menu for editing a dummy entity's defensive attributes for testing.
 */
public class DummyAttributeMenu extends InventoryGUI {

  private final DummyEntity dummy;
  private final AttributeSet attributes;

  public DummyAttributeMenu(DummyEntity dummy) {
    this.dummy = dummy;
    // Use the dummy's custom attribute set
    this.attributes = dummy.getCustomAttributes();
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 4 * 9, TextUtil.format("&8Dummy Attributes: &6" + dummy.getId()));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Info
    addButton(4, infoButton());

    // Defensive attributes
    addButton(10, createAttributeButton(ItemAttribute.ARMOR));
    addButton(11, createAttributeButton(ItemAttribute.ARMOR_TOUGHNESS));
    addButton(12, createAttributeButton(ItemAttribute.DAMAGE_REDUCTION));
    addButton(13, createAttributeButton(ItemAttribute.HEALTH_BONUS));
    addButton(14, createAttributeButton(ItemAttribute.KNOCKBACK_RESISTANCE));

    // Quick presets
    addButton(19, presetButton("Naked", Material.LEATHER_CHESTPLATE, 0, 0, 0));
    addButton(20, presetButton("Light Armor", Material.CHAINMAIL_CHESTPLATE, 5, 0, 0));
    addButton(21, presetButton("Medium Armor", Material.IRON_CHESTPLATE, 10, 5, 0.1));
    addButton(22, presetButton("Heavy Armor", Material.DIAMOND_CHESTPLATE, 15, 8, 0.2));
    addButton(23, presetButton("Tank", Material.NETHERITE_CHESTPLATE, 20, 12, 0.3));

    // Apply button
    addButton(31, applyButton());

    super.decorate(player);
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(player -> ItemStackHelper.builder(Material.ARROW)
            .name("&c&lBack")
            .addLore("&7Return to dummy menu")
            .build())
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();
          GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
        });
  }

  private InventoryButton infoButton() {
    return new InventoryButton()
        .creator(player -> {
          double health = dummy.getHealth();
          double maxHealth = dummy.getMaxHealth();

          return ItemStackHelper.builder(Material.BOOK)
              .name("&6&lAttribute Editor")
              .addLore("&7Edit the dummy's defensive")
              .addLore("&7attributes for testing.")
              .addLore("")
              .addLore("&c❤ Health: &f" + String.format("%.1f", health) + "&7/&f" + String.format("%.1f", maxHealth))
              .addLore("")
              .addLore("&7Note: These attributes are")
              .addLore("&7separate from equipped class.")
              .build();
        });
  }

  private InventoryButton createAttributeButton(ItemAttribute attr) {
    return new InventoryButton()
        .creator(player -> {
          boolean hasValue = attributes.has(attr);
          double currentValue = hasValue ? attributes.get(attr) : 0;

          Material material = hasValue ? Material.LIME_DYE : Material.GRAY_DYE;

          ItemStackHelper.Builder builder = ItemStackHelper.builder(material)
              .name("<" + toHex(attr.getColor()) + ">" + attr.getIcon() + " &l" + attr.getDisplayName())
              .addLore("&7" + attr.getDescription())
              .addLore();

          if (hasValue) {
            builder.addLore("&3Current: &f" + attr.formatValue(currentValue));
          } else {
            builder.addLore("&7Not set");
          }

          builder.addLore()
              .addLore("&7( left-click to set value )")
              .addLore("&7( right-click to remove )");

          return builder.build();
        })
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          if (event.isRightClick()) {
            // Remove attribute
            attributes.remove(attr);
            GUIManager.getInstance().openGUI(new DummyAttributeMenu(dummy), player);
          } else if (event.isLeftClick()) {
            // Set value with anvil
            double currentValue = attributes.has(attr) ? attributes.get(attr) : attr.getDefaultValue();

            new AnvilGUI.Builder()
                .plugin(Main.getInstance())
                .title(attr.getDisplayName())
                .itemLeft(ItemStackHelper.builder(Material.PAPER)
                    .name(String.valueOf(currentValue))
                    .build())
                .onClick((slot, stateSnapshot) -> {
                  if (slot == 2) {
                    String textEntry = stateSnapshot.getText().trim();
                    try {
                      double value = Double.parseDouble(textEntry);

                      // Validate ranges
                      if (attr.isPercentage() && (value < 0 || value > 1)) {
                        player.sendMessage(TextUtil.format("&cPercentage must be between 0 and 1 (e.g., 0.25 for 25%)."));
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                      } else if (value < 0) {
                        player.sendMessage(TextUtil.format("&cValue cannot be negative."));
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                      } else {
                        attributes.set(attr, value);
                        applyAttributesToDummy();
                      }
                    } catch (NumberFormatException e) {
                      player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                      player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                    }
                    GUIManager.getInstance().openGUI(new DummyAttributeMenu(dummy), player);
                  }
                  return Collections.emptyList();
                })
                .open(player);
          }
        });
  }

  private InventoryButton presetButton(String name, Material icon, double armor, double toughness, double damageReduction) {
    return new InventoryButton()
        .creator(player -> ItemStackHelper.builder(icon)
            .name("&e&l" + name)
            .addLore("&7Quick preset for testing")
            .addLore("")
            .addLore("&b🛡 Armor: &f" + armor)
            .addLore("&b🛡 Toughness: &f" + toughness)
            .addLore("&b🛡 Reduction: &f" + (damageReduction * 100) + "%")
            .addLore("")
            .addLore("&7Click to apply")
            .build())
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          attributes.set(ItemAttribute.ARMOR, armor);
          attributes.set(ItemAttribute.ARMOR_TOUGHNESS, toughness);
          attributes.set(ItemAttribute.DAMAGE_REDUCTION, damageReduction);
          applyAttributesToDummy();

          Main.playAcceptSound(player);
          GUIManager.getInstance().openGUI(new DummyAttributeMenu(dummy), player);
        });
  }

  private InventoryButton applyButton() {
    return new InventoryButton()
        .creator(player -> ItemStackHelper.builder(Material.EMERALD)
            .name("&a&lApply Attributes")
            .addLore("&7Click to apply current")
            .addLore("&7attributes to the dummy.")
            .build())
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();
          applyAttributesToDummy();
          player.sendMessage(TextUtil.format("&aAttributes applied to dummy."));
          Main.playAcceptSound(player);
        });
  }

  /**
   * Applies the current attribute set to the dummy entity.
   */
  private void applyAttributesToDummy() {
    // Apply health bonus to virtual health
    double healthBonus = attributes.has(ItemAttribute.HEALTH_BONUS)
        ? attributes.get(ItemAttribute.HEALTH_BONUS) : 0;
    dummy.setMaxHealth(20.0 + healthBonus);
    dummy.heal();

    // Armor and toughness are already in the attributes set
    // and will be read by the damage calculation

    dummy.updateHologram();
  }

  private String toHex(TextColor color) {
    return String.format("#%06X", color.value());
  }
}

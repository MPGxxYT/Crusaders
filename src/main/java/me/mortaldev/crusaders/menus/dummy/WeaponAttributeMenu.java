package me.mortaldev.crusaders.menus.dummy;

import java.util.Collections;

import io.papermc.paper.datacomponent.DataComponentTypes;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.dummy.DummyEntity;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.gear.ItemAttribute;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Menu for quickly editing weapon/tool attributes for testing damage.
 */
public class WeaponAttributeMenu extends InventoryGUI {

  private final DummyEntity dummy;

  public WeaponAttributeMenu(DummyEntity dummy) {
    this.dummy = dummy;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 4 * 9, TextUtil.format("&8Weapon Attribute Editor"));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Current weapon info
    addButton(4, weaponInfoButton());

    // Weapon attribute buttons
    addButton(10, attributeButton(Attribute.ATTACK_DAMAGE, "Attack Damage", Material.IRON_SWORD, 1.0));
    addButton(11, attributeButton(Attribute.ATTACK_SPEED, "Attack Speed", Material.CLOCK, 4.0));
    addButton(12, attributeButton(Attribute.ATTACK_KNOCKBACK, "Knockback", Material.PISTON, 0.0));

    // Quick presets for weapons
    addButton(19, presetButton("Wooden Sword", Material.WOODEN_SWORD, 4, 1.6));
    addButton(20, presetButton("Stone Sword", Material.STONE_SWORD, 5, 1.6));
    addButton(21, presetButton("Iron Sword", Material.IRON_SWORD, 6, 1.6));
    addButton(22, presetButton("Diamond Sword", Material.DIAMOND_SWORD, 7, 1.6));
    addButton(23, presetButton("Netherite Sword", Material.NETHERITE_SWORD, 8, 1.6));

    // Axes
    addButton(28, presetButton("Wooden Axe", Material.WOODEN_AXE, 7, 0.8));
    addButton(29, presetButton("Stone Axe", Material.STONE_AXE, 9, 0.8));
    addButton(30, presetButton("Iron Axe", Material.IRON_AXE, 9, 0.9));
    addButton(31, presetButton("Diamond Axe", Material.DIAMOND_AXE, 9, 1.0));
    addButton(32, presetButton("Netherite Axe", Material.NETHERITE_AXE, 10, 1.0));

    // Give test weapon button
    addButton(35, giveTestWeaponButton());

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

  private InventoryButton weaponInfoButton() {
    return new InventoryButton()
        .creator(player -> {
          ItemStack held = player.getInventory().getItemInMainHand();
          if (held == null || held.getType().isAir()) {
            return ItemStackHelper.builder(Material.BARRIER)
                .name("&c&lNo Weapon Held")
                .addLore("&7Hold a weapon in your main hand")
                .addLore("&7to edit its attributes.")
                .build();
          }

          double damage = getAttributeValue(held, Attribute.ATTACK_DAMAGE);
          double speed = getAttributeValue(held, Attribute.ATTACK_SPEED);
          double knockback = getAttributeValue(held, Attribute.ATTACK_KNOCKBACK);

          return ItemStackHelper.builder(held.getType())
              .name("&6&lCurrent Weapon")
              .addLore("&7" + formatMaterial(held.getType().name()))
              .addLore("")
              .addLore("&c⚔ Damage: &f" + String.format("%.1f", damage))
              .addLore("&e⚡ Speed: &f" + String.format("%.1f", speed))
              .addLore("&b💨 Knockback: &f" + String.format("%.1f", knockback))
              .addLore("")
              .addLore("&7Click attributes below to modify")
              .build();
        });
  }

  private InventoryButton attributeButton(Attribute attribute, String name, Material icon, double defaultValue) {
    return new InventoryButton()
        .creator(player -> {
          ItemStack held = player.getInventory().getItemInMainHand();
          double currentValue = defaultValue;
          if (held != null && !held.getType().isAir()) {
            currentValue = getAttributeValue(held, attribute);
          }

          return ItemStackHelper.builder(icon)
              .name("&e&l" + name)
              .addLore("&7Current: &f" + String.format("%.2f", currentValue))
              .addLore("")
              .addLore("&7Click to set a new value")
              .build();
        })
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();
          ItemStack held = player.getInventory().getItemInMainHand();

          if (held == null || held.getType().isAir()) {
            player.sendMessage(TextUtil.format("&cHold a weapon first!"));
            Main.playDenySound(player);
            return;
          }

          double currentValue = getAttributeValue(held, attribute);

          new AnvilGUI.Builder()
              .plugin(Main.getInstance())
              .title(name)
              .itemLeft(ItemStackHelper.builder(Material.PAPER)
                  .name(String.valueOf(currentValue))
                  .build())
              .onClick((slot, stateSnapshot) -> {
                if (slot == 2) {
                  String textEntry = stateSnapshot.getText().trim();
                  try {
                    double value = Double.parseDouble(textEntry);
                    if (value < 0) {
                      player.sendMessage(TextUtil.format("&cValue cannot be negative."));
                      player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                    } else {
                      setAttributeValue(held, attribute, value);
                      player.sendMessage(TextUtil.format("&aSet " + name + " to &f" + value));
                    }
                  } catch (NumberFormatException e) {
                    player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                  }
                  GUIManager.getInstance().openGUI(new WeaponAttributeMenu(dummy), player);
                }
                return Collections.emptyList();
              })
              .open(player);
        });
  }

  private InventoryButton presetButton(String name, Material material, double damage, double speed) {
    return new InventoryButton()
        .creator(player -> ItemStackHelper.builder(material)
            .name("&b&l" + name)
            .addLore("&c⚔ Damage: &f" + damage)
            .addLore("&e⚡ Speed: &f" + speed)
            .addLore("")
            .addLore("&7Click to give this weapon")
            .build())
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          ItemStack weapon = new ItemStack(material);
          setAttributeValue(weapon, Attribute.ATTACK_DAMAGE, damage);
          setAttributeValue(weapon, Attribute.ATTACK_SPEED, speed);

          player.getInventory().setItemInMainHand(weapon);
          player.sendMessage(TextUtil.format("&aGiven &f" + name + "&a with preset attributes."));
          Main.playAcceptSound(player);
          GUIManager.getInstance().openGUI(new WeaponAttributeMenu(dummy), player);
        });
  }

  private InventoryButton giveTestWeaponButton() {
    return new InventoryButton()
        .creator(player -> ItemStackHelper.builder(Material.DIAMOND_SWORD)
            .name("&d&lGive Test Sword")
            .addLore("&7Click to receive a customizable")
            .addLore("&7test sword with default attributes.")
            .build())
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          ItemStack weapon = new ItemStack(Material.DIAMOND_SWORD);
          setAttributeValue(weapon, Attribute.ATTACK_DAMAGE, 7.0);
          setAttributeValue(weapon, Attribute.ATTACK_SPEED, 1.6);

          player.getInventory().setItemInMainHand(weapon);
          player.sendMessage(TextUtil.format("&aGiven test sword. Modify its attributes above!"));
          Main.playAcceptSound(player);
          GUIManager.getInstance().openGUI(new WeaponAttributeMenu(dummy), player);
        });
  }

  /**
   * Gets the value of an attribute on an item.
   * Returns the TOTAL effective value (modifier + base).
   */
  private double getAttributeValue(ItemStack item, Attribute attribute) {
    if (item == null || !item.hasItemMeta()) {
      return 0;
    }

    ItemMeta meta = item.getItemMeta();
    if (meta == null || !meta.hasAttributeModifiers()) {
      // Return vanilla defaults
      return getVanillaDefault(item.getType(), attribute);
    }

    var modifiers = meta.getAttributeModifiers(attribute);
    if (modifiers == null || modifiers.isEmpty()) {
      return getVanillaDefault(item.getType(), attribute);
    }

    double modifierTotal = 0;
    for (AttributeModifier modifier : modifiers) {
      if (modifier.getOperation() == AttributeModifier.Operation.ADD_NUMBER) {
        modifierTotal += modifier.getAmount();
      }
    }

    // Add base player values to get the actual effective value
    // GearBuilder subtracts these when creating modifiers, so we add them back when reading
    if (attribute == Attribute.ATTACK_DAMAGE) {
      return modifierTotal + 1.0; // Base player damage
    } else if (attribute == Attribute.ATTACK_SPEED) {
      return modifierTotal + 4.0; // Base player attack speed
    }

    return modifierTotal;
  }

  /**
   * Sets the value of an attribute on an item using GearBuilder system.
   */
  private void setAttributeValue(ItemStack item, Attribute attribute, double value) {
    // Get current attributes from the item
    AttributeSet attrs = new AttributeSet();

    // Preserve existing attributes and update the one being changed
    if (attribute == Attribute.ATTACK_DAMAGE) {
      attrs.set(ItemAttribute.DAMAGE, value);
      // Preserve other attributes
      double speed = getAttributeValue(item, Attribute.ATTACK_SPEED);
      if (speed != 4.0) attrs.set(ItemAttribute.ATTACK_SPEED, speed);
      double knockback = getAttributeValue(item, Attribute.ATTACK_KNOCKBACK);
      if (knockback != 0.0) attrs.set(ItemAttribute.KNOCKBACK, knockback + 1.0); // Convert back to multiplier
    } else if (attribute == Attribute.ATTACK_SPEED) {
      attrs.set(ItemAttribute.ATTACK_SPEED, value);
      // Preserve other attributes
      double damage = getAttributeValue(item, Attribute.ATTACK_DAMAGE);
      if (damage != 1.0) attrs.set(ItemAttribute.DAMAGE, damage);
      double knockback = getAttributeValue(item, Attribute.ATTACK_KNOCKBACK);
      if (knockback != 0.0) attrs.set(ItemAttribute.KNOCKBACK, knockback + 1.0);
    } else if (attribute == Attribute.ATTACK_KNOCKBACK) {
      // Knockback is stored as multiplier in our system
      attrs.set(ItemAttribute.KNOCKBACK, value + 1.0);
      // Preserve other attributes
      double damage = getAttributeValue(item, Attribute.ATTACK_DAMAGE);
      if (damage != 1.0) attrs.set(ItemAttribute.DAMAGE, damage);
      double speed = getAttributeValue(item, Attribute.ATTACK_SPEED);
      if (speed != 4.0) attrs.set(ItemAttribute.ATTACK_SPEED, speed);
    }

    // Use GearBuilder system for consistent attribute handling
    // Create a temporary GearSlot with the attributes
    GearSlot tempSlot = GearSlot.create("temp_weapon", GearType.SWORD);

    // Build a new item using GearBuilder - this will create it from GearType's base material
    ItemStack template = Main.getInstance().getServices().gearBuilder().build(tempSlot);

    // Copy the attribute component data from the template to our item
    // This preserves the item's material while applying GearBuilder's attributes
    var attributeData = template.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
    if (attributeData != null) {
      item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, attributeData);
    }
  }

  /**
   * Gets vanilla default attribute values for common weapons.
   */
  private double getVanillaDefault(Material material, Attribute attribute) {
    String name = material.name();

    if (attribute == Attribute.ATTACK_DAMAGE) {
      if (name.contains("NETHERITE_SWORD")) return 8;
      if (name.contains("DIAMOND_SWORD")) return 7;
      if (name.contains("IRON_SWORD")) return 6;
      if (name.contains("STONE_SWORD")) return 5;
      if (name.contains("WOODEN_SWORD") || name.contains("GOLDEN_SWORD")) return 4;

      if (name.contains("NETHERITE_AXE")) return 10;
      if (name.contains("DIAMOND_AXE")) return 9;
      if (name.contains("IRON_AXE")) return 9;
      if (name.contains("STONE_AXE")) return 9;
      if (name.contains("WOODEN_AXE") || name.contains("GOLDEN_AXE")) return 7;

      if (name.contains("TRIDENT")) return 9;

      return 1; // Default hand damage
    }

    if (attribute == Attribute.ATTACK_SPEED) {
      if (name.contains("SWORD")) return 1.6;
      if (name.contains("AXE")) {
        if (name.contains("DIAMOND") || name.contains("NETHERITE")) return 1.0;
        if (name.contains("IRON")) return 0.9;
        return 0.8;
      }
      if (name.contains("TRIDENT")) return 1.1;
      return 4.0; // Default hand speed
    }

    if (attribute == Attribute.ATTACK_KNOCKBACK) {
      return 0;
    }

    return 0;
  }

  /**
   * Formats a material name for display.
   */
  private String formatMaterial(String name) {
    String[] parts = name.toLowerCase().split("_");
    StringBuilder result = new StringBuilder();
    for (String part : parts) {
      if (!result.isEmpty()) {
        result.append(" ");
      }
      result.append(Character.toUpperCase(part.charAt(0)));
      result.append(part.substring(1));
    }
    return result.toString();
  }
}

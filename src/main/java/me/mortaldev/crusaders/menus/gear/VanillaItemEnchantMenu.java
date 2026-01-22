package me.mortaldev.crusaders.menus.gear;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.EnchantmentSet;
import me.mortaldev.crusaders.modules.gear.GearSlot;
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
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class VanillaItemEnchantMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final GearSlot gearSlot;
  private final Material material;

  public VanillaItemEnchantMenu(
      MenuData menuData, Classes classes, GearSlot gearSlot, Material material) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
    this.material = material;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 3 * 9, TextUtil.format("&8Select Enchantment"));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Material info
    addButton(4, materialInfoButton());

    // Enchantment buttons
    List<Enchantment> enchants = getRelevantEnchantments();
    int slot = 10;
    for (Enchantment enchant : enchants) {
      if (slot >= 26) break;
      addButton(slot, enchantmentButton(enchant));
      slot++;
      if (slot == 17) slot = 19; // Skip to next row
    }

    super.decorate(player);
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to material selection")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new VanillaItemMatchMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton materialInfoButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(material)
                    .name("&6&l" + formatMaterialName(material))
                    .addLore("&7Select an enchantment below")
                    .addLore("&7to apply with this material")
                    .build());
  }

  private InventoryButton enchantmentButton(Enchantment enchant) {
    return new InventoryButton()
        .creator(
            player -> {
              Material displayMaterial =
                  enchant == Enchantment.SHARPNESS
                      ? Material.IRON_SWORD
                      : enchant == Enchantment.PROTECTION
                          ? Material.IRON_CHESTPLATE
                          : Material.ENCHANTED_BOOK;

              return ItemStackHelper.builder(displayMaterial)
                  .name("&d&l" + formatEnchantName(enchant))
                  .addLore("&7Click to select level")
                  .addLore()
                  .addLore("&7Max level: &f" + enchant.getMaxLevel())
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              openLevelSelector(player, enchant);
            });
  }

  private void openLevelSelector(Player player, Enchantment enchant) {
    new AnvilGUI.Builder()
        .plugin(Main.getInstance())
        .title("Enchantment Level")
        .itemLeft(ItemStackHelper.builder(Material.PAPER).name("1").build())
        .onClick(
            (slot, stateSnapshot) -> {
              if (slot == 2) {
                String textEntry = stateSnapshot.getText().trim();
                try {
                  int level = Integer.parseInt(textEntry);
                  if (level < 1 || level > enchant.getMaxLevel()) {
                    player.sendMessage(
                        TextUtil.format(
                            "&cLevel must be between 1 and " + enchant.getMaxLevel()));
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                  } else {
                    applyVanillaAttributes(material, enchant, level);
                    player.sendMessage(
                        TextUtil.format(
                            "&aMatched attributes to &f"
                                + formatMaterialName(material)
                                + " &7with &f"
                                + formatEnchantName(enchant)
                                + " "
                                + level));
                    Main.playAcceptSound(player);
                    GUIManager.getInstance()
                        .openGUI(new AttributeEditMenu(menuData, classes, gearSlot), player);
                  }
                } catch (NumberFormatException e) {
                  player.sendMessage(TextUtil.format("&cPlease enter a valid number."));
                  player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                  GUIManager.getInstance()
                      .openGUI(
                          new VanillaItemEnchantMenu(menuData, classes, gearSlot, material),
                          player);
                }
              }
              return Collections.emptyList();
            })
        .open(player);
  }

  private List<Enchantment> getRelevantEnchantments() {
    List<Enchantment> enchants = new ArrayList<>();

    String matName = material.name();

    // Weapon enchantments
    if (matName.contains("SWORD") || matName.contains("AXE")) {
      enchants.add(Enchantment.SHARPNESS);
    }

    // Armor enchantments
    if (matName.contains("HELMET")
        || matName.contains("CHESTPLATE")
        || matName.contains("LEGGINGS")
        || matName.contains("BOOTS")) {
      enchants.add(Enchantment.PROTECTION);
    }

    return enchants;
  }

  private void applyVanillaAttributes(Material material, Enchantment enchant, int level) {
    // Extract base attributes from the vanilla item (without enchantment bonuses)
    AttributeSet newAttrs = extractAttributesFromItem(material);

    // Apply to our gear slot
    gearSlot.setAttributes(newAttrs);

    // Store enchantment if provided
    if (enchant != null && level > 0) {
      gearSlot.getEnchantments().set(enchant, level);
    }

    Main.getInstance().getServices().classesManager().update(classes);
  }

  private AttributeSet extractAttributesFromItem(Material material) {
    AttributeSet attrs = new AttributeSet();
    String name = material.name();

    // Get vanilla stats based on material type
    // WEAPONS - Damage and Attack Speed
    if (name.contains("SWORD")) {
      attrs.set(ItemAttribute.ATTACK_SPEED, 1.6);
      if (name.contains("NETHERITE")) attrs.set(ItemAttribute.DAMAGE, 8);
      else if (name.contains("DIAMOND")) attrs.set(ItemAttribute.DAMAGE, 7);
      else if (name.contains("IRON")) attrs.set(ItemAttribute.DAMAGE, 6);
      else if (name.contains("STONE")) attrs.set(ItemAttribute.DAMAGE, 5);
      else if (name.contains("WOODEN") || name.contains("GOLDEN")) attrs.set(ItemAttribute.DAMAGE, 4);
    } else if (name.contains("AXE")) {
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.DAMAGE, 10);
        attrs.set(ItemAttribute.ATTACK_SPEED, 1.0);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.DAMAGE, 9);
        attrs.set(ItemAttribute.ATTACK_SPEED, 1.0);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.DAMAGE, 9);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.9);
      } else if (name.contains("STONE")) {
        attrs.set(ItemAttribute.DAMAGE, 9);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.8);
      } else if (name.contains("WOODEN") || name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.DAMAGE, 7);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.8);
      }
    } else if (name.equals("BOW")) {
      attrs.set(ItemAttribute.ARROW_DAMAGE, 9);
    }

    // ARMOR - Armor and Armor Toughness
    if (name.contains("HELMET")) {
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.ARMOR, 3);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 3);
        attrs.set(ItemAttribute.KNOCKBACK_RESISTANCE, 0.1);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.ARMOR, 3);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 2);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.ARMOR, 2);
      } else if (name.contains("CHAINMAIL") || name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.ARMOR, 2);
      } else if (name.contains("LEATHER") || name.contains("TURTLE")) {
        attrs.set(ItemAttribute.ARMOR, 2);
      }
    } else if (name.contains("CHESTPLATE")) {
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.ARMOR, 8);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 3);
        attrs.set(ItemAttribute.KNOCKBACK_RESISTANCE, 0.1);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.ARMOR, 8);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 2);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.ARMOR, 6);
      } else if (name.contains("CHAINMAIL") || name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.ARMOR, 5);
      } else if (name.contains("LEATHER")) {
        attrs.set(ItemAttribute.ARMOR, 3);
      }
    } else if (name.contains("LEGGINGS")) {
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.ARMOR, 6);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 3);
        attrs.set(ItemAttribute.KNOCKBACK_RESISTANCE, 0.1);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.ARMOR, 6);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 2);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.ARMOR, 5);
      } else if (name.contains("CHAINMAIL") || name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.ARMOR, 4);
      } else if (name.contains("LEATHER")) {
        attrs.set(ItemAttribute.ARMOR, 2);
      }
    } else if (name.contains("BOOTS")) {
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.ARMOR, 3);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 3);
        attrs.set(ItemAttribute.KNOCKBACK_RESISTANCE, 0.1);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.ARMOR, 3);
        attrs.set(ItemAttribute.ARMOR_TOUGHNESS, 2);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.ARMOR, 2);
      } else if (name.contains("CHAINMAIL") || name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.ARMOR, 1);
      } else if (name.contains("LEATHER")) {
        attrs.set(ItemAttribute.ARMOR, 1);
      }
    }

    // Don't add enchantment bonuses here - enchantments will be stored in EnchantmentSet
    // and applied naturally by Minecraft
    return attrs;
  }

  private String formatMaterialName(Material material) {
    String[] parts = material.name().toLowerCase().split("_");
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

  private String formatEnchantName(Enchantment enchant) {
    String name = enchant.getKey().getKey();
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

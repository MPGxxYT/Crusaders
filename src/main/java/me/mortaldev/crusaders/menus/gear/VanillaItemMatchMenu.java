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

public class VanillaItemMatchMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final GearSlot gearSlot;

  public VanillaItemMatchMenu(MenuData menuData, Classes classes, GearSlot gearSlot) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 3 * 9, TextUtil.format("&8Match Vanilla Item"));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Info button
    addButton(4, infoButton());

    // Material selection buttons
    List<Material> materials = getRelevantMaterials();
    int slot = 10;
    for (Material material : materials) {
      if (slot >= 44) break; // Don't overflow
      addButton(slot, materialButton(material));
      slot++;
      if ((slot + 1) % 9 == 0) slot += 2; // Skip edges
    }

    super.decorate(player);
  }

  private InventoryButton backButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ARROW)
                    .name("&c&lBack")
                    .addLore("&7Return to attribute editor")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance()
                  .openGUI(new AttributeEditMenu(menuData, classes, gearSlot), player);
            });
  }

  private InventoryButton infoButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BOOK)
                    .name("&e&lHow This Works")
                    .addLore("&71. Select a vanilla item material")
                    .addLore("&72. Optionally add enchantments")
                    .addLore("&73. Attributes will be copied")
                    .addLore()
                    .addLore("&7Your gear's appearance")
                    .addLore("&7will &lnot&r&7 change!")
                    .build());
  }

  private InventoryButton materialButton(Material material) {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(material)
                    .name("&6&l" + formatMaterialName(material))
                    .addLore("&7Click to use this material")
                    .addLore("&7as attribute template")
                    .addLore()
                    .addLore("&eLeft-click: &7No enchantments")
                    .addLore("&eRight-click: &7Add enchantments")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (event.isRightClick()) {
                // Open enchantment selection
                GUIManager.getInstance()
                    .openGUI(
                        new VanillaItemEnchantMenu(menuData, classes, gearSlot, material),
                        player);
              } else {
                // Apply without enchantments
                applyVanillaAttributes(material, null, 0);
                player.sendMessage(
                    TextUtil.format(
                        "&aMatched attributes to &f" + formatMaterialName(material)));
                Main.playAcceptSound(player);
                GUIManager.getInstance()
                    .openGUI(new AttributeEditMenu(menuData, classes, gearSlot), player);
              }
            });
  }

  private List<Material> getRelevantMaterials() {
    List<Material> materials = new ArrayList<>();

    // Add all weapon/armor/tool materials based on gear type
    // IMPORTANT: Check PICKAXE before AXE since PICKAXE contains "AXE"
    if (gearSlot.getGearType().name().contains("SWORD")) {
      materials.addAll(
          List.of(
              Material.WOODEN_SWORD,
              Material.STONE_SWORD,
              Material.IRON_SWORD,
              Material.GOLDEN_SWORD,
              Material.DIAMOND_SWORD,
              Material.NETHERITE_SWORD));
    } else if (gearSlot.getGearType().name().contains("PICKAXE")) {
      materials.addAll(
          List.of(
              Material.WOODEN_PICKAXE,
              Material.STONE_PICKAXE,
              Material.IRON_PICKAXE,
              Material.GOLDEN_PICKAXE,
              Material.DIAMOND_PICKAXE,
              Material.NETHERITE_PICKAXE));
    } else if (gearSlot.getGearType().name().contains("AXE")) {
      materials.addAll(
          List.of(
              Material.WOODEN_AXE,
              Material.STONE_AXE,
              Material.IRON_AXE,
              Material.GOLDEN_AXE,
              Material.DIAMOND_AXE,
              Material.NETHERITE_AXE));
    } else if (gearSlot.getGearType().name().contains("SHOVEL")) {
      materials.addAll(
          List.of(
              Material.WOODEN_SHOVEL,
              Material.STONE_SHOVEL,
              Material.IRON_SHOVEL,
              Material.GOLDEN_SHOVEL,
              Material.DIAMOND_SHOVEL,
              Material.NETHERITE_SHOVEL));
    } else if (gearSlot.getGearType().name().contains("HELMET")) {
      materials.addAll(
          List.of(
              Material.LEATHER_HELMET,
              Material.CHAINMAIL_HELMET,
              Material.IRON_HELMET,
              Material.GOLDEN_HELMET,
              Material.DIAMOND_HELMET,
              Material.NETHERITE_HELMET,
              Material.TURTLE_HELMET));
    } else if (gearSlot.getGearType().name().contains("CHESTPLATE")) {
      materials.addAll(
          List.of(
              Material.LEATHER_CHESTPLATE,
              Material.CHAINMAIL_CHESTPLATE,
              Material.IRON_CHESTPLATE,
              Material.GOLDEN_CHESTPLATE,
              Material.DIAMOND_CHESTPLATE,
              Material.NETHERITE_CHESTPLATE));
    } else if (gearSlot.getGearType().name().contains("LEGGINGS")) {
      materials.addAll(
          List.of(
              Material.LEATHER_LEGGINGS,
              Material.CHAINMAIL_LEGGINGS,
              Material.IRON_LEGGINGS,
              Material.GOLDEN_LEGGINGS,
              Material.DIAMOND_LEGGINGS,
              Material.NETHERITE_LEGGINGS));
    } else if (gearSlot.getGearType().name().contains("BOOTS")) {
      materials.addAll(
          List.of(
              Material.LEATHER_BOOTS,
              Material.CHAINMAIL_BOOTS,
              Material.IRON_BOOTS,
              Material.GOLDEN_BOOTS,
              Material.DIAMOND_BOOTS,
              Material.NETHERITE_BOOTS));
    } else if (gearSlot.getGearType() == me.mortaldev.crusaders.modules.gear.GearType.BOW) {
      materials.add(Material.BOW);
    }

    return materials;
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
    // IMPORTANT: Check PICKAXE/SHOVEL before AXE since they contain "AXE"
    // WEAPONS - Damage and Attack Speed
    if (name.contains("SWORD")) {
      attrs.set(ItemAttribute.ATTACK_SPEED, 1.6);
      if (name.contains("NETHERITE")) attrs.set(ItemAttribute.DAMAGE, 8);
      else if (name.contains("DIAMOND")) attrs.set(ItemAttribute.DAMAGE, 7);
      else if (name.contains("IRON")) attrs.set(ItemAttribute.DAMAGE, 6);
      else if (name.contains("STONE")) attrs.set(ItemAttribute.DAMAGE, 5);
      else if (name.contains("WOODEN") || name.contains("GOLDEN")) attrs.set(ItemAttribute.DAMAGE, 4);
    } else if (name.contains("PICKAXE")) {
      // Pickaxes have 1.2 attack speed and varying damage
      attrs.set(ItemAttribute.ATTACK_SPEED, 1.2);
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.DAMAGE, 6);
        attrs.set(ItemAttribute.MINING_SPEED, 9.0);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.DAMAGE, 5);
        attrs.set(ItemAttribute.MINING_SPEED, 8.0);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.DAMAGE, 4);
        attrs.set(ItemAttribute.MINING_SPEED, 6.0);
      } else if (name.contains("STONE")) {
        attrs.set(ItemAttribute.DAMAGE, 3);
        attrs.set(ItemAttribute.MINING_SPEED, 4.0);
      } else if (name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.DAMAGE, 2);
        attrs.set(ItemAttribute.MINING_SPEED, 12.0);
      } else if (name.contains("WOODEN")) {
        attrs.set(ItemAttribute.DAMAGE, 2);
        attrs.set(ItemAttribute.MINING_SPEED, 2.0);
      }
    } else if (name.contains("SHOVEL")) {
      // Shovels have 1.0 attack speed and varying damage
      attrs.set(ItemAttribute.ATTACK_SPEED, 1.0);
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.DAMAGE, 6.5);
        attrs.set(ItemAttribute.MINING_SPEED, 9.0);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.DAMAGE, 5.5);
        attrs.set(ItemAttribute.MINING_SPEED, 8.0);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.DAMAGE, 4.5);
        attrs.set(ItemAttribute.MINING_SPEED, 6.0);
      } else if (name.contains("STONE")) {
        attrs.set(ItemAttribute.DAMAGE, 3.5);
        attrs.set(ItemAttribute.MINING_SPEED, 4.0);
      } else if (name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.DAMAGE, 2.5);
        attrs.set(ItemAttribute.MINING_SPEED, 12.0);
      } else if (name.contains("WOODEN")) {
        attrs.set(ItemAttribute.DAMAGE, 2.5);
        attrs.set(ItemAttribute.MINING_SPEED, 2.0);
      }
    } else if (name.contains("AXE")) {
      if (name.contains("NETHERITE")) {
        attrs.set(ItemAttribute.DAMAGE, 10);
        attrs.set(ItemAttribute.ATTACK_SPEED, 1.0);
        attrs.set(ItemAttribute.MINING_SPEED, 9.0);
      } else if (name.contains("DIAMOND")) {
        attrs.set(ItemAttribute.DAMAGE, 9);
        attrs.set(ItemAttribute.ATTACK_SPEED, 1.0);
        attrs.set(ItemAttribute.MINING_SPEED, 8.0);
      } else if (name.contains("IRON")) {
        attrs.set(ItemAttribute.DAMAGE, 9);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.9);
        attrs.set(ItemAttribute.MINING_SPEED, 6.0);
      } else if (name.contains("STONE")) {
        attrs.set(ItemAttribute.DAMAGE, 9);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.8);
        attrs.set(ItemAttribute.MINING_SPEED, 4.0);
      } else if (name.contains("GOLDEN")) {
        attrs.set(ItemAttribute.DAMAGE, 7);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.8);
        attrs.set(ItemAttribute.MINING_SPEED, 12.0);
      } else if (name.contains("WOODEN")) {
        attrs.set(ItemAttribute.DAMAGE, 7);
        attrs.set(ItemAttribute.ATTACK_SPEED, 0.8);
        attrs.set(ItemAttribute.MINING_SPEED, 2.0);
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
      } else if (name.contains("CHAINMAIL") || name.contains("GOLDEN") || name.contains("TURTLE")) {
        attrs.set(ItemAttribute.ARMOR, 2);
      } else if (name.contains("LEATHER")) {
        attrs.set(ItemAttribute.ARMOR, 1);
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
}

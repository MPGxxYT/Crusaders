package me.mortaldev.crusaders.menus.gear;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.gear.EnchantmentSet;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class EnchantmentEditMenu extends InventoryGUI {

  private final MenuData menuData;
  private final Classes classes;
  private final GearSlot gearSlot;

  public EnchantmentEditMenu(MenuData menuData, Classes classes, GearSlot gearSlot) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearSlot = gearSlot;
  }

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(
        null, 6 * 9, TextUtil.format("Enchantments: " + gearSlot.getDisplayName()));
  }

  @Override
  public void decorate(Player player) {
    // Back button
    addButton(0, backButton());

    // Create buttons for each enchantment
    int slot = 10;
    for (Enchantment enchant : getValidEnchantments()) {
      addButton(slot, createEnchantmentButton(enchant));
      slot++;

      // Skip to next row after 7 items
      if (slot == 17) slot = 19;
      if (slot == 26) slot = 28;
      if (slot == 35) slot = 37;
      if (slot == 44) slot = 46;
    }
    super.decorate(player);
  }

  /**
   * Gets all enchantments that are valid for this gear type.
   * Filters based on what the enchantment can normally be applied to.
   */
  private List<Enchantment> getValidEnchantments() {
    List<Enchantment> valid = new ArrayList<>();
    GearType gearType = gearSlot.getGearType();

    for (Enchantment enchant : Enchantment.values()) {
      boolean isValid = false;

      // Check specific gear types FIRST before generic categories
      // This is important because BOW, CROSSBOW, TRIDENT are also weapons
      if (gearType == GearType.BOW) {
        isValid = isBowEnchantment(enchant);
      } else if (gearType == GearType.CROSSBOW) {
        isValid = isCrossbowEnchantment(enchant);
      } else if (gearType == GearType.TRIDENT) {
        isValid = isTridentEnchantment(enchant);
      } else if (gearType == GearType.HELMET) {
        isValid = isHelmetEnchantment(enchant);
      } else if (gearType == GearType.CHESTPLATE) {
        isValid = isChestplateEnchantment(enchant);
      } else if (gearType == GearType.LEGGINGS) {
        isValid = isLeggingsEnchantment(enchant);
      } else if (gearType == GearType.BOOTS) {
        isValid = isBootsEnchantment(enchant);
      } else if (gearType == GearType.SHIELD) {
        isValid = isShieldEnchantment(enchant);
      } else {
        // For items that can be both weapons and tools (like AXE),
        // or general items, check both categories
        if (gearType.isWeapon() && isWeaponEnchantment(enchant)) {
          isValid = true;
        }
        if (gearType.isTool() && isToolEnchantment(enchant)) {
          isValid = true;
        }
        // Fallback: if not a weapon or tool, allow all enchantments
        if (!gearType.isWeapon() && !gearType.isTool() && !gearType.isArmor()) {
          isValid = true;
        }
      }

      if (isValid) {
        valid.add(enchant);
      }
    }

    return valid;
  }

  private boolean isWeaponEnchantment(Enchantment enchant) {
    return enchant.equals(Enchantment.SHARPNESS)
        || enchant.equals(Enchantment.SMITE)
        || enchant.equals(Enchantment.BANE_OF_ARTHROPODS)
        || enchant.equals(Enchantment.KNOCKBACK)
        || enchant.equals(Enchantment.FIRE_ASPECT)
        || enchant.equals(Enchantment.LOOTING)
        || enchant.equals(Enchantment.SWEEPING_EDGE)
        || enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.VANISHING_CURSE);
  }

  /**
   * Common armor enchantments that apply to all armor pieces.
   */
  private boolean isCommonArmorEnchantment(Enchantment enchant) {
    return enchant.equals(Enchantment.PROTECTION)
        || enchant.equals(Enchantment.FIRE_PROTECTION)
        || enchant.equals(Enchantment.BLAST_PROTECTION)
        || enchant.equals(Enchantment.PROJECTILE_PROTECTION)
        || enchant.equals(Enchantment.THORNS)
        || enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.BINDING_CURSE)
        || enchant.equals(Enchantment.VANISHING_CURSE);
  }

  /**
   * Helmet-specific enchantments.
   */
  private boolean isHelmetEnchantment(Enchantment enchant) {
    return isCommonArmorEnchantment(enchant)
        || enchant.equals(Enchantment.RESPIRATION)
        || enchant.equals(Enchantment.AQUA_AFFINITY);
  }

  /**
   * Chestplate-specific enchantments.
   */
  private boolean isChestplateEnchantment(Enchantment enchant) {
    return isCommonArmorEnchantment(enchant);
  }

  /**
   * Leggings-specific enchantments.
   */
  private boolean isLeggingsEnchantment(Enchantment enchant) {
    return isCommonArmorEnchantment(enchant)
        || enchant.equals(Enchantment.SWIFT_SNEAK);
  }

  /**
   * Boots-specific enchantments.
   */
  private boolean isBootsEnchantment(Enchantment enchant) {
    return isCommonArmorEnchantment(enchant)
        || enchant.equals(Enchantment.FEATHER_FALLING)
        || enchant.equals(Enchantment.DEPTH_STRIDER)
        || enchant.equals(Enchantment.FROST_WALKER)
        || enchant.equals(Enchantment.SOUL_SPEED);
  }

  private boolean isBowEnchantment(Enchantment enchant) {
    return enchant.equals(Enchantment.POWER)
        || enchant.equals(Enchantment.PUNCH)
        || enchant.equals(Enchantment.FLAME)
        || enchant.equals(Enchantment.INFINITY)
        || enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.VANISHING_CURSE);
  }

  private boolean isCrossbowEnchantment(Enchantment enchant) {
    return enchant.equals(Enchantment.QUICK_CHARGE)
        || enchant.equals(Enchantment.PIERCING)
        || enchant.equals(Enchantment.MULTISHOT)
        || enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.VANISHING_CURSE);
  }

  private boolean isTridentEnchantment(Enchantment enchant) {
    return enchant.equals(Enchantment.LOYALTY)
        || enchant.equals(Enchantment.RIPTIDE)
        || enchant.equals(Enchantment.CHANNELING)
        || enchant.equals(Enchantment.IMPALING)
        || enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.VANISHING_CURSE);
  }

  private boolean isToolEnchantment(Enchantment enchant) {
    // Tools can have tool-specific enchantments AND weapon enchantments
    // This allows things like Sharpness on pickaxes, similar to vanilla
    return enchant.equals(Enchantment.EFFICIENCY)
        || enchant.equals(Enchantment.SILK_TOUCH)
        || enchant.equals(Enchantment.FORTUNE)
        || enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.VANISHING_CURSE)
        // Weapon enchantments for tools
        || enchant.equals(Enchantment.SHARPNESS)
        || enchant.equals(Enchantment.SMITE)
        || enchant.equals(Enchantment.BANE_OF_ARTHROPODS)
        || enchant.equals(Enchantment.KNOCKBACK)
        || enchant.equals(Enchantment.FIRE_ASPECT)
        || enchant.equals(Enchantment.LOOTING)
        || enchant.equals(Enchantment.SWEEPING_EDGE);
  }

  private boolean isShieldEnchantment(Enchantment enchant) {
    return enchant.equals(Enchantment.UNBREAKING)
        || enchant.equals(Enchantment.MENDING)
        || enchant.equals(Enchantment.VANISHING_CURSE);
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

  private InventoryButton createEnchantmentButton(Enchantment enchant) {
    return new InventoryButton()
        .creator(
            player -> {
              EnchantmentSet enchants = gearSlot.getEnchantments();
              boolean hasEnchant = enchants.has(enchant);
              int currentLevel = enchants.get(enchant);

              Material material = hasEnchant ? Material.ENCHANTED_BOOK : Material.BOOK;

              ItemStackHelper.Builder builder =
                  ItemStackHelper.builder(material)
                      .name("&5&l" + formatEnchantmentName(enchant))
                      .addLore("&7" + getEnchantmentDescription(enchant))
                      .addLore();

              if (hasEnchant) {
                builder.addLore("&3Current Level: &f" + currentLevel);
                builder.addLore("&3Max Level: &f" + enchant.getMaxLevel() + " &7(vanilla)");
              } else {
                builder.addLore("&7Not applied");
                builder.addLore("&3Max Level: &f" + enchant.getMaxLevel() + " &7(vanilla)");
              }

              builder
                  .addLore()
                  .addLore("&7( left-click to set level )")
                  .addLore("&7( right-click to remove )");

              return builder.build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              ClassesManager classesManager = Main.getInstance().getServices().classesManager();

              if (event.isRightClick()) {
                // Remove enchantment
                gearSlot.getEnchantments().remove(enchant);
                classesManager.update(classes);
                GUIManager.getInstance()
                    .openGUI(new EnchantmentEditMenu(menuData, classes, gearSlot), player);

              } else if (event.isLeftClick()) {
                // Set level with anvil
                int currentLevel = gearSlot.getEnchantments().get(enchant);
                if (currentLevel == 0) {
                  currentLevel = 1; // Default to level 1 if not set
                }

                new AnvilGUI.Builder()
                    .plugin(Main.getInstance())
                    .title(formatEnchantmentName(enchant))
                    .itemLeft(
                        ItemStackHelper.builder(Material.ENCHANTED_BOOK)
                            .name(String.valueOf(currentLevel))
                            .build())
                    .onClick(
                        (slot, stateSnapshot) -> {
                          if (slot == 2) {
                            String textEntry = stateSnapshot.getText().trim();
                            try {
                              int level = Integer.parseInt(textEntry);

                              if (level < 1) {
                                player.sendMessage(
                                    TextUtil.format("&cLevel must be at least 1."));
                                player.playSound(
                                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                              } else if (level > 255) {
                                player.sendMessage(
                                    TextUtil.format("&cLevel cannot exceed 255."));
                                player.playSound(
                                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                              } else {
                                gearSlot.getEnchantments().set(enchant, level);
                                classesManager.update(classes);
                              }
                            } catch (NumberFormatException e) {
                              player.sendMessage(
                                  TextUtil.format("&cPlease enter a valid number."));
                              player.playSound(
                                  player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
                            }
                            GUIManager.getInstance()
                                .openGUI(
                                    new EnchantmentEditMenu(menuData, classes, gearSlot), player);
                          }
                          return Collections.emptyList();
                        })
                    .open(player);
              }
            });
  }

  /**
   * Formats an enchantment name for display.
   * Converts SNAKE_CASE to Title Case.
   */
  private String formatEnchantmentName(Enchantment enchant) {
    String name = enchant.getKey().getKey();
    String[] words = name.split("_");
    StringBuilder formatted = new StringBuilder();

    for (String word : words) {
      if (formatted.length() > 0) {
        formatted.append(" ");
      }
      formatted.append(word.substring(0, 1).toUpperCase());
      formatted.append(word.substring(1).toLowerCase());
    }

    return formatted.toString();
  }

  /**
   * Gets a description for an enchantment.
   */
  private String getEnchantmentDescription(Enchantment enchant) {
    // You can expand this with more detailed descriptions if desired
    if (enchant.equals(Enchantment.SHARPNESS)) return "Increases melee damage";
    if (enchant.equals(Enchantment.PROTECTION)) return "Reduces damage from all sources";
    if (enchant.equals(Enchantment.UNBREAKING)) return "Increases item durability";
    if (enchant.equals(Enchantment.MENDING)) return "Repairs item with XP orbs";
    if (enchant.equals(Enchantment.POWER)) return "Increases arrow damage";
    if (enchant.equals(Enchantment.PUNCH)) return "Increases arrow knockback";
    if (enchant.equals(Enchantment.FLAME)) return "Sets arrows on fire";
    if (enchant.equals(Enchantment.INFINITY)) return "Prevents arrow consumption";
    if (enchant.equals(Enchantment.LOYALTY)) return "Trident returns after throw";
    if (enchant.equals(Enchantment.RIPTIDE)) return "Propels player with trident";
    if (enchant.equals(Enchantment.CHANNELING)) return "Summons lightning on hit";
    if (enchant.equals(Enchantment.EFFICIENCY)) return "Increases mining speed";
    if (enchant.equals(Enchantment.SILK_TOUCH)) return "Mines blocks without breaking";
    if (enchant.equals(Enchantment.FORTUNE)) return "Increases block drops";
    if (enchant.equals(Enchantment.KNOCKBACK)) return "Increases melee knockback";
    if (enchant.equals(Enchantment.FIRE_ASPECT)) return "Sets targets on fire";
    if (enchant.equals(Enchantment.LOOTING)) return "Increases mob drops";
    if (enchant.equals(Enchantment.SMITE)) return "Extra damage to undead";
    if (enchant.equals(Enchantment.BANE_OF_ARTHROPODS)) return "Extra damage to arthropods";
    if (enchant.equals(Enchantment.SWEEPING_EDGE)) return "Increases sweep attack damage";
    if (enchant.equals(Enchantment.THORNS)) return "Damages attackers";
    if (enchant.equals(Enchantment.RESPIRATION)) return "Extends underwater breathing";
    if (enchant.equals(Enchantment.AQUA_AFFINITY)) return "Faster underwater mining";
    if (enchant.equals(Enchantment.DEPTH_STRIDER)) return "Faster underwater movement";
    if (enchant.equals(Enchantment.FROST_WALKER)) return "Freezes water beneath feet";
    if (enchant.equals(Enchantment.FEATHER_FALLING)) return "Reduces fall damage";
    if (enchant.equals(Enchantment.SOUL_SPEED)) return "Faster on soul blocks";
    if (enchant.equals(Enchantment.SWIFT_SNEAK)) return "Faster sneaking";
    if (enchant.equals(Enchantment.QUICK_CHARGE)) return "Faster crossbow reload";
    if (enchant.equals(Enchantment.PIERCING)) return "Arrows pierce entities";
    if (enchant.equals(Enchantment.MULTISHOT)) return "Shoot 3 arrows at once";
    if (enchant.equals(Enchantment.IMPALING)) return "Extra damage to aquatic mobs";
    if (enchant.equals(Enchantment.FIRE_PROTECTION)) return "Reduces fire damage";
    if (enchant.equals(Enchantment.BLAST_PROTECTION)) return "Reduces explosion damage";
    if (enchant.equals(Enchantment.PROJECTILE_PROTECTION)) return "Reduces projectile damage";

    return "Minecraft enchantment";
  }
}

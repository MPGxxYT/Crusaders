package me.mortaldev.crusaders.menus.dummy;

import java.util.ArrayList;
import java.util.List;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.dummy.DummyEntity;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Menu for editing a dummy entity's equipment and class. */
public class DummyEntityMenu extends InventoryGUI {

  private final DummyEntity dummy;

  public DummyEntityMenu(DummyEntity dummy) {
    this.dummy = dummy;
  }

  @Override
  protected Inventory createInventory() {
    allowBottomInventoryClick(true);
    return Bukkit.createInventory(null, 6 * 9, TextUtil.format("&8Dummy: &6" + dummy.getId()));
  }

  @Override
  public void decorate(Player player) {
    // Row 1: Info and controls
    addButton(4, infoButton());
    addButton(8, resetDamageButton());

    // Row 2: Equipment slots (armor)
    addButton(10, equipmentButton(EquipmentSlot.HEAD, "Helmet", Material.IRON_HELMET));
    addButton(11, equipmentButton(EquipmentSlot.CHEST, "Chestplate", Material.IRON_CHESTPLATE));
    addButton(12, equipmentButton(EquipmentSlot.LEGS, "Leggings", Material.IRON_LEGGINGS));
    addButton(13, equipmentButton(EquipmentSlot.FEET, "Boots", Material.IRON_BOOTS));

    // Row 2: Equipment slots (hands)
    addButton(15, equipmentButton(EquipmentSlot.HAND, "Main Hand", Material.IRON_SWORD));
    addButton(16, equipmentButton(EquipmentSlot.OFF_HAND, "Off Hand", Material.SHIELD));

    // Row 3: Class selection header
    getInventory()
        .setItem(
            22,
            ItemStackHelper.builder(Material.NETHER_STAR)
                .name("&b&lClass Selection")
                .addLore("&7Select a class to equip")
                .addLore("&7on this dummy.")
                .build());

    // Row 4-5: Class selection buttons
    List<Classes> classes =
        new ArrayList<>(Main.getInstance().getServices().require(ClassesManager.class).getSet());
    int slot = 28;
    int count = 0;
    for (Classes clazz : classes) {
      if (count >= 14) break; // Max 14 classes displayed
      if (slot == 35) slot = 37; // Skip to next row
      addButton(slot, classButton(clazz));
      slot++;
      count++;
    }

    // Row 6: Actions
    addButton(45, healButton());
    addButton(46, equipSelfButton());
    addButton(47, attributeEditorButton());
    addButton(48, weaponEditorButton());
    addButton(53, closeButton());

    super.decorate(player);
  }

  private InventoryButton infoButton() {
    return new InventoryButton()
        .creator(
            player -> {
              double health = dummy.getHealth();
              double maxHealth = dummy.getMaxHealth();
              String className =
                  dummy.getEquippedClass() != null ? dummy.getEquippedClass().getName() : "None";

              return ItemStackHelper.builder(Material.BOOK)
                  .name("&6&lDummy Info")
                  .addLore("&7ID: &f" + dummy.getId())
                  .addLore("")
                  .addLore(
                      "&c❤ Health: &f"
                          + String.format("%.1f", health)
                          + "&7/&f"
                          + String.format("%.1f", maxHealth))
                  .addLore(
                      "&e⚔ Last Damage: &f" + String.format("%.1f", dummy.getLastDamageTaken()))
                  .addLore(
                      "&e⚔ Total Damage: &f" + String.format("%.1f", dummy.getTotalDamageTaken()))
                  .addLore("")
                  .addLore("&bClass: &f" + className)
                  .build();
            });
  }

  private InventoryButton resetDamageButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.REDSTONE)
                    .name("&c&lReset Damage Stats")
                    .addLore("&7Click to reset damage")
                    .addLore("&7tracking statistics.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              dummy.resetDamageStats();
              Main.playAcceptSound(player);
              GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
            });
  }

  private InventoryButton equipmentButton(EquipmentSlot slot, String name, Material defaultIcon) {
    return new InventoryButton()
        .creator(
            player -> {
              ItemStack current = dummy.getEquipment(slot);
              if (current != null && !current.getType().isAir()) {
                return ItemStackHelper.builder(current.getType())
                    .name("&e&l" + name)
                    .addLore("&7Current: &f" + formatMaterial(current.getType().name()))
                    .addLore("")
                    .addLore("&aLeft-click &7with item to equip")
                    .addLore("&cRight-click &7to clear")
                    .build();
              } else {
                return ItemStackHelper.builder(defaultIcon)
                    .name("&7&l" + name)
                    .addLore("&7Current: &8Empty")
                    .addLore("")
                    .addLore("&aLeft-click &7with item to equip")
                    .build();
              }
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              if (event.getClick() == ClickType.RIGHT) {
                // Clear the slot
                dummy.setEquipment(slot, null);
                Main.playAcceptSound(player);
              } else {
                // Equip item from cursor
                ItemStack cursor = event.getCursor();
                if (cursor != null && !cursor.getType().isAir()) {
                  dummy.setEquipment(slot, cursor.clone());
                  Main.playAcceptSound(player);
                } else {
                  Main.playDenySound(player);
                }
              }

              dummy.updateHologram();
              GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
            });
  }

  private InventoryButton classButton(Classes clazz) {
    return new InventoryButton()
        .creator(
            player -> {
              boolean isEquipped =
                  dummy.getEquippedClass() != null
                      && dummy.getEquippedClass().getId().equals(clazz.getId());

              List<String> lore = new ArrayList<>();
              if (clazz.getDescription() != null && !clazz.getDescription().isEmpty()) {
                lore.add("&f" + clazz.getDescription());
              }
              lore.add("");

              if (isEquipped) {
                lore.add("&a✓ Currently Equipped");
                lore.add("&7Click to unequip");
              } else {
                lore.add("&7Click to equip this class");
              }

              return ItemStackHelper.builder(clazz.getIcon())
                  .name((isEquipped ? "&a&l" : "&3&l") + clazz.getName())
                  .addLore(lore)
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();

              if (dummy.getEquippedClass() != null
                  && dummy.getEquippedClass().getId().equals(clazz.getId())) {
                // Unequip
                dummy.setEquippedClass(null);
              } else {
                // Equip
                dummy.setEquippedClass(clazz);
              }

              Main.playAcceptSound(player);
              GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
            });
  }

  private InventoryButton healButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.GOLDEN_APPLE)
                    .name("&a&lHeal Dummy")
                    .addLore("&7Click to restore")
                    .addLore("&7the dummy to full health.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              dummy.heal();
              Main.playAcceptSound(player);
              GUIManager.getInstance().openGUI(new DummyEntityMenu(dummy), player);
            });
  }

  private InventoryButton attributeEditorButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.ANVIL)
                    .name("&9&lEdit Dummy Attributes")
                    .addLore("&7Quickly edit the dummy's")
                    .addLore("&7defensive attributes for testing.")
                    .addLore("")
                    .addLore("&7Armor, toughness, damage")
                    .addLore("&7reduction, health, etc.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new DummyAttributeMenu(dummy), player);
            });
  }

  private InventoryButton weaponEditorButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.DIAMOND_SWORD)
                    .name("&c&lEdit Weapon Attributes")
                    .addLore("&7Quickly edit your held weapon's")
                    .addLore("&7attributes for testing damage.")
                    .addLore("")
                    .addLore("&7Attack damage, speed,")
                    .addLore("&7knockback, etc.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              GUIManager.getInstance().openGUI(new WeaponAttributeMenu(dummy), player);
            });
  }

  private InventoryButton equipSelfButton() {
    return new InventoryButton()
        .creator(
            player -> {
              Classes equippedClass = dummy.getEquippedClass();
              if (equippedClass != null) {
                return ItemStackHelper.builder(Material.DIAMOND_CHESTPLATE)
                    .name("&d&lEquip Class on Self")
                    .addLore("&7Click to equip the dummy's")
                    .addLore("&7class on yourself for testing.")
                    .addLore("")
                    .addLore("&bClass: &f" + equippedClass.getName())
                    .addLore("")
                    .addLore("&cWarning: &7This will clear")
                    .addLore("&7your current inventory!")
                    .build();
              } else {
                return ItemStackHelper.builder(Material.GRAY_DYE)
                    .name("&7&lEquip Class on Self")
                    .addLore("&cNo class equipped on dummy")
                    .addLore("&7Select a class first.")
                    .build();
              }
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              Classes equippedClass = dummy.getEquippedClass();

              if (equippedClass == null) {
                Main.playDenySound(player);
                return;
              }

              // Clear player inventory
              player.getInventory().clear();

              // Apply loadout items from the class
              for (var loadoutItem : equippedClass.getLoadout()) {
                ItemStack item = loadoutItem.getItemStack();
                if (item == null) continue;

                String name = item.getType().name();
                // Equip armor to appropriate slots
                if (name.endsWith("_HELMET")
                    || name.equals("PLAYER_HEAD")
                    || name.equals("CARVED_PUMPKIN")) {
                  player.getInventory().setHelmet(item.clone());
                } else if (name.endsWith("_CHESTPLATE") || name.equals("ELYTRA")) {
                  player.getInventory().setChestplate(item.clone());
                } else if (name.endsWith("_LEGGINGS")) {
                  player.getInventory().setLeggings(item.clone());
                } else if (name.endsWith("_BOOTS")) {
                  player.getInventory().setBoots(item.clone());
                } else if (name.equals("SHIELD")) {
                  player.getInventory().setItemInOffHand(item.clone());
                } else {
                  // Add to inventory
                  player.getInventory().addItem(item.clone());
                }
              }

              // Apply health bonus if any
              var maxHealthAttr = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
              if (maxHealthAttr != null && equippedClass.getGlobalAttributes() != null) {
                double healthBonus =
                    equippedClass
                        .getGlobalAttributes()
                        .get(me.mortaldev.crusaders.modules.gear.ItemAttribute.HEALTH_BONUS);
                maxHealthAttr.setBaseValue(20.0 + healthBonus);
                player.setHealth(20.0 + healthBonus);
              }

              player.sendMessage(TextUtil.format("&aEquipped class: &f" + equippedClass.getName()));
              Main.playAcceptSound(player);
              player.closeInventory();
            });
  }

  private InventoryButton closeButton() {
    return new InventoryButton()
        .creator(
            player ->
                ItemStackHelper.builder(Material.BARRIER)
                    .name("&c&lClose")
                    .addLore("&7Click to close this menu.")
                    .build())
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              player.closeInventory();
            });
  }

  /** Formats a material name for display. */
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

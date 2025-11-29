package me.mortaldev.crusaders.modules.gear;

import dev.lone.itemsadder.api.CustomStack;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class GearBuilder {

  private GearBuilder() {}

  public static String generateUniqueId(GearType type, Classes classes) {
    String baseId = classes.getId() + "_" + type.name().toLowerCase();
    String id = baseId;
    int counter = 1;

    while (classes.getGearSlot(id) != null) {
      id = baseId + "_" + counter;
      counter++;
    }

    return id;
  }

  public static ItemStack build(GearSlot gearSlot, String skinId) {
    // Get skin or fallback to default
    String effectiveSkinId = skinId;
    if (effectiveSkinId == null || effectiveSkinId.isEmpty()) {
      effectiveSkinId = gearSlot.getDefaultSkinId();
    }

    // Get the base item from skin or fallback to gear type's base material
    ItemStack item = null;
    if (effectiveSkinId != null && !effectiveSkinId.isEmpty()) {
      Skin skin = SkinRegistry.getInstance().get(effectiveSkinId);
      if (skin != null) {
        item = getCustomStackItem(skin.getCustomStackId());
      } else {
        // Skin not found in registry, try direct CustomStack lookup
        item = getCustomStackItem(effectiveSkinId);
      }
    }

    // Fallback to base material if no skin or skin not found
    if (item == null) {
      item = ItemStack.of(gearSlot.getGearType().getBaseMaterial());
    }

    // Build lore
    List<String> lore = new ArrayList<>();

    // Add description (skip default/empty descriptions)
    if (gearSlot.getDescription() != null
        && !gearSlot.getDescription().isEmpty()
        && !gearSlot.getDescription().equals("No description set.")
        && !gearSlot.getDescription().equals("Ability weapon")) {
      for (String line : gearSlot.getDescription().split(";;")) {
        lore.add("&7" + line);
      };
      lore.add("");
    }

    // Add attributes
    if (!gearSlot.getAttributes().isEmpty()) {
      lore.addAll(gearSlot.getAttributes().toLore());
    }

    // Apply name, lore, and flags
    item = ItemStackHelper.builder(item)
        .name(gearSlot.getDisplayName())
        .addLore(lore)
        .addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE)
        .build();

    // Make unbreakable
    item.editMeta(meta -> meta.setUnbreakable(true));

    // Write attributes to PDC for custom calculations (crit, lifesteal, damage reduction)
    gearSlot.getAttributes().writeToPDC(item);

    // Apply native Minecraft attribute modifiers
    applyNativeAttributes(item, gearSlot);

    return item;
  }

  private static void applyNativeAttributes(ItemStack item, GearSlot gearSlot) {
    AttributeSet attrs = gearSlot.getAttributes();
    boolean isArmor = gearSlot.getGearType().isArmor();
    EquipmentSlotGroup slotGroup = isArmor
        ? getArmorSlotGroup(gearSlot.getGearType())
        : EquipmentSlotGroup.MAINHAND;

    // Use gear slot ID for unique attribute keys to prevent conflicts
    String keyPrefix = gearSlot.getId() + "_";

    item.editMeta(meta -> {
      // DAMAGE - for weapons
      double damage = attrs.get(ItemAttribute.DAMAGE);
      if (damage > 0 && !isArmor) {
        meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "damage"),
            damage,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // ATTACK_SPEED - for weapons
      double attackSpeed = attrs.get(ItemAttribute.ATTACK_SPEED);
      if (attackSpeed > 0 && attackSpeed != 1.0 && !isArmor) {
        // Attack speed modifier: 1.0 = normal, 2.0 = double
        double modifier = attackSpeed - 1.0;
        meta.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "attack_speed"),
            modifier,
            AttributeModifier.Operation.MULTIPLY_SCALAR_1,
            slotGroup
        ));
      }

      // KNOCKBACK - for weapons
      double knockback = attrs.get(ItemAttribute.KNOCKBACK);
      if (knockback > 0 && knockback != 1.0 && !isArmor) {
        double modifier = knockback - 1.0;
        meta.addAttributeModifier(Attribute.ATTACK_KNOCKBACK, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "knockback"),
            modifier,
            AttributeModifier.Operation.MULTIPLY_SCALAR_1,
            slotGroup
        ));
      }

      // HEALTH_BONUS - for armor
      double healthBonus = attrs.get(ItemAttribute.HEALTH_BONUS);
      if (healthBonus > 0) {
        meta.addAttributeModifier(Attribute.MAX_HEALTH, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "health_bonus"),
            healthBonus,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // KNOCKBACK_RESISTANCE - for armor
      double kbResist = attrs.get(ItemAttribute.KNOCKBACK_RESISTANCE);
      if (kbResist > 0) {
        meta.addAttributeModifier(Attribute.KNOCKBACK_RESISTANCE, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "knockback_resistance"),
            kbResist,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // ARMOR - for armor
      if (attrs.has(ItemAttribute.ARMOR)) {
        double armor = attrs.get(ItemAttribute.ARMOR);
        meta.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "armor"),
            armor,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // ARMOR_TOUGHNESS - for armor
      double armorToughness = attrs.get(ItemAttribute.ARMOR_TOUGHNESS);
      if (armorToughness > 0) {
        meta.addAttributeModifier(Attribute.ARMOR_TOUGHNESS, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "armor_toughness"),
            armorToughness,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // MINING_SPEED - for tools
      double miningSpeed = attrs.get(ItemAttribute.MINING_SPEED);
      if (miningSpeed > 0 && miningSpeed != 1.0) {
        double modifier = miningSpeed - 1.0;
        meta.addAttributeModifier(Attribute.BLOCK_BREAK_SPEED, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "mining_speed"),
            modifier,
            AttributeModifier.Operation.MULTIPLY_SCALAR_1,
            slotGroup
        ));
      }

      // BLOCK_REACH - for tools
      double blockReach = attrs.get(ItemAttribute.BLOCK_REACH);
      if (blockReach > 0) {
        meta.addAttributeModifier(Attribute.BLOCK_INTERACTION_RANGE, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "block_reach"),
            blockReach,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // MOVEMENT_SPEED - for boots/armor
      double movementSpeed = attrs.get(ItemAttribute.MOVEMENT_SPEED);
      if (movementSpeed > 0 && movementSpeed != 1.0) {
        double modifier = movementSpeed - 1.0;
        meta.addAttributeModifier(Attribute.MOVEMENT_SPEED, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "movement_speed"),
            modifier,
            AttributeModifier.Operation.MULTIPLY_SCALAR_1,
            slotGroup
        ));
      }

      // JUMP_STRENGTH - for boots
      double jumpStrength = attrs.get(ItemAttribute.JUMP_STRENGTH);
      if (jumpStrength > 0 && jumpStrength != 1.0) {
        double modifier = jumpStrength - 1.0;
        meta.addAttributeModifier(Attribute.JUMP_STRENGTH, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "jump_strength"),
            modifier,
            AttributeModifier.Operation.MULTIPLY_SCALAR_1,
            slotGroup
        ));
      }

      // GRAVITY - for armor
      double gravity = attrs.get(ItemAttribute.GRAVITY);
      if (gravity > 0 && gravity != 1.0) {
        double modifier = gravity - 1.0;
        meta.addAttributeModifier(Attribute.GRAVITY, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "gravity"),
            modifier,
            AttributeModifier.Operation.MULTIPLY_SCALAR_1,
            slotGroup
        ));
      }

      // ENTITY_REACH - for weapons
      double entityReach = attrs.get(ItemAttribute.ENTITY_REACH);
      if (entityReach > 0) {
        meta.addAttributeModifier(Attribute.ENTITY_INTERACTION_RANGE, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "entity_reach"),
            entityReach,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }

      // SWEEPING_DAMAGE - for swords
      double sweepingDamage = attrs.get(ItemAttribute.SWEEPING_DAMAGE);
      if (sweepingDamage > 0) {
        meta.addAttributeModifier(Attribute.SWEEPING_DAMAGE_RATIO, new AttributeModifier(
            new NamespacedKey(Main.getInstance(), keyPrefix + "sweeping_damage"),
            sweepingDamage,
            AttributeModifier.Operation.ADD_NUMBER,
            slotGroup
        ));
      }
    });
  }

  private static EquipmentSlotGroup getArmorSlotGroup(GearType gearType) {
    return switch (gearType) {
      case HELMET -> EquipmentSlotGroup.HEAD;
      case CHESTPLATE -> EquipmentSlotGroup.CHEST;
      case LEGGINGS -> EquipmentSlotGroup.LEGS;
      case BOOTS -> EquipmentSlotGroup.FEET;
      default -> EquipmentSlotGroup.ANY;
    };
  }

  public static ItemStack build(GearSlot gearSlot) {
    return build(gearSlot, null);
  }

  private static ItemStack getCustomStackItem(String customStackId) {
    if (customStackId == null || customStackId.isEmpty()) {
      return null;
    }

    // Check if it's already namespaced
    String namespacedId = customStackId.contains(":")
        ? customStackId
        : ItemsAdderAPI.NAMESPACE + ":" + customStackId;

    if (!CustomStack.isInRegistry(namespacedId)) {
      return null;
    }

    return CustomStack.getInstance(namespacedId).getItemStack().clone();
  }
}

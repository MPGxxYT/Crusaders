package me.mortaldev.crusaders.modules.gear;

import dev.lone.itemsadder.api.CustomStack;
import java.util.ArrayList;
import java.util.List;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.modules.skins.SkinSet;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class GearBuilder {
  
  private final SkinSetRegistry skinSetRegistry;
  private final SkinRegistry skinRegistry;

  public GearBuilder(SkinSetRegistry skinSetRegistry, SkinRegistry skinRegistry) {
    this.skinSetRegistry = skinSetRegistry;
    this.skinRegistry = skinRegistry;
  }

  public String generateUniqueId(GearType type, Classes classes) {
    String baseId = classes.getId() + "_" + type.name().toLowerCase();
    String id = baseId;
    int counter = 1;

    while (classes.getGearSlot(id) != null) {
      id = baseId + "_" + counter;
      counter++;
    }

    return id;
  }

  public ItemStack build(GearSlot gearSlot, String skinId, Classes classes) {
    // If skin is locked, ignore player's choice and force the default skin
    String effectiveSkinId;
    if (gearSlot.isLockedSkin()) {
      // Locked skin: force use of default skin, ignoring player's choice
      effectiveSkinId = gearSlot.getDefaultSkinId();
    } else {
      // Not locked: use provided skin or fallback to defaults
      effectiveSkinId = skinId;
      if (effectiveSkinId == null || effectiveSkinId.isEmpty()) {
        // Try to get from class's default skin set
        if (classes != null && classes.getDefaultSkinSetId() != null) {
          SkinSet skinSet = skinSetRegistry.get(classes.getDefaultSkinSetId());
          if (skinSet != null) {
            effectiveSkinId = skinSet.getSkinId(gearSlot.getGearType());
          }
        }
        // Fallback to gear slot's individual default skin
        if (effectiveSkinId == null || effectiveSkinId.isEmpty()) {
          effectiveSkinId = gearSlot.getDefaultSkinId();
        }
      }
    }

    // Get the base item from skin or fallback to gear type's base material
    ItemStack item = null;
    if (effectiveSkinId != null && !effectiveSkinId.isEmpty()) {
      Skin skin = skinRegistry.get(effectiveSkinId);
      if (skin != null) {
        // Validate class compatibility
        if (classes != null && !skin.isCompatibleWithClass(classes.getId())) {
          // Skin is not compatible with this class, fallback to class's skin set or individual
          // default
          if (classes.getDefaultSkinSetId() != null) {
            SkinSet skinSet = skinSetRegistry.get(classes.getDefaultSkinSetId());
            if (skinSet != null) {
              effectiveSkinId = skinSet.getSkinId(gearSlot.getGearType());
            }
          } else {
            effectiveSkinId = gearSlot.getDefaultSkinId();
          }

          if (effectiveSkinId != null) {
            skin = skinRegistry.get(effectiveSkinId);
          } else {
            skin = null;
          }
        }

        if (skin != null) {
          item = getCustomStackItem(skin.getCustomStackId());
        }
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
      }
      ;
      lore.add("");
    }

    // Add attributes
    if (!gearSlot.getAttributes().isEmpty()) {
      lore.addAll(gearSlot.getAttributes().toLore());
    }

    // Apply name, lore, and flags
    item =
        ItemStackHelper.builder(item)
            .name(gearSlot.getDisplayName())
            .addLore(lore)
            .addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE)
            .build();

    // Make unbreakable
    item.editMeta(meta -> meta.setUnbreakable(true));

    // Write attributes to PDC for custom calculations (crit, lifesteal, damage reduction)
    gearSlot.getAttributes().writeToPDC(item);

    // If this gear is for an ability, copy PDC tags from the ability's LoadoutItem
    if (gearSlot.getAbilityType() != null && !gearSlot.getAbilityType().isEmpty()) {
      me.mortaldev.crusaders.modules.classes.trait.Trait trait =
          me.mortaldev.crusaders.modules.classes.trait.TraitRegistry.get(gearSlot.getAbilityType());
      if (trait instanceof me.mortaldev.crusaders.modules.classes.trait.Ability ability) {
        me.mortaldev.crusaders.modules.classes.LoadoutItem loadoutItem = ability.getLoadoutItem();
        if (loadoutItem != null
            && loadoutItem.getItemStack() != null
            && loadoutItem.getItemStack().hasItemMeta()) {
          // Copy all PDC tags from the ability's LoadoutItem to this gear item
          item.editMeta(
              meta -> {
                loadoutItem
                    .getItemStack()
                    .getItemMeta()
                    .getPersistentDataContainer()
                    .copyTo(meta.getPersistentDataContainer(), true);
              });
          me.mortaldev.crusaders.Main.debugLog(
              "&aCopied ability tags to gear item for: " + gearSlot.getAbilityType());
        }
      }
    }

    // Apply native Minecraft attribute modifiers
    applyNativeAttributes(item, gearSlot);

    // Apply enchantments from EnchantmentSet
    if (gearSlot.getEnchantments() != null && !gearSlot.getEnchantments().isEmpty()) {
      gearSlot.getEnchantments().applyTo(item);
    }

    // Map ARROW_KNOCKBACK attribute to Punch enchantment
    // Minecraft doesn't have a native attribute for arrow knockback, so we use the Punch
    // enchantment
    if (gearSlot.getAttributes().has(ItemAttribute.ARROW_KNOCKBACK)) {
      double arrowKnockback = gearSlot.getAttributes().get(ItemAttribute.ARROW_KNOCKBACK);
      if (arrowKnockback > 0) {
        // Punch level: 1.0x = Punch I, 2.0x = Punch II
        int punchLevel = (int) Math.round(arrowKnockback);
        if (punchLevel > 0) {
          item.addUnsafeEnchantment(Enchantment.PUNCH, punchLevel);
        }
      }
    }

    return item;
  }

  private void applyNativeAttributes(ItemStack item, GearSlot gearSlot) {
    AttributeSet attrs = gearSlot.getAttributes();
    boolean isArmor = gearSlot.getGearType().isArmor();
    EquipmentSlotGroup slotGroup =
        isArmor ? getArmorSlotGroup(gearSlot.getGearType()) : EquipmentSlotGroup.MAINHAND;

    // Use gear slot ID for unique attribute keys to prevent conflicts
    String keyPrefix = gearSlot.getId() + "_";

    // CRITICAL FIRST STEP: Clear ALL vanilla attributes by resetting the component
    // This ensures we start with a clean slate
    item.resetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);

    // Build attribute modifiers using the Paper builder API
    ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.itemAttributes();

    // DAMAGE - for weapons
    // CRITICAL: Always set damage for weapons, even if 0 or not explicitly configured
    // Note: When we set the ATTRIBUTE_MODIFIERS component, it completely replaces vanilla modifiers
    // Player base damage is 1.0, so to get 7 total damage we add +6
    // If damage is 0, we add -1 to make attacks deal 0 damage
    if (!isArmor) {
      double damage = attrs.get(ItemAttribute.DAMAGE);
      builder.addModifier(
          Attribute.ATTACK_DAMAGE,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "damage"),
              damage - 1.0,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // ATTACK_SPEED - for weapons
    // CRITICAL: Always set attack speed for weapons, even if not explicitly configured
    // Player base attack speed is 4.0, so to get 1.6 attack speed we add -2.4
    // If not set, defaults to 1.0 (very slow)
    if (!isArmor) {
      double attackSpeed = attrs.get(ItemAttribute.ATTACK_SPEED);
      builder.addModifier(
          Attribute.ATTACK_SPEED,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "attack_speed"),
              attackSpeed - 4.0,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // KNOCKBACK - for weapons
    double knockback = attrs.get(ItemAttribute.KNOCKBACK);
    if (knockback > 0 && knockback != 1.0 && !isArmor) {
      double modifier = knockback - 1.0;
      builder.addModifier(
          Attribute.ATTACK_KNOCKBACK,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "knockback"),
              modifier,
              AttributeModifier.Operation.MULTIPLY_SCALAR_1,
              slotGroup));
    }

    // HEALTH_BONUS - for armor
    double healthBonus = attrs.get(ItemAttribute.HEALTH_BONUS);
    if (healthBonus > 0) {
      builder.addModifier(
          Attribute.MAX_HEALTH,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "health_bonus"),
              healthBonus,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // KNOCKBACK_RESISTANCE - for armor
    double kbResist = attrs.get(ItemAttribute.KNOCKBACK_RESISTANCE);
    if (kbResist > 0) {
      builder.addModifier(
          Attribute.KNOCKBACK_RESISTANCE,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "knockback_resistance"),
              kbResist,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // ARMOR - for armor
    if (attrs.has(ItemAttribute.ARMOR)) {
      double armor = attrs.get(ItemAttribute.ARMOR);
      builder.addModifier(
          Attribute.ARMOR,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "armor"),
              armor,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // ARMOR_TOUGHNESS - for armor
    double armorToughness = attrs.get(ItemAttribute.ARMOR_TOUGHNESS);
    if (armorToughness > 0) {
      builder.addModifier(
          Attribute.ARMOR_TOUGHNESS,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "armor_toughness"),
              armorToughness,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // MINING_SPEED - for tools
    double miningSpeed = attrs.get(ItemAttribute.MINING_SPEED);
    if (miningSpeed > 0 && miningSpeed != 1.0) {
      double modifier = miningSpeed - 1.0;
      builder.addModifier(
          Attribute.BLOCK_BREAK_SPEED,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "mining_speed"),
              modifier,
              AttributeModifier.Operation.MULTIPLY_SCALAR_1,
              slotGroup));
    }

    // BLOCK_REACH - for tools
    double blockReach = attrs.get(ItemAttribute.BLOCK_REACH);
    if (blockReach > 0) {
      builder.addModifier(
          Attribute.BLOCK_INTERACTION_RANGE,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "block_reach"),
              blockReach,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // MOVEMENT_SPEED - for boots/armor
    double movementSpeed = attrs.get(ItemAttribute.MOVEMENT_SPEED);
    if (movementSpeed > 0 && movementSpeed != 1.0) {
      double modifier = movementSpeed - 1.0;
      builder.addModifier(
          Attribute.MOVEMENT_SPEED,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "movement_speed"),
              modifier,
              AttributeModifier.Operation.MULTIPLY_SCALAR_1,
              slotGroup));
    }

    // JUMP_STRENGTH - for boots
    double jumpStrength = attrs.get(ItemAttribute.JUMP_STRENGTH);
    if (jumpStrength > 0 && jumpStrength != 1.0) {
      double modifier = jumpStrength - 1.0;
      builder.addModifier(
          Attribute.JUMP_STRENGTH,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "jump_strength"),
              modifier,
              AttributeModifier.Operation.MULTIPLY_SCALAR_1,
              slotGroup));
    }

    // GRAVITY - for armor
    double gravity = attrs.get(ItemAttribute.GRAVITY);
    if (gravity > 0 && gravity != 1.0) {
      double modifier = gravity - 1.0;
      builder.addModifier(
          Attribute.GRAVITY,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "gravity"),
              modifier,
              AttributeModifier.Operation.MULTIPLY_SCALAR_1,
              slotGroup));
    }

    // ENTITY_REACH - for weapons
    double entityReach = attrs.get(ItemAttribute.ENTITY_REACH);
    if (entityReach > 0) {
      builder.addModifier(
          Attribute.ENTITY_INTERACTION_RANGE,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "entity_reach"),
              entityReach,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // SWEEPING_DAMAGE - for swords
    double sweepingDamage = attrs.get(ItemAttribute.SWEEPING_DAMAGE);
    if (sweepingDamage > 0) {
      builder.addModifier(
          Attribute.SWEEPING_DAMAGE_RATIO,
          new AttributeModifier(
              new NamespacedKey(Main.getInstance(), keyPrefix + "sweeping_damage"),
              sweepingDamage,
              AttributeModifier.Operation.ADD_NUMBER,
              slotGroup));
    }

    // Build and set the complete attribute list, replacing ALL vanilla attributes
    ItemAttributeModifiers modifiers = builder.build();
    item.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, modifiers);
  }

  private EquipmentSlotGroup getArmorSlotGroup(GearType gearType) {
    return switch (gearType) {
      case HELMET -> EquipmentSlotGroup.HEAD;
      case CHESTPLATE -> EquipmentSlotGroup.CHEST;
      case LEGGINGS -> EquipmentSlotGroup.LEGS;
      case BOOTS -> EquipmentSlotGroup.FEET;
      default -> EquipmentSlotGroup.ANY;
    };
  }

  public ItemStack build(GearSlot gearSlot, String skinId) {
    return build(gearSlot, skinId, (Classes) null);
  }

  public ItemStack build(GearSlot gearSlot) {
    return build(gearSlot, null, (Classes) null);
  }

  private ItemStack getCustomStackItem(String customStackId) {
    if (customStackId == null || customStackId.isEmpty()) {
      return null;
    }

    // Check if it's already namespaced
    String namespacedId =
        customStackId.contains(":") ? customStackId : ItemsAdderAPI.NAMESPACE + ":" + customStackId;

    if (!CustomStack.isInRegistry(namespacedId)) {
      return null;
    }

    return CustomStack.getInstance(namespacedId).getItemStack().clone();
  }
}

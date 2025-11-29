package me.mortaldev.crusaders.modules.gear;

import net.kyori.adventure.text.format.TextColor;

public enum ItemAttribute {
  // Offensive attributes
  DAMAGE("Damage", "⚔", 1.0, TextColor.color(0xFF5555), AttributeCategory.OFFENSIVE, "damage",
      "Base damage dealt by melee attacks"),
  ARROW_DAMAGE("Arrow Damage", "➴", 1.0, TextColor.color(0xFF5B2B), AttributeCategory.OFFENSIVE, "arrow_damage",
      "Base damage dealt by arrows"),
  ARROW_KNOCKBACK("Arrow Knockback", "💨", 1.0, TextColor.color(0x55FFFF), AttributeCategory.OFFENSIVE, "arrow_knockback",
      "Force applied to targets hit by arrows"),
  CRIT_MULTIPLIER(
      "Crit Multiplier",
      "💥",
      1.5,
      TextColor.color(0xFFAA00),
      AttributeCategory.OFFENSIVE,
      "crit_multiplier",
      "Damage multiplier when landing a critical hit"),
  ATTACK_SPEED(
      "Attack Speed",
      "⚡",
      1.0,
      TextColor.color(0xFFFF55),
      AttributeCategory.OFFENSIVE,
      "attack_speed",
      "How quickly attacks can be performed"),
  KNOCKBACK(
      "Knockback", "💨", 1.0, TextColor.color(0x55FFFF), AttributeCategory.OFFENSIVE, "knockback",
      "Force applied to targets when hit"),
  LIFESTEAL(
      "Lifesteal", "❤", 0.0, TextColor.color(0xFF55FF), AttributeCategory.OFFENSIVE, "lifesteal",
      "Percentage of damage dealt restored as health"),

  // Defensive attributes
  DAMAGE_REDUCTION(
      "Damage Reduction",
      "🛡",
      0.0,
      TextColor.color(0x5555FF),
      AttributeCategory.DEFENSIVE,
      "damage_reduction",
      "Percentage of incoming damage reduced"),
  HEALTH_BONUS(
      "Health Bonus",
      "❤",
      0.0,
      TextColor.color(0xFF5555),
      AttributeCategory.DEFENSIVE,
      "health_bonus",
      "Additional maximum health"),
  KNOCKBACK_RESISTANCE(
      "Knockback Resistance",
      "🪨",
      0.0,
      TextColor.color(0xAAAAAA),
      AttributeCategory.DEFENSIVE,
      "knockback_resistance",
      "Percentage of knockback ignored"),
  ARMOR(
      "Armor",
      "🛡",
      0.0,
      TextColor.color(0x7777FF),
      AttributeCategory.DEFENSIVE,
      "armor",
      "Reduces incoming damage based on armor points"),
  ARMOR_TOUGHNESS(
      "Armor Toughness",
      "🛡",
      0.0,
      TextColor.color(0x9999FF),
      AttributeCategory.DEFENSIVE,
      "armor_toughness",
      "Reduces armor penetration from strong attacks"),

  // Tool attributes
  MINING_SPEED(
      "Mining Speed", "⛏", 1.0, TextColor.color(0x55FF55), AttributeCategory.TOOL, "mining_speed",
      "How quickly blocks can be mined"),
  BLOCK_REACH(
      "Block Reach", "📏", 0.0, TextColor.color(0x55FFFF), AttributeCategory.TOOL, "block_reach",
      "Additional distance for placing and breaking blocks"),

  // Mobility attributes (can be used on items or globally)
  MOVEMENT_SPEED(
      "Movement Speed",
      "👟",
      1.0,
      TextColor.color(0x55FF55),
      AttributeCategory.MOBILITY,
      "movement_speed",
      "How fast the player moves"),
  JUMP_STRENGTH(
      "Jump Strength",
      "⬆",
      1.0,
      TextColor.color(0x55FFFF),
      AttributeCategory.MOBILITY,
      "jump_strength",
      "How high the player can jump"),
  GRAVITY(
      "Gravity",
      "⬇",
      1.0,
      TextColor.color(0x888888),
      AttributeCategory.MOBILITY,
      "gravity",
      "How strongly gravity affects the player"),

  // Reach attributes
  ENTITY_REACH(
      "Entity Reach",
      "🗡",
      0.0,
      TextColor.color(0xFFAA00),
      AttributeCategory.OFFENSIVE,
      "entity_reach",
      "Additional distance for attacking entities"),

  // Special attributes
  SWEEPING_DAMAGE(
      "Sweeping Damage",
      "🌀",
      0.0,
      TextColor.color(0xAA00AA),
      AttributeCategory.OFFENSIVE,
      "sweeping_damage",
      "Damage dealt to nearby enemies on sweep attacks");

  private final String displayName;
  private final String icon;
  private final double defaultValue;
  private final TextColor color;
  private final AttributeCategory category;
  private final String pdcKey;
  private final String description;

  ItemAttribute(
      String displayName,
      String icon,
      double defaultValue,
      TextColor color,
      AttributeCategory category,
      String pdcKey,
      String description) {
    this.displayName = displayName;
    this.icon = icon;
    this.defaultValue = defaultValue;
    this.color = color;
    this.category = category;
    this.pdcKey = pdcKey;
    this.description = description;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getIcon() {
    return icon;
  }

  public double getDefaultValue() {
    return defaultValue;
  }

  public TextColor getColor() {
    return color;
  }

  public AttributeCategory getCategory() {
    return category;
  }

  public String getPdcKey() {
    return pdcKey;
  }

  public String getDescription() {
    return description;
  }

  public boolean isPercentage() {
    return this == LIFESTEAL
        || this == DAMAGE_REDUCTION
        || this == KNOCKBACK_RESISTANCE;
  }

  public boolean isMultiplier() {
    return this == CRIT_MULTIPLIER
        || this == ATTACK_SPEED
        || this == KNOCKBACK
        || this == ARROW_KNOCKBACK
        || this == MINING_SPEED
        || this == MOVEMENT_SPEED
        || this == JUMP_STRENGTH
        || this == GRAVITY;
  }

  public String formatValue(double value) {
    if (isPercentage()) {
      return String.format("%.0f%%", value * 100);
    } else if (isMultiplier()) {
      return String.format("%.1fx", value);
    } else if (this == DAMAGE || this == ARROW_DAMAGE || this == HEALTH_BONUS) {
      return String.format("%.1f", value);
    } else {
      return String.format("+%.1f", value);
    }
  }

  public enum AttributeCategory {
    OFFENSIVE,
    DEFENSIVE,
    TOOL,
    MOBILITY
  }
}

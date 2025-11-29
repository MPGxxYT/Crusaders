# DataComponentTypes Guide for Paper 1.21.8+

Paper 1.21.8+ uses Minecraft's modern data component system for item customization. This guide provides examples of commonly used DataComponentTypes.

## Table of Contents
- [Hiding Tooltip Components](#hiding-tooltip-components)
- [Custom Model Data](#custom-model-data)
- [Damage and Durability](#damage-and-durability)
- [Food Properties](#food-properties)
- [Dye Color](#dye-color)
- [Firework Effects](#firework-effects)
- [Block/Entity Data](#blockentity-data)
- [Item Name (Component)](#item-name-component)
- [Rarity](#rarity)
- [Tool Properties](#tool-properties)
- [Consumable Properties](#consumable-properties)
- [Attribute Modifiers](#attribute-modifiers)
- [Max Stack Size](#max-stack-size)
- [Enchantments](#enchantments)
- [Potion Contents](#potion-contents)
- [Container Contents](#container-contents)

---

## Hiding Tooltip Components

Hide specific tooltip components from being displayed:

### Using DataComponentTypes (Common Components)

```java
// Hide specific tooltip components
ItemStack item = ItemStackHelper.builder(Material.DIAMOND_SWORD)
    .hideComponents(
        DataComponentTypes.ATTRIBUTE_MODIFIERS,  // Hide attack damage/speed
        DataComponentTypes.ENCHANTMENTS,         // Hide enchantment list
        DataComponentTypes.UNBREAKABLE          // Hide "Unbreakable" text
    )
    .build();

// Hide multiple components at once
ItemStack shulkerBox = ItemStackHelper.builder(Material.SHULKER_BOX)
    .hideComponents(
        DataComponentTypes.CONTAINER,          // Hide stored items
        DataComponentTypes.CONTAINER_LOOT      // Hide loot table info
    )
    .build();
```

### Using DataComponentTypeKeys (Registry Keys for All Components)

Some components are not available as constants in `DataComponentTypes` and must be accessed through the registry using `DataComponentTypeKeys`. This includes components like `BEES`, `BANNER_PATTERNS`, `POT_DECORATIONS`, and others.

```java
// Hide bee count and honey level from bee nest/beehive
// BEES is not in DataComponentTypes, so we use DataComponentTypeKeys
ItemStack beeNest = ItemStackHelper.builder(Material.BEE_NEST)
    .hideComponents(DataComponentTypeKeys.BEES)
    .build();

// Hide banner patterns
ItemStack banner = ItemStackHelper.builder(Material.WHITE_BANNER)
    .hideComponents(DataComponentTypeKeys.BANNER_PATTERNS)
    .build();

// Hide pot decorations from decorated pots
ItemStack pot = ItemStackHelper.builder(Material.DECORATED_POT)
    .hideComponents(DataComponentTypeKeys.POT_DECORATIONS)
    .build();

// Mix both types - use DataComponentTypeKeys for less common components
ItemStack complexItem = ItemStackHelper.builder(Material.BEE_NEST)
    .hideComponents(DataComponentTypeKeys.BEES)
    .build();
```

### Advanced: Manual TooltipDisplay Configuration

For maximum control, you can build a custom `TooltipDisplay`:

```java
// Manual configuration with full control
TooltipDisplay tooltipDisplay = TooltipDisplay.tooltipDisplay()
    .addHiddenComponents(
        DataComponentTypes.ATTRIBUTE_MODIFIERS,
        DataComponentTypes.ENCHANTMENTS
    )
    .build();

ItemStack item = ItemStackHelper.builder(Material.DIAMOND_SWORD)
    .setTooltipDisplay(tooltipDisplay)
    .build();
```

### Understanding the Difference

**DataComponentTypes vs DataComponentTypeKeys:**

- **`DataComponentTypes`**: Contains frequently-used component type constants. These are actual `DataComponentType` instances ready to use. Limited selection.
  ```java
  DataComponentTypes.ATTRIBUTE_MODIFIERS  // Direct access
  DataComponentTypes.ENCHANTMENTS         // Direct access
  ```

- **`DataComponentTypeKeys`**: Contains registry keys for ALL data components in Minecraft. These are `TypedKey<DataComponentType>` objects that reference the registry. Complete set of all components.
  ```java
  DataComponentTypeKeys.BEES              // Registry key
  DataComponentTypeKeys.BANNER_PATTERNS   // Registry key
  DataComponentTypeKeys.POT_DECORATIONS   // Registry key
  ```

When you use `hideComponents()` with `DataComponentTypeKeys`, the method automatically looks up the actual `DataComponentType` from the registry for you.

### Common Components Available in DataComponentTypes:
- `ATTRIBUTE_MODIFIERS` - Attack damage, speed, armor, etc.
- `ENCHANTMENTS` - Enchantment list
- `UNBREAKABLE` - "Unbreakable" text
- `CONTAINER` - Items stored in containers
- `TRIM` - Armor trim information
- `DYED_COLOR` - Dye color on leather armor
- `CAN_PLACE_ON` - Block placement restrictions
- `CAN_BREAK` - Block breaking restrictions
- `STORED_ENCHANTMENTS` - Enchantments on books

### Components Only in DataComponentTypeKeys:
- `BEES` - Bee count and honey level (bee nests/beehives)
- `BANNER_PATTERNS` - Banner pattern information
- `POT_DECORATIONS` - Decorated pot sherds
- `BASE_COLOR` - Base color for banners/beds
- `LOCK` - Container lock component
- `RECIPES` - Knowledge book recipes
- And many more... (see [DataComponentTypeKeys JavaDoc](https://jd.papermc.io/paper/1.21.8/io/papermc/paper/registry/keys/DataComponentTypeKeys.html))

---

## Custom Model Data

Set custom model data for resource packs:

```java
// Set custom model data
ItemStack customItem = new ItemStack(Material.STICK);
customItem.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
    CustomModelData.customModelData().id(12345).build());
```

---

## Damage and Durability

Control item damage, max durability, and unbreakable status:

```java
// Set item damage (for tools/armor)
ItemStack damagedSword = new ItemStack(Material.DIAMOND_SWORD);
damagedSword.setData(DataComponentTypes.DAMAGE, 100);

// Set max durability (overrides default)
damagedSword.setData(DataComponentTypes.MAX_DAMAGE, 2000);

// Make item unbreakable
damagedSword.setData(DataComponentTypes.UNBREAKABLE,
    Unbreakable.unbreakable(true));

// Make unbreakable and hide the tooltip
damagedSword.setData(DataComponentTypes.UNBREAKABLE,
    Unbreakable.unbreakable(false)); // false = hide tooltip
```

---

## Food Properties

Create custom food items:

```java
// Create custom food item
ItemStack customFood = new ItemStack(Material.APPLE);
customFood.setData(DataComponentTypes.FOOD,
    FoodProperties.food()
        .nutrition(10)           // Hunger restored
        .saturation(5.0f)        // Saturation value
        .canAlwaysEat(true)      // Can eat even when full
        .eatSeconds(0.5f)        // Time to consume
        .build());
```

---

## Dye Color

Color leather armor and other dyeable items:

```java
// Color leather armor (red)
ItemStack coloredArmor = new ItemStack(Material.LEATHER_CHESTPLATE);
coloredArmor.setData(DataComponentTypes.DYED_COLOR,
    DyedItemColor.dyedItemColor(Color.fromRGB(255, 0, 0), false));

// Custom RGB color with tooltip shown
coloredArmor.setData(DataComponentTypes.DYED_COLOR,
    DyedItemColor.dyedItemColor(Color.fromRGB(123, 45, 67), true));
```

---

## Firework Effects

Create custom fireworks:

```java
// Create custom firework
ItemStack firework = new ItemStack(Material.FIREWORK_ROCKET);
firework.setData(DataComponentTypes.FIREWORKS,
    Fireworks.fireworks()
        .flightDuration(2)
        .addEffect(FireworkEffect.builder()
            .with(FireworkEffect.Type.BALL_LARGE)
            .withColor(Color.RED)
            .withFade(Color.YELLOW)
            .trail(true)
            .flicker(true)
            .build())
        .build());

// Firework star (individual effect)
ItemStack fireworkStar = new ItemStack(Material.FIREWORK_STAR);
fireworkStar.setData(DataComponentTypes.FIREWORK_EXPLOSION,
    FireworkEffect.builder()
        .with(FireworkEffect.Type.CREEPER)
        .withColor(Color.GREEN)
        .build());
```

---

## Block/Entity Data

Store block state data and placement restrictions:

```java
// Store block entity data (for placed blocks like chests)
ItemStack blockItem = new ItemStack(Material.CHEST);
blockItem.setData(DataComponentTypes.BLOCK_ENTITY_DATA, customBlockData);

// Can place on restrictions (adventure mode)
blockItem.setData(DataComponentTypes.CAN_PLACE_ON,
    BlockItemDataProperties.blockItemDataProperties()
        .addBlock(Material.STONE)
        .addBlock(Material.DIRT)
        .showInTooltip(false)
        .build());

// Can break restrictions (adventure mode)
ItemStack tool = new ItemStack(Material.DIAMOND_PICKAXE);
tool.setData(DataComponentTypes.CAN_BREAK,
    BlockItemDataProperties.blockItemDataProperties()
        .addBlock(Material.STONE)
        .addBlock(Material.COBBLESTONE)
        .showInTooltip(true)
        .build());
```

---

## Item Name (Component)

Set item name using data components (alternative to ItemMeta):

```java
// Set item name using data component
ItemStack item = new ItemStack(Material.DIAMOND);
item.setData(DataComponentTypes.ITEM_NAME,
    Component.text("Special Diamond").color(NamedTextColor.AQUA));

// With formatting
item.setData(DataComponentTypes.ITEM_NAME,
    Component.text("Legendary Sword")
        .color(NamedTextColor.GOLD)
        .decoration(TextDecoration.BOLD, true));
```

---

## Rarity

Set item rarity (affects name color):

```java
// Set item rarity
ItemStack rare = new ItemStack(Material.DIAMOND);
rare.setData(DataComponentTypes.RARITY, ItemRarity.EPIC);

// Available rarities:
// - ItemRarity.COMMON (white)
// - ItemRarity.UNCOMMON (yellow)
// - ItemRarity.RARE (cyan)
// - ItemRarity.EPIC (light purple)
```

---

## Tool Properties

Customize tool mining speed and rules:

```java
// Customize tool mining rules
ItemStack customTool = new ItemStack(Material.DIAMOND_PICKAXE);
customTool.setData(DataComponentTypes.TOOL,
    Tool.tool()
        .damagePerBlock(1)           // Durability loss per block
        .defaultMiningSpeed(8.0f)     // Base mining speed
        .addRule(Material.OBSIDIAN, 10.0f, true)  // Fast obsidian mining
        .addRule(Material.STONE, 12.0f, true)
        .build());
```

---

## Consumable Properties

Make any item consumable:

```java
// Make any item consumable (drinking animation)
ItemStack potion = new ItemStack(Material.GLASS_BOTTLE);
potion.setData(DataComponentTypes.CONSUMABLE,
    Consumable.consumable()
        .consumeSeconds(1.6f)
        .animation(ConsumableAnimation.DRINK)
        .sound(org.bukkit.Sound.ENTITY_GENERIC_DRINK)
        .hasConsumeParticles(true)
        .build());

// Eating animation
ItemStack food = new ItemStack(Material.STICK);
food.setData(DataComponentTypes.CONSUMABLE,
    Consumable.consumable()
        .consumeSeconds(1.0f)
        .animation(ConsumableAnimation.EAT)
        .sound(org.bukkit.Sound.ENTITY_GENERIC_EAT)
        .hasConsumeParticles(true)
        .build());
```

---

## Attribute Modifiers

Add custom attribute modifiers:

```java
// Add custom attribute modifiers
ItemStack sword = new ItemStack(Material.STICK);
sword.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS,
    ItemAttributeModifiers.itemAttributes()
        .addModifier(Attribute.GENERIC_ATTACK_DAMAGE,
            new AttributeModifier(
                new NamespacedKey("crusaders", "bonus_damage"),
                10.0,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND))
        .addModifier(Attribute.GENERIC_ATTACK_SPEED,
            new AttributeModifier(
                new NamespacedKey("crusaders", "attack_speed"),
                2.0,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND))
        .build());

// Common attributes:
// - GENERIC_ATTACK_DAMAGE
// - GENERIC_ATTACK_SPEED
// - GENERIC_ARMOR
// - GENERIC_ARMOR_TOUGHNESS
// - GENERIC_KNOCKBACK_RESISTANCE
// - GENERIC_MOVEMENT_SPEED
// - GENERIC_MAX_HEALTH
// - GENERIC_LUCK
```

---

## Max Stack Size

Override the default stack size:

```java
// Set custom max stack size (1-99)
ItemStack item = new ItemStack(Material.SNOWBALL);
item.setData(DataComponentTypes.MAX_STACK_SIZE, 99);

// Make normally stackable item non-stackable
ItemStack singleItem = new ItemStack(Material.APPLE);
singleItem.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
```

---

## Enchantments

Manage enchantments using components:

```java
// Add enchantments using data components
ItemStack enchantedItem = new ItemStack(Material.DIAMOND_SWORD);
ItemEnchantments enchants = ItemEnchantments.itemEnchantments()
    .add(Enchantment.SHARPNESS, 5)
    .add(Enchantment.FIRE_ASPECT, 2)
    .showInTooltip(true)
    .build();
enchantedItem.setData(DataComponentTypes.ENCHANTMENTS, enchants);

// Stored enchantments (for books)
ItemStack enchantedBook = new ItemStack(Material.ENCHANTED_BOOK);
ItemEnchantments storedEnchants = ItemEnchantments.itemEnchantments()
    .add(Enchantment.PROTECTION, 4)
    .build();
enchantedBook.setData(DataComponentTypes.STORED_ENCHANTMENTS, storedEnchants);
```

---

## Potion Contents

Set potion effects and colors:

```java
// Create custom potion
ItemStack customPotion = new ItemStack(Material.POTION);
customPotion.setData(DataComponentTypes.POTION_CONTENTS,
    PotionContents.potionContents()
        .potion(PotionType.HEALING)
        .customColor(Color.fromRGB(255, 0, 255))
        .addCustomEffect(new PotionEffect(
            PotionEffectType.SPEED,
            20 * 60,  // 60 seconds
            1,        // Amplifier (level 2)
            false,    // Ambient
            true,     // Particles
            true))    // Icon
        .build());
```

---

## Container Contents

Store items inside container items:

```java
// Create a bundle with items
ItemStack bundle = new ItemStack(Material.BUNDLE);
ItemStack diamond = new ItemStack(Material.DIAMOND, 5);
ItemStack emerald = new ItemStack(Material.EMERALD, 10);

bundle.setData(DataComponentTypes.CONTAINER,
    ItemContainerContents.containerContents()
        .add(diamond)
        .add(emerald)
        .build());

// Similarly works for shulker boxes and other containers
```

---

## Additional Resources

- [Paper DataComponentTypes JavaDoc](https://jd.papermc.io/paper/1.21.8/io/papermc/paper/datacomponent/DataComponentTypes.html)
- [Minecraft Wiki - Data Components](https://minecraft.wiki/w/Data_component_format)
- [Paper Documentation](https://docs.papermc.io/)

---

## Tips

1. **Always check for null**: When getting data components, they may return null if not set
2. **Use builders**: Most data components have builder patterns for easy construction
3. **Tooltip control**: Many components support `showInTooltip()` to control visibility
4. **Combine with ItemMeta**: You can use both data components and ItemMeta together
5. **Test in-game**: Some components may behave differently depending on game mode or context

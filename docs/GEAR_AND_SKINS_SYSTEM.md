# Gear & Skins System

A custom attribute-based equipment system that separates visual appearance (skins) from functional stats (attributes).

## Overview

- **Gear Slots**: Define equipment with custom attributes (damage, crit, etc.) per class
- **Skins**: Cosmetic ItemsAdder textures that players can collect and equip
- **Attributes**: Stats stored in PDC that override vanilla Minecraft damage calculations

## Admin Usage

### Creating Gear for a Class

1. Open admin menu: `/crusader admin`
2. Navigate: Classes → Select a class → **Gear** button
3. Click **Create** and enter an ID (e.g., `warrior_sword`)
4. Select the gear type (SWORD, PICKAXE, HELMET, etc.)
5. Configure the gear slot:
   - **Display Name**: The name shown on the item
   - **Description**: Lore text (use `;;` for line breaks)
   - **Attributes**: Click to set damage, crit chance, etc.
   - **Inventory Slot**: Hotbar position (0-8) for non-armor
   - **Default Skin**: Fallback ItemsAdder skin ID

### Configuring Attributes

Click **Attributes** in the gear slot editor to see all available attributes:

#### Offensive (Weapons)
- **Damage**: Base damage per hit (in half-hearts)
- **Crit Chance**: Chance to crit (0.0 - 1.0, e.g., 0.25 = 25%)
- **Crit Multiplier**: Damage multiplier on crit (e.g., 1.5 = 150%)
- **Attack Speed**: Attack speed multiplier
- **Knockback**: Knockback force multiplier
- **Lifesteal**: Heal % of damage dealt (0.0 - 1.0)

#### Defensive (Armor)
- **Damage Reduction**: Reduce incoming damage (0.0 - 1.0, capped at 0.8)
- **Health Bonus**: Additional max health (in half-hearts)
- **Knockback Resistance**: Reduce knockback received (0.0 - 1.0)

#### Tool
- **Mining Speed**: Mining speed multiplier
- **Block Reach**: Additional block reach distance

### Example Class Setup

**Tank Class - Sword**
- Display Name: `Guardian's Blade`
- Attributes:
  - Damage: `3.0` (1.5 hearts)
  - Crit Multiplier: `1.2`
  - Knockback: `1.5`
- Default Skin: `crusaders:iron_greatsword`
- Inventory Slot: `0`

**Archer Class - Sword**
- Display Name: `Scout's Dagger`
- Attributes:
  - Damage: `2.0` (1 heart)
  - Attack Speed: `1.8`
- Default Skin: `crusaders:dagger`
- Inventory Slot: `1`

## Player Usage

### Commands

| Command | Description |
|---------|-------------|
| `/skins` | Open skin collection GUI |
| `/skins give <id>` | Give yourself a skin (testing) |
| `/skins list` | List all available skins |
| `/skins owned` | Show your owned skins |

### Equipping Skins

1. Run `/skins` to open the collection menu
2. Click a skin to equip it for that gear type
3. Click an equipped skin (glowing) to unequip

When you spawn in a match, your equipped skin will be applied to the corresponding gear type from your class.

## Adding New Skins

### 1. Create ItemsAdder Resource

In your ItemsAdder config, create the custom item:

```yaml
# plugins/ItemsAdder/contents/crusaders/configs/items.yml
items:
  flame_blade:
    display_name: "Flame Blade"
    resource:
      material: WOODEN_SWORD
      generate: true
      textures:
        - item/flame_blade.png
```

### 2. Register in SkinRegistry

Edit `SkinRegistry.java` and add to `registerDefaults()`:

```java
register(new Skin(
    "flame_blade",           // Skin ID
    "Flame Blade",           // Display name
    GearType.SWORD,          // Gear type
    "crusaders:flame_blade"  // ItemsAdder namespaced ID
));
```

### 3. Give to Players

Players can receive skins via:
- Admin command: `/skins give flame_blade`
- Shop purchase (implement in your shop system)
- Achievement rewards
- Match rewards

## Technical Details

### How Attributes Work

1. **On Spawn**: `GearBuilder` creates an ItemStack with:
   - Visual from player's equipped skin (or default)
   - Attributes written to PersistentDataContainer
   - Auto-generated lore showing stats

2. **On Attack**: `AttributeListener` intercepts damage:
   - Reads attacker's weapon attributes from PDC
   - Calculates damage with crit chance/multiplier
   - Applies lifesteal healing
   - Reads defender's armor for damage reduction
   - Sets final damage on the event

### Data Storage

- **Player skins**: Stored in `Profile.skinData` (JSON)
  - `ownedSkinIds`: Set of skin IDs the player owns
  - `equippedSkins`: Map of GearType → equipped skin ID

- **Class gear**: Stored in `Classes.gear` (JSON)
  - List of `GearSlot` objects with attributes

### File Locations

```
modules/gear/
├── GearType.java         # Equipment type enum
├── ItemAttribute.java    # Attribute definitions
├── AttributeSet.java     # Attribute storage + PDC
├── GearSlot.java         # Gear slot data class
└── GearBuilder.java      # Builds final ItemStack

modules/skins/
├── Skin.java             # Skin data class
├── SkinRegistry.java     # Available skins registry
└── PlayerSkinData.java   # Player ownership data

menus/gear/
├── GearListMenu.java         # List gear slots
├── GearTypeSelectMenu.java   # Select type on create
├── GearSlotManageMenu.java   # Edit gear slot
└── AttributeEditMenu.java    # Edit attributes

menus/skins/
├── SkinCollectionMenu.java   # Player's skin collection
└── SkinSelectMenu.java       # Select skin by type

listeners/
└── AttributeListener.java    # Combat calculations
```

## Migration Notes

The old `LoadoutItem` system still works alongside gear slots. Classes can have both:
- **Gear slots**: For items with custom attributes (weapons, armor, tools)
- **Loadout items**: For misc items (blocks, food, consumables)

Gear slots are processed first, then legacy loadout items.

## Extending the System

### Adding New Attributes

1. Add to `ItemAttribute.java` enum
2. Update `AttributeListener` to handle the new attribute
3. Update `AttributeEditMenu.isAttributeValidForGear()` if needed

### Adding New Gear Types

1. Add to `GearType.java` enum with base material and armor slot
2. Register skins for the new type in `SkinRegistry`

### Custom Skin Unlock Logic

Modify `PlayerSkinData` or create a `SkinUnlockManager` to handle:
- Shop purchases
- Achievement unlocks
- Level rewards
- Event drops

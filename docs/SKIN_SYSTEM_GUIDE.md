# Skin Set System Guide

## Overview

The skin system now supports **class-specific skin sets** to maintain visual class recognition while allowing cosmetic customization.

## Key Concepts

### 1. **Skin** (Individual Piece)
- Each skin represents a single armor piece or weapon
- Now has a `classId` field for class restrictions
- `classId = null` means universal (usable by any class)
- Example: `demon_knight_helmet` (only for Knight class)

### 2. **SkinSet** (Complete Collection)
- Represents a themed collection of 4 armor pieces for ONE class
- Contains mappings: `GearType -> skinId`
- Example: "Demon Warrior Set" for Knight class
- Players must own all 4 pieces to equip the set

### 3. **PlayerSkinData** (Player Progress)
- Tracks which skins a player owns
- Tracks which skins are currently equipped per gear slot
- New methods for set ownership and completion tracking

## Creating a Skin Set

### Step 1: Create Individual Skins
```json
// demon_knight_helmet.json
{
  "id": "demon_knight_helmet",
  "displayName": "Demon Knight Helmet",
  "gearType": "HELMET",
  "customStackId": "demon_knight_helmet",
  "rarity": "LEGENDARY",
  "classId": "knight"
}

// demon_knight_chestplate.json
{
  "id": "demon_knight_chestplate",
  "displayName": "Demon Knight Chestplate",
  "gearType": "CHESTPLATE",
  "customStackId": "demon_knight_chestplate",
  "rarity": "LEGENDARY",
  "classId": "knight"
}
// ... (leggings and boots)
```

### Step 2: Create the Skin Set
```json
// demon_knight_set.json
{
  "id": "demon_knight_set",
  "displayName": "Demon Warrior",
  "description": "Armor forged in the depths of the Nether",
  "classId": "knight",
  "rarity": "LEGENDARY",
  "pieces": {
    "HELMET": "demon_knight_helmet",
    "CHESTPLATE": "demon_knight_chestplate",
    "LEGGINGS": "demon_knight_leggings",
    "BOOTS": "demon_knight_boots"
  }
}
```

### Step 3: Create ItemsAdder Custom Items
For each skin, create the corresponding ItemsAdder item definition with the visual model.

## Using the System

### Check if Player Owns a Set
```java
PlayerSkinData skinData = profile.getSkinData();

// Check full set ownership
boolean hasSet = skinData.ownsSet("demon_knight_set");

// Check partial ownership (3/4 pieces)
int pieceCount = skinData.getSetPieceCount("demon_knight_set");
// Returns: 3
```

### Equip a Complete Set
```java
// Only works if player owns all 4 pieces
skinData.equipSet("demon_knight_set");
```

### Get Available Sets for a Class
```java
// Get all sets the player owns for the "knight" class
List<SkinSet> knightSets = skinData.getOwnedSetsByClass("knight");
```

### Class Validation
When gear is built, the system automatically validates skin compatibility:
```java
// If player tries to use "demon_knight_helmet" on an "archer" class,
// it will automatically fallback to the default skin
ItemStack item = GearBuilder.build(gearSlot, skinId, classes.getId());
```

## Design Philosophy

### Visual Recognition
- Each class maintains a consistent **silhouette** across all skin sets
- Knights: Always bulky, heavy armor
- Archers: Always light, hooded/masked
- Mages: Always robed
- Color/texture can vary, but shape stays recognizable

### Progression System
- Players collect individual pieces (1/4, 2/4, 3/4, 4/4)
- Can only equip when they have the complete set
- Creates clear progression goals
- Sets can be earned, purchased, or rewarded

### Example Set Design Strategy

**Knight Sets:**
- Default Set: Classic medieval knight
- Demon Set: Red, horned, fiery
- Ice Set: Blue crystals, frost
- All maintain heavy armor silhouette

**Archer Sets:**
- Default Set: Forest ranger
- Demon Set: Red leather, devilish hood
- Ice Set: Blue-white fur, frozen hood
- All maintain light, hooded silhouette

## Registry Files

Skins are saved to: `plugins/Crusaders/skins/`
Skin sets are saved to: `plugins/Crusaders/skinsets/`

## API Reference

### Skin Class
- `getClassId()` - Returns the class restriction (null = universal)
- `isUniversal()` - True if no class restriction
- `isCompatibleWithClass(String classId)` - Check if skin works for a class

### SkinSet Class
- `getPieces()` - Get all armor pieces in the set
- `getSkinId(GearType)` - Get specific piece skin ID
- `hasAllArmorPieces()` - Check if set is complete (4/4)
- `getPieceCount()` - Count how many pieces exist

### PlayerSkinData Methods
- `ownsSet(String setId)` - Check full set ownership
- `getSetPieceCount(String setId)` - Count owned pieces
- `equipSet(String setId)` - Equip all pieces (if owned)
- `getOwnedSetsByClass(String classId)` - Filter sets by class

## Migration Notes

- Old universal skins still work (classId = null)
- Existing code using `GearBuilder.build(gearSlot)` still works (no validation)
- New code should use `GearBuilder.build(gearSlot, skinId, classId)` for validation

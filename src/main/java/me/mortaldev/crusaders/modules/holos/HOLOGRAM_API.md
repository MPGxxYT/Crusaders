# Hologram API Documentation

A comprehensive hologram system for Minecraft plugins supporting ItemsAdder font images, interactive buttons, per-player visibility, auto-updating content, and persistence.

---

## Table of Contents

1. [Quick Start](#quick-start)
2. [Core Concepts](#core-concepts)
3. [HoloAPI Builder](#holoapi-builder)
4. [Content Types](#content-types)
5. [Rows and Layout](#rows-and-layout)
6. [Interactive Buttons](#interactive-buttons)
7. [Auto-Updating Holograms](#auto-updating-holograms)
8. [Per-Player Holograms](#per-player-holograms)
9. [Persistence](#persistence)
10. [Managing Holograms](#managing-holograms)
11. [Advanced Usage](#advanced-usage)
12. [Test Commands](#test-commands)
13. [Architecture Overview](#architecture-overview)

---

## Quick Start

### Basic Text Hologram

```java
HoloAPI.create("my-hologram")
    .at(location)
    .addText("&6Hello World!")
    .spawn();
```

### Hologram with Image

```java
HoloAPI.create("icon-holo")
    .at(location)
    .addImage("my_icon")  // ItemsAdder font image key
    .scale(2.0f)
    .spawn();
```

### Interactive Hologram

```java
HoloAPI.create("clickable")
    .at(location)
    .addText("&eClick below:")
    .addButton("btn", "&a[Click Me]", player -> {
        player.sendMessage("You clicked!");
    })
    .spawn();
```

### Despawn

```java
HoloAPI.despawn("my-hologram");
// or
HoloAPI.despawnAll();
```

---

## Core Concepts

### Hologram Structure

A hologram consists of:
- **ID** - Unique identifier for management
- **Location** - Where it spawns in the world
- **Rows** - Content lines (text, images, buttons)
- **Properties** - Scale, billboard mode, persistence, visibility

### Component Hierarchy

```
Hologram
├── HologramRow[]
│   └── HologramElement[]
│       ├── HologramLineElement (text/image)
│       └── HologramButtonElement (clickable)
```

### Transient vs Persistent

- **Transient** (default): Exists only in memory, despawns on server reload/restart
- **Persistent**: Saved to disk, automatically restored on server start

---

## HoloAPI Builder

The `HoloAPI` class provides a fluent builder for creating holograms.

### Creating a Builder

```java
HoloAPI.Builder builder = HoloAPI.create("unique-id");
```

### Builder Methods

#### Location & Display

| Method | Description |
|--------|-------------|
| `.at(Location)` | Set spawn location |
| `.scale(float)` | Set display scale (default: 1.0) |
| `.billboard(Billboard)` | Set rotation mode: `VERTICAL`, `HORIZONTAL`, `CENTER`, `FIXED` |

```java
HoloAPI.create("example")
    .at(location)
    .scale(1.5f)
    .billboard(Display.Billboard.CENTER)
    .spawn();
```

#### Content Addition

| Method | Description |
|--------|-------------|
| `.addText(String)` | Add a text row (supports `&` color codes) |
| `.addImage(String)` | Add a font image row (ItemsAdder key) |
| `.addRow(HologramRow)` | Add a pre-built row |
| `.addRow(Consumer<RowBuilder>)` | Build a row inline |
| `.addEmptyRow()` | Add a blank line |
| `.addButton(id, text, onClick)` | Add a text button as its own row |
| `.addButtonImage(id, imageKey, onClick)` | Add an image button as its own row |

#### Behavior

| Method | Description |
|--------|-------------|
| `.persistent(boolean)` | Enable persistence to disk |
| `.perPlayer(boolean)` | Enable per-player mode |
| `.visibleTo(Player...)` | Set specific viewers |
| `.visibleTo(Set<UUID>)` | Set viewers by UUID |
| `.updateEvery(ticks, Consumer)` | Set auto-update interval and handler |

#### Finalizing

| Method | Description |
|--------|-------------|
| `.build()` | Create hologram without spawning |
| `.spawn()` | Create and spawn hologram |

---

## Content Types

### Text Lines

Support Minecraft color codes (`&` or `§`):

```java
.addText("&6&lGold Bold Title")
.addText("&7Gray description")
.addText("&cRed &a-> &bBlue")
```

### Font Images (ItemsAdder)

Use your ItemsAdder font image keys (without namespace):

```java
.addImage("coin_icon")      // crusaders:coin_icon
.addImage("health_bar")     // crusaders:health_bar
.addImage("custom_emoji")   // crusaders:custom_emoji
```

The namespace is automatically prepended from `ItemsAdderAPI.NAMESPACE`.

### Mixed Content

Combine text and images in a single row:

```java
.addRow(row -> row
    .image("coin_icon")
    .text(" &6500 ")
    .image("gem_icon")
    .text(" &b100")
)
```

---

## Rows and Layout

### Simple Rows

```java
// Single text line
.addText("&aSimple text")

// Single image
.addImage("my_icon")

// Empty line for spacing
.addEmptyRow()
```

### Complex Rows with RowBuilder

Use the `RowBuilder` for rows with multiple elements:

```java
.addRow(row -> row
    .text("&7[")
    .image("star_icon")
    .text("&7] &6Player Stats")
)
```

#### RowBuilder Methods

| Method | Description |
|--------|-------------|
| `.text(String)` | Add text content |
| `.image(String)` | Add font image |
| `.button(id, text, onClick)` | Add text button |
| `.buttonImage(id, imageKey, onClick)` | Add image button |
| `.space(int)` | Add spacing (number of spaces) |

### Row Spacing Example

```java
HoloAPI.create("spaced-menu")
    .at(location)
    .addText("&6&lMenu Title")
    .addEmptyRow()
    .addRow(row -> row
        .button("opt1", "&aOption 1", p -> {})
        .space(3)
        .button("opt2", "&bOption 2", p -> {})
    )
    .addEmptyRow()
    .addButton("close", "&c[Close]", p -> HoloAPI.despawn("spaced-menu"))
    .spawn();
```

---

## Interactive Buttons

Buttons are clickable elements that trigger actions when players right-click them.

### Basic Text Button

```java
.addButton("button-id", "&a[Click]", player -> {
    player.sendMessage("Clicked!");
})
```

### Image Button

```java
.addButtonImage("icon-btn", "checkmark", player -> {
    player.sendMessage("Confirmed!");
})
```

### Inline Buttons

Multiple buttons on the same row:

```java
.addRow(row -> row
    .buttonImage("prev", "arrow_left", p -> previousPage())
    .space(2)
    .text("&7Page 1/5")
    .space(2)
    .buttonImage("next", "arrow_right", p -> nextPage())
)
```

### Custom Hitbox Size

By default, button hitboxes are auto-calculated. Override manually:

```java
HologramButton button = HologramButton.builder("custom")
    .text("&aClick")
    .hitbox(0.5f, 0.3f)  // width, height in blocks
    .onClick(player -> {})
    .build();

// Use in row
.addRow(row -> row.button(button))
```

### Updating Button Content

```java
Hologram holo = HoloAPI.get("my-menu");
HologramButton btn = holo.getButton("toggle");

// Change from text to image
btn.setContent(HologramLine.fontImage("enabled_icon"));

// Or update text
btn.setContent(HologramLine.text("&cDisabled"));

// Apply changes
HologramManager.getInstance().refresh(holo);
```

---

## Auto-Updating Holograms

Create holograms that update automatically at intervals.

### Timer Example

```java
AtomicInteger seconds = new AtomicInteger(0);

HoloAPI.create("timer")
    .at(location)
    .addText("&e&lTimer")
    .addText("&f0:00")
    .updateEvery(20, holo -> {  // Every 20 ticks (1 second)
        int secs = seconds.incrementAndGet();
        int mins = secs / 60;
        int remaining = secs % 60;
        holo.setRow(1, String.format("&f%d:%02d", mins, remaining));
    })
    .spawn();
```

### Dynamic Content Example

```java
HoloAPI.create("player-count")
    .at(location)
    .addText("&6Online Players")
    .addText("&f0")
    .updateEvery(100, holo -> {  // Every 5 seconds
        int count = Bukkit.getOnlinePlayers().size();
        holo.setRow(1, "&f" + count);
    })
    .spawn();
```

### Animated Icons

```java
AtomicInteger frame = new AtomicInteger(0);

HoloAPI.create("animated")
    .at(location)
    .addImage("anim_frame_0")
    .updateEvery(5, holo -> {  // Every 5 ticks
        int f = frame.incrementAndGet() % 8;
        holo.getRow(0).getElements().get(0); // Get the element
        // Update using HologramRow methods
        HologramRow newRow = HologramRow.image("anim_frame_" + f);
        holo.setRow(0, newRow);
    })
    .spawn();
```

### Stopping Updates

```java
// Stop update task
HologramManager.getInstance().stopUpdateTask("timer");

// Or clear from hologram
Hologram holo = HoloAPI.get("timer");
holo.clearUpdateTask();
HologramManager.getInstance().refresh(holo);
```

---

## Per-Player Holograms

Show different content to different players using packet-based rendering.

### Basic Per-Player

```java
HoloAPI.create("personal-stats")
    .at(location)
    .perPlayer(true)
    .visibleTo(player)
    .addText("&6Your Stats")
    .addText("&7Kills: " + getKills(player))
    .spawn();
```

### Visibility Control

```java
// Create visible to specific players
HoloAPI.create("team-info")
    .at(location)
    .visibleTo(player1, player2, player3)
    .addText("&aTeam Info")
    .spawn();

// Or use UUIDs
Set<UUID> teamMembers = getTeamMemberUUIDs();
HoloAPI.create("team-info")
    .at(location)
    .visibleTo(teamMembers)
    .addText("&aTeam Info")
    .spawn();
```

### Managing Visibility After Creation

```java
Hologram holo = HoloAPI.get("my-holo");
HologramManager manager = HologramManager.getInstance();

// Show to a player
manager.showToPlayer(holo, newPlayer);

// Hide from a player
manager.hideFromPlayer(holo, leavingPlayer);

// Or modify directly
holo.addViewer(player.getUniqueId());
holo.removeViewer(player.getUniqueId());
manager.refresh(holo);
```

### Per-Player Content Overrides

Show completely different content to specific players:

```java
Hologram holo = HoloAPI.get("leaderboard");

// Create custom content for a player
List<HologramRow> personalView = new ArrayList<>();
personalView.add(HologramRow.text("&6&lYour Rank: #" + getRank(player)));
personalView.add(HologramRow.text("&7Score: " + getScore(player)));

holo.setPlayerContent(player.getUniqueId(), personalView);
HologramManager.getInstance().updateForPlayer(holo, player);
```

---

## Persistence

Persistent holograms survive server restarts and are automatically restored.

### Creating Persistent Hologram

```java
HoloAPI.create("spawn-marker")
    .at(spawnLocation)
    .addImage("spawn_icon")
    .addText("&bSpawn Point")
    .persistent(true)
    .spawn();
```

### Storage Location

Persistent holograms are saved as JSON files in:
```
plugins/Crusaders/holograms/<id>.json
```

### Important Notes

- **Transient fields are not saved**: Update consumers, click handlers, entity UUIDs
- **Buttons lose onClick handlers**: Re-register them on server start if needed
- **Per-player overrides are not saved**: Only the base hologram is persisted

### Re-registering Button Handlers

For persistent interactive holograms, re-register handlers after server start:

```java
// In your plugin's onEnable or after HologramManager.respawnPersistent()
Hologram holo = HoloAPI.get("persistent-menu");
if (holo != null) {
    HologramButton btn = holo.getButton("action");
    if (btn != null) {
        btn.setOnClick(player -> {
            // Your handler logic
        });
    }
}
```

---

## Managing Holograms

### Retrieving Holograms

```java
// By ID
Hologram holo = HoloAPI.get("my-holo");

// Through manager
Optional<Hologram> optional = HologramManager.getInstance().get("my-holo");

// Get all active
Collection<Hologram> active = HologramManager.getInstance().getAllActive();

// Get all (including inactive persistent)
Collection<Hologram> all = HologramManager.getInstance().getAll();
```

### Updating Content

```java
Hologram holo = HoloAPI.get("my-holo");

// Update a row
holo.setRow(0, "&cNew Title");
holo.setRow(1, HologramRow.image("new_icon"));

// Add rows
holo.addRow("&7New line");

// Remove rows
holo.removeRow(2);

// Clear all
holo.clearRows();

// Apply changes
HologramManager.getInstance().refresh(holo);
```

### Modifying Properties

```java
Hologram holo = HoloAPI.get("my-holo");

holo.setScale(2.0f);
holo.setBillboard(Display.Billboard.CENTER);
holo.setLocation(newLocation);

HologramManager.getInstance().refresh(holo);
```

### Despawning

```java
// Single hologram
HoloAPI.despawn("my-holo");

// All holograms
HoloAPI.despawnAll();

// Through manager
HologramManager.getInstance().despawn("my-holo");
```

### Checking Existence

```java
if (HoloAPI.get("my-holo") != null) {
    // Hologram exists
}

// Or
if (HologramManager.getInstance().containsID("my-holo")) {
    // Hologram exists in manager
}
```

---

## Advanced Usage

### Building Without Spawning

```java
Hologram holo = HoloAPI.create("deferred")
    .at(location)
    .addText("&7Deferred spawn")
    .build();

// Spawn later
HologramManager.getInstance().spawn(holo);
```

### Manual Row Construction

```java
HologramRow row = new HologramRow();
row.addText("&6Gold: ");
row.addImage("coin_icon");
row.addText(" &f500");
row.addSpace(3);
row.addButton("shop", "&a[Shop]", p -> openShop(p));

HoloAPI.create("inventory")
    .at(location)
    .addRow(row)
    .spawn();
```

### Custom HologramLine

```java
// Text with explicit type
HologramLine line = HologramLine.text("&aColored text");

// Font image
HologramLine icon = HologramLine.fontImage("my_icon");

// From Adventure Component
Component component = Component.text("Fancy")
    .color(NamedTextColor.GOLD)
    .decorate(TextDecoration.BOLD);
HologramLine fancy = HologramLine.component(component);
```

### Button Builder

```java
HologramButton button = HologramButton.builder("advanced-btn")
    .text("&c[Delete]")
    .hitbox(0.8f, 0.4f)
    .onClick(player -> {
        if (player.hasPermission("admin")) {
            deleteItem();
        } else {
            player.sendMessage("&cNo permission!");
        }
    })
    .build();
```

### Getting Button by Interaction Entity

```java
// In an event handler
@EventHandler
public void onInteract(PlayerInteractAtEntityEvent event) {
    UUID interactionUUID = event.getRightClicked().getUniqueId();

    HologramManager.getInstance()
        .getButtonByInteraction(interactionUUID)
        .ifPresent(button -> {
            // Handle click
            button.click(event.getPlayer());
        });
}
```

### Width Estimation

The system estimates element widths for button hitbox positioning:

```java
HologramLine line = HologramLine.text("Hello");
float width = line.getEstimatedWidth(1.0f); // At scale 1.0

HologramRow row = HologramRow.text("Example");
float totalWidth = row.getTotalWidth(1.0f);

// Get offsets for each element
List<Float> offsets = row.calculateElementOffsets(1.0f);
```

---

## Test Commands

The following test commands are available (requires `crusaders.admin` permission):

| Command | Description |
|---------|-------------|
| `/test holoapi <id>` | Spawn a basic hologram with a button |
| `/test holoimage <id> <imageKey> <scale>` | Spawn an image hologram |
| `/test holotimer <id>` | Spawn an auto-updating timer |
| `/test holomenu <id>` | Spawn an interactive menu with pagination |
| `/test holodespawn <id>` | Despawn a hologram by ID |
| `/test holodespawnall` | Despawn all holograms |
| `/test hololist` | List all active holograms |

### Usage Examples

```
/test holoapi welcome
/test holoimage logo my_logo 2.5
/test holotimer match-timer
/test holomenu settings
/test holodespawn welcome
/test hololist
```

---

## Architecture Overview

### Class Diagram

```
HoloAPI (Static factory & builder)
    └── Builder (Fluent API)
        └── RowBuilder (Row construction)

HologramManager extends CRUDManager<Hologram>
    ├── Spawn/despawn management
    ├── Update task scheduling
    ├── Per-player packet handling
    └── Button interaction tracking

Hologram implements CRUD.Identifiable
    ├── List<HologramRow> rows
    ├── Display properties
    ├── Visibility settings
    └── Update consumer

HologramRow
    └── List<HologramElement> elements

HologramElement (interface)
    ├── HologramLineElement
    │   └── HologramLine (TEXT, FONT_IMAGE, COMPONENT)
    └── HologramButtonElement
        └── HologramButton (clickable with Interaction entity)

HologramCRUD extends CRUD<Hologram>
    └── JSON persistence

HologramListener implements Listener
    ├── PlayerInteractAtEntityEvent (button clicks)
    ├── PlayerJoinEvent / PlayerQuitEvent
    └── ChunkLoadEvent / ChunkUnloadEvent
```

### Entity Structure

When spawned, a hologram creates:
- **1 TextDisplay entity** - Renders all text/images
- **N Interaction entities** - One per button for click detection

Per-player holograms use packets instead of real entities for the TextDisplay.

### Lifecycle

1. **Build** - Create `Hologram` object with `HoloAPI.create().build()`
2. **Spawn** - `HologramManager.spawn()` creates entities
3. **Update** - Modify properties, call `HologramManager.refresh()`
4. **Despawn** - `HologramManager.despawn()` removes entities

### Persistence Flow

```
Server Start:
1. CRUDRegistry loads HologramManager
2. HologramManager loads all Hologram JSON files
3. Main.onEnable calls HologramManager.respawnPersistent()
4. Persistent holograms are spawned

Server Stop:
1. Main.onDisable calls HologramManager.despawnAll()
2. Entities are removed (data already saved)
```

---

## Best Practices

1. **Use unique IDs** - Each hologram must have a unique identifier
2. **Clean up** - Despawn holograms when no longer needed
3. **Avoid excessive updates** - Keep `updateEvery` intervals reasonable (20+ ticks)
4. **Re-register handlers** - For persistent holograms, re-register click handlers on server start
5. **Test hitboxes** - Inline buttons may need manual hitbox adjustment for accuracy
6. **Minimize per-player holograms** - They use more resources (packets per player)

---

## Troubleshooting

### Hologram not appearing
- Check location is in a loaded chunk
- Verify world is not null
- Check for errors in console

### Buttons not clickable
- Ensure you're right-clicking, not left-clicking
- Check if Interaction entity spawned (visible in F3+B hitboxes)
- Verify button has an onClick handler set

### Per-player hologram not showing
- Player must be in the visibility list
- Call `showToPlayer()` after player joins
- Check for packet errors in console

### Updates not working
- Ensure `updateEvery()` was called in builder
- Verify update interval > 0
- Check that `refresh()` is called after manual changes

### Font images showing as [Missing: ...]
- Verify ItemsAdder font image exists
- Check the image key is correct (without namespace)
- Ensure ItemsAdder is fully loaded before spawning

---

## Dependencies

- **ProtocolLib** - Required for per-player packet handling
- **ItemsAdder** - Required for font image support
- **AbstractCRUD** - Used for persistence management

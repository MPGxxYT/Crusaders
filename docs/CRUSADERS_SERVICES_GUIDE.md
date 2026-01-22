# CrusadersServices Complete Guide

## What Is It?

`CrusadersServices` is a **dynamic service registry** that provides dependency injection without constructor chains.

**Think of it like a toolbox**: Instead of carrying every tool individually, you carry one toolbox and take out what you need.

---

## Key Features

### ✅ Thread-Safe
Uses `ConcurrentHashMap` - safe for concurrent access from multiple threads.

### ✅ Type-Safe
Generics ensure compile-time type safety:
```java
ProfileManager pm = services.require(ProfileManager.class); // ✅ Correct type
```

### ✅ Lazy Loading
Create expensive services only when needed:
```java
services.registerLazy(ExpensiveService.class, () -> new ExpensiveService());
```

### ✅ Better Error Messages
When a service is missing, see what IS registered:
```
No service registered for type: GearBuilder
Registered services: ProfileManager, SkinRegistry, MapManager
```

### ✅ Interface Registration
Register by interface for loose coupling:
```java
services.register(IProfileManager.class, profileManager);
ProfileManager pm = services.require(IProfileManager.class);
```

### ✅ Validation
Fail-fast if required services are missing:
```java
services.validateRequired(ProfileManager.class, GearBuilder.class);
```

### ✅ Convenience Methods
Shorthand for frequently used services:
```java
services.profiles().update(profile);  // Instead of require(ProfileManager.class)
```

---

## Setup (One Time)

### In Main.java

```java
public final class Main extends JavaPlugin {
  private CrusadersServices services;

  @Override
  public void onEnable() {
    instance = this;

    // ... existing setup ...

    instantiateCrudManagers();
    registerOtherManagers();
    registerServices();  // ← NEW!

    // ... rest of onEnable
  }

  private void registerServices() {
    services = new CrusadersServices();

    // Create services that need dependencies
    GearBuilder gearBuilder = new GearBuilder(skinSetRegistry, skinRegistry);

    // Register with method chaining
    services
        .register(ProfileManager.class, profileManager)
        .register(MapManager.class, mapManager)
        .register(TemplateManager.class, templateManager)
        .register(SkinRegistry.class, skinRegistry)
        .register(SkinSetRegistry.class, skinSetRegistry)
        .register(SpawnManager.class, spawnManager)
        .register(LobbyManager.class, lobbyManager)
        .register(SidebarManager.class, sidebarManager)
        .register(RejoinManager.class, rejoinManager)
        .register(MessageManager.class, messageManager)
        .register(GearBuilder.class, gearBuilder)
        .register(GUIManager.class, guiManager);

    // Validate critical services are registered
    services.validateRequired(
        ProfileManager.class,
        GearBuilder.class,
        SkinRegistry.class
    );

    getLogger().info("Registered " + services.size() + " services");
  }

  public CrusadersServices getServices() {
    return services;
  }

  @Override
  public void onDisable() {
    // Optional: Clear services on shutdown
    if (services != null) {
      services.clear();
    }
  }
}
```

---

## Basic Usage Patterns

### Pattern 1: Get and Use (Most Common)

```java
CrusadersServices services = Main.getInstance().getServices();
GearBuilder builder = services.require(GearBuilder.class);
ItemStack item = builder.build(slot, skinId, playerClass);
```

### Pattern 2: Convenience Methods (Preferred)

```java
CrusadersServices services = Main.getInstance().getServices();
ProfileManager profiles = services.profiles(); // ✅ Shorter!
SkinRegistry skins = services.skins();
GearBuilder builder = services.gearBuilder();
```

### Pattern 3: One-Liner

```java
// For quick one-off uses
ItemStack item = Main.getInstance()
    .getServices()
    .gearBuilder()
    .build(slot, skinId, playerClass);
```

### Pattern 4: Cache Locally

```java
public void someMethod() {
  // Cache service reference for multiple uses
  GearBuilder builder = Main.getInstance().getServices().gearBuilder();

  ItemStack helmet = builder.build(helmetSlot, skinId, playerClass);
  ItemStack chestplate = builder.build(chestSlot, skinId, playerClass);
  ItemStack leggings = builder.build(leggingsSlot, skinId, playerClass);
  ItemStack boots = builder.build(bootsSlot, skinId, playerClass);
}
```

---

## Real-World Examples

### Example 1: GearTypeSelectMenu (Your Current Problem)

**Before (doesn't work):**
```java
public class GearTypeSelectMenu extends InventoryGUI {
  private final MenuData menuData;
  private final Classes classes;
  // ❌ Problem: How do I get GearBuilder? It needs SkinRegistry + SkinSetRegistry!

  public GearTypeSelectMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  private InventoryButton createTypeButton(GearType type) {
    return new InventoryButton()
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          // ❌ Can't create GearBuilder - needs dependencies!
          String id = GearBuilder.generateUniqueId(type, classes);
          // ...
        });
  }
}
```

**After (works perfectly):**
```java
public class GearTypeSelectMenu extends InventoryGUI {
  private final MenuData menuData;
  private final Classes classes;
  // ✅ No extra dependencies needed!

  public GearTypeSelectMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  private InventoryButton createTypeButton(GearType type) {
    return new InventoryButton()
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          // ✅ Get services when needed
          CrusadersServices services = Main.getInstance().getServices();
          GearBuilder gearBuilder = services.gearBuilder();

          // Use it
          String id = gearBuilder.generateUniqueId(type, classes);
          GearSlot newSlot = GearSlot.create(id, type);
          classes.addGearSlot(newSlot);

          // Get another service
          ClassesManager classesManager = services.require(ClassesManager.class);
          classesManager.update(classes);

          // Open next menu
          GUIManager.getInstance()
              .openGUI(new GearSlotManageMenu(menuData, classes, newSlot), player);
        });
  }
}
```

**Key changes:**
- ✅ Constructor stays simple (just menuData and classes)
- ✅ Get GearBuilder when you need it
- ✅ No dependency propagation up the chain

---

### Example 2: Commands

```java
@CommandAlias("gear")
public class GearCommand extends BaseCommand {

  @Subcommand("give")
  @CommandCompletion("@players @classes")
  public void giveGear(CommandSender sender, OnlinePlayer target, String classId) {
    CrusadersServices services = Main.getInstance().getServices();

    // Get multiple services
    ClassesManager classesManager = services.require(ClassesManager.class);
    GearBuilder builder = services.gearBuilder();
    ProfileManager profiles = services.profiles();

    // Use them
    Optional<Classes> classOpt = classesManager.getByID(classId);
    if (classOpt.isEmpty()) {
      sender.sendMessage("Class not found: " + classId);
      return;
    }

    Classes playerClass = classOpt.get();
    Profile profile = profiles.getByIDCreate(target.getPlayer().getUniqueId().toString());

    // Give all gear for this class
    for (GearSlot slot : playerClass.getGear()) {
      String skinId = profile.getSkinData().getEquippedSkinId(slot.getGearType());
      ItemStack item = builder.build(slot, skinId, playerClass);
      target.getPlayer().getInventory().addItem(item);
    }

    sender.sendMessage("Gave gear to " + target.getPlayer().getName());
  }
}
```

---

### Example 3: Event Listeners

```java
public class PlayerJoinListener implements Listener {

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    Player player = event.getPlayer();
    CrusadersServices services = Main.getInstance().getServices();

    // Get services
    ProfileManager profiles = services.profiles();
    SpawnManager spawn = services.spawn();
    LobbyManager lobbies = services.lobbies();

    // Use them
    Profile profile = profiles.getByIDCreate(player.getUniqueId().toString());

    // Check if player was in a lobby
    Lobby lobby = lobbies.getLobbyByPlayer(player);
    if (lobby != null) {
      // Rejoin lobby
      lobby.rejoin(player, profile.getLastTeam());
    } else {
      // Teleport to spawn
      spawn.teleportSpawn(player);
    }
  }
}
```

---

### Example 4: Match Components

```java
public class TeamComponent implements IMatchComponent {

  @Override
  public void initialize(MatchContext context) {
    CrusadersServices services = Main.getInstance().getServices();

    // Get services
    ProfileManager profiles = services.profiles();
    GearBuilder gearBuilder = services.gearBuilder();

    // Give gear to all players
    for (Player player : context.getPlayers()) {
      Profile profile = profiles.getByIDCreate(player.getUniqueId().toString());
      Classes playerClass = profile.getSelectedClass();

      // Build and give all gear
      for (GearSlot slot : playerClass.getGear()) {
        String skinId = profile.getSkinData().getEquippedSkinId(slot.getGearType());
        ItemStack item = gearBuilder.build(slot, skinId, playerClass);

        if (slot.getInventorySlot() >= 0) {
          player.getInventory().setItem(slot.getInventorySlot(), item);
        } else {
          player.getInventory().addItem(item);
        }
      }
    }
  }
}
```

---

## Advanced Features

### 1. Lazy Registration

Register services that are expensive to create but may not be needed:

```java
// In Main.registerServices()
services.registerLazy(ExpensiveCalculator.class, () -> {
    getLogger().info("Creating ExpensiveCalculator...");
    return new ExpensiveCalculator(); // Only created when first accessed
});

// Later, in code:
ExpensiveCalculator calc = services.require(ExpensiveCalculator.class);
// First call: "Creating ExpensiveCalculator..." logged and instance created
// Subsequent calls: Returns cached instance
```

**Use when:**
- Service is expensive to create (complex initialization)
- Service may not be needed every time plugin runs
- Service depends on something that's created later

### 2. Interface Registration

Register the same instance under multiple types:

```java
// In Main.registerServices()
ProfileManager profileManager = new ProfileManager(profileCRUD, crudRegistry, logger);

// Register under both concrete class and interface
services.register(ProfileManager.class, profileManager);
services.register(IProfileManager.class, profileManager); // Same instance!

// Later, get by either type:
ProfileManager pm1 = services.require(ProfileManager.class);
IProfileManager pm2 = services.require(IProfileManager.class);
// pm1 == pm2 (same instance)
```

**Why use interfaces?**
- Loose coupling (depend on abstraction, not implementation)
- Easier to swap implementations
- Better for testing (mock the interface)

### 3. Validation

Fail-fast during startup if critical services are missing:

```java
// In Main.registerServices()
services.validateRequired(
    ProfileManager.class,
    GearBuilder.class,
    SkinRegistry.class,
    MapManager.class,
    LobbyManager.class
);

// If any are missing, plugin won't start and you'll see:
// "Missing required services: GearBuilder, MapManager"
```

**Use this to:**
- Catch registration bugs early
- Document which services are critical
- Prevent runtime NullPointerExceptions

### 4. Conditional Registration

Register services based on config or conditions:

```java
// In Main.registerServices()
if (config.getBoolean("enable-advanced-features")) {
    services.register(AdvancedFeatureManager.class, new AdvancedFeatureManager());
}

// Later, check if available:
if (services.has(AdvancedFeatureManager.class)) {
    AdvancedFeatureManager afm = services.require(AdvancedFeatureManager.class);
    afm.doAdvancedThing();
}
```

### 5. Dynamic Replacement

Replace a service at runtime (e.g., for testing or hot-reloading):

```java
// Register initial version
services.register(ConfigManager.class, configManager);

// Later, replace with new version (e.g., after reload)
ConfigManager newConfigManager = new ConfigManager();
services.registerOrReplace(ConfigManager.class, newConfigManager);

// All code now gets the new instance
```

---

## Error Handling

### Missing Service Error

```java
try {
    GearBuilder builder = services.require(GearBuilder.class);
} catch (IllegalStateException e) {
    // Error message includes all registered services:
    // "No service registered for type: GearBuilder
    //  Registered services: ProfileManager, SkinRegistry, MapManager"

    getLogger().severe("GearBuilder not available!");
}
```

### Optional Pattern

```java
Optional<GearBuilder> builderOpt = services.get(GearBuilder.class);
if (builderOpt.isPresent()) {
    GearBuilder builder = builderOpt.get();
    // Use it
} else {
    // Gracefully handle missing service
    player.sendMessage("Feature not available");
}
```

---

## Migration Guide

### Step 1: Update Main.java

Add `registerServices()` method (see setup section above).

### Step 2: Replace Singletons

**Before:**
```java
ProfileManager profiles = ProfileManager.getInstance();
```

**After:**
```java
ProfileManager profiles = Main.getInstance().getServices().profiles();
```

### Step 3: Update Menus

**Before:**
```java
public GearListMenu(
    MenuData menuData,
    Classes classes,
    SkinRegistry skinRegistry,
    SkinSetRegistry skinSetRegistry,
    GearBuilder gearBuilder) {
  // ...
}
```

**After:**
```java
public GearListMenu(MenuData menuData, Classes classes) {
  // Get services inside methods when needed
}
```

### Step 4: Update Commands/Listeners

Replace `getInstance()` calls with `Main.getInstance().getServices().require()`.

---

## Best Practices

### ✅ DO:

1. **Register all services in one place** (Main.registerServices())
2. **Use convenience methods** for frequently accessed services
3. **Validate required services** at startup
4. **Use `require()`** when you expect the service to exist
5. **Use `get()`** when the service is optional
6. **Cache service references** if using multiple times in a method

### ❌ DON'T:

1. **Don't pass services through constructors** (defeats the purpose)
2. **Don't create services lazily everywhere** (just use lazy registration)
3. **Don't register the same type twice** (causes IllegalStateException)
4. **Don't use for entity state** (Profile, Lobby, etc. - these are data, not services)
5. **Don't register null instances** (causes IllegalArgumentException)

---

## Troubleshooting

### "No service registered for type: X"

**Cause**: Forgot to register the service in Main.registerServices()

**Fix:**
```java
services.register(X.class, xInstance);
```

### "Service already registered for type: X"

**Cause**: Registered the same type twice

**Fix:** Remove duplicate registration or use `registerOrReplace()` if intentional.

### NullPointerException when calling service method

**Cause**: Service returned null from factory

**Fix:** Ensure factory/constructor creates non-null instance.

### IDE doesn't autocomplete services

**Cause**: Using dynamic `require()` instead of convenience methods

**Fix:** Add convenience method to CrusadersServices:
```java
public MyManager myManager() {
    return require(MyManager.class);
}
```

---

## Comparison: Before vs After

### Before (Singleton Hell)
```java
ProfileManager.getInstance().update(profile);
SkinRegistry.getInstance().get(skinId);
MapManager.getInstance().getByID(mapId);
ClassesManager.getInstance().getByID(classId);
```

**Problems:**
- ❌ Hidden dependencies
- ❌ Hard to test
- ❌ Can't swap implementations
- ❌ Tight coupling

### After (Service Locator)
```java
CrusadersServices services = Main.getInstance().getServices();
services.profiles().update(profile);
services.skins().get(skinId);
services.require(MapManager.class).getByID(mapId);
services.require(ClassesManager.class).getByID(classId);
```

**Benefits:**
- ✅ Explicit service access
- ✅ Testable (can mock services container)
- ✅ Can swap implementations
- ✅ Loose coupling
- ✅ No constructor chains

---

## Performance

### Memory
- **Minimal overhead**: Just a HashMap of class → instance mappings
- **No duplication**: Same instance registered under multiple types

### Speed
- **O(1) lookups**: ConcurrentHashMap provides constant-time access
- **Cached lazy services**: Factory called once, then cached
- **No reflection**: Direct class → instance mapping (unlike Spring/Guice)

### Thread Safety
- **ConcurrentHashMap**: Thread-safe without synchronization overhead
- **Lazy factories**: Synchronized during initialization, then cached

---

## Summary

**CrusadersServices** is a lightweight, type-safe service registry that:
- ✅ Stops dependency chains
- ✅ Makes testing easier
- ✅ Provides clear error messages
- ✅ Supports lazy loading
- ✅ Is thread-safe
- ✅ Has zero performance impact

**Use it everywhere** you'd otherwise use a singleton or pass dependencies through constructors.

---

## Next Steps

1. **Add `CrusadersServices.java`** to your project (already done!)
2. **Update Main.java** with `registerServices()` method
3. **Start replacing singletons** in your most-used classes
4. **Add convenience methods** as you identify frequently used services

You're now using industry-standard dependency injection patterns! 🎉
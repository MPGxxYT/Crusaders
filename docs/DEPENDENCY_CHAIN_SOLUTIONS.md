# Dependency Chain Solutions

## The Problem: Dependency Propagation

You have this situation:
```
GearBuilder needs:
  - SkinRegistry
  - SkinSetRegistry

GearTypeSelectMenu needs:
  - GearBuilder
  ↓ (must inject)
  - SkinRegistry
  - SkinSetRegistry

GearListMenu creates:
  - GearTypeSelectMenu
  ↓ (must inject)
  - SkinRegistry
  - SkinSetRegistry

ClassesManageMenu creates:
  - GearListMenu
  ↓ (must inject)
  - SkinRegistry
  - SkinSetRegistry

... and so on forever
```

This is called **dependency propagation** and it's a real problem with pure constructor injection.

---

## Solution 1: Shared GearBuilder Instance (Recommended)

**Idea**: Create ONE GearBuilder instance and pass it around instead of creating new ones.

### Implementation

#### In Main.java
```java
// ========== MANAGERS ==========
private GUIManager guiManager;
private SpawnManager spawnManager;
private GearBuilder gearBuilder;  // ← Add this

@Override
public void onEnable() {
    // ... existing code ...

    instantiateCrudManagers();
    registerOtherManagers();

    // ... rest of onEnable
}

private void registerOtherManagers() {
    guiManager = GUIManager.getInstance();
    commandManager = new PaperCommandManager(this);

    // Create shared GearBuilder ONCE
    gearBuilder = new GearBuilder(skinSetRegistry, skinRegistry);

    spawnManager = new SpawnManager(profileManager, mainDataCRUD);
    lobbyManager = new LobbyManager(spawnManager);
    sidebarManager = new SidebarManager();
    rejoinManager = new RejoinManager();
    messageManager = new MessageManager();
}

// Getter for GearBuilder
public GearBuilder getGearBuilder() {
    return gearBuilder;
}
```

#### In GearTypeSelectMenu
```java
public class GearTypeSelectMenu extends InventoryGUI {
  private final MenuData menuData;
  private final Classes classes;
  private final GearBuilder gearBuilder;  // ← Add this

  public GearTypeSelectMenu(MenuData menuData, Classes classes, GearBuilder gearBuilder) {
    this.menuData = menuData;
    this.classes = classes;
    this.gearBuilder = gearBuilder;  // ← Inject it
  }

  private InventoryButton createTypeButton(GearType type) {
    return new InventoryButton()
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          // Use injected instance instead of static call
          String id = gearBuilder.generateUniqueId(type, classes);
          GearSlot newSlot = GearSlot.create(id, type);
          classes.addGearSlot(newSlot);
          ClassesManager.getInstance().update(classes);

          GUIManager.getInstance()
              .openGUI(new GearSlotManageMenu(menuData, classes, newSlot, gearBuilder), player);
        });
  }
}
```

#### In GearListMenu
```java
public class GearListMenu extends BasicMenu<GearSlot> {
  private final Classes classes;
  private final GearBuilder gearBuilder;  // ← Add this

  public GearListMenu(MenuData menuData, Classes classes, GearBuilder gearBuilder) {
    super(menuData, new HashSet<>(classes.getGear()), /* config */);
    this.classes = classes;
    this.gearBuilder = gearBuilder;  // ← Inject it
  }

  @Override
  public void onCreateButtonClick(InventoryClickEvent event, MenuData menuData) {
    Player player = (Player) event.getWhoClicked();
    // Pass gearBuilder to the next menu
    GUIManager.getInstance().openGUI(
        new GearTypeSelectMenu(menuData, classes, gearBuilder), player);
  }
}
```

**Now the chain stops**: Only menus that directly use GearBuilder need it. Parent menus just pass it through.

### Pros:
✅ Only inject GearBuilder (1 dependency) instead of all its dependencies (2+ dependencies)
✅ Centralized GearBuilder creation
✅ Easy to swap implementation (e.g., for testing)
✅ Follows "Dependency Inversion Principle" (depend on abstractions, not details)

### Cons:
❌ Still need to pass GearBuilder through menu constructors
❌ If you have 50 menus, it gets tedious

---

## Solution 2: Service Locator Pattern (Good Middle Ground)

**Idea**: Create a "Services" container that menus can access.

### Implementation

#### Create Services Container
```java
package me.mortaldev.crusaders;

/**
 * Service container for shared dependencies.
 * This avoids passing dependencies through every constructor.
 */
public class CrusadersServices {
  private final GearBuilder gearBuilder;
  private final SkinRegistry skinRegistry;
  private final SkinSetRegistry skinSetRegistry;
  private final ProfileManager profileManager;
  // ... other commonly needed services

  public CrusadersServices(
      GearBuilder gearBuilder,
      SkinRegistry skinRegistry,
      SkinSetRegistry skinSetRegistry,
      ProfileManager profileManager) {
    this.gearBuilder = gearBuilder;
    this.skinRegistry = skinRegistry;
    this.skinSetRegistry = skinSetRegistry;
    this.profileManager = profileManager;
  }

  public GearBuilder getGearBuilder() {
    return gearBuilder;
  }

  public SkinRegistry getSkinRegistry() {
    return skinRegistry;
  }

  public SkinSetRegistry getSkinSetRegistry() {
    return skinSetRegistry;
  }

  public ProfileManager getProfileManager() {
    return profileManager;
  }
}
```

#### In Main.java
```java
private CrusadersServices services;

private void registerOtherManagers() {
    guiManager = GUIManager.getInstance();
    commandManager = new PaperCommandManager(this);

    // Create services container
    GearBuilder gearBuilder = new GearBuilder(skinSetRegistry, skinRegistry);
    services = new CrusadersServices(
        gearBuilder,
        skinRegistry,
        skinSetRegistry,
        profileManager
    );

    spawnManager = new SpawnManager(profileManager, mainDataCRUD);
    lobbyManager = new LobbyManager(spawnManager);
    // ... rest
}

public CrusadersServices getServices() {
    return services;
}
```

#### In GearTypeSelectMenu
```java
public class GearTypeSelectMenu extends InventoryGUI {
  private final MenuData menuData;
  private final Classes classes;

  public GearTypeSelectMenu(MenuData menuData, Classes classes) {
    this.menuData = menuData;
    this.classes = classes;
  }

  private InventoryButton createTypeButton(GearType type) {
    return new InventoryButton()
        .consumer(event -> {
          Player player = (Player) event.getWhoClicked();

          // Get GearBuilder from services
          GearBuilder gearBuilder = Main.getInstance().getServices().getGearBuilder();
          String id = gearBuilder.generateUniqueId(type, classes);

          GearSlot newSlot = GearSlot.create(id, type);
          classes.addGearSlot(newSlot);
          ClassesManager.getInstance().update(classes);

          GUIManager.getInstance()
              .openGUI(new GearSlotManageMenu(menuData, classes, newSlot), player);
        });
  }
}
```

**Now no constructor changes needed!** Menus access services when they need them.

### Pros:
✅ No constructor changes in existing menus
✅ Easy to add new services
✅ All common dependencies in one place
✅ Better than singletons (services are explicit and testable)

### Cons:
❌ Dependencies are hidden (can't see what a menu needs from constructor)
❌ Slightly harder to test (need to mock entire services container)
❌ Can become a "god object" if you add too many services

---

## Solution 3: Make generateUniqueId Static (Simplest)

**Idea**: If `generateUniqueId()` doesn't actually need the registries, make it static.

### Implementation

#### In GearBuilder.java
```java
public class GearBuilder {
  private final SkinSetRegistry skinSetRegistry;
  private final SkinRegistry skinRegistry;

  public GearBuilder(SkinSetRegistry skinSetRegistry, SkinRegistry skinRegistry) {
    this.skinSetRegistry = skinSetRegistry;
    this.skinRegistry = skinRegistry;
  }

  // STATIC method - doesn't need instance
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

  // Non-static method - needs registries
  public ItemStack build(GearSlot gearSlot, String skinId, Classes classes) {
    // Uses skinSetRegistry and skinRegistry
    // ...
  }
}
```

#### In GearTypeSelectMenu
```java
// No changes needed! Already calling it statically
String id = GearBuilder.generateUniqueId(type, classes);
```

**Now GearTypeSelectMenu doesn't need GearBuilder at all** because it only uses the static method.

### When to use this:
- ✅ Method doesn't use instance fields
- ✅ Method is a utility function
- ✅ You want to keep menus simple

### When NOT to use this:
- ❌ Method needs registries/dependencies
- ❌ You want everything testable
- ❌ The method should be mockable

---

## Solution 4: Dependency Injection Framework (Overkill)

Use a real DI framework like **Guice** or **Spring**. They handle dependency propagation automatically.

### Example with Guice
```java
// Annotate classes
@Inject
public GearBuilder(SkinSetRegistry skinSetRegistry, SkinRegistry skinRegistry) {
  this.skinSetRegistry = skinSetRegistry;
  this.skinRegistry = skinRegistry;
}

@Inject
public GearTypeSelectMenu(MenuData menuData, Classes classes, GearBuilder gearBuilder) {
  this.menuData = menuData;
  this.classes = classes;
  this.gearBuilder = gearBuilder;
}

// Let Guice create instances
Injector injector = Guice.createInjector(new CrusadersModule());
GearTypeSelectMenu menu = injector.getInstance(GearTypeSelectMenu.class);
```

Guice automatically figures out the dependency graph and creates everything.

### Pros:
✅ Fully automatic dependency resolution
✅ Industry-standard solution
✅ Very testable

### Cons:
❌ Steep learning curve
❌ Adds external dependency
❌ Overkill for small projects
❌ Harder to debug

---

## Comparison Table

| Solution | Complexity | Testability | Constructor Changes | Hidden Dependencies |
|----------|-----------|-------------|---------------------|---------------------|
| **Shared Instance** | Low | Good | Many | No |
| **Service Locator** | Low | Medium | None | Yes |
| **Static Methods** | Very Low | Poor | None | N/A |
| **DI Framework** | High | Excellent | Many | No |

---

## My Recommendation: Service Locator

For your situation, I recommend **Solution 2: Service Locator Pattern**.

### Why?
1. **Minimal changes**: You don't have to refactor 50 menu constructors
2. **Better than singletons**: Services are explicit and testable
3. **Good balance**: Not too complex, not too simple
4. **Scalable**: Easy to add new services

### Implementation Steps

1. **Create CrusadersServices class** (see Solution 2 above)
2. **Create services in Main.registerOtherManagers()**
3. **Use services in menus**: `Main.getInstance().getServices().getGearBuilder()`
4. **Done!** No constructor changes needed

---

## Example: Full Service Locator Implementation

### 1. Create CrusadersServices.java
```java
package me.mortaldev.crusaders;

import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;

/**
 * Service container for commonly used dependencies.
 * Avoids passing dependencies through every constructor.
 */
public class CrusadersServices {
  private final GearBuilder gearBuilder;
  private final SkinRegistry skinRegistry;
  private final SkinSetRegistry skinSetRegistry;
  private final ProfileManager profileManager;
  private final SpawnManager spawnManager;
  private final LobbyManager lobbyManager;

  public CrusadersServices(
      GearBuilder gearBuilder,
      SkinRegistry skinRegistry,
      SkinSetRegistry skinSetRegistry,
      ProfileManager profileManager,
      SpawnManager spawnManager,
      LobbyManager lobbyManager) {
    this.gearBuilder = gearBuilder;
    this.skinRegistry = skinRegistry;
    this.skinSetRegistry = skinSetRegistry;
    this.profileManager = profileManager;
    this.spawnManager = spawnManager;
    this.lobbyManager = lobbyManager;
  }

  public GearBuilder getGearBuilder() {
    return gearBuilder;
  }

  public SkinRegistry getSkinRegistry() {
    return skinRegistry;
  }

  public SkinSetRegistry getSkinSetRegistry() {
    return skinSetRegistry;
  }

  public ProfileManager getProfileManager() {
    return profileManager;
  }

  public SpawnManager getSpawnManager() {
    return spawnManager;
  }

  public LobbyManager getLobbyManager() {
    return lobbyManager;
  }
}
```

### 2. Update Main.java
```java
public final class Main extends JavaPlugin {
  // ... existing fields ...
  private CrusadersServices services;

  private void registerOtherManagers() {
    guiManager = GUIManager.getInstance();
    commandManager = new PaperCommandManager(this);
    spawnManager = new SpawnManager(profileManager, mainDataCRUD);
    lobbyManager = new LobbyManager(spawnManager);
    sidebarManager = new SidebarManager();
    rejoinManager = new RejoinManager();
    messageManager = new MessageManager();

    // Create shared GearBuilder
    GearBuilder gearBuilder = new GearBuilder(skinSetRegistry, skinRegistry);

    // Create services container
    services = new CrusadersServices(
        gearBuilder,
        skinRegistry,
        skinSetRegistry,
        profileManager,
        spawnManager,
        lobbyManager
    );
  }

  public CrusadersServices getServices() {
    return services;
  }
}
```

### 3. Use in GearTypeSelectMenu
```java
private InventoryButton createTypeButton(GearType type) {
  return new InventoryButton()
      .consumer(event -> {
        Player player = (Player) event.getWhoClicked();

        // Get services
        GearBuilder gearBuilder = Main.getInstance().getServices().getGearBuilder();

        // Use GearBuilder
        String id = gearBuilder.generateUniqueId(type, classes);
        GearSlot newSlot = GearSlot.create(id, type);
        classes.addGearSlot(newSlot);
        ClassesManager.getInstance().update(classes);

        GUIManager.getInstance()
            .openGUI(new GearSlotManageMenu(menuData, classes, newSlot), player);
      });
}
```

### 4. Use in Other Places
```java
// In commands
CrusadersServices services = Main.getInstance().getServices();
ProfileManager profiles = services.getProfileManager();

// In listeners
GearBuilder gearBuilder = Main.getInstance().getServices().getGearBuilder();

// In menus
SkinRegistry skins = Main.getInstance().getServices().getSkinRegistry();
```

---

## When to Use Each Solution

### Use Shared Instance When:
- You have a few dependencies (1-3)
- You want explicit dependencies in constructors
- You care about testability

### Use Service Locator When:
- You have many dependencies (4+)
- You have many classes that need dependencies
- You want minimal refactoring
- You don't want to pass dependencies through many layers

### Use Static Methods When:
- The method truly doesn't need instance state
- It's a utility function
- You want maximum simplicity

### Use DI Framework When:
- You have 100+ classes with dependencies
- You need advanced features (scopes, lifecycle, interceptors)
- You're building a large, long-term project
- Your team knows DI frameworks

---

## Bottom Line

**For your Crusaders plugin, use Service Locator (Solution 2).**

It gives you:
- ✅ All benefits of DI (testable, explicit services)
- ✅ No constructor changes in existing menus
- ✅ Simple to understand and use
- ✅ Easy to add new services

The chain stops being a problem because you access services when you need them, not through constructors.

**Next step**: Create `CrusadersServices.java` and add it to Main. Want me to help implement it?
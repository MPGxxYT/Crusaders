# Refactoring Example: ProfileManager from Singleton to DI

This document shows a **real, step-by-step refactoring** of your `ProfileManager` from singleton pattern to dependency injection.

---

## Current Implementation (Singleton)

### ProfileCRUD.java (Currently Singleton)

```java
package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class ProfileCRUD extends CRUD<Profile> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/profiles/";

  // Singleton pattern
  private static class Singleton {
    private static final ProfileCRUD INSTANCE = new ProfileCRUD();
  }

  public static ProfileCRUD getInstance() {
    return Singleton.INSTANCE;
  }

  private ProfileCRUD() {
    super(Jackson.getInstance());
  }

  @Override
  public Class<Profile> getClazz() {
    return Profile.class;
  }

  @Override
  public CRUDAdapters getCRUDAdapters() {
    return new CRUDAdapters();
  }

  @Override
  public String getPath() {
    return PATH;
  }
}
```

### ProfileManager.java (Currently Singleton)

```java
package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

@AutoRegister
public class ProfileManager extends CRUDManager<Profile> {
  // Singleton pattern
  private static class Singleton {
    private static final ProfileManager INSTANCE = new ProfileManager();
  }

  public static ProfileManager getInstance() {
    return Singleton.INSTANCE;
  }

  private ProfileManager() {
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public Profile getNewInstance(String string) {
    return Profile.create(string);
  }

  @Override
  public CRUD<Profile> getCRUD() {
    return ProfileCRUD.getInstance(); // Hidden dependency!
  }

  @Override
  public void log(String string) {
    Main.log(string); // Hidden dependency!
  }
}
```

### Current Usage (SkinsCommand.java)

```java
@CommandAlias("skins")
public class SkinsCommand extends BaseCommand {

  @Subcommand("give")
  public void giveSkin(Player player, String skinId) {
    // Hidden dependency - no way to tell this class needs ProfileManager
    Profile profile = ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());

    // ... rest of method

    ProfileManager.getInstance().update(profile); // Another hidden call
  }

  @Subcommand("owned")
  public void ownedSkins(Player player) {
    // Hidden dependency again
    Profile profile = ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());

    // ... rest of method
  }
}
```

---

## Problems with Current Implementation

1. **Hidden Dependencies**: Can't tell `SkinsCommand` needs `ProfileManager` just by looking at it
2. **Hard to Test**: Can't mock `ProfileManager.getInstance()` in unit tests
3. **Tight Coupling**: `ProfileCRUD` directly calls `Main.getInstance()` and `Jackson.getInstance()`
4. **Initialization Order**: Must ensure `ProfileCRUD` singleton is created before `ProfileManager`
5. **No Flexibility**: Can't swap implementations or use different configs for testing

---

## Step 1: Create Interfaces

First, we define interfaces for our managers. This allows us to swap implementations and mock in tests.

### IProfileCRUD.java (NEW)

```java
package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;

/**
 * Interface for Profile CRUD operations.
 * Allows for dependency injection and testing with mocks.
 */
public interface IProfileCRUD extends CRUD<Profile> {
    // Inherits all CRUD methods: get, getAll, save, delete, etc.
}
```

### IProfileManager.java (NEW)

```java
package me.mortaldev.crusaders.modules.profile;

import java.util.Collection;
import java.util.Optional;

/**
 * Interface for managing player profiles.
 * Provides high-level operations for profile management.
 */
public interface IProfileManager {
    /**
     * Gets a profile by UUID, creating a new one if it doesn't exist.
     */
    Profile getByIDCreate(String uuid);

    /**
     * Gets a profile by UUID.
     */
    Optional<Profile> getByID(String uuid);

    /**
     * Gets all loaded profiles.
     */
    Collection<Profile> getAll();

    /**
     * Saves/updates a profile.
     */
    void update(Profile profile);

    /**
     * Deletes a profile.
     */
    void delete(String uuid);

    /**
     * Loads all profiles from disk.
     */
    void loadAll();

    /**
     * Saves all profiles to disk.
     */
    void saveAll();
}
```

---

## Step 2: Refactor ProfileCRUD to Use DI

### ProfileCRUD.java (Refactored)

```java
package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;

/**
 * CRUD implementation for Profile persistence.
 * Now uses dependency injection instead of singleton.
 */
public class ProfileCRUD extends CRUD<Profile> {

  private final String storagePath;

  /**
   * Constructor with dependency injection.
   *
   * @param storagePath The directory path where profiles are stored
   * @param jackson The Jackson handler for JSON serialization
   */
  public ProfileCRUD(String storagePath, Jackson jackson) {
    super(jackson);
    this.storagePath = storagePath;
  }

  @Override
  public Class<Profile> getClazz() {
    return Profile.class;
  }

  @Override
  public CRUDAdapters getCRUDAdapters() {
    return new CRUDAdapters();
  }

  @Override
  public String getPath() {
    return storagePath;
  }
}
```

**What changed**:
- ✅ Removed singleton pattern (getInstance method)
- ✅ Added constructor that takes dependencies
- ✅ No longer calls `Main.getInstance()`
- ✅ `storagePath` is now injected, not hardcoded
- ✅ Implements `IProfileCRUD` interface

---

## Step 3: Refactor ProfileManager to Use DI

### ProfileManager.java (Refactored)

```java
package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Optional;

/**
 * Manager for player profiles.
 * Now uses dependency injection instead of singleton.
 */
public class ProfileManager extends CRUDManager<Profile> implements IProfileManager {

  private final IProfileCRUD profileCRUD;
  private final Logger logger;

  /**
   * Constructor with dependency injection.
   *
   * @param profileCRUD The CRUD implementation for profile persistence
   * @param crudRegistry The registry to register this manager with
   * @param logger Logger for this manager
   */
  public ProfileManager(IProfileCRUD profileCRUD, CRUDRegistry crudRegistry, Logger logger) {
    this.profileCRUD = profileCRUD;
    this.logger = logger;

    // Register with CRUD system
    crudRegistry.register(this);
  }

  @Override
  public Profile getNewInstance(String uuid) {
    return Profile.create(uuid);
  }

  @Override
  public CRUD<Profile> getCRUD() {
    return profileCRUD; // Now injected!
  }

  @Override
  public void log(String message) {
    logger.info(message); // Now uses injected logger
  }

  // Implement IProfileManager interface methods

  @Override
  public Profile getByIDCreate(String uuid) {
    Profile profile = profileCRUD.get(uuid);
    if (profile == null) {
      profile = Profile.create(uuid);
      profileCRUD.save(profile);
      log("Created new profile for UUID: " + uuid);
    }
    return profile;
  }

  @Override
  public Optional<Profile> getByID(String uuid) {
    return Optional.ofNullable(profileCRUD.get(uuid));
  }

  @Override
  public Collection<Profile> getAll() {
    return profileCRUD.getAll();
  }

  @Override
  public void update(Profile profile) {
    profileCRUD.save(profile);
    log("Updated profile for UUID: " + profile.getUuid());
  }

  @Override
  public void delete(String uuid) {
    profileCRUD.delete(uuid);
    log("Deleted profile for UUID: " + uuid);
  }

  @Override
  public void loadAll() {
    profileCRUD.loadAll();
    log("Loaded " + profileCRUD.getAll().size() + " profiles");
  }

  @Override
  public void saveAll() {
    for (Profile profile : profileCRUD.getAll()) {
      profileCRUD.save(profile);
    }
    log("Saved all profiles");
  }
}
```

**What changed**:
- ✅ Removed singleton pattern
- ✅ Added constructor that takes `IProfileCRUD` and `Logger`
- ✅ Dependencies are now explicit and visible
- ✅ Implements `IProfileManager` interface
- ✅ Easy to test with mock dependencies

---

## Step 4: Update Command Classes

### SkinsCommand.java (Refactored)

```java
package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import me.mortaldev.crusaders.modules.profile.IProfileManager;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.skins.ISkinRegistry;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.entity.Player;

@CommandAlias("skins")
public class SkinsCommand extends BaseCommand {

  private final IProfileManager profileManager;
  private final ISkinRegistry skinRegistry;

  /**
   * Constructor with dependency injection.
   * Dependencies are now explicit and testable!
   */
  public SkinsCommand(IProfileManager profileManager, ISkinRegistry skinRegistry) {
    this.profileManager = profileManager;
    this.skinRegistry = skinRegistry;
  }

  @Subcommand("give")
  public void giveSkin(Player player, String skinId) {
    Skin skin = skinRegistry.get(skinId);
    if (skin == null) {
      player.sendMessage(TextUtil.format("&cSkin '" + skinId + "' not found."));
      return;
    }

    // Now uses injected profileManager
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      player.sendMessage(TextUtil.format("&cProfile not found."));
      return;
    }

    profile.getSkinData().addSkin(skinId);
    profileManager.update(profile); // Injected instance

    player.sendMessage(TextUtil.format("&aYou received the &f" + skin.getDisplayName() + " &askin!"));
  }

  @Subcommand("owned")
  public void ownedSkins(Player player) {
    // Injected dependency
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());

    var owned = profile.getSkinData().getOwnedSkins();

    if (owned.isEmpty()) {
      player.sendMessage(TextUtil.format("&7You don't own any skins yet."));
      return;
    }

    player.sendMessage(TextUtil.format("&3Your Skins:"));
    for (Skin skin : owned) {
      player.sendMessage(TextUtil.format("&7- &f" + skin.getDisplayName()));
    }
  }
}
```

**What changed**:
- ✅ Added constructor with dependencies
- ✅ Dependencies are now explicit in constructor
- ✅ No more `.getInstance()` calls
- ✅ Easy to test by passing mock implementations
- ✅ Clear what this command needs to function

---

## Step 5: Wire Everything in Main.java

### Main.java (Dependency Wiring)

```java
package me.mortaldev.crusaders;

import co.aikar.commands.PaperCommandManager;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.commands.SkinsCommand;
import me.mortaldev.crusaders.modules.profile.IProfileManager;
import me.mortaldev.crusaders.modules.profile.ProfileCRUD;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.skins.ISkinRegistry;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;

import java.io.File;

public final class Main extends JavaPlugin {

  // Instance fields (not static!)
  private IProfileManager profileManager;
  private ISkinRegistry skinRegistry;
  private CRUDRegistry crudRegistry;

  @Override
  public void onEnable() {
    Logger logger = getSLF4JLogger();
    logger.info("Initializing Crusaders plugin...");

    // Initialize dependencies in order
    initializeDependencies(logger);

    // Register commands with dependencies
    registerCommands();

    // Register listeners with dependencies
    registerListeners();

    logger.info("Crusaders plugin enabled!");
  }

  private void initializeDependencies(Logger logger) {
    // 1. Create CRUD registry
    crudRegistry = CRUDRegistry.getInstance();

    // 2. Create Jackson handler
    Jackson jackson = Jackson.getInstance();

    // 3. Create ProfileCRUD with dependencies
    String profilePath = getDataFolder() + "/profiles/";
    IProfileCRUD profileCRUD = new ProfileCRUD(profilePath, jackson);

    // 4. Create ProfileManager with dependencies
    profileManager = new ProfileManager(profileCRUD, crudRegistry, logger);

    // 5. Load profiles
    profileManager.loadAll();

    // 6. Create SkinRegistry
    skinRegistry = new SkinRegistry(getDataFolder() + "/skins/", logger);
    skinRegistry.loadAll();

    logger.info("Loaded " + profileManager.getAll().size() + " profiles");
    logger.info("Loaded " + skinRegistry.getAllIds().size() + " skins");
  }

  private void registerCommands() {
    PaperCommandManager commandManager = new PaperCommandManager(this);

    // Inject dependencies into commands
    commandManager.registerCommand(new SkinsCommand(profileManager, skinRegistry));
    // ... other commands with dependencies
  }

  private void registerListeners() {
    // Inject dependencies into listeners
    getServer().getPluginManager().registerEvents(
        new ProfileListener(profileManager),
        this
    );
  }

  @Override
  public void onDisable() {
    if (profileManager != null) {
      profileManager.saveAll();
      getSLF4JLogger().info("Saved all profiles");
    }
  }

  // Getters for services (if needed by other parts of the plugin)
  public IProfileManager getProfileManager() {
    return profileManager;
  }

  public ISkinRegistry getSkinRegistry() {
    return skinRegistry;
  }
}
```

**What changed**:
- ✅ All dependencies created in `onEnable()`
- ✅ Dependencies injected into commands and listeners
- ✅ Clear initialization order
- ✅ Easy to see what depends on what
- ✅ All wiring happens in one place

---

## Step 6: Testing Example

Now you can write unit tests!

### ProfileManagerTest.java (NEW)

```java
package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.loading.CRUDRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfileManagerTest {

  private IProfileCRUD mockCRUD;
  private CRUDRegistry mockRegistry;
  private Logger mockLogger;
  private ProfileManager profileManager;

  @BeforeEach
  void setUp() {
    // Create mocks
    mockCRUD = mock(IProfileCRUD.class);
    mockRegistry = mock(CRUDRegistry.class);
    mockLogger = mock(Logger.class);

    // Inject mocks into ProfileManager
    profileManager = new ProfileManager(mockCRUD, mockRegistry, mockLogger);
  }

  @Test
  void testGetByIDCreate_ProfileExists() {
    // Arrange
    String uuid = "test-uuid-123";
    Profile existingProfile = Profile.create(uuid);
    when(mockCRUD.get(uuid)).thenReturn(existingProfile);

    // Act
    Profile result = profileManager.getByIDCreate(uuid);

    // Assert
    assertNotNull(result);
    assertEquals(uuid, result.getUuid());
    verify(mockCRUD, times(1)).get(uuid);
    verify(mockCRUD, never()).save(any()); // Should NOT create new
  }

  @Test
  void testGetByIDCreate_ProfileDoesNotExist() {
    // Arrange
    String uuid = "new-uuid-456";
    when(mockCRUD.get(uuid)).thenReturn(null);

    // Act
    Profile result = profileManager.getByIDCreate(uuid);

    // Assert
    assertNotNull(result);
    assertEquals(uuid, result.getUuid());
    verify(mockCRUD, times(1)).get(uuid);
    verify(mockCRUD, times(1)).save(any()); // SHOULD create new
    verify(mockLogger, times(1)).info(contains("Created new profile"));
  }

  @Test
  void testUpdate() {
    // Arrange
    Profile profile = Profile.create("test-uuid");
    profile.setLevel(5);

    // Act
    profileManager.update(profile);

    // Assert
    verify(mockCRUD, times(1)).save(profile);
    verify(mockLogger, times(1)).info(contains("Updated profile"));
  }
}
```

**This was IMPOSSIBLE with singletons!** Now you can:
- ✅ Mock dependencies
- ✅ Test in isolation
- ✅ Verify behavior
- ✅ Test edge cases easily

---

## Before vs After Comparison

### Before (Singleton)

```java
// Hidden dependencies
ProfileManager.getInstance().update(profile);

// Hard to test
@Test
void test() {
    // Can't mock ProfileManager.getInstance()
    // Test depends on real file system
    // Can't control behavior
}

// Tight coupling
public class ProfileCRUD {
    private static final String PATH = Main.getInstance().getDataFolder() + "/profiles/";
    // Directly references Main singleton
}
```

### After (Dependency Injection)

```java
// Explicit dependencies
public SkinsCommand(IProfileManager profileManager) {
    this.profileManager = profileManager;
}
profileManager.update(profile);

// Easy to test
@Test
void test() {
    IProfileManager mockManager = mock(IProfileManager.class);
    SkinsCommand command = new SkinsCommand(mockManager);
    // Full control over behavior
}

// Loose coupling
public class ProfileCRUD implements IProfileCRUD {
    public ProfileCRUD(String storagePath, Jackson jackson) {
        // Dependencies injected, no singletons
    }
}
```

---

## Migration Checklist

- [ ] Step 1: Create `IProfileCRUD` interface
- [ ] Step 2: Create `IProfileManager` interface
- [ ] Step 3: Refactor `ProfileCRUD` to use constructor injection
- [ ] Step 4: Refactor `ProfileManager` to use constructor injection
- [ ] Step 5: Update `Main.java` to wire dependencies
- [ ] Step 6: Update `SkinsCommand` to use constructor injection
- [ ] Step 7: Update all other classes that use `ProfileManager.getInstance()`
- [ ] Step 8: Remove `getInstance()` methods
- [ ] Step 9: Remove singleton inner classes
- [ ] Step 10: Write unit tests!

---

## Benefits Summary

### Before (Singleton)
- ❌ Hidden dependencies
- ❌ Impossible to test
- ❌ Tight coupling
- ❌ Manual initialization order
- ❌ Global mutable state

### After (Dependency Injection)
- ✅ Explicit dependencies
- ✅ Easy to test with mocks
- ✅ Loose coupling via interfaces
- ✅ Clear initialization order
- ✅ Instance-based, no global state
- ✅ Flexible (can swap implementations)
- ✅ Better code organization

---

## Next Steps

1. **Apply to other managers**: Use this same pattern for:
   - `LobbyManager`
   - `MapManager`
   - `TemplateManager`
   - `ClassesManager`
   - `HologramManager`

2. **Write tests**: Now that you have DI, write unit tests for business logic

3. **Consider a ServiceRegistry**: If you have 10+ managers, create a central registry (see `DEPENDENCY_INJECTION_GUIDE.md`)

4. **Gradual migration**: You can keep singletons and DI side-by-side during migration

---

## Common Questions

**Q: Can I keep backward compatibility during migration?**
A: Yes! Keep `getInstance()` but have it delegate to the DI instance:

```java
public class ProfileManager implements IProfileManager {
    private static ProfileManager instance; // Temporary

    public ProfileManager(IProfileCRUD crud, Logger logger) {
        this.instance = this; // Bridge pattern
        // ...
    }

    @Deprecated
    public static ProfileManager getInstance() {
        return instance; // Old code still works
    }
}
```

**Q: What if I can't change a framework class?**
A: Some framework classes (like `JavaPlugin`) must be singletons. That's fine! Use DI for your business logic, keep framework singletons where required.

**Q: Is this more boilerplate?**
A: Yes, slightly more upfront. But you gain testability, maintainability, and flexibility. The long-term benefits far outweigh the initial cost.

---

## Conclusion

Refactoring from singleton to DI:
- Makes dependencies explicit
- Enables proper testing
- Reduces coupling
- Improves code quality

Start with one manager (ProfileManager), get comfortable with the pattern, then apply it to others.

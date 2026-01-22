# AbstractCRUD Initialization Flow

## The Two-Phase System

With the new DI system, initialization happens in **two distinct phases**:

### Phase 1: Instantiation (Creating Instances)
### Phase 2: Initialization (Loading Data)

---

## Phase 1: Instantiation (No Data Loaded Yet)

**Location**: `Main.instantiateCrudManagers()` (line 319-337)

```java
private void instantiateCrudManagers() {
    // 1. Create core infrastructure
    jackson = new Jackson();           // JSON handler
    crudRegistry = new CRUDRegistry(); // Manager registry

    // 2. Register custom serializers
    registerAdapters();

    // 3. Create CRUD instances (one per entity type)
    templateCRUD = new TemplateCRUD(getDataFolder() + "/templates/", jackson);
    skinCRUD = new SkinCRUD(getDataFolder() + "/skins/", jackson);
    profileCRUD = new ProfileCRUD(getDataFolder() + "/profiles/", jackson);
    mapCRUD = new MapCRUD(getDataFolder() + "/maps/", jackson);
    // ... etc

    // 4. Create Manager instances with DI
    templateManager = new TemplateManager(templateCRUD, crudRegistry, logger);
    skinRegistry = new SkinRegistry(skinCRUD, crudRegistry, logger);
    profileManager = new ProfileManager(profileCRUD, crudRegistry, logger);
    mapManager = new MapManager(mapCRUD, crudRegistry, logger);
    // ... etc

    // 5. Initialize registry (loads ALL data!)
    crudRegistry.initialize();  // <-- THE MAGIC HAPPENS HERE
}
```

### What Happens When You Create a Manager?

When you call:
```java
templateManager = new TemplateManager(templateCRUD, crudRegistry, logger);
```

Inside the `TemplateManager` constructor (it extends `CRUDManager`):
```java
// CRUDManager.java constructor
protected CRUDManager(CRUD<T> crud, CRUDRegistry registry) {
    this.crud = crud;
    this.registry = registry;
    if (registry != null) {
        registry.register(this);  // ← Auto-registers itself!
    }
}
```

So each manager **automatically registers itself** with the registry when created.

---

## Phase 2: Initialization (Loading Data)

**Location**: `crudRegistry.initialize()` (Main.java line 336)

```java
// CRUDRegistry.java
public void initialize() {
    CRUD_LOGGER.info("Initializing " + registeredManagers.size() + " registered managers...");

    // Calls load() on EVERY registered manager
    registeredManagers.forEach(ILoadable::load);

    logVerbose("All managers initialized successfully.");
}
```

This calls `load()` on each manager, which:
1. Reads all JSON files from the manager's directory
2. Deserializes them into objects
3. Stores them in the manager's internal cache

### Example: What load() does

```java
// CRUDManager.load() (line 175-203)
@Override
public synchronized void load() {
    set.clear();
    idCache.clear();

    File mineDir = new File(getCRUD().getPath());
    if (!mineDir.exists()) {
        mineDir.mkdirs();
    }

    File[] files = mineDir.listFiles();
    if (files == null) {
        return;
    }

    for (File file : files) {
        if (!file.isFile() || !file.getName().endsWith(".json")) {
            continue;
        }

        String fileNameWithoutExtension = file.getName().replace(".json", "");
        Optional<T> data = getCRUD().getData(fileNameWithoutExtension);

        if (data.isEmpty()) {
            log("Failed to load data: " + file.getName());
            continue;
        }

        T loadedData = data.get();
        set.add(loadedData);              // Add to HashSet
        idCache.put(loadedData.getId(), loadedData); // Add to cache
    }
}
```

---

## Complete Flow Diagram

```
onEnable()
    │
    ├─> ConfigManager.loadAll()                  // Load configs (singletons OK)
    │
    ├─> instantiateCrudManagers()
    │   │
    │   ├─> jackson = new Jackson()              // Create JSON handler
    │   ├─> crudRegistry = new CRUDRegistry()    // Create registry
    │   ├─> registerAdapters()                   // Register custom serializers
    │   │
    │   ├─> Create CRUD instances
    │   │   ├─> templateCRUD = new TemplateCRUD(...)
    │   │   ├─> skinCRUD = new SkinCRUD(...)
    │   │   ├─> profileCRUD = new ProfileCRUD(...)
    │   │   └─> mapCRUD = new MapCRUD(...)
    │   │
    │   ├─> Create Manager instances (auto-registers)
    │   │   ├─> templateManager = new TemplateManager(templateCRUD, crudRegistry, logger)
    │   │   │   └─> registry.register(this)  ← Auto-registered!
    │   │   ├─> skinRegistry = new SkinRegistry(skinCRUD, crudRegistry, logger)
    │   │   │   └─> registry.register(this)  ← Auto-registered!
    │   │   ├─> profileManager = new ProfileManager(profileCRUD, crudRegistry, logger)
    │   │   │   └─> registry.register(this)  ← Auto-registered!
    │   │   └─> mapManager = new MapManager(mapCRUD, crudRegistry, logger)
    │   │       └─> registry.register(this)  ← Auto-registered!
    │   │
    │   └─> crudRegistry.initialize()           // ← LOADS ALL DATA!
    │       └─> registeredManagers.forEach(ILoadable::load)
    │           ├─> templateManager.load()       // Loads all templates from disk
    │           ├─> skinRegistry.load()          // Loads all skins from disk
    │           ├─> profileManager.load()        // Loads all profiles from disk
    │           └─> mapManager.load()            // Loads all maps from disk
    │
    ├─> registerOtherManagers()                 // Create non-CRUD managers
    │   ├─> spawnManager = new SpawnManager(profileManager, mainDataCRUD)
    │   └─> lobbyManager = new LobbyManager(spawnManager)
    │
    ├─> registerBukkitEventListeners()          // Register event listeners
    │
    ├─> registerTraitListeners()                // Register trait listeners
    │
    ├─> initializeManagers()                    // Post-load initialization
    │   ├─> spawnManager.init()
    │   ├─> UltimateManager.getInstance().init()
    │   ├─> HologramManager.getInstance().respawnPersistent()
    │   ├─> TraitRegistry.init()
    │   └─> templateManager.preloadTemplates()
    │
    └─> registerCommands()                      // Register commands
```

---

## Key Questions Answered

### Q1: When do managers get loaded/initialized?

**A**: Managers are created during `instantiateCrudManagers()` but **data is not loaded until `crudRegistry.initialize()` is called**.

### Q2: When does the registry load the data?

**A**: When you call `crudRegistry.initialize()` (Main.java line 336), it calls `load()` on ALL registered managers.

### Q3: Do I need to manually register managers?

**A**: **NO!** Managers auto-register themselves in their constructor:
```java
protected CRUDManager(CRUD<T> crud, CRUDRegistry registry) {
    this.crud = crud;
    this.registry = registry;
    if (registry != null) {
        registry.register(this);  // ← Automatic!
    }
}
```

### Q4: Can I control the load order?

**A**: Not directly. All managers load in parallel when `initialize()` is called. If you need specific load order, you have two options:

1. **Separate initialize calls** (if you have multiple registries)
2. **Pre-load dependencies** (like you do with `templateManager.preloadTemplates()` in `initializeManagers()`)

---

## Your Current Implementation (Already Correct!)

Looking at your Main.java, you're already doing it correctly:

```java
private void instantiateCrudManagers() {
    jackson = new Jackson();                    // ✅ Create Jackson
    crudRegistry = new CRUDRegistry();          // ✅ Create registry
    registerAdapters();                         // ✅ Register serializers

    // ✅ Create CRUD instances
    templateCRUD = new TemplateCRUD(getDataFolder() + "/templates/", jackson);
    skinCRUD = new SkinCRUD(getDataFolder() + "/skins/", jackson);
    profileCRUD = new ProfileCRUD(getDataFolder() + "/profiles/", jackson);
    mapCRUD = new MapCRUD(getDataFolder() + "/maps/", jackson);

    // ✅ Create Manager instances (auto-registers)
    templateManager = new TemplateManager(templateCRUD, crudRegistry, logger);
    skinRegistry = new SkinRegistry(skinCRUD, crudRegistry, logger);
    profileManager = new ProfileManager(profileCRUD, crudRegistry, logger);
    mapManager = new MapManager(mapCRUD, crudRegistry, logger);

    // ✅ Load all data
    crudRegistry.initialize();
}
```

**This is perfect!** You're following the new DI pattern correctly.

---

## Common Patterns

### Pattern 1: Single Registry (What You're Doing)
```java
CRUDRegistry registry = new CRUDRegistry();

// Create all managers with same registry
ProfileManager profiles = new ProfileManager(profileCRUD, registry, logger);
MapManager maps = new MapManager(mapCRUD, registry, logger);
TemplateManager templates = new TemplateManager(templateCRUD, registry, logger);

// Load all at once
registry.initialize();
```

### Pattern 2: Multiple Registries (Advanced - if you need load order control)
```java
// First registry for templates (load first)
CRUDRegistry templateRegistry = new CRUDRegistry();
TemplateManager templates = new TemplateManager(templateCRUD, templateRegistry, logger);
templateRegistry.initialize();  // Load templates first

// Second registry for everything else (load after templates)
CRUDRegistry mainRegistry = new CRUDRegistry();
MapManager maps = new MapManager(mapCRUD, mainRegistry, logger);
ProfileManager profiles = new ProfileManager(profileCRUD, mainRegistry, logger);
mainRegistry.initialize();  // Load after templates
```

### Pattern 3: No Registry (Manual Control)
```java
// Pass null as registry - no auto-registration
ProfileManager profiles = new ProfileManager(profileCRUD, null, logger);

// Manually load when you want
profiles.load();
```

---

## Comparison: Old vs New

### Old Way (Singleton - Deprecated)
```java
@AutoRegister
public class ProfileManager extends CRUDManager<Profile> {
    private static final ProfileManager INSTANCE = new ProfileManager();

    private ProfileManager() {
        CRUDRegistry.getInstance().register(this);  // Manual registration
    }

    public static ProfileManager getInstance() {
        return INSTANCE;
    }

    @Override
    public CRUD<Profile> getCRUD() {
        return ProfileCRUD.getInstance();  // Hidden dependency
    }
}

// Somewhere in Main.java
CRUDRegistry.getInstance().scanAndRegister(loader, "me.mortaldev.crusaders");
CRUDRegistry.getInstance().initialize();
```

**Problems:**
- Hidden dependencies (can't see what ProfileManager needs)
- Hard to test (can't mock ProfileCRUD)
- Hard to control initialization order

### New Way (DI - Recommended)
```java
public class ProfileManager extends CRUDManager<Profile> {
    private final Logger logger;

    // Explicit dependencies!
    public ProfileManager(CRUD<Profile> crud, CRUDRegistry registry, Logger logger) {
        super(crud, registry);  // Auto-registers
        this.logger = logger;
    }

    @Override
    public Profile getNewInstance(String string) {
        return Profile.create(string);
    }

    @Override
    public void log(String string) {
        logger.info(string);
    }
}

// In Main.java
CRUDRegistry registry = new CRUDRegistry();
ProfileCRUD profileCRUD = new ProfileCRUD(getDataFolder() + "/profiles/", jackson);
ProfileManager profileManager = new ProfileManager(profileCRUD, registry, getLogger());
registry.initialize();  // Load all data
```

**Benefits:**
- ✅ Explicit dependencies (you can see what ProfileManager needs)
- ✅ Testable (you can inject mock CRUD)
- ✅ Controlled initialization order
- ✅ No hidden singletons

---

## Important Notes

### 1. Order Matters!
```java
// ✅ CORRECT
templateManager = new TemplateManager(templateCRUD, crudRegistry, logger);  // Creates manager
crudRegistry.initialize();  // Loads data

// ❌ WRONG
crudRegistry.initialize();  // Tries to load, but no managers registered yet!
templateManager = new TemplateManager(templateCRUD, crudRegistry, logger);  // Too late
```

### 2. Registry Can Be Null
```java
// This is valid if you don't want auto-registration
ProfileManager manager = new ProfileManager(crud, null, logger);
manager.load();  // Manually load when ready
```

### 3. You Can Have Multiple Registries
```java
CRUDRegistry playerRegistry = new CRUDRegistry();  // For player data
CRUDRegistry worldRegistry = new CRUDRegistry();   // For world data

ProfileManager profiles = new ProfileManager(profileCRUD, playerRegistry, logger);
MapManager maps = new MapManager(mapCRUD, worldRegistry, logger);

playerRegistry.initialize();  // Load player data
worldRegistry.initialize();   // Load world data separately
```

---

## Still Using Singletons?

I noticed some singletons still in your code:

### Already Migrated ✅
- `ProfileManager` ✅ Using DI
- `TemplateManager` ✅ Using DI
- `MapManager` ✅ Using DI (but line 423 uses `MapManager.getInstance()` - should use injected instance!)
- `SkinRegistry` ✅ Using DI
- `SkinSetRegistry` ✅ Using DI

### Still Singletons ⚠️
- `ClassesManager` (line 433) - Should be migrated to DI
- `HologramManager` (line 296, 304) - Should be migrated to DI
- `UltimateManager` (line 303) - Should be migrated to DI
- `DummyEntityManager` (line 298) - Should be migrated to DI

### OK to Keep as Singleton ✅
- `TraitRegistry` - Immutable registry, singleton is fine
- `GUIManager` - External library, singleton is fine
- `ConfigManager` - Configs are immutable, singleton is fine

---

## Next Steps

Your implementation is already correct! But you might want to:

1. **Migrate remaining singletons** (ClassesManager, HologramManager, etc.)
2. **Fix line 423-424** in Main.java:
   ```java
   // Currently:
   MapManager.getInstance().getSet().stream()

   // Should be:
   mapManager.getSet().stream()
   ```
3. **Fix line 433-435**:
   ```java
   // Currently:
   ClassesManager.getInstance().getSet().stream()

   // Should be:
   classesManager.getSet().stream()  // After migrating to DI
   ```

Would you like me to help migrate one of these remaining singletons?

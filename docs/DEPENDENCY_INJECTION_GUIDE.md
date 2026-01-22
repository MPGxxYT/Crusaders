# Dependency Injection (DI) Explained

## The Problem with Singletons

Let me show you with an example from your codebase:

```java
// Current code - Singleton pattern
public class LobbyManager {
    private static LobbyManager instance;

    private LobbyManager() {}

    public static LobbyManager getInstance() {
        if (instance == null) {
            instance = new LobbyManager();
        }
        return instance;
    }
}

// Usage in other classes
public class Lobby {
    public void someMethod() {
        // Hidden dependency - you can't tell from constructor what this needs
        LobbyManager manager = LobbyManager.getInstance();
        ProfileManager profiles = ProfileManager.getInstance();
        MapManager maps = MapManager.getInstance();
    }
}
```

### Problems with Singletons:

1. **Hidden Dependencies** - You can't tell what a class needs just by looking at it
2. **Impossible to Test** - Can't replace with mock objects
3. **Tight Coupling** - Direct reference to concrete class
4. **Global State** - Mutable shared state across entire application
5. **Initialization Order** - Must manually manage (TraitRegistry before ClassesCRUD)
6. **Thread Safety** - Need to handle manually (like your Lobby race condition)

---

## What is Dependency Injection?

**Dependency Injection** means: *"Don't create your dependencies, have them given to you"*

Instead of:
```java
public class Lobby {
    private LobbyManager manager;

    public Lobby() {
        this.manager = LobbyManager.getInstance(); // BAD - creates dependency
    }
}
```

Do this:
```java
public class Lobby {
    private final LobbyManager manager;

    public Lobby(LobbyManager manager) { // GOOD - receives dependency
        this.manager = manager;
    }
}
```

---

## Three Types of Dependency Injection

### 1. Constructor Injection (Recommended)

**Best for required dependencies**

```java
public class Lobby {
    private final ProfileManager profileManager;
    private final MapManager mapManager;
    private final TeamManager teamManager;

    // All dependencies injected through constructor
    public Lobby(ProfileManager profileManager,
                 MapManager mapManager,
                 TeamManager teamManager) {
        this.profileManager = profileManager;
        this.mapManager = mapManager;
        this.teamManager = teamManager;
    }

    public void createMatch() {
        // Use injected dependencies
        Map map = mapManager.getMap(mapId);
        Profile profile = profileManager.getProfile(playerId);
    }
}
```

**Benefits**:
- Dependencies are immutable (final)
- Clear what class needs
- Can't create object without required dependencies
- Easy to test

### 2. Setter Injection

**Best for optional dependencies**

```java
public class Lobby {
    private ProfileManager profileManager;

    // Optional dependency
    public void setProfileManager(ProfileManager manager) {
        this.profileManager = manager;
    }
}
```

**When to use**: Rarely. Prefer constructor injection.

### 3. Interface Injection

**Rarely used, won't cover**

---

## Real Example: Refactoring Your Code

### Before (Singleton)

```java
public class LobbyManager {
    private static LobbyManager instance;
    private final Map<String, Lobby> lobbies = new HashMap<>();

    private LobbyManager() {}

    public static LobbyManager getInstance() {
        if (instance == null) {
            instance = new LobbyManager();
        }
        return instance;
    }

    public Lobby createLobby(GameMode mode, Map map) {
        // Hidden dependencies
        ProfileManager profiles = ProfileManager.getInstance();
        TemplateManager templates = TemplateManager.getInstance();

        Lobby lobby = new Lobby(mode, map, profiles, templates);
        lobbies.put(lobby.getId(), lobby);
        return lobby;
    }
}

// Usage - hard to test
public class JoinCommand {
    public void execute(Player player) {
        LobbyManager manager = LobbyManager.getInstance(); // Hidden dependency
        Lobby lobby = manager.createLobby(...);
    }
}
```

### After (Dependency Injection)

```java
// 1. Create interfaces for your managers
public interface ILobbyManager {
    Lobby createLobby(GameMode mode, Map map);
    Optional<Lobby> getLobby(String id);
    void closeLobby(String id);
}

public interface IProfileManager {
    Profile getProfile(UUID playerId);
    void saveProfile(Profile profile);
}

public interface IMapManager {
    Optional<Map> getMap(String mapId);
    List<Map> getMaps(GameMode mode);
}

// 2. Implement interfaces (no singleton!)
public class LobbyManager implements ILobbyManager {
    private final Map<String, Lobby> lobbies = new HashMap<>();
    private final IProfileManager profileManager;
    private final ITemplateManager templateManager;

    // Constructor injection
    public LobbyManager(IProfileManager profileManager,
                        ITemplateManager templateManager) {
        this.profileManager = profileManager;
        this.templateManager = templateManager;
    }

    @Override
    public Lobby createLobby(GameMode mode, Map map) {
        Lobby lobby = new Lobby(mode, map, profileManager, templateManager);
        lobbies.put(lobby.getId(), lobby);
        return lobby;
    }
}

// 3. Commands receive dependencies
public class JoinCommand extends BaseCommand {
    private final ILobbyManager lobbyManager;

    public JoinCommand(ILobbyManager lobbyManager) {
        this.lobbyManager = lobbyManager; // Injected!
    }

    @CommandAlias("join")
    public void execute(Player player) {
        Lobby lobby = lobbyManager.createLobby(...);
        // ...
    }
}

// 4. Wire everything together in Main.java
public class Main extends JavaPlugin {
    private ILobbyManager lobbyManager;
    private IProfileManager profileManager;
    private IMapManager mapManager;

    @Override
    public void onEnable() {
        // Create instances in correct order
        profileManager = new ProfileManager();
        mapManager = new MapManager();
        ITemplateManager templateManager = new TemplateManager(mapManager);
        lobbyManager = new LobbyManager(profileManager, templateManager);

        // Register commands with dependencies
        registerCommand(new JoinCommand(lobbyManager));
        registerCommand(new LeaveCommand(lobbyManager));

        // Register listeners with dependencies
        getServer().getPluginManager().registerEvents(
            new LobbyListener(lobbyManager, profileManager),
            this
        );
    }
}
```

---

## Testing Benefits

### With Singleton (Can't Test)

```java
@Test
void testLobbyCreation() {
    // Can't control what LobbyManager returns
    // Can't mock ProfileManager
    // Can't isolate the test

    Lobby lobby = new Lobby();
    // LobbyManager.getInstance() returns real instance
    // Test depends on external state
}
```

### With Dependency Injection (Easy to Test)

```java
@Test
void testLobbyCreation() {
    // Create mock dependencies
    IProfileManager mockProfiles = mock(IProfileManager.class);
    IMapManager mockMaps = mock(IMapManager.class);
    ITemplateManager mockTemplates = mock(ITemplateManager.class);

    // Control what mocks return
    when(mockProfiles.getProfile(any()))
        .thenReturn(new Profile("TestPlayer"));

    // Inject mocks
    LobbyManager manager = new LobbyManager(mockProfiles, mockTemplates);

    // Test in complete isolation
    Lobby lobby = manager.createLobby(GameMode.CTF, testMap);

    assertNotNull(lobby);
    verify(mockProfiles).getProfile(any()); // Verify interactions
}
```

---

## Common DI Patterns

### Pattern 1: Manual DI (Simple, Good for Small Projects)

```java
// Main.java
public void onEnable() {
    // Create dependencies manually
    ProfileManager profiles = new ProfileManager();
    MapManager maps = new MapManager();
    LobbyManager lobbies = new LobbyManager(profiles, maps);

    // Pass to commands
    registerCommand(new JoinCommand(lobbies));
}
```

**Pros**: Simple, no frameworks, full control
**Cons**: Manual wiring, gets messy with many dependencies

### Pattern 2: Service Locator (Middle Ground)

```java
public class ServiceRegistry {
    private final Map<Class<?>, Object> services = new HashMap<>();

    public <T> void register(Class<T> type, T instance) {
        services.put(type, instance);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> type) {
        T service = (T) services.get(type);
        if (service == null) {
            throw new IllegalStateException("Service not registered: " + type.getName());
        }
        return service;
    }
}

// Main.java
public void onEnable() {
    ServiceRegistry registry = new ServiceRegistry();

    // Register in order
    ProfileManager profiles = new ProfileManager();
    registry.register(IProfileManager.class, profiles);

    MapManager maps = new MapManager();
    registry.register(IMapManager.class, maps);

    LobbyManager lobbies = new LobbyManager(
        registry.get(IProfileManager.class),
        registry.get(IMapManager.class)
    );
    registry.register(ILobbyManager.class, lobbies);

    // Commands get from registry
    registerCommand(new JoinCommand(registry.get(ILobbyManager.class)));
}
```

**Pros**: Centralized, easier to manage than manual
**Cons**: Still some boilerplate, runtime errors if not registered

### Pattern 3: DI Framework (Google Guice, Spring)

```java
// Define module
public class CrusadersModule extends AbstractModule {
    @Override
    protected void configure() {
        // Bind interfaces to implementations
        bind(IProfileManager.class).to(ProfileManager.class).in(Singleton.class);
        bind(IMapManager.class).to(MapManager.class).in(Singleton.class);
        bind(ILobbyManager.class).to(LobbyManager.class).in(Singleton.class);
    }
}

// Use @Inject annotation
public class LobbyManager implements ILobbyManager {
    private final IProfileManager profileManager;
    private final ITemplateManager templateManager;

    @Inject // Guice will inject these automatically
    public LobbyManager(IProfileManager profileManager,
                        ITemplateManager templateManager) {
        this.profileManager = profileManager;
        this.templateManager = templateManager;
    }
}

// Main.java
public void onEnable() {
    Injector injector = Guice.createInjector(new CrusadersModule());

    // Get instances (Guice creates and wires automatically)
    ILobbyManager lobbies = injector.getInstance(ILobbyManager.class);

    registerCommand(injector.getInstance(JoinCommand.class));
}
```

**Pros**: Automatic wiring, less boilerplate, powerful features
**Cons**: Learning curve, adds dependency, might be overkill

---

## Recommendation for Your Project

### Start Simple (Manual DI)

**Step 1**: Create interfaces
```java
public interface ILobbyManager { /* methods */ }
public interface IProfileManager { /* methods */ }
// etc.
```

**Step 2**: Change managers to use constructor injection
```java
public class LobbyManager implements ILobbyManager {
    private final IProfileManager profileManager;

    public LobbyManager(IProfileManager profileManager) {
        this.profileManager = profileManager;
    }
}
```

**Step 3**: Wire in Main.java
```java
public void onEnable() {
    // Create in dependency order
    IProfileManager profiles = new ProfileManager();
    IMapManager maps = new MapManager();
    ITemplateManager templates = new TemplateManager(maps);
    ILobbyManager lobbies = new LobbyManager(profiles, templates);

    // Store for access
    this.lobbyManager = lobbies;

    // Inject into commands
    PaperCommandManager manager = new PaperCommandManager(this);
    manager.registerCommand(new JoinCommand(lobbies));
    manager.registerCommand(new CreateCommand(lobbies, maps, templates));
}
```

### Later: Consider Service Locator

If you have 10+ dependencies, a service registry helps keep Main.java clean.

### Much Later: Consider DI Framework

Only if you have 20+ classes with complex dependency graphs. Probably overkill for a Minecraft plugin.

---

## Quick Comparison

| Aspect | Singleton | Dependency Injection |
|--------|-----------|---------------------|
| **Dependencies** | Hidden | Explicit |
| **Testing** | Very hard | Easy |
| **Coupling** | Tight | Loose |
| **Flexibility** | Low | High |
| **Thread Safety** | Manual | Per instance |
| **Initialization** | Manual order | Automatic (with framework) |
| **Code Clarity** | Poor | Good |
| **Boilerplate** | Low | Medium |

---

## Rules of Thumb

1. **Use Constructor Injection** for required dependencies
2. **Inject interfaces, not implementations** (IProfileManager, not ProfileManager)
3. **Keep dependencies immutable** (final fields)
4. **One constructor** per class (don't have multiple DI constructors)
5. **Don't inject too many things** (>5 dependencies = class doing too much)
6. **Wire dependencies in Main.onEnable()** in one place

---

## Quick Migration Path for Your Code

```java
// Week 1: Create interfaces
public interface ILobbyManager extends LobbyManager { }
public interface IProfileManager extends ProfileManager { }

// Week 2: Change managers to implement interfaces
public class LobbyManager implements ILobbyManager { /* no changes yet */ }

// Week 3: Add constructor injection one class at a time
public class Lobby {
    public Lobby(IProfileManager profiles, IMapManager maps) { /* ... */ }
}

// Week 4: Wire in Main.java
public void onEnable() {
    IProfileManager profiles = ProfileManager.getInstance(); // Hybrid approach
    ILobbyManager lobbies = new LobbyManager(profiles); // Partially injected
}

// Week 5+: Remove getInstance() methods gradually
```

You don't have to change everything at once. Start with new code and refactor old code gradually.

---

## Additional Resources

- **Book**: "Dependency Injection in Java" by Dhanji R. Prasanna
- **Article**: Martin Fowler's "Inversion of Control Containers and the Dependency Injection pattern"
- **Framework**: Google Guice (https://github.com/google/guice)
- **Testing**: Mockito for creating mock objects (https://site.mockito.org/)

---

## Summary

**Dependency Injection** is a simple concept: instead of creating dependencies yourself, have them passed to you. This makes your code:
- More testable
- Less coupled
- Easier to understand
- More flexible

Start with **constructor injection** and **manual wiring** in Main.java. You can always add a framework later if needed.
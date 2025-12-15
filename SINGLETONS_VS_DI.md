# When to Use Singletons vs Dependency Injection

## When to Use Singletons

### 1. **Truly Global, Stateless Utilities**

When you have utility classes with no state that need to be accessed from anywhere:

```java
public class TextUtil {
    private static final TextUtil INSTANCE = new TextUtil();

    private TextUtil() {}

    public static TextUtil getInstance() {
        return INSTANCE;
    }

    // Pure functions - no state
    public String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public List<String> wrapText(String text, int maxWidth) {
        // Stateless text wrapping
    }
}
```

**Why it's okay**: No state means no shared mutable state issues. You could also just use static methods here though.

### 2. **Framework/Plugin Instance**

Your main plugin class in Bukkit/Paper:

```java
public class Main extends JavaPlugin {
    private static Main instance;

    @Override
    public void onEnable() {
        instance = this;
        // ...
    }

    public static Main getInstance() {
        return instance;
    }
}
```

**Why it's okay**:
- Bukkit creates exactly one instance
- You don't control the lifecycle
- Many APIs require the plugin instance
- It's a framework constraint, not your design choice

### 3. **Expensive Resource with Global Lifecycle**

Resources that are expensive to create and need to live for the entire application:

```java
public class DatabaseConnection {
    private static DatabaseConnection instance;
    private final HikariDataSource dataSource;

    private DatabaseConnection() {
        // Expensive: connection pool initialization
        this.dataSource = new HikariDataSource(config);
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
}
```

**Why it might be okay**:
- Only one connection pool should exist
- Creating multiple would waste resources
- Global lifecycle (lives entire application lifetime)

**But**: Even this is better with DI - create once in Main, inject everywhere.

### 4. **Loggers (Special Case)**

Many logging frameworks use singletons:

```java
public class MyClass {
    private static final Logger LOGGER = LoggerFactory.getLogger(MyClass.class);

    public void doSomething() {
        LOGGER.info("Doing something");
    }
}
```

**Why it's okay**:
- Loggers are effectively stateless from your code's perspective
- Per-class logger pattern is standard
- Framework handles the actual singleton management
- Not testing logger behavior (you test what's being logged)

---

## When NOT to Use Singletons (Use DI Instead)

### 1. **Business Logic Managers**

```java
// BAD - Singleton
public class LobbyManager {
    private static LobbyManager instance;
    private Map<String, Lobby> lobbies = new HashMap<>();

    // Business logic with state
}

// GOOD - DI
public class LobbyManager implements ILobbyManager {
    private final Map<String, Lobby> lobbies = new HashMap<>();

    public LobbyManager() {
        // Injected, testable
    }
}
```

**Why**: Has mutable state, needs testing, has dependencies

### 2. **Anything with Dependencies**

```java
// BAD
public class ProfileManager {
    public void saveProfile(Profile profile) {
        DatabaseConnection db = DatabaseConnection.getInstance(); // Hidden dependency
        LobbyManager lobbies = LobbyManager.getInstance(); // Another hidden dependency
    }
}

// GOOD
public class ProfileManager {
    private final IDatabaseConnection db;
    private final ILobbyManager lobbies;

    public ProfileManager(IDatabaseConnection db, ILobbyManager lobbies) {
        this.db = db;
        this.lobbies = lobbies;
    }
}
```

**Why**: Dependencies should be explicit and testable

### 3. **Anything You Want to Test**

```java
// BAD - Can't test in isolation
public class ScoreCalculator {
    public int calculateScore(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        // Can't mock ProfileManager
    }
}

// GOOD - Easy to test
public class ScoreCalculator {
    private final IProfileManager profileManager;

    public ScoreCalculator(IProfileManager profileManager) {
        this.profileManager = profileManager;
    }
}
```

---

## The Singleton Question Checklist

Ask yourself these questions before using a singleton:

1. **Does it have mutable state?** → Use DI
2. **Does it have dependencies on other classes?** → Use DI
3. **Will I need to test it with different configurations?** → Use DI
4. **Could there ever be a reason to have more than one?** → Use DI
5. **Is it a framework constraint (like JavaPlugin)?** → Singleton is okay
6. **Is it truly stateless utilities?** → Static methods or singleton is okay

---

## Your Codebase Analysis

Looking at your code, here's what should vs shouldn't be singleton:

### Should Use DI (Currently Singleton):
- ✅ **LobbyManager** - Has state (lobbies map), needs testing
- ✅ **ProfileManager** - Has state, dependencies, needs testing
- ✅ **MapManager** - Has state (maps), needs testing
- ✅ **TemplateManager** - Has state, needs testing
- ✅ **ClassesManager** - Has state, needs testing
- ✅ **HologramManager** - Has state, manages holograms

### Okay as Singleton:
- ✅ **Main** - Framework constraint, Bukkit creates it
- ✅ **TraitRegistry** - Truly global registry, initialized once, read-only after init (but could still be DI)
- ⚠️ **CRUDRegistry** - Similar to TraitRegistry, but could be DI

### Could Be Static Methods (Currently Singleton or Static):
- ✅ **TextUtil** - Stateless utilities, could just be static methods
- ✅ **Main.playAcceptSound()** - Stateless utility, already static

---

## The Modern Java Approach

Modern Java development strongly prefers:

1. **Dependency Injection** for anything with state or dependencies
2. **Static methods** for stateless utilities (no need for singleton)
3. **Singletons only when**:
   - Framework requires it (like JavaPlugin)
   - Absolutely certain only one should exist globally
   - Resource constraints (connection pools, thread pools)

---

## Practical Rule for Your Project

**Use Singleton if**:
- It's the plugin Main class
- It's a truly global, read-only registry initialized at startup
- It's a stateless utility and you don't want to use static methods

**Use DI for**:
- Anything that ends in "Manager" with mutable state
- Anything with dependencies on other classes
- Anything you want to unit test
- Anything that could plausibly have multiple instances in tests

---

## Example: When Singleton is Actually Better

```java
// Connection pool - legitimately should be singleton
public class ConnectionPool {
    private static final ConnectionPool INSTANCE = new ConnectionPool();
    private final HikariDataSource dataSource;

    private ConnectionPool() {
        HikariConfig config = new HikariConfig();
        config.setMaximumPoolSize(10); // Only want ONE pool
        this.dataSource = new HikariDataSource(config);
    }

    public static ConnectionPool getInstance() {
        return INSTANCE;
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
```

**Why singleton is appropriate here**:
- Creating multiple connection pools would waste database connections
- It's a shared resource by nature
- Lifecycle is global (entire application)
- Configuration is static (doesn't change)

**But even then**, you could still do DI:

```java
// Better approach - single instance via DI
public class Main extends JavaPlugin {
    private ConnectionPool connectionPool;

    @Override
    public void onEnable() {
        connectionPool = new ConnectionPool(config);

        ProfileManager profiles = new ProfileManager(connectionPool);
        // ... inject connectionPool to whoever needs it
    }
}
```

This way you get the benefits of singleton (one instance) without the downsides (hidden dependencies, hard to test).

---

## Comparison Table

| Aspect | Singleton | Dependency Injection |
|--------|-----------|---------------------|
| **When to Use** | Framework constraints, global registries, expensive shared resources | Business logic, managers, testable code |
| **State** | Ideally stateless or immutable | Can have mutable state safely |
| **Dependencies** | Should have none | Can have many |
| **Testing** | Difficult to impossible | Easy with mocks |
| **Flexibility** | Rigid, global | Flexible, swappable |
| **Visibility** | Hidden dependencies | Explicit dependencies |
| **Thread Safety** | Must handle manually | Each instance independent |
| **Lifecycle** | Global, automatic | Controlled, explicit |

---

## Migration Strategy

If you have a singleton that should be DI:

### Step 1: Create Interface
```java
public interface ILobbyManager {
    Lobby createLobby(GameMode mode, Map map);
    Optional<Lobby> getLobby(String id);
    void closeLobby(String id);
}
```

### Step 2: Implement Interface
```java
public class LobbyManager implements ILobbyManager {
    // Keep getInstance() for now (backward compatibility)
    private static LobbyManager instance;

    public static LobbyManager getInstance() {
        return instance;
    }

    // Add constructor for DI
    public LobbyManager() {
        instance = this; // Temporary bridge
    }
}
```

### Step 3: Create Instance in Main
```java
public class Main extends JavaPlugin {
    private ILobbyManager lobbyManager;

    @Override
    public void onEnable() {
        lobbyManager = new LobbyManager();
        // Old code still works via getInstance()
        // New code uses injected instance
    }
}
```

### Step 4: Gradually Update Call Sites
```java
// Old code (still works)
LobbyManager.getInstance().createLobby(...);

// New code (injected)
public class JoinCommand {
    private final ILobbyManager lobbyManager;

    public JoinCommand(ILobbyManager lobbyManager) {
        this.lobbyManager = lobbyManager;
    }
}
```

### Step 5: Remove getInstance() When Done
```java
public class LobbyManager implements ILobbyManager {
    // Remove singleton code completely
    public LobbyManager() {
        // Just a regular constructor
    }
}
```

---

## Common Mistakes

### Mistake 1: "Singleton for Convenience"
```java
// BAD - Using singleton just because it's easier to access
public class GameSettings {
    private static GameSettings instance;
    private int maxPlayers;
    private boolean pvpEnabled;

    // Mutable state + global access = problems
}
```

**Fix**: Use DI and pass settings where needed.

### Mistake 2: "Lazy Singleton for Performance"
```java
// BAD - Premature optimization
public static synchronized LobbyManager getInstance() {
    if (instance == null) {
        instance = new LobbyManager(); // "Save memory by creating only when needed"
    }
    return instance;
}
```

**Fix**: Just create it once in Main.onEnable(). The memory savings are negligible, and you add complexity.

### Mistake 3: "Singleton for Global State"
```java
// BAD - Using singleton to share state
public class PlayerTracker {
    private static PlayerTracker instance;
    private Map<UUID, Location> lastLocations;

    // Multiple systems modify this state
}
```

**Fix**: Use events or proper state management. Shared mutable state is dangerous.

---

## Decision Tree

```
Need a class?
│
├─ Is it JavaPlugin/Framework required?
│  └─ YES → Singleton (no choice)
│
├─ Is it completely stateless utilities?
│  └─ YES → Static methods (no need for instance)
│
├─ Is it an expensive shared resource (connection pool, thread pool)?
│  ├─ Do you need to test it?
│  │  ├─ YES → Use DI (create once in Main)
│  │  └─ NO → Singleton is acceptable
│  └─
│
└─ Everything else → Use Dependency Injection
   - Managers with state
   - Business logic
   - Anything with dependencies
   - Anything you want to test
```

---

## TL;DR

### ✅ Use Singleton For:
- Framework constraints (JavaPlugin)
- Truly stateless utilities (though static methods are better)
- Global read-only registries
- Expensive resources with global lifecycle (but DI is still better)

### ❌ Don't Use Singleton For:
- Managers with mutable state
- Classes with dependencies
- Business logic
- Anything you want to unit test
- "Convenience" or "easy global access"

### ⭐ Default Choice:
**When in doubt, use Dependency Injection.** It's more flexible, testable, and maintainable.

---

## Your Action Items

Based on your codebase:

1. **Keep as Singleton**:
   - `Main` (framework requirement)
   - Consider keeping `TraitRegistry` (global registry, read-only after init)

2. **Convert to DI**:
   - `LobbyManager` ⭐ Start here
   - `ProfileManager`
   - `MapManager`
   - `TemplateManager`
   - `ClassesManager`
   - `HologramManager`

3. **Consider Static Methods**:
   - `TextUtil` (already could be static)
   - Sound utility methods in `Main`

See `DEPENDENCY_INJECTION_GUIDE.md` for step-by-step refactoring instructions.
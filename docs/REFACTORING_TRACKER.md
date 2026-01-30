# Crusaders Plugin - Refactoring Tracker

**Last Updated**: 2025-12-14
**Total Issues Identified**: 150+
**Total Java Files**: 251

---

## Progress Overview

- [ ] Critical Issues (4 categories, 20+ instances)
- [ ] High Severity Issues (4 categories, 50+ instances)
- [ ] Medium Severity Issues (6 categories, 100+ instances)
- [ ] Architectural Issues (4 major patterns)
- [ ] Performance Issues (3 categories)
- [ ] Error Handling Problems (32 printStackTrace calls)
- [ ] File Structure Issues (2 categories)
- [ ] Best Practices Violations (5 categories)
- [ ] Testing Concerns (0% coverage)

---

## CRITICAL SEVERITY ISSUES

### 1. Memory Leaks - Scheduler Task Management
**Priority**: CRITICAL
**Effort**: Medium

- [X] `Main.java:436-452` - Store and cancel world controller task
- [ ] `Lobby.java:473` - Increase ScheduledExecutorService await termination time or track tasks
- [ ] Audit all 133 scheduler invocations (115 cancellations found)
- [ ] Create central TaskManager for tracking all BukkitTasks
- [ ] Add cleanup verification in onDisable()
- [ ] Use try-with-resources for ScheduledExecutorService

**How to Fix**:
1. Create a `List<BukkitTask>` field in each class using schedulers
2. Add all tasks to list when created
3. Cancel all in cleanup/onDisable: `tasks.forEach(BukkitTask::cancel)`
4. For ScheduledExecutorService: `scheduler.shutdown(); scheduler.awaitTermination(5, TimeUnit.SECONDS);`

---

### 2. Race Conditions in Lobby Management
**Priority**: CRITICAL
**Effort**: Low

- [X] `Lobby.java:85-87` - Replace LinkedHashMap with ConcurrentHashMap or synchronize all access
- [X] `Lobby.java:225` - Verify `handleTeamSelection()` synchronization is sufficient *(N/A - method removed; team selection delegated to IGamemodeHandler)*
- [X] `Lobby.java:252-256` - Fix `getTeamPreferenceCount()` to sync on `this` not `preferredTeam` *(N/A - method removed; team management refactored to IGamemodeHandler)*
- [X] `Lobby.java:442-473` - Make `startCountdown()` atomic check-and-set for scheduler

**How to Fix**:
```java
// Option 1: Use ConcurrentHashMap (loses insertion order)
private final Map<UUID, CTFTeam> preferredTeam = new ConcurrentHashMap<>();

// Option 2: Synchronize all access
private final Object teamLock = new Object();
public synchronized Map<UUID, CTFTeam> getPreferredTeam() {
    synchronized (teamLock) {
        return new LinkedHashMap<>(preferredTeam);
    }
}
```

---

### 3. Resource Cleanup - World Deletion Failures
**Priority**: CRITICAL
**Effort**: Medium

- [X] `LobbyManager.java:325-336` - Add verification all players left before world unload
- [ ] Add force chunk unload before world deletion
- [ ] Implement retry logic for failed world deletions
- [ ] Add delayed cleanup task if immediate deletion fails
- [ ] Log world deletion failures to investigate later

**How to Fix**:
```java
// Before unloading
world.getPlayers().forEach(p -> p.teleport(fallbackLocation));
world.save();
world.getLoadedChunks().forEach(Chunk::unload);

// After unload
if (!Bukkit.unloadWorld(world, false)) {
    Main.warn("Failed to unload world " + worldName + ", scheduling retry");
    Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
        // Retry logic
    }, 100L); // 5 seconds
}
```

---

### 4. Exception Swallowing
**Priority**: CRITICAL
**Effort**: High (32 instances)

- [ ] `GlobalListener.java:138-142` - Proper recovery or fail-fast
- [ ] `GlobalListener.java:157-160` - Proper recovery or fail-fast
- [ ] `GlobalListener.java:184-187` - Proper recovery or fail-fast
- [ ] `GlobalListener.java:218-220` - Proper recovery or fail-fast
- [ ] `Match.java:98-101` - Handle initialization failures properly
- [ ] `Match.java:136-138` - Handle start failures properly
- [ ] `HoloCommand.java:57, 712` - Don't ignore NumberFormatException
- [ ] Audit all 32 printStackTrace calls and replace with proper logging

**How to Fix**:
```java
// BAD
try {
    criticalOperation();
} catch (Exception e) {
    e.printStackTrace(); // Silent failure
}

// GOOD - Fail fast
try {
    criticalOperation();
} catch (SpecificException e) {
    Main.severe("Critical operation failed: " + e.getMessage());
    throw new IllegalStateException("Cannot continue", e);
}

// GOOD - Recovery
try {
    optionalOperation();
} catch (SpecificException e) {
    Main.warn("Optional operation failed, using fallback: " + e.getMessage());
    useFallback();
}
```

---

## HIGH SEVERITY ISSUES

### 5. TODOs in Production Code
**Priority**: HIGH
**Effort**: High (incomplete features)

- [ ] `TDMMatch.java:10, 22` - Implement TDM or remove class
- [ ] `KOTHMatch.java:10, 22` - Implement KOTH or remove class
- [ ] `CTFMatch.java:931, 939` - Implement reward system
- [ ] `TemplateManager.java:62, 67` - Complete premade templates for all modes
- [ ] `ClassSelectionMenu.java:28` - Filter to working classes or complete all classes
- [ ] Search codebase for all "TODO" comments and create tasks

**How to Fix**:
1. Run `grep -r "TODO" src/` to find all instances
2. Create GitHub issues for each TODO
3. Either implement, schedule for future, or remove the incomplete feature
4. Document what's intentionally incomplete in CLAUDE.md

---

### 6. Hard-Coded Magic Values
**Priority**: HIGH
**Effort**: Medium

- [ ] `Lobby.java:41-46` - Extract slot constants: `TEAM_SELECT_SLOT`, `CLASS_SELECT_SLOT`, etc.
- [X] `Main.java:116, 123, 130` - Extract sound pitch constants with descriptive names
- [ ] `LobbyManager.java:159, 160` - Document why 20*15 ticks (explain in constant name)
- [ ] `BuildingComponent.java:82` - Add height limit validation
- [ ] Search for numeric literals and extract to constants or config

**How to Fix**:
```java
// Lobby.java
private static final int TEAM_SELECTION_SLOT = 0;
private static final int CLASS_SELECTION_SLOT = 1;
private static final int READY_TOGGLE_SLOT = 3;
private static final int SKIN_SELECTION_SLOT = 4;
private static final int LEAVE_LOBBY_SLOT = 8;

// Main.java
private static final float SOUND_PITCH_ACCEPT = 0.707107f; // F below middle C
private static final float SOUND_PITCH_DENY = 0.890899f;   // A below middle C
private static final float SOUND_PITCH_NOTICE = 1.059463f; // C# above middle C
```

---

### 7. Unsafe Type Casting
**Priority**: HIGH
**Effort**: Medium

- [ ] `Match.java:220, 258` - Remove @SuppressWarnings, use proper generics
- [ ] `Match.java:222, 260` - Remove instanceof check for CTFPVPPhase (violates OCP)
- [ ] `Match.java:293` - Fix unsafe cast to SpawnComponent
- [ ] `MatchContext.java:60-62, 82-84` - Add proper type bounds to generic methods
- [ ] Implement type-safe component registry or visitor pattern

**How to Fix**:
```java
// Option 1: Type tokens
public <T extends IMatchComponent<?, ?>> T getComponent(Class<T> componentClass) {
    return componentClass.cast(components.get(componentClass.getName()));
}

// Option 2: Visitor pattern
interface ComponentVisitor<R> {
    R visit(BuildingComponent<?, ?> component);
    R visit(SpawnComponent<?, ?> component);
    // ... other components
}

// Option 3: Add canBuild() method to IMatchComponent interface
public interface IMatchComponent<P extends MatchPhase<C>, C extends MatchContext> {
    boolean canBuild(P phase);
}
```

---

### 8. Inconsistent Null Handling
**Priority**: HIGH
**Effort**: Low

- [ ] `LobbyManager.java:265-267` - Reorder null checks before dereferencing
- [ ] `LobbyManager.java:294` - Check world != null BEFORE use
- [ ] `TeamComponent.java:190, 198` - Handle null team properly (throw or return)
- [ ] `BuildingComponent.java:236, 304` - Make null checks consistent
- [ ] Add @Nullable and @NotNull annotations throughout
- [ ] Consider using Optional for methods that may return null

**How to Fix**:
```java
// Add dependency
// <dependency>
//     <groupId>org.jetbrains</groupId>
//     <artifactId>annotations</artifactId>
//     <version>24.0.1</version>
// </dependency>

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Nullable
public CTFTeam getTeam(@NotNull UUID playerId) {
    // Caller knows they need to check for null
}

@NotNull
public CTFTeam getTeamOrDefault(@NotNull UUID playerId) {
    CTFTeam team = getTeam(playerId);
    if (team == null) {
        throw new IllegalStateException("Player " + playerId + " has no team");
    }
    return team;
}
```

---

## MEDIUM SEVERITY ISSUES

### 9. Poor Error Messages
**Priority**: MEDIUM
**Effort**: Low

- [ ] `TraitRegistry.java:40` - Include available trait types in error message
- [ ] `LobbyManager.java:179, 227` - Explain WHY lobby generation failed
- [ ] `SpawnComponent.java:226` - Include root cause in "Cannot respawn" message
- [ ] Audit all error messages for actionability
- [ ] Add suggestions for common mistakes

**How to Fix**:
```java
// BAD
throw new IllegalArgumentException("Unknown trait type: '" + type + "'");

// GOOD
throw new IllegalArgumentException(
    "Unknown trait type: '" + type + "'. " +
    "Available types: " + String.join(", ", AVAILABLE_TRAITS.keySet()) +
    ". Check your class configuration file."
);
```

---

### 10. Hardcoded World Names
**Priority**: MEDIUM
**Effort**: Low

- [ ] `GlobalListener.java:108, 168, 193, 265` - Replace "ideas" with constant or config
- [ ] Create WorldManager or constants class
- [ ] Add special world names to config file
- [ ] Use enum for known worlds

**How to Fix**:
```java
// Constants class
public final class WorldConstants {
    public static final String IDEAS_WORLD = "ideas";
    public static final String LOBBY_WORLD = "lobby";

    private WorldConstants() {} // Prevent instantiation
}

// Or in config
special-worlds:
  ideas: "ideas"
  lobby: "lobby"
```

---

### 11. Code Duplication
**Priority**: MEDIUM
**Effort**: Medium

- [ ] Extract common singleton pattern to abstract base class
- [ ] `ProfileManager.java, MapManager.java, TemplateManager.java, ClassesManager.java` - Use common base
- [ ] `Lobby.java:148-174` - Extract button tracking to method
- [ ] `TeamComponent.java:188-229` - Extract scoreboard setup to utility
- [ ] Search for similar code blocks with structural search

**How to Fix**:
```java
// Create AbstractManager
public abstract class AbstractManager<T extends AbstractManager<T>> {
    private static final Map<Class<?>, AbstractManager<?>> INSTANCES = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    protected static <T extends AbstractManager<T>> T getInstance(Class<T> clazz) {
        return (T) INSTANCES.computeIfAbsent(clazz, k -> {
            try {
                return k.getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                throw new RuntimeException("Failed to create manager instance", e);
            }
        });
    }

    protected AbstractManager() {
        INSTANCES.put(getClass(), this);
    }
}

// Usage
public class ProfileManager extends AbstractManager<ProfileManager> {
    private ProfileManager() {}

    public static ProfileManager getInstance() {
        return getInstance(ProfileManager.class);
    }
}
```

---

### 12. Deprecated Methods Still in Use
**Priority**: MEDIUM
**Effort**: Low

- [ ] `BuildingComponent.java:268-296` - Remove or document migration path
- [ ] Search for all @Deprecated annotations
- [ ] Create migration guide if needed
- [ ] Set removal deadline

**How to Fix**:
```java
/**
 * @deprecated Use {@link #protectArea(Location, int, int)} instead.
 * Will be removed in version 2.0.
 */
@Deprecated(since = "1.5", forRemoval = true)
public void protect3x3Area(Location center) {
    protectArea(center, 1, 1); // 3x3 = radius 1
}
```

---

### 13. Inefficient Loops and Searches
**Priority**: MEDIUM
**Effort**: Medium

- [ ] `LobbyManager.java:444-458` - Use HashMap<UUID, Lobby> for O(1) lookup
- [ ] `BuildingComponent.java:314-323` - Use spatial index or chunk-based protection
- [ ] `TeamComponent.java:112` - Cache sorted preference list
- [ ] Profile hot paths with JProfiler or YourKit
- [ ] Consider using Guava's cache for frequently accessed data

**How to Fix**:
```java
// LobbyManager - add field
private final Map<UUID, Lobby> playerToLobby = new ConcurrentHashMap<>();

// Update in joinLobby() and leaveLobby()
public void joinLobby(Player player, Lobby lobby) {
    playerToLobby.put(player.getUniqueId(), lobby);
    // ... rest of join logic
}

// Fast lookup
public Optional<Lobby> getLobby(UUID playerId) {
    return Optional.ofNullable(playerToLobby.get(playerId));
}

// BuildingComponent - use spatial index
private final Map<ChunkPos, Set<Location>> protectedBlocksByChunk = new HashMap<>();

record ChunkPos(int x, int z) {
    static ChunkPos fromLocation(Location loc) {
        return new ChunkPos(loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
    }
}
```

---

### 14. Missing Input Validation
**Priority**: MEDIUM
**Effort**: Low

- [ ] `BuildingComponent.java:234-260` - Validate radius/height >= 0
- [ ] `TeamComponent.java:33` - Validate maxPlayersPerTeam > 0
- [ ] `LobbyManager.java:298-323` - Add max attempts to generateLobbyId()
- [ ] Add validation to all public methods accepting parameters
- [ ] Use Preconditions utility class

**How to Fix**:
```java
public void protectArea(Location center, int radius, int height) {
    if (radius < 0) {
        throw new IllegalArgumentException("Radius must be non-negative, got: " + radius);
    }
    if (height < 0) {
        throw new IllegalArgumentException("Height must be non-negative, got: " + height);
    }
    if (center == null || center.getWorld() == null) {
        throw new IllegalArgumentException("Center location must have valid world");
    }
    // ... rest of method
}

// Or create Preconditions class
public static void checkArgument(boolean condition, String message) {
    if (!condition) {
        throw new IllegalArgumentException(message);
    }
}
```

---

## ARCHITECTURAL ISSUES

### 15. Tight Coupling
**Priority**: MEDIUM
**Effort**: High

- [ ] `Match.java:222, 260` - Remove direct reference to CTFPVPPhase
- [ ] Components shouldn't know about specific phase implementations
- [ ] `Lobby.java` - Use factory pattern for Match creation
- [ ] `GlobalListener` - Remove specific imports for CTFContext, CTFTeam
- [ ] Introduce event bus for component communication
- [X] Use dependency injection

**How to Fix**:
```java
// Create MatchFactory
public interface MatchFactory {
    Match<? extends MatchContext> createMatch(GameMode mode, Lobby lobby);
}

// Use in Lobby
public class Lobby {
    private final MatchFactory matchFactory;

    public Lobby(MatchFactory matchFactory, ...) {
        this.matchFactory = matchFactory;
    }

    private void createMatch() {
        this.match = matchFactory.createMatch(gameMode, this);
    }
}
```

---

### 16. God Class - Main.java
**Priority**: MEDIUM
**Effort**: High

- [ ] Extract ConfigurationManager (config registration and loading)
- [ ] Extract DependencyManager (ProtocolLib, ItemsAdder checks)
- [ ] Extract SoundManager (sound playing methods)
- [ ] Extract WorldManager (world control task)
- [ ] Move logging to separate Logger wrapper
- [ ] Keep Main.java for plugin lifecycle only

**How to Fix**:
```java
// Main.java becomes
public class Main extends JavaPlugin {
    private ConfigurationManager configManager;
    private DependencyManager dependencyManager;
    private WorldManager worldManager;
    // ... other managers

    @Override
    public void onEnable() {
        dependencyManager = new DependencyManager(this);
        if (!dependencyManager.checkDependencies()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        configManager = new ConfigurationManager(this);
        configManager.initialize();

        worldManager = new WorldManager(this);
        worldManager.startWorldController();

        // ... other initialization
    }

    @Override
    public void onDisable() {
        worldManager.shutdown();
        // ... other cleanup
    }
}

// Extract to separate classes
public class SoundManager {
    private final Plugin plugin;

    public void playAcceptSound(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BIT, 1f, 0.707107f);
    }
}
```

---

### 17. Singleton Overuse
**Priority**: MEDIUM
**Effort**: High

- [ ] List all singletons and their dependencies
- [ ] Create dependency graph
- [ ] Introduce ManagerRegistry or ServiceLocator
- [ ] Refactor to constructor injection
- [ ] Make initialization order explicit
- [ ] Consider using Guice or similar DI framework

**How to Fix**:
```java
// Create ServiceRegistry
public class ServiceRegistry {
    private final Map<Class<?>, Object> services = new HashMap<>();

    public <T> void register(Class<T> serviceClass, T instance) {
        services.put(serviceClass, instance);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> serviceClass) {
        return (T) services.get(serviceClass);
    }
}

// Initialize in order
public void onEnable() {
    ServiceRegistry registry = new ServiceRegistry();

    // Order matters!
    TraitRegistry traitRegistry = new TraitRegistry();
    registry.register(TraitRegistry.class, traitRegistry);
    traitRegistry.initialize();

    ClassesCRUD classesCRUD = new ClassesCRUD();
    registry.register(ClassesCRUD.class, classesCRUD);

    // Pass registry to components that need dependencies
    LobbyManager lobbyManager = new LobbyManager(registry);
    registry.register(LobbyManager.class, lobbyManager);
}
```

---

### 18. Missing Abstractions
**Priority**: MEDIUM
**Effort**: Medium

- [ ] Create IManager interface for common manager behavior
- [ ] Split GlobalListener by concern (MatchListener, LobbyListener, etc.)
- [ ] Use TypedKey pattern for MatchContext data
- [ ] Create event handler base class with common functionality

**How to Fix**:
```java
// TypedKey pattern
public class TypedKey<T> {
    private final String key;
    private final Class<T> type;

    private TypedKey(String key, Class<T> type) {
        this.key = key;
        this.type = type;
    }

    public static <T> TypedKey<T> create(String key, Class<T> type) {
        return new TypedKey<>(key, type);
    }

    public String getKey() { return key; }
    public Class<T> getType() { return type; }
}

// Use in MatchContext
public class MatchContext {
    private final Map<String, Object> data = new ConcurrentHashMap<>();

    public <T> void set(TypedKey<T> key, T value) {
        data.put(key.getKey(), value);
    }

    public <T> T get(TypedKey<T> key) {
        return key.getType().cast(data.get(key.getKey()));
    }
}

// Usage
public static final TypedKey<Integer> SCORE = TypedKey.create("score", Integer.class);
context.set(SCORE, 10);
int score = context.get(SCORE); // Type-safe!
```

---

## FILE STRUCTURE ISSUES

### 19. Package Organization
**Priority**: LOW
**Effort**: Medium

- [ ] Move `listeners/protections/GlobalListener.java` up one level or rename package
- [ ] Reorganize `commands` package by feature (lobby, match, admin, player)
- [ ] Flatten `modules/match/components/flag` to `modules/match/components`
- [ ] Add subpackages to `menus` (lobby, match, admin)
- [ ] Create package-info.java for each package

**Current**:
```
commands/
  admin/
  message/

modules/match/components/
  flag/
    FlagComponent.java
```

**Proposed**:
```
commands/
  lobby/
    JoinCommand.java
    LeaveCommand.java
  match/
    StartCommand.java
  admin/
    DebugCommand.java

modules/match/components/
  FlagComponent.java
  TeamComponent.java
  SpawnComponent.java
```

---

### 20. File Naming Inconsistencies
**Priority**: LOW
**Effort**: Low

- [ ] Move `HOLOGRAM_API.md` to docs/ directory
- [ ] Document when to use Manager suffix (shared state) vs no suffix (stateless utility)
- [ ] Establish naming convention document
- [ ] Rename inconsistent files

**Naming Convention**:
- `*Manager` - Singleton managing shared state (LobbyManager, ProfileManager)
- `*Util` / `*Utils` - Stateless utility methods (TextUtil)
- `*Component` - Match components (TeamComponent)
- `*Context` - Data holders (MatchContext, CTFContext)
- `*Phase` - Match phases (WaitingPhase, PVPPhase)

---

## PERFORMANCE CONCERNS

### 21. Unnecessary Object Creation
**Priority**: LOW
**Effort**: Low

- [ ] `TeamComponent.java:86, 143` - Return unmodifiable view instead of copy
- [ ] `Lobby.java:85` - Return unmodifiable view
- [ ] Audit all collection copying in hot paths
- [ ] Use StringBuilder in loops
- [ ] Cache immutable computed values

**How to Fix**:
```java
// Instead of
public List<String> getItems() {
    return new ArrayList<>(items); // Creates copy every call
}

// Use
public List<String> getItems() {
    return Collections.unmodifiableList(items);
}

// Or if you need defensive copy
private List<String> cachedCopy;
private long lastModified;

public List<String> getItems() {
    long currentMod = getModificationCount();
    if (cachedCopy == null || lastModified != currentMod) {
        cachedCopy = new ArrayList<>(items);
        lastModified = currentMod;
    }
    return cachedCopy;
}
```

---

### 22. Synchronous I/O in Game Loop
**Priority**: MEDIUM
**Effort**: Medium

- [ ] `LobbyManager.java:263-296` - Move world copying to async task
- [ ] Show loading indicator to player
- [ ] Use CompletableFuture for async operations
- [ ] Add timeout for world copying
- [ ] Handle async failures gracefully

**How to Fix**:
```java
public CompletableFuture<World> generateLobbyWorld(Map map) {
    return CompletableFuture.supplyAsync(() -> {
        // Copy world on async thread
        File sourceFolder = map.getWorld().getWorldFolder();
        File destFolder = new File(Bukkit.getWorldContainer(), worldName);

        try {
            copyFolder(sourceFolder, destFolder);
            return worldName;
        } catch (IOException e) {
            throw new CompletionException("Failed to copy world", e);
        }
    }, asyncExecutor).thenApplyAsync(worldName -> {
        // Load world on main thread
        return Bukkit.createWorld(new WorldCreator(worldName));
    }, task -> Bukkit.getScheduler().runTask(Main.getInstance(), task));
}

// Usage
player.sendMessage("Generating lobby world...");
generateLobbyWorld(map).thenAccept(world -> {
    player.sendMessage("World ready!");
    player.teleport(world.getSpawnLocation());
}).exceptionally(ex -> {
    player.sendMessage("Failed to generate world: " + ex.getMessage());
    return null;
});
```

---

### 23. Inefficient Collection Usage
**Priority**: LOW
**Effort**: Low

- [ ] Audit HashSet usage with Location (equals/hashCode expensive)
- [ ] Replace LinkedHashMap with HashMap where order doesn't matter
- [ ] Use appropriate concurrent collections
- [ ] Consider using primitive collections (trove4j, fastutil)

**How to Fix**:
```java
// Instead of HashSet<Location> (expensive equals)
Set<Location> protectedBlocks = new HashSet<>();

// Use
Set<BlockPosition> protectedBlocks = new HashSet<>();

record BlockPosition(int x, int y, int z, String world) {
    static BlockPosition from(Location loc) {
        return new BlockPosition(
            loc.getBlockX(),
            loc.getBlockY(),
            loc.getBlockZ(),
            loc.getWorld().getName()
        );
    }
}
```

---

## BEST PRACTICES VIOLATIONS

### 24. Improper Use of Static Blocks
**Priority**: LOW
**Effort**: Low

- [X] `Main.java:73-92` - Move config schema registration to explicit method *(Done: registerConfigs() called from onEnable())*
- [X] Call from onEnable() with proper error handling
- [ ] Document initialization order

**How to Fix**:
```java
// Remove static block
static {
    ConfigRegistry.registerSchema("abilities", AbilitiesConfigSchema.class);
    // ...
}

// Replace with
@Override
public void onEnable() {
    try {
        registerConfigSchemas();
    } catch (Exception e) {
        getSLF4JLogger().error("Failed to register config schemas", e);
        getServer().getPluginManager().disablePlugin(this);
        return;
    }
    // ... rest of onEnable
}

private void registerConfigSchemas() {
    ConfigRegistry.registerSchema("abilities", AbilitiesConfigSchema.class);
    ConfigRegistry.registerSchema("ctf", CTFConfigSchema.class);
    // ... others
}
```

---

### 25. Mutable Static State
**Priority**: MEDIUM
**Effort**: Low

- [ ] `Main.java:102` - Move debug flag to instance field
- [ ] `GlobalListener.java:31` - Make blacklistedInteractionBlocks private and unmodifiable
- [ ] Search for all mutable static fields
- [ ] Make immutable or instance-scoped

**How to Fix**:
```java
// Main.java
private boolean debug = false; // Instance field

public boolean isDebugEnabled() {
    return debug;
}

public void setDebugEnabled(boolean debug) {
    this.debug = debug;
}

// GlobalListener.java
private static final Set<Material> BLACKLISTED_INTERACTION_BLOCKS =
    Set.of(
        Material.CHEST,
        Material.BARREL,
        // ... others
    );

public static Set<Material> getBlacklistedInteractionBlocks() {
    return BLACKLISTED_INTERACTION_BLOCKS; // Already unmodifiable from Set.of()
}
```

---

### 26. Missing Documentation
**Priority**: LOW
**Effort**: High

- [ ] Add JavaDoc to all public methods (currently ~20%)
- [ ] Document complex algorithms (team sorting, area protection)
- [ ] Create package-info.java for each package
- [ ] Add inline comments for non-obvious code
- [ ] Generate JavaDoc HTML and review

**How to Fix**:
```java
/**
 * Protects a rectangular area by preventing block modifications.
 *
 * <p>The protection area extends from {@code radius} blocks in all horizontal
 * directions from the center, and {@code height} blocks vertically (both up and down).
 *
 * <p>Protected blocks are stored in a spatial index for efficient lookup during
 * block events. Protection is permanent until explicitly removed.
 *
 * @param center the center location of the protection area (must have valid world)
 * @param radius the horizontal distance in blocks (must be >= 0)
 * @param height the vertical distance in blocks (must be >= 0)
 * @throws IllegalArgumentException if any parameter is invalid
 * @see #unprotectArea(Location, int, int)
 */
public void protectArea(Location center, int radius, int height) {
    // Implementation
}
```

---

### 27. Debug Code in Production
**Priority**: LOW
**Effort**: Low

- [ ] `SkinEditMenu.java:36` - Remove System.out.println
- [ ] `TextUtil.java:159, 164` - Remove commented debug statements
- [ ] Search for all System.out/System.err calls
- [ ] Use proper logging with levels
- [ ] Ensure Main.debugLog() is truly conditional

**How to Fix**:
```bash
# Find all System.out/err
grep -r "System\.out\|System\.err" src/

# Replace with
Main.debugLog("[SkinEditMenu] Opening skin edit menu for " + player.getName());

# Remove commented code
git grep "//.*System\.out" src/ | cut -d: -f1 | sort -u
```

---

### 28. Inconsistent Code Style
**Priority**: LOW
**Effort**: Low (automated)

- [ ] Download and configure Google Java Format
- [ ] Run on entire codebase
- [ ] Add pre-commit hook to enforce
- [ ] Configure IDE to use same formatter
- [ ] Add checkstyle plugin to Maven

**How to Fix**:
```bash
# Install google-java-format
# Download from https://github.com/google/google-java-format/releases

# Format all files
java -jar google-java-format.jar --replace $(find src -name "*.java")

# Add to pom.xml
<plugin>
    <groupId>com.spotify.fmt</groupId>
    <artifactId>fmt-maven-plugin</artifactId>
    <version>2.21.1</version>
    <executions>
        <execution>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
</plugin>

# Run format check
mvn fmt:check

# Auto-format
mvn fmt:format
```

---

## ERROR HANDLING ISSUES

### 29. Generic Exception Catching
**Priority**: MEDIUM
**Effort**: Low

- [ ] `GlobalListener.java` - Catch specific exceptions (7 occurrences)
- [ ] `Match.java` - Catch specific exceptions in lifecycle
- [ ] Audit all catch(Exception) blocks
- [ ] Let unexpected exceptions bubble to global handler
- [ ] Add UncaughtExceptionHandler

**How to Fix**:
```java
// BAD
try {
    performDatabaseOperation();
    performNetworkOperation();
    performFileOperation();
} catch (Exception e) {
    e.printStackTrace(); // What went wrong?
}

// GOOD
try {
    performDatabaseOperation();
} catch (SQLException e) {
    Main.severe("Database operation failed: " + e.getMessage());
    // Handle database-specific recovery
} catch (IOException e) {
    Main.severe("Network operation failed: " + e.getMessage());
    // Handle network-specific recovery
}

// Global handler in Main
Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
    Main.severe("Uncaught exception in thread " + thread.getName());
    throwable.printStackTrace();
});
```

---

### 30. Silent Failures
**Priority**: MEDIUM
**Effort**: Low

- [ ] `LobbyManager.java:286-287` - Check file deletion return value
- [ ] `HoloCommand.java:57, 712` - Log NumberFormatException
- [ ] Search for ignored return values
- [ ] Preserve interrupt status when catching InterruptedException

**How to Fix**:
```java
// Check return values
if (!file.delete()) {
    Main.warn("Failed to delete file: " + file.getAbsolutePath());
}

// Don't ignore exceptions
try {
    int value = Integer.parseInt(input);
} catch (NumberFormatException e) {
    Main.warn("Invalid number format: " + input);
    player.sendMessage("Please enter a valid number");
    return;
}

// Preserve interrupt status``
try {
    Thread.sleep(1000);``
} catch (InterruptedException e) {
    Thread.currentThread().interrupt(); // IMPORTANT
    Main.warn("Task interrupted");
}
```

---

## TESTING CONCERNS

### 31. Untestable Code
**Priority**: MEDIUM
**Effort**: High

- [ ] Introduce interfaces for managers
- [ ] Use constructor injection instead of getInstance()
- [ ] Create Bukkit API wrappers/abstractions
- [X] Add dependency injection framework
- [ ] Make methods testable (pure functions where possible)

**How to Fix**:
```java
// Create interfaces
public interface IProfileManager {
    Profile getProfile(UUID playerId);
    void saveProfile(Profile profile);
}

public class ProfileManager implements IProfileManager {
    // Implementation
}

// Use constructor injection
public class Lobby {
    private final IProfileManager profileManager;
    private final ITeamManager teamManager;

    public Lobby(IProfileManager profileManager, ITeamManager teamManager) {
        this.profileManager = profileManager;
        this.teamManager = teamManager;
    }
}

// Testing becomes easy
@Test
void testLobbyTeamAssignment() {
    IProfileManager mockProfileManager = mock(IProfileManager.class);
    ITeamManager mockTeamManager = mock(ITeamManager.class);

    Lobby lobby = new Lobby(mockProfileManager, mockTeamManager);

    // Test in isolation
}
```

---

### 32. No Test Coverage
**Priority**: HIGH
**Effort**: High

- [ ] Add test dependencies (JUnit 5, Mockito, MockBukkit)
- [ ] Create test directory structure
- [ ] Write tests for critical business logic (see priority tiers below):
  - **Tier 1 — Pure logic, no Bukkit mocking needed:**
  - [x] `TeamComponent.sortTeams()` — preference handling, max team size, balancing odd counts, all-prefer-one-team edge case
  - [ ] `ScoringComponent` — addScore, getTeamWithHighestScore, isTied, resetScores, win threshold
  - [ ] `CTFScore` — nextScore/previousScore circular progression, asNumber, fromNumber
  - [ ] `CapturePoint.handleCaptureLogic()` — progress calc, player advantage multiplier, decay, contesting
  - [ ] `LobbyManager.generateLobbyId()` — 6-char format, uniqueness, collision loop
  - [ ] `GearBuilder.generateUniqueId()` — ID generation, collision avoidance
  - [ ] `BuildingComponent` — canPlaceBlock (height limits, whitelist), canBreakBlock (team protection), isProtected
  - [ ] `Template` — allPointsValid, getPoint cache lookup, rebuildCache, copyPoints deep copy
  - [ ] `Utils` — clamp, toRoman, sphereAround
  - [ ] `TextUtil` — fileFormat, removeDecorAndColor, convertLegacyToMiniMessage, deformat, asParam
  - [ ] `StatsContainer` — add, increment, getGlobal aggregation, getClassStatsGlobal cross-gamemode
  - [ ] `Profile` — addCoins, addLevel
  - **Tier 2 — Some Bukkit deps, moderate mocking:**
  - [ ] `Lobby.lobbyCheck()` — player count thresholds, countdown start/stop triggers
  - [ ] `LobbyCountdown.announceCountdown()` — frequency logic (every second <= 5, every 10 otherwise)
  - [ ] `Match.nextPhase()` — phase index progression, end-of-phases handling
  - [ ] `FlagComponent.getBlockFaceFromYaw()` — yaw-to-BlockFace conversion
  - [ ] `FlagComponent.getYawFromDirection()` — direction calculation between locations
  - [ ] `CapturePoint.updateGlassVisualProgress()` — block conversion ratios
  - [ ] `ExperienceController` — percentProgressNextLevel, expTilNextLevel (needs implementation first)
  - [ ] `GearBuilder.getArmorSlotGroup()` — GearType to slot mapping
  - **Tier 3 — Heavy mocking (lower priority):**
  - [ ] Match start/end component lifecycle ordering
  - [ ] Lobby join/leave/rejoin state consistency
  - [ ] Flag pickup/drop/return state machine
  - [ ] UltimateComponent safe location validation
- [ ] Set up CI pipeline with test execution
- [ ] Add code coverage reporting (JaCoCo)
- [ ] Target 60%+ coverage for business logic

**How to Fix**:
```xml
<!-- Add to pom.xml -->
<dependencies>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <version>5.10.1</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.mockito</groupId>
        <artifactId>mockito-core</artifactId>
        <version>5.7.0</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>com.github.seeseemelk</groupId>
        <artifactId>MockBukkit-v1.21</artifactId>
        <version>3.94.0</version>
        <scope>test</scope>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.jacoco</groupId>
            <artifactId>jacoco-maven-plugin</artifactId>
            <version>0.8.11</version>
            <executions>
                <execution>
                    <goals>
                        <goal>prepare-agent</goal>
                    </goals>
                </execution>
                <execution>
                    <id>report</id>
                    <phase>test</phase>
                    <goals>
                        <goal>report</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

```java
// Example test
class TeamComponentTest {
    private TeamComponent<CTFTeam, CTFContext> teamComponent;
    private CTFContext context;

    @BeforeEach
    void setUp() {
        context = new CTFContext();
        teamComponent = new TeamComponent<>(2, 10); // 2 teams, max 10 per team
    }

    @Test
    void testTeamBalancing() {
        // Arrange
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        // Act
        teamComponent.assignPlayerToTeam(player1, CTFTeam.RED);
        teamComponent.assignPlayerToTeam(player2, CTFTeam.RED);

        // Assert
        assertEquals(2, teamComponent.getTeamPlayers(CTFTeam.RED).size());
        assertTrue(teamComponent.getTeamPlayers(CTFTeam.BLUE).isEmpty());
    }
}
```

---

## SECURITY/SAFETY ISSUES

### 33. Unrestricted Player Input
**Priority**: MEDIUM
**Effort**: Low

- [ ] Audit all command parameters
- [ ] Validate and sanitize player input
- [ ] Use whitelist for world names and IDs
- [ ] Check for path traversal in file operations
- [ ] Limit string lengths

**How to Fix**:
```java
// Validate IDs
private static final Pattern VALID_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");

public void createTemplate(String templateId, Player creator) {
    if (!VALID_ID_PATTERN.matcher(templateId).matches()) {
        creator.sendMessage("Invalid template ID. Use only letters, numbers, underscore, and dash (max 32 chars)");
        return;
    }
    // ... rest of method
}

// Sanitize file paths
private File getTemplateFile(String templateId) {
    String sanitized = templateId.replaceAll("[^a-zA-Z0-9_-]", "");
    File file = new File(templateDir, sanitized + ".json");

    // Prevent path traversal
    try {
        if (!file.getCanonicalPath().startsWith(templateDir.getCanonicalPath())) {
            throw new SecurityException("Path traversal attempt detected");
        }
    } catch (IOException e) {
        throw new RuntimeException("Path validation failed", e);
    }

    return file;
}
```

---

### 34. Potential Command Injection
**Priority**: MEDIUM
**Effort**: Low

- [ ] Audit all file path construction from user input
- [ ] Use Path.normalize() and validation
- [ ] Never execute shell commands with user input
- [ ] Validate template IDs, map IDs, world names

**How to Fix**: See #33 above - same solution

---

## QUICK WINS (Easy, High Impact)

These are low-effort changes with high impact that should be done first:

1. **Add input validation** to all public methods (1-2 hours)
2. ~~Fix race condition in Lobby.java** by using ConcurrentHashMap (30 min)~~
3. **Extract magic numbers** to constants (2-3 hours)
4. **Fix null checks** ordering (1 hour)
5. ~~Remove System.out.println** calls (30 min)~~
6. **Add JavaDoc to top 20 most-used public methods** (2-3 hours)
7. ~~**Fix deprecated method cleanup** (30 min)~~
8. **Add @NotNull/@Nullable annotations** (2-3 hours)
9. ~~Fix hardcoded "ideas" world name (15 min)~~
10. **Check file deletion return values** (1 hour)

---

## LONG-TERM IMPROVEMENTS

These require significant effort but will greatly improve maintainability:

1. **Implement test suite** - Start with business logic (2-4 weeks)
2. **Refactor Main.java** - Extract managers (1 week)
3. **Complete TDM/KOTH** or remove unfinished features (2-4 weeks)
4. ~~**Introduce dependency injection** - Reduce singleton usage (2-3 weeks)~~
5. **Fix tight coupling** - Use interfaces and events (1-2 weeks)
6. **Performance profiling** - Profile and optimize hot paths (1 week)
7. **Async world generation** - Non-blocking world operations (3-5 days)
8. **Comprehensive JavaDoc** - Document entire public API (1-2 weeks)

---

## HOW TO USE THIS TRACKER

1. **Pick a category** to work on (start with Quick Wins)
2. **Check off items** as you complete them using `- [x]`
3. **Commit regularly** with references to this file
4. **Update progress overview** percentages periodically
5. **Add notes** about what you changed below each item
6. **Create GitHub issues** for items you want to track separately

---

## NOTES

- This tracker was generated on 2025-12-14
- Based on analysis of 251 Java files
- Prioritization is subjective - adjust based on your needs
- Some issues may have been addressed since analysis
- Add new issues as you discover them

---

## COMPLETED ITEMS
- #1: Store and cancel world controller task (Main.java taskTracker)
- #2: Race conditions in Lobby - ConcurrentHashMap, handleTeamSelection (refactored away), getTeamPreferenceCount (refactored away), startCountdown guard fixed
- #3: Verify all players left before world unload (LobbyManager closeLobby teleports players)
- #6: Extract sound pitch constants in Main.java
- #7: Move config schema registration from static block to registerConfigs() method
- #8/#15: Service locator pattern via PluginServices (partial DI)
- QW 2: Fix race condition in Lobby.java by using ConcurrentHashMap
- QW 5: Remove System.out.println calls
- QW 7: Fix deprecated method cleanup
- QW 9: Fix hardcoded "ideas" world name
- LT 4: Introduce dependency injection (PluginServices service locator)

# Definitive Guide: Which Managers Need DI vs Singleton

## The Simple Rules

### Use DI if ANY of these are true:
1. ✅ **Has mutable state** that changes during gameplay
2. ✅ **Has business logic** (more than just simple lookups)
3. ✅ **Has dependencies** on other managers
4. ✅ **Needs testing** (complex enough to warrant unit tests)
5. ✅ **Extends CRUDManager** (manages data)

### Keep Singleton if ALL of these are true:
1. ✅ **Stateless** or immutable after initialization
2. ✅ **No business logic** (just registry/lookups)
3. ✅ **Framework/library** class you don't control
4. ✅ **Simple utility** that never needs testing

---

## Your Managers - Definitive List

### 🔴 MUST USE DI (Critical - Business Logic)

#### 1. **LobbyManager** ⚠️ HIGH PRIORITY
```java
// Current: Singleton
private final Set<Lobby> lobbies;  // Mutable state
private final ConcurrentHashMap<Player, Lobby> playerLobbies;  // Mutable state
```

**Why DI**:
- ✅ Mutable state (lobbies, playerLobbies, scheduledLobbies)
- ✅ Complex business logic (lobby creation, world generation)
- ✅ Dependencies (uses MapManager, RejoinManager, SpawnManager)
- ✅ Needs testing (complex lifecycle management)

**Verdict**: **ABSOLUTELY NEEDS DI** - This is core business logic

---

#### 2. **ProfileManager** ⚠️ HIGH PRIORITY
```java
@AutoRegister
public class ProfileManager extends CRUDManager<Profile>
```

**Why DI**:
- ✅ Extends CRUDManager (manages player data)
- ✅ Mutable state (profiles change constantly)
- ✅ Business logic (profile creation, updates)
- ✅ Needs testing (data persistence logic)

**Verdict**: **ABSOLUTELY NEEDS DI** - Already partially migrated!

---

#### 3. **MapManager** ⚠️ HIGH PRIORITY
```java
@AutoRegister
public class MapManager extends CRUDManager<Map>
```

**Why DI**:
- ✅ Extends CRUDManager
- ✅ Mutable state (maps collection)
- ✅ Business logic (map filtering by gamemode)
- ✅ Needs testing

**Verdict**: **ABSOLUTELY NEEDS DI**

---

#### 4. **TemplateManager** ⚠️ HIGH PRIORITY
```java
@AutoRegister
public class TemplateManager extends CRUDManager<Template>
```

**Why DI**:
- ✅ Extends CRUDManager
- ✅ Mutable state (templates collection)
- ✅ Business logic (premade template generation)
- ✅ Needs testing

**Verdict**: **ABSOLUTELY NEEDS DI**

---

#### 5. **ClassesManager** ⚠️ HIGH PRIORITY
```java
@AutoRegister
public class ClassesManager extends CRUDManager<Classes>
```

**Why DI**:
- ✅ Extends CRUDManager
- ✅ Mutable state (classes collection)
- ✅ Business logic (class loading with traits)
- ✅ Needs testing

**Verdict**: **ABSOLUTELY NEEDS DI**

---

#### 6. **HologramManager** ⚠️ HIGH PRIORITY
```java
@AutoRegister
public class HologramManager extends CRUDManager<Hologram> {
    private final Map<String, TextDisplay> activeDisplays;  // Mutable state
```

**Why DI**:
- ✅ Extends CRUDManager
- ✅ Mutable state (activeDisplays, packets)
- ✅ Complex business logic (packet management)
- ✅ Needs testing

**Verdict**: **ABSOLUTELY NEEDS DI**

---

#### 7. **SkinRegistry** ⚠️ HIGH PRIORITY
```java
@AutoRegister
public class SkinRegistry extends CRUDManager<Skin>
```

**Why DI**:
- ✅ Extends CRUDManager
- ✅ Mutable state (skins collection)
- ✅ Business logic (default skin loading)
- ✅ Needs testing

**Verdict**: **ABSOLUTELY NEEDS DI**

---

### 🟡 SHOULD USE DI (State Management)

#### 8. **SidebarManager**
```java
private final HashMap<Player, SidebarGroup> playerSidebarGroups;  // Mutable state
```

**Why DI**:
- ✅ Mutable state (player sidebars change constantly)
- ⚠️ Simple logic (just add/remove/get)
- ⚠️ No dependencies
- ✅ Should be testable

**Verdict**: **USE DI** - Has mutable state that changes during gameplay

---

#### 9. **RejoinManager**
```java
private final ConcurrentHashMap<UUID, RejoinData> rejoinData;  // Mutable state
```

**Why DI**:
- ✅ Mutable state (rejoin data changes)
- ✅ Business logic (tracking disconnects, timeouts)
- ⚠️ No dependencies
- ✅ Should be testable

**Verdict**: **USE DI** - Has mutable state and business logic

---

#### 10. **SpawnManager**
```java
private final Map<UUID, SlingChargeData> chargingPlayers;  // Mutable state
private final Map<UUID, Long> slingCooldowns;  // Mutable state
```

**Why DI**:
- ✅ Mutable state (charging players, cooldowns)
- ✅ Complex business logic (sling mechanics)
- ✅ Dependencies (uses ProfileManager, GUIManager)
- ✅ Should be testable (sling mechanics are complex)
- **BUT**: It's also a Listener

**Verdict**: **USE DI** - Inject ProfileManager and GUIManager instead of getInstance()

---

### 🟢 KEEP AS SINGLETON (Legitimate Cases)

#### 11. **TraitRegistry** ✅ SINGLETON IS FINE
```java
private static final Map<String, Trait> registry;  // Immutable after init
public static void register(String type, Trait trait)
public static Trait get(String type)
```

**Why Singleton Is Okay**:
- ✅ **Immutable after initialization** (loaded once at startup)
- ✅ **No business logic** (just lookups)
- ✅ **No mutable state** during gameplay
- ✅ **Doesn't need testing** (trivial get/put)
- ✅ **Global registry** by design
- ✅ **Must initialize before ClassesManager** (initialization order dependency)

**Verdict**: **KEEP SINGLETON** - Classic registry pattern, perfectly fine

**Note**: This is initialized BEFORE CRUD in Main.java specifically so ClassesManager can use it. Moving to DI would complicate initialization order.

---

#### 12. **ButtonManager** ✅ ALREADY USING DI!
```java
public class ButtonManager {
    private final String contextId;

    // NOT a singleton! Each context creates its own
    public ButtonManager(String contextId) {
        this.contextId = contextId;
    }
}
```

**Why It's Already Good**:
- ✅ **Already uses composition/DI**
- ✅ Each lobby/match has its own ButtonManager
- ✅ No singleton pattern
- ✅ Proper lifecycle management

**Verdict**: **NO CHANGES NEEDED** - Already following best practices!

---

#### 13. **GUIManager** (from MenuAPI) ✅ SINGLETON IS FINE
```java
// From external library: me.mortaldev.menuapi.GUIManager
GUIManager.getInstance().openGUI(menu, player);
```

**Why Singleton Is Okay**:
- ✅ **External library** you don't control
- ✅ **Framework-level utility** (like Bukkit's plugin manager)
- ✅ **Stateless** (just opens GUIs)
- ✅ **No business logic** in your code
- ✅ **Doesn't need testing** (it's the library's responsibility)

**Verdict**: **KEEP SINGLETON** - It's a framework class, perfectly fine

---

#### 14. **Main.getInstance()** ✅ SINGLETON IS FINE
```java
public class Main extends JavaPlugin {
    private static Main instance;

    public static Main getInstance() {
        return instance;
    }
}
```

**Why Singleton Is Okay**:
- ✅ **Framework requirement** (Bukkit creates it)
- ✅ **You don't control the lifecycle**
- ✅ **Plugin instance** needed by Bukkit API
- ✅ **Standard pattern** in all Bukkit plugins

**Verdict**: **KEEP SINGLETON** - Required by framework

---

### ❓ NOT ENOUGH INFO (Need to Check)

These managers exist but I need to see their code to decide:

- **SpectatorManager**
- **SpectatorCameraManager**
- **DummyEntityManager**
- **UltimateManager**
- **MessageManager**
- **SkinSetRegistry**

---

## Summary Table

| Manager | Current | Should Be | Priority | Reason |
|---------|---------|-----------|----------|--------|
| **LobbyManager** | Singleton | **DI** | 🔴 Critical | Mutable state, business logic, dependencies |
| **ProfileManager** | Hybrid | **DI** | 🔴 Critical | CRUDManager, already partially migrated |
| **MapManager** | Singleton | **DI** | 🔴 Critical | CRUDManager, mutable state |
| **TemplateManager** | Singleton | **DI** | 🔴 Critical | CRUDManager, mutable state |
| **ClassesManager** | Singleton | **DI** | 🔴 Critical | CRUDManager, mutable state |
| **HologramManager** | Singleton | **DI** | 🔴 Critical | CRUDManager, complex logic |
| **SkinRegistry** | Singleton | **DI** | 🔴 Critical | CRUDManager, mutable state |
| **SidebarManager** | Singleton | **DI** | 🟡 Important | Mutable state during gameplay |
| **RejoinManager** | Singleton | **DI** | 🟡 Important | Mutable state, business logic |
| **SpawnManager** | Singleton | **DI** | 🟡 Important | Mutable state, dependencies |
| **TraitRegistry** | Singleton | **Singleton** | ✅ Keep | Immutable registry, initialization order |
| **ButtonManager** | Instance | **Already DI** | ✅ Keep | Already following best practices |
| **GUIManager** | Singleton | **Singleton** | ✅ Keep | External library, framework class |
| **Main** | Singleton | **Singleton** | ✅ Keep | Framework requirement |

---

## Migration Priority

### Phase 1: CRUD Managers (Easiest, Highest Impact)
These all extend CRUDManager, so they follow the same pattern:

1. ProfileManager ✅ (Already started!)
2. MapManager
3. TemplateManager
4. ClassesManager
5. HologramManager
6. SkinRegistry

**Why first**: They all use the same pattern, so once you do one, the rest are easy.

### Phase 2: State Managers (Medium Difficulty)
3. LobbyManager (Most complex, but highest value)
4. SidebarManager
5. RejoinManager

### Phase 3: Listener-Managers (Tricky)
6. SpawnManager (It's both a listener AND has state)

**Why last**: These are trickier because they're also event listeners.

---

## The Key Insight

**You asked**: "I'm still failing to understand what needs to be DI and why"

**The answer**: Look at what CHANGES during gameplay:

```
Does it store player data that changes during the game?
  YES → DI
  NO  → Check next question

Does it manage game state (lobbies, matches, teams)?
  YES → DI
  NO  → Check next question

Is it just a lookup table that's loaded once and never changes?
  YES → Singleton is fine
  NO  → DI
```

**Examples**:
- **ProfileManager**: Player levels change → **DI**
- **LobbyManager**: Lobbies are created/destroyed → **DI**
- **TraitRegistry**: Traits are loaded once, never change → **Singleton OK**
- **GUIManager**: Just opens menus, no state → **Singleton OK**

---

## Practical Example: SpawnManager

Let's fix SpawnManager as an example:

### Before (Singleton with hidden dependencies):
```java
public class SpawnManager implements ISidebarContext, Listener {
    private SpawnManager() {}  // Singleton

    public void openSpawnMenu(Player player) {
        // Hidden dependencies!
        GUIManager.getInstance().openGUI(new PlayMenu(), player);
        Profile profile = ProfileManager.getInstance().getByIDCreate(uuid);
    }
}
```

### After (DI):
```java
public class SpawnManager implements ISidebarContext, Listener {
    private final IProfileManager profileManager;
    private final GUIManager guiManager;

    // Explicit dependencies!
    public SpawnManager(IProfileManager profileManager, GUIManager guiManager) {
        this.profileManager = profileManager;
        this.guiManager = guiManager;
    }

    public void openSpawnMenu(Player player) {
        // Uses injected dependencies
        guiManager.openGUI(new PlayMenu(), player);
        Profile profile = profileManager.getByIDCreate(uuid);
    }
}

// In Main.java
SpawnManager spawnManager = new SpawnManager(profileManager, GUIManager.getInstance());
```

**What changed**:
- ✅ ProfileManager is injected (DI)
- ✅ GUIManager is injected (but it's still the singleton - that's fine!)
- ✅ Dependencies are explicit
- ✅ Testable (can mock ProfileManager)

---

## Your Specific Question About GUIManager

**You asked**: "How do I get GUIManager instance in SpawnManager?"

**Answer**: **Inject it via constructor, but it's okay that it's still a singleton!**

```java
// In Main.java
IProfileManager profileManager = new ProfileManager(...);  // DI
GUIManager guiManager = GUIManager.getInstance();          // Singleton (OK!)

SpawnManager spawnManager = new SpawnManager(
    profileManager,  // Injected DI instance
    guiManager       // Injected singleton instance
);
```

**Key point**: You're still using constructor injection (DI pattern), even though GUIManager itself is a singleton. The important part is that SpawnManager doesn't call `getInstance()` itself - the dependency is explicit.

---

## Bottom Line

**Use DI for**:
- ✅ Any CRUDManager (ProfileManager, MapManager, etc.)
- ✅ Anything with mutable state that changes during gameplay
- ✅ Business logic managers (LobbyManager, etc.)

**Keep Singleton for**:
- ✅ Main.getInstance() (framework requirement)
- ✅ GUIManager.getInstance() (external library)
- ✅ TraitRegistry (immutable registry)

**Not everything needs to be DI!** Only the stuff that:
1. Changes during gameplay
2. Has business logic
3. Needs testing

---

## Next Steps

1. **Start with ProfileManager** (already partially done)
2. **Then do the other CRUD managers** (same pattern)
3. **Then tackle LobbyManager** (most complex)
4. **Leave TraitRegistry and GUIManager as singletons** (they're fine)

Focus on the **red/yellow** managers in the table above. Everything else can stay as-is.

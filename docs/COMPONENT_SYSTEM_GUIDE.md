# Component-Based Match System - Complete Guide

## Table of Contents
1. [Overview](#overview)
2. [Core Architecture](#core-architecture)
3. [Creating a Match](#creating-a-match)
4. [Creating Components](#creating-components)
5. [Creating Phases](#creating-phases)
6. [Using MatchContext](#using-matchcontext)
7. [Complete Example: CTF](#complete-example-ctf)
8. [Best Practices](#best-practices)
9. [Troubleshooting](#troubleshooting)

---

## Overview

The component-based match system separates game logic into **reusable components** that communicate through a **shared context**. This makes game modes easier to build, test, and maintain.

### Key Concepts

**Match** - Orchestrates components and phases
**Component** - Handles a specific game mechanic (teams, flags, scoring, etc.)
**Phase** - Represents a stage of the match (build phase, PVP phase, etc.)
**Context** - Shared data storage and component registry

### Architecture Diagram

```
Match<CTFContext>
    ├── Context (CTFContext)
    │   ├── Component Registry
    │   └── Data Storage
    ├── Components
    │   ├── TeamComponent
    │   ├── FlagComponent
    │   └── ScoringComponent
    └── Phases
        ├── CTFBuildPhase
        └── CTFPVPPhase
```

---

## Core Architecture

### 1. Match Class

The `Match<T extends MatchContext>` class is the foundation. It:
- Manages the component lifecycle
- Executes phases in order
- Provides the context to everything

```java
public class Match<T extends MatchContext> {
    protected final T context;
    protected final List<IMatchComponent<T>> components;
    protected final List<MatchPhase<T>> phases;

    public void start() { /* Initialize & start components, begin first phase */ }
    public void end() { /* End phase, cleanup components */ }
    public void nextPhase() { /* Move to next phase */ }
}
```

### 2. MatchContext

The context is the **communication hub**. It provides:
- Component registry (find components by ID)
- Data storage (share temporary data)
- Quick access to lobby and world

```java
public class MatchContext {
    // Get a component
    Optional<TeamComponent> getComponent(String id);

    // Store/retrieve data
    void setData(String key, Object value);
    <T> Optional<T> getData(String key);

    // Access resources
    Lobby getLobby();
    World getWorld();
}
```

### 3. IMatchComponent

Components implement the `IMatchComponent<T>` interface with a lifecycle:

```java
public interface IMatchComponent<T extends MatchContext> {
    String getComponentId();           // Unique ID like "team" or "flag"

    void initialize(T context);        // Setup data structures
    void start(T context);             // Spawn entities, start timers
    void end(T context);               // Stop timers, save data
    void cleanup(T context);           // Remove entities, clear data
}
```

### 4. MatchPhase

Phases implement the `MatchPhase<T>` interface:

```java
public interface MatchPhase<T extends MatchContext> {
    void start(T context);   // Begin the phase
    void end(T context);     // End the phase
    String getPhaseName();   // Name for logging
}
```

---

## Creating a Match

### Step 1: Create a Context (Optional)

Extend `MatchContext` for game-specific helper methods:

```java
public class CTFContext extends MatchContext {

    public CTFContext(Lobby lobby) {
        super(lobby);
    }

    // Helper methods for type-safe component access
    public TeamComponent<CTFTeam, CTFContext> getTeamComponent() {
        return getComponent("team").orElse(null);
    }

    public FlagComponent<CTFTeam, CTFContext> getFlagComponent() {
        return getComponent("flag").orElse(null);
    }
}
```

### Step 2: Create Your Match Class

Extend `Match` and initialize components + phases:

```java
public class CTFMatch extends Match<CTFContext> {

    private TeamComponent<CTFTeam, CTFContext> teamComponent;
    private FlagComponent<CTFTeam, CTFContext> flagComponent;
    private ScoringComponent<CTFTeam, CTFContext> scoringComponent;

    public CTFMatch(Lobby lobby) {
        super(lobby, new CTFContext(lobby));

        initializeComponents();
        addPhase(new CTFBuildPhase());
        addPhase(new CTFPVPPhase());
    }

    private void initializeComponents() {
        // 1. Create and configure components
        teamComponent = new TeamComponent<>(
            CTFTeam.class,
            maxPlayersPerTeam
        );

        flagComponent = new FlagComponent<>(
            CTFTeam.class,
            flagDisplayHeight,
            enableAutoReturn,
            autoReturnTime,
            sneakReturnTime,
            sneakReturnRadius,
            preventSneakReturnFinalSeconds
        );

        scoringComponent = new ScoringComponent<>(
            CTFTeam.class,
            pointsToWin,
            pointsPerCapture,
            allowDraw
        );

        // 2. Set up callbacks
        flagComponent.setCaptureCallback(this::onFlagCaptured);
        scoringComponent.setWinCallback(this::onTeamWin);

        // 3. Add components to match (registers them in context)
        addComponent(teamComponent);
        addComponent(flagComponent);
        addComponent(scoringComponent);
    }

    private void onFlagCaptured(CTFTeam attackingTeam, CTFTeam defendingTeam, Player carrier) {
        scoringComponent.addScore(attackingTeam);
        lobby.broadcast("Team " + attackingTeam + " scored!");
    }

    private void onTeamWin(CTFTeam winningTeam) {
        lobby.broadcast("Team " + winningTeam + " wins!");
        end();
    }
}
```

### Step 3: Register in Gamemode Enum

```java
public enum Gamemode {
    CTF("Capture the Flag", 12, 4, Material.RED_BANNER, descriptions);

    public Match<?> createMatch(Lobby lobby) {
        return switch (this) {
            case CTF -> new CTFMatch(lobby);
            // Add more game modes here
        };
    }
}
```

---

## Creating Components

### Component Structure

Components follow a standard pattern:

```java
public class ExampleComponent<T extends Enum<T>, C extends MatchContext>
    extends AbstractMatchComponent<C> {

    // Configuration (set in constructor)
    private final Class<T> teamClass;
    private final int someConfig;

    // State (initialized in lifecycle methods)
    private final Map<T, SomeData> componentState;
    private BukkitTask someTask;

    // References to other components
    private TeamComponent<T, C> teamComponent;

    // Callbacks
    private SomeCallback callback;

    public ExampleComponent(Class<T> teamClass, int someConfig) {
        this.teamClass = teamClass;
        this.someConfig = someConfig;
        this.componentState = new EnumMap<>(teamClass);
    }

    @Override
    public String getComponentId() {
        return "example";  // Unique ID
    }

    @Override
    public void initialize(C context) {
        // Initialize data structures
        for (T team : teamClass.getEnumConstants()) {
            componentState.put(team, new SomeData());
        }

        // Get other components
        context.getComponent("team").ifPresent(comp -> {
            this.teamComponent = (TeamComponent<T, C>) comp;
        });
    }

    @Override
    public void start(C context) {
        // Start timers, spawn entities, etc.
        someTask = Bukkit.getScheduler().runTaskTimer(
            Main.getInstance(),
            () -> { /* task logic */ },
            0L,
            20L
        );
    }

    @Override
    public void end(C context) {
        // Stop timers
        if (someTask != null && !someTask.isCancelled()) {
            someTask.cancel();
        }
    }

    @Override
    public void cleanup(C context) {
        // Clear all data
        componentState.clear();
    }

    // Public API methods
    public void doSomething(T team, Player player) {
        // Component logic
    }

    public void setCallback(SomeCallback callback) {
        this.callback = callback;
    }
}
```

### Generic Type Parameters

Components use **two** type parameters:

- `T` - The team enum type (e.g., `CTFTeam`, `KOTHTeam`)
- `C` - The context type (e.g., `CTFContext`, `MatchContext`)

This allows components to work with **any** team-based game mode.

### Example: Simple Scoring Component

```java
public class ScoringComponent<T extends Enum<T>, C extends MatchContext>
    extends AbstractMatchComponent<C> {

    private final Class<T> teamClass;
    private final int pointsToWin;
    private final Map<T, Integer> scores;
    private WinCallback<T> winCallback;

    public ScoringComponent(Class<T> teamClass, int pointsToWin) {
        this.teamClass = teamClass;
        this.pointsToWin = pointsToWin;
        this.scores = new EnumMap<>(teamClass);
    }

    @Override
    public String getComponentId() {
        return "scoring";
    }

    @Override
    public void initialize(C context) {
        // Initialize all scores to 0
        for (T team : teamClass.getEnumConstants()) {
            scores.put(team, 0);
        }
    }

    @Override
    public void start(C context) {
        // Nothing to start
    }

    @Override
    public void end(C context) {
        // Determine winner
        T winner = getTeamWithHighestScore();
        if (winner != null && winCallback != null) {
            winCallback.onWin(winner);
        }
    }

    @Override
    public void cleanup(C context) {
        scores.clear();
    }

    // Public API
    public boolean addScore(T team) {
        int newScore = scores.getOrDefault(team, 0) + 1;
        scores.put(team, newScore);

        if (newScore >= pointsToWin) {
            if (winCallback != null) {
                winCallback.onWin(team);
            }
            return true;
        }
        return false;
    }

    public int getScore(T team) {
        return scores.getOrDefault(team, 0);
    }

    public void setWinCallback(WinCallback<T> callback) {
        this.winCallback = callback;
    }

    @FunctionalInterface
    public interface WinCallback<T> {
        void onWin(T winningTeam);
    }
}
```

---

## Creating Phases

### Phase Structure

Phases handle **UI, announcements, and timing**. They delegate game logic to components.

```java
public class CTFBuildPhase implements MatchPhase<CTFContext> {

    private BukkitTask timerTask;
    private SidebarGroup sidebarGroup;

    @Override
    public void start(CTFContext context) {
        // 1. Get components from context
        TeamComponent<CTFTeam, CTFContext> teamComp =
            context.getTeamComponent();
        SpawnComponent<CTFTeam, CTFContext> spawnComp =
            context.getComponent("spawn").orElse(null);

        // 2. Setup UI (sidebar, titles, etc.)
        setupSidebar(context);

        // 3. Teleport players using components
        for (Player player : context.getLobby().getPlayers()) {
            CTFTeam team = teamComp.getPlayerTeam(player);
            Location spawn = spawnComp.getTeamSpawnLocation(team);
            player.teleport(spawn);
        }

        // 4. Start phase timer
        startCountdown(context);
    }

    @Override
    public void end(CTFContext context) {
        // Cancel timers
        if (timerTask != null && !timerTask.isCancelled()) {
            timerTask.cancel();
        }

        // Clear UI
        sidebarGroup.clear();
    }

    private void startCountdown(CTFContext context) {
        int duration = 30; // seconds

        timerTask = new BukkitRunnable() {
            int remaining = duration;

            @Override
            public void run() {
                if (remaining <= 0) {
                    // Move to next phase
                    Match<?> match = context.getData("match").orElse(null);
                    if (match != null) {
                        match.nextPhase();
                    }
                    cancel();
                    return;
                }

                // Update UI
                updateSidebar(remaining);

                // Announcements
                if (remaining <= 5) {
                    context.getLobby().broadcast(remaining + " seconds remaining!");
                }

                remaining--;
            }
        }.runTaskTimer(Main.getInstance(), 0L, 20L);
    }
}
```

### Phase Responsibilities

**Phases should:**
- ✅ Handle UI (sidebar, titles, tab footer)
- ✅ Manage timers and countdowns
- ✅ Send messages and announcements
- ✅ Coordinate components

**Phases should NOT:**
- ❌ Implement game logic (use components)
- ❌ Directly manage teams, flags, scores, etc.
- ❌ Store game state (use context or components)

---

## Using MatchContext

### Storing Data

Use the context to share data between components and phases:

```java
// Store data
context.setData("match", this);
context.setData("currentRound", 3);
context.setData("flagLocation", location);

// Retrieve data
Match<?> match = context.getData("match").orElse(null);
int round = context.getData("currentRound", 0);  // with default
Location loc = context.<Location>getData("flagLocation").orElse(null);
```

### Getting Components

```java
// Generic way
TeamComponent<CTFTeam, CTFContext> teamComp =
    context.getComponent("team").orElse(null);

// With custom context helper methods
TeamComponent<CTFTeam, CTFContext> teamComp =
    context.getTeamComponent();
```

### Accessing Lobby & World

```java
Lobby lobby = context.getLobby();
World world = context.getWorld();

// Use lobby methods
lobby.broadcast("Message");
lobby.getPlayers().forEach(p -> { /* ... */ });
```

### Component Communication Example

```java
// In FlagComponent - get TeamComponent
@Override
public void initialize(CTFContext context) {
    context.getComponent("team").ifPresent(comp -> {
        this.teamComponent = (TeamComponent<CTFTeam, CTFContext>) comp;
    });
}

// Later, use it
public void pickupFlag(Player player, CTFTeam team) {
    CTFTeam playerTeam = teamComponent.getPlayerTeam(player);
    if (playerTeam != team) {
        // Player picked up enemy flag
        setFlagHolder(player, team);
    }
}
```

---

## Complete Example: CTF

### File Structure
```
ctf/
├── CTFContext.java         # Game-specific context
├── CTFMatch.java           # Match orchestration
├── CTFTeam.java            # Team enum
├── CTFBuildPhase.java      # Build phase
└── CTFPVPPhase.java        # PVP phase
```

### CTFTeam.java

```java
public enum CTFTeam implements
    TeamComponent.ITeamData,
    FlagComponent.IFlagTeamData {

    RED("Red", ChatColor.RED, Material.RED_BANNER),
    BLUE("Blue", ChatColor.BLUE, Material.BLUE_BANNER);

    private final String name;
    private final ChatColor color;
    private final Material flagMaterial;

    CTFTeam(String name, ChatColor color, Material flagMaterial) {
        this.name = name;
        this.color = color;
        this.flagMaterial = flagMaterial;
    }

    // Interface implementations
    @Override
    public String getName() { return name; }

    @Override
    public ChatColor getColor() { return color; }

    @Override
    public Material getFlagMaterial() { return flagMaterial; }

    // ... other required methods
}
```

### CTFContext.java

```java
public class CTFContext extends MatchContext {

    public CTFContext(Lobby lobby) {
        super(lobby);
    }

    // Type-safe component getters
    public TeamComponent<CTFTeam, CTFContext> getTeamComponent() {
        return getComponent("team").orElse(null);
    }

    public FlagComponent<CTFTeam, CTFContext> getFlagComponent() {
        return getComponent("flag").orElse(null);
    }

    public ScoringComponent<CTFTeam, CTFContext> getScoringComponent() {
        return getComponent("scoring").orElse(null);
    }
}
```

### CTFMatch.java

```java
public class CTFMatch extends Match<CTFContext> {

    private TeamComponent<CTFTeam, CTFContext> teamComponent;
    private FlagComponent<CTFTeam, CTFContext> flagComponent;
    private ScoringComponent<CTFTeam, CTFContext> scoringComponent;
    private SpawnComponent<CTFTeam, CTFContext> spawnComponent;

    public CTFMatch(Lobby lobby) {
        super(lobby, new CTFContext(lobby));

        initializeComponents();

        addPhase(new CTFBuildPhase());
        addPhase(new CTFPVPPhase());
    }

    private void initializeComponents() {
        // Team Component
        teamComponent = new TeamComponent<>(
            CTFTeam.class,
            6  // max players per team
        );
        addComponent(teamComponent);

        // Flag Component
        flagComponent = new FlagComponent<>(
            CTFTeam.class,
            1.5,    // display height
            true,   // auto-return
            30,     // auto-return time
            5,      // sneak return time
            3.0,    // sneak return radius
            10      // prevent sneak in final seconds
        );
        flagComponent.setCaptureCallback(this::onFlagCaptured);
        addComponent(flagComponent);

        // Scoring Component
        scoringComponent = new ScoringComponent<>(
            CTFTeam.class,
            3,      // points to win
            1,      // points per capture
            false   // allow draw
        );
        scoringComponent.setWinCallback(this::onTeamWin);
        addComponent(scoringComponent);

        // Spawn Component
        spawnComponent = new SpawnComponent<>(
            CTFTeam.class,
            5,      // respawn delay
            true    // enable spectator mode
        );
        addComponent(spawnComponent);
    }

    @Override
    public void start() {
        // Store match reference in context
        context.setData("match", this);

        // Load locations from template
        loadLocations();

        // Start match (components, then first phase)
        super.start();
    }

    private void loadLocations() {
        Template template = lobby.getMap().getTemplate();

        // Flag locations
        flagComponent.setFlagLocation(CTFTeam.RED,
            template.getPoint("redFlag").getLocation());
        flagComponent.setFlagLocation(CTFTeam.BLUE,
            template.getPoint("blueFlag").getLocation());

        // Spawn locations
        spawnComponent.setTeamSpawnLocation(CTFTeam.RED,
            template.getPoint("redSpawn").getLocation());
        spawnComponent.setTeamSpawnLocation(CTFTeam.BLUE,
            template.getPoint("blueSpawn").getLocation());
    }

    // Callbacks
    private void onFlagCaptured(CTFTeam attackingTeam, CTFTeam defendingTeam, Player carrier) {
        boolean won = scoringComponent.addScore(attackingTeam);

        lobby.broadcast(
            attackingTeam.getColor() + attackingTeam.getName() +
            " §7captured " +
            defendingTeam.getColor() + defendingTeam.getName() +
            "'s §7flag!"
        );

        if (!won) {
            flagComponent.returnFlag(defendingTeam);
        }
    }

    private void onTeamWin(CTFTeam winningTeam) {
        lobby.broadcast(
            winningTeam.getColor() + winningTeam.getName() +
            " §7team wins!"
        );
        end();
    }
}
```

### CTFBuildPhase.java

```java
public class CTFBuildPhase implements MatchPhase<CTFContext> {

    private BukkitTask timerTask;
    private SidebarGroup sidebarGroup;

    @Override
    public void start(CTFContext context) {
        // Get components
        TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();
        SpawnComponent<CTFTeam, CTFContext> spawnComp = context.getComponent("spawn").orElse(null);

        // Teleport players to spawns
        for (Player player : context.getLobby().getPlayers()) {
            CTFTeam team = teamComp.getPlayerTeam(player);
            Location spawn = spawnComp.getTeamSpawnLocation(team);
            player.teleport(spawn);
            player.sendMessage("§eBuild phase started! Prepare your defenses!");
        }

        // Setup sidebar
        setupSidebar(context);

        // Start countdown
        startBuildTimer(context);
    }

    @Override
    public void end(CTFContext context) {
        if (timerTask != null && !timerTask.isCancelled()) {
            timerTask.cancel();
        }
        sidebarGroup.clear();
    }

    private void startBuildTimer(CTFContext context) {
        final int duration = 30;

        timerTask = new BukkitRunnable() {
            int remaining = duration;

            @Override
            public void run() {
                if (remaining <= 0) {
                    Match<?> match = context.getData("match").orElse(null);
                    if (match != null) {
                        match.nextPhase();
                    }
                    cancel();
                    return;
                }

                // Update sidebar
                sidebarGroup.updateAll(Placeholder.TIME_REMAINING,
                    remaining + "s");

                // Announcements
                if (remaining == 30 || remaining == 15 || remaining <= 5) {
                    context.getLobby().broadcast(
                        "§e" + remaining + " seconds remaining in build phase!"
                    );
                }

                remaining--;
            }
        }.runTaskTimer(Main.getInstance(), 0L, 20L);
    }

    private void setupSidebar(CTFContext context) {
        sidebarGroup = new SidebarGroup(context);
        // ... sidebar setup
    }
}
```

---

## Best Practices

### 1. Component Design

**✅ DO:**
- Make components generic with team type (`T`) and context type (`C`)
- Use EnumMaps for team-specific data
- Provide callbacks for important events
- Keep component logic isolated
- Document public API methods

**❌ DON'T:**
- Hardcode game-specific logic
- Directly access other components without checking availability
- Store lobby/match references (use context instead)
- Mix UI logic with game logic

### 2. Phase Design

**✅ DO:**
- Handle UI, timers, and announcements
- Delegate game logic to components
- Clean up resources in `end()`
- Store match reference in context for `nextPhase()` calls

**❌ DON'T:**
- Implement game mechanics directly
- Duplicate component functionality
- Forget to cancel timers

### 3. Context Usage

**✅ DO:**
- Use context for component communication
- Store temporary match data in context
- Create helper methods in custom context classes
- Clear data when appropriate

**❌ DON'T:**
- Store large objects unnecessarily
- Use context as a replacement for proper component design
- Forget to handle `Optional` return values

### 4. Match Organization

**✅ DO:**
- Initialize all components in one place
- Set up callbacks during initialization
- Load config values from YAML
- Store match reference in context during `start()`

**❌ DON'T:**
- Create components in phases
- Hardcode configuration values
- Mix component creation with match logic

---

## Troubleshooting

### Component Not Found

```java
// Problem
TeamComponent comp = context.getComponent("team").orElse(null);
if (comp == null) {
    // Component not registered!
}

// Solution
// Make sure you called addComponent() in your match constructor
addComponent(teamComponent);
```

### Type Mismatch Errors

```java
// Problem
TeamComponent<CTFTeam> teamComponent;  // Missing context type!

// Solution
TeamComponent<CTFTeam, CTFContext> teamComponent;  // Both type params
```

### Phase Doesn't Advance

```java
// Problem
// Forgot to store match reference in context

// Solution
@Override
public void start() {
    context.setData("match", this);  // Store reference
    super.start();
}

// Then in phase
Match<?> match = context.getData("match").orElse(null);
if (match != null) {
    match.nextPhase();
}
```

### Components Can't Communicate

```java
// Problem
// Trying to use component before it's initialized

// Solution
// Get component reference in initialize(), not in constructor
@Override
public void initialize(C context) {
    context.getComponent("team").ifPresent(comp -> {
        this.teamComponent = (TeamComponent<T, C>) comp;
    });
}
```

---

## Quick Reference

### Component Lifecycle
```
Match.start()
  → Component.initialize(context)  // Setup data structures
  → Component.start(context)       // Start timers, spawn entities
  → Phase.start(context)           // Begin first phase
  ...
  → Phase.end(context)             // End current phase
  → Component.end(context)         // Stop timers
  → Component.cleanup(context)     // Clear data
Match.end()
```

### Common Component IDs
- `"team"` - TeamComponent
- `"flag"` - FlagComponent
- `"scoring"` - ScoringComponent
- `"spawn"` - SpawnComponent
- `"building"` - BuildingComponent
- `"ultimate"` - UltimateComponent
- `"capturepoint"` - CapturePointComponent

### Type Parameter Cheat Sheet
```java
// Match
Match<CTFContext>

// Component
ExampleComponent<CTFTeam, CTFContext>
                 ^^^^^^^  ^^^^^^^^^^^
                 Team     Context

// Phase
MatchPhase<CTFContext>
           ^^^^^^^^^^^
           Context
```

---

## Summary

The component-based match system provides:
- ✅ **Reusable components** across game modes
- ✅ **Clean separation** of concerns
- ✅ **Easy testing** of individual components
- ✅ **Type-safe** generic programming
- ✅ **Flexible** phase management
- ✅ **Maintainable** codebase

Follow this guide to create new game modes by mixing and matching existing components, or create new components that can be reused across multiple game modes!

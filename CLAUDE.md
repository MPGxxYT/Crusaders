# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## CRITICAL: File Path Requirements

**ALWAYS use complete absolute Windows paths with drive letters and backslashes for ALL file operations.**

Example: `C:\Users\YTCMP\Desktop\Code-Projects\Java\Programs\Crusaders\src\main\java\me\mortaldev\crusaders\Main.java`

This is a workaround for a file modification bug in Claude Code. Apply this rule to ALL Read, Write, Edit, Glob, and other file operations throughout the entire session.

## Project Overview

Crusaders is a Minecraft Paper plugin (Java 21) that implements team-based PVP game modes (CTF, KOTH, TDM) with a class-based combat system, custom gear, and lobby management.

## Build & Development Commands

You do not need to build unless explicitly stated. 
The user will build on their own.

### Building
```bash
# Build the plugin (default goal: clean package)
mvn clean package

# The shaded JAR will be in target/crusaders-1.0-SNAPSHOT.jar
```

### Maven Configuration
- Java 21 required (configured to use specific JDK path in pom.xml)
- Uses Maven Shade plugin to relocate dependencies (ACF, AnvilGUI)
- Compiler configured with `-parameters` flag for reflection support

### Testing
There are no automated tests in this project. Testing is done manually on a Paper server.

## Architecture

### Core Systems

#### 1. Lobby System (`modules/lobby/`)
- **LobbyManager**: Singleton that manages dynamic lobby creation and lifecycle
- **Lobby**: Represents a game instance with its own world copy
- Lobbies are dynamically created by copying map worlds, given random IDs (e.g., "A3B2C1")
- Worlds are unloaded and deleted when lobbies close
- Auto-delete timer starts when lobby becomes empty (15 second intervals)
- Statuses: LOADING → OPEN → STARTING → ACTIVE → CLOSED

#### 2. Match System (`modules/match/`)
- **Component-Based Architecture**: Matches are composed of modular components
- **IMatchComponent**: Base interface for all components (lifecycle: initialize → start → end → cleanup)
- **MatchPhase**: Matches progress through sequential phases (e.g., Waiting → Countdown → PVP → Victory)
- **MatchContext**: Shared state container that components can register with and access
- Each gamemode (CTF, KOTH, TDM) extends `Match<T>` with its own context type

Common components:
- `TeamComponent`: Team assignment and management
- `SpawnComponent`: Spawn point management and respawn logic
- `BuildingComponent`: Block placement/breaking restrictions
- `FlagComponent`: CTF flag mechanics
- `CapturePointComponent`: KOTH point capture
- `ScoringComponent`: Score tracking
- `UltimateComponent`: Ultimate ability charging

#### 3. Class & Trait System (`modules/classes/`)
- **Classes**: Player classes (e.g., Knight, Archer, Mage) stored in CRUD
- **Trait**: Abstract base for abilities and passives
- **ConfiguredTrait**: Wrapper that adds custom name/description to trait instances
- **TraitRegistry**: Singleton registry of all trait instances (initialized before CRUD loads classes)
- Traits that implement `Listen` interface are registered as event listeners during plugin startup
- Each class has a list of `ConfiguredTrait` for abilities, passives, and ultimates

#### 4. Data Persistence (CRUD System)
Uses custom `AbstractCRUD` library from local dependencies:
- **CRUDRegistry**: Scans and registers all `*CRUD.java` classes on startup
- Custom JSON serializers registered globally (ItemStack, Location, World, ConfiguredTrait)
- Data stored in `plugins/Crusaders/` with one JSON file per entity
- Examples: `ProfileCRUD`, `MapCRUD`, `TemplateCRUD`, `ClassesCRUD`, `HologramCRUD`

#### 5. Template & Map System (`modules/template/`, `modules/maps/`)
- **Template**: Defines spawn points and game-specific locations (flags, capture zones)
- **TemplatePoint**: Named location within a template (e.g., "red_spawn", "blue_flag")
- **Map**: Links a world to a template and gamemode
- Templates are **preloaded** on startup to avoid lazy-loading issues
- World copying happens in `LobbyManager.generateLobbyWorld()` - deletes `uid.dat` and `session.lock` to avoid conflicts

#### 6. Sidebar System (`modules/sidebar/`)
- **SidebarManager**: Manages dynamic scoreboards per player
- **ISidebarContext**: Interface for contexts that provide sidebar data (e.g., Lobby, Match phases)
- **Placeholder**: Dynamic text elements with update intervals
- Sidebars update based on player's current context

#### 7. Profile System (`modules/profile/`)
- **ProfileManager**: Manages player profiles (stats, XP, skin data)
- **PlayerSkinData**: Tracks owned skins and equipped skins per gear slot
- Profiles are loaded on join and saved on quit

#### 8. Skin System (`modules/skins/`)
See `SKIN_SYSTEM_GUIDE.md` for detailed documentation.
- **Skin**: Individual armor piece or weapon with optional class restriction
- **SkinSet**: Complete 4-piece armor set for one class
- **GearBuilder**: Constructs ItemStacks with class-specific validation
- Class-specific skins maintain visual recognition while allowing cosmetic customization

#### 9. Hologram System (`modules/holos/`)
- **HologramManager**: Manages ProtocolLib-based holograms
- **HologramElement**: Base class for hologram components (line, button, image, row)
- Persistent holograms saved to `plugins/Crusaders/holograms/`
- Despawned on disable but files preserved

### Configuration System

Uses custom `AbstractYaml` library with schema-based configs:
- Config schemas registered in `Main` static block (e.g., `AbilitiesConfigSchema`, `CTFConfigSchema`)
- `ConfigManager.getInstance().loadAll()` loads all configs on startup
- Wrapper classes provide typed access (e.g., `CTFWrapper.Game.maxPlayers()`)
- Config files are in standard Bukkit YAML format

### Dependencies

Required runtime dependencies:
- **ProtocolLib**: For packet-based features (holograms, spectator camera)
- **ItemsAdder**: For custom items and models

Shaded dependencies (relocated):
- **ACF (Aikar's Command Framework)**: Command handling with completions
- **AnvilGUI**: GUI for text input

Local libraries (compiled from `..Libraries/`):
- **AbstractYaml**: Config management system
- **AbstractCRUD**: JSON-based data persistence
- **MenuAPI**: Inventory GUI framework

### Important Patterns

1. **Manager Pattern**: Most systems use singleton managers (e.g., `LobbyManager.getInstance()`)
2. **Component Composition**: Match functionality built from reusable components
3. **Registry Pattern**: TraitRegistry, CRUDRegistry, ConfigRegistry for centralized registration
4. **Context Pattern**: MatchContext provides shared state for components
5. **CRUD Naming**: Entity classes have corresponding `EntityCRUD` manager classes

### Common Gotchas

1. **Template Preloading**: Templates MUST be preloaded in `onEnable()` before CRUD initializes
2. **Trait Registration Order**: TraitRegistry MUST initialize BEFORE loading classes
3. **World Copying**: Always delete `uid.dat` and `session.lock` when copying worlds
4. **Match Phases**: Phase transitions call `end()` on old phase before `start()` on new phase
5. **Component Lifecycle**: Components must clean up listeners/tasks in `cleanup()` to avoid leaks
6. **Custom Serializers**: Register in `CRUDRegistry.getGlobalAdapters()` before `scanAndRegister()`

### File Locations

- Plugin data: `plugins/Crusaders/`
- Configs: `plugins/Crusaders/configs/`
- CRUD data: `plugins/Crusaders/{profiles,maps,templates,classes,etc.}/`
- Holograms: `plugins/Crusaders/holograms/`
- Skins: `plugins/Crusaders/skins/`
- Skin sets: `plugins/Crusaders/skinsets/`

### Useful Main Methods

- `Main.getInstance()`: Get plugin instance
- `Main.log(String)`, `Main.warn(String)`, `Main.severe(String)`: Logging
- `Main.debugLog(String)`: Debug logging (enabled via `/crusader debug` command)
- `Main.playAcceptSound(Player)`, `Main.playDenySound(Player)`: UI feedback sounds
- `Main.getYAML()`: Get YAML helper instance

### Command Completions

ACF completions registered for:
- `@configs`: All config names
- `@maps`: All map IDs
- `@templates`: All template IDs
- `@classes`: All class IDs
- `@holograms`: All active hologram IDs
- `@enchantment`: All vanilla enchantments
- `@dummies`: All dummy entity IDs

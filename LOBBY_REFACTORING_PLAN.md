# Lobby Refactoring Plan

## Problem

The `Lobby` class has 8+ responsibilities, making it difficult to:
- Test individual features
- Modify one aspect without affecting others
- Understand what Lobby's core purpose is
- Reuse logic in other contexts

**Current line count**: 645 lines (too large!)

---

## Proposed Architecture

### Core Concept: Lobby as an Orchestrator

**Lobby should be a lightweight state holder and orchestrator**, delegating work to specialized services.

```
┌─────────────────────────────────────────────┐
│              Lobby (Core)                   │
│  - id, gamemode, map, world, status         │
│  - Orchestrates services                    │
│  - ISidebarContext (must stay here)         │
└─────────────────────────────────────────────┘
         │
         ├─> LobbyPlayerService
         │   - join(), leave(), rejoin()
         │   - Player tracking and validation
         │
         ├─> LobbyTeamService
         │   - Team preference management
         │   - Team selection logic
         │   - Team balancing
         │
         ├─> LobbyItemManager
         │   - giveLobbyItems()
         │   - Button creation (factory)
         │   - Inventory management
         │
         ├─> LobbyCountdown
         │   - startCountdown(), stopCountdown()
         │   - Countdown scheduling
         │   - Announcements
         │
         └─> LobbyBroadcaster
             - broadcast() methods
             - Message formatting
```

---

## Refactored Structure

### 1. Lobby (Core) - ~150 lines

**Responsibility**: State holder + orchestrator + sidebar context

```java
public class Lobby implements CRUD.Identifiable, ISidebarContext {
  // Core state
  private final String id;
  private final Gamemode gamemode;
  private final Map map;
  private final World world;
  private volatile LobbyStatus status = LobbyStatus.LOADING;
  private volatile Match<?> match = null;

  // Services (injected)
  private final LobbyPlayerService playerService;
  private final LobbyTeamService teamService;
  private final LobbyItemManager itemManager;
  private final LobbyCountdown countdown;
  private final LobbyBroadcaster broadcaster;

  // UI components (stay here)
  private final SidebarGroup sidebarGroup;
  private final ButtonManager buttonManager;

  public Lobby(
      String id,
      Gamemode gamemode,
      Map map,
      World world,
      LobbyPlayerService playerService,
      LobbyTeamService teamService,
      LobbyItemManager itemManager,
      LobbyCountdown countdown,
      LobbyBroadcaster broadcaster) {
    this.id = id;
    this.gamemode = gamemode;
    this.map = map;
    this.world = world;
    this.playerService = playerService;
    this.teamService = teamService;
    this.itemManager = itemManager;
    this.countdown = countdown;
    this.broadcaster = broadcaster;
    this.sidebarGroup = new SidebarGroup(this);
    this.buttonManager = new ButtonManager("lobby:" + id);

    // Initialize UI
    itemManager.registerButtons(buttonManager);
  }

  // Delegation methods
  public void join(Player player) {
    playerService.join(player);
    lobbyCheck();
  }

  public void leave(Player player) {
    playerService.leave(player);
    lobbyCheck();
  }

  public void rejoin(Player player, CTFTeam team) {
    playerService.rejoin(player, team);
  }

  public Set<Player> getPlayers() {
    return playerService.getPlayers();
  }

  // Orchestration methods (stay here)
  private void lobbyCheck() {
    if (match != null) {
      return;
    }
    int playerCount = playerService.getPlayerCount();
    sidebarGroup.updateAll(Placeholder.PLAYER_COUNT, String.valueOf(playerCount));

    if (playerCount >= gamemode.getMinPlayers()) {
      countdown.start();
    } else {
      countdown.stop();
      broadcaster.broadcast(
          "&7Waiting for " + (gamemode.getMinPlayers() - playerCount) + " player(s)...");
    }
  }

  public void startMatch() {
    countdown.stop(); // precaution
    status = LobbyStatus.ACTIVE;

    // Clear rejoin data for all players
    for (Player player : getPlayers()) {
      RejoinManager.getInstance().clearRejoinData(player);
    }

    match = gamemode.createMatch(this);
    match.start();
  }

  // ISidebarContext implementation (must stay in Lobby)
  @Override
  public String getContextId() {
    return id;
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarWrapper.LobbySidebar.text();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarWrapper.LobbySidebar.title();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    PlaceholderData data = new PlaceholderData();
    data.updateData(Placeholder.GAMEMODE, gamemode.getDisplayName());
    data.updateData(Placeholder.MAP_NAME, map.getDisplayName());
    data.updateData(Placeholder.MAX_PLAYERS, String.valueOf(gamemode.getMaxPlayers()));
    data.updateData(Placeholder.PLAYER_COUNT, String.valueOf(playerService.getPlayerCount()));
    data.updateData(Placeholder.PLAYER_TEAM, teamService.getTeamName(player));
    return data;
  }

  // Cleanup
  public void cleanup() {
    countdown.stop();
    buttonManager.cleanup();
  }

  // Getters (stay here)
  public String getId() { return id; }
  public Gamemode getGamemode() { return gamemode; }
  public Map getMap() { return map; }
  public World getWorld() { return world; }
  public LobbyStatus getStatus() { return status; }
  public void setStatus(LobbyStatus status) { this.status = status; }
  public Match<?> getMatch() { return match; }
  public void setMatch(Match<?> match) { this.match = match; }
  public SidebarGroup getSidebarGroup() { return sidebarGroup; }
  public ButtonManager getButtonManager() { return buttonManager; }

  // Expose services for external access
  public LobbyPlayerService getPlayerService() { return playerService; }
  public LobbyTeamService getTeamService() { return teamService; }
  public LobbyBroadcaster getBroadcaster() { return broadcaster; }
}
```

---

### 2. LobbyPlayerService - ~150 lines

**Responsibility**: Player join/leave/rejoin logic + profile management

```java
public class LobbyPlayerService {
  private final Lobby lobby;
  private final ProfileManager profileManager;
  private final SpawnManager spawnManager;
  private final LobbyManager lobbyManager;
  private final LobbyItemManager itemManager;
  private final LobbyBroadcaster broadcaster;

  private final ConcurrentHashMap<UUID, Profile> profiles = new ConcurrentHashMap<>();

  public LobbyPlayerService(
      Lobby lobby,
      ProfileManager profileManager,
      SpawnManager spawnManager,
      LobbyManager lobbyManager,
      LobbyItemManager itemManager,
      LobbyBroadcaster broadcaster) {
    this.lobby = lobby;
    this.profileManager = profileManager;
    this.spawnManager = spawnManager;
    this.lobbyManager = lobbyManager;
    this.itemManager = itemManager;
    this.broadcaster = broadcaster;
  }

  public void join(Player player) {
    UUID uuid = player.getUniqueId();

    // Prevent duplicate joins
    if (profiles.containsKey(uuid)) {
      Main.warn("Player " + player.getName() + " attempted to join lobby " + lobby.getId() + " twice.");
      return;
    }

    // Get or create profile
    Profile profile = profileManager.getByIDCreate(uuid.toString());
    profiles.put(uuid, profile);

    // Teleport to lobby spawn
    if (!teleportToLobbySpawn(player)) {
      profiles.remove(uuid);
      return;
    }

    // Announce join
    broadcaster.broadcast("&2&l" + player.getName() + "&2 has joined the lobby.");

    // Setup UI
    lobby.getSidebarGroup().addPlayer(player);
    itemManager.giveLobbyItems(player);
    lobbyManager.addPlayerToLobby(player, lobby);
  }

  public void leave(Player player) {
    UUID uuid = player.getUniqueId();

    if (!profiles.containsKey(uuid)) {
      Main.warn("Player " + player.getName() + " attempted to leave lobby " + lobby.getId() + " but wasn't in it.");
      return;
    }

    // Cleanup
    itemManager.clearLobbyItems(player);
    profiles.remove(uuid);
    lobby.getSidebarGroup().removePlayer(player);
    lobbyManager.removePlayerFromLobby(player);

    // Announce leave
    broadcaster.broadcast("&7&l" + player.getName() + "&7 has left the lobby.");
  }

  public void rejoin(Player player, CTFTeam team) {
    UUID uuid = player.getUniqueId();

    // Prevent duplicate joins
    if (profiles.containsKey(uuid)) {
      Main.warn("Player " + player.getName() + " attempted to rejoin lobby " + lobby.getId() + " twice.");
      return;
    }

    // Get or create profile
    Profile profile = profileManager.getByIDCreate(uuid.toString());
    profiles.put(uuid, profile);

    // Set their team preference if they had one
    if (team != null) {
      lobby.getTeamService().setTeamPreference(player, team);
    }

    // Teleport to lobby spawn
    if (!teleportToLobbySpawn(player)) {
      profiles.remove(uuid);
      return;
    }

    // Announce rejoin
    broadcaster.broadcast("&2&l" + player.getName() + "&2 has rejoined the match.");

    // Setup UI
    lobby.getSidebarGroup().addPlayer(player);
    lobbyManager.addPlayerToLobby(player, lobby);

    // If match is active, handle match rejoin
    Match<?> match = lobby.getMatch();
    if (match != null && !match.isEnded()) {
      match.handlePlayerRejoin(player);
    }
  }

  private boolean teleportToLobbySpawn(Player player) {
    try {
      Location lobbySpawn = lobby.getMap().getTemplate().getPointWithWorld("lobbySpawn", lobby.getWorld()).getLocation();
      if (lobbySpawn == null) {
        Main.warn("Lobby spawn location is null for lobby " + lobby.getId());
        return false;
      }
      player.teleport(lobbySpawn);
      return true;
    } catch (Exception e) {
      Main.severe("Failed to teleport player " + player.getName() + " to lobby " + lobby.getId());
      e.printStackTrace();
      return false;
    }
  }

  public Set<Player> getPlayers() {
    return getPlayers(player -> player.getWorld().equals(lobby.getWorld()));
  }

  public Set<Player> getPlayers(Predicate<Player> filter) {
    return profiles.keySet().stream()
        .map(Bukkit::getPlayer)
        .filter(Objects::nonNull)
        .filter(filter)
        .collect(Collectors.toSet());
  }

  public int getPlayerCount() {
    return profiles.size();
  }

  public ConcurrentHashMap<UUID, Profile> getProfiles() {
    return profiles;
  }

  public boolean hasPlayer(Player player) {
    return profiles.containsKey(player.getUniqueId());
  }
}
```

---

### 3. LobbyTeamService - ~80 lines

**Responsibility**: Team preference management and balancing

```java
public class LobbyTeamService {
  private final Lobby lobby;
  private final LobbyBroadcaster broadcaster;
  private final LinkedHashMap<Player, CTFTeam> preferredTeam = new LinkedHashMap<>();

  public LobbyTeamService(Lobby lobby, LobbyBroadcaster broadcaster) {
    this.lobby = lobby;
    this.broadcaster = broadcaster;
  }

  public synchronized void handleTeamSelection(Player player, CTFTeam team) {
    CTFTeam currentTeam = preferredTeam.get(player);

    if (team.equals(currentTeam)) {
      player.sendMessage(
          TextUtil.format(
              "&7You're already on the "
                  + team.getColorCode()
                  + "&l"
                  + team.getDisplayName()
                  + " Team&7."));
      return;
    }

    // Update team preference (LinkedHashMap preserves insertion order)
    preferredTeam.put(player, team);

    player.sendMessage(
        TextUtil.format(team.getColorCode() + "You joined &l" + team.getDisplayName() + " Team!"));
    player.sendMessage(TextUtil.format("&7Teams will auto balance if uneven."));

    // Update team buttons for all players
    lobby.getButtonManager().updateButton("team_red");
    lobby.getButtonManager().updateButton("team_blue");
  }

  public synchronized long getTeamPreferenceCount(CTFTeam team) {
    return preferredTeam.values().stream().filter(t -> t == team).count();
  }

  public synchronized CTFTeam getTeamPreference(Player player) {
    return preferredTeam.get(player);
  }

  public synchronized void setTeamPreference(Player player, CTFTeam team) {
    preferredTeam.put(player, team);
  }

  public synchronized void removeTeamPreference(Player player) {
    preferredTeam.remove(player);
  }

  public synchronized LinkedHashMap<Player, CTFTeam> getPreferredTeamMap() {
    return new LinkedHashMap<>(preferredTeam);
  }

  public String getTeamName(Player player) {
    CTFTeam team = preferredTeam.get(player);
    return team != null ? team.getDisplayName() : "None";
  }
}
```

---

### 4. LobbyItemManager - ~200 lines

**Responsibility**: Button creation (factory) + inventory management

```java
public class LobbyItemManager {
  private static final int SLOT_TEAM_RED = 0;
  private static final int SLOT_TEAM_BLUE = 1;
  private static final int SLOT_ULTIMATE_SELECTOR = 3;
  private static final int SLOT_CLASS_SELECTOR = 4;
  private static final int SLOT_LEAVE = 8;

  private final Lobby lobby;
  private final SpawnManager spawnManager;
  private final LobbyTeamService teamService;

  public LobbyItemManager(
      Lobby lobby,
      SpawnManager spawnManager,
      LobbyTeamService teamService) {
    this.lobby = lobby;
    this.spawnManager = spawnManager;
    this.teamService = teamService;
  }

  /**
   * Registers all lobby buttons with the ButtonManager.
   * Called once during Lobby initialization.
   */
  public void registerButtons(ButtonManager buttonManager) {
    buttonManager.registerButton(createTeamButton(CTFTeam.RED));
    buttonManager.registerButton(createTeamButton(CTFTeam.BLUE));
    buttonManager.registerButton(createLeaveButton());
    buttonManager.registerButton(createClassSelectorButton());
    buttonManager.registerButton(createUltimateSelectorButton());
  }

  public void giveLobbyItems(Player player) {
    PlayerInventory inventory = player.getInventory();
    player.closeInventory();
    inventory.clear();

    ButtonManager buttonManager = lobby.getButtonManager();

    // Team selection buttons
    inventory.setItem(SLOT_TEAM_RED, buttonManager.getIcon("team_red", player));
    buttonManager.trackButton(player, "team_red");

    inventory.setItem(SLOT_TEAM_BLUE, buttonManager.getIcon("team_blue", player));
    buttonManager.trackButton(player, "team_blue");

    // Global selection buttons
    inventory.setItem(SLOT_ULTIMATE_SELECTOR, buttonManager.getIcon("ultimate_selector", player));
    buttonManager.trackButton(player, "ultimate_selector");

    inventory.setItem(SLOT_CLASS_SELECTOR, buttonManager.getIcon("class_selector", player));
    buttonManager.trackButton(player, "class_selector");

    // Leave button
    inventory.setItem(SLOT_LEAVE, buttonManager.getIcon("leave", player));
    buttonManager.trackButton(player, "leave");
  }

  public void clearLobbyItems(Player player) {
    player.closeInventory();
    player.getInventory().clear();
    lobby.getButtonManager().untrackButton(player);
  }

  // Button Factory Methods

  private Button createTeamButton(CTFTeam team) {
    String id =
        switch (team) {
          case BLUE -> "blue_team";
          case RED -> "red_team";
        };
    String buttonId = "team_" + team.name().toLowerCase();

    return new Button(buttonId)
        .creator(
            player -> {
              long teamSize = teamService.getTeamPreferenceCount(team);
              return ItemStackHelper.builder(
                      ItemsAdderAPI.getCustomStack(id, team.getItemMaterial()))
                  .name(team.getColorCode() + "Join " + "&l" + team.getDisplayName() + " Team")
                  .addLore(
                      "&7Click to join "
                          + team.getColorCode()
                          + "&l"
                          + team.getDisplayName()
                          + " Team.")
                  .addLore("&7Teams will auto balance if uneven.")
                  .addLore("")
                  .addLore("&fPlayers: " + team.getColorCode() + teamSize)
                  .build();
            })
        .consumer(event -> teamService.handleTeamSelection(event.getPlayer(), team));
  }

  private Button createLeaveButton() {
    return new Button("leave")
        .creator(
            player ->
                ItemStackHelper.builder(ItemsAdderAPI.getCustomStack("exit", Material.RED_BED))
                    .name("&c&lLeave Lobby")
                    .addLore("&7Click to leave and return to spawn.")
                    .build())
        .consumer(
            event -> {
              spawnManager.teleportSpawn(event.getPlayer());
            });
  }

  private Button createClassSelectorButton() {
    return new Button("class_selector")
        .creator(
            player ->
                ItemStackHelper.builder(Material.NETHER_STAR)
                    .name("&9&lClasses")
                    .addLore("&7Select your class.")
                    .build())
        .consumer(
            event -> GUIManager.getInstance().openGUI(new ClassSelectionMenu(), event.getPlayer()));
  }

  private Button createUltimateSelectorButton() {
    return new Button("ultimate_selector")
        .creator(
            player ->
                ItemStackHelper.builder(Material.DIAMOND)
                    .name("&1&lUltimates")
                    .addLore("&7Select your ultimate.")
                    .addLore("&cThis cannot be changed once a game has begun!")
                    .build())
        .consumer(
            event ->
                GUIManager.getInstance().openGUI(new UltimateSelectionMenu(), event.getPlayer()));
  }
}
```

---

### 5. LobbyCountdown - ~120 lines

**Responsibility**: Countdown scheduling and announcements

```java
public class LobbyCountdown {
  private static final int COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD = 5;

  private final Lobby lobby;
  private final LobbyBroadcaster broadcaster;
  private volatile ScheduledExecutorService scheduler;

  public LobbyCountdown(Lobby lobby, LobbyBroadcaster broadcaster) {
    this.lobby = lobby;
    this.broadcaster = broadcaster;
  }

  public synchronized void start() {
    // Prevent multiple countdowns
    if (scheduler != null && !scheduler.isShutdown()) {
      return;
    }

    lobby.setStatus(LobbyStatus.STARTING);
    scheduler = Executors.newScheduledThreadPool(1);
    AtomicInteger count = new AtomicInteger(MainWrapper.Lobby.countdown());

    // Initial announcement
    announceCountdown(count.get());

    Runnable countdownTask =
        () -> {
          try {
            int remaining = count.decrementAndGet();

            if (remaining > 0) {
              announceCountdown(remaining);
            } else {
              // Countdown finished - start match on main thread
              shutdownScheduler();
              Bukkit.getScheduler().scheduleSyncDelayedTask(Main.getInstance(), lobby::startMatch);
            }
          } catch (Exception e) {
            Main.severe("Error during lobby countdown for lobby " + lobby.getId());
            e.printStackTrace();
            shutdownScheduler();
          }
        };

    scheduler.scheduleAtFixedRate(countdownTask, 1, 1, TimeUnit.SECONDS);
  }

  public synchronized void stop() {
    if (scheduler != null && !scheduler.isShutdown()) {
      shutdownScheduler();
      broadcaster.broadcast("&c&lCountdown Cancelled!&f Not enough players.");
      lobby.setStatus(LobbyStatus.OPEN);
    }
  }

  private void announceCountdown(int remaining) {
    String message = "&6Starting in " + remaining + " seconds!";
    lobby.getSidebarGroup().updateAll(Placeholder.UPDATING_MESSAGE, message);

    // Announce every second when <= 5 seconds, every 10 seconds otherwise
    boolean shouldAnnounce =
        remaining <= COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD || remaining % 10 == 0;

    if (shouldAnnounce) {
      broadcaster.broadcast(message);
    }
  }

  private void shutdownScheduler() {
    if (scheduler != null) {
      try {
        scheduler.shutdown();
        if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
          scheduler.shutdownNow();
        }
      } catch (InterruptedException e) {
        scheduler.shutdownNow();
        Thread.currentThread().interrupt();
      }
    }
  }
}
```

---

### 6. LobbyBroadcaster - ~40 lines

**Responsibility**: Message and sound broadcasting

```java
public class LobbyBroadcaster {
  private final Lobby lobby;

  public LobbyBroadcaster(Lobby lobby) {
    this.lobby = lobby;
  }

  public void broadcast(String message) {
    Component formatted = TextUtil.format(message);
    lobby.getPlayerService().getPlayers().forEach(p -> p.sendMessage(formatted));
  }

  public void broadcast(Sound sound, float volume, float pitch) {
    lobby.getPlayerService().getPlayers()
        .forEach(player -> player.playSound(player.getLocation(), sound, volume, pitch));
  }

  public void broadcast(Location location, Sound sound, float volume, float pitch) {
    lobby.getPlayerService().getPlayers()
        .forEach(player -> player.playSound(location, sound, volume, pitch));
  }
}
```

---

## Migration Strategy

### Phase 1: Create Service Classes (No Breaking Changes)

1. Create all 5 service classes
2. Keep them in `modules/lobby/services/` package
3. Don't modify Lobby yet

### Phase 2: Update Lobby Constructor

Modify LobbyManager to create services:

```java
public class LobbyManager implements ILobbyManager {
  public Lobby forceGenerateLobby(Map map, Gamemode gamemode, boolean autoDelete) {
    String id = generateLobbyId();
    World lobbyWorld = generateLobbyWorld(map, id);

    // Create lobby first (circular dependency workaround)
    Lobby lobby = new Lobby(id, gamemode, map, lobbyWorld);

    // Create services
    LobbyBroadcaster broadcaster = new LobbyBroadcaster(lobby);
    LobbyTeamService teamService = new LobbyTeamService(lobby, broadcaster);
    LobbyItemManager itemManager = new LobbyItemManager(lobby, spawnManager, teamService);
    LobbyPlayerService playerService = new LobbyPlayerService(
        lobby, profileManager, spawnManager, this, itemManager, broadcaster);
    LobbyCountdown countdown = new LobbyCountdown(lobby, broadcaster);

    // Inject services into lobby
    lobby.initializeServices(playerService, teamService, itemManager, countdown, broadcaster);

    addLobby(lobby);
    lobby.setStatus(LobbyStatus.OPEN);

    if (autoDelete) {
      startDeleteTimer(lobby);
    }

    return lobby;
  }
}
```

### Phase 3: Migrate Lobby Methods to Delegate

Change Lobby methods to delegate to services:

```java
public void join(Player player) {
  playerService.join(player);
  lobbyCheck();
}
```

### Phase 4: Remove Old Code from Lobby

Delete old implementations that are now in services.

---

## Benefits

### Before Refactoring:
- ❌ Lobby: 645 lines
- ❌ 8+ responsibilities
- ❌ Hard to test countdown logic in isolation
- ❌ Hard to understand what Lobby does
- ❌ Changes to team logic affect player logic

### After Refactoring:
- ✅ Lobby: ~150 lines (orchestrator)
- ✅ LobbyPlayerService: ~150 lines (testable)
- ✅ LobbyTeamService: ~80 lines (testable)
- ✅ LobbyItemManager: ~200 lines (testable)
- ✅ LobbyCountdown: ~120 lines (testable)
- ✅ LobbyBroadcaster: ~40 lines (testable)
- ✅ Each class has ONE clear responsibility
- ✅ Easy to test each service independently
- ✅ Easy to modify one aspect without affecting others

---

## Testing Example

After refactoring, you can test countdown logic in isolation:

```java
@Test
void testCountdownCancelsWhenPlayerCountDrops() {
  // Mock dependencies
  Lobby mockLobby = mock(Lobby.class);
  LobbyBroadcaster mockBroadcaster = mock(LobbyBroadcaster.class);

  // Create countdown service
  LobbyCountdown countdown = new LobbyCountdown(mockLobby, mockBroadcaster);

  // Start countdown
  countdown.start();

  // Verify it started
  verify(mockBroadcaster, timeout(100).atLeastOnce()).broadcast(contains("Starting in"));

  // Stop countdown
  countdown.stop();

  // Verify cancellation message
  verify(mockBroadcaster).broadcast(contains("Countdown Cancelled"));
}
```

This is **impossible** with the current 645-line Lobby class.

---

## Circular Dependency Note

There's a circular dependency between Lobby and its services (services need lobby reference).

**Solutions:**

1. **Two-phase initialization** (recommended):
   ```java
   Lobby lobby = new Lobby(id, gamemode, map, world);
   LobbyServices services = new LobbyServices(lobby, ...);
   lobby.setServices(services);
   ```

2. **Service locator**: Pass services container
3. **Events**: Services publish events, Lobby listens

The two-phase approach is simplest for this case.

---

## Next Steps

1. **Review this plan** - Does this structure make sense?
2. **Choose migration approach** - All at once or gradual?
3. **Start with one service** - I recommend LobbyBroadcaster (smallest, simplest)
4. **Write tests** - Test each service independently
5. **Migrate remaining services** - One at a time

Would you like me to implement one of these services as an example?
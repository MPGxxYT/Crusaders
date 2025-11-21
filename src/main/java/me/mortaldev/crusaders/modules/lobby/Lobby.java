package me.mortaldev.crusaders.modules.lobby;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import dev.lone.itemsadder.api.CustomStack;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.menus.classes.ClassSelectionMenu;
import me.mortaldev.crusaders.menus.ultimates.UltimateSelectionMenu;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
import me.mortaldev.crusaders.modules.sidebar.*;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class Lobby implements CRUD.Identifiable, ISidebarContext {

  // Constants
  private static final int COUNTDOWN_SECONDS = 30;
  private static final int COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD = 5;
  private static final int SLOT_TEAM_RED = 0;
  private static final int SLOT_TEAM_BLUE = 1;
  private static final int SLOT_ULTIMATE_SELECTOR = 3;
  private static final int SLOT_CLASS_SELECTOR = 4;
  private static final int SLOT_LEAVE = 8;

  // Core lobby data
  private final String id;
  private final Gamemode gamemode;
  private final Map map;
  private final World world;

  // Thread-safe state management
  private volatile LobbyStatus status = LobbyStatus.LOADING;
  private final ConcurrentHashMap<UUID, Profile> profiles = new ConcurrentHashMap<>();
  private final LinkedHashMap<Player, CTFTeam> preferredTeam = new LinkedHashMap<>();
  private volatile ScheduledExecutorService scheduler;
  private volatile Match<?> match = null;

  // UI components
  private final SidebarGroup sidebarGroup;
  private final ButtonManager buttonManager;

  public Lobby(String id, Gamemode gamemode, Map map, World world) {
    this.id = id;
    this.gamemode = gamemode;
    this.map = map;
    this.world = world;
    this.sidebarGroup = new SidebarGroup(this);
    this.buttonManager = new ButtonManager("lobby:" + id);

    // Register lobby-specific buttons
    buttonManager.registerButton(createTeamButton(CTFTeam.RED));
    buttonManager.registerButton(createTeamButton(CTFTeam.BLUE));
    buttonManager.registerButton(createLeaveButton());
    buttonManager.registerButton(createClassSelectorButton());
    buttonManager.registerButton(createUltimateSelectorButton());
  }

  /**
   * Returns a copy of the preferred team map to preserve insertion order. Note: Not thread-safe for
   * modifications, but safe for reading during team sorting.
   */
  public synchronized LinkedHashMap<Player, CTFTeam> getPreferredTeam() {
    return new LinkedHashMap<>(preferredTeam);
  }

  /**
   * Adds a player to the lobby. Handles profile creation, teleportation, and UI setup.
   *
   * @param player The player joining the lobby
   */
  public void join(Player player) {
    UUID uuid = player.getUniqueId();

    // Prevent duplicate joins
    if (profiles.containsKey(uuid)) {
      Main.warn("Player " + player.getName() + " attempted to join lobby " + id + " twice.");
      return;
    }

    // Get or create profile
    Profile profile =
        ProfileManager.getInstance()
            .getByID(uuid.toString())
            .orElseGet(
                () -> {
                  Profile newProfile = Profile.create(uuid.toString());
                  ProfileManager.getInstance().add(newProfile);
                  return newProfile;
                });

    profiles.put(uuid, profile);

    // Teleport to lobby spawn
    try {
      Location lobbySpawn = map.getTemplate().getPointWithWorld("lobbySpawn", world).getLocation();
      if (lobbySpawn == null) {
        Main.warn("Lobby spawn location is null for lobby " + id);
        return;
      }
      player.teleport(lobbySpawn);
    } catch (Exception e) {
      Main.severe("Failed to teleport player " + player.getName() + " to lobby " + id);
      e.printStackTrace();
      profiles.remove(uuid);
      return;
    }

    // Announce join
    broadcastMessage("&2&l" + player.getName() + "&2 has joined the lobby.");

    // Setup UI
    sidebarGroup.addPlayer(player);
    giveLobbyItems(player);
    LobbyManager.getInstance().addPlayerToLobby(player, this);

    // Check if we can start
    lobbyCheck();
  }

  /**
   * Gives lobby items to a player. Uses constants for slot positions.
   *
   * @param player The player to give items to
   */
  public void giveLobbyItems(Player player) {
    PlayerInventory inventory = player.getInventory();
    player.closeInventory();
    inventory.clear();

    String redTeamButtonId = getTeamButtonId(CTFTeam.RED);
    String blueTeamButtonId = getTeamButtonId(CTFTeam.BLUE);
    String leaveButtonId = getLeaveButtonId();

    // Team selection buttons
    inventory.setItem(SLOT_TEAM_RED, buttonManager.getIcon(redTeamButtonId, player));
    buttonManager.trackButton(player, redTeamButtonId);

    inventory.setItem(SLOT_TEAM_BLUE, buttonManager.getIcon(blueTeamButtonId, player));
    buttonManager.trackButton(player, blueTeamButtonId);

    // Global selection buttons
    inventory.setItem(SLOT_ULTIMATE_SELECTOR, buttonManager.getIcon("ultimate_selector", player));
    buttonManager.trackButton(player, "ultimate_selector");

    inventory.setItem(SLOT_CLASS_SELECTOR, buttonManager.getIcon("class_selector", player));
    buttonManager.trackButton(player, "class_selector");

    // Leave button
    inventory.setItem(SLOT_LEAVE, buttonManager.getIcon(leaveButtonId, player));
    buttonManager.trackButton(player, leaveButtonId);
  }

  /** Helper method to generate consistent team button IDs */
  private String getTeamButtonId(CTFTeam team) {
    return "team_" + team.name().toLowerCase();
  }

  /** Helper method to generate consistent leave button ID */
  private String getLeaveButtonId() {
    return "leave";
  }

  /**
   * Creates a team selection button for a specific team.
   *
   * @param team The team this button represents
   * @return Configured Button instance
   */
  private Button createTeamButton(CTFTeam team) {
    String id =
        switch (team) {
          case BLUE -> "blue_team";
          case RED -> "red_team";
        };
    return new Button(getTeamButtonId(team))
        .creator(
            player -> {
              long teamSize = getTeamPreferenceCount(team);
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
        .consumer(event -> handleTeamSelection(event.getPlayer(), team));
  }

  /**
   * Handles team selection logic when a player clicks a team button.
   *
   * @param player The player selecting the team
   * @param team The team being selected
   */
  private synchronized void handleTeamSelection(Player player, CTFTeam team) {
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

    // Update both team buttons for all players
    buttonManager.updateButton(getTeamButtonId(CTFTeam.RED));
    buttonManager.updateButton(getTeamButtonId(CTFTeam.BLUE));
  }

  /** Helper method to count players who prefer a specific team */
  private long getTeamPreferenceCount(CTFTeam team) {
    synchronized (preferredTeam) {
      return preferredTeam.values().stream().filter(t -> t == team).count();
    }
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
              SpawnManager.getInstance().teleportSpawn(event.getPlayer());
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

  public void clearLobbyItems(Player player) {
    player.closeInventory();
    player.getInventory().clear();
    buttonManager.untrackButton(player);
  }

  /**
   * Gets all the player's in the match that are: Online In Lobby World
   *
   * @return Set of online players.
   */
  public Set<Player> getPlayers() {
    return getPlayers(player -> player.getWorld().equals(getWorld()));
  }

  /**
   * Gets all the online players and filters them based on the given Predicate argument.
   *
   * @param filter predicate for filtering players
   * @return Set of filtered online players
   */
  public Set<Player> getPlayers(Predicate<Player> filter) {
    return profiles.keySet().stream()
        .map(Bukkit::getPlayer)
        .filter(Objects::nonNull) // Filter out offline players
        .filter(filter)
        .collect(Collectors.toSet());
  }

  /**
   * Allows a player to rejoin an active match. Skips normal lobby setup and puts them directly into
   * the match with their original team.
   *
   * @param player The player rejoining
   * @param team The team they were originally on (can be null)
   */
  public void rejoin(Player player, CTFTeam team) {
    UUID uuid = player.getUniqueId();

    // Prevent duplicate joins
    if (profiles.containsKey(uuid)) {
      Main.warn("Player " + player.getName() + " attempted to rejoin lobby " + id + " twice.");
      return;
    }

    // Get or create profile
    Profile profile = ProfileManager.getInstance().getByIDCreate(uuid.toString());

    profiles.put(uuid, profile);

    // Set their team preference if they had one
    if (team != null) {
      synchronized (preferredTeam) {
        preferredTeam.put(player, team);
      }
    }

    // Teleport to lobby spawn (match will handle proper spawning)
    try {
      Location lobbySpawn = map.getTemplate().getPointWithWorld("lobbySpawn", world).getLocation();
      if (lobbySpawn == null) {
        Main.warn("Lobby spawn location is null for lobby " + id);
        return;
      }
      player.teleport(lobbySpawn);
    } catch (Exception e) {
      Main.severe("Failed to teleport player " + player.getName() + " to lobby " + id);
      e.printStackTrace();
      profiles.remove(uuid);
      return;
    }

    // Announce rejoin
    broadcastMessage("&2&l" + player.getName() + "&2 has rejoined the match.");

    // Setup UI
    sidebarGroup.addPlayer(player);
    LobbyManager.getInstance().addPlayerToLobby(player, this);

    // If match is active, handle match rejoin
    if (match != null && !match.isEnded()) {
      match.handlePlayerRejoin(player);
    }
  }

  /**
   * Removes a player from the lobby. Handles cleanup of UI, preferences, and notifications.
   *
   * @param player The player leaving the lobby
   */
  public synchronized void leave(Player player) {
    UUID uuid = player.getUniqueId();

    if (!profiles.containsKey(uuid)) {
      Main.warn(
          "Player " + player.getName() + " attempted to leave lobby " + id + " but wasn't in it.");
      return;
    }

    // Cleanup
    clearLobbyItems(player);
    profiles.remove(uuid);
    sidebarGroup.removePlayer(player);
    LobbyManager.getInstance().removePlayerFromLobby(player);

    // Announce leave
    broadcastMessage("&7&l" + player.getName() + "&7 has left the lobby.");

    // Update team button if they had a preference
    CTFTeam team = preferredTeam.remove(player);
    if (team != null) {
      buttonManager.updateButton(getTeamButtonId(team));
    }

    // Check if lobby should still run
    lobbyCheck();
  }

  /**
   * Broadcasts a formatted message to all players in the lobby.
   *
   * @param message The message to broadcast (supports color codes)
   */
  private void broadcastMessage(String message) {
    Component formatted = TextUtil.format(message);
    getPlayers().forEach(p -> p.sendMessage(formatted));
  }

  private void lobbyCheck() {
    if (match != null) {
      return;
    }
    sidebarGroup.updateAll(Placeholder.PLAYER_COUNT, String.valueOf(profiles.size()));
    if (profiles.size() >= gamemode.getMinPlayers()) {
      startCountdown();
      return;
    }
    stopCountdown();
    sidebarGroup.updateAll(
        Placeholder.UPDATING_MESSAGE,
        "&7Waiting for " + (gamemode.getMinPlayers() - profiles.size()) + " player(s)...");
  }

  /** Starts the countdown to match start. Uses ScheduledExecutorService for timing. */
  public synchronized void startCountdown() {
    // Prevent multiple countdowns
    if (scheduler != null && !scheduler.isShutdown()) {
      return;
    }

    scheduler = Executors.newScheduledThreadPool(1);
    AtomicInteger count = new AtomicInteger(MainConfig.getInstance().getLobbyCountdown());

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
              Bukkit.getScheduler().scheduleSyncDelayedTask(Main.getInstance(), this::startMatch);
            }
          } catch (Exception e) {
            Main.severe("Error during lobby countdown for lobby " + id);
            e.printStackTrace();
            shutdownScheduler();
          }
        };

    scheduler.scheduleAtFixedRate(countdownTask, 1, 1, TimeUnit.SECONDS);
  }

  /**
   * Announces the countdown to players based on the remaining time.
   *
   * @param remaining Seconds remaining in countdown
   */
  private void announceCountdown(int remaining) {
    String message = "&6Starting in " + remaining + " seconds!";
    sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, message);

    // Announce every second when <= 5 seconds, every 10 seconds otherwise
    boolean shouldAnnounce =
        remaining <= COUNTDOWN_FREQUENT_ANNOUNCE_THRESHOLD || remaining % 10 == 0;

    if (shouldAnnounce) {
      broadcastMessage(message);
    }
  }

  public void startMatch() {
    shutdownScheduler(); // precaution
    LobbyManager.getInstance().cancelDeleteTimer(this);
    status = LobbyStatus.ACTIVE;

    // Clear rejoin data for all players joining this new match
    // (they're committing to a new game)
    for (Player player : getPlayers()) {
      RejoinManager.getInstance().clearRejoinData(player);
    }

    match = gamemode.createMatch(this);
    match.start();
  }

  /** Stops the countdown if it's running. Announces cancellation to players. */
  public synchronized void stopCountdown() {
    if (scheduler != null && !scheduler.isShutdown()) {
      shutdownScheduler();
      broadcastMessage("&c&lCountdown Cancelled!&f Not enough players.");
    }
  }

  /** Safely shuts down the scheduler with proper cleanup. */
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

  public SidebarGroup getSidebarGroup() {
    return sidebarGroup;
  }

  // <editor-fold desc="ISidebarContext Implementation">
  @Override
  public String getContextId() {
    return id;
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getLobbySidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getLobbySidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    PlaceholderData data = new PlaceholderData();
    data.updateData(Placeholder.GAMEMODE, gamemode.getDisplayName());
    data.updateData(Placeholder.MAP_NAME, map.getDisplayName());
    data.updateData(Placeholder.MAX_PLAYERS, String.valueOf(gamemode.getMaxPlayers()));
    data.updateData(
        Placeholder.PLAYER_COUNT,
        String.valueOf(getPlayers().size() + 1)); // +1 for the joining player
    data.updateData(Placeholder.PLAYER_TEAM, "None"); // Default value
    return data;
  }

  // </editor-fold>

  /**
   * Cleans up resources when this lobby is destroyed. Must be called when the lobby is being
   * permanently removed.
   */
  public void cleanup() {
    buttonManager.cleanup();
  }

  public ButtonManager getButtonManager() {
    return buttonManager;
  }

  public Gamemode getGamemode() {
    return gamemode;
  }

  public Map getMap() {
    return map;
  }

  public World getWorld() {
    return world;
  }

  public LobbyStatus getStatus() {
    return status;
  }

  public void setStatus(LobbyStatus status) {
    this.status = status;
  }

  @Override
  public String getId() {
    return id;
  }

  public Match<?> getMatch() {
    return match;
  }

  public void setMatch(Match<?> match) {
    this.match = match;
  }

  public ConcurrentHashMap<UUID, Profile> getProfiles() {
    return profiles;
  }

  /**
   * Sets the profiles map. WARNING: This replaces the entire thread-safe map. Only use during
   * initialization.
   */
  @Deprecated
  public void setProfiles(HashMap<UUID, Profile> profiles) {
    this.profiles.clear();
    this.profiles.putAll(profiles);
  }

  public void broadcast(String message) {
    getPlayers().forEach(player -> player.sendMessage(TextUtil.format(message)));
  }

  public void broadcast(Sound sound, float volume, float pitch) {
    getPlayers().forEach(player -> player.playSound(player.getLocation(), sound, volume, pitch));
  }

  public void broadcast(Location location, Sound sound, float volume, float pitch) {
    getPlayers().forEach(player -> player.playSound(location, sound, volume, pitch));
  }
}

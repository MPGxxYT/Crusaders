package me.mortaldev.crusaders.modules.lobby;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.SidebarWrapper;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
import me.mortaldev.crusaders.modules.sidebar.*;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

public class Lobby implements CRUD.Identifiable, ISidebarContext {

  // Constants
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
  private volatile Match<?> match = null;

  // UI components
  private final SidebarGroup sidebarGroup;
  private final ButtonManager buttonManager;

  // Managers
  private final LobbyManager lobbyManager;
  private final ProfileManager profileManager;
  private final RejoinManager rejoinManager;

  // Gamemode-specific behavior
  private final IGamemodeHandler gamemodeHandler;

  // Lobby Components
  private final LobbyCountdown lobbyCountdown;

  public Lobby(
      String id,
      Gamemode gamemode,
      Map map,
      World world,
      LobbyManager lobbyManager,
      ProfileManager profileManager,
      SpawnManager spawnManager,
      RejoinManager rejoinManager,
      IGamemodeHandler gamemodeHandler) {
    this.id = id;
    this.gamemode = gamemode;
    this.map = map;
    this.world = world;
    this.sidebarGroup = new SidebarGroup(this);
    this.buttonManager = new ButtonManager("lobby:" + id);
    this.lobbyManager = lobbyManager;
    this.profileManager = profileManager;
    this.rejoinManager = rejoinManager;
    this.gamemodeHandler = gamemodeHandler;

    // Lobby Components
    this.lobbyCountdown = new LobbyCountdown(this);
    LobbyButtonFactory lobbyButtonFactory = new LobbyButtonFactory(spawnManager);

    // Register global buttons (class, ultimate, leave)
    buttonManager.registerButton(lobbyButtonFactory.createLeaveButton());
    buttonManager.registerButton(lobbyButtonFactory.createClassSelectorButton());
    buttonManager.registerButton(lobbyButtonFactory.createUltimateSelectorButton());

    // Delegate gamemode-specific button registration to handler
    gamemodeHandler.registerButtons(buttonManager, this);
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
    Profile profile = profileManager.getByIDCreate(uuid.toString());

    profiles.put(uuid, profile);

    // Teleport to lobby spawn
    if (setupPlayer(player, uuid)) return;

    // Announce join
    broadcast("&2&l" + player.getName() + "&2 has joined the lobby.");

    // Delegate to gamemode handler
    gamemodeHandler.handlePlayerJoin(player);

    // Setup UI
    sidebarGroup.addPlayer(player);
    gamemodeHandler.giveLobbyItems(player, buttonManager);
    lobbyManager.addPlayerToLobby(player, this);

    // Check if we can start
    lobbyCheck();
  }

  private boolean setupPlayer(Player player, UUID uuid) {
    try {
      Location lobbySpawn = map.getTemplate().getPointWithWorld("lobbySpawn", world).getLocation();
      if (lobbySpawn == null) {
        Main.warn("Lobby spawn location is null for lobby " + id);
        return true;
      }
      player.teleport(lobbySpawn);
    } catch (Exception e) {
      Main.severe("Failed to teleport player " + player.getName() + " to lobby " + id);
      Main.info(e.toString());
      profiles.remove(uuid);
      return true;
    }
    return false;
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

    String redTeamButtonId = getTeamButtonId(BaseTeams.RED);
    String blueTeamButtonId = getTeamButtonId(BaseTeams.BLUE);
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
  private String getTeamButtonId(BaseTeams team) {
    return "team_" + team.name().toLowerCase();
  }

  /** Helper method to generate consistent leave button ID */
  private String getLeaveButtonId() {
    return "leave";
  }

  public void clearLobbyItems(Player player) {
    player.closeInventory();
    player.getInventory().clear();
    buttonManager.untrackButton(player);
  }

  public IGamemodeHandler getGamemodeHandler() {
    return gamemodeHandler;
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
  public void rejoin(Player player, BaseTeams team) {
    UUID uuid = player.getUniqueId();

    // Prevent duplicate joins
    if (profiles.containsKey(uuid)) {
      Main.warn("Player " + player.getName() + " attempted to rejoin lobby " + id + " twice.");
      return;
    }

    // Get or create profile
    Profile profile = profileManager.getByIDCreate(uuid.toString());

    profiles.put(uuid, profile);

    // Set their team preference if they had one
    if (team != null) {
      gamemodeHandler.setTeamPreference(player, team);
    }

    // Teleport to lobby spawn (match will handle proper spawning)
    if (setupPlayer(player, uuid)) return;

    // Announce rejoin
    broadcast("&2&l" + player.getName() + "&2 has rejoined the match.");

    // Setup UI
    sidebarGroup.addPlayer(player);
    lobbyManager.addPlayerToLobby(player, this);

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
    lobbyManager.removePlayerFromLobby(player);

    // Announce leave
    broadcast("&7&l" + player.getName() + "&7 has left the lobby.");

    // Delegate to gamemode handler
    gamemodeHandler.handlePlayerLeave(player);

    // Check if lobby should still run
    lobbyCheck();
  }

  private void lobbyCheck() {
    if (match != null) {
      return;
    }
    sidebarGroup.updateAll(Placeholder.PLAYER_COUNT, String.valueOf(profiles.size()));
    if (profiles.size() >= gamemode.getMinPlayers()) {
      lobbyCountdown.startCountdown();
      return;
    }
    lobbyCountdown.stopCountdown();
    sidebarGroup.updateAll(
        Placeholder.UPDATING_MESSAGE,
        "&7Waiting for " + (gamemode.getMinPlayers() - profiles.size()) + " player(s)...");
  }

  public void startMatch() {
    lobbyCountdown.shutdownScheduler(); // precaution
    lobbyManager.cancelDeleteTimer(this);
    status = LobbyStatus.ACTIVE;

    // Clear rejoin data for all players joining this new match
    // (they're committing to a new game)
    for (Player player : getPlayers()) {
      rejoinManager.clearRejoinData(player);
    }

    match = gamemode.createMatch(this);
    match.start();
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

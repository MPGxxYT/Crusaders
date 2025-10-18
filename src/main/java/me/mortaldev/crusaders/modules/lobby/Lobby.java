package me.mortaldev.crusaders.modules.lobby;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.match.IMatch;
import me.mortaldev.crusaders.match.ctf.CTFTeam;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.sidebar.*;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

public class Lobby implements CRUD.Identifiable, ISidebarContext {

  private final String id;
  private final Gamemode gamemode;
  private final Map map;
  private final World world;
  private LobbyStatus status = LobbyStatus.LOADING;
  private HashMap<UUID, Profile> profiles = new HashMap<>();
  private ScheduledExecutorService scheduler;
  private final SidebarGroup sidebarGroup;
  private IMatch iMatch = null;
  private LinkedHashMap<Player, CTFTeam> preferredTeam = new LinkedHashMap<>();

  public Lobby(String id, Gamemode gamemode, Map map, World world) {
    this.id = id;
    this.gamemode = gamemode;
    this.map = map;
    this.world = world;
    this.sidebarGroup = new SidebarGroup(this);

    // Register lobby-specific buttons with unique IDs
    ButtonManager.getInstance().registerButton(createTeamButton(CTFTeam.RED));
    ButtonManager.getInstance().registerButton(createTeamButton(CTFTeam.BLUE));
    ButtonManager.getInstance().registerButton(createLeaveButton());
  }

  public LinkedHashMap<Player, CTFTeam> getPreferredTeam() {
    return preferredTeam;
  }

  public void join(Player player) {
    if (profiles.containsKey(player.getUniqueId())) {
      return;
    }
    Profile profile =
        ProfileManager.getInstance()
            .getByID(player.getUniqueId().toString())
            .orElse(Profile.create(player.getUniqueId().toString()));
    profiles.put(player.getUniqueId(), profile);
    ProfileManager.getInstance().add(profile);
    //    profile.editMatchProfile((matchProfile -> matchProfile.setLastLobbyID(id)));
    Location lobbySpawn = map.getTemplate().getPoint("lobbySpawn", world).getLocation();
    player.teleport(lobbySpawn);
    getPlayers()
        .forEach(
            p ->
                p.sendMessage(
                    TextUtil.format("&2&l" + player.getName() + "&2 has joined the lobby.")));
    sidebarGroup.addPlayer(player);
    giveLobbyItems(player);
    LobbyManager.getInstance().addPlayerToLobby(player, this);
    lobbyCheck();
  }

  public void giveLobbyItems(Player player) {
    PlayerInventory inventory = player.getInventory();
    player.closeInventory();
    inventory.clear();

    String redTeamButtonId = id + "_team_red";
    String blueTeamButtonId = id + "_team_blue";
    String leaveButtonId = id + "_leave";

    inventory.setItem(0, ButtonManager.getInstance().getIcon(redTeamButtonId, player));
    ButtonManager.getInstance().trackButton(player, 0, redTeamButtonId);

    inventory.setItem(1, ButtonManager.getInstance().getIcon(blueTeamButtonId, player));
    ButtonManager.getInstance().trackButton(player, 1, blueTeamButtonId);

    inventory.setItem(3, ButtonManager.getInstance().getIcon("ultimate_selector", player));
    inventory.setItem(4, ButtonManager.getInstance().getIcon("class_selector", player));

    inventory.setItem(8, ButtonManager.getInstance().getIcon(leaveButtonId, player));
    ButtonManager.getInstance().trackButton(player, 8, leaveButtonId);
  }

  private Button createTeamButton(CTFTeam team) {
    String buttonId = id + "_team_" + team.name().toLowerCase();
    return new Button(buttonId)
        .creator(
            player -> {
              long teamSize =
                  getPlayers().stream().filter(p -> preferredTeam.get(p) == team).count();
              return ItemStackHelper.builder(team.getItemMaterial())
                  .name(team.getColorCode() + "Join " + "&l" + team.getName() + " Team")
                  .addLore(
                      "&7Click to join " + team.getColorCode() + "&l" + team.getName() + " Team.")
                  .addLore("&7Teams will auto balance if uneven.")
                  .addLore("")
                  .addLore("&fPlayers: " + team.getColorCode() + teamSize)
                  .build();
            })
        .consumer(
            event -> {
              if (preferredTeam.containsKey(event.getPlayer())
                  && preferredTeam.get(event.getPlayer()).equals(team)) {
                event
                    .getPlayer()
                    .sendMessage(
                        TextUtil.format(
                            "&7You're already on the "
                                + team.getColorCode()
                                + "&l"
                                + team.getName()
                                + " Team&7."));
                return;
              }
              preferredTeam.remove(event.getPlayer());
              preferredTeam.put(event.getPlayer(), team);
              event
                  .getPlayer()
                  .sendMessage(
                      TextUtil.format(
                          team.getColorCode() + "You joined &l" + team.getName() + " Team!"));
              event
                  .getPlayer()
                  .sendMessage(TextUtil.format("&7Teams will auto balance if uneven."));

              // Trigger an update for both team buttons for all players in the lobby
              ButtonManager.getInstance().updateButton(id + "_team_red");
              ButtonManager.getInstance().updateButton(id + "_team_blue");
            });
  }

  private Button createLeaveButton() {
    String buttonId = id + "_leave";
    return new Button(buttonId)
        .creator(
            player ->
                ItemStackHelper.builder(Material.RED_BED)
                    .name("&c&lLeave Lobby")
                    .addLore("&7Click to leave and return to spawn.")
                    .build())
        .consumer(
            event -> {
              SpawnManager.getInstance().teleportSpawn(event.getPlayer());
            });
  }

  public void clearLobbyItems(Player player) {
    player.closeInventory();
    player.getInventory().clear();
    // When clearing items, we must also stop tracking them
    for (int i = 0; i < player.getInventory().getSize(); i++) {
      ButtonManager.getInstance().untrackButton(player, i);
    }
  }

  public Set<Player> getPlayers() {
    return profiles.keySet().stream().map(Bukkit::getPlayer).collect(Collectors.toSet());
  }

  public void leave(Player player) {
    UUID uuid = player.getUniqueId();
    if (!profiles.containsKey(uuid)) {
      return;
    }
    clearLobbyItems(player);
    profiles.remove(uuid);
    getPlayers()
        .forEach(
            p ->
                p.sendMessage(
                    TextUtil.format("&7&l" + player.getName() + "&7 has left the lobby.")));
    sidebarGroup.removePlayer(player);
    LobbyManager.getInstance().removePlayerFromLobby(player);
    lobbyCheck();
  }

  private void lobbyCheck() {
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

  public void startCountdown() {
    if (scheduler != null && !scheduler.isShutdown()) {
      return;
    }
    scheduler = Executors.newScheduledThreadPool(1);
    AtomicInteger count = new AtomicInteger(15);
    String message = "&6Starting in " + count.get() + " seconds!";
    getPlayers().forEach(player -> player.sendMessage(TextUtil.format(message)));

    sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, message);

    Runnable countdownTask =
        () -> {
          int afterCount = count.decrementAndGet();
          String sideMessage = "&6Starting in " + afterCount + " seconds!";
          sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, sideMessage);

          if (afterCount > 5) {
            if (afterCount % 10 == 0) {
              getPlayers().forEach(player -> player.sendMessage(TextUtil.format(sideMessage)));
            }
          } else if (afterCount > 0) {
            getPlayers().forEach(player -> player.sendMessage(TextUtil.format(sideMessage)));
          } else {
            scheduler.shutdown();
            Bukkit.getScheduler().scheduleSyncDelayedTask(Main.getInstance(), this::startMatch);
          }
        };
    scheduler.scheduleAtFixedRate(countdownTask, 0, 1, TimeUnit.SECONDS);
  }

  public void startMatch() {
    LobbyManager.getInstance().cancelDeleteTimer(this);
    status = LobbyStatus.ACTIVE;
    iMatch = gamemode.createMatch(this);
    iMatch.start();
  }

  public void stopCountdown() {
    if (scheduler != null && !scheduler.isShutdown()) {
      scheduler.shutdown();
      getPlayers()
          .forEach(
              player ->
                  player.sendMessage(
                      TextUtil.format("&c&lCountdown Cancelled!&f Not enough players.")));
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

  public IMatch getiMatch() {
    return iMatch;
  }

  public void setiMatch(IMatch iMatch) {
    this.iMatch = iMatch;
  }

  public HashMap<UUID, Profile> getProfiles() {
    return profiles;
  }

  public void setProfiles(HashMap<UUID, Profile> profiles) {
    this.profiles = profiles;
  }
}

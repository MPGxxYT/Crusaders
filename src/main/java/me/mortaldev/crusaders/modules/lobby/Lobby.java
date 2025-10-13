package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.match.IMatch;
import me.mortaldev.crusaders.match.ctf.CTFBuildPhase;
import me.mortaldev.crusaders.match.ctf.CTFMatch;
import me.mortaldev.crusaders.match.ctf.CTFPVPPhase;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.sidebar.*;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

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

  public Lobby(String id, Gamemode gamemode, Map map, World world) {
    this.id = id;
    this.gamemode = gamemode;
    this.map = map;
    this.world = world;
    this.sidebarGroup = new SidebarGroup(this);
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
    lobbyCheck();
  }

  public void giveLobbyItems(Player player) {
    PlayerInventory inventory = player.getInventory();
    player.closeInventory();
    inventory.clear();
    ItemStack redTeamDye =
        ItemStackHelper.builder(Material.RED_DYE)
            .name("&c&lRed Team")
            .addLore("&7Click to join!")
            .build();
    ItemStack blueTeamDye =
        ItemStackHelper.builder(Material.BLUE_DYE)
            .name("&9&lBlue Team")
            .addLore("&7Click to join!")
            .build();
    ItemStack ultimateSelector =
        ItemStackHelper.builder(Material.DIAMOND)
            .name("&1&lUltimates")
            .addLore("&7Select your ultimate.")
            .addLore("&cThis cannot be changed once the game has begun!")
            .build();
    ItemStack classSelector =
        ItemStackHelper.builder(Material.NETHER_STAR)
            .name("&9&lClasses")
            .addLore("&7Select your class.")
            .build();
    ItemStack leaveButton =
        ItemStackHelper.builder(Material.RED_BED)
            .name("&cLeave this Lobby")
            .addLore("&7Click to leave and return to spawn.")
            .build();
    inventory.setItem(0, redTeamDye);
    inventory.setItem(1, blueTeamDye);
    inventory.setItem(3, ultimateSelector);
    inventory.setItem(4, classSelector);
    inventory.setItem(8, leaveButton);
  }

  public void clearLobbyItems(Player player) {
    player.closeInventory();
    player.getInventory().clear();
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
    iMatch = new CTFMatch(this);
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
    return MainConfig.getInstance().getLobbySidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return MainConfig.getInstance().getLobbySidebarTitle();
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

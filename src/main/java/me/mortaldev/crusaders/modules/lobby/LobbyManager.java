package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.WorldCreator;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

public class LobbyManager {
  private static class Singleton {
    private static final LobbyManager INSTANCE = new LobbyManager();
  }

  public static LobbyManager getInstance() {
    return Singleton.INSTANCE;
  }

  private final HashSet<Lobby> lobbies;

  private LobbyManager() {
    lobbies = new HashSet<>();
  }

  public ItemStack getLobbyDisplayStack(Lobby lobby) {
    LobbyStatus status = lobby.getStatus();
    ItemStackHelper.Builder itemStack =
        ItemStackHelper.builder(getMaterialByStatus(status))
            .name("&3&l" + lobby.getId())
            .addLore()
            .addLore("&fStatus: " + status.getColor() + status.getDisplayName())
            .addLore("&fMode: &6&l" + lobby.getGamemode().getDisplayName())
            .addLore("&fMap: &d" + lobby.getMap().getDisplayName())
            .addLore(
                "&fPlayers: &3"
                    + lobby.getProfiles().size()
                    + "&7/&3"
                    + lobby.getGamemode().getMaxPlayers())
            .addLore()
            .addLore("&7Click to manage this lobby.");
    return itemStack.build();
  }

  private Material getMaterialByStatus(LobbyStatus status) {
    return switch (status) {
      case LOADING -> Material.GRAY_STAINED_GLASS_PANE;
      case OPEN -> Material.LIME_STAINED_GLASS_PANE;
      case STARTING -> Material.GREEN_STAINED_GLASS_PANE;
      case ACTIVE -> Material.YELLOW_STAINED_GLASS_PANE;
      case CLOSED -> Material.RED_STAINED_GLASS_PANE;
    };
  }

  public void joinLobby(Player player, Gamemode gamemode) {
    player.sendMessage(TextUtil.format("&7Finding lobby..."));
    Lobby lobby =
        getAvailableLobbies().stream()
            .filter(l -> l.getGamemode().equals(gamemode))
            .findFirst()
            .orElseGet(() -> generateLobby(gamemode));

    if (lobby == null) {
      player.sendMessage(
          TextUtil.format(
              "&cCould not find or create a lobby for &e" + gamemode.getDisplayName() + "&c."));
      return;
    }
    player.sendMessage(TextUtil.format("&7Joining lobby &e" + lobby.getId() + "&7."));
    lobby.join(player);
  }

  private Lobby generateLobby(Gamemode gamemode) {
    String id = generateLobbyId();
    Set<Map> maps = MapManager.getInstance().getByGamemode(gamemode);
    if (maps.isEmpty()) {
      return null;
    }
    List<Map> mapList = new ArrayList<>(maps);
    Map randomMap = mapList.get(new Random().nextInt(mapList.size()));
    World lobbyWorld = generateLobbyWorld(randomMap, id);
    Lobby lobby = new Lobby(id, gamemode, randomMap, lobbyWorld);
    addLobby(lobby);
    return lobby;
  }

  private World generateLobbyWorld(Map map, String id) {
    World sourceWorld = map.getWorld();
    if (sourceWorld == null) {
      return null;
    }
    World world = new WorldCreator(id).copy(sourceWorld).createWorld();
    world.setAutoSave(false);
    return world;
  }

  public String generateLobbyId() {
    final String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    final Random random = new Random();
    String id;
    do {
      id =
          random
              .ints(6, 0, characters.length())
              .mapToObj(characters::charAt)
              .collect(StringBuilder::new, StringBuilder::append, StringBuilder::append)
              .toString();
    } while (hasLobby(id));
    return id;
  }

  private void killLobby(Lobby lobby) {
    lobby.setStatus(LobbyStatus.CLOSED);
    lobby
        .getWorld()
        .getPlayers()
        .forEach(
            player -> {
              player.sendMessage(TextUtil.format("&c&lLobby is closing! Sending you to spawn!"));
              player.teleport(MainDataCRUD.getInstance().get().getSpawnWorld().getSpawnLocation());
            });
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              World world = lobby.getWorld();
              if (world != null) {
                Bukkit.unloadWorld(world, false);
                deleteWorldFolder(world.getWorldFolder());
              }
              removeLobby(lobby);
            },
            20L);
  }

  /**
   * Recursively deletes a folder and all its contents.
   *
   * @param path The File object for the folder to delete.
   * @return true if the folder was successfully deleted, false otherwise.
   */
  private boolean deleteWorldFolder(File path) {
    if (path.exists()) {
      File[] files = path.listFiles();
      if (files != null) {
        for (File file : files) {
          if (file.isDirectory()) {
            deleteWorldFolder(file);
          } else {
            file.delete();
          }
        }
      }
    }
    return path.delete();
  }

  public HashSet<Lobby> getLobbies() {
    return lobbies;
  }

  public Set<Lobby> getLobbyByGamemode(Gamemode gamemode) {
    return getAvailableLobbies().stream()
        .filter((lobby) -> lobby.getGamemode().equals(gamemode))
        .collect(Collectors.toSet());
  }

  public Set<Lobby> getAvailableLobbies() {
    return lobbies.stream()
        .filter(
            (lobby) ->
                lobby.getStatus().equals(LobbyStatus.OPEN)
                    || (lobby.getStatus().equals(LobbyStatus.STARTING)
                        && lobby.getGamemode().getMaxPlayers() < lobby.getProfiles().size()))
        .collect(Collectors.toSet());
  }

  public void addLobby(Lobby lobby) {
    lobbies.add(lobby);
  }

  public void removeLobby(Lobby lobby) {
    lobbies.remove(lobby);
  }

  public Optional<Lobby> getLobby(String id) {
    for (Lobby lobby : lobbies) {
      if (lobby.getId().equals(id)) {
        return Optional.of(lobby);
      }
    }
    return Optional.empty();
  }

  public boolean hasLobby(String id) {
    for (Lobby lobby : lobbies) {
      if (lobby.getId().equals(id)) {
        return true;
      }
    }
    return false;
  }
}

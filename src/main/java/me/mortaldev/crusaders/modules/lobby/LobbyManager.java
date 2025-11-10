package me.mortaldev.crusaders.modules.lobby;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.classes.abilities.Medkit;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class LobbyManager {

  private static class Singleton {
    private static final LobbyManager INSTANCE = new LobbyManager();
  }

  public static LobbyManager getInstance() {
    return Singleton.INSTANCE;
  }

  private final Set<Lobby> lobbies;
  private Map lastGeneratedMap;

  private LobbyManager() {
    lobbies = ConcurrentHashMap.newKeySet();
  }

  private final Set<UUID> searchingForLobby = ConcurrentHashMap.newKeySet();
  private final ConcurrentHashMap<Lobby, Integer> scheduledLobbies = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<Player, Lobby> playerLobbies = new ConcurrentHashMap<>();

  public void addPlayerToLobby(Player player, Lobby lobby) {
    playerLobbies.put(player, lobby);
  }

  public void removePlayerFromLobby(Player player) {
    playerLobbies.remove(player);
  }

  public Lobby getLobbyByPlayer(Player player) { //
    return playerLobbies.get(player);
  }

  public void init() {
    // Initialization logic if needed in the future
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
            .addLore("&7( left-click to join )")
            .addLore("&7( right-click to kill )");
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

  public void closeAllLobbies() {
    for (Lobby lobby : new ArrayList<>(lobbies)) {
      closeLobby(lobby);
    }
  }

  public Optional<Lobby> getLobbyByWorld(World fromWorld) {
    return lobbies.stream().filter(lobby -> lobby.getWorld().equals(fromWorld)).findFirst();
  }

  public Set<Lobby> getLobbiesByStatus(LobbyStatus status) {
    return lobbies.stream()
        .filter(lobby -> lobby.getStatus() == status)
        .collect(Collectors.toSet());
  }

  public void joinLobby(Player player, Lobby lobby) {
    if (getAvailableLobbies().contains(lobby)) {
      lobby.join(player);
      return;
    }
    player.sendMessage(TextUtil.format("&cLobby doesnt exist anymore."));
  }

  public void joinLobby(Player player, String id) {
    getAvailableLobbies().stream()
        .filter(lobby -> lobby.getId().equalsIgnoreCase(id))
        .findFirst()
        .ifPresentOrElse(
            lobby -> lobby.join(player),
            () -> player.sendMessage(TextUtil.format("&cLobby not found!")));
  }

  public void joinLobby(Player player, Gamemode gamemode) {
    player.closeInventory();
    if (searchingForLobby.contains(player.getUniqueId())) {
      player.sendMessage(TextUtil.format("&cAlready searching for a lobby!"));
      return;
    }
    searchingForLobby.add(player.getUniqueId());
    player.sendMessage(TextUtil.format("&7Finding lobby..."));
    Lobby lobby =
        getAvailableLobbies().stream()
            .filter(l -> l.getGamemode().equals(gamemode))
            .findFirst()
            .orElseGet(() -> generateLobby(gamemode));

    searchingForLobby.remove(player.getUniqueId());
    if (lobby == null) {
      player.sendMessage(
          TextUtil.format(
              "&cCould not find or create a lobby for &e" + gamemode.getDisplayName() + "&c."));
      return;
    }
    player.sendMessage(TextUtil.format("&7Joining lobby &e" + lobby.getId() + "&7."));
    lobby.join(player);
  }

  public void startDeleteTimer(Lobby lobby) {
    scheduledLobbies.put(
        lobby,
        Bukkit.getScheduler()
            .scheduleSyncRepeatingTask(
                Main.getInstance(),
                () -> {
                  if (lobbies.contains(lobby) && lobby.getPlayers().isEmpty()) {
                    closeLobby(lobby);
                  }
                },
                20 * 15, // Initial delay of 15 seconds before first check
                20 * 15)); // Then check every 15 seconds
  }

  public void cancelDeleteTimer(Lobby lobby) {
    if (scheduledLobbies.containsKey(lobby)) {
      Bukkit.getScheduler().cancelTask(scheduledLobbies.remove(lobby));
    }
  }

  /**
   * Force generates a lobby with a specific map.
   *
   * @param map The map to use for the lobby
   * @param gamemode The gamemode for the lobby
   * @param autoDelete Whether to automatically delete the lobby when empty
   * @return The generated Lobby, or null if generation failed
   */
  public Lobby forceGenerateLobby(Map map, Gamemode gamemode, boolean autoDelete) {
    if (map == null) {
      Main.getInstance().getLogger().severe("Cannot generate lobby: Map is null");
      return null;
    }

    String id = generateLobbyId();
    Main.getInstance().getLogger().info("Force generating lobby " + id + " with map: " + map.getId());

    World lobbyWorld = generateLobbyWorld(map, id);
    if (lobbyWorld == null) {
      Main.getInstance().getLogger().severe("Failed to generate lobby world for: " + id);
      return null;
    }

    Lobby lobby = new Lobby(id, gamemode, map, lobbyWorld);
    addLobby(lobby);
    lobby.setStatus(LobbyStatus.OPEN);

    if (autoDelete) {
      startDeleteTimer(lobby);
    }

    Main.getInstance().getLogger().info("Successfully generated lobby: " + id + " (autoDelete: " + autoDelete + ")");
    return lobby;
  }

  /**
   * Force generates a lobby with a specific map (with auto-delete enabled).
   *
   * @param map The map to use for the lobby
   * @param gamemode The gamemode for the lobby
   * @return The generated Lobby, or null if generation failed
   */
  public Lobby forceGenerateLobby(Map map, Gamemode gamemode) {
    return forceGenerateLobby(map, gamemode, true);
  }

  /**
   * Force generates a lobby with a specific map ID.
   *
   * @param mapId The ID of the map to use
   * @param gamemode The gamemode for the lobby
   * @param autoDelete Whether to automatically delete the lobby when empty
   * @return The generated Lobby, or null if map not found or generation failed
   */
  public Lobby forceGenerateLobby(String mapId, Gamemode gamemode, boolean autoDelete) {
    Optional<Map> mapOptional = MapManager.getInstance().getByID(mapId);
    if (mapOptional.isEmpty()) {
      Main.getInstance().getLogger().severe("Cannot generate lobby: Map '" + mapId + "' not found");
      return null;
    }
    return forceGenerateLobby(mapOptional.get(), gamemode, autoDelete);
  }

  /**
   * Force generates a lobby with a specific map ID (with auto-delete enabled).
   *
   * @param mapId The ID of the map to use
   * @param gamemode The gamemode for the lobby
   * @return The generated Lobby, or null if map not found or generation failed
   */
  public Lobby forceGenerateLobby(String mapId, Gamemode gamemode) {
    return forceGenerateLobby(mapId, gamemode, true);
  }

  private Lobby generateLobby(Gamemode gamemode) {
    String id = generateLobbyId();
    Set<Map> maps = MapManager.getInstance().getByGamemode(gamemode);
    if (maps.isEmpty()) {
      return null;
    }
    List<Map> mapList = new ArrayList<>(maps);
    Map randomMap = mapList.get(new Random().nextInt(mapList.size()));
    while (randomMap == lastGeneratedMap) {
      randomMap = mapList.get(new Random().nextInt(mapList.size()));
    }
    lastGeneratedMap = randomMap;
    World lobbyWorld = generateLobbyWorld(randomMap, id);
    Lobby lobby = new Lobby(id, gamemode, randomMap, lobbyWorld);
    addLobby(lobby);
    lobby.setStatus(LobbyStatus.OPEN);
    startDeleteTimer(lobby);
    return lobby;
  }

  private World generateLobbyWorld(Map map, String id) {
    World sourceWorld = map.getWorld();
    if (sourceWorld == null) { // Ensure the source world from the map object exists
      Main.getInstance().getLogger().severe("Source world for map '" + map.getId() + "' is null!");
      return null;
    }

    // Save the source world to ensure all recent changes are written to disk
    sourceWorld.save();

    File sourceFolder = sourceWorld.getWorldFolder();
    File destinationFolder = new File(Bukkit.getWorldContainer(), id);

    try {
      copyFolder(sourceFolder, destinationFolder);
    } catch (IOException e) {
      Main.getInstance().getLogger().severe("Failed to copy world folder for lobby '" + id + "'");
      e.printStackTrace();
      return null;
    }

    // IMPORTANT: Delete the uid.dat and session.lock files from the new world folder.
    // This prevents Bukkit from thinking it's the same world and failing to load.
    new File(destinationFolder, "uid.dat").delete();
    new File(destinationFolder, "session.lock").delete();

    // Now, create and load the world from the copied folder.
    World world = new WorldCreator(id).createWorld();
    if (world != null) {
      world.setAutoSave(false);
    }
    world.setGameRule(GameRule.LOCATOR_BAR, false);
    return world;
  }

  public String generateLobbyId() {
    final String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    final String numbers = "0123456789";
    final Random random = new Random();
    String id;
    do {
      StringBuilder sb = new StringBuilder(6);
      // Add 3 random letters
      for (int i = 0; i < 3; i++) {
        sb.append(letters.charAt(random.nextInt(letters.length())));
      }
      // Add 3 random numbers
      for (int i = 0; i < 3; i++) {
        sb.append(numbers.charAt(random.nextInt(numbers.length())));
      }

      // Shuffle the characters to mix letters and numbers
      List<Character> characters = sb.chars().mapToObj(c -> (char) c).collect(Collectors.toList());
      Collections.shuffle(characters);
      id =
          characters.stream()
              .collect(StringBuilder::new, StringBuilder::append, StringBuilder::append)
              .toString();
    } while (hasLobby(id) || new File(Bukkit.getWorldContainer(), id).exists());
    return id;
  }

  private void killLobby(Lobby lobby) {
    World world = lobby.getWorld();
    if (world != null) {
      Bukkit.unloadWorld(world, false);
      try {
        deleteWorldFolder(world.getWorldFolder());
      } catch (IOException e) {
        Main.getInstance().getLogger().severe("Failed to delete world folder: " + world.getName());
      }
    }
    removeLobby(lobby);
  }

  public void closeLobby(Lobby lobby) {
    if (lobby.getMatch() != null && !lobby.getMatch().isEnded()) {
      lobby.getMatch().end();
    }
    lobby.setStatus(LobbyStatus.CLOSED);
    lobby
        .getWorld()
        .getPlayers()
        .forEach(
            player -> {
              lobby.leave(player);
              player.sendMessage(TextUtil.format("&c&lLobby is closing! &cSending you to spawn!"));
              SpawnManager.getInstance().teleportSpawn(player);
            });
    // Clean up button manager
    lobby.cleanup();
    // Clear rejoin data for this lobby
    RejoinManager.getInstance().clearLobbyData(lobby);
    killLobby(lobby);
  }

  /**
   * Recursively deletes a folder and all its contents.
   *
   * @param path The File object for the folder to delete.
   * @return true if the folder was successfully deleted, false otherwise.
   */
  private boolean deleteWorldFolder(File path) throws IOException {
    if (path.exists()) {
      File[] files = path.listFiles();
      if (files != null) {
        for (File file : files) {
          if (file.isDirectory()) {
            deleteWorldFolder(file);
          } else {
            Files.delete(file.toPath());
          }
        }
      }
    }
    return Files.deleteIfExists(path.toPath());
  }

  private void copyFolder(File source, File destination) throws IOException {
    if (source.isDirectory()) {
      if (!destination.exists()) {
        destination.mkdirs();
      }
      String[] files = source.list();
      if (files == null) return;
      for (String file : files) {
        // Skip files and folders that are session-specific or contain player data.
        if (file.equals("session.lock") || file.equals("uid.dat") || file.equals("playerdata")) {
          continue;
        }
        File srcFile = new File(source, file);
        File destFile = new File(destination, file);
        copyFolder(srcFile, destFile);
      }
    } else {
      Files.copy(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
  }

  public Set<Lobby> getLobbies() {
    return lobbies;
  }

  public Set<Lobby> getLobbyByGamemode(Gamemode gamemode) {
    return getAvailableLobbies().stream()
        .filter((lobby) -> lobby.getGamemode().equals(gamemode))
        .collect(Collectors.toSet());
  }

  public Set<Lobby> getLobbyByGamemodeAndStatus(Gamemode gamemode, LobbyStatus status) {
    return getAvailableLobbies().stream()
        .filter((lobby) -> lobby.getGamemode().equals(gamemode) && lobby.getStatus().equals(status))
        .collect(Collectors.toSet());
  }

  public Set<Lobby> getAvailableLobbies() {
    return lobbies.stream()
        .filter(
            (lobby) ->
                lobby.getStatus().equals(LobbyStatus.OPEN)
                    || (lobby.getStatus().equals(LobbyStatus.STARTING)
                        && lobby.getProfiles().size() < lobby.getGamemode().getMaxPlayers()))
        .collect(Collectors.toSet());
  }

  public Set<World> getAllLobbyWorlds() {
    return lobbies.stream().map(Lobby::getWorld).collect(Collectors.toSet());
  }

  public void addLobby(Lobby lobby) {
    lobbies.add(lobby);
  }

  public void removeLobby(Lobby lobby) {
    lobbies.remove(lobby);
    if (scheduledLobbies.containsKey(lobby)) {
      Bukkit.getScheduler().cancelTask(scheduledLobbies.remove(lobby));
    }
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

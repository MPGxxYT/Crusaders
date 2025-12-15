package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.maps.Map;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.Set;

public interface ILobbyManager {
  void addPlayerToLobby(Player player, Lobby lobby);
  void removePlayerFromLobby(Player player);
  Lobby getLobbyByPlayer(Player player);
  ItemStack getLobbyDisplayStack(Lobby lobby);
  Material getMaterialByStatus(LobbyStatus status);
  void closeAllLobbies();
  Optional<Lobby> getLobbyByWorld(World world);
  Set<Lobby> getLobbiesByStatus(LobbyStatus status);
  void joinLobby(Player player, Gamemode gamemode);
  void startDeleteTimer(Lobby lobby);
  void cancelDeleteTimer(Lobby lobby);
  Lobby forceGenerateLobby(Map map, Gamemode gamemode, boolean autoDelete);
//  Lobby generateLobby(Gamemode gamemode);
//  World generateLobbyWorld(Map map, String id);
  String generateLobbyId();
//  void killLobby(Lobby lobby);
  void closeLobby(Lobby lobby);
//  boolean deleteWorldFolder(File path) throws IOException;
//  void copyFolder(File source, File destination) throws IOException;
  Set<Lobby> getLobbies();
  Set<Lobby> getLobbyByGamemode(Gamemode gamemode);
  Set<Lobby> getAvailableLobbies();
  Set<World> getAllLobbyWorlds();
  void addLobby(Lobby lobby);
  void removeLobby(Lobby lobby);
  Optional<Lobby> getLobby(String id);
  boolean hasLobby(String id);



}

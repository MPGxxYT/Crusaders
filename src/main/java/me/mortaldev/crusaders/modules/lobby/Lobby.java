package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.match.Match;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.HashSet;

public class Lobby implements CRUD.Identifiable {

  private final String id;
  private final Gamemode gamemode;
  private final Map map;
  private final World world;
  private LobbyStatus status;
  private HashSet<Profile> profiles;
  private Match match;

  public Lobby(String id, Gamemode gamemode, Map map, World world) {
    this.id = id;
    this.gamemode = gamemode;
    this.map = map;
    this.world = world;
    this.status = LobbyStatus.LOADING;
    this.profiles = new HashSet<>();
  }

  public void join(Player player) {
    profiles.add(
        ProfileManager.getInstance()
            .getByID(player.getUniqueId().toString())
            .orElse(Profile.create(player.getUniqueId().toString())));
    Location spawn = map.getTemplate().getPoint("spawn", world).getLocation();
    player.teleport(spawn);
    world.sendMessage(TextUtil.format("&2&l" + player.getName() + "&2 has joined the lobby."));
    lobbyCheck();
  }

  public void leave(Player player) {
    profiles.removeIf(profile -> profile.getId().equals(player.getUniqueId().toString()));
    world.sendMessage(TextUtil.format("&7&l" + player.getName() + "&7 has left the lobby."));
    lobbyCheck();
  }

  private void lobbyCheck() {
    if (profiles.size() >= gamemode.getMinPlayers()) {
      startCountdown();
      return;
    }
    stopCountdown();
  }

  public void startCountdown() {}

  public void stopCountdown() {}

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

  public HashSet<Profile> getProfiles() {
    return profiles;
  }

  public void setProfiles(HashSet<Profile> profiles) {
    this.profiles = profiles;
  }

  public Match getMatch() {
    return match;
  }

  public void setMatch(Match match) {
    this.match = match;
  }

  @Override
  public String getId() {
    return id;
  }
}

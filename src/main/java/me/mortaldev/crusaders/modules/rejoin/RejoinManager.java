package me.mortaldev.crusaders.modules.rejoin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import org.bukkit.entity.Player;

/**
 * Manages player rejoin data for when players disconnect during active matches.
 * Stores their lobby and team information to allow seamless rejoining.
 */
public class RejoinManager {

  private static class Singleton {
    private static final RejoinManager INSTANCE = new RejoinManager();
  }

  public static RejoinManager getInstance() {
    return Singleton.INSTANCE;
  }

  private final ConcurrentHashMap<UUID, RejoinData> rejoinData = new ConcurrentHashMap<>();

  private RejoinManager() {
    // Private constructor for singleton
  }

  /**
   * Tracks a player's disconnect from an active match.
   *
   * @param player The player who disconnected
   * @param lobby The lobby they were in
   * @param team The team they were on (can be null)
   */
  public void trackDisconnect(Player player, Lobby lobby, CTFTeam team) {
    UUID playerId = player.getUniqueId();
    RejoinData data = new RejoinData(lobby, team);
    rejoinData.put(playerId, data);
  }

  /**
   * Checks if a player has rejoin data available.
   *
   * @param player The player to check
   * @return true if the player can rejoin a match
   */
  public boolean canRejoin(Player player) {
    UUID playerId = player.getUniqueId();
    RejoinData data = rejoinData.get(playerId);

    if (data == null) {
      return false;
    }

    // Check if lobby still exists and is active
    Lobby lobby = data.lobby;
    if (lobby == null || lobby.getMatch() == null || lobby.getMatch().isEnded()) {
      rejoinData.remove(playerId);
      return false;
    }

    return true;
  }

  /**
   * Gets the rejoin data for a player.
   *
   * @param player The player
   * @return Optional containing RejoinData if available
   */
  public Optional<RejoinData> getRejoinData(Player player) {
    if (!canRejoin(player)) {
      return Optional.empty();
    }
    return Optional.ofNullable(rejoinData.get(player.getUniqueId()));
  }

  /**
   * Clears rejoin data for a player (called after successful rejoin or when joining a new match).
   *
   * @param player The player
   */
  public void clearRejoinData(Player player) {
    rejoinData.remove(player.getUniqueId());
  }

  /**
   * Clears all rejoin data for a specific lobby (called when lobby closes).
   *
   * @param lobby The lobby
   */
  public void clearLobbyData(Lobby lobby) {
    rejoinData.entrySet().removeIf(entry -> entry.getValue().lobby.equals(lobby));
  }

  /**
   * Data class to store rejoin information.
   */
  public static class RejoinData {
    private final Lobby lobby;
    private final CTFTeam team;

    public RejoinData(Lobby lobby, CTFTeam team) {
      this.lobby = lobby;
      this.team = team;
    }

    public Lobby getLobby() {
      return lobby;
    }

    public CTFTeam getTeam() {
      return team;
    }
  }
}

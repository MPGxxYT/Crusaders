package me.mortaldev.crusaders.modules.match;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.Match;

/**
 * Thread-safe singleton manager for tracking active matches and their associated lobbies.
 *
 * <p>This manager maintains a bidirectional mapping between matches and lobbies, allowing quick
 * lookup in either direction. It uses a ConcurrentHashMap for thread-safe operations across
 * multiple event handlers and async tasks.
 *
 * <p><b>Thread Safety:</b> All operations are thread-safe and can be called from multiple threads
 * concurrently.
 */
public class MatchManager {
  private static class Singleton {
    private static final MatchManager INSTANCE = new MatchManager();
  }

  /**
   * Gets the singleton instance of MatchManager.
   *
   * @return The MatchManager instance
   */
  public static MatchManager getInstance() {
    return Singleton.INSTANCE;
  }

  private MatchManager() {}

  /** Thread-safe map of active matches to their lobbies */
  private final ConcurrentHashMap<Match<?>, Lobby> matches = new ConcurrentHashMap<>();

  /**
   * Gets the underlying map of all active matches.
   *
   * @return ConcurrentHashMap of matches to lobbies
   */
  public ConcurrentHashMap<Match<?>, Lobby> getMatches() {
    return matches;
  }

  /**
   * Registers a new match with its associated lobby.
   *
   * @param match The match to register
   * @param lobby The lobby associated with this match
   */
  public void addMatch(Match<?> match, Lobby lobby) {
    matches.put(match, lobby);
  }

  /**
   * Removes a match from tracking when it ends.
   *
   * @param match The match to remove
   */
  public void removeMatch(Match<?> match) {
    matches.remove(match);
  }

  /**
   * Finds the match associated with a given lobby.
   *
   * <p>This performs a reverse lookup (O(n) operation) by iterating through all matches. For better
   * performance with large numbers of matches, consider using {@link #getLobbyByMatch} instead if
   * you have the match reference.
   *
   * @param lobby The lobby to find the match for
   * @return The match associated with the lobby, or null if not found
   */
  public Match<?> getMatchByLobby(Lobby lobby) {
    return matches.entrySet().stream()
        .filter(entry -> entry.getValue().equals(lobby))
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(null);
  }

  /**
   * Gets the lobby associated with a given match.
   *
   * <p>This is an O(1) operation using direct map lookup.
   *
   * @param match The match to find the lobby for
   * @return The lobby associated with the match, or null if not found
   */
  public Lobby getLobbyByMatch(Match<?> match) {
    return matches.get(match);
  }
}

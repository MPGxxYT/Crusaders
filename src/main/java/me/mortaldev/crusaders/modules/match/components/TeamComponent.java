package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Generic team management component. Handles team assignment, balancing, and scoreboard formatting.
 *
 * @param <T> The team enum type (e.g., CTFTeam)
 * @param <C> The match context type
 */
public class TeamComponent<T extends Enum<T> & TeamComponent.ITeamData, C extends MatchContext>
    extends AbstractMatchComponent<C> {

  private final Class<T> teamClass;
  private final int maxPlayersPerTeam;
  private final Map<UUID, T> playerTeams = new ConcurrentHashMap<>();
  private final Map<T, Set<UUID>> teamCache = new ConcurrentHashMap<>();

  public TeamComponent(Class<T> teamClass, int maxPlayersPerTeam) {
    this.teamClass = teamClass;
    this.maxPlayersPerTeam = maxPlayersPerTeam;
  }

  @Override
  public String getComponentId() {
    return "team";
  }

  @Override
  public void initialize(C context) {
    // Initialize team cache
    for (T team : teamClass.getEnumConstants()) {
      teamCache.put(team, ConcurrentHashMap.newKeySet());
    }
  }

  @Override
  public void start(C context) {
    sortTeams(context.getLobby());
    setupTeamNamesAndTab(context.getLobby());
  }

  @Override
  public void end(C context) {
    clearTeamNamesAndTab(context.getLobby());
  }

  @Override
  public void cleanup(C context) {
    playerTeams.clear();
    teamCache.clear();
  }

  /**
   * Sorts players into teams based on preferences and balancing rules.
   *
   * <p>Algorithm:
   *
   * <ol>
   *   <li>Respect player team preferences (first-come-first-served)
   *   <li>Enforce max team size
   *   <li>Randomly assign players without preferences
   *   <li>Balance teams if uneven player count
   * </ol>
   *
   * @param lobby The lobby to sort teams for
   */
  public void sortTeams(Lobby lobby) {
    Map<Player, T> preferredTeams = getPreferredTeams(lobby);
    Set<Player> allPlayers = lobby.getPlayers();
    int totalPlayers = allPlayers.size();

    // Calculate max team size: hard cap or balanced split for uneven numbers
    int balancedMax = (totalPlayers + 1) / 2;
    int maxTeamSize = Math.min(maxPlayersPerTeam, balancedMax);

    // Separate players by preference
    Map<T, List<Player>> preferencesByTeam = new HashMap<>();
    List<Player> noPrefs = new ArrayList<>();

    T[] teams = teamClass.getEnumConstants();
    for (T team : teams) {
      preferencesByTeam.put(team, new ArrayList<>());
    }

    for (Player player : allPlayers) {
      T preference = preferredTeams.get(player);
      if (preference != null) {
        preferencesByTeam.get(preference).add(player);
      } else {
        noPrefs.add(player);
      }
    }

    // Sort preference lists by original order (first-come-first-served)
    List<Player> orderedPrefs = new ArrayList<>(preferredTeams.keySet());
    for (List<Player> prefs : preferencesByTeam.values()) {
      prefs.sort(Comparator.comparingInt(orderedPrefs::indexOf));
    }

    // Assign players with preferences, respecting team size limits
    Map<T, List<Player>> assignedTeams = new HashMap<>();
    for (T team : teams) {
      assignedTeams.put(team, new ArrayList<>());
    }

    List<Player> unassigned = new ArrayList<>(noPrefs);

    for (T team : teams) {
      List<Player> prefs = preferencesByTeam.get(team);
      List<Player> assigned = assignedTeams.get(team);

      for (Player p : prefs) {
        if (assigned.size() < maxTeamSize) {
          assigned.add(p);
        } else {
          unassigned.add(p);
        }
      }
    }

    // Assign unassigned players to balance teams
    Collections.shuffle(unassigned);
    for (Player p : unassigned) {
      // Find team with fewest players
      T smallestTeam =
          Arrays.stream(teams)
              .min(Comparator.comparingInt(team -> assignedTeams.get(team).size()))
              .orElse(teams[0]);
      assignedTeams.get(smallestTeam).add(p);
    }

    // Finalize team assignments and build cache
    for (T team : teams) {
      Set<UUID> teamUUIDs = teamCache.get(team);
      teamUUIDs.clear();

      for (Player player : assignedTeams.get(team)) {
        UUID uuid = player.getUniqueId();
        playerTeams.put(uuid, team);
        teamUUIDs.add(uuid);
      }
    }

    Main.log(
        "Teams sorted for lobby "
            + lobby.getId()
            + ": "
            + Arrays.stream(teams)
                .map(team -> team.name() + "=" + assignedTeams.get(team).size())
                .collect(Collectors.joining(", ")));
  }

  /**
   * Sets up team-colored names in tab, overhead, and chat.
   *
   * @param lobby The lobby to setup teams for
   */
  private void setupTeamNamesAndTab(Lobby lobby) {
    for (Player player : lobby.getPlayers()) {
      setupPlayerTeamFormatting(player, lobby);
    }
    updateAllHealthDisplays(lobby);
    Main.log("Team names and tab list configured for lobby: " + lobby.getId());
  }

  /**
   * Sets up team formatting for a single player on their current scoreboard.
   * Creates individual teams for each player to support per-player health display.
   *
   * @param player The player to setup formatting for
   * @param lobby The lobby the player is in
   */
  public void setupPlayerTeamFormatting(Player player, Lobby lobby) {
    T playerTeam = getPlayerTeam(player);
    if (playerTeam == null) {
      return;
    }

    Scoreboard scoreboard = player.getScoreboard();

    // Create individual scoreboard teams for each player in the lobby
    for (Player p : lobby.getPlayers()) {
      T team = getPlayerTeam(p);
      if (team == null) {
        continue;
      }

      // Create a unique team ID for this specific player
      String playerTeamId = getPlayerScoreboardTeamId(p, team);

      // Remove from any existing team first
      org.bukkit.scoreboard.Team currentTeam = scoreboard.getPlayerTeam(p);
      if (currentTeam != null) {
        currentTeam.removeEntry(p.getName());
      }

      // Create or get the player's individual team
      Team scoreboardTeam = scoreboard.getTeam(playerTeamId);
      if (scoreboardTeam == null) {
        scoreboardTeam = scoreboard.registerNewTeam(playerTeamId);
        scoreboardTeam.prefix(team.getPrefix());
        scoreboardTeam.color(team.getNamedTextColor());
        scoreboardTeam.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.FOR_OWN_TEAM);
      }

      // Add this player to their individual team
      scoreboardTeam.addEntry(p.getName());

      // Set initial health display
      double health = p.getHealth() / 2;
      String healthDisplay = String.format(" &c❤ %.1f", health);
      scoreboardTeam.suffix(TextUtil.format(healthDisplay));
    }
  }

  /**
   * Generates a unique scoreboard team ID for a specific player.
   *
   * @param player The player
   * @param team The player's game team
   * @return Unique scoreboard team ID for this player
   */
  private String getPlayerScoreboardTeamId(Player player, T team) {
    // Use team ordinal prefix for tab list ordering, then player UUID for uniqueness
    char prefix = (char) ('a' + team.ordinal());
    return prefix + "_" + player.getUniqueId().toString().substring(0, 8);
  }

  /**
   * Updates the health display for a player on all relevant scoreboards.
   *
   * @param player The player whose health display should be updated
   * @param lobby The lobby the player is in
   */
  public void updatePlayerHealthDisplay(Player player, Lobby lobby) {
    T playerTeam = getPlayerTeam(player);
    if (playerTeam == null) {
      return;
    }

    double health = player.getHealth() / 2;
    String healthDisplay = String.format(" &c❤ %.1f", health);
    String playerTeamId = getPlayerScoreboardTeamId(player, playerTeam);

    // Update the health suffix on all players' scoreboards
    for (Player viewer : lobby.getPlayers()) {
      Scoreboard scoreboard = viewer.getScoreboard();
      Team scoreboardTeam = scoreboard.getTeam(playerTeamId);

      if (scoreboardTeam != null) {
        scoreboardTeam.suffix(TextUtil.format(healthDisplay));
      }
    }
  }

  /**
   * Updates the health display for all players in a lobby.
   *
   * @param lobby The lobby to update health displays for
   */
  public void updateAllHealthDisplays(Lobby lobby) {
    for (Player player : lobby.getPlayers()) {
      updatePlayerHealthDisplay(player, lobby);
    }
  }

  /**
   * Generates a scoreboard team ID that ensures proper tab list ordering.
   *
   * @param index The team index
   * @param team The team
   * @return Scoreboard team ID (e.g., "a_blue", "b_red")
   */
  private String getScoreboardTeamId(int index, T team) {
    // Use letter prefix to control tab list order: a_blue, b_red, etc.
    char prefix = (char) ('a' + index);
    return prefix + "_" + team.name().toLowerCase();
  }

  /** Removes team formatting from all players. */
  private void clearTeamNamesAndTab(Lobby lobby) {
    Scoreboard scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();

    for (Player player : lobby.getPlayers()) {
      org.bukkit.scoreboard.Team currentTeam = scoreboard.getPlayerTeam(player);
      if (currentTeam != null) {
        currentTeam.removeEntry(player.getName());
      }
      player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
    }
  }

  // ========== Public API ==========

  /**
   * Gets the team a player is assigned to.
   *
   * @param player The player to check
   * @return The player's team, or null if not assigned
   */
  public T getPlayerTeam(Player player) {
    if (player == null) {
      return null;
    }
    return playerTeams.get(player.getUniqueId());
  }

  /**
   * Gets all players on a specific team.
   *
   * @param team The team to get players for
   * @return Set of online players on the team
   */
  public Set<Player> getTeamPlayers(T team) {
    Set<UUID> teamUUIDs = teamCache.get(team);
    if (teamUUIDs == null) {
      return Collections.emptySet();
    }
    return teamUUIDs.stream()
        .map(Bukkit::getPlayer)
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  public Set<Player> getTeamPlayers(Player player) {
    T playerTeam = getPlayerTeam(player);
    if (playerTeam == null) {
      Main.warn("Error trying to get team of player: " + player.getName());
      return new HashSet<>();
    }
    Set<UUID> teamUUIDs = teamCache.get(playerTeam);
    if (teamUUIDs == null) {
      return Collections.emptySet();
    }
    return teamUUIDs.stream()
        .map(Bukkit::getPlayer)
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());
  }

  /**
   * Gets the opposing team(s) for a given team.
   *
   * @param team The team to get opponents for
   * @return Set of opposing teams
   */
  public Set<T> getOpposingTeams(T team) {
    return Arrays.stream(teamClass.getEnumConstants())
        .filter(t -> t != team)
        .collect(Collectors.toSet());
  }

  /**
   * Gets all players on opposing teams.
   *
   * @param team The team to get enemies for
   * @return Set of online players on opposing teams
   */
  public Set<Player> getEnemyPlayers(T team) {
    return getOpposingTeams(team).stream()
        .flatMap(t -> getTeamPlayers(t).stream())
        .collect(Collectors.toSet());
  }

  /**
   * Gets all players on opposing teams.
   *
   * @param player the player who's opposing team we want
   * @return Set of online players on opposing teams
   */
  public Set<Player> getEnemyPlayers(Player player) {
    T team = getPlayerTeam(player);
    if (team == null) {
      Main.warn("Error getting team of player: " + player.getName());
      return new HashSet<>();
    }
    return getOpposingTeams(team).stream()
        .flatMap(t -> getTeamPlayers(t).stream())
        .collect(Collectors.toSet());
  }

  /**
   * Override this to provide team preferences from the lobby. Default: no preferences.
   *
   * @param lobby The lobby
   * @return Map of player preferences
   */
  protected Map<Player, T> getPreferredTeams(Lobby lobby) {
    // Override in subclasses or use lobby data
    return Collections.emptyMap();
  }

  public Set<T> getTeams() {
    return teamCache.keySet();
  }

  // ========== Team Data Interface ==========

  /**
   * Interface that team enums must implement to provide team-specific data for scoreboard
   * formatting.
   */
  public interface ITeamData {

    /**
     * Gets the unique identifier for this team.
     *
     * @return Team ID (e.g., "red", "blue")
     */
    String getId();

    Material getBlockMaterial();

    /**
     * Gets the prefix shown before player names.
     *
     * @return Formatted prefix component
     */
    Component getPrefix();

    /**
     * Gets the color for this team in the scoreboard.
     *
     * @return Named text color
     */
    NamedTextColor getNamedTextColor();

    /**
     *
     * Gets the color code for this team.
     * @return String color code
     */
    String getColorCode();

    String getDisplayName();
  }
}

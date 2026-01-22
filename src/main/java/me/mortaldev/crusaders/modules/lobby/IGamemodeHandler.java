package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Interface for gamemode-specific lobby behavior.
 * Handles team selection, button registration, and player join/leave logic.
 *
 * <p>Each gamemode (CTF, KOTH, TDM) implements this interface to provide custom:
 * <ul>
 *   <li>Team selection UI (buttons for RED/BLUE/etc.)
 *   <li>Lobby items (ultimate, class, team buttons)
 *   <li>Player join/leave handling
 *   <li>Team preference tracking
 *   <li>Match start conditions
 * </ul>
 *
 * <p><b>Example implementations:</b>
 * <ul>
 *   <li>{@code CTFGamemodeHandler} - 2-team selection (RED vs BLUE)
 *   <li>{@code KOTHGamemodeHandler} - 2-team selection (RED vs BLUE)
 *   <li>{@code TDMGamemodeHandler} - 2-team selection (RED vs BLUE)
 * </ul>
 */
public interface IGamemodeHandler {

  /**
   * Registers lobby buttons for this gamemode.
   * Called once during lobby initialization.
   *
   * <p>Example: CTF registers Red Team, Blue Team, Ultimate, Class, Leave buttons.
   * Example: KOTH registers Ultimate, Class, Leave buttons only (no team selection).
   *
   * @param buttonManager The button manager to register buttons with
   * @param lobby The lobby instance
   */
  void registerButtons(ButtonManager buttonManager, Lobby lobby);

  /**
   * Gives lobby items to a player when they join.
   *
   * <p>Example: CTF gives team selector, ultimate, class, leave items.
   * Example: KOTH gives ultimate, class, leave items (no team selector).
   *
   * @param player The player to give items to
   * @param buttonManager The button manager containing registered buttons
   */
  void giveLobbyItems(Player player, ButtonManager buttonManager);

  /**
   * Handles a player joining the lobby.
   * Called after the player is added to the lobby's player set.
   *
   * <p>Example: Set default team preference, send welcome message, etc.
   *
   * @param player The player who joined
   */
  void handlePlayerJoin(Player player);

  /**
   * Handles a player leaving the lobby.
   * Called before the player is removed from the lobby's player set.
   *
   * <p>Example: Clear team preference, remove from tracking maps, etc.
   *
   * @param player The player who left
   */
  void handlePlayerLeave(Player player);

  /**
   * Gets the team assigned to a player.
   *
   * @param player The player to check
   * @return The player's team, or null if not assigned
   */
  TeamComponent.ITeamData getTeamForPlayer(Player player);

  /**
   * Sets a player's team preference.
   * The preference will be respected during team sorting if possible.
   *
   * @param player The player
   * @param team The preferred team
   */
  void setTeamPreference(Player player, TeamComponent.ITeamData team);

  /**
   * Gets all teams available in this gamemode.
   *
   * @return List of teams
   */
  List<? extends TeamComponent.ITeamData> getTeams();

  /**
   * Checks if the match can start with the current player count.
   *
   * @param playerCount The number of players in the lobby
   * @return true if match can start, false otherwise
   */
  boolean canStartMatch(int playerCount);

  /**
   * Gets team preferences for all players in the lobby.
   * Used by TeamComponent during team sorting.
   *
   * @return Map of player to preferred team
   */
  java.util.Map<Player, TeamComponent.ITeamData> getTeamPreferences();


  /**
   * Handles team selection logic when a player clicks a team button.
   *
   * @param player The player selecting the team
   * @param team The team being selected
   * @param lobby The lobby instance
   */
  void handleTeamSelection(Player player, BaseTeams team, Lobby lobby);

  /**
   * Cleans up any resources held by this handler.
   * Called when the lobby is closing.
   */
  void cleanup();
}
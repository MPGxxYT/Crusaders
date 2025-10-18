package me.mortaldev.crusaders.modules.sidebar;

import java.util.List;
import org.bukkit.entity.Player;

/**
 * Represents a context (like a Lobby, Match, or Hub) that can provide sidebars to players. Any
 * class that manages a group of players and wants to display a sidebar should implement this
 * interface.
 */
public interface ISidebarContext {

  /**
   * @return A unique identifier for this context (e.g., "lobby-1", "match-ctf-arena").
   */
  String getContextId();

  /**
   * @return The list of un-parsed lines for the sidebar template.
   */
  List<String> getSidebarLines();

  /**
   * @return The list of un-parsed lines for the sidebar template.
   */
  String getSidebarTitle();

  /**
   * Provides the initial set of placeholder data for a player entering this context.
   *
   * @param player The player for whom the data is being generated. Can be null if no
   *     player-specific data is needed initially.
   * @return A {@link PlaceholderData} object with initial values.
   */
  PlaceholderData getInitialPlaceholderData(Player player);
}

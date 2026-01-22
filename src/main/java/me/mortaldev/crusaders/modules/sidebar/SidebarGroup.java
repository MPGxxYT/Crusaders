package me.mortaldev.crusaders.modules.sidebar;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import me.mortaldev.crusaders.Main;
import org.bukkit.entity.Player;

/**
 * Manages a group of sidebars for a specific {@link ISidebarContext}. This class is responsible for
 * creating, removing, and updating all sidebars within its group.
 */
public class SidebarGroup {

  private final ISidebarContext context;
  private final SidebarManager sidebarManager;
  private final Map<Player, Sidebar> playerSidebars = new ConcurrentHashMap<>();

  public SidebarGroup(ISidebarContext context) {
    this.context = context;
    this.sidebarManager = Main.getInstance().getServices().require(SidebarManager.class);
  }

  public void clear() {
    playerSidebars.forEach(
        (player, sidebar) -> {
          // Only clear the player's scoreboard if they're still in THIS SidebarGroup
          // This prevents clearing scoreboards for players who have moved to other lobbies/matches
          sidebarManager
              .getSidebarGroup(player)
              .ifPresent(
                  currentGroup -> {
                    if (currentGroup == this) {
                      sidebarManager.removePlayer(player);
                    }
                  });
        });
    playerSidebars.clear();
  }

  /**
   * Creates and assigns a new sidebar for a player entering the context.
   *
   * @param player The player to create the sidebar for.
   */
  public void addPlayer(Player player) {
    // Remove existing sidebar if player already has one
    if (playerSidebars.containsKey(player)) {
      removePlayer(player);
    }

    PlaceholderData placeholderData = context.getInitialPlaceholderData(player);

    // Objective names must be 16 chars or less
    String objectiveId = String.valueOf(player.getUniqueId().hashCode()).replace("-", "");
    if (objectiveId.length() > 16) {
      objectiveId = objectiveId.substring(0, 16);
    }

    Sidebar sidebar =
        new Sidebar(
            objectiveId,
            context.getSidebarTitle(),
            context.getSidebarLines(),
            new PlaceholderData().copy(placeholderData));

    playerSidebars.put(player, sidebar);
    sidebarManager.addPlayer(player, this);
    player.setScoreboard(sidebar.getBoard());
  }

  /**
   * Removes a player's sidebar when they leave the context.
   *
   * @param player The player to remove.
   */
  public void removePlayer(Player player) {
    playerSidebars.remove(player);
    sidebarManager.removePlayer(player);
  }

  /**
   * Updates a placeholder with a new value for all players in this group.
   *
   * @param placeholder The placeholder to update.
   * @param value The new value.
   */
  public void updateAll(Placeholder placeholder, String value) {
    for (Sidebar sidebar : playerSidebars.values()) {
      sidebar.update(placeholder, value);
    }
  }

  public void updatePlayer(Player player, Placeholder placeholder, String value) {
    playerSidebars.get(player).update(placeholder, value);
  }

  public Map<Player, Sidebar> getPlayerSidebars() {
    return playerSidebars;
  }

  /**
   * Retrieves the specific sidebar instance for a given player in this group.
   *
   * @param player The player whose sidebar is requested.
   * @return An Optional containing the player's {@link Sidebar}, or empty if not found.
   */
  public Optional<Sidebar> getPlayerSidebar(Player player) {
    return Optional.ofNullable(playerSidebars.get(player));
  }
}

package me.mortaldev.crusaders.modules.sidebar;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Optional;

public class SidebarManager {
  private static class Singleton {
    private static final SidebarManager INSTANCE = new SidebarManager();
  }

  public static SidebarManager getInstance() {
    return Singleton.INSTANCE;
  }

  private SidebarManager() {}

  private final HashMap<Player, SidebarGroup> playerSidebarGroups = new HashMap<>();

  public Optional<SidebarGroup> getSidebarGroup(Player player) {
    return Optional.ofNullable(playerSidebarGroups.get(player));
  }

  public void addPlayer(Player player, SidebarGroup sidebarGroup) {
    playerSidebarGroups.put(player, sidebarGroup);
  }

  public void removePlayer(Player player) {
    playerSidebarGroups.remove(player);
    clearPlayerSidebar(player);
  }

  public void clearPlayerSidebar(Player player) {
    player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
  }
}

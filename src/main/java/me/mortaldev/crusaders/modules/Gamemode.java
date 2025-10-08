package me.mortaldev.crusaders.modules;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;

public enum Gamemode implements MenuData.IDisplayName {
  CTF("Capture the Flag", 12, 4),
  KOTH("King of the Hill", 12, 4),
  TEAM_DEATHMATCH("Team Deathmatch", 24, 10);

  private final String displayName;
  private final int maxPlayers;
  private final int minPlayers;

  Gamemode(String displayName, int maxPlayers, int minPlayers) {
    this.displayName = displayName;
    this.maxPlayers = maxPlayers;
    this.minPlayers = minPlayers;
  }

  public String getDisplayName() {
    return displayName;
  }

  public int getMaxPlayers() {
    return maxPlayers;
  }

  public int getMinPlayers() {
    return minPlayers;
  }
}

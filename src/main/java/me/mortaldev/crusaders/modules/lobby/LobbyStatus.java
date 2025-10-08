package me.mortaldev.crusaders.modules.lobby;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;

public enum LobbyStatus implements MenuData.IDisplayName {
  LOADING("LOADING", "&7"),
  OPEN("OPEN", "&a"),
  STARTING("STARTING", "&2"),
  ACTIVE("ACTIVE", "&6"),
  CLOSED("CLOSED", "&c");

  private final String displayName;
  private final String color;

  LobbyStatus(String displayName, String color) {
    this.displayName = displayName;
    this.color = color;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  public String getColor() {
    return color;
  }

}
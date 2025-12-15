package me.mortaldev.crusaders.modules.skins;

import me.mortaldev.crusaders.menus.basicmenu.MenuData;

import java.awt.*;

public enum Rarity implements MenuData.IDisplayName {
  COMMON("Common"),
  RARE("Rare"),
  EPIC("Epic"),
  LEGENDARY("Legendary");

  private final String displayName;

  Rarity(String displayName) {
    this.displayName = displayName;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }
}

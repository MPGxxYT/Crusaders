package me.mortaldev.crusaders.modules.profile.stats;

public enum Category {
  COMBAT("Combat"),
  OBJECTIVE("Objective"),
  GENERAL("General"),
  BUILDING("Building");

  private final String displayName;

  Category(String displayName) {
    this.displayName = displayName;
  }

  public String getDisplayName() {
    return displayName;
  }
}

package me.mortaldev.crusaders.modules.match.ctf;

public enum FlagStatus {
  SAFE("Safe", "&2"),
  TAKEN("Taken", "&c"),
  DROPPED("Dropped", "&e");

  private final String name;
  private final String colorCode;

  public String getName() {
    return name;
  }

  public String getColorCode() {
    return colorCode;
  }

  FlagStatus(String name, String colorCode) {
    this.name = name;
    this.colorCode = colorCode;
  }
}

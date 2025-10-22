package me.mortaldev.crusaders.modules.match.ctf;

public enum CapturePointStatus {
  UNCAPPED("&fUncapped"),
  RED_TEAM(CTFTeam.RED.getColorCode() + "&l" + CTFTeam.RED.getName() + " Team"),
  BLUE_TEAM(CTFTeam.BLUE.getColorCode() + "&l" + CTFTeam.BLUE.getName() + " Team");

  private final String name;

  CapturePointStatus(String name) {
    this.name = name;
  }

  public String getName() {
    return name;
  }
}

package me.mortaldev.crusaders.modules.match;

import me.mortaldev.crudapi.CRUD;

public class MatchProfile implements CRUD.Identifiable {
  private String uuid;
  private int deaths;
  private int kills;
  private String lastLobbyID;

  @Override
  public String getId() {
    return uuid;
  }
}

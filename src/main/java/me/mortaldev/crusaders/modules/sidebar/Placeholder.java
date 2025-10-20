package me.mortaldev.crusaders.modules.sidebar;

public enum Placeholder {
  GAMEMODE("gamemode"),
  MAP_NAME("map_name"),
  PLAYER_COUNT("player_count"),
  MAX_PLAYERS("max_players"),
  UPDATING_MESSAGE("updating_message"),
  RED_SCORE("red_score"),
  BLUE_SCORE("blue_score"),
  RED_FLAG_STATUS("red_flag_status"),
  BLUE_FLAG_STATUS("blue_flag_status"),
  PLAYER_TEAM("player_team"),
  PLAYER_LEVEL("player_level"),
  PLAYER_COINS("player_coins"),
  PLAYER_CREDITS("player_credits"),
  CAPTURE_POINT_TYPE_1("capture_point_type_1"),
  CAPTURE_POINT_TYPE_2("capture_point_type_2"),
  CAPTURE_POINT_STATUS_1("capture_point_status_1"),
  CAPTURE_POINT_STATUS_2("capture_point_status_2");
  private final String variableName;

  Placeholder(String variableName) {
    this.variableName = variableName;
  }

  public String getVariableName() {
    return variableName;
  }
}

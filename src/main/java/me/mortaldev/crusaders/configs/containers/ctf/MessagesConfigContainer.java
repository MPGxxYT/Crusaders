package me.mortaldev.crusaders.configs.containers.ctf;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

/**
 * Container for message-related configuration values.
 */
public class MessagesConfigContainer extends ConfigValueContainer {
  private ConfigValue<String> flagTaken;
  private ConfigValue<String> flagReturned;
  private ConfigValue<String> flagCaptured;
  private ConfigValue<String> teamWin;
  private ConfigValue<String> gameDraw;
  private ConfigValue<String> timeWarning;

  public MessagesConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Game Messages (Placeholders: {team_color}, {player_name}, {team}, {opposing_team_color}, {opposing_team}, {time})");
    flagTaken = loadValue(
        "flag-taken",
        String.class,
        "{team_color}&l{player_name} &fhas taken the {opposing_team_color}&l{opposing_team} Flag",
        "Message when a player takes a flag"
    );
    flagReturned = loadValue(
        "flag-returned",
        String.class,
        "{team_color}&l{team} Flag&f has been &2&lRETURNED&f.",
        "Message when a flag is returned"
    );
    flagCaptured = loadValue(
        "flag-captured",
        String.class,
        "{team_color}&l{player_name} &fhas captured the {opposing_team_color}&l{opposing_team} Flag",
        "Message when a player captures a flag"
    );
    teamWin = loadValue(
        "team-win",
        String.class,
        "&f&lGame Over! {team_color}{team} Team has won!",
        "Message when a team wins"
    );
    gameDraw = loadValue(
        "game-draw",
        String.class,
        "&f&lGame Over! &3It's a draw!",
        "Message when the game ends in a draw"
    );
    timeWarning = loadValue(
        "time-warning",
        String.class,
        "&e{time} remaining!",
        "Time warning message"
    );
  }

  public String getFlagTaken() {
    return flagTaken.getValue();
  }

  public String getFlagReturned() {
    return flagReturned.getValue();
  }

  public String getFlagCaptured() {
    return flagCaptured.getValue();
  }

  public String getTeamWin() {
    return teamWin.getValue();
  }

  public String getGameDraw() {
    return gameDraw.getValue();
  }

  public String getTimeWarning() {
    return timeWarning.getValue();
  }
}

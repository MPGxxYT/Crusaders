package me.mortaldev.crusaders.configs.containers.ctf;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

/**
 * Container for general game settings.
 */
public class GameConfigContainer extends ConfigValueContainer {
  private ConfigValue<Integer> length;
  private ConfigValue<Integer> minPlayers;
  private ConfigValue<Integer> maxPlayers;
  private ConfigValue<Integer> maxPlayersPerTeam;
  private ConfigValue<Boolean> enableFriendlyFire;

  public GameConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("General Game Settings");
    length = loadValue("length", Integer.class, 900, ConfigValidator.min(1), "Total game time in SECONDS (15 minutes)");
    minPlayers = loadValue("min-players", Integer.class, 2, ConfigValidator.min(1), "Minimum players to start");
    maxPlayers = loadValue("max-players", Integer.class, 12, ConfigValidator.min(1), "Maximum players allowed");
    maxPlayersPerTeam = loadValue("max-players-per-team", Integer.class, 6, ConfigValidator.min(1), "Maximum players per team");
    enableFriendlyFire = loadValue("enable-friendly-fire", Boolean.class, false, "Can teammates damage each other?");
  }

  public int getLength() {
    return length.getValue();
  }

  public int getMinPlayers() {
    return minPlayers.getValue();
  }

  public int getMaxPlayers() {
    return maxPlayers.getValue();
  }

  public int getMaxPlayersPerTeam() {
    return maxPlayersPerTeam.getValue();
  }

  public boolean isEnableFriendlyFire() {
    return enableFriendlyFire.getValue();
  }
}

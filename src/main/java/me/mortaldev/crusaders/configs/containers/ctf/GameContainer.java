package me.mortaldev.crusaders.configs.containers.ctf;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ValueContainer;

/**
 * Container for general game settings.
 */
public class GameContainer extends ValueContainer {
  private ConfigValue<Integer> length;
  private ConfigValue<Integer> minPlayers;
  private ConfigValue<Integer> maxPlayers;
  private ConfigValue<Integer> maxPlayersPerTeam;
  private ConfigValue<Boolean> enableFriendlyFire;

  public GameContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    length = loadValue("length", Integer.class, 900, ConfigValidator.min(1));
    minPlayers = loadValue("min-players", Integer.class, 2, ConfigValidator.min(1));
    maxPlayers = loadValue("max-players", Integer.class, 12, ConfigValidator.min(1));
    maxPlayersPerTeam = loadValue("max-players-per-team", Integer.class, 6, ConfigValidator.min(1));
    enableFriendlyFire = loadValue("enable-friendly-fire", Boolean.class, false);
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

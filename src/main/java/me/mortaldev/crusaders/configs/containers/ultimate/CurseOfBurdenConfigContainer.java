package me.mortaldev.crusaders.configs.containers.ultimate;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

public class CurseOfBurdenConfigContainer extends ConfigValueContainer {

  private ConfigValue<Integer> duration;
  private ConfigValue<Integer> amplifier;
  /**
   * Creates a new ValueContainer.
   *
   * @param config     the parent configuration
   * @param pathPrefix the path prefix for all values in this container (e.g., "debug", "messages")
   */
  public CurseOfBurdenConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Curse of Burden Ultimate Settings");
    duration = loadValue("duration", Integer.class, 5, ConfigValidator.min(0), "Duration in seconds");
    amplifier = loadValue("amplifier", Integer.class, 3, ConfigValidator.min(1), "Slowness effect amplifier (1 = Slowness I, 2 = Slowness II, etc.)");
  }

  public int getDuration() {
    return duration.getValue();
  }

  public int getAmplifier() {
    return amplifier.getValue();
  }
}

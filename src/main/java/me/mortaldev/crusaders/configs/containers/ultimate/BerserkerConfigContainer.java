package me.mortaldev.crusaders.configs.containers.ultimate;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

public class BerserkerConfigContainer extends ConfigValueContainer {

  private ConfigValue<Integer> amplifier;
  private ConfigValue<Integer> duration;

  /**
   * Creates a new ValueContainer.
   *
   * @param config the parent configuration
   * @param pathPrefix the path prefix for all values in this container (e.g., "debug", "messages")
   */
  public BerserkerConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Berserker Ultimate Settings");
    amplifier = loadValue("amplifier", Integer.class, 1, ConfigValidator.min(1), "Strength effect amplifier (1 = Strength I, 2 = Strength II, etc.)");
    duration = loadValue("duration", Integer.class, 3, ConfigValidator.min(0), "Duration in seconds");
  }

  public int getAmplifier() {
    return amplifier.getValue();
  }

  public int getDuration() {
    return duration.getValue();
  }
}

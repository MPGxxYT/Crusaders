package me.mortaldev.crusaders.configs.containers.ultimate;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

public class TailwindConfigContainer extends ConfigValueContainer {

  private ConfigValue<Integer> amplifier;
  private ConfigValue<Integer> duration;

  /**
   * Creates a new ValueContainer.
   *
   * @param config     the parent configuration
   * @param pathPrefix the path prefix for all values in this container (e.g., "debug", "messages")
   */
  public TailwindConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Tailwind Ultimate Settings");
    amplifier = loadValue("amplifier", Integer.class, 5, ConfigValidator.min(1), "Speed effect amplifier (1 = Speed I, 2 = Speed II, etc.)");
    duration = loadValue("duration", Integer.class, 2, ConfigValidator.min(0), "Duration in seconds");
  }

  public int getAmplifier() {
    return amplifier.getValue();
  }

  public int getDuration() {
    return duration.getValue();
  }
}
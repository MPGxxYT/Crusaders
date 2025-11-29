package me.mortaldev.crusaders.configs.containers.abilities;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ValueContainer;

/**
 * Container for Wraith Water ability configuration values.
 */
public class WraithWaterContainer extends ValueContainer {
  private ConfigValue<Integer> duration;

  public WraithWaterContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    duration = loadValue("duration", Integer.class, 7, ConfigValidator.min(0));
  }

  public int getDuration() {
    return duration.getValue();
  }
}

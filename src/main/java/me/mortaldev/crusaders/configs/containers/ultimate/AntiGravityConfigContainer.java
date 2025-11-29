package me.mortaldev.crusaders.configs.containers.ultimate;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

public class AntiGravityConfigContainer extends ConfigValueContainer {

  private ConfigValue<Integer> duration;

  /**
   * Creates a new ValueContainer.
   *
   * @param config the parent configuration
   * @param pathPrefix the path prefix for all values in this container (e.g., "debug", "messages")
   */
  public AntiGravityConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Anti-Gravity Ultimate Settings");
    duration = loadValue("duration", Integer.class, 3, ConfigValidator.min(0), "Duration in seconds");
  }

  public Integer getDuration() {
    return duration.getValue();
  }
}

package me.mortaldev.crusaders.configs.containers.abilities;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

/**
 * Container for Keraunos ability configuration values.
 */
public class KeraunosConfigContainer extends ConfigValueContainer {
  private ConfigValue<Integer> cooldown;
  private ConfigValue<Double> radius;
  private ConfigValue<Double> horizontalStrength;
  private ConfigValue<Double> verticalStrength;

  public KeraunosConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    cooldown = loadValue("cooldown", Integer.class, 10, ConfigValidator.min(0));
    radius = loadValue("radius", Double.class, 3.0, ConfigValidator.min(0.0));
    horizontalStrength = loadValue("horizontal-strength", Double.class, 0.8, ConfigValidator.min(0.0));
    verticalStrength = loadValue("vertical-strength", Double.class, 1.0, ConfigValidator.min(0.0));
  }

  public int getCooldown() {
    return cooldown.getValue();
  }

  public double getRadius() {
    return radius.getValue();
  }

  public double getHorizontalStrength() {
    return horizontalStrength.getValue();
  }

  public double getVerticalStrength() {
    return verticalStrength.getValue();
  }
}

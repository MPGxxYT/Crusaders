package me.mortaldev.crusaders.configs.containers.abilities;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

/**
 * Container for Medkit ability configuration values.
 */
public class MedkitConfigContainer extends ConfigValueContainer {
  private ConfigValue<Integer> targetRange;
  private ConfigValue<Integer> cooldown;
  private ConfigValue<Integer> totalCharges;

  public MedkitConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    targetRange = loadValue("target-range", Integer.class, 10, ConfigValidator.min(0));
    cooldown = loadValue("cooldown", Integer.class, 20, ConfigValidator.min(0));
    totalCharges = loadValue("total-charges", Integer.class, 3, ConfigValidator.min(0));
  }

  public int getTargetRange() {
    return targetRange.getValue();
  }

  public int getCooldown() {
    return cooldown.getValue();
  }

  public int getTotalCharges() {
    return totalCharges.getValue();
  }
}

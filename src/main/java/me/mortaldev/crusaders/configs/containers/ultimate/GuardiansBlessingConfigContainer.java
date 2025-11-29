package me.mortaldev.crusaders.configs.containers.ultimate;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

public class GuardiansBlessingConfigContainer extends ConfigValueContainer {

  private ConfigValue<Integer> absorptionHearts;

  /**
   * Creates a new ValueContainer.
   *
   * @param config     the parent configuration
   * @param pathPrefix the path prefix for all values in this container (e.g., "debug", "messages")
   */
  public GuardiansBlessingConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Guardian's Blessing Ultimate Settings");
    absorptionHearts = loadValue("absorption-hearts", Integer.class, 2, ConfigValidator.min(1), "Number of absorption hearts granted to each teammate");
  }

  public int getAbsorptionHearts() {
    return absorptionHearts.getValue();
  }
}

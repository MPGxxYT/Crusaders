package me.mortaldev.crusaders.configs.containers.ultimate;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ValueContainer;

public class ZeusWrathContainer extends ValueContainer {

  private ConfigValue<Double> damage;

  /**
   * Creates a new ValueContainer.
   *
   * @param config     the parent configuration
   * @param pathPrefix the path prefix for all values in this container (e.g., "debug", "messages")
   */
  public ZeusWrathContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Zeus' Wrath Ultimate Settings");
    damage = loadValue("damage", Double.class, 2.5, ConfigValidator.min(0.0), "Damage dealt to each enemy (in hearts)");
  }

  public double getDamage() {
    return damage.getValue();
  }
}
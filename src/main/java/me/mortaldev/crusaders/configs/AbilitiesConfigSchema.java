package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig(path = "configs/abilities.yml")
@GenerateWrapper
public class AbilitiesConfigSchema extends ConfigSchema {
  public AbilitiesConfigSchema() {
    super("abilities");

    header(
        """
            ====================================================================
                                 Abilities Configuration
            ====================================================================
            """);

    section("keraunos")
        .intValue("cooldown", 10, Validator.range(0, 300), "Cooldown in seconds")
        .doubleValue("radius", 3.0, Validator.min(0.0), "Effect radius in blocks")
        .doubleValue(
            "horizontal-strength", 0.8, Validator.min(0.0), "Knockback horizontal strength")
        .doubleValue("vertical-strength", 1.0, Validator.min(0.0), "Knockback vertical strength");

    section("medkit")
        .intValue("target-range", 5, Validator.range(1, 20), "Range to target allies")
        .intValue("cooldown", 30, Validator.range(0, 300), "Cooldown in seconds")
        .intValue("total-charges", 3, Validator.range(1, 10), "Total charges before depletion");

    section("wraith-water")
        .intValue("duration", 5, Validator.range(1, 60), "Invisibility duration in seconds");
  }
}

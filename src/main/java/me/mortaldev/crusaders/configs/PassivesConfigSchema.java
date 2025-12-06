package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;


@RegisterConfig(path = "configs/passives.yml")
@GenerateWrapper
public class PassivesConfigSchema extends ConfigSchema {

  public PassivesConfigSchema() {
    super("passives");

    header(
        """
            ====================================================================
                                 Passives Configuration
            ====================================================================
            """);

    section("unbroken")
        .doubleValue(
            "health-threshold",
            0.5,
            Validator.range(0.0, 1.0),
            "Health percentage threshold (0.5 = 50%)")
        .intValue(
            "enchantment-level", 1, Validator.range(1, 5), "Sharpness enchantment level")
        .intValue(
            "particle-interval",
            20,
            Validator.range(5, 100),
            "Particle effect interval (ticks)");

    section("scavenge")
        .intValue(
            "blocks-per-break",
            1,
            Validator.range(1, 64),
            "Number of blocks returned per break");

    section("soul-quiver")
        .intValue("arrows-per-kill", 1, Validator.range(1, 64), "Arrows given per kill")
        .intValue("arrows-per-assist", 1, Validator.range(1, 64), "Arrows given per assist");

    section("speed-two")
        .intValue("speed-level", 1, Validator.range(0, 5), "Speed potion effect level");
  }
}

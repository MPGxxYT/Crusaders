package me.mortaldev.crusaders.configs.components;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig(path = "components/spawn.yml")
@GenerateWrapper
public class SpawnComponentConfigSchema extends ConfigSchema {

  public SpawnComponentConfigSchema() {
    super("spawn");

    header(
        """
            ====================================================================
                            Spawn Component Configuration
            ====================================================================
            Configuration for respawn mechanics and death behavior.
            ====================================================================""");

    section("respawn")
        .header("Respawn System")
        .boolValue("enabled", true, "Enable respawn system")
        .intValue("delay", 3, Validator.min(0), "Base seconds before respawn")
        .doubleValue(
            "invulnerability-time", 0.5, Validator.min(0.0), "Seconds of invulnerability after respawn")
        .header("Dynamic respawn scaling - respawn time increases as game progresses")
        .section("scaling")
        .boolValue("enabled", true, "Enable dynamic respawn time scaling")
        .doubleValue(
            "seconds-per-interval",
            2.0,
            Validator.min(0.0),
            "Additional seconds per interval of game time")
        .doubleValue(
            "interval-minutes",
            1.0,
            Validator.min(0.1),
            "How often to increase respawn time (in minutes)")
        .parent();

    section("death")
        .header("Death/Fall Mechanics")
        .intValue("death-floor", -64, null, "Default Y-level that triggers void death")
        .boolValue("reset-on-void-fall", true, "Teleport to spawn if fall below death floor");
  }
}

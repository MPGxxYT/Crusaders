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
        .intValue(
            "invulnerability-time", 3, Validator.min(0), "Seconds of invulnerability after respawn")
        .boolValue("spectator-mode", true, "Use spectator camera while dead")
        .boolValue("clear-effects-on-death", true, "Remove all potion effects on death")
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
        .boolValue("void-death-enabled", true, "Enable void death detection")
        .intValue("death-floor", -64, null, "Y-level that triggers void death")
        .boolValue("reset-on-void-fall", true, "Teleport to spawn if fall below death floor")
        .boolValue("keep-inventory", false, "Not used (always re-equipped with class)");
  }
}

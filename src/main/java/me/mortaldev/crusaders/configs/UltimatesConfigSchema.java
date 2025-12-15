package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig(path = "configs/ultimates.yml")
@GenerateWrapper
public class UltimatesConfigSchema extends ConfigSchema {

  public UltimatesConfigSchema() {
    super("ultimates");


    header(
        """
            ====================================================================
                             Ultimates Configuration
            ====================================================================
            Configuration for all the ultimates values and tweaks.
            ====================================================================""");

    section("anti-gravity")
        .intValue("duration", 5, Validator.min(0), "Length of time in seconds the ultimate will last.")
        .intValue("amplifier", 2, Validator.min(1), "Level of ultimate effect the player will have. [1 = Levitation 1]");
    section("berserker")
        .intValue("duration", 5, Validator.min(0), "Length of time in seconds the ultimate will last.")
        .intValue("amplifier", 1, Validator.min(1), "Level of ultimate effect the player will have. [1 = Strength 1]");
    section("curse-of-burden")
        .intValue("duration", 5, Validator.min(0), "Length of time in seconds the ultimate will last.")
        .intValue("amplifier", 1, Validator.min(1), "Level of ultimate effect the player will have. [1 = Slowness 1]");
    section("guardians-blessing")
        .intValue("absorption-hearts", 2, Validator.min(0), "Amount of hearts the player will receive. [1 = 1 Heart]");
    section("tailwind")
        .intValue("duration", 2, Validator.min(0), "Length of time in seconds the ultimate will last.")
        .intValue("amplifier", 5, Validator.min(1), "Level of ultimate effect the player will have. [1 = Speed 1]");
    section("zeus-wrath")
        .doubleValue("damage", 2.0, Validator.min(0.0), "Amount of damage the player will receive. [1 = 0.5 Hearts]");
  }
}

package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig
@GenerateWrapper
public class PhaseConfigSchema extends ConfigSchema {

  public PhaseConfigSchema() {
    super("phases");

    header(
        """
            ====================================================================
                                 Phase Configuration
            ====================================================================
            Configuration for match phases (Build and Combat).
            ====================================================================""");


    section("build")
        .header("Build Phase")
        .boolValue("enabled", true, "Enable build phase")
        .intValue("duration", 45, Validator.min(0), "Build phase duration in SECONDS")
        .boolValue("allow-pvp", false, "PVP during build phase")
        .boolValue("allow-block-breaking", true, "Can break placed blocks")
        .intListValue(
            "countdown-warnings",
            java.util.List.of(60, 30, 10, 5, 4, 3, 2, 1),
            Validator.notNull(),
            "When to warn players time is running out");

    section("combat")
        .header("Combat Phase")
        .intValue("duration", 600, Validator.min(1), "Combat phase duration in SECONDS (10 minutes)")
        .boolValue("allow-pvp", true, "PVP during combat phase")
        .intListValue(
            "countdown-warnings",
            java.util.List.of(300, 60, 30, 10),
            Validator.notNull(),
            "When to warn players time is running out");
  }
}

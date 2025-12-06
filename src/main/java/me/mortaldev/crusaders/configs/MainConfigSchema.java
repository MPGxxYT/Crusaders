package me.mortaldev.crusaders.configs;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig
@GenerateWrapper
public class MainConfigSchema extends ConfigSchema {

  public MainConfigSchema() {
    super("config");

    header(
        """
            ====================================================================
                                 Main Configuration
            ====================================================================
            This file contains general lobby and spawn settings.
            ====================================================================""");

    section("lobby")
        .header("Lobby Settings")
        .intValue("countdown", 15, Validator.min(0), "Seconds until match begins when minimum is reached");
  }
}

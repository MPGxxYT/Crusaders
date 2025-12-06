package me.mortaldev.crusaders.configs.components;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig(path = "components/flag.yml")
@GenerateWrapper
public class FlagComponentConfigSchema extends ConfigSchema {

  public FlagComponentConfigSchema() {
    super("flag");

    header(
        """
            ====================================================================
                             Flag Component Configuration
            ====================================================================
            Configuration for flag mechanics, auto-return, visual effects.
            ====================================================================""");

    section("flags")
        .header("Auto-Return Settings")
        .boolValue("auto-return-enabled", true, "Enable flag auto-return")
        .intValue("auto-return-time", 15, Validator.min(1), "Seconds until flag auto-returns")
        .header("Sneak-Return Settings")
        .boolValue("enable-sneak-return", true, "Allow sneaking near flag to return it")
        .intValue("sneak-return-time", 3, Validator.min(1), "Seconds to sneak near flag to return it")
        .doubleValue(
            "sneak-return-radius", 2.0, Validator.min(0.1), "Block radius to sneak near flag")
        .intValue(
            "prevent-sneak-return-final-seconds",
            3,
            Validator.min(0),
            "Can't sneak return in last X seconds")
        .header("Visual Effects")
        .boolValue("show-holder-glow", true, "Make flag holders glow")
        .boolValue("show-spawn-particles", true, "Show particles at spawn for flag holder")
        .boolValue("show-idle-animation", true, "Animate flags at home base")
        .boolValue("display-on-back", true, "Show flag on player's back")
        .doubleValue("display-height", 1.0, Validator.min(0.0), "Height offset for back flag")
        .header("Drop Behavior")
        .boolValue("drop-on-death", true, "Drop flag when player dies")
        .boolValue("drop-on-disconnect", true, "Drop flag when player disconnects");
  }
}

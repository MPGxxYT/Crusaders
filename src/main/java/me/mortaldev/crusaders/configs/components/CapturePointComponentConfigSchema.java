package me.mortaldev.crusaders.configs.components;

import me.mortaldev.config2.*;

import java.util.List;
import java.util.Map;

@RegisterConfig(path = "components/capturepoint.yml")
@GenerateWrapper
public class CapturePointComponentConfigSchema extends ConfigSchema {

  public CapturePointComponentConfigSchema() {
    super("capturepoint");

    header(
        """
            ====================================================================
                        Capture Point Component Configuration
            ====================================================================
            Configuration for capture points and their buff rewards.
            ====================================================================""");

    section("capture-points")
        .boolValue("enabled", true, "Enable capture points")
        .intValue("count", 2, Validator.min(0), "Number of capture points")
        .mapListValue(
            "points",
            List.of(
                Map.of(
                    "name", "capturePoint1",
                    "radius", 3.0,
                    "capture-time", 100,
                    "decay-rate", 2
                ),
                Map.of(
                    "name", "capturePoint2",
                    "radius", 3.0,
                    "capture-time", 100,
                    "decay-rate", 2
                )
            ),
            "List of capture point configurations");

    section("capture-points")
        .header("Buff system for owned capture points")
        .section("buffs")
        .section("speed")
        .boolValue("enabled", true, "Enable speed buff")
        .intValue("amplifier", 0, Validator.min(0), "Potion effect level (0 = Speed I)")
        .intValue(
            "duration", 25, Validator.min(1), "Ticks (slightly longer than 1 second for refresh)")
        .parent()
        .section("regeneration")
        .boolValue("enabled", true, "Enable regeneration buff")
        .intValue("amplifier", 0, Validator.min(0), "Potion effect level (0 = Regeneration I)")
        .intValue(
            "duration", 25, Validator.min(1), "Ticks (slightly longer than 1 second for refresh)")
        .parent()
        .section("resistance")
        .boolValue("enabled", false, "Enable resistance buff")
        .intValue("amplifier", 0, Validator.min(0), "Potion effect level (0 = Resistance I)")
        .intValue(
            "duration", 25, Validator.min(1), "Ticks (slightly longer than 1 second for refresh)");
  }
}

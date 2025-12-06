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

    section("garrison")
        .intValue("wall-size", 3, Validator.range(1, 10), "Height and width of wall (NxN)")
        .intValue("amount", 1, Validator.range(1, 64), "Number of garrison items given");

    section("pyres-bow")
        .intValue(
            "fire-arrow-interval", 3, Validator.range(1, 10), "Every Nth shot becomes fire arrow")
        .intValue(
            "arrow-removal-delay",
            60,
            Validator.range(0, 600),
            "Delay before arrow removal (ticks)")
        .intValue(
            "fire-duration", 40, Validator.range(1, 200), "Fire block duration (ticks)")
        .intValue(
            "trail-max-duration",
            200,
            Validator.range(20, 1200),
            "Max fire trail duration (ticks)")
        .intValue(
            "ready-indicator-interval",
            20,
            Validator.range(5, 60),
            "Ready indicator particle interval (ticks)");

    section("keraunos")
        .intValue("cooldown", 10, Validator.range(0, 300), "Cooldown in seconds")
        .doubleValue("radius", 3.0, Validator.min(0.0), "Effect radius in blocks")
        .doubleValue(
            "horizontal-strength", 0.8, Validator.min(0.0), "Knockback horizontal strength")
        .doubleValue("vertical-strength", 1.0, Validator.min(0.0), "Knockback vertical strength")
        .doubleValue("damage", 2.0, Validator.min(0.0), "Damage dealt to enemies")
        .intValue(
            "ring-delay", 2, Validator.range(1, 10), "Ticks between each expanding ring")
        .intValue(
            "animation-duration", 10, Validator.range(5, 40), "Block eruption animation duration")
        .intValue(
            "cleanup-time", 40, Validator.range(20, 200), "Display cleanup time (ticks)");

    section("medkit")
        .intValue("target-range", 5, Validator.range(1, 20), "Range to target allies")
        .intValue("cooldown", 30, Validator.range(0, 300), "Cooldown in seconds")
        .intValue("total-charges", 3, Validator.range(1, 10), "Total charges before depletion")
        .doubleValue("first-heal-amount", 3.0, Validator.min(0.0), "Heal amount for first use (hearts)")
        .doubleValue("subsequent-heal-amount", 2.0, Validator.min(0.0), "Heal amount for remaining uses (hearts)")
        .intValue("animation-duration", 20, Validator.range(5, 60), "Heal animation duration (ticks)");

    section("wraith-water")
        .intValue("duration", 5, Validator.range(1, 60), "Invisibility duration in seconds")
        .doubleValue(
            "consume-time", 0.5, Validator.range(0.1, 5.0), "Time to consume potion (seconds)");
  }
}

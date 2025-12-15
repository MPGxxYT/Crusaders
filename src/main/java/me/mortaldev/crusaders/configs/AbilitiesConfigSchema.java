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

    section("cobweb")
        .intValue("amount", 4, Validator.min(1), "Amount of cobwebs per life.")
        .intValue("duration", 20, "Length of time (seconds) for how long the cobwebs last.");

    section("bomb")
        .intValue("explosion-radius", 3, Validator.min(1), "The radius of the explosion")
        .intValue("explosion-delay", 5, Validator.min(0), "Time (ticks) to explode when placed.")
        .intValue("amount", 1, Validator.min(1), "Amount of bombs given per life.")
        .doubleValue(
            "damage", 1, Validator.min(1.0), "Damage to all players in radius. 1 = 0.5 Hearts")
        .doubleValue(
            "knockback-strength",
            1,
            Validator.min(1.0),
            "Base knockback strength. Formula: strength * (1 - (distance/radius * scale)). Players closer get full strength, farther players get reduced.")
        .doubleValue(
            "knockback-scale",
            0.5,
            Validator.range(0.0, 1.0),
            "Knockback distance scaling factor (0.0-1.0). Higher values = more reduction at max distance. At max radius: 0.0 = full strength, 1.0 = no knockback.");

    section("garrison")
        .intValue("wall-width", 7, Validator.min(1), "Width of wall in blocks")
        .intValue("wall-height", 4, Validator.min(1), "Height of wall in blocks")
        .intValue("amount", 1, Validator.min(1), "Number of garrison items given")
        .intValue("duration", 10, Validator.min(1), "Wall duration in seconds before crumbling")
        .intValue("spawn-animation-ticks", 10, Validator.range(1, 20), "Wall spawn animation duration in ticks")
        .intValue("crumble-animation-ticks", 10, Validator.range(1, 20), "Wall crumble animation duration in ticks")
        .doubleValue("damage-threshold", 0.3, Validator.range(0.1, 1.0), "Percentage of wall that must be destroyed before it collapses (0.3 = 30%)")
        .intValue("base-break-time", 100, Validator.min(1), "Base time to break wall blocks in ticks (5s = 100 ticks). Divided by gear's mining speed multiplier.");

    section("pyres-bow")
        .intValue("fire-arrow-interval", 3, Validator.min(1), "Every Nth shot becomes fire arrow")
        .intValue(
            "arrow-removal-delay",
            60,
            Validator.range(0, 600),
            "Delay before arrow removal (ticks)")
        .intValue("fire-duration", 40, Validator.min(1), "Fire block duration (ticks)")
        .intValue("trail-max-duration", 200, Validator.min(20), "Max fire trail duration (ticks)")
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
        .intValue("ring-delay", 2, Validator.range(1, 10), "Ticks between each expanding ring")
        .intValue(
            "animation-duration", 10, Validator.range(5, 40), "Block eruption animation duration")
        .intValue("cleanup-time", 40, Validator.range(20, 200), "Display cleanup time (ticks)");

    section("medkit")
        .intValue("target-range", 5, Validator.range(1, 20), "Range to target allies")
        .intValue("cooldown", 30, Validator.range(0, 300), "Cooldown in seconds")
        .intValue("total-charges", 3, Validator.range(1, 10), "Total charges before depletion")
        .doubleValue(
            "first-heal-amount", 3.0, Validator.min(0.0), "Heal amount for first use (hearts)")
        .doubleValue(
            "subsequent-heal-amount",
            2.0,
            Validator.min(0.0),
            "Heal amount for remaining uses (hearts)")
        .intValue(
            "animation-duration", 20, Validator.range(5, 60), "Heal animation duration (ticks)");

    section("wraith-water")
        .intValue("duration", 5, Validator.range(1, 60), "Invisibility duration in seconds")
        .doubleValue(
            "consume-time", 0.5, Validator.range(0.1, 5.0), "Time to consume potion (seconds)");
  }
}

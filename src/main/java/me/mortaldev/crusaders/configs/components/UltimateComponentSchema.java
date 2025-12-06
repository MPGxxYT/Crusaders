package me.mortaldev.crusaders.configs.components;

import java.util.List;
import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ListValidators;
import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;
import me.mortaldev.crusaders.Main;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for UltimateComponent. Manages ultimate perk spawning, timing, and visual/audio
 * announcements.
 */
@RegisterConfig(path = "components/ultimate.yml")
@GenerateWrapper
public class UltimateComponentSchema extends ConfigSchema {

  public UltimateComponentSchema() {
    super("ultimate");

    header(
        """
            ====================================================================
                           Ultimate Component Configuration
            ====================================================================
            Configuration for the Ultimate Component
            ====================================================================""");

    section("ultimate")
        .boolValue("enabled", true, "Allow the spawning of the ultimate.")
        .intValue("spawn-interval", 60, Validator.min(1), "Time in seconds between ultimate spawns")
        .stringValue(
            "spawn-point",
            "ultSpawn",
            Validator.notNull(),
            "Template ID for the spawn location of this ultimate.")
        .stringValue(
            "material", "DIAMOND", Validator.notNull(), "The material the of the ultimate item.")
        .stringValue(
            "name", "&3&lUltimate Perk", Validator.notNull(), "The name of the ultimate item.")
        .boolValue(
            "show-spawn-animation", true, "Show the spawn animation or just simply spawn the item.")
        .boolValue("announce-spawn", true, "Toggle whether or not you want the spawning to be announced.")
        .stringListValue(
            "spawn-messages",
            List.of(
                "&3The &lUltimate Perk&3 has spawned!", "&7&oFind it at the center of the map."),
            Validator.notNull(),
            "The messages sent when the ultimate spawns.");
  }
}

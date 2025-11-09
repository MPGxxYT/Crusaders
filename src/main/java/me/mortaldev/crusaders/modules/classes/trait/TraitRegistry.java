package me.mortaldev.crusaders.modules.classes.trait;

import java.util.HashMap;
import java.util.Map;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.abilities.Keraunos;
import me.mortaldev.crusaders.modules.classes.abilities.Medkit;
import me.mortaldev.crusaders.modules.classes.abilities.PyresBow;
import me.mortaldev.crusaders.modules.classes.abilities.WraithWater;
import me.mortaldev.crusaders.modules.classes.passives.SoulQuiver;
import me.mortaldev.crusaders.modules.classes.passives.SpeedTwo;
import me.mortaldev.crusaders.modules.classes.passives.Unbroken;

/**
 * Registry for all Trait instances (Abilities and Passives). Maps string type identifiers to
 * singleton instances.
 */
public class TraitRegistry {

  private static final Map<String, Trait> registry = new HashMap<>();

  /**
   * Registers a trait instance with a type identifier.
   *
   * @param type The string identifier for this trait (e.g., "soul_quiver")
   * @param trait The trait instance to register
   */
  public static void register(String type, Trait trait) {
    if (registry.containsKey(type)) {
      Main.warn("Trait type '" + type + "' is already registered. Overwriting.");
    }
    registry.put(type, trait);
  }

  /**
   * Gets a trait instance by its type identifier.
   *
   * @param type The string identifier for the trait
   * @return The trait instance
   * @throws IllegalArgumentException if the type is not registered
   */
  public static Trait get(String type) {
    Trait trait = registry.get(type);
    if (trait == null) {
      throw new IllegalArgumentException("Unknown trait type: '" + type + "'");
    }
    return trait;
  }

  /**
   * Checks if a trait type is registered.
   *
   * @param type The string identifier to check
   * @return true if the type is registered
   */
  public static boolean isRegistered(String type) {
    return registry.containsKey(type);
  }

  /** Initializes the registry with all known abilities and passives. */
  public static void init() {
    Main.log("Initializing Trait Registry...");

    // Register all abilities
    register("pyres_bow", PyresBow.getInstance());
    register("medkit", Medkit.getInstance());
    register("keraunos", Keraunos.getInstance());
    register("wraith_water", WraithWater.getInstance());

    // Register all passives
    register("soul_quiver", SoulQuiver.getInstance());
    register("speed_two", SpeedTwo.getInstance());
    register("unbroken", Unbroken.getInstance());

    Main.log("Registered " + registry.size() + " traits");
  }
}
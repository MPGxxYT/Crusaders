package me.mortaldev.crusaders.initalization;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Trait;
import me.mortaldev.crusaders.modules.classes.trait.TraitRegistry;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

public class TraitListeners {

  /**
   * Registers all trait instances that implement the {@link Listen} interface as event listeners.
   * Traits are obtained from the TraitRegistry which was initialized earlier.
   */
  public static void register(JavaPlugin plugin, Logger logger) {
    logger.info("Registering trait listeners...");
    int count = 0;

    // List of all trait types that need event listeners
    String[] listenerTypes = {
      "pyres_bow",
      "medkit",
      "keraunos",
      "wraith_water",
      "bomb",
      "garrison",
      "cobweb", // Abilities
      "soul_quiver",
      "unbroken",
      "scavenge",
      "silk_strider" // Passives
    };

    for (String type : listenerTypes) {
      try {
        Trait trait = TraitRegistry.get(type);
        if (trait instanceof Listen) {
          Main.getInstance()
              .getServer()
              .getPluginManager()
              .registerEvents((Listener) trait, plugin);
          logger.info(" -> Registered listener: " + trait.getClass().getSimpleName());
          count++;
        }
      } catch (Exception e) {
        logger.warning("Failed to register listener for trait: " + type);
        logger.severe(e.getMessage());
      }
    }

    logger.info("Successfully registered " + count + " trait listeners.");
  }
}

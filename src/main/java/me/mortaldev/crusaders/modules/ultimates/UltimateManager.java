package me.mortaldev.crusaders.modules.ultimates;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.inventory.ItemStack;

/**
 * Thread-safe singleton manager for ultimate abilities in the game.
 *
 * <p>Ultimates are powerful special abilities that players can activate during matches. Each
 * ultimate has a unique ID, icon, and execution behavior. This manager handles registration,
 * retrieval, and UI representation of ultimates.
 *
 * <p><b>Thread Safety:</b> All operations are thread-safe using ConcurrentHashMap.newKeySet().
 */
public class UltimateManager {

  private static class Singleton {
    private static final UltimateManager INSTANCE = new UltimateManager();
  }

  /**
   * Gets the singleton instance of UltimateManager.
   *
   * @return The UltimateManager instance
   */
  public static UltimateManager getInstance() {
    return Singleton.INSTANCE;
  }

  private UltimateManager() {}

  /** Thread-safe set of all registered ultimates */
  private final Set<Ultimate> ultimates = ConcurrentHashMap.newKeySet();

  /**
   * Creates a display ItemStack for an ultimate ability (typically for menu/selection UI).
   *
   * @param ultimate The ultimate to create an item for
   * @return ItemStack representing the ultimate with name, description, and lore
   */
  public ItemStack getItemStack(Ultimate ultimate) {
    return ItemStackHelper.builder(ultimate.getIcon())
        .name("&3&l" + ultimate.getName())
        .addLore(
            ultimate.getDescription() == null || ultimate.getDescription().isEmpty()
                ? "&f<no description>"
                : "&f" + ultimate.getDescription())
        .addLore()
        .addLore("&7( click to edit )")
        .build();
  }

  /**
   * Gets the set of all registered ultimates.
   *
   * @return Thread-safe set of ultimates
   */
  public Set<Ultimate> getSet() {
    return ultimates;
  }

  /**
   * Initializes and registers all default ultimates.
   *
   * <p>Called during plugin startup to populate the ultimate registry.
   */
  public void init() {
    ultimates.add(new ZuesWrathUltimate());
    ultimates.add(new BerserkerUltimate());
  }

  /**
   * Retrieves an ultimate by its unique ID.
   *
   * <p>ID comparison is case-insensitive.
   *
   * @param id The ultimate ID to search for
   * @return Optional containing the ultimate if found, empty otherwise
   */
  public Optional<Ultimate> getByID(String id) {
    return ultimates.stream().filter(ult -> ult.getId().equalsIgnoreCase(id)).findFirst();
  }
}

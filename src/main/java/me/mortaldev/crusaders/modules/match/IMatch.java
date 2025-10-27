package me.mortaldev.crusaders.modules.match;

import java.util.Set;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Core interface for all match types. Matches orchestrate game phases and track game state.
 *
 * <p>This interface uses a self-referential generic type to support type-safe phase management
 * while allowing both legacy and component-based implementations.
 *
 * @param <T> The concrete match type (self-referential for type safety)
 */
public interface IMatch<T extends IMatch<T>> {

  // ========== Lifecycle Methods ==========

  /** Starts the match. Initializes components, prepares players, and begins the first phase. */
  void start();

  /** Ends the match. Cleans up resources, rewards players, and closes the lobby. */
  void end();

  // ========== Phase Management ==========

  /**
   * Adds a phase to this match. Phases are executed in the order they are added.
   *
   * @param phase The phase to add
   */
  void addPhase(IMatchPhase<T> phase);

  /**
   * Removes a phase from this match.
   *
   * @param phase The phase to remove
   */
  void removePhase(IMatchPhase<T> phase);

  /** Advances to the next phase. If no phases remain, ends the match. */
  void nextPhase();

  /**
   * Gets the currently active phase.
   *
   * @return The current phase, or null if no phase is active
   */
  IMatchPhase<T> getCurrentPhase();

  /**
   * Sets the current phase (used internally by phase management).
   *
   * @param phase The phase to set as current
   */
  void setCurrentPhase(IMatchPhase<T> phase);

  // ========== State Queries ==========

  /**
   * Checks if the match has ended.
   *
   * @return true if the match has ended
   */
  boolean isEnded();

  /**
   * Checks if PVP is currently allowed in this match.
   *
   * @return true if PVP is enabled
   */
  boolean isAllowPVP();

  /**
   * Checks if a player is currently dead (spectating).
   *
   * @param player The player to check
   * @return true if the player is dead, false otherwise
   */
  default boolean isPlayerDead(Player player) {
    return false;
  }

  // ========== Block Management ==========

  /**
   * Registers a block as player-placed. Player-placed blocks can be broken during the match.
   *
   * @param block The block to register
   */
  void addPlacedBlock(Block block);

  /**
   * Unregisters a player-placed block.
   *
   * @param block The block to unregister
   */
  void removePlacedBlock(Block block);

  /**
   * Checks if a block was placed by a player during the match.
   *
   * @param block The block to check
   * @return true if the block was player-placed
   */
  boolean isPlacedBlock(Block block);

  /**
   * Gets the types of blocks that players can place during this match.
   *
   * @return Set of placeable materials
   */
  Set<Material> getPlaceableBlockTypes();

  // ========== Player Management ==========

  /**
   * Gets the spawn location for a player. Used for respawning and initial spawning.
   *
   * @param player The player to get spawn for
   * @return The spawn location, or null if not available
   */
  Location getPlayerSpawn(Player player);

  /**
   * Gets the lobby associated with this match.
   *
   * @return The lobby
   */
  default Lobby getLobby() {
    return null; // Override in implementations
  }
}

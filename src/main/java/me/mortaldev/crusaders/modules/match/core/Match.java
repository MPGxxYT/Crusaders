package me.mortaldev.crusaders.modules.match.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.BuildingComponent;
import me.mortaldev.crusaders.modules.match.components.SpawnComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Generic match implementation using a component-based architecture. This class orchestrates
 * components and phases to create different game modes.
 *
 * @param <T> The type of match context used by this match
 */
public class Match<T extends MatchContext> {

  protected final Lobby lobby;
  protected final T context;
  protected final List<IMatchComponent<T>> components = new ArrayList<>();
  protected final List<MatchPhase<T>> phases = new ArrayList<>();
  protected final Set<Block> placedBlocks = new HashSet<>();

  protected int currentPhaseIndex = -1;
  protected MatchPhase<T> currentPhase;
  protected volatile boolean ended = false;
  protected volatile boolean allowPVP = false;

  public Match(Lobby lobby, T context) {
    this.lobby = lobby;
    this.context = context;
  }

  /**
   * Adds a component to this match.
   *
   * @param component The component to add
   * @return This match for chaining
   */
  public Match<T> addComponent(IMatchComponent<T> component) {
    components.add(component);
    context.registerComponent(component);
    return this;
  }

  /**
   * Adds a phase to this match.
   *
   * @param phase The phase to add
   */
  public void addPhase(MatchPhase<T> phase) {
    phases.add(phase);
  }

  /**
   * Removes a phase from this match.
   *
   * @param phase The phase to remove
   */
  public void removePhase(MatchPhase<T> phase) {
    phases.remove(phase);
  }

  /** Starts the match. Initializes and starts all components, then begins the first phase. */
  public void start() {
    try {
      if (phases.isEmpty()) {
        Main.warn("Cannot start match with no phases for lobby: " + lobby.getId());
        return;
      }

      Main.debugLog("Starting match for lobby: " + lobby.getId());

      // Initialize all components
      for (IMatchComponent<T> component : components) {
        if (component.isEnabled()) {
          component.initialize(context);
        }
      }

      // Start all components
      for (IMatchComponent<T> component : components) {
        if (component.isEnabled()) {
          component.start(context);
        }
      }

      // Start first phase
      nextPhase();
    } catch (Exception e) {
      Main.severe("Error starting match for lobby " + lobby.getId());
      e.printStackTrace();
    }
  }

  /** Ends the match. Ends current phase, ends and cleans up all components. */
  public void end() {
    try {
      Main.debugLog("Ending match for lobby: " + lobby.getId());

      // End current phase
      if (currentPhase != null) {
        currentPhase.end(context);
        currentPhase = null;
      }

      ended = true;
      context.setEnded(true);

      // End all components
      for (IMatchComponent<T> component : components) {
        if (component.isEnabled()) {
          component.end(context);
        }
      }

      // Cleanup all components
      for (IMatchComponent<T> component : components) {
        component.cleanup(context);
      }

      // Clear data
      placedBlocks.clear();
      context.clearData();

      Main.debugLog("Match has ended for lobby: " + lobby.getId());
    } catch (Exception e) {
      Main.severe("Error ending match for lobby " + lobby.getId());
      e.printStackTrace();
    }
  }

  /**
   * Handles a player rejoining an active match. Delegates to the current phase for specific
   * handling.
   *
   * @param player The player rejoining
   */
  public void handlePlayerRejoin(Player player) {
    try {
      Main.debugLog("Player " + player.getName() + " is rejoining match in lobby " + lobby.getId());

      // If there's a current phase, let it handle the rejoin
      if (currentPhase != null) {
        currentPhase.handlePlayerRejoin(player, context);
      }

      Main.debugLog(
          "Player " + player.getName() + " has rejoined match in lobby " + lobby.getId());
    } catch (Exception e) {
      Main.severe(
          "Error handling player rejoin for "
              + player.getName()
              + " in lobby "
              + lobby.getId());
      e.printStackTrace();
    }
  }

  /** Advances to the next phase. If no more phases remain, ends the match. */
  public void nextPhase() {
    try {
      // End current phase
      if (currentPhase != null) {
        Main.debugLog(
            "Ending phase "
                + currentPhase.getClass().getSimpleName()
                + " for lobby "
                + lobby.getId());
        currentPhase.end(context);
      }

      // Move to next phase
      currentPhaseIndex++;

      if (currentPhaseIndex < phases.size()) {
        MatchPhase<T> nextPhase = phases.get(currentPhaseIndex);
        setCurrentPhase(nextPhase);
        Main.debugLog(
            "Starting phase "
                + nextPhase.getClass().getSimpleName()
                + " for lobby "
                + lobby.getId());
        currentPhase.start(context);
      } else {
        // No more phases - end the match
        Main.debugLog("All phases complete for lobby " + lobby.getId() + " - ending match");
        end();
      }
    } catch (Exception e) {
      Main.severe("Error transitioning to next phase for lobby " + lobby.getId());
      e.printStackTrace();
      end();
    }
  }

  // ========== Block Management ==========

  /**
   * Handles block placement by delegating to BuildingComponent if present. Returns false if
   * placement should be cancelled.
   *
   * @param player The player placing the block
   * @param block The block being placed
   * @return true if placement is allowed, false otherwise
   */
  public boolean handleBlockPlace(Player player, Block block) {
    // Try to find BuildingComponent
    for (IMatchComponent<T> component : components) {
      if (component.getComponentId().equals("building") && component.isEnabled()) {
        @SuppressWarnings("unchecked")
        BuildingComponent<?, T> buildingComponent = (BuildingComponent<?, T>) component;

        if (currentPhase instanceof CTFPVPPhase phase) {
          if (phase.getSpectatorCameraManager() != null
              && phase.getSpectatorCameraManager().isSpectating(player)) {
            return false;
          }
        }

        if (buildingComponent.canPlaceBlock(player, block)) {
          buildingComponent.registerPlacedBlock(player, block);
          return true;
        }
        return false;
      }
    }

    // Fallback: Use legacy behavior
    if (getPlaceableBlockTypes().contains(block.getType())) {
      addPlacedBlock(block);
      return true;
    }
    return false;
  }

  /**
   * Handles block breaking by delegating to BuildingComponent if present. Returns false if breaking
   * should be cancelled.
   *
   * @param player The player breaking the block
   * @param block The block being broken
   * @return true if breaking is allowed, false otherwise
   */
  public boolean handleBlockBreak(Player player, Block block) {
    // Try to find BuildingComponent
    for (IMatchComponent<T> component : components) {
      if (component.getComponentId().equals("building") && component.isEnabled()) {
        @SuppressWarnings("unchecked")
        BuildingComponent<?, T> buildingComponent = (BuildingComponent<?, T>) component;

        if (currentPhase instanceof CTFPVPPhase phase) {
          if (phase.getSpectatorCameraManager() != null
              && phase.getSpectatorCameraManager().isSpectating(player)) {
            return false;
          }
        }

        if (buildingComponent.canBreakBlock(player, block)) {
          buildingComponent.unregisterBrokenBlock(player, block);
          return true;
        }
        return false;
      }
    }

    // Fallback: Use legacy behavior
    if (isPlacedBlock(block)) {
      removePlacedBlock(block);
      return true;
    }
    return false;
  }

  /**
   * Handles a player falling below the death floor by delegating to SpawnComponent if present.
   *
   * @param player The player who fell
   */
  public void handleDeathFloorFall(Player player) {
    // Try to find SpawnComponent
    for (IMatchComponent<T> component : components) {
      if (component.getComponentId().equals("spawn") && component.isEnabled()) {
        @SuppressWarnings("unchecked")
        SpawnComponent<?, T> spawnComponent =
            (SpawnComponent<?, T>) component;

        spawnComponent.handleDeathFloorFall(player, isAllowPVP());
        return;
      }
    }

    // Fallback: Use legacy behavior
    if (!isAllowPVP() || isPlayerDead(player)) {
      Location spawn = getPlayerSpawn(player);
      if (spawn != null) {
        player.teleport(spawn);
      }
    } else {
      player.setHealth(0);
    }
  }

  /**
   * Registers a block as player-placed (legacy method - prefer using BuildingComponent).
   *
   * @param block The block to register
   */
  public void addPlacedBlock(Block block) {
    placedBlocks.add(block);
  }

  /**
   * Unregisters a player-placed block (legacy method - prefer using BuildingComponent).
   *
   * @param block The block to unregister
   */
  public void removePlacedBlock(Block block) {
    placedBlocks.remove(block);
  }

  /**
   * Checks if a block was placed by a player (legacy method - prefer using BuildingComponent).
   *
   * @param block The block to check
   * @return true if player-placed
   */
  public boolean isPlacedBlock(Block block) {
    return placedBlocks.contains(block);
  }

  // ========== State Queries ==========

  /**
   * Checks if the match has ended.
   *
   * @return true if ended
   */
  public boolean isEnded() {
    return ended;
  }

  /**
   * Checks if PVP is currently allowed.
   *
   * @return true if PVP is allowed
   */
  public boolean isAllowPVP() {
    return allowPVP;
  }

  /**
   * Sets whether PVP is allowed.
   *
   * @param allowPVP true to allow PVP
   */
  public void setAllowPVP(boolean allowPVP) {
    this.allowPVP = allowPVP;
  }

  /**
   * Gets the currently active phase.
   *
   * @return The current phase, or null if none
   */
  public MatchPhase<T> getCurrentPhase() {
    return currentPhase;
  }

  /**
   * Sets the current phase (used internally).
   *
   * @param phase The phase to set
   */
  public void setCurrentPhase(MatchPhase<T> phase) {
    this.currentPhase = phase;
  }

  /**
   * Gets the types of blocks players can place.
   *
   * @return Set of placeable materials
   */
  public Set<Material> getPlaceableBlockTypes() {
    // Default: no blocks can be placed
    // Override in subclasses or use a BuildingComponent
    return Set.of();
  }

  /**
   * Gets the spawn location for a player.
   *
   * @param player The player
   * @return Spawn location, or null
   */
  public Location getPlayerSpawn(Player player) {
    // Should be implemented by a SpawnComponent
    return null;
  }

  /**
   * Checks if a player is currently dead (spectating).
   *
   * @param player The player to check
   * @return true if dead
   */
  public boolean isPlayerDead(Player player) {
    // Should be implemented by a RespawnComponent
    return false;
  }

  /**
   * Gets the team component for this match (if it has teams).
   *
   * @return The team component, or null if this match doesn't use teams
   */
  public me.mortaldev.crusaders.modules.match.components.TeamComponent<?, ?> getTeamComponent() {
    return null; // Default: no team component
  }

  // Getters

  public Lobby getLobby() {
    return lobby;
  }

  public T getContext() {
    return context;
  }

  public List<IMatchComponent<T>> getComponents() {
    return components;
  }

  public List<MatchPhase<T>> getPhases() {
    return phases;
  }

  public int getCurrentPhaseIndex() {
    return currentPhaseIndex;
  }
}

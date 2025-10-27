package me.mortaldev.crusaders.modules.match.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.IMatch;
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
public class Match<T extends MatchContext> implements IMatch<Match<T>> {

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
  @Override
  public void addPhase(MatchPhase<T> phase) {
    phases.add(phase);
  }

  @Override
  public void removePhase(MatchPhase<T> phase) {
    phases.remove(phase);
  }

  @Override
  public void start() {
    try {
      if (phases.isEmpty()) {
        Main.warn("Cannot start match with no phases for lobby: " + lobby.getId());
        return;
      }

      Main.log("Starting match for lobby: " + lobby.getId());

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

  @Override
  public void end() {
    try {
      Main.log("Ending match for lobby: " + lobby.getId());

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

      Main.log("Match has ended for lobby: " + lobby.getId());
    } catch (Exception e) {
      Main.severe("Error ending match for lobby " + lobby.getId());
      e.printStackTrace();
    }
  }

  @Override
  public void nextPhase() {
    try {
      // End current phase
      if (currentPhase != null) {
        Main.log(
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
        Main.log(
            "Starting phase "
                + nextPhase.getClass().getSimpleName()
                + " for lobby "
                + lobby.getId());
        currentPhase.start(context);
      } else {
        // No more phases - end the match
        Main.log("All phases complete for lobby " + lobby.getId() + " - ending match");
        end();
      }
    } catch (Exception e) {
      Main.severe("Error transitioning to next phase for lobby " + lobby.getId());
      e.printStackTrace();
      end();
    }
  }

  @Override
  public void addPlacedBlock(Block block) {
    placedBlocks.add(block);
  }

  @Override
  public void removePlacedBlock(Block block) {
    placedBlocks.remove(block);
  }

  @Override
  public boolean isPlacedBlock(Block block) {
    return placedBlocks.contains(block);
  }

  @Override
  public boolean isEnded() {
    return ended;
  }

  @Override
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

  @Override
  public MatchPhase<T> getCurrentPhase() {
    return currentPhase;
  }

  @Override
  public void setCurrentPhase(MatchPhase<T> phase) {
    this.currentPhase = phase;
  }

  @Override
  public Set<Material> getPlaceableBlockTypes() {
    // Default: no blocks can be placed
    // Override in subclasses or use a BuildingComponent
    return Set.of();
  }

  @Override
  public Location getPlayerSpawn(Player player) {
    // Should be implemented by a SpawnComponent
    return null;
  }

  @Override
  public boolean isPlayerDead(Player player) {
    // Should be implemented by a RespawnComponent
    return false;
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

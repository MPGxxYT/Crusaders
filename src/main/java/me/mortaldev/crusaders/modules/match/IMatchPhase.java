package me.mortaldev.crusaders.modules.match;

/**
 * Represents a distinct phase within a match (e.g., build phase, PVP phase). Each phase contains
 * its own logic for starting and ending.
 *
 * <p>Phases are typed to a specific IMatch implementation for type safety, but can also work with
 * the new component-based architecture by accepting a MatchContext in implementations.
 *
 * @param <T> The type of IMatch this phase is compatible with.
 */
public interface IMatchPhase<T extends IMatch<T>> {
  /**
   * Called when the phase begins. Use this to set up the phase, spawn entities, start timers, send
   * messages, etc.
   *
   * @param match The match this phase belongs to.
   */
  void start(T match);

  /**
   * Called when the phase ends. Use this to clean up the phase, stop timers, save data, etc.
   *
   * @param match The match this phase belongs to.
   */
  void end(T match);

  /**
   * Returns the name of this phase for logging and display purposes.
   *
   * @return The phase name (defaults to simple class name)
   */
  default String getPhaseName() {
    return getClass().getSimpleName();
  }
}

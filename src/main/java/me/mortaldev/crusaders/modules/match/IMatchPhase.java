package me.mortaldev.crusaders.modules.match;

/**
 * Represents a distinct phase within a match (e.g., build phase, PVP phase). Each phase contains
 * its own logic for starting and ending, and is typed to a specific IMatch implementation.
 *
 * @param <T> The type of IMatch this phase is compatible with.
 */
public interface IMatchPhase<T extends IMatch<T>> {
  /**
   * Called when the phase begins.
   *
   * @param match The match this phase belongs to.
   */
  void start(T match);

  /**
   * Called when the phase ends.
   *
   * @param match The match this phase belongs to.
   */
  void end(T match);
}

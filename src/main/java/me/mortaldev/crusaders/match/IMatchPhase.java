package me.mortaldev.crusaders.match;

/**
 * Represents a distinct phase within a match (e.g., build phase, PVP phase).
 * Each phase contains its own logic for starting and ending.
 */
public interface IMatchPhase {
  /**
   * Called when the phase begins.
   * @param match The match this phase belongs to.
   */
  void start(IMatch match);

  /**
   * Called when the phase ends.
   * @param match The match this phase belongs to.
   */
  void end(IMatch match);
}

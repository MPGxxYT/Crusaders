package me.mortaldev.crusaders.modules.match.core;

/**
 * Base interface for all match components. Components are modular pieces of match functionality
 * that can be composed together to create different game modes.
 *
 * <p>Components follow a lifecycle: initialize -> start -> (update loop) -> end -> cleanup
 *
 * @param <T> The type of match context this component operates on
 */
public interface IMatchComponent<T extends MatchContext> {

  /**
   * Called once when the component is first added to a match. Use this to set up data structures,
   * register event handlers, etc.
   *
   * @param context The match context
   */
  void initialize(T context);

  /**
   * Called when the match or phase starts. Use this to spawn entities, start timers, send
   * messages, etc.
   *
   * @param context The match context
   */
  void start(T context);

  /**
   * Called when the match or phase ends. Use this to stop timers, save data, etc.
   *
   * @param context The match context
   */
  void end(T context);

  /**
   * Called to clean up resources when the component is removed. Use this to unregister listeners,
   * remove entities, cancel tasks, etc.
   *
   * @param context The match context
   */
  void cleanup(T context);

  /**
   * Returns the unique identifier for this component type.
   *
   * @return Component ID (e.g., "team", "flag", "scoring")
   */
  String getComponentId();

  /**
   * Returns whether this component is currently enabled and active.
   *
   * @return true if component is enabled
   */
  default boolean isEnabled() {
    return true;
  }
}
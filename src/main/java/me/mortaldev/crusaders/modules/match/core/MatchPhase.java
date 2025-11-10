package me.mortaldev.crusaders.modules.match.core;

import org.bukkit.entity.Player;

/**
 * Represents a phase within a match (e.g., build phase, combat phase). Phases have a lifecycle and
 * can access the match context.
 *
 * @param <T> The type of match context this phase operates on
 */
public interface MatchPhase<T extends MatchContext> {

  /**
   * Called when the phase begins.
   *
   * @param context The match context
   */
  void start(T context);

  /**
   * Called when the phase ends.
   *
   * @param context The match context
   */
  void end(T context);

  /**
   * Called when a player rejoins during this phase. Default implementation does nothing. Phases
   * should override this to handle rejoining players appropriately.
   *
   * @param player The player rejoining
   * @param context The match context
   */
  default void handlePlayerRejoin(Player player, T context) {
    // Default: do nothing
  }

  /**
   * Returns the name of this phase for logging/display purposes.
   *
   * @return Phase name
   */
  default String getPhaseName() {
    return getClass().getSimpleName();
  }
}

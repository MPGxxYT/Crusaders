package me.mortaldev.crusaders.modules.match.koth;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.core.MatchContext;

/**
 * King of the Hill match implementation (stub - not yet implemented).
 *
 * TODO: Implement KOTH using the component-based architecture:
 * - Create KOTHContext extends MatchContext
 * - Add CapturePointComponent for hill control
 * - Add TeamComponent for team management
 * - Add ScoringComponent for time-based scoring
 * - Create KOTHPhase for game logic
 */
public class KOTHMatch extends Match<MatchContext> {

  public KOTHMatch(Lobby lobby) {
    super(lobby, new MatchContext(lobby));

    // TODO: Initialize components and phases
    // Example:
    // addComponent(new TeamComponent(...));
    // addComponent(new CapturePointComponent(...));
    // addPhase(new KOTHPhase());
  }
}

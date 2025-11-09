package me.mortaldev.crusaders.modules.match.tdm;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.core.MatchContext;

/**
 * Team Deathmatch match implementation (stub - not yet implemented).
 *
 * TODO: Implement TDM using the component-based architecture:
 * - Create TDMContext extends MatchContext
 * - Add TeamComponent for team management
 * - Add ScoringComponent for kill-based scoring
 * - Add SpawnComponent for respawn management
 * - Create TDMPhase for game logic
 */
public class TDMMatch extends Match<MatchContext> {

  public TDMMatch(Lobby lobby) {
    super(lobby, new MatchContext(lobby));

    // TODO: Initialize components and phases
    // Example:
    // addComponent(new TeamComponent(...));
    // addComponent(new ScoringComponent(...));
    // addComponent(new SpawnComponent(...));
    // addPhase(new TDMPhase());
  }
}

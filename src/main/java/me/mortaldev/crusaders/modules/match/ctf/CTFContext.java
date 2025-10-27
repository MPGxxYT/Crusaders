package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.MatchContext;

/**
 * CTF-specific match context. Extends MatchContext to provide CTF-specific data storage and
 * component access.
 */
public class CTFContext extends MatchContext {

  public CTFContext(Lobby lobby) {
    super(lobby);
  }

  // Add CTF-specific methods here as needed
  // For example:
  // - getTeamComponent()
  // - getFlagComponent()
  // - getScoringComponent()
  // etc.
}

package me.mortaldev.crusaders.modules.match.koth;

import me.mortaldev.crusaders.modules.match.AbstractMatch;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.lobby.Lobby;

public class KOTHMatch extends AbstractMatch<KOTHMatch> {

  public KOTHMatch(Lobby lobby) {
    super(lobby);
  }

  @Override
  public void start() {}

  @Override
  public void end() {}

  @Override
  public boolean isEnded() {
    return false;
  }

  @Override
  public boolean allowPVP() {
    return false;
  }

  @Override
  public void addPhase(IMatchPhase<KOTHMatch> phase) {}

  @Override
  public void removePhase(IMatchPhase<KOTHMatch> phase) {}

  @Override
  public void nextPhase() {}

  @Override
  public IMatchPhase<KOTHMatch> getCurrentPhase() {
    return null;
  }

  @Override
  public void setCurrentPhase(IMatchPhase<KOTHMatch> phase) {}
}

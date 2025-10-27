package me.mortaldev.crusaders.modules.match.tdm;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.AbstractMatch;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class TDMMatch extends AbstractMatch<TDMMatch> {

  public TDMMatch(Lobby lobby) {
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
  public boolean isAllowPVP() {
    return false;
  }

  @Override
  public void addPhase(IMatchPhase<TDMMatch> phase) {}

  @Override
  public void removePhase(IMatchPhase<TDMMatch> phase) {}

  @Override
  public void nextPhase() {}

  @Override
  public IMatchPhase<TDMMatch> getCurrentPhase() {
    return null;
  }

  @Override
  public void setCurrentPhase(IMatchPhase<TDMMatch> phase) {}

  @Override
  public Location getPlayerSpawn(Player player) {
    return null;
  }
}

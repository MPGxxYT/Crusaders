package me.mortaldev.crusaders.match.ctf;

import me.mortaldev.crusaders.match.IMatch;
import me.mortaldev.crusaders.match.IMatchPhase;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CTFMatch implements IMatch {

  private final Lobby lobby;
  private final List<IMatchPhase> phases = new ArrayList<>();
  private IMatchPhase currentPhase;
  private int currentPhaseIndex = -1;

  public CTFMatch(Lobby lobby) {
    this.lobby = lobby;
    addPhase(new CTFBuildPhase());
    addPhase(new CTFPVPPhase());
  }

  @Override
  public void start() {
    if (phases.isEmpty()) {
      System.out.println("Cannot start a match with no phases.");
      LobbyManager.getInstance().killLobby(lobby);
      return;
    }
    // Sort teams
    // Apply tab, name & chat colors
    // equip kits

    // Start the first phase
    nextPhase();
  }

  @Override
  public void end() {
    if (currentPhase != null) {
      currentPhase.end(this);
      currentPhase = null;
    }
    // disable scoring, damage, announce winner, give coins, ect
    System.out.println("Match has ended for lobby: " + lobby.getId());
  }

  @Override
  public void addPhase(IMatchPhase phase) {
    phases.add(phase);
  }

  @Override
  public void removePhase(IMatchPhase phase) {
    phases.remove(phase);
  }

  @Override
  public void nextPhase() {
    // End the current phase if there is one
    if (currentPhase != null) {
      currentPhase.end(this);
    }

    currentPhaseIndex++;
    if (currentPhaseIndex < phases.size()) {
      setCurrentPhase(phases.get(currentPhaseIndex));
      currentPhase.start(this);
    } else {
      // All phases are complete, end the match
      end();
    }
  }

  @Override
  public IMatchPhase getCurrentPhase() {
    return currentPhase;
  }

  @Override
  public void setCurrentPhase(IMatchPhase phase) {
    this.currentPhase = phase;
  }

  public Lobby getLobby() {
    return lobby;
  }

  public List<IMatchPhase> getPhases() {
    return phases;
  }

  public int getCurrentPhaseIndex() {
    return currentPhaseIndex;
  }
}

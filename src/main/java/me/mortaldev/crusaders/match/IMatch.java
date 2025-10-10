package me.mortaldev.crusaders.match;

import me.mortaldev.crusaders.modules.lobby.Lobby;

public interface IMatch {
  void start();

  void end();

  void addPhase(IMatchPhase phase);

  void removePhase(IMatchPhase phase);

  void nextPhase();

  IMatchPhase getCurrentPhase();

  void setCurrentPhase(IMatchPhase phase);
}

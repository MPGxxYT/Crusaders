package me.mortaldev.crusaders.match.ctf;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.match.IMatch;
import me.mortaldev.crusaders.match.IMatchPhase;

public class CTFBuildPhase implements IMatchPhase {

  @Override
  public void start(IMatch match) {
    if (!(match instanceof CTFMatch ctfMatch)) {
      Main.warn("CTFBuildPhase was used with an incompatible match type!");
      match.end();
      return;
    }
  }

  @Override
  public void end(IMatch match) {
    if (!(match instanceof CTFMatch ctfMatch)) {
      Main.warn("CTFBuildPhase was used with an incompatible match type!");
      match.end();
      return;
    }
  }
}

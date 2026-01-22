package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.modules.match.components.flag.FlagComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;

/**
 * CTF-specific match context. Extends MatchContext to provide CTF-specific data storage and
 * component access.
 */
public class CTFContext extends MatchContext {

  public CTFContext(Lobby lobby) {
    super(lobby);
  }
  public TeamComponent<BaseTeams, CTFContext> getTeamComponent() {
    return this.<TeamComponent<BaseTeams, CTFContext>>getComponent("team").orElse(null);
  }

  public FlagComponent<BaseTeams, CTFContext> getFlagComponent() {
    return this.<FlagComponent<BaseTeams, CTFContext>>getComponent("flag").orElse(null);
  }

  public ScoringComponent<BaseTeams, CTFContext> getScoringComponent() {
    return this.<ScoringComponent<BaseTeams, CTFContext>>getComponent("scoring").orElse(null);
  }

  public SpawnComponent<BaseTeams, CTFContext> getSpawnComponent() {
    return this.<SpawnComponent<BaseTeams, CTFContext>>getComponent("spawn").orElse(null);
  }

  public BuildingComponent<BaseTeams, CTFContext> getBuildingComponent() {
    return this.<BuildingComponent<BaseTeams, CTFContext>>getComponent("building").orElse(null);
  }

  public UltimateComponent<CTFContext> getUltimateComponent() {
    return this.<UltimateComponent<CTFContext>>getComponent("ultimate").orElse(null);
  }

  public CapturePointComponent<BaseTeams, CTFContext> getCapturePointComponent() {
    return this.<CapturePointComponent<BaseTeams, CTFContext>>getComponent("capturepoint").orElse(null);
  }

  public MatchStatsComponent<CTFContext> getMatchStatsComponent() {
    return this.<MatchStatsComponent<CTFContext>>getComponent("match_stats").orElse(null);
  }
}

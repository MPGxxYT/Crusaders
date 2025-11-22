package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.modules.lobby.Lobby;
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
  public TeamComponent<CTFTeam, CTFContext> getTeamComponent() {
    return this.<TeamComponent<CTFTeam, CTFContext>>getComponent("team").orElse(null);
  }

  public FlagComponent<CTFTeam, CTFContext> getFlagComponent() {
    return this.<FlagComponent<CTFTeam, CTFContext>>getComponent("flag").orElse(null);
  }

  public ScoringComponent<CTFTeam, CTFContext> getScoringComponent() {
    return this.<ScoringComponent<CTFTeam, CTFContext>>getComponent("scoring").orElse(null);
  }

  public SpawnComponent<CTFTeam, CTFContext> getSpawnComponent() {
    return this.<SpawnComponent<CTFTeam, CTFContext>>getComponent("spawn").orElse(null);
  }

  public BuildingComponent<CTFTeam, CTFContext> getBuildingComponent() {
    return this.<BuildingComponent<CTFTeam, CTFContext>>getComponent("building").orElse(null);
  }

  public UltimateComponent<CTFContext> getUltimateComponent() {
    return this.<UltimateComponent<CTFContext>>getComponent("ultimate").orElse(null);
  }

  public CapturePointComponent<CTFTeam, CTFContext> getCapturePointComponent() {
    return this.<CapturePointComponent<CTFTeam, CTFContext>>getComponent("capturepoint").orElse(null);
  }

  public MatchStatsComponent<CTFContext> getMatchStatsComponent() {
    return this.<MatchStatsComponent<CTFContext>>getComponent("match_stats").orElse(null);
  }
}

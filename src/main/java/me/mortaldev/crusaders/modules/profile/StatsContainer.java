package me.mortaldev.crusaders.modules.profile;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashMap;
import me.mortaldev.crusaders.modules.Gamemode;

public class StatsContainer {

  // Might change
  // Track by gamemode & class
  //

  private final HashMap<Gamemode, Stats> stats;

  public StatsContainer() {
    this.stats =
        new HashMap<>() {
          {
            for (Gamemode gamemode : Gamemode.values()) {
              put(gamemode, new Stats());
            }
          }
        };
  }

  @JsonProperty("stats")
  public HashMap<Gamemode, Stats> getAllStats() {
    return stats;
  }

  @JsonIgnore
  public Stats getStats(Gamemode gamemode) {
    return stats.get(gamemode);
  }

  public void updateStat(Gamemode gamemode, Stats stats) {
    this.stats.put(gamemode, stats);
  }
}

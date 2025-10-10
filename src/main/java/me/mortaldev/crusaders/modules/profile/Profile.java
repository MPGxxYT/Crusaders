package me.mortaldev.crusaders.modules.profile;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;

import java.util.function.Consumer;

public class Profile implements CRUD.Identifiable {
  private final String uuid;
  private final StatsContainer stats;
  private long coins;

  @JsonCreator
  public Profile(@JsonProperty("uuid") String uuid, @JsonProperty("stats") StatsContainer stats) {
    this.uuid = uuid;
    this.stats = stats == null ? new StatsContainer() : stats;
  }

  public static Profile create(String uuid) {
    return new Profile(uuid, new StatsContainer());
  }

  public long getCoins() {
    return coins;
  }

  public void setCoins(long coins) {
    this.coins = coins;
  }

  public void addCoins(long coins) {
    this.coins += coins;
  }

  public StatsContainer getStats() {
    return stats;
  }

  public void editStats(Consumer<StatsContainer> stats) {
    stats.accept(this.stats);
  }

  @Override
  @JsonProperty("uuid")
  public String getId() {
    return uuid;
  }
}

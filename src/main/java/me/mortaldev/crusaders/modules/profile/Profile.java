package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;

import java.util.function.Consumer;

public class Profile implements CRUD.Identifiable {
  private final String uuid;
  private final StatsContainer stats;
  private long coins;

  public Profile(String uuid, StatsContainer stats) {
    this.uuid = uuid;
    this.stats = stats == null ? new StatsContainer() : stats;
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

  public static Profile create(String uuid) {
    return new Profile(uuid, new StatsContainer());
  }

  public StatsContainer getStats() {
    return stats;
  }

  public void editStats(Consumer<StatsContainer> stats) {
    stats.accept(this.stats);
  }

  @Override
  public String getId() {
    return uuid;
  }
}

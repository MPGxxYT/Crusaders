package me.mortaldev.crusaders.modules.profile;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.profile.stats.StatHolder;
import me.mortaldev.crusaders.modules.profile.stats.StatType;
import me.mortaldev.crusaders.modules.skins.PlayerSkinData;

public class Profile implements CRUD.Identifiable {
  private final String uuid;
  private final StatsContainer stats;
  private final PlayerSkinData skinData;
  private String classesID;
  private String ultimateID;
  private int level;
  private int experienceProgress;
  private long coins;
  private long credits;

  @JsonCreator
  public Profile(
      @JsonProperty("uuid") String uuid,
      @JsonProperty("stats") StatsContainer stats,
      @JsonProperty("skinData") PlayerSkinData skinData) {
    this.uuid = uuid;
    this.stats = stats == null ? new StatsContainer() : stats;
    this.skinData = skinData == null ? new PlayerSkinData() : skinData;
  }

  public static Profile create(String uuid) {
    Profile profile = new Profile(uuid, new StatsContainer(), new PlayerSkinData());
    profile.setClassesID("speedster");
    profile.setUltimateID("zeus_wrath");
    profile.setLevel(0);
    profile.setExperienceProgress(0);
    profile.setCoins(0);
    profile.setCredits(0);
    return profile;
  }

  public int getExperienceProgress() {
    return experienceProgress;
  }

  public void setExperienceProgress(int experienceProgress) {
    this.experienceProgress = experienceProgress;
  }

  public String getUltimateID() {
    return ultimateID;
  }

  public void setUltimateID(String ultimateID) {
    this.ultimateID = ultimateID;
  }

  public long getCredits() {
    return credits;
  }

  public void setCredits(long credits) {
    this.credits = credits;
  }

  public int getLevel() {
    return level;
  }
  public void addLevel(int levels) {
    level+= levels;
  }

  public void setLevel(int level) {
    this.level = level;
  }

  public String getUuid() {
    return uuid;
  }

  public String getClassesID() {
    return classesID;
  }

  public void setClassesID(String classesID) {
    this.classesID = classesID;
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

  public PlayerSkinData getSkinData() {
    return skinData;
  }

  public StatHolder getStats(Gamemode gamemode) {
    return stats.get(gamemode);
  }

  public void addStat(Gamemode gamemode, StatType type, Number amount) {
    stats.add(gamemode, type, amount);
  }

  public void incrementStat(Gamemode gamemode, StatType type) {
    stats.increment(gamemode, type);
  }

  @Override
  @JsonProperty("uuid")
  public String getId() {
    return uuid;
  }
}

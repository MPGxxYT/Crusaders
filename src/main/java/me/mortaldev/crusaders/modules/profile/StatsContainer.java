package me.mortaldev.crusaders.modules.profile;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.profile.stats.StatHolder;
import me.mortaldev.crusaders.modules.profile.stats.StatType;

public class StatsContainer {

  private final Map<Gamemode, StatHolder> stats;
  // Class stats: Gamemode -> ClassId -> StatHolder
  private final Map<Gamemode, Map<String, StatHolder>> classStats;

  public StatsContainer() {
    this.stats = new EnumMap<>(Gamemode.class);
    this.classStats = new EnumMap<>(Gamemode.class);
    for (Gamemode gamemode : Gamemode.values()) {
      stats.put(gamemode, new StatHolder());
      classStats.put(gamemode, new HashMap<>());
    }
  }

  @JsonCreator
  public StatsContainer(
      @JsonProperty("gamemodeStats") Map<String, Map<String, Number>> jsonStats,
      @JsonProperty("classStats") Map<String, Map<String, Map<String, Number>>> jsonClassStats) {
    this.stats = new EnumMap<>(Gamemode.class);
    this.classStats = new EnumMap<>(Gamemode.class);

    for (Gamemode gamemode : Gamemode.values()) {
      stats.put(gamemode, new StatHolder());
      classStats.put(gamemode, new HashMap<>());
    }

    // Load gamemode stats
    if (jsonStats != null) {
      for (Map.Entry<String, Map<String, Number>> entry : jsonStats.entrySet()) {
        try {
          Gamemode gamemode = Gamemode.valueOf(entry.getKey());
          stats.put(gamemode, new StatHolder(entry.getValue()));
        } catch (IllegalArgumentException ignored) {
          // Skip unknown gamemodes (backwards compatibility)
        }
      }
    }

    // Load class stats
    if (jsonClassStats != null) {
      for (Map.Entry<String, Map<String, Map<String, Number>>> gamemodeEntry : jsonClassStats.entrySet()) {
        try {
          Gamemode gamemode = Gamemode.valueOf(gamemodeEntry.getKey());
          Map<String, StatHolder> classMap = classStats.get(gamemode);
          for (Map.Entry<String, Map<String, Number>> classEntry : gamemodeEntry.getValue().entrySet()) {
            classMap.put(classEntry.getKey(), new StatHolder(classEntry.getValue()));
          }
        } catch (IllegalArgumentException ignored) {
          // Skip unknown gamemodes (backwards compatibility)
        }
      }
    }
  }

  @JsonProperty("gamemodeStats")
  public Map<String, Map<String, Number>> toJsonGamemodeStats() {
    Map<String, Map<String, Number>> result = new HashMap<>();
    for (Map.Entry<Gamemode, StatHolder> entry : stats.entrySet()) {
      result.put(entry.getKey().name(), entry.getValue().toJson());
    }
    return result;
  }

  @JsonProperty("classStats")
  public Map<String, Map<String, Map<String, Number>>> toJsonClassStats() {
    Map<String, Map<String, Map<String, Number>>> result = new HashMap<>();
    for (Map.Entry<Gamemode, Map<String, StatHolder>> gamemodeEntry : classStats.entrySet()) {
      Map<String, Map<String, Number>> classMap = new HashMap<>();
      for (Map.Entry<String, StatHolder> classEntry : gamemodeEntry.getValue().entrySet()) {
        classMap.put(classEntry.getKey(), classEntry.getValue().toJson());
      }
      if (!classMap.isEmpty()) {
        result.put(gamemodeEntry.getKey().name(), classMap);
      }
    }
    return result;
  }

  @JsonIgnore
  public StatHolder get(Gamemode gamemode) {
    return stats.get(gamemode);
  }

  @JsonIgnore
  public StatHolder getGlobal() {
    StatHolder global = new StatHolder();
    for (StatHolder holder : stats.values()) {
      global.merge(holder);
    }
    return global;
  }

  @JsonIgnore
  public Map<Gamemode, StatHolder> getAll() {
    return new EnumMap<>(stats);
  }

  public void add(Gamemode gamemode, StatType type, Number amount) {
    stats.get(gamemode).add(type, amount);
  }

  public void increment(Gamemode gamemode, StatType type) {
    stats.get(gamemode).increment(type);
  }

  // ========== Class Stats Methods ==========

  /**
   * Gets stats for a specific class in a specific gamemode.
   * Creates the entry if it doesn't exist.
   */
  @JsonIgnore
  public StatHolder getClassStats(Gamemode gamemode, String classId) {
    return classStats.get(gamemode).computeIfAbsent(classId, k -> new StatHolder());
  }

  /**
   * Gets aggregated stats for a class across all gamemodes.
   */
  @JsonIgnore
  public StatHolder getClassStatsGlobal(String classId) {
    StatHolder global = new StatHolder();
    for (Map<String, StatHolder> classMap : classStats.values()) {
      StatHolder holder = classMap.get(classId);
      if (holder != null) {
        global.merge(holder);
      }
    }
    return global;
  }

  /**
   * Gets all class stats for a specific gamemode.
   */
  @JsonIgnore
  public Map<String, StatHolder> getAllClassStats(Gamemode gamemode) {
    return new HashMap<>(classStats.get(gamemode));
  }

  /**
   * Gets all class IDs that have stats in any gamemode.
   */
  @JsonIgnore
  public Set<String> getAllClassIds() {
    Set<String> classIds = new java.util.HashSet<>();
    for (Map<String, StatHolder> classMap : classStats.values()) {
      classIds.addAll(classMap.keySet());
    }
    return classIds;
  }

  /**
   * Adds to a class stat for a specific gamemode.
   */
  public void addClassStat(Gamemode gamemode, String classId, StatType type, Number amount) {
    getClassStats(gamemode, classId).add(type, amount);
  }

  /**
   * Increments a class stat for a specific gamemode.
   */
  public void incrementClassStat(Gamemode gamemode, String classId, StatType type) {
    getClassStats(gamemode, classId).increment(type);
  }
}

package me.mortaldev.crusaders.modules.profile.stats;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class StatHolder {

  private final Map<StatType, Number> stats;

  public StatHolder() {
    this.stats = new EnumMap<>(StatType.class);
    for (StatType type : StatType.values()) {
      stats.put(type, getDefaultValue(type));
    }
  }

  @JsonCreator
  public StatHolder(Map<String, Number> jsonStats) {
    this.stats = new EnumMap<>(StatType.class);
    for (StatType type : StatType.values()) {
      stats.put(type, getDefaultValue(type));
    }
    if (jsonStats != null) {
      for (Map.Entry<String, Number> entry : jsonStats.entrySet()) {
        try {
          StatType type = StatType.valueOf(entry.getKey());
          stats.put(type, entry.getValue());
        } catch (IllegalArgumentException ignored) {
          // Skip unknown stat types (backwards compatibility)
        }
      }
    }
  }

  private Number getDefaultValue(StatType type) {
    return switch (type.getValueType()) {
      case INT -> 0;
      case LONG -> 0L;
      case DOUBLE -> 0.0;
    };
  }

  @JsonValue
  public Map<String, Number> toJson() {
    Map<String, Number> result = new HashMap<>();
    for (Map.Entry<StatType, Number> entry : stats.entrySet()) {
      result.put(entry.getKey().name(), entry.getValue());
    }
    return result;
  }

  // Core operations

  public Number get(StatType type) {
    return stats.getOrDefault(type, getDefaultValue(type));
  }

  public int getInt(StatType type) {
    return get(type).intValue();
  }

  public long getLong(StatType type) {
    return get(type).longValue();
  }

  public double getDouble(StatType type) {
    return get(type).doubleValue();
  }

  public void set(StatType type, Number value) {
    stats.put(type, value);
  }

  public void add(StatType type, Number amount) {
    Number current = get(type);
    Number newValue =
        switch (type.getValueType()) {
          case INT -> current.intValue() + amount.intValue();
          case LONG -> current.longValue() + amount.longValue();
          case DOUBLE -> current.doubleValue() + amount.doubleValue();
        };
    stats.put(type, newValue);
  }

  public void increment(StatType type) {
    add(type, 1);
  }

  public void merge(StatHolder other) {
    for (StatType type : StatType.values()) {
      add(type, other.get(type));
    }
  }

  // Calculated stats

  public double getKDRatio() {
    int deaths = getInt(StatType.DEATHS);
    if (deaths == 0) {
      return getInt(StatType.KILLS);
    }
    return (double) getInt(StatType.KILLS) / deaths;
  }

  public double getWinRate() {
    int games = getInt(StatType.GAMES_PLAYED);
    if (games == 0) {
      return 0;
    }
    return (double) getInt(StatType.WINS) / games * 100;
  }

  public double getKillsPerGame() {
    int games = getInt(StatType.GAMES_PLAYED);
    if (games == 0) {
      return 0;
    }
    return (double) getInt(StatType.KILLS) / games;
  }

  public double getDeathsPerGame() {
    int games = getInt(StatType.GAMES_PLAYED);
    if (games == 0) {
      return 0;
    }
    return (double) getInt(StatType.DEATHS) / games;
  }

  public double getDamagePerGame() {
    int games = getInt(StatType.GAMES_PLAYED);
    if (games == 0) {
      return 0;
    }
    return getDouble(StatType.DAMAGE_DEALT) / games;
  }

  // Filtering

  public Map<StatType, Number> getByCategory(Category category) {
    Map<StatType, Number> result = new EnumMap<>(StatType.class);
    for (StatType type : StatType.getByCategory(category)) {
      result.put(type, get(type));
    }
    return result;
  }

  public Map<StatType, Number> getAll() {
    return new EnumMap<>(stats);
  }

  // Reset

  public void reset() {
    for (StatType type : StatType.values()) {
      stats.put(type, getDefaultValue(type));
    }
  }

  public void reset(StatType type) {
    stats.put(type, getDefaultValue(type));
  }
}

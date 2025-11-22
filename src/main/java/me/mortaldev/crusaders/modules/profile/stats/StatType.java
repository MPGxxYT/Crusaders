package me.mortaldev.crusaders.modules.profile.stats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import me.mortaldev.crusaders.modules.Gamemode;

public enum StatType {
  // Combat stats - all gamemodes
  KILLS("Kills", Category.COMBAT, ValueType.INT),
  DEATHS("Deaths", Category.COMBAT, ValueType.INT),
  ASSISTS("Assists", Category.COMBAT, ValueType.INT),
  DAMAGE_DEALT("Damage Dealt", Category.COMBAT, ValueType.DOUBLE),
  DAMAGE_TAKEN("Damage Taken", Category.COMBAT, ValueType.DOUBLE),

  // CTF-specific objective stats
  FLAGS_CAPTURED("Flags Captured", Category.OBJECTIVE, ValueType.INT, Gamemode.CTF),
  FLAGS_TAKEN("Flags Taken", Category.OBJECTIVE, ValueType.INT, Gamemode.CTF),
  FLAGS_RETURNED("Flags Returned", Category.OBJECTIVE, ValueType.INT, Gamemode.CTF),

  // KOTH-specific objective stats
  POINTS_CAPTURED("Points Captured", Category.OBJECTIVE, ValueType.INT, Gamemode.KOTH),
  CAPTURE_TIME("Capture Time", Category.OBJECTIVE, ValueType.LONG, Gamemode.KOTH),

  // General stats - all gamemodes
  GAMES_PLAYED("Games Played", Category.GENERAL, ValueType.INT),
  WINS("Wins", Category.GENERAL, ValueType.INT),
  LOSSES("Losses", Category.GENERAL, ValueType.INT),
  TIME_PLAYED("Time Played", Category.GENERAL, ValueType.LONG),

  // Building stats - all gamemodes
  BLOCKS_PLACED("Blocks Placed", Category.BUILDING, ValueType.INT),
  BLOCKS_BROKEN("Blocks Broken", Category.BUILDING, ValueType.INT);

  private final String displayName;
  private final Category category;
  private final ValueType valueType;
  private final Set<Gamemode> applicableGamemodes;

  StatType(String displayName, Category category, ValueType valueType, Gamemode... gamemodes) {
    this.displayName = displayName;
    this.category = category;
    this.valueType = valueType;
    if (gamemodes.length == 0) {
      this.applicableGamemodes = EnumSet.allOf(Gamemode.class);
    } else {
      this.applicableGamemodes = EnumSet.copyOf(Arrays.asList(gamemodes));
    }
  }

  public String getDisplayName() {
    return displayName;
  }

  public Category getCategory() {
    return category;
  }

  public ValueType getValueType() {
    return valueType;
  }

  public Set<Gamemode> getApplicableGamemodes() {
    return applicableGamemodes;
  }

  public boolean appliesTo(Gamemode gamemode) {
    return applicableGamemodes.contains(gamemode);
  }

  public static List<StatType> getByCategory(Category category) {
    List<StatType> result = new ArrayList<>();
    for (StatType type : values()) {
      if (type.category == category) {
        result.add(type);
      }
    }
    return result;
  }

  public static List<StatType> getForGamemode(Gamemode gamemode) {
    List<StatType> result = new ArrayList<>();
    for (StatType type : values()) {
      if (type.appliesTo(gamemode)) {
        result.add(type);
      }
    }
    return result;
  }

  public static List<StatType> getByCategoryAndGamemode(Category category, Gamemode gamemode) {
    List<StatType> result = new ArrayList<>();
    for (StatType type : values()) {
      if (type.category == category && type.appliesTo(gamemode)) {
        result.add(type);
      }
    }
    return result;
  }
}

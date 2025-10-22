package me.mortaldev.crusaders.modules.match.ctf;

import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

public enum CapturePointTypes {
  SPEED("Speed", PotionEffectType.SPEED),
  REGEN("Regen", PotionEffectType.REGENERATION),
  RESISTANCE("Resistance", PotionEffectType.RESISTANCE);

  private final String name;
  private final PotionEffectType effectType;

  CapturePointTypes(String name, PotionEffectType effectType) {
    this.name = name;
    this.effectType = effectType;
  }

  public String getName() {
    return name;
  }

  public PotionEffectType getEffectType() {
    return effectType;
  }

  public static CapturePointTypes getRandom() {
    return values()[(int) (Math.random() * values().length)];
  }

  public static CapturePointTypes getRandomWithExclusion(CapturePointTypes... excludedTypes) {
    CapturePointTypes[] allTypes = values();
    if (excludedTypes == null || excludedTypes.length == 0) {
      return getRandom();
    }

    // Create a list of available types, excluding the specified ones
    List<CapturePointTypes> availableTypes = new ArrayList<>();
    for (CapturePointTypes type : allTypes) {
      boolean isExcluded = false;
      for (CapturePointTypes excluded : excludedTypes) {
        if (type == excluded) {
          isExcluded = true;
          break;
        }
      }
      if (!isExcluded) {
        availableTypes.add(type);
      }
    }

    if (availableTypes.isEmpty()) {
      return null;
    }

    return availableTypes.get((int) (Math.random() * availableTypes.size()));
  }

}

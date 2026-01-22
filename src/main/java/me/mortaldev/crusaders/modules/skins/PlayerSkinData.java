package me.mortaldev.crusaders.modules.skins;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.gear.GearType;

public class PlayerSkinData {
  private final Set<String> ownedSkinIds;
  private final Map<GearType, String> equippedSkins;
  private final SkinRegistry skinRegistry;
  private final SkinSetRegistry skinSetRegistry;

  public PlayerSkinData() {
    this.skinRegistry = Main.getInstance().getServices().require(SkinRegistry.class);
    this.skinSetRegistry = Main.getInstance().getServices().require(SkinSetRegistry.class);
    this.ownedSkinIds = new HashSet<>(skinRegistry.getDefaultSkinIds());
    this.equippedSkins = new EnumMap<>(GearType.class);
    // Equip default skins
    for (String skinId : skinRegistry.getDefaultSkinIds()) {
      Skin skin = skinRegistry.get(skinId);
      if (skin != null) {
        this.equippedSkins.put(skin.getGearType(), skinId);
      }
    }
  }

  @JsonCreator
  public PlayerSkinData(
      @JsonProperty("ownedSkinIds") Set<String> ownedSkinIds,
      @JsonProperty("equippedSkins") Map<GearType, String> equippedSkins) {
    this.ownedSkinIds = ownedSkinIds != null ? new HashSet<>(ownedSkinIds) : new HashSet<>();
    // EnumMap constructor fails on empty maps, so we need to handle that case
    if (equippedSkins != null && !equippedSkins.isEmpty()) {
      this.equippedSkins = new EnumMap<>(equippedSkins);
    } else {
      this.equippedSkins = new EnumMap<>(GearType.class);
    }
    this.skinRegistry = Main.getInstance().getServices().require(SkinRegistry.class);
    this.skinSetRegistry = Main.getInstance().getServices().require(SkinSetRegistry.class);
  }

  public Set<String> getOwnedSkinIds() {
    return ownedSkinIds;
  }

  public Map<GearType, String> getEquippedSkins() {
    return equippedSkins;
  }

  public boolean ownsSkin(String skinId) {
    return ownedSkinIds.contains(skinId);
  }

  public void addSkin(String skinId) {
    ownedSkinIds.add(skinId);
  }

  public void removeSkin(String skinId) {
    ownedSkinIds.remove(skinId);
    // Also unequip if currently equipped
    equippedSkins.values().remove(skinId);
  }

  public String getEquippedSkin(GearType gearType) {
    return equippedSkins.get(gearType);
  }

  public void equipSkin(GearType gearType, String skinId) {
    if (skinId == null) {
      equippedSkins.remove(gearType);
    } else {
      equippedSkins.put(gearType, skinId);
    }
  }

  public void unequipSkin(GearType gearType) {
    equippedSkins.remove(gearType);
  }

  @JsonIgnore
  public List<Skin> getOwnedSkins() {
    return ownedSkinIds.stream()
        .map(skinRegistry::get)
        .filter(skin -> skin != null)
        .collect(Collectors.toList());
  }

  @JsonIgnore
  public List<Skin> getOwnedSkinsByType(GearType gearType) {
    return ownedSkinIds.stream()
        .map(skinRegistry::get)
        .filter(skin -> skin != null && skin.getGearType() == gearType)
        .collect(Collectors.toList());
  }

  @JsonIgnore
  public boolean ownsSet(String setId) {
    SkinSet set = skinSetRegistry.get(setId);
    if (set == null) {
      return false;
    }

    // Check if player owns all pieces in the set
    for (String skinId : set.getPieces().values()) {
      if (!ownsSkin(skinId)) {
        return false;
      }
    }
    return true;
  }

  @JsonIgnore
  public boolean ownsSet(SkinSet set) {
    if (set == null) {
      return false;
    }

    // Check if player owns all pieces in the set
    for (String skinId : set.getPieces().values()) {
      if (!ownsSkin(skinId)) {
        return false;
      }
    }
    return true;
  }

  @JsonIgnore
  public int getSetPieceCount(String setId) {
    SkinSet set = skinSetRegistry.get(setId);
    if (set == null) {
      return 0;
    }

    int count = 0;
    for (String skinId : set.getPieces().values()) {
      if (ownsSkin(skinId)) {
        count++;
      }
    }
    return count;
  }

  @JsonIgnore
  public int getSetPieceCount(SkinSet set) {
    if (set == null) {
      return 0;
    }

    int count = 0;
    for (String skinId : set.getPieces().values()) {
      if (ownsSkin(skinId)) {
        count++;
      }
    }
    return count;
  }

  public void equipSet(String setId) {
    SkinSet set = skinSetRegistry.get(setId);
    if (set == null || !ownsSet(set)) {
      return;
    }

    // Equip all pieces from the set
    for (Map.Entry<GearType, String> entry : set.getPieces().entrySet()) {
      equipSkin(entry.getKey(), entry.getValue());
    }
  }

  public void equipSet(SkinSet set) {
    if (set == null || !ownsSet(set)) {
      return;
    }

    // Equip all pieces from the set
    for (Map.Entry<GearType, String> entry : set.getPieces().entrySet()) {
      equipSkin(entry.getKey(), entry.getValue());
    }
  }

  @JsonIgnore
  public List<SkinSet> getOwnedSets() {
    return skinSetRegistry.getSet().stream().filter(this::ownsSet).collect(Collectors.toList());
  }

  @JsonIgnore
  public List<SkinSet> getOwnedSetsByClass(String classId) {
    return skinSetRegistry.getSet().stream()
        .filter(set -> set.getClassId().equals(classId))
        .filter(this::ownsSet)
        .collect(Collectors.toList());
  }
}

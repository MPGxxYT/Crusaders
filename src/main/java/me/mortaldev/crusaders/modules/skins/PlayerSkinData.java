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
import me.mortaldev.crusaders.modules.gear.GearType;

public class PlayerSkinData {
  private Set<String> ownedSkinIds;
  private Map<GearType, String> equippedSkins;

  public PlayerSkinData() {
    SkinRegistry registry = SkinRegistry.getInstance();
    this.ownedSkinIds = new HashSet<>(registry.getDefaultSkinIds());
    this.equippedSkins = new EnumMap<>(GearType.class);
    // Equip default skins
    for (String skinId : registry.getDefaultSkinIds()) {
      Skin skin = registry.get(skinId);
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
    SkinRegistry registry = SkinRegistry.getInstance();
    return ownedSkinIds.stream()
        .map(registry::get)
        .filter(skin -> skin != null)
        .collect(Collectors.toList());
  }

  @JsonIgnore
  public List<Skin> getOwnedSkinsByType(GearType gearType) {
    SkinRegistry registry = SkinRegistry.getInstance();
    return ownedSkinIds.stream()
        .map(registry::get)
        .filter(skin -> skin != null && skin.getGearType() == gearType)
        .collect(Collectors.toList());
  }
}

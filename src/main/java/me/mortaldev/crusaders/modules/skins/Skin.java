package me.mortaldev.crusaders.modules.skins;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.gear.GearType;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Skin implements CRUD.Identifiable {
  private final String id;
  private final String displayName;
  private final GearType gearType;
  private final String customStackId;
  private final Rarity rarity;
  private final String classId; // Null means universal (no class restriction)

  @JsonCreator
  public Skin(
      @JsonProperty("id") String id,
      @JsonProperty("displayName") String displayName,
      @JsonProperty("gearType") GearType gearType,
      @JsonProperty("customStackId") String customStackId,
      @JsonProperty("rarity") Rarity rarity,
      @JsonProperty("classId") String classId) {
    this.id = id;
    this.displayName = displayName;
    this.gearType = gearType;
    this.customStackId = customStackId;
    this.rarity = rarity == null ? Rarity.COMMON : rarity;
    this.classId = classId;
  }

  @JsonIgnore
  public Skin(
      @JsonProperty("id") String id,
      @JsonProperty("displayName") String displayName,
      @JsonProperty("gearType") GearType gearType,
      @JsonProperty("customStackId") String customStackId) {
    this.id = id;
    this.displayName = displayName;
    this.gearType = gearType;
    this.customStackId = customStackId;
    this.rarity = Rarity.COMMON;
    this.classId = null; // Universal skin
  }

  public String getId() {
    return id;
  }

  public String getDisplayName() {
    return displayName;
  }

  public GearType getGearType() {
    return gearType;
  }

  public Rarity getRarity() {
    return rarity;
  }

  public String getCustomStackId() {
    return customStackId;
  }

  public String getClassId() {
    return classId;
  }

  @JsonIgnore
  public boolean isUniversal() {
    return classId == null || classId.isEmpty();
  }

  @JsonIgnore
  public boolean isCompatibleWithClass(String targetClassId) {
    return isUniversal() || classId.equals(targetClassId);
  }
}

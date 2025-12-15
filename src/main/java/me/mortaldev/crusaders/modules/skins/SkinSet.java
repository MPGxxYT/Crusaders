package me.mortaldev.crusaders.modules.skins;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.gear.GearType;

import java.util.HashMap;
import java.util.Map;

public class SkinSet implements CRUD.Identifiable {
  private final String id;
  private final String displayName;
  private final String description;
  private final String classId;
  private final Rarity rarity;
  private final Map<GearType, String> pieces; // GearType -> skinId

  @JsonCreator
  public SkinSet(
      @JsonProperty("id") String id,
      @JsonProperty("displayName") String displayName,
      @JsonProperty("description") String description,
      @JsonProperty("classId") String classId,
      @JsonProperty("rarity") Rarity rarity,
      @JsonProperty("pieces") Map<GearType, String> pieces) {
    this.id = id;
    this.displayName = displayName;
    this.description = description;
    this.classId = classId;
    this.rarity = rarity == null ? Rarity.COMMON : rarity;
    this.pieces = pieces == null ? new HashMap<>() : pieces;
  }

  public static SkinSet create(String id, String classId, Rarity rarity) {
    return new SkinSet(id, id, "", classId, rarity, new HashMap<>());
  }

  @Override
  public String getId() {
    return id;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getDescription() {
    return description;
  }

  public String getClassId() {
    return classId;
  }

  public Rarity getRarity() {
    return rarity;
  }

  public Map<GearType, String> getPieces() {
    return pieces;
  }

  @JsonIgnore
  public String getSkinId(GearType gearType) {
    return pieces.get(gearType);
  }

  @JsonIgnore
  public void setSkinId(GearType gearType, String skinId) {
    pieces.put(gearType, skinId);
  }

  @JsonIgnore
  public boolean hasAllArmorPieces() {
    return pieces.containsKey(GearType.HELMET)
        && pieces.containsKey(GearType.CHESTPLATE)
        && pieces.containsKey(GearType.LEGGINGS)
        && pieces.containsKey(GearType.BOOTS);
  }

  @JsonIgnore
  public boolean isComplete() {
    return hasAllArmorPieces();
  }

  @JsonIgnore
  public int getPieceCount() {
    int count = 0;
    if (pieces.containsKey(GearType.HELMET)) count++;
    if (pieces.containsKey(GearType.CHESTPLATE)) count++;
    if (pieces.containsKey(GearType.LEGGINGS)) count++;
    if (pieces.containsKey(GearType.BOOTS)) count++;
    return count;
  }
}

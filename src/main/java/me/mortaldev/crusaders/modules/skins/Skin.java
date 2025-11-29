package me.mortaldev.crusaders.modules.skins;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.gear.GearType;

public class Skin implements CRUD.Identifiable {
  private final String id;
  private final String displayName;
  private final GearType gearType;
  private final String customStackId;

  @JsonCreator
  public Skin(
      @JsonProperty("id") String id,
      @JsonProperty("displayName") String displayName,
      @JsonProperty("gearType") GearType gearType,
      @JsonProperty("customStackId") String customStackId) {
    this.id = id;
    this.displayName = displayName;
    this.gearType = gearType;
    this.customStackId = customStackId;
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

  public String getCustomStackId() {
    return customStackId;
  }
}

package me.mortaldev.crusaders.modules.classes.trait;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import me.mortaldev.crusaders.modules.classes.abilities.Medkit;
import me.mortaldev.crusaders.modules.classes.abilities.WraithWater;
import me.mortaldev.crusaders.modules.classes.passives.LowHealthSharpness;
import me.mortaldev.crusaders.modules.classes.passives.SpeedTwo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
  @JsonSubTypes.Type(value = Medkit.class, name = "medkit"),
  @JsonSubTypes.Type(value = SpeedTwo.class, name = "speed_two"),
  @JsonSubTypes.Type(value = LowHealthSharpness.class, name = "low_health_sharpness"),
  @JsonSubTypes.Type(value = WraithWater.class, name = "wraith_water")
})
public abstract class Trait {
  private String name;
  private String description;

  @JsonCreator
  public Trait() {}

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}

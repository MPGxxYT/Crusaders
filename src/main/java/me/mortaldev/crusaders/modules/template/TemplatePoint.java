package me.mortaldev.crusaders.modules.template;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.bukkit.Location;

public class TemplatePoint {
  private final String id;
  private Location location;

  @JsonCreator
  public TemplatePoint(@JsonProperty("id") String id) {
    this.id = id;
  }

  public String getId() {
    return id;
  }

  public Location getLocation() {
    return location;
  }

  public void setLocation(Location location) {
    this.location = location;
  }
}

package me.mortaldev.crusaders.modules.template;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import org.bukkit.Location;

/**
 * Represents a named point within a template.
 *
 * <p>Equality is based solely on the ID, allowing TemplatePoints to work correctly
 * in HashSet and HashMap collections.
 */
public class TemplatePoint {
  private final String id;
  private Location location;

  @JsonCreator
  public TemplatePoint(@JsonProperty("id") String id) {
    if (id == null || id.isEmpty()) {
      throw new IllegalArgumentException("TemplatePoint ID cannot be null or empty");
    }
    this.id = id;
  }

  /**
   * Creates a deep copy of this TemplatePoint.
   *
   * @return A new TemplatePoint with the same ID and a cloned location
   */
  public TemplatePoint copy() {
    TemplatePoint copy = new TemplatePoint(this.id);
    if (this.location != null) {
      copy.location = this.location.clone();
    }
    return copy;
  }

  public String getId() {
    return id;
  }

  /**
   * Returns a defensive copy of the location to prevent external modification.
   *
   * @return A clone of the location, or null if not set
   */
  public Location getLocation() {
    return location != null ? location.clone() : null;
  }

  public void setLocation(Location location) {
    this.location = location != null ? location.clone() : null;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    TemplatePoint that = (TemplatePoint) o;
    return id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id);
  }
}

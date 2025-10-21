package me.mortaldev.crusaders.modules.template;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Represents a template containing named points for game setup.
 *
 * <p>Performance: Uses HashMap cache for O(1) point lookups by ID.
 */
public class Template implements CRUD.Identifiable {
  private final String id;
  private final HashSet<TemplatePoint> points;
  private final Map<String, TemplatePoint> pointCache = new HashMap<>();
  private boolean premade;

  @JsonCreator
  public Template(
      @JsonProperty("id") String id, @JsonProperty("points") HashSet<TemplatePoint> points) {
    this.id = id;
    this.points = points;
    rebuildCache();
  }

  public static Template create(String id) {
    Template template = new Template(id, new HashSet<>());
    template.setPremade(false);
    return template;
  }

  /**
   * Deep copies all points from another template.
   * Creates new TemplatePoint instances to prevent shared references.
   *
   * @param template The template to copy points from
   */
  public void copyPoints(Template template) {
    this.points.clear();
    for (TemplatePoint point : template.points) {
      this.points.add(point.copy());
    }
    rebuildCache();
  }

  /** Rebuilds the point cache for efficient lookups. */
  private void rebuildCache() {
    pointCache.clear();
    for (TemplatePoint point : points) {
      pointCache.put(point.getId().toLowerCase(), point);
    }
  }

  public boolean allPointsValid() {
    return points.stream().noneMatch(point -> point.getLocation() == null);
  }

  public boolean getPremade() {
    return premade;
  }

  public void setPremade(boolean premade) {
    this.premade = premade;
  }

  /**
   * Gets a point by ID with a specific world set.
   * Creates a NEW TemplatePoint with the world applied - does NOT mutate the original.
   *
   * @param id The point ID (case-insensitive)
   * @param world The world to apply to the location
   * @return A new TemplatePoint with the world set, or null if point not found
   */
  public TemplatePoint getPointWithWorld(String id, World world) {
    TemplatePoint original = getPoint(id);
    if (original == null) {
      return null;
    }
    Location originalLocation = original.getLocation();
    if (originalLocation == null) {
      return original;
    }
    TemplatePoint copy = new TemplatePoint(original.getId());
    Location newLocation = originalLocation.clone();
    newLocation.setWorld(world);
    copy.setLocation(newLocation);
    return copy;
  }

  /**
   * Gets a point by ID using O(1) cache lookup.
   *
   * @param id The point ID (case-insensitive)
   * @return The TemplatePoint, or null if not found
   */
  public TemplatePoint getPoint(String id) {
    if (id == null) {
      return null;
    }
    TemplatePoint point = pointCache.get(id.toLowerCase());
    if (point == null) {
      Main.warn("No point found with id " + id + " in template: " + this.getId());
    }
    return point;
  }

  /**
   * Returns an unmodifiable view of the points to preserve encapsulation.
   *
   * @return An unmodifiable set of template points
   */
  public Set<TemplatePoint> getPoints() {
    return Collections.unmodifiableSet(points);
  }

  public void addPoint(TemplatePoint point) {
    if (point == null) {
      return;
    }
    points.add(point);
    pointCache.put(point.getId().toLowerCase(), point);
  }

  public void addPoint(String id) {
    if (id == null || id.isEmpty()) {
      return;
    }
    TemplatePoint point = new TemplatePoint(id);
    addPoint(point);
  }

  public void removePoint(TemplatePoint point) {
    if (point == null) {
      return;
    }
    points.remove(point);
    pointCache.remove(point.getId().toLowerCase());
  }

  public void removePoint(String id) {
    if (id == null) {
      return;
    }
    TemplatePoint point = pointCache.get(id.toLowerCase());
    if (point != null) {
      removePoint(point);
    }
  }

  public void setPointLocation(String id, Location location) {
    TemplatePoint point = getPoint(id);
    if (point != null) {
      point.setLocation(location);
    }
  }

  @Override
  public String getId() {
    return id;
  }
}

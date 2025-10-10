package me.mortaldev.crusaders.modules.template;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashSet;
import java.util.Optional;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import org.bukkit.Location;
import org.bukkit.World;

public class Template implements CRUD.Identifiable {
  private final String id;
  private final HashSet<TemplatePoint> points;
  private Boolean premade;

  @JsonCreator
  public Template(
      @JsonProperty("id") String id, @JsonProperty("points") HashSet<TemplatePoint> points) {
    this.id = id;
    this.points = points;
  }

  public static Template create(String id) {
    Template template = new Template(id, new HashSet<>());
    template.setPremade(false);
    return template;
  }

  public void copyPoints(Template template) {
    this.points.clear();
    this.points.addAll(template.getPoints());
  }

  public Boolean allPointsValid() {
    Optional<TemplatePoint> first =
        points.stream().filter(point -> point.getLocation() == null).findFirst();
    return first.isEmpty();
  }

  public Boolean getPremade() {
    return premade;
  }

  public void setPremade(Boolean premade) {
    this.premade = premade;
  }

  public TemplatePoint getPoint(String id, World world) {
    TemplatePoint templatePoint =
        points.stream()
            .filter(point -> point.getId().equalsIgnoreCase(id))
            .findFirst()
            .orElse(null);
    if (templatePoint == null) {
      Main.warn("No point found with id " + id + " in template: " + this.getId());
      return null;
    }
    Location newLocation = templatePoint.getLocation().clone();
    newLocation.setWorld(world);
    templatePoint.setLocation(newLocation);
    return templatePoint;
  }

  public TemplatePoint getPoint(String id) {
    TemplatePoint templatePoint =
        points.stream()
            .filter(point -> point.getId().equalsIgnoreCase(id))
            .findFirst()
            .orElse(null);
    if (templatePoint == null) {
      Main.warn("No point found with id " + id + " in template: " + this.getId());
      return null;
    }
    return templatePoint;
  }

  public HashSet<TemplatePoint> getPoints() {
    return points;
  }

  public void addPoint(TemplatePoint point) {
    points.add(point);
  }

  public void addPoint(String id) {
    points.add(new TemplatePoint(id));
  }

  public void removePoint(TemplatePoint point) {
    points.remove(point);
  }

  public void removePoint(String id) {
    points.removeIf(point -> point.getId().equals(id));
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

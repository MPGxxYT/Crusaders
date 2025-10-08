package me.mortaldev.crusaders.modules.template;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashSet;

public class Template implements CRUD.Identifiable {
  private final String id;
  private final HashSet<TemplatePoint> points;

  public Template(String id, HashSet<TemplatePoint> points) {
    this.id = id;
    this.points = points;
  }

  public TemplatePoint getPoint(String id, World world) {
    TemplatePoint templatePoint = points.stream().filter(point -> point.getId().equals(id)).findFirst().orElse(null);
    if (templatePoint == null) {
      Main.warn("No point found with id " + id + " in template: " + this.getId());
      return null;
    }
    templatePoint.getLocation().setWorld(world);
    return templatePoint;
  }

  public TemplatePoint getPoint(String id) {
    TemplatePoint templatePoint = points.stream().filter(point -> point.getId().equals(id)).findFirst().orElse(null);
    if (templatePoint == null) {
      Main.warn("No point found with id " + id + " in template: " + this.getId());
      return null;
    }
    return templatePoint;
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

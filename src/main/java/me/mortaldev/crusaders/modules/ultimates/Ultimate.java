package me.mortaldev.crusaders.modules.ultimates;

import org.bukkit.Material;
import org.bukkit.event.player.PlayerInteractEvent;

public abstract class Ultimate {
  private String id;
  private String name;
  private String description;
  private Material icon;

  protected Ultimate(String id, String name, String description, Material icon) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.icon = icon;
  }

  public abstract void execute(PlayerInteractEvent event);

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public Material getIcon() {
    return icon;
  }
}

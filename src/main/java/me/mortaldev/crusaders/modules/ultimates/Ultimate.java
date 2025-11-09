package me.mortaldev.crusaders.modules.ultimates;

import org.bukkit.Material;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public abstract class Ultimate {
  private String id;
  private String name;
  private String description;
  private Material icon;
  private ItemStack iconStack;

  protected Ultimate(String id, String name, String description, Material icon) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.icon = icon;
    this.iconStack = ItemStack.of(icon);
  }

  protected Ultimate(String id, String name, String description, ItemStack iconStack) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.icon = iconStack.getType();
    this.iconStack = iconStack;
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

  public ItemStack getIconStack() {
    return iconStack.clone();
  }
}

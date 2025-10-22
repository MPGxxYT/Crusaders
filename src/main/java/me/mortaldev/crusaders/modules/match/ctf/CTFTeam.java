package me.mortaldev.crusaders.modules.match.ctf;

import org.bukkit.Color;
import org.bukkit.Material;

public enum CTFTeam {
  RED("Red", Color.RED, "&c", Material.RED_DYE, Material.RED_CONCRETE),
  BLUE("Blue", Color.BLUE, "&9", Material.BLUE_DYE, Material.BLUE_CONCRETE);

  private final String name;
  private final Color color;
  private final String colorCode;
  private final Material itemMaterial;
  private final Material blockMaterial;

  CTFTeam(
      String name, Color color, String colorCode, Material itemMaterial, Material blockMaterial) {
    this.name = name;
    this.color = color;
    this.colorCode = colorCode;
    this.itemMaterial = itemMaterial;
    this.blockMaterial = blockMaterial;
  }

  public String getName() {
    return name;
  }

  public Color getColor() {
    return color;
  }

  public String getColorCode() {
    return colorCode;
  }

  public Material getItemMaterial() {
    return itemMaterial;
  }

  public Material getBlockMaterial() {
    return blockMaterial;
  }
}

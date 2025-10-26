package me.mortaldev.crusaders.modules.match.ctf;

import org.bukkit.Color;
import org.bukkit.Material;

public enum CTFTeam {
  RED("Red", Color.RED, "&c", Material.RED_DYE, Material.RED_CONCRETE, Material.RED_BANNER),
  BLUE("Blue", Color.BLUE, "&9", Material.BLUE_DYE, Material.BLUE_CONCRETE, Material.BLUE_BANNER);

  private final String name;
  private final Color color;
  private final String colorCode;
  private final Material itemMaterial;
  private final Material blockMaterial;
  private final Material flagMaterial;

  CTFTeam(
      String name, Color color, String colorCode, Material itemMaterial, Material blockMaterial, Material flagMaterial) {
    this.name = name;
    this.color = color;
    this.colorCode = colorCode;
    this.itemMaterial = itemMaterial;
    this.blockMaterial = blockMaterial;
    this.flagMaterial = flagMaterial;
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

  public Material getFlagMaterial() {
    return flagMaterial;
  }
}

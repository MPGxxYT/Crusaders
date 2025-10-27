package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.modules.match.components.FlagComponent;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Material;

/**
 * CTF team enum with all team-specific data.
 * Implements component interfaces to work with TeamComponent and FlagComponent.
 */
public enum CTFTeam implements TeamComponent.ITeamData, FlagComponent.IFlagTeamData {
  RED(
      "Red",
      Color.RED,
      "&c",
      NamedTextColor.RED,
      Material.RED_DYE,
      Material.RED_CONCRETE,
      Material.RED_BANNER),
  BLUE(
      "Blue",
      Color.BLUE,
      "&9",
      NamedTextColor.BLUE,
      Material.BLUE_DYE,
      Material.BLUE_CONCRETE,
      Material.BLUE_BANNER);

  private final String name;
  private final Color color;
  private final String colorCode;
  private final NamedTextColor namedTextColor;
  private final Material itemMaterial;
  private final Material blockMaterial;
  private final Material flagMaterial;

  CTFTeam(
      String name,
      Color color,
      String colorCode,
      NamedTextColor namedTextColor,
      Material itemMaterial,
      Material blockMaterial,
      Material flagMaterial) {
    this.name = name;
    this.color = color;
    this.colorCode = colorCode;
    this.namedTextColor = namedTextColor;
    this.itemMaterial = itemMaterial;
    this.blockMaterial = blockMaterial;
    this.flagMaterial = flagMaterial;
  }

  // ========== Basic Getters ==========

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

  // ========== TeamComponent.ITeamData Implementation ==========

  @Override
  public Component getPrefix() {
    return TextUtil.format(colorCode + "&l" + name.toUpperCase() + colorCode + " ");
  }

  @Override
  public NamedTextColor getNamedTextColor() {
    return namedTextColor;
  }

  // ========== FlagComponent.IFlagTeamData Implementation ==========

  @Override
  public String getFlagReturnMessage() {
    return colorCode + "&l" + name + " Flag&f has been &2&lRETURNED&f.";
  }
}

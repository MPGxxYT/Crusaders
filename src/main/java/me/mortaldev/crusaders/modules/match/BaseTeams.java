package me.mortaldev.crusaders.modules.match;

import me.mortaldev.crusaders.configs.components.wrappers.TeamComponentWrapper;
import me.mortaldev.crusaders.modules.match.components.flag.FlagComponent;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;

/**
 * CTF team enum with all team-specific data. Implements component interfaces to work with
 * TeamComponent and FlagComponent.
 */
public enum BaseTeams implements TeamComponent.ITeamData, FlagComponent.IFlagTeamData {
  RED(
      "red",
      TeamComponentWrapper.Red.displayName(),
      Color.RED,
      TeamComponentWrapper.Red.colorCode(),
      NamedTextColor.RED,
      Material.RED_DYE,
      TeamComponentWrapper.Red.blockMaterial(),
      TeamComponentWrapper.Red.flagMaterial(),
      Particle.FLAME),
  BLUE(
      "blue",
      TeamComponentWrapper.Blue.displayName(),
      Color.BLUE,
      TeamComponentWrapper.Blue.colorCode(),
      NamedTextColor.BLUE,
      Material.BLUE_DYE,
      TeamComponentWrapper.Blue.blockMaterial(),
      TeamComponentWrapper.Blue.flagMaterial(),
      Particle.SOUL_FIRE_FLAME);

  private final String id;
  private final String displayName;
  private final Color color;
  private final String colorCode;
  private final NamedTextColor namedTextColor;
  private final Material itemMaterial;
  private final Material blockMaterial;
  private final Material flagMaterial;
  private final Particle particleType;

  BaseTeams(
      String id,
      String displayName,
      Color color,
      String colorCode,
      NamedTextColor namedTextColor,
      Material itemMaterial,
      Material blockMaterial,
      Material flagMaterial,
      Particle particleType) {
    this.id = id;
    this.displayName = displayName;
    this.color = color;
    this.colorCode = colorCode;
    this.namedTextColor = namedTextColor;
    this.itemMaterial = itemMaterial;
    this.blockMaterial = blockMaterial;
    this.flagMaterial = flagMaterial;
    this.particleType = particleType;
  }

  // ========== Basic Getters ==========

  @Override
  public String getDisplayName() {
    return displayName;
  }

  public Color getColor() {
    return color;
  }

  @Override
  public Particle getParticleType() {
    return particleType;
  }

  @Override
  public String getColorCode() {
    return colorCode;
  }

  public Material getItemMaterial() {
    return itemMaterial;
  }

  @Override
  public String getId() {
    return id;
  }

  @Override
  public Material getBlockMaterial() {
    return blockMaterial;
  }

  public Material getFlagMaterial() {
    return flagMaterial;
  }

  // ========== TeamComponent.ITeamData Implementation ==========

  @Override
  public Component getPrefix() {
    return TextUtil.format(colorCode + "&l" + displayName.toUpperCase() + colorCode + " ");
  }

  @Override
  public NamedTextColor getNamedTextColor() {
    return namedTextColor;
  }

  // ========== FlagComponent.IFlagTeamData Implementation ==========

  @Override
  public String getFlagReturnMessage() {
    return colorCode + "&l" + displayName + " Flag&f has been &2&lRETURNED&f.";
  }
}

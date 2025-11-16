package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.configs.components.TeamComponentConfig;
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
public enum CTFTeam implements TeamComponent.ITeamData, FlagComponent.IFlagTeamData {
  RED(
      TeamComponentConfig.getInstance().getRedTeamDisplayName(),
      Color.RED,
      TeamComponentConfig.getInstance().getRedTeamColorCode(),
      NamedTextColor.RED,
      Material.RED_DYE,
      TeamComponentConfig.getInstance().getRedTeamBlockMaterial(),
      TeamComponentConfig.getInstance().getRedTeamFlagMaterial(),
      Particle.FLAME),
  BLUE(
      TeamComponentConfig.getInstance().getBlueTeamDisplayName(),
      Color.BLUE,
      TeamComponentConfig.getInstance().getBlueTeamColorCode(),
      NamedTextColor.BLUE,
      Material.BLUE_DYE,
      TeamComponentConfig.getInstance().getBlueTeamBlockMaterial(),
      TeamComponentConfig.getInstance().getBlueTeamFlagMaterial(),
      Particle.SOUL_FIRE_FLAME);

  private final String displayName;
  private final Color color;
  private final String colorCode;
  private final NamedTextColor namedTextColor;
  private final Material itemMaterial;
  private final Material blockMaterial;
  private final Material flagMaterial;
  private final Particle particleType;

  CTFTeam(
      String displayName,
      Color color,
      String colorCode,
      NamedTextColor namedTextColor,
      Material itemMaterial,
      Material blockMaterial,
      Material flagMaterial,
      Particle particleType) {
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

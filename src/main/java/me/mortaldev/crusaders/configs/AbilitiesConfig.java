package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.containers.abilities.KeraunosConfigContainer;
import me.mortaldev.crusaders.configs.containers.abilities.MedkitConfigContainer;
import me.mortaldev.crusaders.configs.containers.abilities.WraithWaterConfigContainer;
import org.bukkit.plugin.java.JavaPlugin;

public class AbilitiesConfig extends AbstractConfig {

  // ========== Config Containers ==========
  @ConfigContainer("medkit")
  private MedkitConfigContainer medkit;

  @ConfigContainer("wraith-water")
  private WraithWaterConfigContainer wraithWater;

  @ConfigContainer("keraunos")
  private KeraunosConfigContainer keraunos;

  // Singleton
  private static class Singleton {
    private static final AbilitiesConfig INSTANCE = new AbilitiesConfig();
  }

  public static AbilitiesConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private AbilitiesConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "abilities";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Automatically load all @ConfigContainer annotated fields
    loadAllContainers();
  }

  // ========== Container Getters ==========

  public MedkitConfigContainer getMedkit() {
    return medkit;
  }

  public WraithWaterConfigContainer getWraithWater() {
    return wraithWater;
  }

  public KeraunosConfigContainer getKeraunos() {
    return keraunos;
  }

  // ========== Legacy Getters (for backwards compatibility) ==========
  // These delegate to the containers but maintain the old API

  // Keraunos
  public int getKeraunosCooldown() {
    return keraunos.getCooldown();
  }

  public double getKeraunosRadius() {
    return keraunos.getRadius();
  }

  public double getKeraunosHorizontalStrength() {
    return keraunos.getHorizontalStrength();
  }

  public double getKeraunosVerticalStrength() {
    return keraunos.getVerticalStrength();
  }

  // Medkit
  public int getMedkitTargetRange() {
    return medkit.getTargetRange();
  }

  public int getMedkitCooldown() {
    return medkit.getCooldown();
  }

  public int getMedkitTotalCharges() {
    return medkit.getTotalCharges();
  }

  // Wraith Water
  public int getWraithWaterDuration() {
    return wraithWater.getDuration();
  }
}

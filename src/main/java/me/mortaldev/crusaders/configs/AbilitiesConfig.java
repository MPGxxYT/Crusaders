package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class AbilitiesConfig extends AbstractConfig {

  // MEDKIT
  private ConfigValue<Integer> medkitTargetRange = new ConfigValue<>("medkit.target-range", Integer.class, 10).setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> medkitCooldown = new ConfigValue<>("medkit.cooldown", Integer.class, 20).setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> medkitTotalCharges = new ConfigValue<>("medkit.total-charges", Integer.class, 3).setValidator(ConfigValidator.min(0));

  // WRAITH WATER
  private ConfigValue<Integer> wraithWaterDuration = new ConfigValue<>("wraith-water.duration", Integer.class, 7).setValidator(ConfigValidator.min(0));

  // KERAUNOS
  private ConfigValue<Integer> keraunosCooldown = new ConfigValue<>("keraunos.cooldown", Integer.class, 10).setValidator(ConfigValidator.min(0));
  private ConfigValue<Double> keraunosRadius = new ConfigValue<>("keraunos.radius", Double.class, 3.0).setValidator(ConfigValidator.min(0.0));
  private ConfigValue<Double> keraunosHorizontalStrength = new ConfigValue<>("keraunos.horizontal-strength", Double.class, 0.8).setValidator(ConfigValidator.min(0.0));
  private ConfigValue<Double> keraunosVerticalStrength = new ConfigValue<>("keraunos.vertical-strength", Double.class, 1.0).setValidator(ConfigValidator.min(0.0));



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

  public void loadMedkit() {
    medkitTargetRange = getConfigValue(medkitTargetRange);
    medkitCooldown = getConfigValue(medkitCooldown);
    medkitTotalCharges = getConfigValue(medkitTotalCharges);
  }

  public void loadKeraunos() {
    keraunosCooldown = getConfigValue(keraunosCooldown);
    keraunosRadius = getConfigValue(keraunosRadius);
    keraunosHorizontalStrength = getConfigValue(keraunosHorizontalStrength);
    keraunosVerticalStrength = getConfigValue(keraunosVerticalStrength);
  }

  public void loadWraithWater() {
    wraithWaterDuration = getConfigValue(wraithWaterDuration);
  }

  @Override
  public void loadData() {
    loadMedkit();
    loadWraithWater();
    loadKeraunos();
  }

  public int getKeraunosCooldown() {
    return keraunosCooldown.getValue();
  }

  public double getKeraunosRadius() {
    return keraunosRadius.getValue();
  }

  public double getKeraunosHorizontalStrength() {
    return keraunosHorizontalStrength.getValue();
  }

  public double getKeraunosVerticalStrength() {
    return keraunosVerticalStrength.getValue();
  }

  public int getMedkitTargetRange() {
    return medkitTargetRange.getValue();
  }

  public int getMedkitCooldown() {
    return medkitCooldown.getValue();
  }

  public int getMedkitTotalCharges() {
    return medkitTotalCharges.getValue();
  }

  public int getWraithWaterDuration() {
    return wraithWaterDuration.getValue();
  }
}

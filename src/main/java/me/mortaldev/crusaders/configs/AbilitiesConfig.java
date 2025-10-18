package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class AbilitiesConfig extends AbstractConfig {


  // MEDKIT
  private ConfigValue<Integer> medkitTargetRange = new ConfigValue<>("medkit.target-range", 10);
  private ConfigValue<Integer> medkitCooldown = new ConfigValue<>("medkit.cooldown", 20);
  private ConfigValue<Integer> medkitTotalCharges = new ConfigValue<>("medkit.total-charges", 3);

  // WRAITH WATER
  private ConfigValue<Integer> wraithWaterDuration = new ConfigValue<>("wraith-water.duration", 5);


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

  public void loadMedkit(){
    medkitTargetRange = getConfigValue(medkitTargetRange);
    medkitCooldown = getConfigValue(medkitCooldown);
    medkitTotalCharges = getConfigValue(medkitTotalCharges);
  }

  public void loadWraithWater(){
    wraithWaterDuration = getConfigValue(wraithWaterDuration);
  }

  @Override
  public void loadData() {
    loadMedkit();
    loadWraithWater();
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

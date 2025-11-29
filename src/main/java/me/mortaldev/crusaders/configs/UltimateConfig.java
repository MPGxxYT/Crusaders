package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.containers.ultimate.AntiGravityConfigContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.BerserkerConfigContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.CurseOfBurdenConfigContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.GuardiansBlessingConfigContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.TailwindConfigContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.ZeusWrathConfigContainer;
import org.bukkit.plugin.java.JavaPlugin;

public class UltimateConfig extends AbstractConfig {

  private static class Singleton {
    private static final UltimateConfig INSTANCE = new UltimateConfig();
  }

  public static UltimateConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private UltimateConfig() {}

  @ConfigContainer("anti-grav")
  private AntiGravityConfigContainer antiGravity;

  @ConfigContainer("berserker")
  private BerserkerConfigContainer berserker;

  @ConfigContainer("curse-of-burden")
  private CurseOfBurdenConfigContainer curseOfBurden;

  @ConfigContainer("guardians-blessing")
  private GuardiansBlessingConfigContainer guardiansBlessing;

  @ConfigContainer("tailwind")
  private TailwindConfigContainer tailwind;

  @ConfigContainer("zeus-wrath")
  private ZeusWrathConfigContainer zeusWrath;

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "ultimates";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Set file header
    setFileHeader(
        "====================================================================\n"
            + "                          Ultimate Abilities Configuration\n"
            + "====================================================================\n"
            + "Configure settings for all ultimate abilities in the game.\n"
            + "====================================================================");

    loadAllContainers();
  }

  public AntiGravityConfigContainer getAntiGravity() {
    return antiGravity;
  }

  public BerserkerConfigContainer getBerserker() {
    return berserker;
  }

  public CurseOfBurdenConfigContainer getCurseOfBurden() {
    return curseOfBurden;
  }

  public ZeusWrathConfigContainer getZeusWrath() {
    return zeusWrath;
  }

  public TailwindConfigContainer getTailwind() {
    return tailwind;
  }

  public GuardiansBlessingConfigContainer getGuardiansBlessing() {
    return guardiansBlessing;
  }
}

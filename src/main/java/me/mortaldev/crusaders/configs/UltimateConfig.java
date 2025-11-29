package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.containers.ultimate.AntiGravityContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.BerserkerContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.CurseOfBurdenContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.GuardiansBlessingContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.TailwindContainer;
import me.mortaldev.crusaders.configs.containers.ultimate.ZeusWrathContainer;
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
  private AntiGravityContainer antiGravity;

  @ConfigContainer("berserker")
  private BerserkerContainer berserker;

  @ConfigContainer("curse-of-burden")
  private CurseOfBurdenContainer curseOfBurden;

  @ConfigContainer("guardians-blessing")
  private GuardiansBlessingContainer guardiansBlessing;

  @ConfigContainer("tailwind")
  private TailwindContainer tailwind;

  @ConfigContainer("zeus-wrath")
  private ZeusWrathContainer zeusWrath;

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

  public AntiGravityContainer getAntiGravity() {
    return antiGravity;
  }

  public BerserkerContainer getBerserker() {
    return berserker;
  }

  public CurseOfBurdenContainer getCurseOfBurden() {
    return curseOfBurden;
  }

  public ZeusWrathContainer getZeusWrath() {
    return zeusWrath;
  }

  public TailwindContainer getTailwind() {
    return tailwind;
  }

  public GuardiansBlessingContainer getGuardiansBlessing() {
    return guardiansBlessing;
  }
}

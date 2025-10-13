package me.mortaldev.crusaders.modules.classes;

import me.mortaldev.crusaders.modules.classes.abilities.WraithWater;
import me.mortaldev.crusaders.modules.classes.passives.SpeedTwo;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;

public class DefaultClassesHolder {

  private static class Singleton {
    private static final DefaultClassesHolder INSTANCE = new DefaultClassesHolder();
  }

  public static DefaultClassesHolder getInstance() {
    return Singleton.INSTANCE;
  }

  private final Set<Classes> classes = new HashSet<>();

  private DefaultClassesHolder() {
    classes.add(getSpeedster());
  }

  public Classes getSpeedster() {
    Classes speedster = Classes.create("speedster");
    speedster.setName("Speedster");
    speedster.setDescription("The quickest kit for the impatient.");
    speedster.addLoadoutItem(new LoadoutItem(new ItemStack(Material.STONE_SWORD)));
    speedster.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_CHESTPLATE)));
    speedster.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_LEGGINGS)));
    speedster.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_BOOTS)));
    speedster.addLoadoutItem(new LoadoutItem(new ItemStack(Material.WOODEN_PICKAXE)));
    SpeedTwo speedTwo = SpeedTwo.getInstance();
    speedTwo.setName("Lightfoot");
    speedTwo.setDescription("Speed II");
    speedster.addPassive(speedTwo);
    WraithWater wraithWater = WraithWater.getInstance();
    wraithWater.setName("Wraith Water");
    wraithWater.setDescription(
        "&fApplies &e5s&f of&e&l \uD83D\uDCA0&e Invulnerability&f when consumed.");
    speedster.addAbility(wraithWater);
    return speedster;
  }

  public Set<Classes> getClasses() {
    return classes;
  }
}

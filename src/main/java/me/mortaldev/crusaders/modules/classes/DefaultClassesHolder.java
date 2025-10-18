package me.mortaldev.crusaders.modules.classes;

import java.util.HashSet;
import java.util.Set;
import me.mortaldev.crusaders.modules.classes.abilities.Medkit;
import me.mortaldev.crusaders.modules.classes.abilities.WraithWater;
import me.mortaldev.crusaders.modules.classes.passives.SpeedTwo;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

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
    classes.add(getMedic());
  }

  public Classes getMedic() {
    Classes classes = Classes.create("medic");
    classes.setName("Medic");
    classes.setDescription("I'm scared of apples...");
    classes.setIcon(Material.APPLE);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.STONE_SWORD)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_HELMET)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_CHESTPLATE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_LEGGINGS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_BOOTS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.WOODEN_PICKAXE)));
    Medkit medkit = Medkit.getInstance();
    medkit.setName("Medkit");
    medkit.setDescription("&fHeal yourself and your teammates. (3 charges)");
    classes.addAbility(medkit);
    return classes;
  }

  public Classes getSpeedster() {
    Classes speedster = Classes.create("speedster");
    speedster.setName("Speedster");
    speedster.setDescription("The quickest kit for the impatient.");
    speedster.setIcon(Material.FEATHER);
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

package me.mortaldev.crusaders.modules.classes;

import java.util.HashSet;
import java.util.Set;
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
    classes.add(getArcher());
    classes.add(getTank());
    classes.add(getSwordsman());
    classes.add(getBuilder());
    classes.add(getMiner());
  }

  public Classes getMiner() {
    Classes classes = Classes.create("miner");
    classes.setName("Miner");
    classes.setDescription("Break it faster than they can build.");
    classes.setIcon(Material.WOODEN_PICKAXE);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.IRON_PICKAXE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.STONE_SWORD)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.IRON_HELMET)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_CHESTPLATE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_LEGGINGS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.IRON_BOOTS)));
    classes.addPassive("scavenge");
    return classes;
  }

  public Classes getBuilder() {
    Classes classes = Classes.create("builder");
    classes.setName("Builder");
    classes.setDescription("Stick a wall in their face, that'll show em!");
    classes.setIcon(Material.BRICK);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.STONE_PICKAXE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.STONE_SWORD)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_HELMET)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.GOLDEN_CHESTPLATE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_LEGGINGS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_BOOTS)));
    classes.addAbility("garrison");
    return classes;
  }

  public Classes getSwordsman() {
    Classes classes = Classes.create("swordsman");
    classes.setName("Swordsman");
    classes.setDescription("Only strong when you need to be.");
    classes.setIcon(Material.IRON_SWORD);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.WOODEN_PICKAXE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.IRON_SWORD)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_HELMET)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_CHESTPLATE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_LEGGINGS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_BOOTS)));
    classes.addPassive("unbroken");
    return classes;
  }

  public Classes getTank() {
    Classes classes = Classes.create("tank");
    classes.setName("Tank");
    classes.setDescription("Take all the hits then hit them harder!");
    classes.setIcon(Material.DIAMOND_CHESTPLATE);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.WOODEN_PICKAXE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_HELMET)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.IRON_CHESTPLATE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_LEGGINGS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.IRON_BOOTS)));
    classes.addAbility("keraunos");
    return classes;
  }

  public Classes getArcher() {
    Classes classes = Classes.create("archer");
    classes.setName("Archer");
    classes.setDescription("Hit your enemies where they can't hit you.");
    classes.setIcon(Material.BOW);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.WOODEN_SWORD)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.WOODEN_PICKAXE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_HELMET)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_CHESTPLATE)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.CHAINMAIL_LEGGINGS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.LEATHER_BOOTS)));
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.ARROW, 32)));
    classes.addPassive("soul_quiver");
    classes.addAbility("pyres_bow");
    return classes;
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
    classes.addAbility("medkit");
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
    speedster.addPassive("speed_two");
    speedster.addAbility("wraith_water");
    return speedster;
  }

  public Set<Classes> getClasses() {
    return classes;
  }
}

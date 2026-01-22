package me.mortaldev.crusaders.modules.classes;

import java.util.HashSet;
import java.util.Set;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.gear.GearTypeSelectMenu;
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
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
    classes.add(getBarbarian());
    classes.add(getCrusader());
    classes.add(getDemolitionist());
    classes.add(getNetCaster());
  }

  public void addDefaultGear(Classes classes) {
    Set<GearType> defaultGear =
        Set.of(
            GearType.PICKAXE,
            GearType.SWORD,
            GearType.HELMET,
            GearType.CHESTPLATE,
            GearType.LEGGINGS,
            GearType.BOOTS);
    defaultGear.forEach(gearType -> classes.addGearSlot(generateGearSlot(gearType, classes)));
  }

  private GearSlot generateGearSlot(GearType gearType, Classes classes) {
    String classID = classes.getId();
    String gearTypeID = gearType.getDisplayName().toLowerCase().replaceAll(" ", "_");
    //    String defaultSkinID =
    //        "skin_default_" + gearTypeID + "_" + classID; // example default_pickaxe_archer
    String defaultSkinID = "skin_default_" + gearTypeID; // default_pickaxe
    String gearID = Main.getInstance().getServices().gearBuilder().generateUniqueId(gearType, classes);
    GearSlot gearSlot = GearSlot.create(gearID, gearType);
    gearSlot.setDefaultSkinId(defaultSkinID);
    return gearSlot;
  }

  public Classes getNetCaster() {
    Classes classes = Classes.create("net-caster");
    classes.setName("Net-Caster");
    classes.setDescription("Web up your enemies.");
    classes.setIcon(Material.COBWEB);
    classes.addGearSlot(generateGearSlot(GearType.BOOTS, classes));
    classes.addGearSlot(generateGearSlot(GearType.LEGGINGS, classes));
    classes.addGearSlot(generateGearSlot(GearType.TRIDENT, classes));
    classes.addGearSlot(generateGearSlot(GearType.PICKAXE, classes));
    classes.addAbility("cobweb");
    classes.addPassive("silk_strider");
    return classes;
  }

  public Classes getDemolitionist() {
    Classes classes = Classes.create("demolitionist");
    classes.setName("Demolitionist");
    classes.setDescription("Blow up the world, one tnt at a time.");
    classes.setIcon(Material.TNT);
    addDefaultGear(classes);
    classes.addAbility("bomb");
    return classes;
  }

  public Classes getCrusader() {
    Classes classes = Classes.create("crusader");
    classes.setName("Crusader");
    classes.setDescription("Honor the king with your courage.");
    classes.setIcon(Material.SHIELD);
    addDefaultGear(classes);
    classes.addGearSlot(generateGearSlot(GearType.SHIELD, classes));
    return classes;
  }

  public Classes getBarbarian() {
    Classes classes = Classes.create("barbarian");
    classes.setName("Barbarian");
    classes.setDescription("Make it through with pure strength.");
    classes.setIcon(Material.WOODEN_AXE);
    classes.addPassive("speed_one");
    classes.addGearSlot(generateGearSlot(GearType.LEGGINGS, classes));
    classes.addGearSlot(generateGearSlot(GearType.AXE, classes));
    classes.addGearSlot(generateGearSlot(GearType.PICKAXE, classes));
    return classes;
  }

  public Classes getMiner() {
    Classes classes = Classes.create("miner");
    classes.setName("Miner");
    classes.setDescription("Break it faster than they can build.");
    classes.setIcon(Material.WOODEN_PICKAXE);
    classes.addPassive("scavenge");
    addDefaultGear(classes);
    return classes;
  }

  public Classes getBuilder() {
    Classes classes = Classes.create("builder");
    classes.setName("Builder");
    classes.setDescription("Stick a wall in their face, that'll show em!");
    classes.setIcon(Material.BRICK);
    classes.addAbility("garrison");
    addDefaultGear(classes);
    return classes;
  }

  public Classes getSwordsman() {
    Classes classes = Classes.create("swordsman");
    classes.setName("Swordsman");
    classes.setDescription("Only strong when you need to be.");
    classes.setIcon(Material.IRON_SWORD);
    classes.addPassive("unbroken");
    addDefaultGear(classes);
    return classes;
  }

  public Classes getTank() {
    Classes classes = Classes.create("tank");
    classes.setName("Tank");
    classes.setDescription("Take all the hits then hit them harder!");
    classes.setIcon(Material.DIAMOND_CHESTPLATE);
    classes.addAbility("keraunos");
    addDefaultGear(classes);
    return classes;
  }

  public Classes getArcher() {
    Classes classes = Classes.create("archer");
    classes.setName("Archer");
    classes.setDescription("Hit your enemies where they can't hit you.");
    classes.setIcon(Material.BOW);
    classes.addLoadoutItem(new LoadoutItem(new ItemStack(Material.ARROW, 32)));
    classes.addPassive("soul_quiver");
    classes.addAbility("pyres_bow");
    addDefaultGear(classes);
    return classes;
  }

  public Classes getMedic() {
    Classes classes = Classes.create("medic");
    classes.setName("Medic");
    classes.setDescription("I'm scared of apples...");
    classes.setIcon(Material.APPLE);
    classes.addAbility("medkit");
    addDefaultGear(classes);
    return classes;
  }

  public Classes getSpeedster() {
    Classes classes = Classes.create("speedster");
    classes.setName("Speedster");
    classes.setDescription("The quickest kit for the impatient.");
    classes.setIcon(Material.FEATHER);
    classes.addPassive("speed_two");
    classes.addAbility("wraith_water");
    addDefaultGear(classes);
    return classes;
  }

  public Set<Classes> getClasses() {
    return classes;
  }
}

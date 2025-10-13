package me.mortaldev.crusaders.modules.classes;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;

public class Classes implements CRUD.Identifiable {
  private final String id;
  private Material icon;
  private String name;
  private String description;
  private final Set<LoadoutItem> loadout;
  private int cost;
  private final Set<Ability> abilities;
  private final Set<Passive> passives;

  @JsonCreator
  public Classes(
      @JsonProperty("id") String id,
      @JsonProperty("loadout") Set<LoadoutItem> loadout,
      @JsonProperty("abilities") Set<Ability> abilities,
      @JsonProperty("passives") Set<Passive> passives) {
    this.id = id;
    this.loadout = loadout == null ? new HashSet<>() : loadout;
    this.abilities = abilities == null ? new HashSet<>() : abilities;
    this.passives = passives == null ? new HashSet<>() : passives;
  }

  public static Classes create(String id) {
    Classes classes = new Classes(id, new HashSet<>(), new HashSet<>(), new HashSet<>());
    classes.setName(id);
    classes.setDescription("Default description.");
    classes.setIcon(Material.NETHER_STAR);
    return classes;
  }

  @Override
  public String getId() {
    return id;
  }

  public Material getIcon() {
    return icon;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public Set<LoadoutItem> getLoadout() {
    return loadout;
  }

  public void setIcon(Material icon) {
    this.icon = icon;
  }

  public void setName(String name) {
    this.name = name;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public void setCost(int cost) {
    this.cost = cost;
  }

  public int getCost() {
    return cost;
  }

  public Set<Ability> getAbilities() {
    return abilities;
  }

  public Set<Passive> getPassives() {
    return passives;
  }

  public void addLoadoutItem(LoadoutItem loadoutItem) {
    loadout.add(loadoutItem);
  }

  public void addLoadoutItem(ItemStack itemStack) {
    loadout.add(new LoadoutItem(itemStack));
  }

  public void removeLoadoutItem(LoadoutItem loadoutItem) {
    loadout.remove(loadoutItem);
  }

  public void removeLoadoutItem(ItemStack itemStack) {
    loadout.removeIf(loadoutItem -> loadoutItem.getItemStack().equals(itemStack));
  }

  public void addAbility(Ability ability) {
    abilities.add(ability);
  }

  public void addPassive(Passive passive) {
    passives.add(passive);
  }
}

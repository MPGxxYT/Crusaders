package me.mortaldev.crusaders.modules.classes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.inventory.ItemStack;

@AutoRegister
public class ClassesManager extends CRUDManager<Classes> {
  private final Logger logger;

  public ClassesManager(CRUD<Classes> crud, CRUDRegistry registry, Logger logger) {
    super(crud, registry);
    this.logger = logger;
  }

  @Override
  public Classes getNewInstance(String string) {
    return Classes.create(string);
  }

  public HashSet<Classes> getValidClasses() {
    return getSet().stream()
        .filter(Classes::isValid)
        .collect(Collectors.toCollection(HashSet::new));
  }

  @Override
  public void log(String string) {
    logger.info(string);
  }

  public ItemStack getItemStack(Classes classes) {
    List<String> passiveLore = new ArrayList<>();
    for (ConfiguredTrait data : classes.getConfiguredPassives()) {
      passiveLore.add("&e&l" + data.getName());
      passiveLore.add(" &f• " + data.getDescription());
      passiveLore.add("");
    }
    List<String> abilitiesLore = new ArrayList<>();
    for (ConfiguredTrait data : classes.getConfiguredAbilities()) {
      abilitiesLore.add("&e&l" + data.getName());
      abilitiesLore.add(" &f• " + data.getDescription());
      abilitiesLore.add("");
    }
    return ItemStackHelper.builder(classes.getIcon())
        .name("&3&l" + classes.getName())
        .addLore(
            classes.getDescription() == null || classes.getDescription().isEmpty()
                ? "&f<no description>"
                : "&f" + classes.getDescription())
        .addLore()
        .addLore(passiveLore)
        .addLore(abilitiesLore)
        .addLore("&7( click to edit )")
        .build();
  }

  @Override
  public void load() {
    super.load();
    loadDefaultClasses();
  }

  public void loadDefaultClasses() {
    DefaultClassesHolder.getInstance().getClasses().stream()
        .filter(aClass -> getByID(aClass.getId()).isEmpty())
        .forEach(this::add);
  }
}

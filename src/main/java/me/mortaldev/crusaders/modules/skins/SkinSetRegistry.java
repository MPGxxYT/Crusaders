package me.mortaldev.crusaders.modules.skins;

import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;

@AutoRegister
public class SkinSetRegistry extends CRUDManager<SkinSet> {

  private final Logger logger;

  public SkinSetRegistry(CRUD<SkinSet> crud, CRUDRegistry registry, Logger logger) {
    super(crud, registry);
    this.logger = logger;
  }

  @Override
  public SkinSet getNewInstance(String string) {
    return SkinSet.create(string, "default_class", Rarity.COMMON);
  }

  @Override
  public void log(String string) {
    logger.info(string);
  }

  public SkinSet get(String id) {
    return getByID(id).orElse(null);
  }

  public boolean exists(String id) {
    return getByID(id).isPresent();
  }

  public List<SkinSet> getByClass(String classId) {
    return getSet().stream()
        .filter(set -> set.getClassId().equals(classId))
        .collect(Collectors.toList());
  }

  public List<SkinSet> getByRarity(Rarity rarity) {
    return getSet().stream().filter(set -> set.getRarity() == rarity).collect(Collectors.toList());
  }

  public List<String> getAllIds() {
    return getSet().stream().map(SkinSet::getId).sorted().collect(Collectors.toList());
  }
}

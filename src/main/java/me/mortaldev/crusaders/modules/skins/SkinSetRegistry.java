package me.mortaldev.crusaders.modules.skins;

import java.util.List;
import java.util.stream.Collectors;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

@AutoRegister
public class SkinSetRegistry extends CRUDManager<SkinSet> {

  private static class Singleton {
    private static final SkinSetRegistry INSTANCE = new SkinSetRegistry();
  }

  public static SkinSetRegistry getInstance() {
    return Singleton.INSTANCE;
  }

  private SkinSetRegistry() {
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public SkinSet getNewInstance(String id) {
    return SkinSet.create(id, "default_class", Rarity.COMMON);
  }

  @Override
  public void load() {
    super.load();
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
    return getSet().stream()
        .filter(set -> set.getRarity() == rarity)
        .collect(Collectors.toList());
  }

  public List<String> getAllIds() {
    return getSet().stream()
        .map(SkinSet::getId)
        .sorted()
        .collect(Collectors.toList());
  }

  @Override
  public CRUD<SkinSet> getCRUD() {
    return SkinSetCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}

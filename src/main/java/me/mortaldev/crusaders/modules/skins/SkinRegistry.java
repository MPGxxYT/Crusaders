package me.mortaldev.crusaders.modules.skins;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.inventory.ItemStack;

@AutoRegister
public class SkinRegistry extends CRUDManager<Skin> {

  private static class Singleton {
    private static final SkinRegistry INSTANCE = new SkinRegistry();
  }

  public static SkinRegistry getInstance() {
    return Singleton.INSTANCE;
  }

  private SkinRegistry() {
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public Skin getNewInstance(String id) {
    return new Skin(id, id, GearType.SWORD, null);
  }

  @Override
  public void load() {
    super.load();
    loadDefaultSkins();
  }


  // These are skins all players will own from the start.
  private void loadDefaultSkins() {
    // Register default skins if they don't exist
    // These should match your ItemsAdder resource definitions
    if (getByID("default_sword").isEmpty()) {
      add(new Skin("default_sword", "Default Sword", GearType.SWORD, "skin_default_sword"));
    }
    if (getByID("default_pickaxe").isEmpty()) {
      add(new Skin("default_pickaxe", "Default Pickaxe", GearType.PICKAXE, "skin_default_pickaxe"));
    }
  }

  /**
   * Returns the IDs of skins that all players should own by default.
   */
  public Set<String> getDefaultSkinIds() {
    return Set.of("default_sword", "default_pickaxe");
  }

  public Skin get(String id) {
    return getByID(id).orElse(null);
  }

  public ItemStack getAsItemStack(Skin skin) {
    return ItemsAdderAPI.getCustomStack(
        skin.getCustomStackId(), skin.getGearType().getBaseMaterial());
  }

  @Deprecated
  public void register(Skin skin) {
    add(skin);
  }

  @Deprecated
  public void unregister(String id) {
    getByID(id).ifPresent(this::remove);
  }

  public boolean exists(String id) {
    return getByID(id).isPresent();
  }

  public List<Skin> getByType(GearType gearType) {
    return getSet().stream()
        .filter(skin -> skin.getGearType() == gearType)
        .collect(Collectors.toList());
  }

  public List<String> getAllIds() {
    return getSet().stream()
        .map(Skin::getId)
        .sorted()
        .collect(Collectors.toList());
  }

  public List<String> getIdsByType(GearType gearType) {
    return getSet().stream()
        .filter(skin -> skin.getGearType() == gearType)
        .map(Skin::getId)
        .sorted()
        .collect(Collectors.toList());
  }

  @Override
  public CRUD<Skin> getCRUD() {
    return SkinCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}

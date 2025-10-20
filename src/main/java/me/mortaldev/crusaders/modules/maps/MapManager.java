package me.mortaldev.crusaders.modules.maps;

import java.util.Set;
import java.util.stream.Collectors;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

@AutoRegister
public class MapManager extends CRUDManager<Map> {
  private static class Singleton {
    private static final MapManager INSTANCE = new MapManager();
  }

  public static MapManager getInstance() {
    return Singleton.INSTANCE;
  }

  private MapManager() {
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public Map getNewInstance(String string) {
    return Map.create(string);
  }

  public ItemStack getMapItemStack(Map map) {
    ItemStackHelper.Builder stack =
        ItemStackHelper.builder(Material.MAP)
            .name("&3&l" + map.getDisplayName())
            .addLore("&fID: &3" + map.getId())
            .addLore(
                "&fMode: &6&l"
                    + (map.getGamemode() == null
                        ? "&7[unassigned]"
                        : map.getGamemode().getDisplayName()))
            .addLore(
                "&fWorld: &b"
                    + (map.getWorld() == null ? "&7[unassigned]" : map.getWorld().getName()))
            .addLore(
                "&fTemplate: &2"
                    + (map.getTemplate() == null ? "&7[unassigned]" : map.getTemplate().getId()))
            .addLore("&fRating: &e" + map.getRatings().getAverageRating())
            .addLore()
            .addLore("&7( left-click to manage )")
            .addLore("&7( right-click to delete )");
    return stack.build();
  }

  public Set<Map> getByGamemode(Gamemode gamemode) {
    return getSet().stream()
        .filter(map -> map.getGamemode().equals(gamemode) && mapIsPlayReady(map))
        .collect(Collectors.toSet());
  }

  private Boolean mapIsPlayReady(Map map) {
    return map.getGamemode() != null
        && map.getTemplate() != null
        && map.getWorld() != null
        && map.getTemplate().allPointsValid();
  }

  @Override
  public CRUD<Map> getCRUD() {
    return MapCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}

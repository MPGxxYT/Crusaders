package me.mortaldev.crusaders.modules.maps;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;

import java.util.Set;
import java.util.stream.Collectors;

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

  public Set<Map> getByGamemode(Gamemode gamemode){
    return getSet().stream().filter(map -> map.getGamemode().equals(gamemode)).collect(Collectors.toSet());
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

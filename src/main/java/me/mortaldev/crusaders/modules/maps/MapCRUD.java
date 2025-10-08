package me.mortaldev.crusaders.modules.maps;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class MapCRUD extends CRUD<Map> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/maps/";

  private static class Singleton {
    private static final MapCRUD INSTANCE = new MapCRUD();
  }

  public static MapCRUD getInstance() {
    return Singleton.INSTANCE;
  }

  private MapCRUD() {
    super(Jackson.getInstance());
  }

  @Override
  public Class<Map> getClazz() {
    return Map.class;
  }

  @Override
  public CRUDAdapters getCRUDAdapters() {
    return new CRUDAdapters();
  }

  @Override
  public String getPath() {
    return PATH;
  }
}

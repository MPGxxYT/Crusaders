package me.mortaldev.crusaders.modules.maps;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class MapCRUD extends CRUD<Map> {
  private final String storagePath;

  public MapCRUD(String storagePath, Jackson handler) {
    super(handler);
    this.storagePath = storagePath;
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
    return storagePath;
  }
}

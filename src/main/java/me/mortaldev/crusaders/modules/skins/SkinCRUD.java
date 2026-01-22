package me.mortaldev.crusaders.modules.skins;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class SkinCRUD extends CRUD<Skin> {
  private final String storagePath;

  public SkinCRUD(String storagePath, Jackson handler) {
    super(handler);
    this.storagePath = storagePath;
  }

  @Override
  public Class<Skin> getClazz() {
    return Skin.class;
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

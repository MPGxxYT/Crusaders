package me.mortaldev.crusaders.modules.skins;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.interfaces.Handler;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

public class SkinCRUD extends CRUD<Skin> {
  private final String storagePath;

  public SkinCRUD(Handler handler, CRUDRegistry registry, String storagePath) {
    super(handler, registry);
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

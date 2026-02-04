package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.interfaces.Handler;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

public class ProfileCRUD extends CRUD<Profile> {
  private final String storagePath;

  public ProfileCRUD(Handler handler, CRUDRegistry registry, String storagePath) {
    super(handler, registry);
    this.storagePath = storagePath;
  }

  @Override
  public Class<Profile> getClazz() {
    return Profile.class;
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

package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class ProfileCRUD extends CRUD<Profile> {
  private final String storagePath;

  // private static final String PATH = Main.getInstance().;

  public ProfileCRUD(String storagePath, Jackson jackson) {
    super(jackson);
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

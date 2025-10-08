package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class ProfileCRUD extends CRUD<Profile> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/profiles/";

  private static class Singleton {
      private static final ProfileCRUD INSTANCE = new ProfileCRUD();
  }

  public static ProfileCRUD getInstance() {
      return Singleton.INSTANCE;
  }

  private ProfileCRUD() {
      super(Jackson.getInstance());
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
      return PATH;
  }
}

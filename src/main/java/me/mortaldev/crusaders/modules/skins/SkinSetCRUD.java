package me.mortaldev.crusaders.modules.skins;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class SkinSetCRUD extends CRUD<SkinSet> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/skinsets/";

  private static class Singleton {
    private static final SkinSetCRUD INSTANCE = new SkinSetCRUD();
  }

  public static SkinSetCRUD getInstance() {
    return Singleton.INSTANCE;
  }

  private SkinSetCRUD() {
    super(Jackson.getInstance());
  }

  @Override
  public Class<SkinSet> getClazz() {
    return SkinSet.class;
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

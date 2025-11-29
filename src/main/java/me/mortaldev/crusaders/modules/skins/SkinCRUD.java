package me.mortaldev.crusaders.modules.skins;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class SkinCRUD extends CRUD<Skin> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/skins/";

  private static class Singleton {
    private static final SkinCRUD INSTANCE = new SkinCRUD();
  }

  public static SkinCRUD getInstance() {
    return Singleton.INSTANCE;
  }

  private SkinCRUD() {
    super(Jackson.getInstance());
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
    return PATH;
  }
}

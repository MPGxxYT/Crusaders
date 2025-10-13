package me.mortaldev.crusaders.modules.classes;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class ClassesCRUD extends CRUD<Classes> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/classes/";

  private static class Singleton {
      private static final ClassesCRUD INSTANCE = new ClassesCRUD();
  }

  public static ClassesCRUD getInstance() {
      return Singleton.INSTANCE;
  }

  private ClassesCRUD() {
      super(Jackson.getInstance());
  }

  @Override
  public Class<Classes> getClazz() {
      return Classes.class;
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


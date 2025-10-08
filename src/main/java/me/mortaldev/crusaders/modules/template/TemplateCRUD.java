package me.mortaldev.crusaders.modules.template;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class TemplateCRUD extends CRUD<Template> {

  private static final String PATH = Main.getInstance().getDataFolder() + "/templates/";

  private static class Singleton {
      private static final TemplateCRUD INSTANCE = new TemplateCRUD();
  }

  public static TemplateCRUD getInstance() {
      return Singleton.INSTANCE;
  }

  private TemplateCRUD() {
      super(Jackson.getInstance());
  }

  @Override
  public Class<Template> getClazz() {
      return Template.class;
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

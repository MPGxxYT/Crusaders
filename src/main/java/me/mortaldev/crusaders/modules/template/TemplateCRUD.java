package me.mortaldev.crusaders.modules.template;

import java.io.File;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

public class TemplateCRUD extends CRUD<Template> {

  private static final String PATH =
      Main.getInstance().getDataFolder() + File.separator + "templates" + File.separator;
  private static final CRUDAdapters ADAPTERS = new CRUDAdapters();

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
    return ADAPTERS;
  }

  @Override
  public String getPath() {
    return PATH;
  }
}

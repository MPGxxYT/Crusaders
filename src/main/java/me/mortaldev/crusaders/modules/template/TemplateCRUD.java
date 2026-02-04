package me.mortaldev.crusaders.modules.template;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.interfaces.Handler;
import me.mortaldev.crudapi.loading.CRUDRegistry;

public class TemplateCRUD extends CRUD<Template> {
  private final String storagePath;

  public TemplateCRUD(Handler handler, CRUDRegistry registry, String storagePath) {
    super(handler, registry);
    this.storagePath = storagePath;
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
    return storagePath;
  }
}

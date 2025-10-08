package me.mortaldev.crusaders.modules.template;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

@AutoRegister
public class TemplateManager extends CRUDManager<Template> {
  private static class Singleton {
    private static final TemplateManager INSTANCE = new TemplateManager();
  }

  public static TemplateManager getInstance() {
    return Singleton.INSTANCE;
  }

  private TemplateManager() {
    CRUDRegistry.getInstance().register(this);
  }


  @Override
  public CRUD<Template> getCRUD() {
    return TemplateCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}

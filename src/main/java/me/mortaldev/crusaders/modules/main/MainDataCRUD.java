package me.mortaldev.crusaders.modules.main;

import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.SingleCRUD;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

@AutoRegister
public class MainDataCRUD extends SingleCRUD<MainData> {
  private static final String PATH = Main.getInstance().getDataFolder() + "/data/";

  private static class Singleton {
    private static final MainDataCRUD INSTANCE = new MainDataCRUD();
  }

  public static MainDataCRUD getInstance() {
    return Singleton.INSTANCE;
  }

  private MainDataCRUD() {
    super(Jackson.getInstance());
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public MainData construct() {
    return new MainData();
  }

  @Override
  public String getPath() {
    return PATH;
  }

  @Override
  public CRUDAdapters getCRUDAdapters() {
    return new CRUDAdapters();
  }

  @Override
  public Class<MainData> getClazz() {
    return MainData.class;
  }

  @Override
  public String getId() {
    return "main";
  }
}

package me.mortaldev.crusaders.modules.main;

import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.SingleCRUD;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;

public class MainDataCRUD extends SingleCRUD<MainData> {
  private final String storagePath;

  public MainDataCRUD(String storagePath, Jackson jackson, CRUDRegistry crudRegistry) {
    super(jackson, crudRegistry);
    this.storagePath = storagePath;
  }

  @Override
  public MainData construct() {
    return new MainData();
  }

  @Override
  public String getPath() {
    return storagePath;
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

package me.mortaldev.crusaders.modules.holos;

import java.io.File;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crusaders.Main;

/**
 * CRUD persistence layer for Holograms.
 * Stores holograms as JSON files in plugins/Crusaders/holograms/
 */
public class HologramCRUD extends CRUD<Hologram> {

  private static final String PATH =
      Main.getInstance().getDataFolder() + File.separator + "holograms" + File.separator;
  private static final CRUDAdapters ADAPTERS = new CRUDAdapters();

  private static class Singleton {
    private static final HologramCRUD INSTANCE = new HologramCRUD();
  }

  public static HologramCRUD getInstance() {
    return Singleton.INSTANCE;
  }

  private HologramCRUD() {
    super(Jackson.getInstance());
  }

  @Override
  public Class<Hologram> getClazz() {
    return Hologram.class;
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

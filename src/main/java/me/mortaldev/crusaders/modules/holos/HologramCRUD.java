package me.mortaldev.crusaders.modules.holos;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDAdapters;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.interfaces.Handler;
import me.mortaldev.crudapi.loading.CRUDRegistry;

/**
 * CRUD persistence layer for Holograms.
 * Stores holograms as JSON files in plugins/Crusaders/holograms/
 */
public class HologramCRUD extends CRUD<Hologram> {
  private final String storagePath;

  public HologramCRUD(Handler handler, CRUDRegistry registry, String storagePath) {
    super(handler, registry);
    this.storagePath = storagePath;
  }

  @Override
  public Class<Hologram> getClazz() {
    return Hologram.class;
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

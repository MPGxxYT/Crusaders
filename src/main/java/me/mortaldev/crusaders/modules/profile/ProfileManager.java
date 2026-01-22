package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import org.apache.commons.logging.Log;

import java.util.logging.Logger;

@AutoRegister
public class ProfileManager extends CRUDManager<Profile> {
  private final Logger logger;

  public ProfileManager(CRUD<Profile> crud, CRUDRegistry registry, Logger logger) {
    super(crud, registry);
    this.logger = logger;
  }

  @Override
  public Profile getNewInstance(String string) {
    return Profile.create(string);
  }

  @Override
  public void log(String string) {
    logger.info(string);
  }
}

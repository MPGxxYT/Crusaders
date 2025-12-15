package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

import java.util.logging.Logger;

@AutoRegister
public class ProfileManager extends CRUDManager<Profile> {

  public ProfileManager(CRUD<Profile> crud, CRUDRegistry registry) {
    super(crud, registry);
  }

  @Override
  public Profile getNewInstance(String string) {
    return Profile.create(string);
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}

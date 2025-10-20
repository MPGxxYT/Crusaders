package me.mortaldev.crusaders.modules.profile;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;

@AutoRegister
public class ProfileManager extends CRUDManager<Profile> {
  private static class Singleton {
    private static final ProfileManager INSTANCE = new ProfileManager();
  }

  public static ProfileManager getInstance() {
    return Singleton.INSTANCE;
  }

  private ProfileManager() {
    CRUDRegistry.getInstance().register(this);
  }

  @Override
  public Profile getNewInstance(String string) {
    return Profile.create(string);
  }

  @Override
  public CRUD<Profile> getCRUD() {
    return ProfileCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }
}

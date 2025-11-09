package me.mortaldev.crusaders.modules.experience;

import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import org.bukkit.entity.Player;

public class ExperienceController {
  private static class Singleton {
    private static final ExperienceController INSTANCE = new ExperienceController();
  }

  public static ExperienceController getInstance() {
    return Singleton.INSTANCE;
  }

  private ExperienceController() {}

  public void levelUp(Player player) {
    levelUp(ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString()), 1);
  }

  public void levelUp(Profile profile) {
    levelUp(profile, 1);
  }

  public void levelUp(Player player, int levels) {
    levelUp(ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString()), levels);
  }

  public void levelUp(Profile profile, int levels) {
    profile.addLevel(levels);
    ProfileManager.getInstance().update(profile);
  }

  public void updateExpBar(Player player) {
    player.setExp(percentProgressNextLevel(player));
    Profile profile = ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());
    player.setLevel(profile.getLevel());
  }

  public float percentProgressNextLevel(Player player) {
    // current exp progress/next level exp threshold
    return 0;
  }

  public float percentTilNextLevel(Player player) {
    // (next level exp threshold - current exp progress)/next level exp threshold
    return 0;
  }

  public int expTilNextLevel(Player player) {
    // next level exp threshold - current exp progress
    return 0;
  }
}

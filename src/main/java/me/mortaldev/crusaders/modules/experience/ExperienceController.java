package me.mortaldev.crusaders.modules.experience;

import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import org.bukkit.entity.Player;

public class ExperienceController {
  private final ProfileManager profileManager;

  public ExperienceController(ProfileManager profileManager) {
    this.profileManager = profileManager;
  }

  public void levelUp(Player player) {
    levelUp(profileManager.getByIDCreate(player.getUniqueId().toString()), 1);
  }

  public void levelUp(Profile profile) {
    levelUp(profile, 1);
  }

  public void levelUp(Player player, int levels) {
    levelUp(profileManager.getByIDCreate(player.getUniqueId().toString()), levels);
  }

  public void levelUp(Profile profile, int levels) {
    profile.addLevel(levels);
    profileManager.update(profile);
  }

  public void updateExpBar(Player player) {
    player.setExp(percentProgressNextLevel(player));
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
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

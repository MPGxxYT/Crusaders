package me.mortaldev.crusaders.modules.main;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.bukkit.Location;
import org.bukkit.World;

public class MainData {
  private Location spawn;

  public Location getSpawn() {
    return spawn;
  }

  public void setSpawn(Location spawn) {
    this.spawn = spawn;
  }

  @JsonIgnore
  public World getSpawnWorld() {
    if (spawn == null) {
      throw new NullPointerException("Spawn is null!");
    }
    return spawn.getWorld();
  }
}

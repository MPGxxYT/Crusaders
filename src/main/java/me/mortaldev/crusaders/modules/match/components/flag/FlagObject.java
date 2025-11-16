package me.mortaldev.crusaders.modules.match.components.flag;

import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class FlagObject<T extends Enum<T> & FlagComponent.IFlagTeamData & TeamComponent.ITeamData> {
  private Location location;
  private final T team;
  private FlagComponent.FlagStatus status;
  private Player holder;

  public FlagObject(Location location, T team) {
    this.location = location;
    this.team = team;
    this.status = FlagComponent.FlagStatus.SAFE;
  }

  public void place(Location location) {

  }

  public void drop(Player player){

  }
  public void pickup(Player player){

  }
  public void returnFlag(){

  }

  public Location getLocation() {
    return location;
  }

  public void setLocation(Location location) {
    this.location = location;
  }

  public T getTeam() {
    return team;
  }

  public FlagComponent.FlagStatus getStatus() {
    return status;
  }

  public void setStatus(FlagComponent.FlagStatus status) {
    this.status = status;
  }

  public Player getHolder() {
    return holder;
  }

  public void setHolder(Player holder) {
    this.holder = holder;
  }
}

package me.mortaldev.crusaders.modules.maps;

import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.template.Template;
import org.bukkit.World;

public class Map implements CRUD.Identifiable {

  private final String id;
  private String displayName;
  private Gamemode gamemode;
  private World world;
  private Template template;
  private final Ratings ratings;

  public Map(String id, Ratings ratings) {
    this.id = id;
    this.ratings = ratings == null ? new Ratings() : ratings;
  }

  public static Map create(String id){
    return new Map(id, new Ratings());
  }

  public String getDisplayName() {
    return displayName;
  }

  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public Gamemode getGamemode() {
    return gamemode;
  }

  public void setGamemode(Gamemode gamemode) {
    this.gamemode = gamemode;
  }

  public World getWorld() {
    return world;
  }

  public void setWorld(World world) {
    this.world = world;
  }

  public Template getTemplate() {
    return template;
  }

  public void setTemplate(Template template) {
    this.template = template;
  }

  public Ratings getRatings() {
    return ratings;
  }

  @Override
  public String getId() {
    return id;
  }
}

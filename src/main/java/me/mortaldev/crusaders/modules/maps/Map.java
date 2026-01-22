package me.mortaldev.crusaders.modules.maps;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import org.bukkit.World;

public class Map implements CRUD.Identifiable {

  private final String id;
  private String displayName;
  private Gamemode gamemode;
  private World world;
  private String templateID;
  private final Ratings ratings;
  private Integer deathFloor;

  @JsonCreator
  public Map(@JsonProperty("id") String id, @JsonProperty("ratings") Ratings ratings) {
    this.id = id;
    this.ratings = ratings == null ? new Ratings() : ratings;
  }

  public static Map create(String id) {
    Map map = new Map(id, new Ratings());
    map.displayName = id;
    return map;
  }

  public String getDisplayName() {
    return displayName;
  }

  public Integer getDeathFloor() {
    return deathFloor;
  }

  public void setDeathFloor(Integer deathFloor) {
    this.deathFloor = deathFloor;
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

  public String getTemplateID() {
    return templateID;
  }

  public void setTemplateID(String templateID) {
    this.templateID = templateID;
  }

  @JsonIgnore
  public Template getTemplate() {
    return Main.getInstance().getServices().require(TemplateManager.class).getByID(templateID).orElse(null);
  }

  @JsonIgnore
  public void setTemplate(Template template) {
    this.templateID = template.getId();
  }

  public Ratings getRatings() {
    return ratings;
  }

  @Override
  public String getId() {
    return id;
  }
}

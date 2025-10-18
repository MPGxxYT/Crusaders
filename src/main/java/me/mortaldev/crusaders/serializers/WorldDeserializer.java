package me.mortaldev.crusaders.serializers;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import org.bukkit.Bukkit;
import org.bukkit.World;

public class WorldDeserializer extends JsonDeserializer<World> {
  @Override
  public World deserialize(JsonParser jsonParser, DeserializationContext deserializationContext)
      throws IOException {
    String worldName = jsonParser.getText();
    try {
      return Bukkit.getWorld(worldName);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}

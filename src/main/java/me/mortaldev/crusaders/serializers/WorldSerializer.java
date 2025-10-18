package me.mortaldev.crusaders.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import org.bukkit.World;

public class WorldSerializer extends JsonSerializer<World> {
  @Override
  public void serialize(
      World world, JsonGenerator jsonGenerator, SerializerProvider serializerProvider)
      throws IOException {
    if (world != null) {
      jsonGenerator.writeString(world.getName());
    }
  }
}

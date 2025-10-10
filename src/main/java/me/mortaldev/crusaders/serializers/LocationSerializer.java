package me.mortaldev.crusaders.serializers;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import org.bukkit.Location;

public class LocationSerializer extends JsonSerializer<Location> {
  @Override
  public void serialize(
      Location location, JsonGenerator jsonGenerator, SerializerProvider serializerProvider)
      throws IOException {
    if (location == null) {
      jsonGenerator.writeNull();
    } else {
      jsonGenerator.writeObject(location.serialize());
    }
  }
}

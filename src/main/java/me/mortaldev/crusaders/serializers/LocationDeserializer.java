package me.mortaldev.crusaders.serializers;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.util.Map;
import org.bukkit.Location;

public class LocationDeserializer extends JsonDeserializer<Location> {

  private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE =
      new TypeReference<>() {};

  @Override
  public Location deserialize(JsonParser parser, DeserializationContext context)
      throws IOException {
    if (parser.currentToken() == JsonToken.VALUE_NULL) {
      return null;
    }

    if (!parser.isExpectedStartObjectToken()) {
      return (Location)
          context.handleUnexpectedToken(
              Location.class,
              parser.currentToken(),
              parser,
              "Expected a JSON object to deserialize into a Location.");
    }

    Map<String, Object> serializedLocation = parser.readValueAs(MAP_TYPE_REFERENCE);

    if (serializedLocation.isEmpty()) {
      return null;
    }

    return Location.deserialize(serializedLocation);
  }
}

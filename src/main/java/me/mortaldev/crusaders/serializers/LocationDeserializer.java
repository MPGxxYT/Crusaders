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

    // Try to deserialize normally first
    try {
      return Location.deserialize(serializedLocation);
    } catch (IllegalArgumentException e) {
      // If world doesn't exist, manually create Location with null world
      if (e.getMessage() != null && e.getMessage().contains("unknown world")) {
        return deserializeWithoutWorld(serializedLocation);
      }
      throw e;
    }
  }

  /**
   * Manually deserializes a Location when the world doesn't exist yet. Creates a Location with
   * null world that can be set later.
   */
  private Location deserializeWithoutWorld(Map<String, Object> data) {
    double x = getDouble(data, "x", 0.0);
    double y = getDouble(data, "y", 0.0);
    double z = getDouble(data, "z", 0.0);
    float yaw = getFloat(data, "yaw", 0.0f);
    float pitch = getFloat(data, "pitch", 0.0f);

    // Create location with null world - can be set later via getPointWithWorld()
    return new Location(null, x, y, z, yaw, pitch);
  }

  private double getDouble(Map<String, Object> data, String key, double defaultValue) {
    Object value = data.get(key);
    if (value instanceof Number) {
      return ((Number) value).doubleValue();
    }
    return defaultValue;
  }

  private float getFloat(Map<String, Object> data, String key, float defaultValue) {
    Object value = data.get(key);
    if (value instanceof Number) {
      return ((Number) value).floatValue();
    }
    return defaultValue;
  }
}

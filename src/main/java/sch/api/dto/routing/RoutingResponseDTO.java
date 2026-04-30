package sch.api.dto.routing;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RoutingResponseDTO {

    public List<Leg> legs;

    public static class Leg {
        public List<RoutePoint> points;
        public Summary summary; // Il summary è dentro la leg nel tuo JSON
    }

    public static class RoutePoint {
        public double latitude;
        public double longitude;
    }

    public static class Summary {
        public int lengthInMeters;
        public int travelTimeInSeconds;
        public String arrivalTime;
        public String departureTime;
    }
}
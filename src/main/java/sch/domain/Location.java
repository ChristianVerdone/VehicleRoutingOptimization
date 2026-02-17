package sch.domain;

import java.util.Objects;

public class Location {

    private double lat;
    private double lon;

    public Location() {}

    public Location(double lat, double lon) {
        this.lat = lat;
        this.lon = lon;
    }

    public double getLat() {
        return lat;
    }

    public double getLon() {
        return lon;
    }

    /**
     * STUB di distanza.
     * Distanza euclidea in uno spazio 2D.
     * NON rappresenta km reali, ma è coerente per l'ottimizzazione.
     */
    public double distanceTo(Location other) {
        double dLat = this.lat - other.lat;
        double dLon = this.lon - other.lon;
        return Math.sqrt(dLat * dLat + dLon * dLon);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Location that)) return false;
        return Double.compare(that.lat, lat) == 0 &&
                Double.compare(that.lon, lon) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(lat, lon);
    }
}

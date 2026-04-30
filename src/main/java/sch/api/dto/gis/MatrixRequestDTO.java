package sch.api.dto.gis;

import java.util.List;

public class MatrixRequestDTO {
    public List<Coordinate> routePoints; // I punti del percorso tracciato
    public Coordinate start;             // Partenza
    public Coordinate destination;       // Arrivo
    public double radiusMeters;          // Raggio di ricerca (es. 2000.0)
    public String connectorType;
}
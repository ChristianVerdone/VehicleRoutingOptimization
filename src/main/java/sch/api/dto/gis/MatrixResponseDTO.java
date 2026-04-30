package sch.api.dto.gis;

import java.util.List;
import java.util.Map;

public class MatrixResponseDTO {
    public List<HubDTO> selectedHubs;
    public Map<String, Map<String, Double>> distanceMatrix;
}

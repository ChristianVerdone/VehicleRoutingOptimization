package sch.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import sch.api.dto.SolveRequestDTO;
import sch.api.dto.routing.RoutingResponseDTO;
import sch.service.GisServiceClient; // Assicurati che l'import corrisponda al tuo package reale
import sch.domain.*;
import sch.api.dto.gis.Coordinate;
import sch.api.dto.gis.HubDTO;
import sch.api.dto.gis.MatrixRequestDTO;
import sch.api.dto.gis.MatrixResponseDTO;

import java.time.LocalDateTime;
import java.util.*;

@ApplicationScoped
public class SOptSolutionFactory {

    @Inject
    @RestClient
    GisServiceClient gisClient;

    @Inject
    @RestClient
    RoutingServiceClient routingClient;

    @Inject
    DistanceMatrixFactory distanceMatrixFactory;

    @Inject
    RoadNetworkFactory roadNetworkFactory;

    public SOptSolution fromRequest(SolveRequestDTO request) {
        SOptSolution solution = new SOptSolution();
        solution.setSolutionId(UUID.randomUUID().toString());

        // 1. Estrazione Coordinate Nodi Start / Destination
        Location startLoc = request.getStart().getLocation();
        Location destLoc = request.getDestination().getLocation();

        StartNode startNode = new StartNode(startLoc);
        DestinationNode destNode = new DestinationNode(destLoc);

        // 2. Modello Veicolo
        VehicleModel vehicleModel = new VehicleModel(
                2000.0, 0.015, 0.3,
                (long) request.getBattery().getTotalEnergyJ(),
                (long) request.getBattery().getCurrentEnergyJ(),
                50000.0
        );

        System.out.println("!!! CONTROLLO: Capacità = " + vehicleModel.getTotalEnergyJ() + ", Corrente = " + vehicleModel.getCurrentEnergyJ());

        // 3. VehicleRoute
        VehicleRoute route = new VehicleRoute();
        route.setId(UUID.randomUUID().toString());
        route.setVehicleModel(vehicleModel);
        route.setStart(startNode);
        route.setDestination(destNode);
        route.setStops(new ArrayList<>());

        // ==========================================
        // 4A. CHIAMATA AL SERVIZIO DI ROUTING (TRAFFICO/METEO)
        // ==========================================
        String coordsParam = String.format(Locale.ROOT,"%f,%f;%f,%f",
                 startLoc.getLat(), startLoc.getLon(),
                 destLoc.getLat(), destLoc.getLon());

        System.out.println("Richiesta al servizio Python con coords: " + coordsParam);

        RoutingResponseDTO routingResponse = routingClient.getRouteInfo(
                coordsParam, "Routing", 3);

        List<Coordinate> realRoutePoints = new ArrayList<>();

        // Variabili per calcolare la velocità media
        double totalLengthMeters = 0.0;
        double totalTimeSeconds = 0.0;

        if (routingResponse != null && routingResponse.legs != null) {
            for (RoutingResponseDTO.Leg leg : routingResponse.legs) {

                // 1. Estrazione dei dati dal Summary (Assicurati che il tuo DTO abbia questi campi)
                if (leg.summary != null) {
                    totalLengthMeters += leg.summary.lengthInMeters;
                    totalTimeSeconds += leg.summary.travelTimeInSeconds;
                }

                // 2. Estrazione dei punti
                if (leg.points != null) {
                    for (RoutingResponseDTO.RoutePoint rp : leg.points) {
                        realRoutePoints.add(new Coordinate(rp.latitude, rp.longitude));
                    }
                }
            }
        }

        // 3. Calcolo della velocità media in metri al secondo
        double calculatedAvgSpeedMps = 22.0; // Valore di fallback (circa 80 km/h)
        if (totalTimeSeconds > 0) {
            calculatedAvgSpeedMps = totalLengthMeters / totalTimeSeconds;
            System.out.println("Velocità media calcolata dal traffico reale: " + calculatedAvgSpeedMps + " m/s");
        }

        // Fallback se per qualche motivo non abbiamo punti
        if (realRoutePoints.isEmpty()) {
            System.out.println("Nessun punto rotta trovato nel JSON, uso linea retta.");
            realRoutePoints.add(new Coordinate(startLoc.getLat(), startLoc.getLon()));
            realRoutePoints.add(new Coordinate(destLoc.getLat(), destLoc.getLon()));
        }

        // Creazione o recupero dei Routing Params
        RoutingParams params = request.getRoutingParams() != null
                ? request.getRoutingParams()
                : new RoutingParams(10);

        // NUOVO: Estraiamo l'orario di partenza reale dal servizio Python
        if (routingResponse != null && routingResponse.legs != null && !routingResponse.legs.isEmpty()) {
            if (routingResponse.legs.get(0).summary != null && routingResponse.legs.get(0).summary.departureTime != null) {
                try {
                    // TomTom/Azure spesso usano il formato ISO Offset (es. 2026-03-12T08:00:25+01:00)
                    LocalDateTime parsedTime = java.time.OffsetDateTime.parse(routingResponse.legs.get(0).summary.departureTime).toLocalDateTime();
                    params.setDepartureTime(parsedTime);
                } catch (Exception e) {
                    // Fallback se la stringa non ha fuso orario
                    params.setDepartureTime(LocalDateTime.parse(routingResponse.legs.get(0).summary.departureTime));
                }
            }
        }

        solution.setRoutingParams(params);

        // ==========================================
        // 4B. CHIAMATA AL SERVIZIO GIS (POSTGIS)
        // ==========================================
        MatrixRequestDTO gisRequest = new MatrixRequestDTO();
        gisRequest.start = new Coordinate(startLoc.getLat(), startLoc.getLon());
        gisRequest.destination = new Coordinate(destLoc.getLat(), destLoc.getLon());

        // Inseriamo i punti reali ottenuti dallo step precedente!
        gisRequest.routePoints = realRoutePoints;
        gisRequest.radiusMeters = 1000.0;
        // Estraiamo il connettore direttamente dai dati della batteria!
        if (request.getBattery() != null && request.getBattery().getConnectorType() != null) {
            gisRequest.connectorType = request.getBattery().getConnectorType();
        }

        System.out.println("Richiesta matrice GIS in corso con " + realRoutePoints.size() + " punti rotta...");
        MatrixResponseDTO gisResponse = gisClient.getMatrix(gisRequest);
        System.out.println("Trovate " + gisResponse.selectedHubs.size() + " colonnine lungo la rotta!");

        // 5. Creazione degli Hub (Problem Facts) a partire dai dati reali
        List<Stop> availableHubs = new ArrayList<>();

        if (gisResponse.selectedHubs != null && !gisResponse.selectedHubs.isEmpty()) {

            String startId = startNode.getNodeId();
            String destId = destNode.getNodeId();

            // Recuperiamo la distanza totale Start -> Destinazione dalla matrice GIS
            double startToDestDist = gisResponse.distanceMatrix
                    .getOrDefault(startId, Map.of())
                    .getOrDefault(destId, Double.MAX_VALUE);

            // 1. ORDINAMENTO: Ordiniamo gli hub in base alla loro distanza dalla Partenza
            List<HubDTO> sortedHubs = new ArrayList<>(gisResponse.selectedHubs);
            sortedHubs.sort((h1, h2) -> {
                double dist1 = gisResponse.distanceMatrix.getOrDefault(startId, Map.of()).getOrDefault(h1.id, Double.MAX_VALUE);
                double dist2 = gisResponse.distanceMatrix.getOrDefault(startId, Map.of()).getOrDefault(h2.id, Double.MAX_VALUE);
                return Double.compare(dist1, dist2);
            });

            // 2. FILTRAGGIO E CREAZIONE
            for (HubDTO dto : sortedHubs) {

                // Quanto dista questo hub dalla destinazione finale?
                double hubToDestDist = gisResponse.distanceMatrix
                        .getOrDefault(dto.id, Map.of())
                        .getOrDefault(destId, Double.MAX_VALUE);

                // VINCOLO: Se andare da questo Hub alla destinazione è più lungo
                // che fare l'intero viaggio (più un piccolo margine del 10% per le deviazioni), lo scartiamo!
                if (hubToDestDist > (startToDestDist * 1.1)) {
                    System.out.println("Scartato Hub " + dto.id + " perché ci fa allontanare troppo dalla destinazione.");
                    continue; // Salta questo hub e passa al prossimo
                }

                // 1. Potenza massima e prese totali
                double powerKW = dto.currentMaxPower != null ? dto.currentMaxPower : 22.0;
                int activePoints = dto.activeChargers != null ? dto.activeChargers : 1;

                // 2. Capacità totale (Joule potenziali in 1 ora)
                // 1 kW = 1000 J/s -> in 1 ora (3600 s) sono 3.600.000 J
                double capacityJ = powerKW * 3600000.0;

                // 3. Carico di base attuale (Joule usati dagli altri veicoli in 1 ora)
                double powerInUseKw = dto.currentPowerInUse != null ? dto.currentPowerInUse : 0.0;
                double baseLoadJ = powerInUseKw * 3600000.0;

                // Creazione dell'Hub senza modificare la PlanningEntity
                Hub hub = new Hub(
                        dto.id,
                        "BERLIN",
                        new Location(dto.lat, dto.lon),
                        powerKW,
                        activePoints,
                        capacityJ,     // Ora è calcolato dinamicamente in base ai kW!
                        baseLoadJ,      // Anche questo è coerente e dinamico
                        dto.occupancyCurve
                );

                // Se la tua classe Hub ha i setter per le statistiche avanzate (potenza residua ecc.),
                // potresti settarli qui:
                // hub.setAvailableChargers(available);
                // hub.setPowerRemainingKW(dto.currentPowerRemaining);

                availableHubs.add(hub);
            }
        }

        /*// ==========================================
        // DEBUG: VERIFICA DISTANZE VERSO LA DESTINAZIONE
        // ==========================================
        System.out.println("\n--- DEBUG MATRICE DISTANZE VERSO DESTINAZIONE ---");
        String destIdDebug = destNode.getNodeId();
        String startIdDebug = startNode.getNodeId();

        Double startToDest = gisResponse.distanceMatrix
                .getOrDefault(startIdDebug, Map.of())
                .get(destIdDebug);
        System.out.println("Start (" + startIdDebug + ") -> Destinazione (" + destIdDebug + "): " + startToDest + " metri");

        for (Stop stop : availableHubs) {
            Hub h = (Hub) stop;
            Double hubToDest = gisResponse.distanceMatrix
                    .getOrDefault(h.getId(), Map.of())
                    .get(destIdDebug);
            System.out.println("Hub (" + h.getId() + ") -> Destinazione (" + destIdDebug + "): " + hubToDest + " metri");
        }
        System.out.println("-------------------------------------------------\n");
        */
        // 6. Configurazione Soluzione
        solution.setVehicleRouteList(List.of(route));
        solution.setStopList(availableHubs);

        if (request.getRoutingParams() != null) {
            solution.setRoutingParams(request.getRoutingParams());
        } else {
            solution.setRoutingParams(new RoutingParams(10));
        }

        // 7. Rete e Matrice
        List<RouteNode> allNodes = new ArrayList<>();
        allNodes.add(startNode);
        allNodes.add(destNode);
        allNodes.addAll(availableHubs);

        RoadNetwork roadNetwork = roadNetworkFactory.buildNetwork(allNodes, vehicleModel, gisResponse.distanceMatrix, calculatedAvgSpeedMps);
        solution.setRoadNetwork(roadNetwork);

        // Passiamo la matrice già calcolata dal GIS (Map<String, Map<String, Double>>)
        // direttamente alla factory, in modo che non debba ricalcolare le distanze
        DistanceMatrix distanceMatrix = distanceMatrixFactory.build(solution, gisResponse.distanceMatrix);
        solution.setDistanceMatrix(distanceMatrix);

        return solution;
    }
}
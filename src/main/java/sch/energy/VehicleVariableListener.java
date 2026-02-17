package sch.energy;

import ai.timefold.solver.core.api.domain.variable.ListVariableListener;
import ai.timefold.solver.core.api.score.director.ScoreDirector;
import sch.domain.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class VehicleVariableListener implements ListVariableListener<SOptSolution, VehicleRoute, Stop> {

    private final TractiveEnergyModel energyModel = new TractiveEnergyModel();

    public VehicleVariableListener() {
    }

    @Override
    public void afterEntityAdded(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route) {
        updateRoute(scoreDirector, route);
    }

    @Override
    public void afterListVariableChanged(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route, int fromIndex, int toIndex) {
        updateRoute(scoreDirector, route);
    }

    @Override
    public void afterEntityRemoved(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route) {
    }

    @Override
    public void resetWorkingSolution(ScoreDirector<SOptSolution> scoreDirector) {
        ListVariableListener.super.resetWorkingSolution(scoreDirector);
    }

    @Override
    public void close() {
        ListVariableListener.super.close();
    }

    @Override
    public void beforeEntityAdded(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route) {}

    @Override
    public void afterListVariableElementUnassigned(ScoreDirector<SOptSolution> scoreDirector, Stop stop) {

    }

    @Override
    public void beforeListVariableChanged(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route, int fromIndex, int toIndex) {}
    @Override
    public void beforeEntityRemoved(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route) {}

    protected void updateRoute(ScoreDirector<SOptSolution> scoreDirector, VehicleRoute route) {
        SOptSolution solution = scoreDirector.getWorkingSolution();

        if (solution == null || route.getVehicleModel() == null || route.getStart() == null) return;

        VehicleModel vehicleModel = route.getVehicleModel();

        // 1. Setup Iniziale
        LocalDateTime currentTime = LocalDateTime.now().withHour(8).withMinute(0).withSecond(0);
        // Partiamo con l'energia attuale definita nel veicolo (SoC iniziale)
        double currentEnergyJ = vehicleModel.getCurrentEnergyJ();
        double maxEnergyJ = vehicleModel.getTotalEnergyJ();

        RouteNode previousNode = route.getStart();

        // 2. Iterazione su tutte le fermate
        for (Stop stop : route.getStops()) {
            // --- FIX: CALCOLO DISTANZA REALE (METRI) ---
            // Ignoriamo parzialmente il roadNetwork se contiene distanze in gradi (piccole)
            // e forziamo il calcolo geografico.
            double distMeters = calculateDistanceMeters(previousNode.getLocation(), stop.getLocation());
            // Creiamo un segmento volante con la distanza corretta
            // Assumiamo velocità media 22 m/s (80 km/h)
            RoadSegmentData segment = new RoadSegmentData(distMeters, 22.0, 0.0, 0);

            // Calcolo consumo e tempo
            double energyConsumed = energyModel.computeEnergyJ(segment, vehicleModel);
            long secondsTravelled = (long) segment.getTravelTimeSeconds();

            // Aggiorna stato all'arrivo
            currentEnergyJ -= energyConsumed;
            currentTime = currentTime.plusSeconds(secondsTravelled);

            // AGGIORNAMENTO HUB (Se lo stop è un Hub)
            if (stop instanceof Hub) {
                Hub hub = (Hub) stop;

                scoreDirector.beforeVariableChanged(hub, "arrivalTime");
                hub.setArrivalTime(currentTime);
                scoreDirector.afterVariableChanged(hub, "arrivalTime");

                scoreDirector.beforeVariableChanged(hub, "energyOnArrival");
                hub.setEnergyOnArrival(currentEnergyJ);
                scoreDirector.afterVariableChanged(hub, "energyOnArrival");

                // --- LOGICA DI RICARICA (Il pezzo mancante!) ---
                // Se siamo arrivati a un Hub (e non siamo morti per strada), ricarichiamo.
                // Qui assumiamo una ricarica "Fast" fino al 100% prima di ripartire.
                // In futuro potrai calcolare quanto tempo serve in base alla potenza (kW) dell'Hub.
                double energyCharged = 0.0;
                if (currentEnergyJ > 0) {
                    energyCharged = maxEnergyJ - currentEnergyJ;
                    // Simuliamo tempo di ricarica (es. 30 min fisso per ora)
                    currentTime = currentTime.plusMinutes(45);
                    // Reset energia al massimo per il prossimo tratto
                    currentEnergyJ = maxEnergyJ;
                }
                // Fondamentale: Scriviamo nell'Hub quanto abbiamo prelevato
                if (!Objects.equals(hub.getEnergyChargedByVehicle(), energyCharged)) {
                    scoreDirector.beforeVariableChanged(hub, "energyChargedByVehicle");
                    hub.setEnergyChargedByVehicle(energyCharged);
                    scoreDirector.afterVariableChanged(hub, "energyChargedByVehicle");
                }
            }
            previousNode = stop;
        }

        // 3. Calcolo finale verso Destination (Ultimo tratto)
        if (route.getDestination() != null) {
            DestinationNode destination = route.getDestination();

            double distFinal = calculateDistanceMeters(previousNode.getLocation(), destination.getLocation());
            RoadSegmentData finalSegment = new RoadSegmentData(distFinal, 22.0, 0.0, 0);

            double finalLegConsumption = energyModel.computeEnergyJ(finalSegment, vehicleModel);
            // L'energia residua finale sarà: Energia alla ripartenza dall'ultimo Hub - Consumo ultimo tratto
            // Nota: Se non ci sono stop, è Energia Iniziale - Consumo Totale.

            // Qui salviamo il CONSUMO TOTALE stimato per fini di ottimizzazione (Soft Score)
            // (È una metrica aggregata, non lo stato puntuale della batteria)
            double energyAtDest = currentEnergyJ - finalLegConsumption;

            // 4. Salvataggio sulla VehicleRoute
            // Notifichiamo Timefold solo se il valore è cambiato per evitare loop infiniti
            if (route.getEnergyAtDestination() == null || !route.getEnergyAtDestination().equals(energyAtDest)) {
                scoreDirector.beforeVariableChanged(route, "energyAtDestination");
                route.setEnergyAtDestination(energyAtDest);
                scoreDirector.afterVariableChanged(route, "energyAtDestination");
            }
        }

    }

    // Metodo helper per calcolare metri reali da coordinate GPS
    private double calculateDistanceMeters(Location a, Location b) {
        if (a == null || b == null) return 0.0;
        // Approssimazione rapida per l'Italia (Lat ~45)
        // 1 grado lat ~ 111km
        // 1 grado lon ~ 78km
        double dLat = (b.getLat() - a.getLat()) * 111000.0;
        double dLon = (b.getLon() - a.getLon()) * 78000.0;

        return Math.sqrt(dLat*dLat + dLon*dLon);
    }
}

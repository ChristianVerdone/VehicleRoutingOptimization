package sch.energy;

import ai.timefold.solver.core.api.domain.variable.ListVariableListener;
import ai.timefold.solver.core.api.score.director.ScoreDirector;
import sch.domain.*;

import java.time.LocalDateTime;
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

        RoadNetwork roadNetwork = solution.getRoadNetwork();

        // 1. Setup Iniziale
        RoutingParams params = solution.getRoutingParams();

        // Prendiamo il tempo reale, altrimenti fallback alle 8:00
        LocalDateTime currentTime = (params != null && params.getDepartureTime() != null)
                ? params.getDepartureTime()
                : LocalDateTime.now().withHour(8).withMinute(0).withSecond(0);
        // Partiamo con l'energia attuale definita nel veicolo (SoC iniziale)
        double currentEnergyJ = vehicleModel.getCurrentEnergyJ();
        double maxEnergyJ = vehicleModel.getTotalEnergyJ();

        RouteNode previousNode = route.getStart();

        // 2. Iterazione su tutte le fermate
        for (Stop stop : route.getStops()) {

            RoadSegmentData segment = roadNetwork.segment(previousNode, stop);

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

                // =================================================================
                // CALCOLO DEL CARICO DI BASE DINAMICO BASATO SULL'ORA
                // =================================================================
                double dynamicBaseLoadJ = hub.getCurrentBaseLoadJ(); // Fallback iniziale

                if (hub.getOccupancyCurve() != null) {
                    int hour = currentTime.getHour();
                    int minute = currentTime.getMinute();

                    // Otteniamo la percentuale esatta dalla curva
                    double occupancyPct = hub.getOccupancyCurve().getExactOccupancy(hour, minute);

                    // Calcoliamo quanti Joule della capacità totale sono attualmente occupati
                    dynamicBaseLoadJ = hub.getTotalEnergyCapacityJ() * (occupancyPct / 100.0);
                }

                // Aggiorniamo la variabile nell'Hub affinché il Constraint Provider la legga correttamente!
                if (!Objects.equals(hub.getCurrentBaseLoadJ(), dynamicBaseLoadJ)) {
                    scoreDirector.beforeVariableChanged(hub, "currentBaseLoadJ");
                    hub.setCurrentBaseLoadJ(dynamicBaseLoadJ);
                    scoreDirector.afterVariableChanged(hub, "currentBaseLoadJ");
                }
                // =================================================================

                // --- LOGICA DI RICARICA ---
                // 1. Leggiamo la decisione del solver (di default 100 se non l'ha ancora impostata)
                int chosenPercentage = hub.getTargetChargePercentage() != null ? hub.getTargetChargePercentage() : 100;

                // 2. Qual è l'energia "obiettivo" per la batteria in base alla percentuale scelta?
                double targetEnergyJ = maxEnergyJ * (chosenPercentage / 100.0);

                // 3. Quanta energia MANCA fisicamente per raggiungere l'obiettivo?
                double energyNeededByVehicle = targetEnergyJ - currentEnergyJ;
                if (energyNeededByVehicle < 0) energyNeededByVehicle = 0; // Se siamo già più carichi, non facciamo nulla

                // 4. NUOVO: Calcoliamo il VERO limite prelevabile dall'Hub in base ai vincoli
                // RicaricaMaxSicura = (CapacitàTotale * 0.90) - CaricoBase
                double maxSafeHubCapacity = (hub.getTotalEnergyCapacityJ() * 0.90) - dynamicBaseLoadJ;
                if (maxSafeHubCapacity < 0) maxSafeHubCapacity = 0; // Prevenzione se il base load è già fuori limite

                // 5. La ricarica effettiva è il minimo tra quello che chiediamo e il limite SICURO dell'Hub
                double energyCharged = Math.min(energyNeededByVehicle, maxSafeHubCapacity);

                // Aggiorniamo la batteria del veicolo
                currentEnergyJ += energyCharged;

                double hubPowerWatts = 150000.0; // Colonnina Fast Charge da 150 kW
                long timeSpentChargingSec = 0;

                if (energyCharged > 0) {
                    timeSpentChargingSec = (long) (energyCharged / hubPowerWatts);
                    timeSpentChargingSec += 180; // + 3 minuti (parcheggio, pagamento, cavo)
                }

                // Il tempo scorre mentre l'auto è ferma a caricare!
                currentTime = currentTime.plusSeconds(timeSpentChargingSec);

                // Modifica 3: Salviamo l'orario di ripartenza nel nodo
                if (!Objects.equals(hub.getDepartureTime(), currentTime)) {
                    scoreDirector.beforeVariableChanged(hub, "departureTime");
                    hub.setDepartureTime(currentTime);
                    scoreDirector.afterVariableChanged(hub, "departureTime");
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

            RoadSegmentData finalSegment = roadNetwork.segment(previousNode, destination);

            double finalLegConsumption = energyModel.computeEnergyJ(finalSegment, vehicleModel);
            // L'energia residua finale sarà: Energia alla ripartenza dall'ultimo Hub - Consumo ultimo tratto
            // Nota: Se non ci sono stop, è Energia Iniziale - Consumo Totale.

            // Qui salviamo il CONSUMO TOTALE stimato per fini di ottimizzazione (Soft Score)
            // (È una metrica aggregata, non lo stato puntuale della batteria)
            double energyAtDest = currentEnergyJ - finalLegConsumption;
            LocalDateTime arrivalAtDest = currentTime.plusSeconds((long) finalSegment.getTravelTimeSeconds());

            // 4. Salvataggio sulla VehicleRoute
            // Notifichiamo Timefold solo se il valore è cambiato per evitare loop infiniti
            if (route.getEnergyAtDestination() == null || !route.getEnergyAtDestination().equals(energyAtDest)) {
                scoreDirector.beforeVariableChanged(route, "energyAtDestination");
                route.setEnergyAtDestination(energyAtDest);
                scoreDirector.afterVariableChanged(route, "energyAtDestination");
            }

            if (route.getArrivalTimeAtDestination() == null || !route.getArrivalTimeAtDestination().equals(arrivalAtDest)) {
                scoreDirector.beforeVariableChanged(route, "arrivalTimeAtDestination");
                route.setArrivalTimeAtDestination(arrivalAtDest);
                scoreDirector.afterVariableChanged(route, "arrivalTimeAtDestination");
            }
        }

    }
}

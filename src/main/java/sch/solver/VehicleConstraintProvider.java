package sch.solver;

import ai.timefold.solver.core.api.score.buildin.hardsoftlong.HardSoftLongScore;
import ai.timefold.solver.core.api.score.stream.Constraint;
import ai.timefold.solver.core.api.score.stream.ConstraintFactory;
import ai.timefold.solver.core.api.score.stream.ConstraintProvider;
import sch.domain.Hub;
import sch.domain.RoutingParams;
import sch.domain.Stop;
import sch.domain.VehicleRoute;

public class VehicleConstraintProvider implements ConstraintProvider {

    private static final double HUB_LOAD_PERCENTAGE_LIMIT = 0.90;

    @Override
    public Constraint[] defineConstraints(ConstraintFactory factory) {
        return new Constraint[] {
                // --- HARD CONSTRAINTS (Vincoli inviolabili) ---
                batteryRanOut(factory),
                destinationBatteryRanOut(factory),
                maxStopsExceeded(factory),
                hubOverloadProtection(factory),

                // --- SOFT CONSTRAINTS (Obiettivi di ottimizzazione) ---
                minimizeEnergyConsumption(factory),
                minimizeStops(factory)
        };
    }

    /**
     * SOFT: Penalizza ogni fermata aggiunta alla rotta.
     * Meno fermate = Score più alto (più vicino a 0).
     * Questo spinge il solver a tagliare le fermate non necessarie per la ricarica.
     */
    Constraint minimizeStops(ConstraintFactory factory) {
        return factory.forEach(VehicleRoute.class)
                .penalizeLong(HardSoftLongScore.ONE_SOFT,
                        route -> route.getStops().size())
                .asConstraint("Minimize number of stops");
    }

    /**
     * HARD: Hub Overload Protection.
     * Verifica che (CaricoBase + RicaricaVeicolo) <= (CapacitàTotale * 0.90)
     */
    Constraint hubOverloadProtection(ConstraintFactory factory) {
        return factory.forEach(Hub.class)
                // Filtriamo solo gli Hub che sono stati visitati e calcolati
                .filter(hub -> hub.getEnergyChargedByVehicle() != null)
                .filter(hub -> {
                    double maxAllowed = hub.getTotalEnergyCapacityJ() * HUB_LOAD_PERCENTAGE_LIMIT;
                    double currentTotalLoad = hub.getCurrentBaseLoadJ() + hub.getEnergyChargedByVehicle();

                    // Il vincolo scatta se superiamo il limite
                    return currentTotalLoad > maxAllowed;
                })
                .penalizeLong(HardSoftLongScore.ONE_HARD,
                        hub -> {
                            double maxAllowed = hub.getTotalEnergyCapacityJ() * HUB_LOAD_PERCENTAGE_LIMIT;
                            double currentTotalLoad = hub.getCurrentBaseLoadJ() + hub.getEnergyChargedByVehicle();

                            // Penalità proporzionale all'eccesso (diviso 1000 per gestire la scala dei Joule)
                            return (long) ((currentTotalLoad - maxAllowed) / 1000.0);
                        })
                .asConstraint("Hub Overload Protection");
    }

    /**
     * HARD: Controlla se il veicolo arriva al deposito finale con batteria < 0.
     * Legge la shadow variable sulla VehicleRoute.
     */
    Constraint destinationBatteryRanOut(ConstraintFactory factory) {
        return factory.forEach(VehicleRoute.class)
                // Filtriamo solo le rotte che hanno il calcolo energetico completato
                .filter(route -> route.getEnergyAtDestination() != null)
                // Se l'energia è negativa, abbiamo fallito
                .filter(route -> route.getEnergyAtDestination() < 0.0)
                .penalizeLong(HardSoftLongScore.ONE_HARD,
                        route -> {
                            // Penalità proporzionale ai Joule mancanti
                            // Usiamo Math.abs per trasformare il numero negativo in penalità positiva
                            return (long) Math.abs(route.getEnergyAtDestination());
                        })
                .asConstraint("Destination Battery Ran Out");
    }

    /**
     * HARD: Il veicolo non deve mai arrivare a una fermata con batteria < 0.
     * Usa penalizeLong perché l'energia è un long.
     */
    Constraint batteryRanOut(ConstraintFactory factory) {
        // Usiamo Hub.class direttamente.
        // Timefold cercherà nella Solution tutte le @PlanningEntity di tipo Hub.
        return factory.forEach(Hub.class)
                .filter(hub -> {
                    // Controlli di sicurezza anti-NullPointerException
                    if (hub.getEnergyOnArrival() == null) return false;
                    // Il vincolo scatta se l'energia è negativa (anche di poco)
                    return hub.getEnergyOnArrival() < 0.0;
                })
                .penalizeLong(HardSoftLongScore.ONE_HARD,
                        hub -> {
                            double deficit = Math.abs(hub.getEnergyOnArrival());
                            // Penalità proporzionale a quanto siamo andati sotto zero
                            return (long) Math.ceil(deficit * 1000); // Scala a milliJoule per evitare zeri
                        })
                .asConstraint("Stop Battery Ran Out");
    }

    /**
     * HARD: Numero massimo di fermate per rotta.
     */
    Constraint maxStopsExceeded(ConstraintFactory factory) {
        return factory.forEach(VehicleRoute.class)
                .join(RoutingParams.class)
                .filter((route, params) -> route.getStops().size() > params.getMaxStopsDesired())
                .penalizeLong(HardSoftLongScore.ONE_HARD,
                        (route, params) -> {
                            // Anche qui restituiamo un long per coerenza con lo Score type
                            return (long) (route.getStops().size() - params.getMaxStopsDesired());
                        })
                .asConstraint("Max stops exceeded");
    }

    /**
     * SOFT: Minimizza il consumo totale di energia.
     * Usa penalizeLong per gestire valori in Joule potenzialmente alti.
     */
    Constraint minimizeEnergyConsumption(ConstraintFactory factory) {
        return factory.forEach(VehicleRoute.class)
                .filter(route -> route.getEnergyStats() != null)
                .penalizeLong(HardSoftLongScore.ONE_SOFT,
                        route -> route.getEnergyStats().totalEnergyConsumedJ().longValue())
                .asConstraint("Minimize Energy Consumption");
    }
}
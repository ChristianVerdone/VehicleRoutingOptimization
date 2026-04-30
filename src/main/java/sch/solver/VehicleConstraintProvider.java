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
                avoidBlacklistedHubs(factory),

                // --- SOFT CONSTRAINTS (Obiettivi di ottimizzazione) ---
                minimizeEnergyConsumption(factory),
                minimizeStops(factory),
                minimizeChargingTime(factory)
        };
    }

    /**
     * HARD: Banna gli Hub che sono stati inseriti nella Blacklist per trovare rotte alternative.
     */
    Constraint avoidBlacklistedHubs(ConstraintFactory factory) {
        return factory.forEach(Hub.class)
                // Filtriamo solo gli Hub che il solver sta provando a usare
                .filter(hub -> hub.getEnergyChargedByVehicle() != null && hub.getEnergyChargedByVehicle() > 0)
                // Uniamo i parametri di routing per leggere la blacklist
                .join(RoutingParams.class)
                // Il vincolo scatta se l'ID dell'hub è nella blacklist
                .filter((hub, params) -> params.getBlacklistedHubIds().contains(hub.getId()))
                // Penalità drastica e immediata
                .penalizeLong(HardSoftLongScore.ONE_HARD, (hub, params) -> 1000L)
                .asConstraint("Avoid Blacklisted Hubs");
    }

    /**
     * SOFT: Minimizza il tempo di sosta alla colonnina.
     * Dato che il tempo di sosta è proporzionale all'energia ricaricata,
     * penalizziamo la quantità di Joule prelevata.
     * Questo spinge il solver a scegliere percentuali di ricarica (es. 20% o 40%)
     * invece del 100% se sono sufficienti per raggiungere la destinazione.
     */
    Constraint minimizeChargingTime(ConstraintFactory factory) {
        return factory.forEach(Hub.class)
                // Filtriamo solo gli Hub in cui abbiamo effettivamente caricato qualcosa
                .filter(hub -> hub.getEnergyChargedByVehicle() != null && hub.getEnergyChargedByVehicle() > 0)
                .penalizeLong(HardSoftLongScore.ONE_SOFT,
                        hub -> {
                            // Dividiamo per 1000 per convertire in kiloJoule e avere uno score più leggibile,
                            // mantenendo comunque una pressione costante verso il risparmio di tempo/energia.
                            return (long) (hub.getEnergyChargedByVehicle() / 1000.0);
                        })
                .asConstraint("Minimize Charging Time");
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
     * Verifica che (CaricoBasePrevisto + RicaricaVeicolo) <= (CapacitàTotale * 0.90)
     * Il CaricoBasePrevisto è calcolato dinamicamente dalla OccupancyCurve usando l'interpolazione lineare al minuto esatto di arrivo.
     */
    Constraint hubOverloadProtection(ConstraintFactory factory) {
        return factory.forEach(Hub.class)
                // Filtriamo solo gli Hub visitati, calcolati e con una curva e orario definiti
                .filter(hub -> hub.getEnergyChargedByVehicle() != null
                               && hub.getArrivalTime() != null
                               && hub.getOccupancyCurve() != null)
                .filter(hub -> {
                    double maxAllowed = hub.getTotalEnergyCapacityJ() * HUB_LOAD_PERCENTAGE_LIMIT;

                    // Estraiamo ora e minuti dall'orario di arrivo
                    int hour = hub.getArrivalTime().getHour();
                    int minute = hub.getArrivalTime().getMinute();

                    // 1. Ottieni la percentuale di occupazione interpolata al minuto esatto
                    double occupancyPercentage = hub.getOccupancyCurve().getExactOccupancy(hour, minute);

                    // 2. Calcola il carico base in Joule a partire dalla percentuale
                    // Nota: assumo che la lista contenga valori da 0 a 100. Se contiene valori da 0.0 a 1.0, rimuovi "/ 100.0"
                    double currentBaseLoadJ = hub.getTotalEnergyCapacityJ() * (occupancyPercentage / 100.0);

                    // 3. Somma il carico base stimato all'energia che preleverà il veicolo
                    double currentTotalLoad = currentBaseLoadJ + hub.getEnergyChargedByVehicle();

                    // Il vincolo scatta se superiamo il limite
                    return currentTotalLoad > maxAllowed;
                })
                .penalizeLong(HardSoftLongScore.ONE_HARD,
                        hub -> {
                            double maxAllowed = hub.getTotalEnergyCapacityJ() * HUB_LOAD_PERCENTAGE_LIMIT;

                            int hour = hub.getArrivalTime().getHour();
                            int minute = hub.getArrivalTime().getMinute();

                            double occupancyPercentage = hub.getOccupancyCurve().getExactOccupancy(hour, minute);
                            double currentBaseLoadJ = hub.getTotalEnergyCapacityJ() * (occupancyPercentage / 100.0);

                            double currentTotalLoad = currentBaseLoadJ + hub.getEnergyChargedByVehicle();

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
     * SOFT: Minimizza il consumo energetico totale del viaggio.
     * Calcoliamo l'energia fisica bruciata per muovere il veicolo.
     */
    Constraint minimizeEnergyConsumption(ConstraintFactory factory) {
        return factory.forEach(VehicleRoute.class)
                .filter(route -> route.getEnergyAtDestination() != null && route.getVehicleModel() != null)
                .penalizeLong(HardSoftLongScore.ONE_SOFT, route -> {
                    // Batteria alla partenza
                    double startEnergy = route.getVehicleModel().getCurrentEnergyJ();
                    // Batteria all'arrivo a destinazione
                    double endEnergy = route.getEnergyAtDestination();

                    // Sommiamo tutta l'energia ricaricata negli Hub durante questo percorso
                    double totalRecharged = 0.0;
                    if (route.getStops() != null) {
                        for (Stop stop : route.getStops()) {
                            if (stop instanceof Hub) {
                                Hub hub = (Hub) stop;
                                if (hub.getEnergyChargedByVehicle() != null) {
                                    totalRecharged += hub.getEnergyChargedByVehicle();
                                }
                            }
                        }
                    }

                    // Il vero consumo lordo del motore:
                    // (Quello che avevamo + Quello che abbiamo aggiunto) - Quello che ci resta
                    double grossConsumedEnergy = (startEnergy + totalRecharged) - endEnergy;

                    // Misura di sicurezza: evitiamo che per microscopici arrotondamenti
                    // dei double il valore diventi < 0
                    if (grossConsumedEnergy < 0) {
                        grossConsumedEnergy = 0;
                    }

                    // Dividiamo per 10.000 per avere uno score leggibile
                    return (long) (grossConsumedEnergy / 10000.0);
                })
                .asConstraint("Minimize Total Energy Consumption");
    }
}
package sch.solver;

import ai.timefold.solver.core.api.solver.SolverManager;
import ai.timefold.solver.core.api.solver.SolverStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import sch.domain.Hub;
import sch.domain.RoutingParams;
import sch.domain.SOptSolution;
import sch.domain.Stop;
import sch.domain.VehicleRoute;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;

@ApplicationScoped
public class SOptSolver {

    @Inject
    SolverManager<SOptSolution, String> solverManager;

    @Inject
    SolverJobStore store;

    @Inject
    ExecutorService executor;

    // Array per nominare le soluzioni
    private static final String[] OPTION_LETTERS = {"A", "B", "C"};

    public void startSolving(String jobId, SOptSolution initialProblem) {
        store.markSolving(jobId);

        executor.submit(() -> {
            try {
                // Teniamo traccia degli Hub vietati man mano che li troviamo
                Set<String> cumulativeBlacklist = new HashSet<>();

                for (int i = 0; i < OPTION_LETTERS.length; i++) {
                    String optionLetter = OPTION_LETTERS[i];
                    String runId = jobId + "_run_" + optionLetter;
                    String solutionId = jobId + "_Option_" + optionLetter;

                    // 1. Riprendiamo il problema VERGINE iniziale per evitare sovrapposizioni di memoria
                    SOptSolution currentProblem = new SOptSolution(initialProblem);
                    currentProblem.setSolutionId(solutionId);

                    // 2. Iniettiamo i parametri con la Blacklist cumulativa
                    RoutingParams nextParams = new RoutingParams(initialProblem.getRoutingParams());
                    nextParams.setBlacklistedHubIds(new HashSet<>(cumulativeBlacklist));
                    currentProblem.setRoutingParams(nextParams);

                    // 3. Eseguiamo il solver (ASSOLUTAMENTE NESSUN .withBestSolutionConsumer qui!)
                    SOptSolution solvedRun = solverManager.solveBuilder()
                            .withProblemId(runId)
                            .withProblem(currentProblem)
                            .withExceptionHandler((id, throwable) -> {
                                System.err.println("Errore in Timefold durante la run: " + id);
                                throwable.printStackTrace();
                            })
                            .run()
                            .getFinalBestSolution(); // Attendiamo la fine del calcolo

                    // 4. Salviamo SOLO la versione finale e definitiva
                    solvedRun.setSolutionId(solutionId);
                    store.addSolution(jobId, solvedRun);

                    // 5. Estraiamo gli Hub usati in questo giro e li aggiungiamo alla lista nera
                    Set<String> usedHubIds = extractUsedHubIds(solvedRun);
                    if (usedHubIds.isEmpty()) {
                        break; // Se non ha usato Hub, è andato dritto. Inutile cercare varianti.
                    }
                    cumulativeBlacklist.addAll(usedHubIds);
                }

                store.markCompleted(jobId);

            } catch (Exception e) {
                store.markFailed(jobId);
                e.printStackTrace();
            }
        });
    }

    // Helper corretto con conversione String sicura
    private Set<String> extractUsedHubIds(SOptSolution solution) {
        Set<String> usedHubs = new HashSet<>();
        if (solution.getVehicleRouteList() == null) return usedHubs;

        for (VehicleRoute route : solution.getVehicleRouteList()) {
            if (route.getStops() == null) continue;
            for (Stop stop : route.getStops()) {
                if (stop instanceof Hub) {
                    // Convertiamo l'ID in String per matchare la Blacklist!
                    usedHubs.add(String.valueOf(((Hub) stop).getId()));
                }
            }
        }
        return usedHubs;
    }

    // Nuovo Helper per creare una copia davvero pulita per Timefold
    private SOptSolution createCleanCloneForNextRun(SOptSolution solved, SOptSolution original) {
        SOptSolution clean = new SOptSolution();
        // Copiamo i riferimenti immutabili dall'originale
        clean.setRoadNetwork(original.getRoadNetwork());
        clean.setDistanceMatrix(original.getDistanceMatrix());
        clean.setRoutingParams(solved.getRoutingParams()); // Manteniamo gli ultimi parametri (con la blacklist)

        // Creiamo NUOVE liste per le entità di planning
        clean.setStopList(new java.util.ArrayList<>(original.getStopList()));
        clean.setVehicleRouteList(new java.util.ArrayList<>(original.getVehicleRouteList()));

        // Svuotiamo le variabili di planning dalle nuove liste
        for (VehicleRoute route : clean.getVehicleRouteList()) {
            route.setStops(new java.util.ArrayList<>());
            route.setEnergyAtDestination(null);
            route.setArrivalTimeAtDestination(null);
        }
        for (Stop stop : clean.getStopList()) {
            if (stop instanceof Hub) {
                Hub hub = (Hub) stop;
                hub.setArrivalTime(null);
                hub.setEnergyOnArrival(null);
                hub.setEnergyChargedByVehicle(null);
                hub.setTargetChargePercentage(null);
            }
        }

        return clean;
    }

    public SOptSolution getSolution(String jobId) {
        return store.getSolution(jobId);
    }

    public List<SOptSolution> getSolutions(String jobId) {
        return store.getSolutions(jobId);
    }

    public SolverJobStatus getStatus(String jobId) {
        SolverJobStatus storeStatus = store.getStatus(jobId);

        if (storeStatus == SolverJobStatus.COMPLETED || storeStatus == SolverJobStatus.FAILED) {
            return storeStatus;
        }

        boolean isRunningInTimefold = false;
        // Aggiornato per cercare _run_A, _run_B, _run_C
        for (String letter : OPTION_LETTERS) {
            if (solverManager.getSolverStatus(jobId + "_run_" + letter) != SolverStatus.NOT_SOLVING) {
                isRunningInTimefold = true;
                break;
            }
        }

        if (!isRunningInTimefold && storeStatus == SolverJobStatus.SOLVING) {
            return SolverJobStatus.COMPLETED;
        }

        return SolverJobStatus.SOLVING;
    }

    public void stopSolving(String jobId) {
        // Aggiornato per fermare _run_A, _run_B, _run_C
        for (String letter : OPTION_LETTERS) {
            solverManager.terminateEarly(jobId + "_run_" + letter);
        }
        store.markCompleted(jobId);
    }
}
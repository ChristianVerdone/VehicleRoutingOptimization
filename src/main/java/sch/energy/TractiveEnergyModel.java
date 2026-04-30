package sch.energy;

import jakarta.enterprise.context.ApplicationScoped;
import sch.domain.VehicleModel;

@ApplicationScoped
public class TractiveEnergyModel {

    // Costanti fisiche
    private static final double GRAVITY = 9.81;
    private static final double AIR_DENSITY = 1.225;

    private static final double REGEN_EFFICIENCY = 0.70; //ridotto per riflettere perdite reali
    private static final double MAX_REGEN_POWER_W = 50_000;

    public double computeEnergyJ(RoadSegmentData segment, VehicleModel vehicle) {

        double massKg = vehicle.getMassKg();
        double cr = vehicle.getRollingResistanceCoeff();
        double cda = vehicle.getCda();

        double length = segment.getLengthMeters();
        double avgSpeed = segment.getAvgSpeedMps();
        double travelTime = segment.getTravelTimeSeconds();

        double effectiveSpeed = Math.max(avgSpeed, 8.0);

        double sinA = Math.sin(segment.getSlopeRadians());
        double cosA = Math.cos(segment.getSlopeRadians());

        double fRolling = massKg * GRAVITY * cr * cosA;
        double fAero = 0.5 * AIR_DENSITY * cda * effectiveSpeed * effectiveSpeed;

        if (avgSpeed < 8.3) {
            fAero *= 0.3;
        }

        double fSlope = massKg * GRAVITY * sinA;
        double fTractive = fRolling + fAero + fSlope;

        double efficiency;
        if (avgSpeed < 8.0) efficiency = 0.75;
        else if (avgSpeed < 20.0) efficiency = 0.85;
        else efficiency = 0.80;

        double workJoules = fTractive * length;

        double totalEnergy;
        if (workJoules >= 0) {
            totalEnergy = workJoules / efficiency;
        } else {
            double regenEnergy = workJoules * REGEN_EFFICIENCY;
            double maxRegenEnergy = MAX_REGEN_POWER_W * travelTime;
            totalEnergy = Math.max(regenEnergy, -maxRegenEnergy);
        }

        return totalEnergy;
    }
}

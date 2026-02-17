package sch.energy;

public class RoadSegmentData {

    private final double lengthMeters;
    private final double avgSpeedMps;
    private final double slopeRadians;
    private long energyReqJ;

    public RoadSegmentData(double lengthMeters,
                           double avgSpeedMps,
                           double slopeRadians,
                           long energyReqJ) {
        this.lengthMeters = lengthMeters;
        this.avgSpeedMps = avgSpeedMps;
        this.slopeRadians = slopeRadians;
        this.energyReqJ = energyReqJ;
    }

    public long getEnergyReqJ() {
        return energyReqJ;
    }

    public double getLengthMeters() {
        return lengthMeters;
    }

    public double getAvgSpeedMps() {
        return avgSpeedMps;
    }

    public double getSlopeRadians() {
        return slopeRadians;
    }

    public double getTravelTimeSeconds() {
        return lengthMeters / avgSpeedMps;
    }

    public void setEnergyReqJ(long energyJ) {
        this.energyReqJ = energyJ;
    }
}

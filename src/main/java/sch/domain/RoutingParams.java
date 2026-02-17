package sch.domain;

public class RoutingParams {

    private int maxStopsDesired;

    private int desiredMaxSocAtDestination;

    public RoutingParams() {
    }

    public RoutingParams(int maxStopsDesired) {
        this.maxStopsDesired = maxStopsDesired;
    }

    public int getMaxStopsDesired() {
        return maxStopsDesired;
    }

    public void setMaxStopsDesired(int maxStopsDesired) {
        this.maxStopsDesired = maxStopsDesired;
    }

    public double getDesiredMaxSocAtDestination() {
        return desiredMaxSocAtDestination;
    }
}

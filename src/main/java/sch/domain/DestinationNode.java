package sch.domain;

public class DestinationNode implements RouteNode {

    private Location location;

    public DestinationNode() {
        // richiesto da Jackson
    }

    public DestinationNode(Location location) {
        this.location = location;
    }

    @Override
    public String getNodeId() {
        return "DEST";
    }

    @Override
    public Location getLocation() {
        if (location == null) {
            throw new IllegalStateException("DestinationNode.location is null");
        }
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    @Override
    public boolean isDestination() {
        return true;
    }
}

package com.jxfs.general;

import java.util.Objects;

/**
 * The JxfsStatus object delivers status information for J/XFS.
 * Each Device Service has such an object. A copy of this is returned from the getStatus() method.
 * The contents of this object reflects the Device Service status at the time when the object was returned.
 */
public class JxfsStatus extends JxfsType implements Cloneable {

    private boolean open;
    private boolean claimPending;
    private boolean claimed;
    private boolean busy;
    private boolean hardwareError;
    private boolean userActionError;
    private boolean powerSave;
    private boolean manipulated;

    /**
     * Constructs a new status. Any property is false.
     */
    public JxfsStatus() {
    }

    /**
     * Sets the corresponding property.
     * @param propertyName The name of the property to set.
     * @param value The value to set.
     * @throws IllegalArgumentException if the property name is unknown.
     */
    public void setProperty(String propertyName, boolean value) {
        switch (propertyName) {
            case "open": this.open = value; break;
            case "claimPending": this.claimPending = value; break;
            case "claimed": this.claimed = value; break;
            case "busy": this.busy = value; break;
            case "hardwareError": this.hardwareError = value; break;
            case "userActionError": this.userActionError = value; break;
            case "powerSave": this.powerSave = value; break;
            case "manipulated": this.manipulated = value; break;
            default:
                throw new IllegalArgumentException("Unknown property: " + propertyName);
        }
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isClaimPending() {
        return claimPending;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public boolean isBusy() {
        return busy;
    }

    public boolean isHardwareError() {
        return hardwareError;
    }

    public boolean isUserActionError() {
        return userActionError;
    }

    public boolean isWorking() {
        return !hardwareError && open;
    }

    public boolean isPowerSave() {
        return powerSave;
    }

    public boolean isManipulated() {
        return manipulated;
    }

    @Override
    public JxfsType copy() {
        JxfsStatus newStatus = new JxfsStatus();
        newStatus.open = this.open;
        newStatus.claimPending = this.claimPending;
        newStatus.claimed = this.claimed;
        newStatus.busy = this.busy;
        newStatus.hardwareError = this.hardwareError;
        newStatus.userActionError = this.userActionError;
        newStatus.powerSave = this.powerSave;
        newStatus.manipulated = this.manipulated;
        return newStatus;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        JxfsStatus that = (JxfsStatus) o;
        return open == that.open &&
               claimPending == that.claimPending &&
               claimed == that.claimed &&
               busy == that.busy &&
               hardwareError == that.hardwareError &&
               userActionError == that.userActionError &&
               powerSave == that.powerSave &&
               manipulated == that.manipulated;
    }

    @Override
    public int hashCode() {
        return Objects.hash(open, claimPending, claimed, busy, hardwareError, userActionError, powerSave, manipulated);
    }

    @Override
    public String toString() {
        return "JxfsStatus{" +
                "open=" + open +
                ", claimPending=" + claimPending +
                ", claimed=" + claimed +
                ", busy=" + busy +
                ", hardwareError=" + hardwareError +
                ", userActionError=" + userActionError +
                ", powerSave=" + powerSave +
                ", manipulated=" + manipulated +
                '}';
    }
}

package com.seaz.wdmlib.event;

/** Something that happened, told to every listener of {@link EventBus} that asked for exactly this class. */
public abstract class Event {

    /** Whether something happens although the game would decide otherwise. */
    public enum Result {
        DENY,
        DEFAULT,
        ALLOW
    }

    private boolean canceled;

    public boolean isCanceled() {
        return canceled;
    }

    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }
}

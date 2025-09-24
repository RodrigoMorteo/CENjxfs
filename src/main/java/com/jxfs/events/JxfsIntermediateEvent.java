package com.jxfs.events;

import java.io.Serializable;

/**
 * An Intermediate Event is sent if intermediate results of an operation have to be sent to the application. This can
 * either be to inform the application of some conditions specific to the operation (e.g. if a cash dispense command
 * has to be delayed for a couple of minutes) or to deliver intermediate data (e.g. the keystrokes pressed by the user).
 * It is sent only to the Device Control which started the operation.
 */
public class JxfsIntermediateEvent extends JxfsEvent {
    private final int operationID;
    private final int identificationID;
    private final int reason;
    private final Serializable data;

    /**
     * Constructor for this Event. the ‘data’ variable is set to null.
     */
    public JxfsIntermediateEvent(Object source, int operationID, int identificationID, int reason) {
        this(source, operationID, identificationID, reason, null);
    }

    /**
     * Constructor for this Event with complete parameters
     */
    public JxfsIntermediateEvent(Object source, int operationID, int identificationID, int reason, Serializable data) {
        super(source);
        this.operationID = operationID;
        this.identificationID = identificationID;
        this.reason = reason;
        this.data = data;
    }

    /**
     * The id number for the operation type.
     * One of the constant definitions showing which type of operation the event is related to.
     * @return The operation ID.
     */
    public int getOperationID() {
        return operationID;
    }

    /**
     * The id which was given by the operation method to the application, -1 if not used.
     * @return The identification ID.
     */
    public int getIdentificationID() {
        return identificationID;
    }

    /**
     * Specifies what the reason for this event was (e.g. JXFS_I_CDR_DISPENSE_DELAYED).
     * @return The reason code.
     */
    public int getReason() {
        return reason;
    }

    /**
     * Contains the optionally added data for the application or null. If it is not a Java base data type then the
     * object stored here should should be a subclass of JxfsType.
     * @return The optional data object.
     */
    public Serializable getData() {
        return data;
    }
} 
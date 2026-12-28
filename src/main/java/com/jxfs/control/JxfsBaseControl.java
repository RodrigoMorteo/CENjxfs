package com.jxfs.control;

/**
 * Concrete base Device Control class defined by CEN CWA 16008-1.
 *
 * <p>Extends {@link AbstractJxfsBaseControl} and provides a public no-argument constructor
 * so {@link com.jxfs.general.JxfsDeviceManager} can instantiate it dynamically as the
 * default Device Control when no device-specific control class is configured.</p>
 */
public class JxfsBaseControl extends AbstractJxfsBaseControl {

    /**
     * Constructs a new unregistered {@code JxfsBaseControl}.
     */
    public JxfsBaseControl() {
        super();
    }
}

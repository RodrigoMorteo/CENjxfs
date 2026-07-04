package com.jxfs.events;

import java.io.Serializable;

public interface IJxfsKeyValueChangeListener {
    /**
     * Called when the value for a key changes.
     * @param key The key that changed.
     * @param value The new value for the key.
     */
    void keyValueChangeOccurred(String key, Serializable value);
}

package com.jxfs.general;

import java.io.Serializable;
import java.util.Objects;

/**
 * This class can be used in cases where just a simple serializable data element is required, in order to avoid the
 * proliferation of JxfsType subclasses.
 */
public final class JxfsBasicType extends JxfsType {
    private final Serializable value;

    public JxfsBasicType(Serializable value) {
        this.value = value;
    }

    public Serializable getValue() {
        return this.value;
    }

    public JxfsType copy() {
        return new JxfsBasicType(this.value);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } else if (o != null && this.getClass() == o.getClass()) {
            JxfsBasicType that = (JxfsBasicType)o;
            return Objects.equals(this.value, that.value);
        } else {
            return false;
        }
    }

    public int hashCode() {
        return Objects.hash(new Object[]{this.value});
    }

    public String toString() {
        return "JxfsBasicType{value=" + this.value + "}";
    }
}

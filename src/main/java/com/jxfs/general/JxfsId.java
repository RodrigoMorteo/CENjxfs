package com.jxfs.general;

import java.util.Objects;

/**
 * Helper class which only contains information about a LogListener.
 * It contains a description (as returned by the corresponding LogListener) as well as an integer id which is set to a
 * unique value from the JxfsLogger in order to clearly identify this LogListener. Instances of class JxfsID
 * are unique within the VM where they are created.
 */
public final class JxfsId extends JxfsType {
    private final int id;
    private final String description;

    public JxfsId(int id, String description) {
        this.id = id;
        this.description = description;
    }

    public int getId() {
        return this.id;
    }

    public String getDescription() {
        return this.description;
    }

    public String toString() {
        return "JxfsId{id=" + this.id + ", description='" + this.description + "'}";
    }

        public JxfsType copy() {
        return new JxfsId(this.id, this.description);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } else if (o != null && this.getClass() == o.getClass()) {
            JxfsId jxfsId = (JxfsId)o;
            return this.id == jxfsId.id && Objects.equals(this.description, jxfsId.description);
        } else {
            return false;
        }
    }

    public int hashCode() {
        return Objects.hash(new Object[]{this.id, this.description});
    }
}

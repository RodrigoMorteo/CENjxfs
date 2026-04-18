package com.jxfs.general;

import java.util.Objects;

/**
 * This class is used to store version information about a J/XFS component.
 * It includes version numbers for the vendor's implementation and the J/XFS standard,
 * as well as a description string.
 */
public class JxfsVersion extends JxfsType {
    private final int vendorMajor;
    private final int vendorMinor;
    private final int vendorBuild;
    private final int jxfsMajor;
    private final int jxfsMinor;
    private final String description;

    public JxfsVersion(int vendorMajor, int vendorMinor, int vendorBuild, int jxfsMajor, int jxfsMinor, String description) {
        this.vendorMajor = vendorMajor;
        this.vendorMinor = vendorMinor;
        this.vendorBuild = vendorBuild;
        this.jxfsMajor = jxfsMajor;
        this.jxfsMinor = jxfsMinor;
        this.description = description;
    }

    /**
     * Return the major release number of the vendor’s implementation.
     * @return the major release number.
     */
    public int getVendorMajor() {
        return this.vendorMajor;
    }

    /**
     * Return the minor release number of the vendor's implementation. The minor release number will be counted as
     * fractions from thousand. As an example the version 1.02 will have a minor number of 20.
     * @return the minor release number.
     */
    public int getVendorMinor() {
        return this.vendorMinor;
    }

    /**
     * Return the build number of the vendor’s implementation.
     * @return the build number.
     */
    public int getVendorBuild() {
        return this.vendorBuild;
    }

    /**
     * Return the major release number of the implemented J/XFS standard.
     * @return the major release number.
     */
    public int getJxfsMajor() {
        return this.jxfsMajor;
    }

    /**
     * Return the minor release number of the implemented J/XFS standard. The minor release number will be counted as
     * fractions from thousand. As an example the version 1.02 will have a minor number of 20.
     * @return the minor release number.
     */
    public int getJxfsMinor() {
        return this.jxfsMinor;
    }

    /**
     * Return a more detailed description about this object which should also be suitable to be printed out. So, the
     * format should be similar to “ACME Magnetic Stripe Reader Device Service 1.03 (c)1999 Acme corp.”
     * @return the description.
     */
    public String getDescription() {
        return this.description;
    }

    public JxfsType copy() {
        return new JxfsVersion(this.vendorMajor, this.vendorMinor, this.vendorBuild, this.jxfsMajor, this.jxfsMinor, this.description);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        } else if (o != null && this.getClass() == o.getClass()) {
            JxfsVersion that = (JxfsVersion)o;
            return this.vendorMajor == that.vendorMajor && this.vendorMinor == that.vendorMinor && this.vendorBuild == that.vendorBuild && this.jxfsMajor == that.jxfsMajor && this.jxfsMinor == that.jxfsMinor && Objects.equals(this.description, that.description);
        } else {
            return false;
        }
    }

    public int hashCode() {
        return Objects.hash(new Object[]{this.vendorMajor, this.vendorMinor, this.vendorBuild, this.jxfsMajor, this.jxfsMinor, this.description});
    }

    public String toString() {
        return "JxfsVersion{vendorMajor=" + this.vendorMajor + ", vendorMinor=" + this.vendorMinor + ", vendorBuild=" + this.vendorBuild + ", jxfsMajor=" + this.jxfsMajor + ", jxfsMinor=" + this.jxfsMinor + ", description='" + this.description + "'}";
    }
}

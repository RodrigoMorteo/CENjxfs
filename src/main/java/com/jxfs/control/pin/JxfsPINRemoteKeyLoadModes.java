package com.jxfs.control.pin;
/*
* This class provides properties and methods to query which remote key loading modes are supported by a secure PIN device service.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINRemoteKeyLoadModes extends JxfsType {
    /**
     * A deep copy of this object.
     */
    @Override
    public JxfsType copy() {
        return new JxfsPINRemoteKeyLoadModes();
    }
}
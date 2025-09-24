package com.jxfs.control.pin;
/*
* Data class that contains information on allowed uses for a key.
*/

import com.jxfs.general.JxfsType;

public class JxfsPINKeyUses extends JxfsType{
    @Override
    public JxfsType copy() {
        return new JxfsPINKeyUses();
    }
}
package com.example.beetle.block;

import com.example.beetle.core.Vessel;

/** Block chứa một {@link Vessel}: hũ nuôi, chai Kinshi, khay kén. */
public interface VesselHolder {
    Vessel.Kind kind();
    /** 0 với khay kén. */
    int volumeMl();
}

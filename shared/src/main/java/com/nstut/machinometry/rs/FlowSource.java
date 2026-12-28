package com.nstut.machinometry.rs;

/** Implemented by the two release-specific RS storage hooks. */
public interface FlowSource {
    NetworkFlow machinometry$flow();

    /** A public observer lost access. Discard every subscription without creating a new ledger. */
    void machinometry$discardFlow();
}

package com.nstut.machinometry.rs;

import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayOutputNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.security.SecurityDecisionProviderProxyNetworkNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PublicReadTest {
    @Test void poweredRelayWithoutSecurityPasses() {
        var relay = new RelayOutputNetworkNode(0);
        relay.setActive(true);
        assertFalse(Monitor.blocksPublicRead(relay));
    }

    @Test void relayForwardingSecurityBlocks() {
        var relay = new RelayOutputNetworkNode(0) {
            @Override public boolean isProviderActive() { return true; }
        };
        assertTrue(Monitor.blocksPublicRead(relay));
    }

    @Test void securityDeviceBlocksEvenWhenInactive() {
        var device = SecurityDecisionProviderProxyNetworkNode.activeSecurityDecisionProvider(
                (permission, actor) -> { throw new AssertionError("No player to authorize"); });
        assertTrue(Monitor.blocksPublicRead(device));
        device.setActive(false);
        assertFalse(device.isProviderActive());
        assertTrue(Monitor.blocksPublicRead(device));
    }
}

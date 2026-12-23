/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.onion;

import java.net.InetSocketAddress;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.anonet.anonetclient.onion.OnionProtocol.*;

class CellFormatTest {
    @Test void cellPreservesExactPayloadLength() {
        byte[] secret = new byte[32];
        var route = new OnionCircuit();
        route.addHop(new OnionCircuit.CircuitHop(new InetSocketAddress("127.0.0.1",1234),
                new byte[0],new OnionCrypto(secret,true),"test"));
        var frame = route.createRelayCell(RelayCommand.RELAY_DATA,1,new byte[]{42});
        assertEquals(CELL_SIZE,frame.toBytes().length);
        var decoded = OnionCell.fromBytes(frame.toBytes());
        assertArrayEquals(frame.getPayload(),decoded.getPayload());
        var receiver = new OnionCrypto(secret,false);
        var packet = RelayCell.fromPayload(receiver.decryptBackward(decoded.getPayload()));
        assertArrayEquals(new byte[]{42},packet.getData());
    }
}

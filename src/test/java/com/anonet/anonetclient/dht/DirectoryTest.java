/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.dht;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DirectoryTest {
    @Test void ipv4AndIpv6CanShareOneReply() {
        var v4 = new DhtContact(NodeId.random(),"127.0.0.1",12345);
        var v6 = new DhtContact(NodeId.random(),"::1",54000);
        var reply = DhtMessage.createNodes(9,NodeId.random(),List.of(v6,v4));
        var result = DhtMessage.fromBytes(reply.toBytes()).getContacts();
        assertEquals(v6.getAddress(),result.getFirst().getAddress());
        assertEquals(v4.getAddress(),result.getLast().getAddress());
    }

    @Test void aPeerCanMoveWithoutDuplicatingItsIdentity() {
        var table = new RoutingTable(NodeId.random());
        var other = NodeId.random();
        table.addContact(new DhtContact(other,"127.0.0.1",35000));
        table.addContact(new DhtContact(other,"127.0.0.2",48000));
        assertEquals(1,table.getTotalContacts());
        assertEquals(48000,table.getContact(other).orElseThrow().getPort());
    }

    @Test void closestResultsAgreeWithFullDistanceOrdering() {
        var table = new RoutingTable(NodeId.fromString("local"));
        for (int i = 1; i <= 500; i++)
            table.addContact(new DhtContact(NodeId.fromString("peer" + i),"127.0.0.1",i));
        var target = NodeId.fromString("alice");
        var expected = table.getAllContacts().stream()
                .sorted(Comparator.comparing(peer -> peer.getNodeId().xorDistance(target))).limit(12).toList();
        assertEquals(expected,table.getClosestContacts(target,12));
    }

    @Test void storageCapacityAndReplacement() {
        var storage = new DhtStorage();
        for (int i = 0; i <= 10000; i++) storage.store(NodeId.fromString("user" + i),new byte[]{1});
        assertEquals(10000,storage.size());
        var key = NodeId.fromString("user10");
        storage.store(key,new byte[]{2});
        storage.store(key,new byte[]{3},0);
        assertArrayEquals(new byte[]{2},storage.get(key).orElseThrow());
    }
}

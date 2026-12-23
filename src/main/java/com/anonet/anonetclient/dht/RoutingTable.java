/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.dht
 * Created by: Ashish Kushwaha on 02-02-2026 18:50
 * File: RoutingTable.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.dht;

import com.anonet.anonetclient.logging.AnonetLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RoutingTable {

    private static final AnonetLogger LOG = AnonetLogger.get(RoutingTable.class);

    private static final int NUM_BUCKETS = NodeId.ID_LENGTH_BITS;

    private final NodeId localNodeId;
    private final KBucket[] buckets;

    public RoutingTable(NodeId localNodeId) {
        this.localNodeId = localNodeId;
        this.buckets = new KBucket[NUM_BUCKETS];
        for (int i = 0; i < NUM_BUCKETS; i++) {
            buckets[i] = new KBucket(i);
        }
    }

    public NodeId getLocalNodeId() {
        return localNodeId;
    }

    public Optional<DhtContact> addContact(DhtContact contact) {
        if (contact.getNodeId().equals(localNodeId)) {
            return Optional.empty();
        }
        int bucketIndex = getBucketIndex(contact.getNodeId());
        Optional<DhtContact> displaced = buckets[bucketIndex].addOrUpdate(contact);
        if (displaced.isPresent()) {
            LOG.trace("Bucket %d full, returning oldest for ping check", bucketIndex);
        }
        return displaced;
    }

    public void removeContact(NodeId nodeId) {
        int bucketIndex = getBucketIndex(nodeId);
        buckets[bucketIndex].remove(nodeId);
        LOG.debug("Removed contact from bucket %d, nodeId=%s", bucketIndex, nodeId.toShortHex());
    }

    public void markSeen(NodeId nodeId) {
        int bucketIndex = getBucketIndex(nodeId);
        buckets[bucketIndex].markSeen(nodeId);
    }

    public Optional<DhtContact> getContact(NodeId nodeId) {
        int bucketIndex = getBucketIndex(nodeId);
        return buckets[bucketIndex].getContact(nodeId);
    }

    public List<DhtContact> getClosestContacts(NodeId target, int count) {
        List<DhtContact> allContacts = getAllContacts();
        allContacts.sort((a, b) -> {
            NodeId distA = a.getNodeId().xorDistance(target);
            NodeId distB = b.getNodeId().xorDistance(target);
            return distA.compareTo(distB);
        });

        return allContacts.subList(0, Math.min(count, allContacts.size()));
    }

    public List<DhtContact> getAllContacts() {
        List<DhtContact> all = new ArrayList<>();
        for (KBucket bucket : buckets) {
            all.addAll(bucket.getContacts());
        }
        return all;
    }

    public List<DhtContact> getStaleContacts() {
        List<DhtContact> stale = new ArrayList<>();
        for (KBucket bucket : buckets) {
            stale.addAll(bucket.getStaleContacts());
        }
        return stale;
    }

    public int getTotalContacts() {
        int total = 0;
        for (KBucket bucket : buckets) {
            total += bucket.size();
        }
        return total;
    }

    public KBucket getBucket(int index) {
        if (index < 0 || index >= NUM_BUCKETS) {
            throw new IndexOutOfBoundsException("Bucket index out of range: " + index);
        }
        return buckets[index];
    }

    public int getNumBuckets() {
        return NUM_BUCKETS;
    }

    public int getNonEmptyBucketCount() {
        int count = 0;
        for (KBucket bucket : buckets) {
            if (!bucket.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public void clear() {
        for (KBucket bucket : buckets) {
            bucket.clear();
        }
    }

    private int getBucketIndex(NodeId nodeId) {
        return localNodeId.getBucketIndex(nodeId);
    }

    @Override
    public String toString() {
        return "RoutingTable[localId=" + localNodeId.toShortHex() +
               ", contacts=" + getTotalContacts() +
               ", buckets=" + getNonEmptyBucketCount() + "/" + NUM_BUCKETS + "]";
    }
}

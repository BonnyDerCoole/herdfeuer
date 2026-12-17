package de.ron.herdfeuer.logic;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkGraphTest {
    @Test
    void emptyGraphHasNoComponents() {
        assertEquals(0, NetworkGraph.countComponents(0, List.of()));
    }

    @Test
    void isolatedNodesAreSeparateNetworks() {
        assertEquals(3, NetworkGraph.countComponents(3, List.of()));
        assertFalse(NetworkGraph.areConnected(3, List.of(), 0, 1));
    }

    @Test
    void directFireConnectionMergesNetworks() {
        List<int[]> edges = List.of(new int[]{0, 1});
        assertEquals(1, NetworkGraph.countComponents(2, edges));
        assertTrue(NetworkGraph.areConnected(2, edges, 0, 1));
    }

    @Test
    void waystonesChainFiresTogether() {
        // Node 0,1 = fires; 2,3 = waystones. Fire 0 -- waystone 2 -- waystone 3 -- fire 1.
        List<int[]> edges = new ArrayList<>();
        edges.add(new int[]{0, 2});
        edges.add(new int[]{2, 3});
        edges.add(new int[]{3, 1});
        assertEquals(1, NetworkGraph.countComponents(4, edges));
        assertTrue(NetworkGraph.areConnected(4, edges, 0, 1));
    }

    @Test
    void separateClustersStaySeparate() {
        List<int[]> edges = List.of(new int[]{0, 1}, new int[]{1, 2}, new int[]{3, 4});
        int[] ids = NetworkGraph.components(6, edges);
        assertEquals(ids[0], ids[1]);
        assertEquals(ids[1], ids[2]);
        assertEquals(ids[3], ids[4]);
        assertFalse(ids[0] == ids[3]);
        assertFalse(ids[5] == ids[0]);
        assertEquals(3, NetworkGraph.countComponents(6, edges));
    }

    @Test
    void rangeChecksUseSquaredDistance() {
        assertTrue(NetworkGraph.isWithinRange(0, 0, 0, 3, 4, 0, 5.0));
        assertFalse(NetworkGraph.isWithinRange(0, 0, 0, 3, 4, 0.1, 5.0));
        assertTrue(NetworkGraph.isWithinRange(0, 64, 0, 0, 80, 0, 16.0));
    }

    @Test
    void edgesAreOnlyAddedInsideRange() {
        List<int[]> edges = new ArrayList<>();
        assertTrue(NetworkGraph.addEdgeIfWithin(edges, 0, 1, 0, 64, 0, 4, 64, 0, 5));
        assertFalse(NetworkGraph.addEdgeIfWithin(edges, 0, 1, 0, 64, 0, 6, 64, 0, 5));
        assertFalse(NetworkGraph.addEdgeIfWithin(edges, 1, 1, 0, 64, 0, 0, 64, 0, 5));
        assertEquals(1, edges.size());
        assertArrayEquals(new int[]{0, 1}, edges.get(0));
    }
}

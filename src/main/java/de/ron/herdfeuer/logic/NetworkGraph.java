package de.ron.herdfeuer.logic;

import java.util.List;

/**
 * Pure graph helpers for connecting Herdfeuer nodes (burning fires and waystones).
 * Nodes are numbered 0..nodeCount-1. An edge is an int array {a, b}.
 */
public final class NetworkGraph {
    private NetworkGraph() {
    }

    public static boolean isWithinRange(double ax, double ay, double az, double bx, double by, double bz, double range) {
        double dx = ax - bx;
        double dy = ay - by;
        double dz = az - bz;
        return dx * dx + dy * dy + dz * dz <= range * range + 1.0E-9;
    }

    /**
     * Adds the edge {a, b} when both points are within range. Returns true when the edge was added.
     */
    public static boolean addEdgeIfWithin(List<int[]> edges, int a, int b, double ax, double ay, double az,
                                          double bx, double by, double bz, double range) {
        if (a == b || !isWithinRange(ax, ay, az, bx, by, bz, range)) {
            return false;
        }
        edges.add(new int[]{a, b});
        return true;
    }

    /**
     * Returns a component id for every node. Ids are 0..n-1 in order of the first node of each component.
     */
    public static int[] components(int nodeCount, List<int[]> edges) {
        int[] parent = new int[nodeCount];
        for (int i = 0; i < nodeCount; i++) {
            parent[i] = i;
        }
        for (int[] edge : edges) {
            if (edge.length < 2) {
                continue;
            }
            int a = edge[0];
            int b = edge[1];
            if (a < 0 || a >= nodeCount || b < 0 || b >= nodeCount) {
                continue;
            }
            union(parent, a, b);
        }
        int[] ids = new int[nodeCount];
        for (int i = 0; i < nodeCount; i++) {
            ids[i] = -1;
        }
        int nextId = 0;
        for (int i = 0; i < nodeCount; i++) {
            int root = find(parent, i);
            if (ids[root] == -1) {
                ids[root] = nextId++;
            }
            ids[i] = ids[root];
        }
        return ids;
    }

    public static int countComponents(int nodeCount, List<int[]> edges) {
        int[] ids = components(nodeCount, edges);
        int max = -1;
        for (int id : ids) {
            max = Math.max(max, id);
        }
        return max + 1;
    }

    public static boolean areConnected(int nodeCount, List<int[]> edges, int a, int b) {
        if (a < 0 || b < 0 || a >= nodeCount || b >= nodeCount) {
            return false;
        }
        return components(nodeCount, edges)[a] == components(nodeCount, edges)[b];
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static void union(int[] parent, int a, int b) {
        int ra = find(parent, a);
        int rb = find(parent, b);
        if (ra != rb) {
            parent[rb] = ra;
        }
    }
}

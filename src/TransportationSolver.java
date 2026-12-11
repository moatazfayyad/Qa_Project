import java.util.*;

/*
 * QA Project - Simple Solver
 * Methods:
 *   1) Linear Programming (2 variables, corner point method)
 *   2) Transportation (Northwest Corner / The Least Cost)
 *   3) Hungarian Algorithm (Assignment)
 *   4) Network Models (Shortest Path, Maximum Flow, Minimum Spanning Tree)
 */
public class TransportationSolver {

    static Scanner input = new Scanner(System.in);
    static final int INF = 1000000000; // a very big number

    // =====================================================
    //  Helper methods (read numbers safely)
    // =====================================================

    // reads a whole number between min and max, repeats if wrong
    static int readInt(String message, int min, int max) {
        while (true) {
            System.out.print(message);
            if (input.hasNextInt()) {
                int value = input.nextInt();
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Error: number must be between " + min + " and " + max);
            } else {
                System.out.println("Error: please enter a whole number");
                input.next(); // throw away the wrong input
            }
        }
    }

    // reads any decimal number, repeats if wrong
    static double readDouble(String message) {
        while (true) {
            System.out.print(message);
            if (input.hasNextDouble()) {
                return input.nextDouble();
            }
            System.out.println("Error: please enter a number");
            input.next(); // throw away the wrong input
        }
    }

    // prints a square or rectangular matrix
    static void printMatrix(int[][] m, int rows, int cols) {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                System.out.printf("%6d", m[i][j]);
            }
            System.out.println();
        }
    }

    // =====================================================
    //  MAIN MENU
    // =====================================================
    public static void main(String[] args) {
        int choice = 0;

        while (choice != 5) {
            System.out.println("\n==============================");
            System.out.println("        QBA SOLVER MENU       ");
            System.out.println("==============================");
            System.out.println("1. Linear Programming");
            System.out.println("2. Transportation Problem");
            System.out.println("3. Hungarian (Assignment)");
            System.out.println("4. Network Models");
            System.out.println("5. Exit");
            choice = readInt("Your choice: ", 1, 5);

            if (choice == 1) {
                linearProgramming();
            } else if (choice == 2) {
                transportation();
            } else if (choice == 3) {
                hungarian();
            } else if (choice == 4) {
                networkMenu();
            }
        }
        System.out.println("Goodbye!");
    }

    // =====================================================
    //  1) LINEAR PROGRAMMING (maximize, 2 variables)
    //     Max Z = c1*x + c2*y
    //     subject to: a1*x + a2*y <= b   and  x, y >= 0
    //     Method: find all corner points and pick the best
    // =====================================================
    static void linearProgramming() {
        System.out.println("\n--- Linear Programming (Maximize) ---");

        // Step 1: read the objective function
        double c1 = readDouble("Profit of x (c1): ");
        double c2 = readDouble("Profit of y (c2): ");

        // Step 2: read the constraints
        int m = readInt("Number of constraints: ", 1, 20);

        // each row: [coefficient of x, coefficient of y, right side]
        // we add 2 more rows for x >= 0 and y >= 0
        double[][] lines = new double[m + 2][3];
        for (int i = 0; i < m; i++) {
            System.out.println("Constraint " + (i + 1) + ": a1*x + a2*y <= b");
            lines[i][0] = readDouble("  a1: ");
            lines[i][1] = readDouble("  a2: ");
            lines[i][2] = readDouble("  b : ");
        }
        lines[m][0] = 1;     lines[m][1] = 0;     lines[m][2] = 0;   // x = 0 line
        lines[m + 1][0] = 0; lines[m + 1][1] = 1; lines[m + 1][2] = 0; // y = 0 line

        // Step 3: intersect every two lines to get candidate points
        double bestX = 0, bestY = 0, bestZ = -1e18;
        boolean found = false;

        System.out.println("\nFeasible corner points:");
        for (int i = 0; i < m + 2; i++) {
            for (int j = i + 1; j < m + 2; j++) {

                // solve the 2 equations using determinants
                double det = lines[i][0] * lines[j][1] - lines[j][0] * lines[i][1];
                if (det == 0) {
                    continue; // parallel lines, no intersection
                }
                double x = (lines[i][2] * lines[j][1] - lines[j][2] * lines[i][1]) / det;
                double y = (lines[i][0] * lines[j][2] - lines[j][0] * lines[i][2]) / det;

                // Step 4: check if the point satisfies all constraints
                boolean ok = (x >= -0.000001 && y >= -0.000001);
                for (int k = 0; k < m && ok; k++) {
                    if (lines[k][0] * x + lines[k][1] * y > lines[k][2] + 0.000001) {
                        ok = false;
                        break;
                    }
                }

                // Step 5: calculate Z and keep the best one
                if (ok) {
                    double z = c1 * x + c2 * y;
                    System.out.printf("  (x=%.2f, y=%.2f)  ->  Z = %.2f%n", x, y, z);
                    if (z > bestZ) {
                        bestZ = z;
                        bestX = x;
                        bestY = y;
                        found = true;
                    }
                }
            }
        }

        // Step 6: print the result
        System.out.println("\n=== Result ===");
        if (!found) {
            System.out.println("No feasible solution.");
        } else {
            System.out.printf("Optimal x = %.2f%n", bestX);
            System.out.printf("Optimal y = %.2f%n", bestY);
            System.out.printf("Maximum Z = %.2f%n", bestZ);
        }
    }

    // =====================================================
    //  2) TRANSPORTATION PROBLEM
    //     Initial solution by Northwest Corner or Least Cost
    // =====================================================
    static void transportation() {
        System.out.println("\n--- Transportation Problem ---");

        // Step 1: read sizes
        int s = readInt("Number of sources: ", 1, 10);
        int d = readInt("Number of destinations: ", 1, 10);

        // arrays are 1 bigger to leave room for a dummy row/column
        int[] supply = new int[s + 1];
        int[] demand = new int[d + 1];
        int[][] cost = new int[s + 1][d + 1];

        // Step 2: read supply, demand and costs
        int totalSupply = 0, totalDemand = 0;
        for (int i = 0; i < s; i++) {
            supply[i] = readInt("Supply of source " + (i + 1) + ": ", 0, INF);
            totalSupply += supply[i];
        }
        for (int j = 0; j < d; j++) {
            demand[j] = readInt("Demand of destination " + (j + 1) + ": ", 0, INF);
            totalDemand += demand[j];
        }
        System.out.println("\nEnter Cost Matrix:");
        for (int i = 0; i < s; i++) {
            for (int j = 0; j < d; j++) {
                cost[i][j] = readInt("Cost [" + (i + 1) + "][" + (j + 1) + "]: ", 0, INF);
            }
        }

        // Step 3: balance the problem (add dummy if supply != demand)
        if (totalSupply > totalDemand) {
            demand[d] = totalSupply - totalDemand; // dummy destination (cost = 0)
            d++;
            System.out.println("\nSupply > Demand: dummy destination D" + d + " added.");
        } else if (totalDemand > totalSupply) {
            supply[s] = totalDemand - totalSupply; // dummy source (cost = 0)
            s++;
            System.out.println("\nDemand > Supply: dummy source S" + s + " added.");
        } else {
            System.out.println("\nProblem is balanced.");
        }

        // Step 4: choose the method
        System.out.println("1. Northwest Corner Method");
        System.out.println("2. Least Cost Method");
        int method = readInt("Choose method: ", 1, 2);

        int[][] alloc = new int[s][d];          // the answer (units shipped)
        int[] sup = Arrays.copyOf(supply, s);   // remaining supply
        int[] dem = Arrays.copyOf(demand, d);   // remaining demand

        if (method == 1) {
            // ---- Northwest Corner: start from top-left cell ----
            int i = 0, j = 0;
            while (i < s && j < d) {
                int q = Math.min(sup[i], dem[j]); // ship as much as possible
                alloc[i][j] = q;
                sup[i] -= q;
                dem[j] -= q;
                if (sup[i] == 0) {
                    i++; // source is empty, go down
                } else {
                    j++; // destination is full, go right
                }
            }
        } else {
            // ---- Least Cost: always pick the cheapest available cell ----
            while (true) {
                int bi = -1, bj = -1;
                for (int i = 0; i < s; i++) {
                    for (int j = 0; j < d; j++) {
                        if (sup[i] > 0 && dem[j] > 0) {
                            if (bi == -1 || cost[i][j] < cost[bi][bj]) {
                                bi = i;
                                bj = j;
                            }
                        }
                    }
                }
                if (bi == -1) {
                    break; // nothing left to ship
                }
                int q = Math.min(sup[bi], dem[bj]);
                alloc[bi][bj] = q;
                sup[bi] -= q;
                dem[bj] -= q;
            }
        }

        // Step 5: print the allocation table and total cost
        System.out.println("\n=== Result (units @ unit cost) ===");
        System.out.printf("%-8s", "");
        for (int j = 0; j < d; j++) {
            System.out.printf("%12s", "D" + (j + 1));
        }
        System.out.printf("%10s%n", "Supply");

        int totalCost = 0;
        for (int i = 0; i < s; i++) {
            System.out.printf("%-8s", "S" + (i + 1));
            for (int j = 0; j < d; j++) {
                if (alloc[i][j] > 0) {
                    System.out.printf("%12s", alloc[i][j] + " @ " + cost[i][j]);
                    totalCost += alloc[i][j] * cost[i][j];
                } else {
                    System.out.printf("%12s", "-");
                }
            }
            System.out.printf("%10d%n", supply[i]);
        }
        System.out.printf("%-8s", "Demand");
        for (int j = 0; j < d; j++) {
            System.out.printf("%12d", demand[j]);
        }
        System.out.println();
        System.out.println("\nTotal transportation cost = " + totalCost);
    }

    // =====================================================
    //  3) HUNGARIAN ALGORITHM (Assignment problem)
    //     n workers, n jobs, find the best assignment
    // =====================================================
    static void hungarian() {
        System.out.println("\n--- Hungarian Algorithm (Assignment) ---");

        // Step 1: read the size and the matrix
        int n = readInt("Number of workers (= number of jobs): ", 1, 10);
        int[][] original = new int[n][n];
        System.out.println("Enter Cost/Profit Matrix:");
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                original[i][j] = readInt("Worker " + (i + 1) + " -> Job " + (j + 1) + ": ", 0, INF);
            }
        }

        System.out.println("1. Minimize (cost)");
        System.out.println("2. Maximize (profit)");
        int type = readInt("Choose: ", 1, 2);

        // Step 2: if maximized, convert to minimize (big value - number)
        int[][] a = new int[n][n];
        int biggest = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (original[i][j] > biggest) {
                    biggest = original[i][j];
                }
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                a[i][j] = (type == 1) ? original[i][j] : biggest - original[i][j];
            }
        }

        // Step 3: row reduction (subtract the smallest number in each row)
        int[][] reduced = new int[n][n];
        for (int i = 0; i < n; i++) {
            int min = INF;
            for (int j = 0; j < n; j++) {
                min = Math.min(min, a[i][j]);
            }
            for (int j = 0; j < n; j++) {
                reduced[i][j] = a[i][j] - min;
            }
        }
        System.out.println("\nAfter row reduction:");
        printMatrix(reduced, n, n);

        // Step 4: column reduction (subtract the smallest number in each column)
        for (int j = 0; j < n; j++) {
            int min = INF;
            for (int i = 0; i < n; i++) {
                min = Math.min(min, reduced[i][j]);
            }
            for (int i = 0; i < n; i++) {
                reduced[i][j] -= min;
            }
        }
        System.out.println("\nAfter column reduction:");
        printMatrix(reduced, n, n);

        // Step 5: find the optimal assignment (Hungarian algorithm)
        // u, v = adjustments for rows and columns, p[j] = row assigned to column j
        int[] u = new int[n + 1];
        int[] v = new int[n + 1];
        int[] p = new int[n + 1];
        int[] way = new int[n + 1];

        for (int i = 1; i <= n; i++) {
            p[0] = i;
            int j0 = 0;
            int[] minv = new int[n + 1];
            boolean[] used = new boolean[n + 1];
            Arrays.fill(minv, INF);

            do {
                used[j0] = true;
                int i0 = p[j0], delta = INF, j1 = 0;
                for (int j = 1; j <= n; j++) {
                    if (!used[j]) {
                        int cur = a[i0 - 1][j - 1] - u[i0] - v[j];
                        if (cur < minv[j]) {
                            minv[j] = cur;
                            way[j] = j0;
                        }
                        if (minv[j] < delta) {
                            delta = minv[j];
                            j1 = j;
                        }
                    }
                }
                for (int j = 0; j <= n; j++) {
                    if (used[j]) {
                        u[p[j]] += delta;
                        v[j] -= delta;
                    } else {
                        minv[j] -= delta;
                    }
                }
                j0 = j1;
            } while (p[j0] != 0);

            do {
                int j1 = way[j0];
                p[j0] = p[j1];
                j0 = j1;
            } while (j0 != 0);
        }

        // Step 6: print the assignment and the total
        System.out.println("\n=== Result ===");
        int total = 0;
        for (int j = 1; j <= n; j++) {
            int worker = p[j];
            System.out.println("Worker " + worker + " -> Job " + j + "   (value = " + original[worker - 1][j - 1] + ")");
            total += original[worker - 1][j - 1];
        }
        System.out.println((type == 1 ? "Minimum total cost = " : "Maximum total profit = ") + total);
    }

    // =====================================================
    //  4) NETWORK MODELS
    // =====================================================
    static void networkMenu() {
        System.out.println("\n--- Network Models ---");
        System.out.println("1. Shortest Path (Dijkstra)");
        System.out.println("2. Maximum Flow");
        System.out.println("3. Minimum Spanning Tree (Prim)");
        int type = readInt("Choose: ", 1, 3);

        int n = readInt("Number of nodes: ", 2, 15);
        int[][] g = new int[n][n]; // adjacency matrix, 0 = no link

        // read the matrix
        if (type == 3) {
            // undirected graph: read each link once
            System.out.println("Enter weight of each link (0 = no link):");
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    g[i][j] = readInt("Node " + (i + 1) + " <-> Node " + (j + 1) + ": ", 0, INF);
                    g[j][i] = g[i][j];
                }
            }
        } else {
            // directed graph
            String what = (type == 1) ? "Distance" : "Capacity";
            System.out.println("Enter " + what + " Matrix (0 = no link):");
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (i != j) {
                        g[i][j] = readInt("Node " + (i + 1) + " -> Node " + (j + 1) + ": ", 0, INF);
                    }
                }
            }
        }

        System.out.println("\nAdjacency Matrix:");
        printMatrix(g, n, n);

        if (type == 1) {
            int src = readInt("\nSource node: ", 1, n) - 1;
            int dst = readInt("Target node: ", 1, n) - 1;
            shortestPath(g, n, src, dst);
        } else if (type == 2) {
            int src = readInt("\nSource node: ", 1, n) - 1;
            int dst = readInt("Sink node: ", 1, n) - 1;
            if (src == dst) {
                System.out.println("Source and sink must be different.");
            } else {
                maxFlow(g, n, src, dst);
            }
        } else {
            minSpanningTree(g, n);
        }
    }

    // ---- Shortest Path using Dijkstra ----
    static void shortestPath(int[][] g, int n, int src, int dst) {
        int[] best = new int[n];        // best known distance from source
        int[] prev = new int[n];        // previous node on the path
        boolean[] done = new boolean[n];
        Arrays.fill(best, INF);
        Arrays.fill(prev, -1);
        best[src] = 0;

        for (int count = 0; count < n; count++) {
            // pick the nearest node that is not finished
            int u = -1;
            for (int i = 0; i < n; i++) {
                if (!done[i] && best[i] != INF && (u == -1 || best[i] < best[u])) {
                    u = i;
                }
            }
            if (u == -1) {
                break;
            }
            done[u] = true;

            // update its neighbors
            for (int v = 0; v < n; v++) {
                if (g[u][v] > 0 && !done[v] && best[u] + g[u][v] < best[v]) {
                    best[v] = best[u] + g[u][v];
                    prev[v] = u;
                }
            }
        }

        System.out.println("\n=== Result ===");
        if (best[dst] == INF) {
            System.out.println("No path between these nodes.");
            return;
        }
        // build the path from the target back to the source
        StringBuilder path = new StringBuilder("" + (dst + 1));
        for (int at = prev[dst]; at != -1; at = prev[at]) {
            path.insert(0, (at + 1) + " -> ");
        }
        System.out.println("Shortest distance = " + best[dst]);
        System.out.println("Path: " + path);
    }

    // ---- Maximum Flow (find paths using BFS, push flow) ----
    static void maxFlow(int[][] cap, int n, int src, int sink) {
        int[][] residual = new int[n][n]; // remaining capacity
        for (int i = 0; i < n; i++) {
            residual[i] = Arrays.copyOf(cap[i], n);
        }
        int total = 0;
        int step = 1;

        System.out.println("\n=== Steps ===");
        while (true) {
            // search for a path with free capacity (BFS)
            int[] parent = new int[n];
            Arrays.fill(parent, -1);
            parent[src] = src;
            Queue<Integer> queue = new LinkedList<>();
            queue.add(src);
            while (!queue.isEmpty() && parent[sink] == -1) {
                int u = queue.poll();
                for (int v = 0; v < n; v++) {
                    if (parent[v] == -1 && residual[u][v] > 0) {
                        parent[v] = u;
                        queue.add(v);
                    }
                }
            }
            if (parent[sink] == -1) {
                break; // no more paths
            }

            // the flow we can send = the smallest capacity on the path
            int flow = INF;
            for (int v = sink; v != src; v = parent[v]) {
                flow = Math.min(flow, residual[parent[v]][v]);
            }

            // update the residual capacities and print the path
            StringBuilder path = new StringBuilder("" + (sink + 1));
            for (int v = sink; v != src; v = parent[v]) {
                residual[parent[v]][v] -= flow;
                residual[v][parent[v]] += flow;
                path.insert(0, (parent[v] + 1) + " -> ");
            }
            total += flow;
            System.out.println("Path " + step + ": " + path + "   flow = " + flow);
            step++;
        }

        System.out.println("\n=== Result ===");
        System.out.println("Maximum flow = " + total);
    }

    // ---- Minimum Spanning Tree using Prim ----
    static void minSpanningTree(int[][] g, int n) {
        boolean[] inTree = new boolean[n];
        inTree[0] = true; // start from node 1
        int total = 0;

        System.out.println("\n=== Edges in the tree ===");
        for (int count = 1; count < n; count++) {
            // find the cheapest link from the tree to a new node
            int bestFrom = -1, bestTo = -1, bestWeight = INF;
            for (int i = 0; i < n; i++) {
                if (inTree[i]) {
                    for (int j = 0; j < n; j++) {
                        if (!inTree[j] && g[i][j] > 0 && g[i][j] < bestWeight) {
                            bestWeight = g[i][j];
                            bestFrom = i;
                            bestTo = j;
                        }
                    }
                }
            }
            if (bestTo == -1) {
                System.out.println("The graph is not connected, no spanning tree.");
                return;
            }
            inTree[bestTo] = true;
            total += bestWeight;
            System.out.println("Node " + (bestFrom + 1) + " - Node " + (bestTo + 1) + "   weight = " + bestWeight);
        }
        System.out.println("\n=== Result ===");
        System.out.println("Total weight of the minimum spanning tree = " + total);
    }
}
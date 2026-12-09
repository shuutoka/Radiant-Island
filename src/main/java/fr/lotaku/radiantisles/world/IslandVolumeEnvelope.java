package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;

/** A floating rock reservation; the open upper surface is decided by density, not this mask. */
final class IslandVolumeEnvelope {
    // Wholly inside the 1.28 × placement reservation, including its diagonal.
    private static final double EXTENT = 1.18;
    private static final double EDGE_WIGGLE = 0.12;
    private final Island island;
    private final long seed;
    private final int depth, broadScale, fineScale;
    private final double cos, sin, coreWidth, coreLength;
    private final double shoulderA, shoulderB, branch;

    IslandVolumeEnvelope(Island island) {
        this.island = island;
        seed = island.noiseSeed();
        int raw = island.effectiveMaximumDepth();
        int width = Math.min(island.radiusX(), island.radiusZ());
        // Taper the envelope BEFORE shaping its floor, never slice off a finished cone.
        depth = Math.max(2, Math.min(Math.min(raw, (int)(28 + .66 * width)), island.referenceY() + 62));
        int radius = Math.min(island.radiusX(), island.radiusZ());
        broadScale = Math.max(13, radius / 2);
        fineScale = Math.max(6, radius / 6);
        long choice = coordinateHash(seed, 0x3D5, 0xA97);
        double heading = unitDouble(choice) * (2 * Math.PI);
        cos = Math.cos(heading);
        sin = Math.sin(heading);
        coreLength = 0.69 + unitDouble(coordinateHash(choice, 5, 31)) * 0.13;
        coreWidth = 0.52 + unitDouble(coordinateHash(choice, 9, 41)) * 0.19;
        shoulderA = signed(choice, 11) * 0.29;
        shoulderB = signed(choice, 17) * 0.31;
        branch = signed(choice, 24) > 0 ? 1 : -1;
    }

    private static double signed(long seed, int index) {
        return unitDouble(coordinateHash(seed, 0x725D, index)) * 2 - 1;
    }

    Section at(int x, int z) {
        double nx = (x - island.centerX()) / (double) island.radiusX();
        double nz = (z - island.centerZ()) / (double) island.radiusZ();
        double reserve = EXTENT - Math.hypot(nx, nz);
        if (reserve < 0) return null;
        // The signed distances to intersecting lobes define the coast. Warp their
        // coordinates continuously in world space, independently of the surface.
        double coarse = valueNoise(seed ^ 0x9E3779B97F4A7C15L, x, z, broadScale);
        double weathering = valueNoise(seed ^ 0xA24BAED4963EE407L, x, z, fineScale);
        // The narrowest lobes overlap through a broad waist, so the area stays
        // close to the reserved size even though the shoreline is replaced.
        double u = 0.88 * (nx * cos + nz * sin) + 0.19 * coarse + 0.045 * weathering;
        double v = 0.79 * (nz * cos - nx * sin)
                + 0.23 * valueNoise(seed ^ 0xC13FA9A902A6328FL, x, z, broadScale);
        double center = oval(u, v, coreLength, coreWidth);
        double a = oval(u + 0.43, v - shoulderA, 0.52, 0.40 + 0.08 * branch);
        double b = oval(u - 0.47, v - shoulderB, 0.54, 0.42 - 0.06 * branch);
        double promontory = oval(u - 0.12 * branch, v - 0.47 * branch, 0.41, 0.44);
        double edge = smoothUnion(smoothUnion(a, b), smoothUnion(center, promontory)) + weathering * 0.055;
        // Some coasts fork or recede into an inlet; the indentation is off-axis
        // and does not alter the height of inland density samples.
        int style=(int)(seed & 3);
        if(style==1 || style==2) {
            double inlet=oval(u-.18*branch,v-.66*branch,.23+.08*coarse,.48);
            edge=Math.min(edge,-inlet);
        } else if(style==3) {
            edge=Math.min(edge,.49 - Math.abs(v-.17*Math.sin(3*u+branch))+.08*rockNoise(x,z));
        }
        // Fade the raw lobe before it reaches the placement reservation, rather
        // than cutting a full-height rock column on the limiting ellipse.
        edge=Math.min(edge, 1.65*reserve-.16+.024*weathering);
        if (edge < -EDGE_WIGGLE) return null;

        double rock = valueNoise(seed ^ 0xD1B54A32D192ED03L, x, z, broadScale);
        double mass = smoothstep(clamp01((edge + 0.03) / 0.48));
        double rim=smoothstep(clamp01(reserve/.16));
        int floor = ((int) Math.floor(island.referenceY()
                - depth * (.06+.94*rim) * Math.clamp(0.39 + 0.41 * mass + 0.23 * rock + 0.12 * weathering, 0.21, 1.0)));
        return new Section(edge, reserve, floor, island.referenceY(), depth, weathering, rock);
    }

    private double rockNoise(int x,int z) { return valueNoise(seed ^ 0xD1B54A32D192ED03L,x,z,broadScale); }

    private static double oval(double x, double z, double rx, double rz) {
        return (1.0 - Math.hypot(x / rx, z / rz)) * Math.min(rx, rz);
    }

    private static double smoothUnion(double a, double b) {
        double blend = Math.max(0, 0.19 - Math.abs(a - b)) / 0.19;
        return Math.max(a, b) + 0.0475 * blend * blend;
    }

    record Section(double edge, double reserve, int floor, int datum, int depth, double weathering, double rock) {
        boolean containsY(int y) {
            double below = clamp01((datum - y) / (double) depth);
            double aboveShoulder = clamp01((y - datum - 12) / (38.0 + depth * 0.45));
            double bevel = 0.32 * smoothstep(below) + 0.095 * smoothstep(aboveShoulder);
            // Vary the cliff line by elevation, including a shoulder above eroded rock.
            // Deep in the footprint the entire upper boundary is left to vanilla.
            double seam = 0.071 * weathering * (1 - 2 * below) + 0.041 * rock * (1 - 3 * below * (1 - below));
            return y >= floor && reserve >= 0 && edge + seam > bevel;
        }
    }
}

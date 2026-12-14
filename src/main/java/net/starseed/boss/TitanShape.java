package net.starseed.boss;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The shape of the star titan and of its boulder, as drawn in docs/previews/titan: boxes in model pixels, each part about its own pivot,
 * and where each box's picture lies. Plain Java, so that the art is painted from the same numbers the model is built from
 * (tools/GenTitanArt.java).
 *
 * <p>The numbers below are written in blocks, with y up and the titan facing +z, and turned into Minecraft's model pixels as they are
 * added: there y points down with the ground at 24, and the front is -z.
 */
public final class TitanShape {
    /** What a box is made of. */
    public enum Stuff { ROCK, DARK, CRYSTAL, CORE, EYE, BOULDER }

    /** A box, from the pivot of its part, and the corner of its picture. */
    public static final class Box {
        public final float x, y, z;
        public final int w, h, d;
        public final Stuff stuff;
        private int u, v;

        private Box(float x, float y, float z, int w, int h, int d, Stuff stuff) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
            this.h = h;
            this.d = d;
            this.stuff = stuff;
        }

        public int u() {
            return u;
        }

        public int v() {
            return v;
        }
    }

    /** A part of the model: where its pivot is from its parent's, how it is turned at rest, and its boxes. */
    public static final class Part {
        public final String name, parent;
        /** The pivot from the parent's pivot, and from the model's own origin. */
        public final float x, y, z, atX, atY, atZ;
        public final float rx, ry, rz;
        public final List<Box> boxes = new ArrayList<>();

        private Part(String name, Part parent, float atX, float atY, float atZ, float rx, float ry, float rz) {
            this.name = name;
            this.parent = parent == null ? null : parent.name;
            this.atX = atX;
            this.atY = atY;
            this.atZ = atZ;
            this.x = atX - (parent == null ? 0 : parent.atX);
            this.y = atY - (parent == null ? 0 : parent.atY);
            this.z = atZ - (parent == null ? 0 : parent.atZ);
            this.rx = rx;
            this.ry = ry;
            this.rz = rz;
        }
    }

    /** A whole model and the size its picture is laid out on. The picture itself is twice this, for 32 pixels to a block. */
    public record Model(List<Part> parts, int textureWidth, int textureHeight) {
        public Part part(String name) {
            return parts.stream().filter(part -> part.name.equals(name)).findFirst().orElseThrow();
        }
    }

    /** Pixels of the picture to a pixel of the model. */
    public static final int DETAIL = 2;

    public static final Model TITAN = titan();
    public static final Model BOULDER = boulder();

    private static final class Builder {
        private final List<Part> parts = new ArrayList<>();

        /** A part whose pivot is at a point in blocks. A turn is given as in the sketches: about x, then y, then z, with y up. */
        Part part(String name, Part parent, double x, double y, double z, double rx, double ry, double rz) {
            Part part = new Part(name, parent, (float) (16 * x), (float) (24 - 16 * y), (float) (-16 * z), (float) rx, (float) -ry,
                    (float) -rz);
            parts.add(part);
            return part;
        }

        Part part(String name, Part parent, double x, double y, double z) {
            return part(name, parent, x, y, z, 0, 0, 0);
        }

        void box(Part part, Stuff stuff, double x0, double y0, double z0, double x1, double y1, double z1) {
            int ax = whole(16 * Math.min(x0, x1)), bx = whole(16 * Math.max(x0, x1));
            int ay = whole(24 - 16 * Math.max(y0, y1)), by = whole(24 - 16 * Math.min(y0, y1));
            int az = whole(-16 * Math.max(z0, z1)), bz = whole(-16 * Math.min(z0, z1));
            part.boxes.add(new Box(ax - part.atX, ay - part.atY, az - part.atZ, Math.max(1, bx - ax), Math.max(1, by - ay),
                    Math.max(1, bz - az), stuff));
        }

        /** Rounds halves away from zero, so that the two sides of the body come out the same size. */
        private static int whole(double value) {
            return (int) (Math.signum(value) * Math.floor(Math.abs(value) + 0.5));
        }

        /** Gives every box its place on the picture: in rows, tallest first. */
        Model pack(int width) {
            List<Box> boxes = new ArrayList<>();
            parts.forEach(part -> boxes.addAll(part.boxes));
            boxes.sort(Comparator.comparingInt((Box box) -> box.d + box.h).reversed());
            int u = 0, v = 0, row = 0;
            for (Box box : boxes) {
                int across = 2 * (box.w + box.d), down = box.d + box.h;
                if (u + across > width) {
                    u = 0;
                    v += row;
                    row = 0;
                }
                box.u = u;
                box.v = v;
                u += across;
                row = Math.max(row, down);
            }
            int height = 16;
            while (height < v + row) height *= 2;
            return new Model(List.copyOf(parts), width, height);
        }
    }

    private static Model titan() {
        Builder b = new Builder();
        Part torso = b.part("torso", null, 0, 2.2, 0);
        b.box(torso, Stuff.DARK, -0.92, 1.55, -0.62, 0.92, 2.3, 0.55);
        b.box(torso, Stuff.ROCK, -1.05, 2.25, -0.75, 1.05, 3.05, 0.66);
        b.box(torso, Stuff.ROCK, -1.75, 3.0, -1.0, 1.75, 4.45, 0.82);
        b.box(torso, Stuff.DARK, -1.35, 4.35, -1.18, 1.35, 4.95, 0.1);
        for (int s = -1; s <= 1; s += 2) {
            b.box(torso, Stuff.ROCK, s * 0.56, 3.2, 0.8, s * 1.66, 4.32, 1.1);
            b.box(torso, Stuff.ROCK, s * 1.85, 3.62, -0.85, s * 3.22, 5.02, 0.8);
            b.box(torso, Stuff.DARK, s * 2.12, 4.97, -0.6, s * 2.98, 5.32, 0.5);
        }
        // the star in its chest, in a dark hollow
        b.box(torso, Stuff.DARK, -0.56, 3.02, 0.8, 0.56, 4.3, 0.85);
        b.box(torso, Stuff.CORE, -0.075, 2.92, 0.86, 0.075, 4.36, 0.99);
        b.box(torso, Stuff.CORE, -0.7, 3.545, 0.86, 0.7, 3.695, 0.99);
        Part core = b.part("core", torso, 0, 3.62, 0.97, 0, 0, Math.PI / 4);
        b.box(core, Stuff.CORE, -0.26, 3.36, 0.86, 0.26, 3.88, 1.08);

        Part head = b.part("head", torso, 0, 4.5, 0.5);
        b.box(head, Stuff.ROCK, -0.62, 4.42, 0.3, 0.62, 5.45, 1.32);
        b.box(head, Stuff.DARK, -0.76, 5.12, 1.1, 0.76, 5.38, 1.54);
        b.box(head, Stuff.DARK, -0.5, 4.3, 1.0, 0.5, 4.68, 1.52);
        for (int s = -1; s <= 1; s += 2) {
            b.box(head, Stuff.EYE, s * 0.14, 4.86, 1.3, s * 0.48, 5.08, 1.37);
            Part horn = b.part(s > 0 ? "left_horn" : "right_horn", head, s * 0.46, 5.42, 0.68, 0, 0, -s * 0.35);
            b.box(horn, Stuff.DARK, s * 0.34, 5.42, 0.55, s * 0.58, 5.9, 0.8);
        }

        crystal(b, torso, 0, -0.4, 4.85, -1.08, 0.04, 6.3, -0.66, -0.3, 0.12);
        crystal(b, torso, 1, 0.5, 4.85, -1.12, 0.83, 5.85, -0.8, -0.35, -0.3);
        crystal(b, torso, 2, -1.18, 4.8, -0.95, -0.9, 5.55, -0.68, -0.2, 0.45);
        crystal(b, torso, 3, 2.35, 5.2, -0.45, 2.7, 6.2, -0.1, 0, -0.28);
        crystal(b, torso, 4, 2.8, 5.0, 0.08, 3.05, 5.7, 0.34, 0, -0.55);
        crystal(b, torso, 5, -2.7, 5.2, -0.28, -2.4, 5.95, 0.0, 0, 0.32);

        for (int s = -1; s <= 1; s += 2) {
            String side = s > 0 ? "left" : "right";
            Part leg = b.part(side + "_leg", null, s * 0.75, 1.75, 0);
            b.box(leg, Stuff.ROCK, s * 0.36, 0.5, -0.5, s * 1.14, 1.8, 0.45);
            b.box(leg, Stuff.ROCK, s * 0.28, 0, -0.66, s * 1.36, 0.55, 0.85);
            b.box(leg, Stuff.DARK, s * 0.42, 0.8, 0.45, s * 1.08, 1.3, 0.64);

            Part arm = b.part(side + "_arm", null, s * 2.6, 4.15, 0, 0, 0, s * 0.13);
            b.box(arm, Stuff.DARK, s * 2.34, 2.3, -0.4, s * 3.0, 3.7, 0.4);
            b.box(arm, Stuff.ROCK, s * 2.14, 0.95, -0.56, s * 3.3, 2.42, 0.64);
            b.box(arm, Stuff.ROCK, s * 2.04, 0.15, -0.52, s * 3.44, 1.15, 0.95);
            b.box(arm, Stuff.DARK, s * 2.2, 0.3, 0.9, s * 2.66, 0.75, 1.1);
            b.box(arm, Stuff.DARK, s * 2.8, 0.3, 0.9, s * 3.26, 0.75, 1.1);
            if (s > 0) { // the boulder it lifts, only there while it throws
                Part held = b.part("held", arm, 2.72, -1.25, 0.2);
                for (int lump = 0; lump < 3; lump++) {
                    double r = 1.05 - lump * 0.09;
                    Part one = b.part("held_" + lump, held, 2.72, -1.25, 0.2, 0.3 + lump * 0.55, lump * 0.8, 0.2 + lump * 0.5);
                    b.box(one, Stuff.BOULDER, 2.72 - r, -1.25 - r, 0.2 - r, 2.72 + r, -1.25 + r, 0.2 + r);
                }
            }
        }

        // the rocks that circle it
        Part ring = b.part("shards", null, 0, 0, 0);
        double[][] shards = {{4.1, 4.6, 0.3, 0.19}, {-4.15, 3.2, 0.5, 0.24}, {-3.45, 6.0, -0.2, 0.16}, {3.55, 6.25, -0.4, 0.13}};
        for (int i = 0; i < shards.length; i++) {
            double[] at = shards[i];
            Part shard = b.part("shard_" + i, ring, at[0], at[1], at[2], 0.5 + i, 0.7 * i, 0.4);
            b.box(shard, i % 2 == 0 ? Stuff.ROCK : Stuff.DARK, at[0] - at[3], at[1] - at[3], at[2] - at[3], at[0] + at[3],
                    at[1] + at[3], at[2] + at[3]);
        }
        return b.pack(512);
    }

    private static void crystal(Builder b, Part torso, int number, double x0, double y0, double z0, double x1, double y1, double z1,
            double rx, double rz) {
        Part part = b.part("crystal_" + number, torso, (x0 + x1) / 2, y0, (z0 + z1) / 2, rx, 0, rz);
        b.box(part, Stuff.CRYSTAL, x0, y0, z0, x1, y1, z1);
    }

    /** The boulder in flight: three lumps about its own middle. */
    private static Model boulder() {
        Builder b = new Builder();
        for (int lump = 0; lump < 3; lump++) {
            double r = 0.62 - lump * 0.06, middle = 24 / 16.0;
            Part part = b.part("lump_" + lump, null, 0, middle, 0, 0.3 + lump * 0.55, lump * 0.8, 0.2 + lump * 0.5);
            b.box(part, Stuff.BOULDER, -r, middle - r, -r, r, middle + r, r);
        }
        return b.pack(128);
    }

    private TitanShape() {}
}

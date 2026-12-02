package zst4d.leaffix.compat.rlf;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Clips RLFoliage's extra crossed leaf quads against neighboring leaf and
 * full-cube block volumes.
 *
 * RLFoliage emits already shaded vertices through BufferBuilder. Capturing
 * those four vertices lets us clip geometry while preserving its final UVs,
 * vertex colors, and lightmap values without depending on RLFoliage at compile
 * time.
 */
public final class RLFoliageCrossQuadCulling {
    private static final double EPSILON = 1.0E-7D;
    private static final double MIN_AREA_SQUARED = 1.0E-18D;

    private static final ThreadLocal<Session> ACTIVE = new ThreadLocal<>();
    private static volatile Access cachedAccess;

    private RLFoliageCrossQuadCulling() {
    }

    /**
     * Called at the beginning of RLFoliage's RenderLeaves.render method.
     */
    public static void begin(Object blockContext) {
        Session parent = ACTIVE.get();
        try {
            Method getWorld = blockContext.getClass().getMethod("getWorld");
            Method getPos = blockContext.getClass().getMethod("getPos");
            IBlockAccess world = (IBlockAccess) getWorld.invoke(blockContext);
            BlockPos pos = (BlockPos) getPos.invoke(blockContext);
            ACTIVE.set(new Session(parent, blockContext, world, pos));
        } catch (Exception ignored) {
            ACTIVE.set(new Session(parent, blockContext, null, null));
        }
    }

    /**
     * Called in place of each BufferBuilder.endVertex() in
     * RLFoliage's ModelRenderer.render method.
     */
    public static void capture(Object modelRenderer, BufferBuilder buffer) {
        Session session = ACTIVE.get();
        if (session == null || session.world == null || session.pos == null || session.disabled) {
            buffer.endVertex();
            return;
        }

        if (session.bypassRemaining > 0) {
            buffer.endVertex();
            session.bypassRemaining--;
            return;
        }

        Access access;
        VertexData vertex;
        try {
            access = accessFor(modelRenderer.getClass());

            if (session.vertexCount == 0 && !matchesContext(session, access, modelRenderer)) {
                buffer.endVertex();
                session.bypassRemaining = 3;
                return;
            }

            Object renderVertex = access.renderVertex.get(modelRenderer);
            vertex = readVertex(renderVertex, access);
        } catch (Exception ignored) {
            flushPending(session, buffer);
            buffer.endVertex();
            session.disabled = true;
            return;
        }

        session.pending[session.vertexCount++] = vertex;
        session.buffer = buffer;

        if (session.vertexCount == 4) {
            List<VertexData> original = new ArrayList<>(4);
            Collections.addAll(original, session.pending);
            session.vertexCount = 0;
            session.buffer = null;
            emitClippedQuad(session, buffer, original);
        }
    }

    /**
     * Called on every return path from RLFoliage's RenderLeaves.render method.
     */
    public static void end() {
        Session session = ACTIVE.get();
        if (session == null) {
            return;
        }

        if (session.vertexCount > 0 && session.buffer != null) {
            flushPending(session, session.buffer);
        }

        if (session.parent == null) {
            ACTIVE.remove();
        } else {
            ACTIVE.set(session.parent);
        }
    }

    private static boolean matchesContext(Session session, Access access, Object modelRenderer) throws Exception {
        Object context = access.blockContext.get(modelRenderer);
        IBlockAccess world = (IBlockAccess) access.getWorld.invoke(context);
        BlockPos pos = (BlockPos) access.getPos.invoke(context);
        return world == session.world
            && pos.getX() == session.pos.getX()
            && pos.getY() == session.pos.getY()
            && pos.getZ() == session.pos.getZ();
    }

    private static Access accessFor(Class<?> rendererClass) throws Exception {
        Access access = cachedAccess;
        if (access != null && access.rendererClass == rendererClass) {
            return access;
        }

        synchronized (RLFoliageCrossQuadCulling.class) {
            access = cachedAccess;
            if (access != null && access.rendererClass == rendererClass) {
                return access;
            }

            Field context = rendererClass.getField("BLOCK_CONTEXT");
            Field renderVertex = rendererClass.getField("RENDER_VERTEX");
            Class<?> contextClass = context.getType();
            Class<?> vertexClass = renderVertex.getType();

            access = new Access(
                rendererClass,
                context,
                renderVertex,
                contextClass.getMethod("getWorld"),
                contextClass.getMethod("getPos"),
                vertexClass.getField("x"),
                vertexClass.getField("y"),
                vertexClass.getField("z"),
                vertexClass.getField("u"),
                vertexClass.getField("v"),
                vertexClass.getField("red"),
                vertexClass.getField("green"),
                vertexClass.getField("blue"),
                vertexClass.getField("brightness")
            );
            cachedAccess = access;
            return access;
        }
    }

    private static VertexData readVertex(Object vertex, Access access) throws IllegalAccessException {
        return new VertexData(
            access.x.getDouble(vertex),
            access.y.getDouble(vertex),
            access.z.getDouble(vertex),
            access.u.getDouble(vertex),
            access.v.getDouble(vertex),
            access.red.getFloat(vertex),
            access.green.getFloat(vertex),
            access.blue.getFloat(vertex),
            access.brightness.getInt(vertex)
        );
    }

    private static void emitClippedQuad(Session session, BufferBuilder buffer, List<VertexData> original) {
        List<List<VertexData>> polygons;
        boolean clipped = false;

        try {
            ensureRelevantOccluders(session, original);

            polygons = new ArrayList<>();
            polygons.add(original);

            for (Aabb box : session.occluders) {
                List<List<VertexData>> next = new ArrayList<>();
                for (List<VertexData> polygon : polygons) {
                    if (!intersectsBox(polygon, box)) {
                        next.add(polygon);
                        continue;
                    }

                    clipped = true;
                    next.addAll(subtractBox(polygon, box));
                }
                polygons = next;
                if (polygons.isEmpty()) {
                    break;
                }
            }
        } catch (RuntimeException ignored) {
            // Geometry/query failures must not drop foliage. The unmodified
            // shaded quad is a safe fallback.
            emitOriginal(buffer, original);
            return;
        }

        if (!clipped) {
            emitOriginal(buffer, original);
            return;
        }

        for (List<VertexData> polygon : polygons) {
            emitPolygon(buffer, polygon);
        }
    }

    /**
     * Query only block cells the actual quad intersects. Results are cached for
     * the lifetime of this leaf-render call, so repeated crossed planes do not
     * repeat the same world lookups.
     */
    private static void ensureRelevantOccluders(Session session, List<VertexData> polygon) {
        Bounds bounds = Bounds.of(polygon);
        int minX = floor(bounds.minX + EPSILON);
        int minY = floor(bounds.minY + EPSILON);
        int minZ = floor(bounds.minZ + EPSILON);
        int maxX = floor(bounds.maxX - EPSILON);
        int maxY = floor(bounds.maxY - EPSILON);
        int maxZ = floor(bounds.maxZ - EPSILON);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (x == session.pos.getX() && y == session.pos.getY() && z == session.pos.getZ()) {
                        continue;
                    }

                    Aabb box = new Aabb(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D);
                    if (!intersectsBox(polygon, box)) {
                        continue;
                    }

                    long key = packPosition(x, y, z);
                    if (!session.checked.add(key)) {
                        continue;
                    }

                    BlockPos.PooledMutableBlockPos neighbor = BlockPos.PooledMutableBlockPos.retain(x, y, z);
                    try {
                        IBlockState state = session.world.getBlockState(neighbor);
                        boolean leaves = state.getMaterial() == Material.LEAVES
                            || state.getBlock().isLeaves(state, session.world, neighbor);
                        if (leaves || state.isFullCube()) {
                            session.occluders.add(box);
                        }
                    } finally {
                        neighbor.release();
                    }
                }
            }
        }
    }

    private static long packPosition(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38)
            | ((long) (z & 0x3FFFFFF) << 12)
            | (long) (y & 0xFFF);
    }

    private static int floor(double value) {
        int integer = (int) value;
        return value < integer ? integer - 1 : integer;
    }

    private static boolean intersectsBox(List<VertexData> polygon, Aabb box) {
        if (polygon.size() < 3 || !Bounds.of(polygon).overlaps(box)) {
            return false;
        }

        List<VertexData> inside = polygon;
        inside = clip(inside, 0, box.minX, true);
        inside = clip(inside, 0, box.maxX, false);
        inside = clip(inside, 1, box.minY, true);
        inside = clip(inside, 1, box.maxY, false);
        inside = clip(inside, 2, box.minZ, true);
        inside = clip(inside, 2, box.maxZ, false);
        return hasArea(inside);
    }

    /**
     * Subtract an axis-aligned block volume from a convex polygon. The returned
     * polygons are disjoint convex pieces outside the box; the final portion
     * inside the box is discarded.
     */
    private static List<List<VertexData>> subtractBox(List<VertexData> polygon, Aabb box) {
        List<List<VertexData>> outside = new ArrayList<>(6);
        List<VertexData> remaining = polygon;

        List<VertexData> piece = clip(remaining, 0, box.minX, false);
        addIfValid(outside, piece);
        remaining = clip(remaining, 0, box.minX, true);
        if (!hasArea(remaining)) return outside;

        piece = clip(remaining, 0, box.maxX, true);
        addIfValid(outside, piece);
        remaining = clip(remaining, 0, box.maxX, false);
        if (!hasArea(remaining)) return outside;

        piece = clip(remaining, 1, box.minY, false);
        addIfValid(outside, piece);
        remaining = clip(remaining, 1, box.minY, true);
        if (!hasArea(remaining)) return outside;

        piece = clip(remaining, 1, box.maxY, true);
        addIfValid(outside, piece);
        remaining = clip(remaining, 1, box.maxY, false);
        if (!hasArea(remaining)) return outside;

        piece = clip(remaining, 2, box.minZ, false);
        addIfValid(outside, piece);
        remaining = clip(remaining, 2, box.minZ, true);
        if (!hasArea(remaining)) return outside;

        piece = clip(remaining, 2, box.maxZ, true);
        addIfValid(outside, piece);

        // Anything still remaining is inside the occluding block and is
        // intentionally not emitted.
        return outside;
    }

    private static List<VertexData> clip(List<VertexData> polygon, int axis, double bound, boolean keepGreater) {
        if (polygon.isEmpty()) {
            return Collections.emptyList();
        }

        List<VertexData> result = new ArrayList<>(polygon.size() + 2);
        VertexData previous = polygon.get(polygon.size() - 1);
        double previousDistance = component(previous, axis) - bound;
        boolean previousInside = keepGreater
            ? previousDistance >= -EPSILON
            : previousDistance <= EPSILON;

        for (VertexData current : polygon) {
            double currentDistance = component(current, axis) - bound;
            boolean currentInside = keepGreater
                ? currentDistance >= -EPSILON
                : currentDistance <= EPSILON;

            if (currentInside) {
                if (!previousInside) {
                    result.add(intersection(previous, current, previousDistance, currentDistance));
                }
                result.add(current);
            } else if (previousInside) {
                result.add(intersection(previous, current, previousDistance, currentDistance));
            }

            previous = current;
            previousDistance = currentDistance;
            previousInside = currentInside;
        }

        return clean(result);
    }

    private static VertexData intersection(
        VertexData first,
        VertexData second,
        double firstDistance,
        double secondDistance
    ) {
        double denominator = firstDistance - secondDistance;
        double amount = Math.abs(denominator) < EPSILON ? 0.5D : firstDistance / denominator;
        amount = Math.max(0.0D, Math.min(1.0D, amount));
        return VertexData.interpolate(first, second, amount);
    }

    private static double component(VertexData vertex, int axis) {
        switch (axis) {
            case 0: return vertex.x;
            case 1: return vertex.y;
            default: return vertex.z;
        }
    }

    private static List<VertexData> clean(List<VertexData> polygon) {
        if (polygon.size() < 2) {
            return polygon;
        }

        List<VertexData> result = new ArrayList<>(polygon.size());
        for (VertexData vertex : polygon) {
            if (result.isEmpty() || !samePosition(result.get(result.size() - 1), vertex)) {
                result.add(vertex);
            }
        }
        if (result.size() > 1 && samePosition(result.get(0), result.get(result.size() - 1))) {
            result.remove(result.size() - 1);
        }
        return result;
    }

    private static boolean samePosition(VertexData first, VertexData second) {
        return Math.abs(first.x - second.x) < EPSILON
            && Math.abs(first.y - second.y) < EPSILON
            && Math.abs(first.z - second.z) < EPSILON;
    }

    private static boolean hasArea(List<VertexData> polygon) {
        if (polygon == null || polygon.size() < 3) {
            return false;
        }

        double normalX = 0.0D;
        double normalY = 0.0D;
        double normalZ = 0.0D;
        for (int i = 0; i < polygon.size(); i++) {
            VertexData current = polygon.get(i);
            VertexData next = polygon.get((i + 1) % polygon.size());
            normalX += (current.y - next.y) * (current.z + next.z);
            normalY += (current.z - next.z) * (current.x + next.x);
            normalZ += (current.x - next.x) * (current.y + next.y);
        }
        return normalX * normalX + normalY * normalY + normalZ * normalZ > MIN_AREA_SQUARED;
    }

    private static void addIfValid(List<List<VertexData>> target, List<VertexData> polygon) {
        if (hasArea(polygon)) {
            target.add(polygon);
        }
    }

    private static void emitOriginal(BufferBuilder buffer, List<VertexData> polygon) {
        for (VertexData vertex : polygon) {
            emitVertex(buffer, vertex);
        }
    }

    private static void emitPolygon(BufferBuilder buffer, List<VertexData> polygon) {
        if (!hasArea(polygon)) {
            return;
        }

        if (polygon.size() == 3) {
            emitQuad(buffer, polygon.get(0), polygon.get(1), polygon.get(2), polygon.get(2));
            return;
        }

        if (polygon.size() == 4) {
            emitQuad(buffer, polygon.get(0), polygon.get(1), polygon.get(2), polygon.get(3));
            return;
        }

        // BufferBuilder is drawing GL_QUADS. Emit a triangle fan using
        // degenerate fourth vertices so each clipped triangle remains valid.
        VertexData first = polygon.get(0);
        for (int i = 1; i < polygon.size() - 1; i++) {
            VertexData second = polygon.get(i);
            VertexData third = polygon.get(i + 1);
            emitQuad(buffer, first, second, third, third);
        }
    }

    private static void emitQuad(
        BufferBuilder buffer,
        VertexData first,
        VertexData second,
        VertexData third,
        VertexData fourth
    ) {
        emitVertex(buffer, first);
        emitVertex(buffer, second);
        emitVertex(buffer, third);
        emitVertex(buffer, fourth);
    }

    private static void emitVertex(BufferBuilder buffer, VertexData vertex) {
        buffer.pos(vertex.x, vertex.y, vertex.z)
            .color(vertex.red, vertex.green, vertex.blue, 1.0F)
            .tex(vertex.u, vertex.v)
            .lightmap((vertex.brightness >> 16) & 65535, vertex.brightness & 65535)
            .endVertex();
    }

    private static void flushPending(Session session, BufferBuilder buffer) {
        for (int i = 0; i < session.vertexCount; i++) {
            emitVertex(buffer, session.pending[i]);
        }
        session.vertexCount = 0;
        session.buffer = null;
    }

    private static final class Access {
        private final Class<?> rendererClass;
        private final Field blockContext;
        private final Field renderVertex;
        private final Method getWorld;
        private final Method getPos;
        private final Field x;
        private final Field y;
        private final Field z;
        private final Field u;
        private final Field v;
        private final Field red;
        private final Field green;
        private final Field blue;
        private final Field brightness;

        private Access(
            Class<?> rendererClass,
            Field blockContext,
            Field renderVertex,
            Method getWorld,
            Method getPos,
            Field x,
            Field y,
            Field z,
            Field u,
            Field v,
            Field red,
            Field green,
            Field blue,
            Field brightness
        ) {
            this.rendererClass = rendererClass;
            this.blockContext = blockContext;
            this.renderVertex = renderVertex;
            this.getWorld = getWorld;
            this.getPos = getPos;
            this.x = x;
            this.y = y;
            this.z = z;
            this.u = u;
            this.v = v;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.brightness = brightness;
        }
    }

    private static final class Session {
        private final Session parent;
        private final Object blockContext;
        private final IBlockAccess world;
        private final BlockPos pos;
        private final Set<Long> checked = new HashSet<>();
        private final List<Aabb> occluders = new ArrayList<>();
        private final VertexData[] pending = new VertexData[4];
        private BufferBuilder buffer;
        private int vertexCount;
        private int bypassRemaining;
        private boolean disabled;

        private Session(Session parent, Object blockContext, IBlockAccess world, BlockPos pos) {
            this.parent = parent;
            this.blockContext = blockContext;
            this.world = world;
            this.pos = pos;
        }
    }

    private static final class VertexData {
        private final double x;
        private final double y;
        private final double z;
        private final double u;
        private final double v;
        private final float red;
        private final float green;
        private final float blue;
        private final int brightness;

        private VertexData(
            double x,
            double y,
            double z,
            double u,
            double v,
            float red,
            float green,
            float blue,
            int brightness
        ) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.u = u;
            this.v = v;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.brightness = brightness;
        }

        private static VertexData interpolate(VertexData first, VertexData second, double amount) {
            float weight = (float) amount;
            int sky = Math.round(((first.brightness >> 16) & 65535) * (1.0F - weight)
                + ((second.brightness >> 16) & 65535) * weight);
            int block = Math.round((first.brightness & 65535) * (1.0F - weight)
                + (second.brightness & 65535) * weight);
            int brightness = (sky & 65535) << 16 | (block & 65535);

            return new VertexData(
                lerp(first.x, second.x, amount),
                lerp(first.y, second.y, amount),
                lerp(first.z, second.z, amount),
                lerp(first.u, second.u, amount),
                lerp(first.v, second.v, amount),
                first.red + (second.red - first.red) * weight,
                first.green + (second.green - first.green) * weight,
                first.blue + (second.blue - first.blue) * weight,
                brightness
            );
        }

        private static double lerp(double first, double second, double amount) {
            return first + (second - first) * amount;
        }
    }

    private static final class Bounds {
        private final double minX;
        private final double minY;
        private final double minZ;
        private final double maxX;
        private final double maxY;
        private final double maxZ;

        private Bounds(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }

        private static Bounds of(List<VertexData> polygon) {
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            double maxZ = Double.NEGATIVE_INFINITY;

            for (VertexData vertex : polygon) {
                minX = Math.min(minX, vertex.x);
                minY = Math.min(minY, vertex.y);
                minZ = Math.min(minZ, vertex.z);
                maxX = Math.max(maxX, vertex.x);
                maxY = Math.max(maxY, vertex.y);
                maxZ = Math.max(maxZ, vertex.z);
            }
            return new Bounds(minX, minY, minZ, maxX, maxY, maxZ);
        }

        private boolean overlaps(Aabb box) {
            return this.maxX > box.minX + EPSILON && this.minX < box.maxX - EPSILON
                && this.maxY > box.minY + EPSILON && this.minY < box.maxY - EPSILON
                && this.maxZ > box.minZ + EPSILON && this.minZ < box.maxZ - EPSILON;
        }
    }

    private static final class Aabb {
        private final double minX;
        private final double minY;
        private final double minZ;
        private final double maxX;
        private final double maxY;
        private final double maxZ;

        private Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }
    }
}

package princ.impresence.client.resources.model.geometry;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DentFootprintQuad {
    private static final int GRID = 16;

    public List<BakedQuad> dentUp(BakedQuad quad, float[] depths) {
        List<BakedQuad> output = new ArrayList<>(GRID * GRID);

        for (int x = 0; x < GRID; x++) {
            for (int z = 0; z < GRID; z++) {
                float u0 = x / 16.0F;
                float u1 = (x + 1) / 16.0F;
                float v0 = z / 16.0F;
                float v1 = (z + 1) / 16.0F;

                output.add(new BakedQuad(
                        this.lower(quad, u0, v0, depths),
                        this.lower(quad, u1, v0, depths),
                        this.lower(quad, u1, v1, depths),
                        this.lower(quad, u0, v1, depths),
                        this.uv(quad, u0, v0),
                        this.uv(quad, u1, v0),
                        this.uv(quad, u1, v1),
                        this.uv(quad, u0, v1),
                        Direction.UP,
                        quad.materialInfo()
                ));
            }
        }

        return output;
    }

    public List<BakedQuad> dentSide(BakedQuad quad, float[] depths) {
        Direction direction = quad.direction();

        if (direction.getAxis() == Direction.Axis.Y) {
            return List.of(quad);
        }

        List<Vertex> vertices = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            vertices.add(new Vertex(new Vector3f(quad.position(i)), quad.packedUV(i)));
        }

        vertices.sort(Comparator.comparingDouble(v -> v.position().y()));

        List<Vertex> top = new ArrayList<>(vertices.subList(2, 4));
        List<Vertex> bottom = new ArrayList<>(vertices.subList(0, 2));

        Comparator<Vertex> face = Comparator.comparingDouble(v -> direction.getAxis() == Direction.Axis.Z ? v.position().x() : v.position().z());

        if (direction == Direction.SOUTH || direction == Direction.WEST) {
            face = face.reversed();
        }

        top.sort(face);
        bottom.sort(face);

        Vertex topA = top.get(0);
        Vertex topB = top.get(1);
        Vertex bottomA = bottom.get(0);
        Vertex bottomB = bottom.get(1);

        List<BakedQuad> output = new ArrayList<>(GRID);

        for (int i = 0; i < GRID; i++) {
            float t0 = i / (float) GRID;
            float t1 = (i + 1) / (float) GRID;

            Vector3f originalUpper0 = this.lerp(topA.position(), topB.position(), t0);
            Vector3f originalUpper1 = this.lerp(topA.position(), topB.position(), t1);

            Vector3f lower0 = this.lerp(bottomA.position(), bottomB.position(), t0);
            Vector3f lower1 = this.lerp(bottomA.position(), bottomB.position(), t1);

            Vector3f upper0 = lower(new Vector3f(originalUpper0), depths);
            Vector3f upper1 = lower(new Vector3f(originalUpper1), depths);

            long uvTop0 = this.lerpUv(topA.uv(), topB.uv(), t0);
            long uvTop1 = this.lerpUv(topA.uv(), topB.uv(), t1);
            long uvBottom0 = this.lerpUv(bottomA.uv(), bottomB.uv(), t0);
            long uvBottom1 = this.lerpUv(bottomA.uv(), bottomB.uv(), t1);

            float height0 = Math.max(0.0001F, originalUpper0.y() - lower0.y());
            float height1 = Math.max(0.0001F, originalUpper1.y() - lower1.y());

            float cut0 = Mth.clamp((originalUpper0.y() - upper0.y()) / height0, 0.0F, 1.0F);
            float cut1 = Mth.clamp((originalUpper1.y() - upper1.y()) / height1, 0.0F, 1.0F);

            long clippedUvTop0 = this.lerpUv(uvTop0, uvBottom0, cut0);
            long clippedUvTop1 = this.lerpUv(uvTop1, uvBottom1, cut1);

            output.add(new BakedQuad(
                    upper0, upper1, lower1, lower0,
                    clippedUvTop0, clippedUvTop1,
                    uvBottom1, uvBottom0,
                    direction,
                    quad.materialInfo()
            ));
        }

        return output;
    }

    public Vector3f lower(BakedQuad quad, float u, float v, float[] depths) {
        return lower(point(quad, u, v), depths);
    }

    public Vector3f lower(Vector3f point, float[] depths) {
        float px = Mth.clamp(point.x() * 16.0F, 0.0F, 16.0F);
        float pz = Mth.clamp(point.z() * 16.0F, 0.0F, 16.0F);

        int x0 = Mth.floor(px);
        int x1 = Math.min(16, x0 + 1);
        int z0 = Mth.floor(pz);
        int z1 = Math.min(16, z0 + 1);

        float fx = px - x0;
        float fz = pz - z0;

        float d00 = depths[z0 * 17 + x0];
        float d10 = depths[z0 * 17 + x1];
        float d01 = depths[z1 * 17 + x0];
        float d11 = depths[z1 * 17 + x1];

        float depth = Mth.lerp(fz, Mth.lerp(fx, d00, d10), Mth.lerp(fx, d01, d11));

        return point.add(0.0F, -depth / 16.0F, 0.0F);
    }

    public Vector3f point(BakedQuad quad, float u, float v) {
        Vector3f edgeA = this.lerp(quad.position0(), quad.position1(), u);
        Vector3f edgeB = this.lerp(quad.position3(), quad.position2(), u);
        return this.lerp(edgeA, edgeB, v);
    }

    public long uv(BakedQuad quad, float u, float v) {
        float topU = Mth.lerp(u, UVPair.unpackU(quad.packedUV(0)), UVPair.unpackU(quad.packedUV(1)));
        float topV = Mth.lerp(u, UVPair.unpackV(quad.packedUV(0)), UVPair.unpackV(quad.packedUV(1)));
        float bottomU = Mth.lerp(u, UVPair.unpackU(quad.packedUV(3)), UVPair.unpackU(quad.packedUV(2)));
        float bottomV = Mth.lerp(u, UVPair.unpackV(quad.packedUV(3)), UVPair.unpackV(quad.packedUV(2)));
        return UVPair.pack(Mth.lerp(v, topU, bottomU), Mth.lerp(v, topV, bottomV));
    }

    public Vector3f lerp(Vector3fc position, Vector3fc other, float t) {
        return new Vector3f(position).lerp(other, t);
    }

    public long lerpUv(long uv0, long uv1, float t) {
        return UVPair.pack(Mth.lerp(t, UVPair.unpackU(uv0), UVPair.unpackU(uv1)), Mth.lerp(t, UVPair.unpackV(uv0), UVPair.unpackV(uv1)));
    }

    record Vertex(Vector3f position, long uv) {
    }
}
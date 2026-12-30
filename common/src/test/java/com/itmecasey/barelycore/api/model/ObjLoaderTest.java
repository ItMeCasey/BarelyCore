package com.itmecasey.barelycore.api.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ObjLoaderTest {
    @Test
    void detectsNativeAndExternalObjLoadersAndFallsBackOnPlainFabric() {
        assertEquals(ObjLoaderDetection.Backend.NEOFORGE_BUILTIN,
                ObjLoaderDetection.detect("neoforge", id -> false));
        assertFalse(ObjLoaderDetection.shouldUseFallback("neoforge", id -> false));
        assertEquals("neoforge:obj", ObjLoaderDetection.nativeLoaderType("neoforge", id -> false));

        assertEquals(ObjLoaderDetection.Backend.FORGE_BUILTIN,
                ObjLoaderDetection.detect("forge", id -> false));
        assertFalse(ObjLoaderDetection.shouldUseFallback("forge", id -> false));
        assertEquals("forge:obj", ObjLoaderDetection.nativeLoaderType("forge", id -> false));

        assertEquals(ObjLoaderDetection.Backend.FABRIC_EXTERNAL,
                ObjLoaderDetection.detect("fabric", id -> "special-model-loader".equals(id)));
        assertFalse(ObjLoaderDetection.shouldUseFallback("fabric", id -> "special-model-loader".equals(id)));

        assertEquals(ObjLoaderDetection.Backend.BARELYCORE_BUILTIN,
                ObjLoaderDetection.detect("fabric", id -> false));
        assertTrue(ObjLoaderDetection.shouldUseFallback("fabric", id -> false));
        assertNull(ObjLoaderDetection.nativeLoaderType("fabric", id -> false));
    }

    @Test
    void parsesObjWithMtlSlotReferencesDirectTexturesAndFlipV() {
        String mtl = """
                # sample material library
                newmtl hull
                Kd 1.0 1.0 1.0
                map_Kd #hull_slot

                newmtl trim
                Kd 0.5 0.5 0.5
                Ke 1.0 0.5 0.0
                map_Kd mymod:block/trim_direct
                """;
        String obj = """
                mtllib sample.mtl
                v 0 1 0
                v 0 1 1
                v 1 1 1
                v 1 1 0
                vt 0 0.25
                vt 1 0.75
                usemtl hull
                f 1/1 2/2 3/2 4/1
                usemtl trim
                f -4/-2 -3/-1 -2/-1
                """;
        List<String> warnings = new ArrayList<>();
        ObjParseOptions opts = ObjParseOptions.defaults()
                .withTextureSlots(Map.of("hull_slot", "#base", "base", "mymod:block/hull"));
        ObjMesh mesh = ObjModelLoader.parse(obj, name -> "sample.mtl".equals(name) ? mtl : null, opts, warnings::add);

        assertTrue(warnings.isEmpty(), () -> "Unexpected warnings: " + warnings);
        assertEquals(2, mesh.faceCount());
        assertEquals(7, mesh.vertexCount());
        assertEquals(List.of("sample.mtl"), mesh.mtllibs());

        // Quad face (hull): resolved chained #hull_slot -> #base -> mymod:block/hull
        assertEquals(4, mesh.faceVertexCount(0));
        assertEquals("hull", mesh.faceMaterial(0));
        assertEquals("mymod:block/hull", mesh.faceTexture(0));
        assertFalse(mesh.faceEmissive(0));
        assertEquals(ObjMesh.CULL_UP, mesh.faceCull(0));
        // flip_v = true: v = 0.25 becomes 0.75
        assertEquals(0.75f, mesh.v(mesh.quadVertex(0, 0)), 1.0e-5f);

        // Triangle face (trim): negative relative indices + direct resource location + emissive
        assertEquals(3, mesh.faceVertexCount(1));
        assertEquals("trim", mesh.faceMaterial(1));
        assertEquals("mymod:block/trim_direct", mesh.faceTexture(1));
        assertTrue(mesh.faceEmissive(1));
        // Triangle corner 3 repeats vertex 2
        assertEquals(mesh.quadVertex(1, 2), mesh.quadVertex(1, 3));
    }

    @Test
    void respectsFlipVAndAutomaticCullingTogglesAndComputesSmoothNormals() {
        String obj = """
                v 0 1 0
                v 0 1 1
                v 1 1 1
                v 1 1 0
                v 1 0 1
                vt 0 0.2
                f 1/1 2/1 3/1 4/1
                f 2/1 5/1 3/1
                """;
        ObjParseOptions opts = ObjParseOptions.defaults()
                .withFlipV(false)
                .withAutomaticCulling(false)
                .withSmoothNormals(true);
        ObjMesh mesh = ObjModelLoader.parse(obj, null, opts, null);

        assertEquals(0.2f, mesh.v(mesh.quadVertex(0, 0)), 1.0e-5f);
        assertEquals(ObjMesh.CULL_NONE, mesh.faceCull(0));
        int shared = mesh.quadVertex(0, 1);
        float len = (float) Math.sqrt(
                mesh.normalX(shared) * mesh.normalX(shared)
                        + mesh.normalY(shared) * mesh.normalY(shared)
                        + mesh.normalZ(shared) * mesh.normalZ(shared));
        assertEquals(1.0f, len, 1.0e-4f);

        int[] visited = {0};
        mesh.forEachQuad((idx, cull, color, tex, emissive) -> visited[0]++);
        assertEquals(2, visited[0]);
    }

    @Test
    void logsMissingMtlUnresolvedSlotAndCyclicSlotWithoutThrowing() {
        String mtl = """
                newmtl missing_slot
                map_Kd #nope
                newmtl cycle
                map_Kd #a
                """;
        String obj = """
                mtllib gone.mtl
                mtllib test.mtl
                v 0 0 0
                v 1 0 0
                v 0 1 0
                usemtl missing_slot
                f 1 2 3
                usemtl cycle
                f 1 2 3
                """;
        List<String> warnings = new ArrayList<>();
        ObjParseOptions opts = ObjParseOptions.defaults().withTextureSlots(Map.of("a", "#b", "b", "#a"));
        ObjMesh mesh = ObjModelLoader.parse(obj, name -> "test.mtl".equals(name) ? mtl : null, opts, warnings::add);

        assertEquals(2, mesh.faceCount());
        assertNull(mesh.faceTexture(0));
        assertNull(mesh.faceTexture(1));
        assertTrue(warnings.stream().anyMatch(w -> w.contains("gone.mtl")));
        assertTrue(warnings.stream().anyMatch(w -> w.contains("#nope")));
        assertTrue(warnings.stream().anyMatch(w -> w.contains("cyclic")));
    }
}

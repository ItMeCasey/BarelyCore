package com.itmecasey.barelycore.api.client.model;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.model.ObjLoaderDetection;
import com.itmecasey.barelycore.api.model.ObjMesh;
import com.itmecasey.barelycore.api.model.ObjModelLoader;
import com.itmecasey.barelycore.api.model.ObjParseOptions;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Minecraft {@link ResourceManager} adapter for Barely Core's lightweight Wavefront {@code .obj} model loader.
 * Automatically checks {@link ObjLoaderDetection} so mods can defer cleanly to {@code neoforge:obj},
 * {@code forge:obj}, or Fabric external loaders such as Special Model Loader when present.
 */
public final class ObjResourceLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("barelycore.obj");

    private ObjResourceLoader() {}

    public static ObjLoaderDetection.Backend detectBackend(String loaderId) {
        return ObjLoaderDetection.detect(loaderId, BarelyCoreMods::isLoaded);
    }

    public static boolean shouldUseFallback(String loaderId) {
        return ObjLoaderDetection.shouldUseFallback(loaderId, BarelyCoreMods::isLoaded);
    }

    public static ObjMesh load(ResourceManager manager, ResourceLocation objId, ObjParseOptions options) {
        String objSource = readText(manager, objId);
        if (objSource == null) {
            LOGGER.warn("Missing OBJ model resource: {}", objId);
            return ObjMesh.EMPTY;
        }
        String parentDir = parentPath(objId.getPath());
        return ObjModelLoader.parse(
                objSource,
                mtlName -> {
                    ResourceLocation mtlId = resolveSibling(objId, parentDir, mtlName);
                    String mtlText = readText(manager, mtlId);
                    if (mtlText == null) {
                        LOGGER.warn("Missing MTL library '{}' (resolved to {}) referenced by {}", mtlName, mtlId, objId);
                    }
                    return mtlText;
                },
                options,
                msg -> LOGGER.warn("[{}] {}", objId, msg)
        );
    }

    private static ResourceLocation resolveSibling(ResourceLocation base, String parentDir, String ref) {
        if (ref.contains(":")) {
            return ResourceLocation.parse(ref);
        }
        String path = parentDir.isEmpty() ? ref : parentDir + "/" + ref;
        return ResourceLocation.fromNamespaceAndPath(base.getNamespace(), path);
    }

    private static String parentPath(String path) {
        int slash = path.lastIndexOf('/');
        return slash < 0 ? "" : path.substring(0, slash);
    }

    private static String readText(ResourceManager manager, ResourceLocation id) {
        Optional<Resource> res = manager.getResource(id);
        if (res.isEmpty()) {
            return null;
        }
        try (var in = res.get().open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Failed reading resource {}: {}", id, e.getMessage());
            return null;
        }
    }
}

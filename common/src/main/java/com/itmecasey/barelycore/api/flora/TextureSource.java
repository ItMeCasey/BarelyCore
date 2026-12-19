package com.itmecasey.barelycore.api.flora;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Supplies a custom texture to {@link TreeBuilder}, {@link CropBuilder}, {@link PlantBuilder}, or {@link FlowerBuilder}.
 * Binary sources write their bytes into the generated resource pack; {@link #existing(String)} references an already-present
 * texture ID without emitting a PNG.
 */
public sealed interface TextureSource {
    /** Raw PNG bytes copied defensively. */
    static TextureSource png(byte[] pngBytes) {
        return new PngBytes(pngBytes);
    }

    /** A PNG file on disk read when assets are generated. */
    static TextureSource file(Path path) {
        return new FilePath(path);
    }

    /** A classpath resource (e.g. {@code "/assets/mymod/textures/block/custom.png"}). */
    static TextureSource resource(String classpathPath) {
        return new ClasspathResource(TextureSource.class.getClassLoader(), classpathPath);
    }

    /** A classpath resource loaded via the given {@link ClassLoader}. */
    static TextureSource resource(ClassLoader loader, String classpathPath) {
        return new ClasspathResource(loader, classpathPath);
    }

    /** An existing Minecraft texture identifier (e.g. {@code "mymod:block/custom_crop_3"}); no PNG file is emitted. */
    static TextureSource existing(String textureId) {
        return new ExistingId(textureId);
    }

    /** Whether this source references an existing texture ID rather than providing PNG bytes. */
    default boolean isExisting() {
        return this instanceof ExistingId;
    }

    /** Returns the existing texture ID, or {@code null} for byte-backed sources. */
    default String existingTextureId() {
        return this instanceof ExistingId id ? id.textureId() : null;
    }

    /** Reads raw PNG bytes for byte-backed sources; throws {@link IllegalStateException} for {@link ExistingId}. */
    byte[] readBytes();

    record PngBytes(byte[] bytes) implements TextureSource {
        public PngBytes {
            Objects.requireNonNull(bytes, "pngBytes");
            if (bytes.length == 0) throw new IllegalArgumentException("PNG bytes must not be empty");
            bytes = bytes.clone();
        }

        @Override
        public byte[] bytes() {
            return bytes.clone();
        }

        @Override
        public byte[] readBytes() {
            return bytes.clone();
        }
    }

    record FilePath(Path path) implements TextureSource {
        public FilePath {
            Objects.requireNonNull(path, "path");
        }

        @Override
        public byte[] readBytes() {
            try {
                return Files.readAllBytes(path);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not read custom texture file " + path, exception);
            }
        }
    }

    record ClasspathResource(ClassLoader loader, String path) implements TextureSource {
        public ClasspathResource {
            Objects.requireNonNull(path, "classpathPath");
            if (path.isBlank()) throw new IllegalArgumentException("Classpath texture path must not be blank");
        }

        @Override
        public byte[] readBytes() {
            String normalized = path.startsWith("/") ? path.substring(1) : path;
            ClassLoader effective = loader != null ? loader : Thread.currentThread().getContextClassLoader();
            if (effective == null) effective = TextureSource.class.getClassLoader();
            try (InputStream stream = effective.getResourceAsStream(normalized)) {
                if (stream == null) throw new IllegalStateException("Missing classpath texture resource: " + path);
                return stream.readAllBytes();
            } catch (IOException exception) {
                throw new IllegalStateException("Could not read classpath texture resource: " + path, exception);
            }
        }
    }

    record ExistingId(String textureId) implements TextureSource {
        public ExistingId {
            Objects.requireNonNull(textureId, "textureId");
            if (textureId.isBlank()) throw new IllegalArgumentException("Texture ID must not be blank");
        }

        @Override
        public byte[] readBytes() {
            throw new IllegalStateException("Existing texture ID has no raw bytes: " + textureId);
        }
    }
}

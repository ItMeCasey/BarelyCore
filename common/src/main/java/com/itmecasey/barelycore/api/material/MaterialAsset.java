package com.itmecasey.barelycore.api.material;

import java.util.Objects;

/** A generated resource path and its file contents. */
public record MaterialAsset(String path, byte[] contents) {
    public MaterialAsset {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(contents, "contents");
        contents = contents.clone();
    }

    @Override
    public byte[] contents() {
        return contents.clone();
    }
}

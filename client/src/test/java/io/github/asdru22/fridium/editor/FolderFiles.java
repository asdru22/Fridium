package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;

import java.nio.file.Path;

/**
 * libGDX files for tests, which run without a libGDX application: every path is under one folder.
 */
record FolderFiles(Path folder) implements Files {
    @Override
    public FileHandle getFileHandle(String path, FileType type) {
        return new FileHandle(folder.resolve(path).toFile());
    }

    @Override
    public FileHandle classpath(String path) {
        return getFileHandle(path, FileType.Classpath);
    }

    @Override
    public FileHandle internal(String path) {
        return getFileHandle(path, FileType.Internal);
    }

    @Override
    public FileHandle external(String path) {
        return getFileHandle(path, FileType.External);
    }

    @Override
    public FileHandle absolute(String path) {
        return getFileHandle(path, FileType.Absolute);
    }

    @Override
    public FileHandle local(String path) {
        return getFileHandle(path, FileType.Local);
    }

    @Override
    public String getExternalStoragePath() {
        return folder.toString();
    }

    @Override
    public boolean isExternalStorageAvailable() {
        return true;
    }

    @Override
    public String getLocalStoragePath() {
        return folder.toString();
    }

    @Override
    public boolean isLocalStorageAvailable() {
        return true;
    }
}

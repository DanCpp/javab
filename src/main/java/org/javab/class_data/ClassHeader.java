package org.javab.class_data;

public record ClassHeader(int magic, int minorVersion, int majorVersion) {

    @Override
    public String toString() {
        return String.format("ClassHeader[magic=0x%08X, version=%d.%d]",
            magic, majorVersion, minorVersion);
    }
}
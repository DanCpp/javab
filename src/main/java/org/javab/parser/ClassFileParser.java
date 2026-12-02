package org.javab.parser;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.javab.class_data.ClassHeader;

public class ClassFileParser {

    private static final int EXPECTED_MAGIC = 0xCAFEBABE;
    private final DataInputStream in;

    private ClassFileParser(DataInputStream in) {
        this.in = in;
    }

    public static ClassHeader parseHeader(Path path) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            return new ClassFileParser(in).readHeader();
        }
    }

    private ClassHeader readHeader() throws IOException {
        int magic = in.readInt();
        if (magic != EXPECTED_MAGIC) {
            throw new IOException(String.format("Invalid magic: 0x%08X", magic));
        }
        int minorVersion = in.readUnsignedShort();
        int majorVersion = in.readUnsignedShort();
        return new ClassHeader(magic, minorVersion, majorVersion);
    }
}
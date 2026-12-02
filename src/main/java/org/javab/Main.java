package org.javab;

import java.io.IOException;
import java.nio.file.Path;
import org.javab.class_data.ClassHeader;
import org.javab.parser.ClassFileParser;

public class Main {

    public static void main(String[] args) throws IOException {
        ClassHeader header = ClassFileParser.parseHeader(Path.of(args[0]));
        System.out.println("header = " + header);
    }
}
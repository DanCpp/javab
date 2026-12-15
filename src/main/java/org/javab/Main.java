package org.javab;

import java.io.IOException;
import java.nio.file.Path;
import org.javab.class_data.ClassFile;
import org.javab.class_data.MethodInfo;
import org.javab.parser.ClassFileParser;
import org.javab.ssa.SsaBuilder;
import org.javab.ssa.SsaGraph;

public class Main {

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.err.println("Usage: javab <path-to-class-file>");
            return;
        }
        ClassFile classFile = ClassFileParser.parse(Path.of(args[0]));
        System.out.println("Class: " + classFile.thisClass() + " (super: " + classFile.superClass() + ")");
        System.out.println("Header: " + classFile.header());

        SsaBuilder builder = new SsaBuilder();
        for (MethodInfo method : classFile.methods()) {
            System.out.println("\n=== Method: " + method.name() + method.descriptor() + " ===");
            if (!method.hasCode()) {
                System.out.println("<no code>");
                continue;
            }
            SsaGraph graph = builder.build(classFile, method);
            graph.getThisVariable().ifPresent(t -> System.out.println("this: " + t));
            if (!graph.getParameters().isEmpty()) {
                System.out.println("params: " + graph.getParameters());
            }
            System.out.print(graph.dump());
        }
    }
}

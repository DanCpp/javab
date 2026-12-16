package org.javab;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.javab.ast.SsaToAst;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.decl.AstClass;
import org.javab.ast.decl.AstMethod;
import org.javab.ast.decl.AstParameter;
import org.javab.class_data.ClassFile;
import org.javab.class_data.DescriptorParser;
import org.javab.class_data.MethodInfo;
import org.javab.codegen.JavaSourcePrinter;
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

        List<AstMethod> astMethods = new ArrayList<>();
        SsaBuilder builder = new SsaBuilder();

        for (MethodInfo methodInfo : classFile.methods()) {
            if (!methodInfo.hasCode() || methodInfo.name().startsWith("<")) {
                continue;
            }

            SsaGraph graph = builder.build(classFile, methodInfo);
            System.out.println("\n=== SSA: " + methodInfo.name() + methodInfo.descriptor() + " ===");
            graph.getThisVariable().ifPresent(t -> System.out.println("this: " + t));
            if (!graph.getParameters().isEmpty()) {
                System.out.println("params: " + graph.getParameters());
            }
            System.out.print(graph.dump());

            AstBlock body = new SsaToAst(graph).convert();

            List<AstParameter> parameters = new ArrayList<>();
            int localSlot = methodInfo.isStatic() ? 0 : 1;

            for (String descriptor : methodInfo.parameterTypes()) {
                parameters.add(new AstParameter(
                        DescriptorParser.toReadableType(descriptor),
                        "loc" + localSlot
                ));
                localSlot += descriptor.equals("J") || descriptor.equals("D") ? 2 : 1;
            }

            astMethods.add(new AstMethod(
                    DescriptorParser.toReadableType(methodInfo.returnType()),
                    methodInfo.name(),
                    parameters,
                    body
            ));
        }

        AstClass astClass = new AstClass(classFile.simpleName(), astMethods);
        System.out.println("\n=== Decompiled ===");
        System.out.println(new JavaSourcePrinter().print(astClass));
    }
}

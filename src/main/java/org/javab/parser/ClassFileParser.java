package org.javab.parser;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.javab.class_data.BytecodeInstruction;
import org.javab.class_data.ClassFile;
import org.javab.class_data.ClassHeader;
import org.javab.class_data.CodeAttribute;
import org.javab.class_data.ConstantPool;
import org.javab.class_data.ConstantPool.CpEntry;
import org.javab.class_data.FieldInfo;
import org.javab.class_data.MethodInfo;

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

    public static ClassFile parse(Path path) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            return new ClassFileParser(in).readClassFile();
        }
    }

    public static ClassFile parse(byte[] bytes) throws IOException {
        try (var in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            return new ClassFileParser(in).readClassFile();
        }
    }

    public static ClassFile parse(InputStream inputStream) throws IOException {
        var dataIn = inputStream instanceof DataInputStream d ? d : new DataInputStream(inputStream);
        return new ClassFileParser(dataIn).readClassFile();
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

    private ClassFile readClassFile() throws IOException {
        ClassHeader header = readHeader();
        ConstantPool constantPool = readConstantPool();

        int accessFlags = in.readUnsignedShort();
        int thisClassIdx = in.readUnsignedShort();
        int superClassIdx = in.readUnsignedShort();

        String thisClass = constantPool.getClassName(thisClassIdx);
        String superClass = superClassIdx == 0 ? null : constantPool.getClassName(superClassIdx);

        int interfacesCount = in.readUnsignedShort();
        List<String> interfaces = new ArrayList<>(interfacesCount);
        for (int i = 0; i < interfacesCount; i++) {
            interfaces.add(constantPool.getClassName(in.readUnsignedShort()));
        }

        List<FieldInfo> fields = readFields(constantPool);
        List<MethodInfo> methods = readMethods(constantPool);

        int classAttrsCount = in.readUnsignedShort();
        skipAttributes(classAttrsCount);

        return new ClassFile(header, constantPool, accessFlags, thisClass, superClass, interfaces, fields, methods);
    }

    private ConstantPool readConstantPool() throws IOException {
        int cpCount = in.readUnsignedShort();
        CpEntry[] entries = new CpEntry[cpCount];
        for (int i = 1; i < cpCount; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> entries[i] = new ConstantPool.Utf8(in.readUTF());
                case 3 -> entries[i] = new ConstantPool.IntValue(in.readInt());
                case 4 -> entries[i] = new ConstantPool.FloatValue(in.readFloat());
                case 5 -> {
                    entries[i] = new ConstantPool.LongValue(in.readLong());
                    i++; // Long occupies two constant pool entries
                }
                case 6 -> {
                    entries[i] = new ConstantPool.DoubleValue(in.readDouble());
                    i++; // Double occupies two constant pool entries
                }
                case 7 -> entries[i] = new ConstantPool.ClassRef(in.readUnsignedShort());
                case 8 -> entries[i] = new ConstantPool.StringRef(in.readUnsignedShort());
                case 9 -> entries[i] = new ConstantPool.FieldRef(in.readUnsignedShort(), in.readUnsignedShort());
                case 10 -> entries[i] = new ConstantPool.MethodRef(in.readUnsignedShort(), in.readUnsignedShort());
                case 11 -> entries[i] = new ConstantPool.InterfaceMethodRef(in.readUnsignedShort(), in.readUnsignedShort());
                case 12 -> entries[i] = new ConstantPool.NameAndType(in.readUnsignedShort(), in.readUnsignedShort());
                case 15 -> entries[i] = new ConstantPool.MethodHandle(in.readUnsignedByte(), in.readUnsignedShort());
                case 16 -> entries[i] = new ConstantPool.MethodType(in.readUnsignedShort());
                case 17 -> entries[i] = new ConstantPool.Dynamic(in.readUnsignedShort(), in.readUnsignedShort());
                case 18 -> entries[i] = new ConstantPool.InvokeDynamic(in.readUnsignedShort(), in.readUnsignedShort());
                case 19 -> entries[i] = new ConstantPool.ModuleRef(in.readUnsignedShort());
                case 20 -> entries[i] = new ConstantPool.PackageRef(in.readUnsignedShort());
                default -> throw new IOException("Unsupported constant pool tag: " + tag + " at index " + i);
            }
        }
        return new ConstantPool(entries);
    }

    private List<FieldInfo> readFields(ConstantPool cp) throws IOException {
        int fieldsCount = in.readUnsignedShort();
        List<FieldInfo> fields = new ArrayList<>(fieldsCount);
        for (int i = 0; i < fieldsCount; i++) {
            int accessFlags = in.readUnsignedShort();
            String name = cp.getUtf8(in.readUnsignedShort());
            String descriptor = cp.getUtf8(in.readUnsignedShort());
            int attrsCount = in.readUnsignedShort();
            skipAttributes(attrsCount);
            fields.add(new FieldInfo(accessFlags, name, descriptor));
        }
        return fields;
    }

    private List<MethodInfo> readMethods(ConstantPool cp) throws IOException {
        int methodsCount = in.readUnsignedShort();
        List<MethodInfo> methods = new ArrayList<>(methodsCount);
        for (int i = 0; i < methodsCount; i++) {
            int accessFlags = in.readUnsignedShort();
            String name = cp.getUtf8(in.readUnsignedShort());
            String descriptor = cp.getUtf8(in.readUnsignedShort());
            int attrsCount = in.readUnsignedShort();
            CodeAttribute code = null;
            for (int a = 0; a < attrsCount; a++) {
                String attrName = cp.getUtf8(in.readUnsignedShort());
                long attrLen = Integer.toUnsignedLong(in.readInt());
                if ("Code".equals(attrName)) {
                    code = readCodeAttribute();
                } else {
                    skipExact(attrLen);
                }
            }
            methods.add(new MethodInfo(accessFlags, name, descriptor, code));
        }
        return methods;
    }

    private CodeAttribute readCodeAttribute() throws IOException {
        int maxStack = in.readUnsignedShort();
        int maxLocals = in.readUnsignedShort();
        int codeLength = in.readInt();
        if (codeLength < 0) {
            throw new IOException("Negative/too-large Code length: " + Integer.toUnsignedLong(codeLength));
        }
        byte[] code = in.readNBytes(codeLength);
        if (code.length != codeLength) {
            throw new EOFException("Unexpected EOF while reading Code bytes");
        }
        int exceptionTableLength = in.readUnsignedShort();
        skipExact(exceptionTableLength * 8L);

        int codeAttrsCount = in.readUnsignedShort();
        skipAttributes(codeAttrsCount);

        List<BytecodeInstruction> instructions = BytecodeDecoder.decode(code);
        return new CodeAttribute(maxStack, maxLocals, code, instructions);
    }

    private void skipAttributes(int count) throws IOException {
        for (int i = 0; i < count; i++) {
            in.readUnsignedShort(); // attribute_name_index
            long attrLen = Integer.toUnsignedLong(in.readInt());
            skipExact(attrLen);
        }
    }

    private void skipExact(long bytes) throws IOException {
        if (bytes > 0) {
            in.skipNBytes(bytes);
        }
    }
}

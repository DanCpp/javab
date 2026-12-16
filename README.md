# javab
Tiny JavaBytecode Decompiler. Written as a team project for nsu-syspro

## AST to Java source

`JavaSourcePrinter` renders an `AstClass` as Java source. The AST supports multiple methods, parameters, blocks, variable declarations, returns, `if`/`else`, classic `for` loops, and `while` loops. Conditions and loop expressions can be built from variable, literal, binary, assignment, and unary expression nodes. Control-flow bodies are represented as blocks, so generated branches and loops use braces.

This printer only renders an AST; constructing an AST from bytecode or SSA is a separate step.

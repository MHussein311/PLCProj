package plc.project;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

final class InterpreterTests {

    @ParameterizedTest
    @MethodSource
    void testSource(String test, Ast.Source ast, Object expected) {
        test(ast, expected, new Scope(null));
    }

    private static Stream<Arguments> testSource() {
        return Stream.of(
                Arguments.of("Field Addition", new Ast.Source(
                        Arrays.asList(
                                new Ast.Field("x", false, Optional.of(new Ast.Expression.Literal(BigInteger.ONE))),
                                new Ast.Field("y", false, Optional.of(new Ast.Expression.Literal(BigInteger.TEN)))
                        ),
                        Arrays.asList(new Ast.Method("main", Arrays.asList(), Arrays.asList(
                                new Ast.Statement.Return(new Ast.Expression.Binary("+",
                                        new Ast.Expression.Access(Optional.empty(), "x"),
                                        new Ast.Expression.Access(Optional.empty(), "y")
                                ))
                        )))
                ), BigInteger.valueOf(11)),
                Arguments.of("Main", new Ast.Source(
                        Arrays.asList(),
                        Arrays.asList(new Ast.Method("main", Arrays.asList(), Arrays.asList(
                                new Ast.Statement.Return(new Ast.Expression.Literal(BigInteger.ZERO)))
                        ))
                ), BigInteger.ZERO)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testField(String test, Ast.Field ast, Object expected) {
        Scope scope = test(ast, Environment.NIL.getValue(), new Scope(null));
        Assertions.assertEquals(expected, scope.lookupVariable(ast.getName()).getValue().getValue());
    }

    private static Stream<Arguments> testField() {
        return Stream.of(
                Arguments.of("Declaration", new Ast.Field("name", false, Optional.empty()), Environment.NIL.getValue()),
                Arguments.of("Initialization", new Ast.Field("name", false, Optional.of(new Ast.Expression.Literal(BigInteger.ONE))), BigInteger.ONE)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testMethod(String test, Ast.Method ast, List<Environment.PlcObject> args, Object expected) {
        Scope scope = test(ast, Environment.NIL.getValue(), new Scope(null));
        Assertions.assertEquals(expected, scope.lookupFunction(ast.getName(), args.size()).invoke(args).getValue());
    }

    private static Stream<Arguments> testMethod() {
        return Stream.of(
                Arguments.of("Main",
                        new Ast.Method("main", Arrays.asList(), Arrays.asList(
                                new Ast.Statement.Return(new Ast.Expression.Literal(BigInteger.ZERO)))
                        ),
                        Collections.emptyList(),
                        BigInteger.ZERO
                ),
                Arguments.of("One Parameter (Square)",
                        new Ast.Method("square", Arrays.asList("x"), Arrays.asList(
                                new Ast.Statement.Return(new Ast.Expression.Binary("*",
                                        new Ast.Expression.Access(Optional.empty(), "x"),
                                        new Ast.Expression.Access(Optional.empty(), "x")
                                ))
                        )),
                        Arrays.asList(Environment.create(BigInteger.TEN)),
                        BigInteger.valueOf(100)
                )
        );
    }

    @Test
    void testExpressionStatement() {
        PrintStream sysout = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
        try {
            test(new Ast.Statement.Expression(
                    new Ast.Expression.Function(Optional.empty(), "print", Arrays.asList(new Ast.Expression.Literal("Hello, World!")))
            ), Environment.NIL.getValue(), new Scope(null));
            Assertions.assertEquals("Hello, World!" + System.lineSeparator(), out.toString());
        } finally {
            System.setOut(sysout);
        }
    }

    @ParameterizedTest
    @MethodSource
    void testDeclarationStatement(String test, Ast.Statement.Declaration ast, Object expected) {
        Scope scope = test(ast, Environment.NIL.getValue(), new Scope(null));
        Assertions.assertEquals(expected, scope.lookupVariable(ast.getName()).getValue().getValue());
    }

    private static Stream<Arguments> testDeclarationStatement() {
        return Stream.of(
                Arguments.of("Declaration", new Ast.Statement.Declaration("name", Optional.empty()), Environment.NIL.getValue()),
                Arguments.of("Initialization", new Ast.Statement.Declaration("name", Optional.of(new Ast.Expression.Literal(BigInteger.ONE))), BigInteger.ONE)
        );
    }

    @Test
    void testVariableAssignmentStatement() {
        Scope scope = new Scope(null);
        scope.defineVariable("variable", false, Environment.NIL);
        test(new Ast.Statement.Assignment(
                new Ast.Expression.Access(Optional.empty(),"variable"),
                new Ast.Expression.Literal(BigInteger.ONE)
        ), Environment.NIL.getValue(), scope);
        Assertions.assertEquals(BigInteger.ONE, scope.lookupVariable("variable").getValue().getValue());
    }

    @Test
    void testFieldAssignmentStatement() {
        Scope scope = new Scope(null);
        Scope objectScope = new Scope(null);
        objectScope.defineVariable("field", false, Environment.NIL);
        scope.defineVariable("object", false, new Environment.PlcObject(objectScope, "object"));
        test(new Ast.Statement.Assignment(
                new Ast.Expression.Access(Optional.of(new Ast.Expression.Access(Optional.empty(), "object")),"field"),
                new Ast.Expression.Literal(BigInteger.ONE)
        ), Environment.NIL.getValue(), scope);
        Assertions.assertEquals(BigInteger.ONE, objectScope.lookupVariable("field").getValue().getValue());
    }

    @ParameterizedTest
    @MethodSource
    void testIfStatement(String test, Ast.Statement.If ast, Object expected) {
        Scope scope = new Scope(null);
        scope.defineVariable("num", false, Environment.NIL);
        test(ast, Environment.NIL.getValue(), scope);
        Assertions.assertEquals(expected, scope.lookupVariable("num").getValue().getValue());
    }

    private static Stream<Arguments> testIfStatement() {
        return Stream.of(
                Arguments.of("True Condition",
                        new Ast.Statement.If(
                                new Ast.Expression.Literal(true),
                                Arrays.asList(new Ast.Statement.Assignment(new Ast.Expression.Access(Optional.empty(),"num"), new Ast.Expression.Literal(BigInteger.ONE))),
                                Collections.emptyList()
                        ),
                        BigInteger.ONE
                ),
                Arguments.of("False Condition",
                        new Ast.Statement.If(
                                new Ast.Expression.Literal(false),
                                Collections.emptyList(),
                                Arrays.asList(new Ast.Statement.Assignment(new Ast.Expression.Access(Optional.empty(),"num"), new Ast.Expression.Literal(BigInteger.TEN)))
                        ),
                        BigInteger.TEN
                )
        );
    }

    @Test
    void testForStatement() {
        Scope scope = new Scope(null);
        scope.defineVariable("sum", false, Environment.create(BigInteger.ZERO));
        scope.defineVariable("num", false, Environment.NIL);
        test(new Ast.Statement.For(
                new Ast.Statement.Assignment(new Ast.Expression.Access(Optional.empty(), "num"), new Ast.Expression.Literal(BigInteger.ZERO)),
                new Ast.Expression.Binary("<",
                        new Ast.Expression.Access(Optional.empty(), "num"),
                        new Ast.Expression.Literal(BigInteger.valueOf(5))),
                new Ast.Statement.Assignment(new Ast.Expression.Access(Optional.empty(), "num"),
                        new Ast.Expression.Binary("+",
                                new Ast.Expression.Access(Optional.empty(), "num"),
                                new Ast.Expression.Literal(BigInteger.ONE))),
                Arrays.asList(new Ast.Statement.Assignment(
                        new Ast.Expression.Access(Optional.empty(),"sum"),
                        new Ast.Expression.Binary("+",
                                new Ast.Expression.Access(Optional.empty(),"sum"),
                                new Ast.Expression.Access(Optional.empty(),"num")
                        )
                ))
        ), Environment.NIL.getValue(), scope);
        Assertions.assertEquals(BigInteger.TEN, scope.lookupVariable("sum").getValue().getValue());
        Assertions.assertEquals(BigInteger.valueOf(5), scope.lookupVariable("num").getValue().getValue());
    }

    @Test
    void testWhileStatement() {
        Scope scope = new Scope(null);
        scope.defineVariable("num", false, Environment.create(BigInteger.ZERO));
        test(new Ast.Statement.While(
                new Ast.Expression.Binary("<",
                        new Ast.Expression.Access(Optional.empty(),"num"),
                        new Ast.Expression.Literal(BigInteger.TEN)
                ),
                Arrays.asList(new Ast.Statement.Assignment(
                        new Ast.Expression.Access(Optional.empty(),"num"),
                        new Ast.Expression.Binary("+",
                                new Ast.Expression.Access(Optional.empty(),"num"),
                                new Ast.Expression.Literal(BigInteger.ONE)
                        )
                ))
        ), Environment.NIL.getValue(), scope);
        Assertions.assertEquals(BigInteger.TEN, scope.lookupVariable("num").getValue().getValue());
    }

    @ParameterizedTest
    @MethodSource
    void testLiteralExpression(String test, Ast.Expression ast, Object expected) {
        test(ast, expected, new Scope(null));
    }

    private static Stream<Arguments> testLiteralExpression() {
        return Stream.of(
                Arguments.of("Nil", new Ast.Expression.Literal(null), Environment.NIL.getValue()),
                Arguments.of("Boolean", new Ast.Expression.Literal(true), true),
                Arguments.of("Integer", new Ast.Expression.Literal(BigInteger.ONE), BigInteger.ONE),
                Arguments.of("String", new Ast.Expression.Literal("string"), "string")
        );
    }

    @ParameterizedTest
    @MethodSource
    void testGroupExpression(String test, Ast.Expression ast, Object expected) {
        test(ast, expected, new Scope(null));
    }

    private static Stream<Arguments> testGroupExpression() {
        return Stream.of(
                Arguments.of("Literal", new Ast.Expression.Group(new Ast.Expression.Literal(BigInteger.ONE)), BigInteger.ONE),
                Arguments.of("Binary",
                        new Ast.Expression.Group(new Ast.Expression.Binary("+",
                                new Ast.Expression.Literal(BigInteger.ONE),
                                new Ast.Expression.Literal(BigInteger.TEN)
                        )),
                        BigInteger.valueOf(11)
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testBinaryExpression(String test, Ast.Expression ast, Object expected) {
        test(ast, expected, new Scope(null));
    }

    private static Stream<Arguments> testBinaryExpression() {
        return Stream.of(
                Arguments.of("And", new Ast.Expression.Binary("AND", new Ast.Expression.Literal(true), new Ast.Expression.Literal(false)), false),
                Arguments.of("Or (Short Circuit)", new Ast.Expression.Binary("OR", new Ast.Expression.Literal(true), new Ast.Expression.Access(Optional.empty(), "undefined")), true),
                Arguments.of("Less Than", new Ast.Expression.Binary("<", new Ast.Expression.Literal(BigInteger.ONE), new Ast.Expression.Literal(BigInteger.TEN)), true),
                Arguments.of("Equal", new Ast.Expression.Binary("==", new Ast.Expression.Literal(BigInteger.ONE), new Ast.Expression.Literal(BigInteger.TEN)), false),
                Arguments.of("Concatenation", new Ast.Expression.Binary("+", new Ast.Expression.Literal("a"), new Ast.Expression.Literal("b")), "ab"),
                Arguments.of("Addition", new Ast.Expression.Binary("+", new Ast.Expression.Literal(BigInteger.ONE), new Ast.Expression.Literal(BigInteger.TEN)), BigInteger.valueOf(11)),
                Arguments.of("Division", new Ast.Expression.Binary("/", new Ast.Expression.Literal(new BigDecimal("1.2")), new Ast.Expression.Literal(new BigDecimal("3.4"))), new BigDecimal("0.4"))
        );
    }

    @ParameterizedTest
    @MethodSource
    void testAccessExpression(String test, Ast.Expression ast, Object expected) {
        Scope scope = new Scope(null);
        scope.defineVariable("variable", false, Environment.create(1));
        Scope objectScope = new Scope(null);
        objectScope.defineVariable("field", false, Environment.create(1));
        scope.defineVariable("object", false, new Environment.PlcObject(objectScope, "object"));
        test(ast, expected, scope);
    }

    private static Stream<Arguments> testAccessExpression() {
        return Stream.of(
                Arguments.of("Variable", new Ast.Expression.Access(Optional.empty(), "variable"), 1),
                Arguments.of("Field", new Ast.Expression.Access(Optional.of(new Ast.Expression.Access(Optional.empty(), "object")), "field"), 1)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testFunctionExpression(String test, Ast.Expression ast, Object expected) {
        Scope scope = new Scope(null);
        List<String> log = new ArrayList<>();
        scope.defineFunction("function", 0, args -> Environment.create(1));
        scope.defineFunction("log", 1, args -> {
            log.add(String.valueOf(args.get(0).getValue()));
            return args.get(0);
        });
        test(ast, expected, scope);
        if (test.equals("Log")) {
            Assertions.assertEquals(Arrays.asList("1"), log);
        }
    }

    private static Stream<Arguments> testFunctionExpression() {
        return Stream.of(
                Arguments.of("Function", new Ast.Expression.Function(Optional.empty(), "function", Collections.emptyList()), 1),
                Arguments.of("Log", new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Literal(BigInteger.ONE))), BigInteger.ONE)
        );
    }

    @Test
    void testIfScope() {
        List<String> log = new ArrayList<>();
        Scope scope = new Scope(null);
        scope.defineFunction("log", 1, args -> {
            log.add(String.valueOf(args.get(0).getValue()));
            return Environment.NIL;
        });
        Ast.Source ast = new Ast.Source(Collections.emptyList(), Arrays.asList(
                new Ast.Method("main", Collections.emptyList(), Arrays.asList(
                        new Ast.Statement.Declaration("x", Optional.of(new Ast.Expression.Literal(BigInteger.ONE))),
                        new Ast.Statement.Declaration("y", Optional.of(new Ast.Expression.Literal(BigInteger.valueOf(2)))),
                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Access(Optional.empty(), "x")))),
                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Access(Optional.empty(), "y")))),
                        new Ast.Statement.If(new Ast.Expression.Literal(true),
                                Arrays.asList(
                                        new Ast.Statement.Declaration("x", Optional.of(new Ast.Expression.Literal(BigInteger.valueOf(3)))),
                                        new Ast.Statement.Assignment(new Ast.Expression.Access(Optional.empty(), "y"), new Ast.Expression.Literal(BigInteger.valueOf(4))),
                                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Access(Optional.empty(), "x")))),
                                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Access(Optional.empty(), "y"))))
                                ),
                                Collections.emptyList()
                        ),
                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Access(Optional.empty(), "x")))),
                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "log", Arrays.asList(new Ast.Expression.Access(Optional.empty(), "y")))),
                        new Ast.Statement.Return(new Ast.Expression.Literal(null))
                ))
        ));
        test(ast, Environment.NIL.getValue(), scope);
        Assertions.assertEquals(Arrays.asList("1", "2", "3", "4", "1", "4"), log);
    }

    @Test
    void testFunctionScope() {
        Ast.Source ast = new Ast.Source(
                Arrays.asList(
                        new Ast.Field("x", false, Optional.of(new Ast.Expression.Literal(BigInteger.ONE))),
                        new Ast.Field("y", false, Optional.of(new Ast.Expression.Literal(BigInteger.valueOf(2)))),
                        new Ast.Field("z", false, Optional.of(new Ast.Expression.Literal(BigInteger.valueOf(3))))
                ),
                Arrays.asList(
                        new Ast.Method("f", Arrays.asList("z"), Arrays.asList(
                                new Ast.Statement.Return(new Ast.Expression.Binary("+",
                                        new Ast.Expression.Access(Optional.empty(), "x"),
                                        new Ast.Expression.Binary("+",
                                                new Ast.Expression.Access(Optional.empty(), "y"),
                                                new Ast.Expression.Access(Optional.empty(), "z")
                                        )
                                ))
                        )),
                        new Ast.Method("main", Collections.emptyList(), Arrays.asList(
                                new Ast.Statement.Declaration("y", Optional.of(new Ast.Expression.Literal(BigInteger.valueOf(4)))),
                                new Ast.Statement.Return(new Ast.Expression.Function(Optional.empty(), "f",
                                        Arrays.asList(new Ast.Expression.Literal(BigInteger.valueOf(5)))))
                        ))
                )
        );
        test(ast, BigInteger.TEN, new Scope(null));
    }

    @ParameterizedTest
    @MethodSource
    void testErrors(String test, Ast ast) {
        test(ast, null, new Scope(null));
    }

    private static Stream<Arguments> testErrors() {
        return Stream.of(
                Arguments.of("Integer Decimal Subtraction", new Ast.Expression.Binary("-",
                        new Ast.Expression.Literal(BigInteger.ONE),
                        new Ast.Expression.Literal(BigDecimal.ONE)
                )),
                Arguments.of("While With String", new Ast.Statement.While(
                        new Ast.Expression.Literal("false"),
                        Collections.emptyList()
                )),
                Arguments.of("Redefined Field", new Ast.Source(
                        Arrays.asList(
                                new Ast.Field("name", false, Optional.empty()),
                                new Ast.Field("name", false, Optional.of(new Ast.Expression.Literal(BigInteger.ONE)))
                        ),
                        Collections.emptyList()
                ))
        );
    }

    private static Scope test(Ast ast, Object expected, Scope scope) {
        Interpreter interpreter = new Interpreter(scope);
        if (expected != null) {
            Assertions.assertEquals(expected, interpreter.visit(ast).getValue());
        } else {
            Assertions.assertThrows(RuntimeException.class, () -> interpreter.visit(ast));
        }
        return interpreter.getScope();
    }
}
package plc.project;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * This class contains the full suite of tests for the complete Parser (Part B).
 * It includes all tests from Part A and adds comprehensive tests for all
 * grammar rules, including source, fields, methods, and all statement types.
 */
final class ParserTests {

    @ParameterizedTest
    @MethodSource
    void testSource(String test, List<Token> tokens, Ast.Source expected) {
        test(tokens, expected, Parser::parseSource);
    }

    private static Stream<Arguments> testSource() {
        return Stream.of(
                Arguments.of("Empty Source",
                        Collections.emptyList(),
                        new Ast.Source(Collections.emptyList(), Collections.emptyList())
                ),
                Arguments.of("Field",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "LET", 0),
                                new Token(Token.Type.IDENTIFIER, "name", 4),
                                new Token(Token.Type.OPERATOR, "=", 9),
                                new Token(Token.Type.IDENTIFIER, "expr", 11),
                                new Token(Token.Type.OPERATOR, ";", 15)
                        ),
                        new Ast.Source(
                                Arrays.asList(new Ast.Field("name", false, Optional.of(new Ast.Expression.Access(Optional.empty(), "expr")))),
                                Collections.emptyList()
                        )
                ),
                Arguments.of("Method",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "DEF", 0),
                                new Token(Token.Type.IDENTIFIER, "name", 4),
                                new Token(Token.Type.OPERATOR, "(", 8),
                                new Token(Token.Type.OPERATOR, ")", 9),
                                new Token(Token.Type.IDENTIFIER, "DO", 11),
                                new Token(Token.Type.IDENTIFIER, "stmt", 14),
                                new Token(Token.Type.OPERATOR, ";", 18),
                                new Token(Token.Type.IDENTIFIER, "END", 20)
                        ),
                        new Ast.Source(
                                Collections.emptyList(),
                                Arrays.asList(new Ast.Method("name", Collections.emptyList(), Arrays.asList(
                                        new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt"))
                                )))
                        )
                ),
                Arguments.of("Field and Method",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "LET", 0),
                                new Token(Token.Type.IDENTIFIER, "name", 4),
                                new Token(Token.Type.OPERATOR, "=", 9),
                                new Token(Token.Type.IDENTIFIER, "expr", 11),
                                new Token(Token.Type.OPERATOR, ";", 15),
                                new Token(Token.Type.IDENTIFIER, "DEF", 17),
                                new Token(Token.Type.IDENTIFIER, "name", 21),
                                new Token(Token.Type.OPERATOR, "(", 25),
                                new Token(Token.Type.OPERATOR, ")", 26),
                                new Token(Token.Type.IDENTIFIER, "DO", 28),
                                new Token(Token.Type.IDENTIFIER, "stmt", 31),
                                new Token(Token.Type.OPERATOR, ";", 35),
                                new Token(Token.Type.IDENTIFIER, "END", 37)
                        ),
                        new Ast.Source(
                                Arrays.asList(new Ast.Field("name", false, Optional.of(new Ast.Expression.Access(Optional.empty(), "expr")))),
                                Arrays.asList(new Ast.Method("name", Collections.emptyList(), Arrays.asList(
                                        new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt"))
                                )))
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testDeclarationStatement(String test, List<Token> tokens, Ast.Statement.Declaration expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testDeclarationStatement() {
        return Stream.of(
                Arguments.of("Definition",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "LET", 0),
                                new Token(Token.Type.IDENTIFIER, "name", 4),
                                new Token(Token.Type.OPERATOR, ";", 8)
                        ),
                        new Ast.Statement.Declaration("name", Optional.empty())
                ),
                Arguments.of("Initialization",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "LET", 0),
                                new Token(Token.Type.IDENTIFIER, "name", 4),
                                new Token(Token.Type.OPERATOR, "=", 9),
                                new Token(Token.Type.IDENTIFIER, "expr", 11),
                                new Token(Token.Type.OPERATOR, ";", 15)
                        ),
                        new Ast.Statement.Declaration("name", Optional.of(new Ast.Expression.Access(Optional.empty(), "expr")))
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testIfStatement(String test, List<Token> tokens, Ast.Statement.If expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testIfStatement() {
        return Stream.of(
                Arguments.of("If",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "IF", 0),
                                new Token(Token.Type.IDENTIFIER, "expr", 3),
                                new Token(Token.Type.IDENTIFIER, "DO", 8),
                                new Token(Token.Type.IDENTIFIER, "stmt", 11),
                                new Token(Token.Type.OPERATOR, ";", 15),
                                new Token(Token.Type.IDENTIFIER, "END", 17)
                        ),
                        new Ast.Statement.If(
                                new Ast.Expression.Access(Optional.empty(), "expr"),
                                Arrays.asList(new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt"))),
                                Collections.emptyList()
                        )
                ),
                Arguments.of("If-Else",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "IF", 0),
                                new Token(Token.Type.IDENTIFIER, "expr", 3),
                                new Token(Token.Type.IDENTIFIER, "DO", 8),
                                new Token(Token.Type.IDENTIFIER, "stmt1", 11),
                                new Token(Token.Type.OPERATOR, ";", 16),
                                new Token(Token.Type.IDENTIFIER, "ELSE", 18),
                                new Token(Token.Type.IDENTIFIER, "stmt2", 23),
                                new Token(Token.Type.OPERATOR, ";", 28),
                                new Token(Token.Type.IDENTIFIER, "END", 30)
                        ),
                        new Ast.Statement.If(
                                new Ast.Expression.Access(Optional.empty(), "expr"),
                                Arrays.asList(new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt1"))),
                                Arrays.asList(new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt2")))
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testForStatement(String test, List<Token> tokens, Ast.Statement.For expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testForStatement() {
        return Stream.of(
                Arguments.of("Basic For",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "FOR", 0),
                                new Token(Token.Type.OPERATOR, "(", 4),
                                new Token(Token.Type.IDENTIFIER, "i", 5),
                                new Token(Token.Type.OPERATOR, "=", 7),
                                new Token(Token.Type.INTEGER, "0", 9),
                                new Token(Token.Type.OPERATOR, ";", 10),
                                new Token(Token.Type.IDENTIFIER, "i", 12),
                                new Token(Token.Type.OPERATOR, "<", 14),
                                new Token(Token.Type.INTEGER, "10", 16),
                                new Token(Token.Type.OPERATOR, ";", 18),
                                new Token(Token.Type.IDENTIFIER, "i", 20),
                                new Token(Token.Type.OPERATOR, "=", 22),
                                new Token(Token.Type.IDENTIFIER, "i", 24),
                                new Token(Token.Type.OPERATOR, "+", 26),
                                new Token(Token.Type.INTEGER, "1", 28),
                                new Token(Token.Type.OPERATOR, ")", 29),
                                new Token(Token.Type.IDENTIFIER, "stmt", 31),
                                new Token(Token.Type.OPERATOR, ";", 35),
                                new Token(Token.Type.IDENTIFIER, "END", 37)
                        ),
                        new Ast.Statement.For(
                                new Ast.Statement.Assignment(
                                        new Ast.Expression.Access(Optional.empty(), "i"),
                                        new Ast.Expression.Literal(new BigInteger("0"))
                                ),
                                new Ast.Expression.Binary("<",
                                        new Ast.Expression.Access(Optional.empty(), "i"),
                                        new Ast.Expression.Literal(new BigInteger("10"))
                                ),
                                new Ast.Statement.Assignment(
                                        new Ast.Expression.Access(Optional.empty(), "i"),
                                        new Ast.Expression.Binary("+",
                                                new Ast.Expression.Access(Optional.empty(), "i"),
                                                new Ast.Expression.Literal(new BigInteger("1"))
                                        )
                                ),
                                Arrays.asList(new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt")))
                        )
                ),
                Arguments.of("For Without Initializer",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "FOR", 0),
                                new Token(Token.Type.OPERATOR, "(", 4),
                                new Token(Token.Type.OPERATOR, ";", 5),
                                new Token(Token.Type.IDENTIFIER, "condition", 7),
                                new Token(Token.Type.OPERATOR, ";", 16),
                                new Token(Token.Type.OPERATOR, ")", 17),
                                new Token(Token.Type.IDENTIFIER, "END", 19)
                        ),
                        new Ast.Statement.For(
                                null,
                                new Ast.Expression.Access(Optional.empty(), "condition"),
                                null,
                                Collections.emptyList()
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testWhileStatement(String test, List<Token> tokens, Ast.Statement.While expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testWhileStatement() {
        return Stream.of(
                Arguments.of("While",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "WHILE", 0),
                                new Token(Token.Type.IDENTIFIER, "expr", 6),
                                new Token(Token.Type.IDENTIFIER, "DO", 11),
                                new Token(Token.Type.IDENTIFIER, "stmt", 14),
                                new Token(Token.Type.OPERATOR, ";", 18),
                                new Token(Token.Type.IDENTIFIER, "END", 20)
                        ),
                        new Ast.Statement.While(
                                new Ast.Expression.Access(Optional.empty(), "expr"),
                                Arrays.asList(new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "stmt")))
                        )
                ),
                Arguments.of("While With Empty Body",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "WHILE", 0),
                                new Token(Token.Type.IDENTIFIER, "expr", 6),
                                new Token(Token.Type.IDENTIFIER, "DO", 11),
                                new Token(Token.Type.IDENTIFIER, "END", 14)
                        ),
                        new Ast.Statement.While(
                                new Ast.Expression.Access(Optional.empty(), "expr"),
                                Collections.emptyList()
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testReturnStatement(String test, List<Token> tokens, Ast.Statement.Return expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testReturnStatement() {
        return Stream.of(
                Arguments.of("Return Value",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "RETURN", 0),
                                new Token(Token.Type.IDENTIFIER, "expr", 7),
                                new Token(Token.Type.OPERATOR, ";", 11)
                        ),
                        new Ast.Statement.Return(new Ast.Expression.Access(Optional.empty(), "expr"))
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testExpressionStatement(String test, List<Token> tokens, Ast.Statement.Expression expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testExpressionStatement() {
        return Stream.of(
                Arguments.of("Variable Statement",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "expr", 0), new Token(Token.Type.OPERATOR, ";", 4)),
                        new Ast.Statement.Expression(new Ast.Expression.Access(Optional.empty(), "expr"))
                ),
                Arguments.of("Function Statement",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "func", 0),
                                new Token(Token.Type.OPERATOR, "(", 4),
                                new Token(Token.Type.OPERATOR, ")", 5),
                                new Token(Token.Type.OPERATOR, ";", 6)
                        ),
                        new Ast.Statement.Expression(new Ast.Expression.Function(Optional.empty(), "func", Collections.emptyList()))
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testAssignmentStatement(String test, List<Token> tokens, Ast.Statement.Assignment expected) {
        test(tokens, expected, Parser::parseStatement);
    }

    private static Stream<Arguments> testAssignmentStatement() {
        return Stream.of(
                Arguments.of("Variable Assignment",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "name", 0),
                                new Token(Token.Type.OPERATOR, "=", 5),
                                new Token(Token.Type.IDENTIFIER, "expr", 7),
                                new Token(Token.Type.OPERATOR, ";", 11)
                        ),
                        new Ast.Statement.Assignment(
                                new Ast.Expression.Access(Optional.empty(), "name"),
                                new Ast.Expression.Access(Optional.empty(), "expr")
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testLiteralExpression(String test, List<Token> tokens, Ast.Expression.Literal expected) {
        test(tokens, expected, Parser::parseExpression);
    }

    private static Stream<Arguments> testLiteralExpression() {
        return Stream.of(
                Arguments.of("Nil Literal", Arrays.asList(new Token(Token.Type.IDENTIFIER, "NIL", 0)), new Ast.Expression.Literal(null)),
                Arguments.of("Boolean Literal", Arrays.asList(new Token(Token.Type.IDENTIFIER, "TRUE", 0)), new Ast.Expression.Literal(Boolean.TRUE)),
                Arguments.of("Integer Literal", Arrays.asList(new Token(Token.Type.INTEGER, "1", 0)), new Ast.Expression.Literal(new BigInteger("1"))),
                Arguments.of("Decimal Literal", Arrays.asList(new Token(Token.Type.DECIMAL, "2.0", 0)), new Ast.Expression.Literal(new BigDecimal("2.0"))),
                Arguments.of("Character Literal", Arrays.asList(new Token(Token.Type.CHARACTER, "'c'", 0)), new Ast.Expression.Literal('c')),
                Arguments.of("String Literal", Arrays.asList(new Token(Token.Type.STRING, "\"string\"", 0)), new Ast.Expression.Literal("string")),
                Arguments.of("Escape Character", Arrays.asList(new Token(Token.Type.STRING, "\"Hello,\\nWorld!\"", 0)), new Ast.Expression.Literal("Hello,\nWorld!"))
        );
    }

    @ParameterizedTest
    @MethodSource
    void testGroupExpression(String test, List<Token> tokens, Ast.Expression.Group expected) {
        test(tokens, expected, Parser::parseExpression);
    }

    private static Stream<Arguments> testGroupExpression() {
        return Stream.of(
                Arguments.of("Grouped Variable",
                        Arrays.asList(new Token(Token.Type.OPERATOR, "(", 0), new Token(Token.Type.IDENTIFIER, "expr", 1), new Token(Token.Type.OPERATOR, ")", 5)),
                        new Ast.Expression.Group(new Ast.Expression.Access(Optional.empty(), "expr"))
                ),
                Arguments.of("Grouped Binary",
                        Arrays.asList(
                                new Token(Token.Type.OPERATOR, "(", 0),
                                new Token(Token.Type.IDENTIFIER, "expr1", 1),
                                new Token(Token.Type.OPERATOR, "+", 7),
                                new Token(Token.Type.IDENTIFIER, "expr2", 9),
                                new Token(Token.Type.OPERATOR, ")", 14)
                        ),
                        new Ast.Expression.Group(new Ast.Expression.Binary("+",
                                new Ast.Expression.Access(Optional.empty(), "expr1"),
                                new Ast.Expression.Access(Optional.empty(), "expr2")
                        ))
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testBinaryExpression(String test, List<Token> tokens, Ast.Expression.Binary expected) {
        test(tokens, expected, Parser::parseExpression);
    }

    private static Stream<Arguments> testBinaryExpression() {
        return Stream.of(
                Arguments.of("Binary And",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.IDENTIFIER, "AND", 6), new Token(Token.Type.IDENTIFIER, "expr2", 10)),
                        new Ast.Expression.Binary("AND", new Ast.Expression.Access(Optional.empty(), "expr1"), new Ast.Expression.Access(Optional.empty(), "expr2"))
                ),
                Arguments.of("Binary Equality",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.OPERATOR, "==", 6), new Token(Token.Type.IDENTIFIER, "expr2", 9)),
                        new Ast.Expression.Binary("==", new Ast.Expression.Access(Optional.empty(), "expr1"), new Ast.Expression.Access(Optional.empty(), "expr2"))
                ),
                Arguments.of("Binary Addition",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.OPERATOR, "+", 6), new Token(Token.Type.IDENTIFIER, "expr2", 8)),
                        new Ast.Expression.Binary("+", new Ast.Expression.Access(Optional.empty(), "expr1"), new Ast.Expression.Access(Optional.empty(), "expr2"))
                ),
                Arguments.of("Binary Multiplication",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.OPERATOR, "*", 6), new Token(Token.Type.IDENTIFIER, "expr2", 8)),
                        new Ast.Expression.Binary("*", new Ast.Expression.Access(Optional.empty(), "expr1"), new Ast.Expression.Access(Optional.empty(), "expr2"))
                ),
                Arguments.of("Priority Addition Multiplication",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.OPERATOR, "+", 6), new Token(Token.Type.IDENTIFIER, "expr2", 8),
                                new Token(Token.Type.OPERATOR, "*", 14), new Token(Token.Type.IDENTIFIER, "expr3", 16)
                        ),
                        new Ast.Expression.Binary("+",
                                new Ast.Expression.Access(Optional.empty(), "expr1"),
                                new Ast.Expression.Binary("*", new Ast.Expression.Access(Optional.empty(), "expr2"), new Ast.Expression.Access(Optional.empty(), "expr3"))
                        )
                ),
                Arguments.of("Priority And Or",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.IDENTIFIER, "AND", 6), new Token(Token.Type.IDENTIFIER, "expr2", 10),
                                new Token(Token.Type.IDENTIFIER, "OR", 16), new Token(Token.Type.IDENTIFIER, "expr3", 19)
                        ),
                        new Ast.Expression.Binary("OR",
                                new Ast.Expression.Binary("AND", new Ast.Expression.Access(Optional.empty(), "expr1"), new Ast.Expression.Access(Optional.empty(), "expr2")),
                                new Ast.Expression.Access(Optional.empty(), "expr3")
                        )
                ),
                Arguments.of("Priority Equals Not Equals",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "expr1", 0), new Token(Token.Type.OPERATOR, "==", 6), new Token(Token.Type.IDENTIFIER, "expr2", 9),
                                new Token(Token.Type.OPERATOR, "!=", 15), new Token(Token.Type.IDENTIFIER, "expr3", 18)
                        ),
                        new Ast.Expression.Binary("!=",
                                new Ast.Expression.Binary("==", new Ast.Expression.Access(Optional.empty(), "expr1"), new Ast.Expression.Access(Optional.empty(), "expr2")),
                                new Ast.Expression.Access(Optional.empty(), "expr3")
                        )
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testAccessExpression(String test, List<Token> tokens, Ast.Expression.Access expected) {
        test(tokens, expected, Parser::parseExpression);
    }

    private static Stream<Arguments> testAccessExpression() {
        return Stream.of(
                Arguments.of("Variable",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "name", 0)),
                        new Ast.Expression.Access(Optional.empty(), "name")
                ),
                Arguments.of("Field Access",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "obj", 0), new Token(Token.Type.OPERATOR, ".", 3), new Token(Token.Type.IDENTIFIER, "field", 4)),
                        new Ast.Expression.Access(Optional.of(new Ast.Expression.Access(Optional.empty(), "obj")), "field")
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testFunctionExpression(String test, List<Token> tokens, Ast.Expression.Function expected) {
        test(tokens, expected, Parser::parseExpression);
    }

    private static Stream<Arguments> testFunctionExpression() {
        return Stream.of(
                Arguments.of("Zero Arguments",
                        Arrays.asList(new Token(Token.Type.IDENTIFIER, "name", 0), new Token(Token.Type.OPERATOR, "(", 4), new Token(Token.Type.OPERATOR, ")", 5)),
                        new Ast.Expression.Function(Optional.empty(), "name", Collections.emptyList())
                ),
                Arguments.of("Multiple Arguments",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "name", 0), new Token(Token.Type.OPERATOR, "(", 4),
                                new Token(Token.Type.IDENTIFIER, "expr1", 5), new Token(Token.Type.OPERATOR, ",", 10),
                                new Token(Token.Type.IDENTIFIER, "expr2", 12), new Token(Token.Type.OPERATOR, ",", 17),
                                new Token(Token.Type.IDENTIFIER, "expr3", 19), new Token(Token.Type.OPERATOR, ")", 24)
                        ),
                        new Ast.Expression.Function(Optional.empty(), "name", Arrays.asList(
                                new Ast.Expression.Access(Optional.empty(), "expr1"),
                                new Ast.Expression.Access(Optional.empty(), "expr2"),
                                new Ast.Expression.Access(Optional.empty(), "expr3")
                        ))
                ),
                Arguments.of("Method Call",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "obj", 0), new Token(Token.Type.OPERATOR, ".", 3),
                                new Token(Token.Type.IDENTIFIER, "method", 4), new Token(Token.Type.OPERATOR, "(", 10), new Token(Token.Type.OPERATOR, ")", 11)
                        ),
                        new Ast.Expression.Function(Optional.of(new Ast.Expression.Access(Optional.empty(), "obj")), "method", Collections.emptyList())
                )
        );
    }

    @ParameterizedTest
    @MethodSource
    void testException(String test, List<Token> tokens, Class<ParseException> expected) {
        test(tokens, null, (Function<Parser, Ast>) (Parser p) -> {
            if (test.contains("Source")) {
                return p.parseSource();
            } else if (test.contains("Expression")) { // Expression-level errors
                return p.parseExpression();
            } else { // Statement-level errors are the default
                return p.parseStatement();
            }
        });
    }

    private static Stream<Arguments> testException() {
        return Stream.of(
                // Source Level Errors
                Arguments.of("Invalid Source (Method Before Field)",
                        Arrays.asList(
                                new Token(Token.Type.IDENTIFIER, "DEF", 0), new Token(Token.Type.IDENTIFIER, "name", 4),
                                new Token(Token.Type.OPERATOR, "(", 8), new Token(Token.Type.OPERATOR, ")", 9),
                                new Token(Token.Type.IDENTIFIER, "DO", 11), new Token(Token.Type.IDENTIFIER, "END", 14),
                                new Token(Token.Type.IDENTIFIER, "LET", 18), new Token(Token.Type.IDENTIFIER, "name", 22),
                                new Token(Token.Type.OPERATOR, ";", 26)
                        ),
                        ParseException.class
                ),

                // Statement Level Errors
                Arguments.of("Missing Semicolon", Arrays.asList(new Token(Token.Type.IDENTIFIER, "f", 0)), ParseException.class),
                Arguments.of("Missing Value Assignment", Arrays.asList(new Token(Token.Type.IDENTIFIER, "name", 0), new Token(Token.Type.OPERATOR, "=", 5), new Token(Token.Type.OPERATOR, ";", 6)), ParseException.class),
                Arguments.of("Missing DO in If", Arrays.asList(new Token(Token.Type.IDENTIFIER, "IF", 0), new Token(Token.Type.IDENTIFIER, "expr", 3)), ParseException.class),
                Arguments.of("Invalid DO in If", Arrays.asList(new Token(Token.Type.IDENTIFIER, "IF", 0), new Token(Token.Type.IDENTIFIER, "expr", 3), new Token(Token.Type.IDENTIFIER, "THEN", 8)), ParseException.class),
                Arguments.of("Missing END in For", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "FOR", 0), new Token(Token.Type.OPERATOR, "(", 4), new Token(Token.Type.OPERATOR, ";", 5),
                        new Token(Token.Type.IDENTIFIER, "expr", 6), new Token(Token.Type.OPERATOR, ";", 10), new Token(Token.Type.OPERATOR, ")", 11),
                        new Token(Token.Type.IDENTIFIER, "stmt", 13), new Token(Token.Type.OPERATOR, ";", 17)
                ), ParseException.class),
                Arguments.of("Missing END in While", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "WHILE", 0), new Token(Token.Type.IDENTIFIER, "expr", 6), new Token(Token.Type.IDENTIFIER, "DO", 11)
                ), ParseException.class),
                Arguments.of("Missing Value in Return", Arrays.asList(new Token(Token.Type.IDENTIFIER, "RETURN", 0), new Token(Token.Type.OPERATOR, ";", 6)), ParseException.class),

                // Expression Level Errors
                Arguments.of("Invalid Expression", Arrays.asList(new Token(Token.Type.OPERATOR, "?", 0)), ParseException.class),
                Arguments.of("Missing Closing Parenthesis Expression", Arrays.asList(new Token(Token.Type.OPERATOR, "(", 0), new Token(Token.Type.IDENTIFIER, "expr", 1)), ParseException.class),
                Arguments.of("Invalid Closing Parenthesis Expression", Arrays.asList(new Token(Token.Type.OPERATOR, "(", 0), new Token(Token.Type.IDENTIFIER, "expr", 1), new Token(Token.Type.OPERATOR, "]", 5)), ParseException.class),
                Arguments.of("Missing Operand Binary Expression", Arrays.asList(new Token(Token.Type.IDENTIFIER, "expr", 0), new Token(Token.Type.OPERATOR, "-", 5)), ParseException.class),
                Arguments.of("Invalid Access Name Expression", Arrays.asList(new Token(Token.Type.IDENTIFIER, "obj", 0), new Token(Token.Type.OPERATOR, ".", 3), new Token(Token.Type.INTEGER, "5", 4)), ParseException.class),
                Arguments.of("Trailing Comma Function Expression", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "name", 0), new Token(Token.Type.OPERATOR, "(", 4),
                        new Token(Token.Type.IDENTIFIER, "expr", 5), new Token(Token.Type.OPERATOR, ",", 9), new Token(Token.Type.OPERATOR, ")", 10)
                ), ParseException.class)
        );
    }

    /**
     * Standard test function. If expected is null, a ParseException is expected
     * to be thrown.
     */
    private static <T extends Ast> void test(List<Token> tokens, T expected, Function<Parser, T> function) {
        Parser parser = new Parser(tokens);
        if (expected != null) {
            Assertions.assertEquals(expected, function.apply(parser));
            Assertions.assertFalse(parser.hasTokens(), "Parser did not consume all tokens.");
        } else {
            Assertions.assertThrows(ParseException.class, () -> function.apply(parser));
        }
    }
}
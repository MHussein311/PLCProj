package plc.project;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public class LexerTests {

    @ParameterizedTest
    @MethodSource
    void testIdentifier(String test, String input, boolean success) {
        test(input, Token.Type.IDENTIFIER, success);
    }

    private static Stream<Arguments> testIdentifier() {
        return Stream.of(
                Arguments.of("Alphabetic", "abc", true),
                Arguments.of("Alphanumeric", "abc123", true),
                Arguments.of("Hyphens", "a-b-c", true),
                Arguments.of("Only Underscores", "___", true),
                Arguments.of("Leading Underscore", "_abc", true),
                Arguments.of("Capitals", "ABC", true),
                Arguments.of("Short Identifier", "a", true),
                Arguments.of("Long Identifier", "abcdefghijklmnopqrstuvwxyz012346789_-", true),
                Arguments.of("AND", "AND", true),
                Arguments.of("OR", "OR", true),
                //Failing cases from original test
                Arguments.of("Leading Hyphen", "-five", false),
                Arguments.of("Leading Digit", "1fish2fish3fishbluefish", false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testInteger(String test, String input, boolean success) {
        test(input, Token.Type.INTEGER, success);
    }

    private static Stream<Arguments> testInteger() {
        return Stream.of(
                Arguments.of("Single Digit", "1", true),
                Arguments.of("Positive Integer", "+1", true),
                Arguments.of("Multiple Digits", "123", true),
                Arguments.of("Above Long Max", "123456789123456789123456789", true),
                Arguments.of("Negative Integer", "-1", true),
                //Failing case from original test
                Arguments.of("Leading Zero", "01", false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testDecimal(String test, String input, boolean success) {
        test(input, Token.Type.DECIMAL, success);
    }

    private static Stream<Arguments> testDecimal() {
        return Stream.of(
                Arguments.of("Single Digits", "1.0", true),
                Arguments.of("Multiple Digits", "123.456", true),
                Arguments.of("Above Integer Precision", "9007199254740993.0", true),
                Arguments.of("Negative Decimal", "-1.0", true),
                Arguments.of("Negative Zero", "-0.0", true),
                Arguments.of("Positive Number", "+123.321", true),
                Arguments.of("Trailing Zeros", "111.000", true),
                //Failing cases from original test
                Arguments.of("Trailing Decimal", "1.", false),
                Arguments.of("Leading Decimal", ".5", false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testCharacter(String test, String input, boolean success) {
        test(input, Token.Type.CHARACTER, success);
    }

    private static Stream<Arguments> testCharacter() {
        return Stream.of(
                Arguments.of("Alphabetic", "'c'", true),
                Arguments.of("Digit", "'1'", true),
                Arguments.of("Unicode", "'ρ'", true),
                Arguments.of("Space", "' '", true),
                Arguments.of("Single Quote Escape", "'\\''", true),
                Arguments.of("Backslash Escape", "'\\\\'", true),
                //Failing Cases
                Arguments.of("Empty", "''", false),
                Arguments.of("Multiple", "'abc'", false),
                Arguments.of("Unterminated", "'", false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testString(String test, String input, boolean success) {
        test(input, Token.Type.STRING, success);
    }

    private static Stream<Arguments> testString() {
        return Stream.of(
                Arguments.of("Empty", "\"\"", true),
                Arguments.of("Single Character", "\"c\"", true),
                Arguments.of("Alphabetic", "\"abc\"", true),
                Arguments.of("Numeric", "\"123\"", true),
                Arguments.of("Symbols", "\"!@#$%^&*\"", true),
                Arguments.of("Unicode", "\"ρ★⚡\"", true),
                Arguments.of("Whitespace", "\" \b\t\"", true),
                Arguments.of("Valid Escape", "\"Hello, \\nWorld!\"", true),
                Arguments.of("Alphabetic Escapes", "\"a\\bcdefghijklm\\nopq\\rs\\tuvwxyz\"", true),
                Arguments.of("Special Escapes", "\"sq\\'dq\\\"bs\\\\\"", true),
                Arguments.of("Unicode Escapes", "\"a\\u0000b\\u12ABc\"", true),
                //Failing cases
                Arguments.of("Unterminated", "\"unterminated", false),
                Arguments.of("Unterminated Newline", "\"unterminated\n\"", false),
                Arguments.of("Invalid Escape", "\"abc\\0123\"", false),
                Arguments.of("Unterminated Empty Quote", "\"", false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testOperator(String test, String input, boolean success) {
        test(input, Arrays.asList(new Token(Token.Type.OPERATOR, input, 0)), success);
    }

    private static Stream<Arguments> testOperator() {
        return Stream.of(
                Arguments.of("Remainder", "%", true),
                Arguments.of("Unicode", "ρ", true),
                Arguments.of("Greater Than", ">", true),
                Arguments.of("Not Equals", "!=", true),
                Arguments.of("Less Than Equals", "<=", true),
                Arguments.of("Plus", "+", true),
                Arguments.of("Hyphen", "-", true),
                //Failing cases
                Arguments.of("Space", " ", false),
                Arguments.of("Tab", "\t", false),
                Arguments.of("Form Feed", "\f", false)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testWhitespace(String test, String input, List<Token> expected) {
        test(input, expected, true);
    }

    private static Stream<Arguments> testWhitespace() {
        return Stream.of(
                Arguments.of("Space", "one two", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 4)
                )),
                Arguments.of("Tab", "one\ttwo", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 4)
                )),
                Arguments.of("Backspace", "one\btwo", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 4)
                )),
                Arguments.of("Windows EOL", "one\r\ntwo", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 5)
                )),
                Arguments.of("Mixed Whitespace", "one \b\r\n\ttwo", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 7)
                )),
                Arguments.of("Multiple Spaces", "one    two", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 7)
                )),
                Arguments.of("Leading Whitespace", "      token", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "token", 6)
                )),
                Arguments.of("Trailing Whitespace", "token    ", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "token", 0)
                )),
                Arguments.of("Only Whitespace", "      ", Arrays.asList()),
                Arguments.of("Other Whitespace", "one\u000B\u000Ctwo", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "one", 0),
                        new Token(Token.Type.IDENTIFIER, "two", 3)
                ))
        );
    }

    @ParameterizedTest
    @MethodSource
    void testMixedToken(String test, String input, List<Token> expected) {
        test(input, expected, true);
    }

    private static Stream<Arguments> testMixedToken() {
        return Stream.of(
                Arguments.of("All Types", "abc 123 456.789 'c' \"string\" %", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "abc", 0),
                        new Token(Token.Type.INTEGER, "123", 4),
                        new Token(Token.Type.DECIMAL, "456.789", 8),
                        new Token(Token.Type.CHARACTER, "'c'", 16),
                        new Token(Token.Type.STRING, "\"string\"", 20),
                        new Token(Token.Type.OPERATOR, "%", 29)
                )),
                Arguments.of("Leading Digit", "1fish2fish", Arrays.asList(
                        new Token(Token.Type.INTEGER, "1", 0),
                        new Token(Token.Type.IDENTIFIER, "fish2fish", 1)
                )),
                Arguments.of("Leading Decimal", ".5", Arrays.asList(
                        new Token(Token.Type.OPERATOR, ".", 0),
                        new Token(Token.Type.INTEGER, "5", 1)
                )),
                Arguments.of("Double Decimal", "1..0", Arrays.asList(
                        new Token(Token.Type.INTEGER, "1", 0),
                        new Token(Token.Type.OPERATOR, "..", 1),
                        new Token(Token.Type.INTEGER, "0", 3)
                )),
                Arguments.of("Multiple Decimals", "1.2.3", Arrays.asList(
                        new Token(Token.Type.DECIMAL, "1.2", 0),
                        new Token(Token.Type.OPERATOR, ".", 3),
                        new Token(Token.Type.INTEGER, "3", 4)
                )),
                Arguments.of("Number Method", "1.toString()", Arrays.asList(
                        new Token(Token.Type.INTEGER, "1", 0),
                        new Token(Token.Type.OPERATOR, ".", 1),
                        new Token(Token.Type.IDENTIFIER, "toString", 2),
                        new Token(Token.Type.OPERATOR, "(", 10),
                        new Token(Token.Type.OPERATOR, ")", 11)
                )),
                Arguments.of("Not Subtraction", "15-10", Arrays.asList(
                        new Token(Token.Type.INTEGER, "15", 0),
                        new Token(Token.Type.OPERATOR, "-", 2),
                        new Token(Token.Type.INTEGER, "10", 3)
                )),
                Arguments.of("Inner String", "abc\"str\"123", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "abc", 0),
                        new Token(Token.Type.STRING, "\"str\"", 3),
                        new Token(Token.Type.INTEGER, "123", 8)
                )),
                Arguments.of("Weird Quotes", "'\"'string\"'\"'", Arrays.asList(
                        new Token(Token.Type.CHARACTER, "'\"'", 0),
                        new Token(Token.Type.IDENTIFIER, "string", 3),
                        new Token(Token.Type.CHARACTER, "\"'\"", 9)
                )),
                Arguments.of("All The Quotes", "\"\"\"\"\"\"\"\"\"\"", Arrays.asList(
                        new Token(Token.Type.STRING, "\"\"", 0),
                        new Token(Token.Type.STRING, "\"\"", 2),
                        new Token(Token.Type.STRING, "\"\"", 4),
                        new Token(Token.Type.STRING, "\"\"", 6),
                        new Token(Token.Type.STRING, "\"\"", 8)
                )),
                Arguments.of("Equals Combinations", "!====", Arrays.asList(
                        new Token(Token.Type.OPERATOR, "!==", 0),
                        new Token(Token.Type.OPERATOR, "==", 3)
                )),
                Arguments.of("Spaceship Operator", "<=>", Arrays.asList(
                        new Token(Token.Type.OPERATOR, "<=>", 0)
                )),
                Arguments.of("Right Bitshift", ">>", Arrays.asList(
                        new Token(Token.Type.OPERATOR, ">>", 0)
                )),
                Arguments.of("Null Character", "null\0", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "null", 0)
                )),
                Arguments.of("Operator Integer", "+0", Arrays.asList(
                        new Token(Token.Type.INTEGER, "+0", 0)
                ))
        );
    }

    @ParameterizedTest
    @MethodSource
    void testParseException(String test, String input, int index) {
        ParseException exception = Assertions.assertThrows(ParseException.class,
                () -> new Lexer(input).lex());
        Assertions.assertEquals(index, exception.getIndex());
    }

    private static Stream<Arguments> testParseException() {
        return Stream.of(
                Arguments.of("Empty Character", "''", 1),
                Arguments.of("Unterminated Character", "'c", 2),
                Arguments.of("Newline Unterminated String", "\"unterminated\n\"", 12),
                Arguments.of("Invalid Escape", "\"invalid\\escape\"", 8),
                Arguments.of("Invalid Unicode Escape", "\"\\u123\"", 6)
        );
    }

    @ParameterizedTest
    @MethodSource
    void testExamples(String test, String input, List<Token> expected) {
        test(input, expected, true);
    }

    private static Stream<Arguments> testExamples() {
        return Stream.of(
                Arguments.of("Define", "FUN f(x, y, z) DO END", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "FUN", 0),
                        new Token(Token.Type.IDENTIFIER, "f", 4),
                        new Token(Token.Type.OPERATOR, "(", 5),
                        new Token(Token.Type.IDENTIFIER, "x", 6),
                        new Token(Token.Type.OPERATOR, ",", 7),
                        new Token(Token.Type.IDENTIFIER, "y", 9),
                        new Token(Token.Type.OPERATOR, ",", 10),
                        new Token(Token.Type.IDENTIFIER, "z", 12),
                        new Token(Token.Type.OPERATOR, ")", 13),
                        new Token(Token.Type.IDENTIFIER, "DO", 15),
                        new Token(Token.Type.IDENTIFIER, "END", 18)
                )),
                Arguments.of("Declaration", "LET name;", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "LET", 0),
                        new Token(Token.Type.IDENTIFIER, "name", 4),
                        new Token(Token.Type.OPERATOR, ";", 8)
                )),
                Arguments.of("Initialization", "LET name = expr;", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "LET", 0),
                        new Token(Token.Type.IDENTIFIER, "name", 4),
                        new Token(Token.Type.OPERATOR, "=", 9),
                        new Token(Token.Type.IDENTIFIER, "expr", 11),
                        new Token(Token.Type.OPERATOR, ";", 15)
                )),
                Arguments.of("Assignment", "name = expr;", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "name", 0),
                        new Token(Token.Type.OPERATOR, "=", 5),
                        new Token(Token.Type.IDENTIFIER, "expr", 7),
                        new Token(Token.Type.OPERATOR, ";", 11)
                )),
                Arguments.of("If", "IF expr DO stmt1; ELSE stmt2; END", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "IF", 0),
                        new Token(Token.Type.IDENTIFIER, "expr", 3),
                        new Token(Token.Type.IDENTIFIER, "DO", 8),
                        new Token(Token.Type.IDENTIFIER, "stmt1", 11),
                        new Token(Token.Type.OPERATOR, ";", 16),
                        new Token(Token.Type.IDENTIFIER, "ELSE", 18),
                        new Token(Token.Type.IDENTIFIER, "stmt2", 23),
                        new Token(Token.Type.OPERATOR, ";", 28),
                        new Token(Token.Type.IDENTIFIER, "END", 30)
                )),
                Arguments.of("While", "WHILE expr DO stmt; END", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "WHILE", 0),
                        new Token(Token.Type.IDENTIFIER, "expr", 6),
                        new Token(Token.Type.IDENTIFIER, "DO", 11),
                        new Token(Token.Type.IDENTIFIER, "stmt", 14),
                        new Token(Token.Type.OPERATOR, ";", 18),
                        new Token(Token.Type.IDENTIFIER, "END", 20)
                )),
                Arguments.of("Binary", "x + 1 == y / 2.0 - 3", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "x", 0),
                        new Token(Token.Type.OPERATOR, "+", 2),
                        new Token(Token.Type.INTEGER, "1", 4),
                        new Token(Token.Type.OPERATOR, "==", 6),
                        new Token(Token.Type.IDENTIFIER, "y", 9),
                        new Token(Token.Type.OPERATOR, "/", 11),
                        new Token(Token.Type.DECIMAL, "2.0", 13),
                        new Token(Token.Type.OPERATOR, "-", 17),
                        new Token(Token.Type.INTEGER, "3", 19)
                )),
                Arguments.of("Function", "print(\"Hello\", separator, \"World!\")", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "print", 0),
                        new Token(Token.Type.OPERATOR, "(", 5),
                        new Token(Token.Type.STRING, "\"Hello\"", 6),
                        new Token(Token.Type.OPERATOR, ",", 13),
                        new Token(Token.Type.IDENTIFIER, "separator", 15),
                        new Token(Token.Type.OPERATOR, ",", 24),
                        new Token(Token.Type.STRING, "\"World!\"", 26),
                        new Token(Token.Type.OPERATOR, ")", 34)
                )),
                Arguments.of("Chain", "obj.field.method()", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "obj", 0),
                        new Token(Token.Type.OPERATOR, ".", 3),
                        new Token(Token.Type.IDENTIFIER, "field", 4),
                        new Token(Token.Type.OPERATOR, ".", 9),
                        new Token(Token.Type.IDENTIFIER, "method", 10),
                        new Token(Token.Type.OPERATOR, "(", 16),
                        new Token(Token.Type.OPERATOR, ")", 17)
                )),
                Arguments.of("FizzBuzz", "LET i = 1;\n" +
                        "WHILE i != 100 DO\n" +
                        "    IF rem(i, 3) == 0 AND rem(i, 5) == 0 DO\n" +
                        "        print(\"FizzBuzz\");\n" +
                        "    ELSE IF rem(i, 3) == 0 DO\n" +
                        "        print(\"Fizz\");\n" +
                        "    ELSE IF rem(i, 5) == 0 DO\n" +
                        "        print(\"Buzz\");\n" +
                        "    ELSE\n" +
                        "        print(i);\n" +
                        "    END END END\n" +
                        "    i = i + 1;\n" +
                        "END", Arrays.asList(
                        new Token(Token.Type.IDENTIFIER, "LET", 0),
                        new Token(Token.Type.IDENTIFIER, "i", 4),
                        new Token(Token.Type.OPERATOR, "=", 6),
                        new Token(Token.Type.INTEGER, "1", 8),
                        new Token(Token.Type.OPERATOR, ";", 9),
                        new Token(Token.Type.IDENTIFIER, "WHILE", 11),
                        new Token(Token.Type.IDENTIFIER, "i", 17),
                        new Token(Token.Type.OPERATOR, "!=", 19),
                        new Token(Token.Type.INTEGER, "100", 22),
                        new Token(Token.Type.IDENTIFIER, "DO", 26),
                        new Token(Token.Type.IDENTIFIER, "IF", 33),
                        new Token(Token.Type.IDENTIFIER, "rem", 36),
                        new Token(Token.Type.OPERATOR, "(", 39),
                        new Token(Token.Type.IDENTIFIER, "i", 40),
                        new Token(Token.Type.OPERATOR, ",", 41),
                        new Token(Token.Type.INTEGER, "3", 43),
                        new Token(Token.Type.OPERATOR, ")", 44),
                        new Token(Token.Type.OPERATOR, "==", 46),
                        new Token(Token.Type.INTEGER, "0", 49),
                        new Token(Token.Type.IDENTIFIER, "AND", 51),
                        new Token(Token.Type.IDENTIFIER, "rem", 55),
                        new Token(Token.Type.OPERATOR, "(", 58),
                        new Token(Token.Type.IDENTIFIER, "i", 59),
                        new Token(Token.Type.OPERATOR, ",", 60),
                        new Token(Token.Type.INTEGER, "5", 62),
                        new Token(Token.Type.OPERATOR, ")", 63),
                        new Token(Token.Type.OPERATOR, "==", 65),
                        new Token(Token.Type.INTEGER, "0", 68),
                        new Token(Token.Type.IDENTIFIER, "DO", 70),
                        new Token(Token.Type.IDENTIFIER, "print", 80),
                        new Token(Token.Type.OPERATOR, "(", 85),
                        new Token(Token.Type.STRING, "\"FizzBuzz\"", 86),
                        new Token(Token.Type.OPERATOR, ")", 96),
                        new Token(Token.Type.OPERATOR, ";", 97),
                        new Token(Token.Type.IDENTIFIER, "ELSE", 103),
                        new Token(Token.Type.IDENTIFIER, "IF", 108),
                        new Token(Token.Type.IDENTIFIER, "rem", 111),
                        new Token(Token.Type.OPERATOR, "(", 114),
                        new Token(Token.Type.IDENTIFIER, "i", 115),
                        new Token(Token.Type.OPERATOR, ",", 116),
                        new Token(Token.Type.INTEGER, "3", 118),
                        new Token(Token.Type.OPERATOR, ")", 119),
                        new Token(Token.Type.OPERATOR, "==", 121),
                        new Token(Token.Type.INTEGER, "0", 124),
                        new Token(Token.Type.IDENTIFIER, "DO", 126),
                        new Token(Token.Type.IDENTIFIER, "print", 136),
                        new Token(Token.Type.OPERATOR, "(", 141),
                        new Token(Token.Type.STRING, "\"Fizz\"", 142),
                        new Token(Token.Type.OPERATOR, ")", 148),
                        new Token(Token.Type.OPERATOR, ";", 149),
                        new Token(Token.Type.IDENTIFIER, "ELSE", 155),
                        new Token(Token.Type.IDENTIFIER, "IF", 160),
                        new Token(Token.Type.IDENTIFIER, "rem", 163),
                        new Token(Token.Type.OPERATOR, "(", 166),
                        new Token(Token.Type.IDENTIFIER, "i", 167),
                        new Token(Token.Type.OPERATOR, ",", 168),
                        new Token(Token.Type.INTEGER, "5", 170),
                        new Token(Token.Type.OPERATOR, ")", 171),
                        new Token(Token.Type.OPERATOR, "==", 173),
                        new Token(Token.Type.INTEGER, "0", 176),
                        new Token(Token.Type.IDENTIFIER, "DO", 178),
                        new Token(Token.Type.IDENTIFIER, "print", 188),
                        new Token(Token.Type.OPERATOR, "(", 193),
                        new Token(Token.Type.STRING, "\"Buzz\"", 194),
                        new Token(Token.Type.OPERATOR, ")", 200),
                        new Token(Token.Type.OPERATOR, ";", 201),
                        new Token(Token.Type.IDENTIFIER, "ELSE", 207),
                        new Token(Token.Type.IDENTIFIER, "print", 216),
                        new Token(Token.Type.OPERATOR, "(", 221),
                        new Token(Token.Type.IDENTIFIER, "i", 222),
                        new Token(Token.Type.OPERATOR, ")", 223),
                        new Token(Token.Type.OPERATOR, ";", 224),
                        new Token(Token.Type.IDENTIFIER, "END", 230),
                        new Token(Token.Type.IDENTIFIER, "END", 234),
                        new Token(Token.Type.IDENTIFIER, "END", 238),
                        new Token(Token.Type.IDENTIFIER, "i", 246),
                        new Token(Token.Type.OPERATOR, "=", 248),
                        new Token(Token.Type.IDENTIFIER, "i", 250),
                        new Token(Token.Type.OPERATOR, "+", 252),
                        new Token(Token.Type.INTEGER, "1", 254),
                        new Token(Token.Type.OPERATOR, ";", 255),
                        new Token(Token.Type.IDENTIFIER, "END", 257)
                ))
        );
    }

    /**
     * Tests that lexing the input through {@link Lexer#lexToken()} produces a
     * single token with the expected type and literal matching the input.
     */
    private static void test(String input, Token.Type expected, boolean success) {
        try {
            if (success) {
                Assertions.assertEquals(new Token(expected, input, 0), new Lexer(input).lexToken());
            } else {
                Assertions.assertNotEquals(new Token(expected, input, 0), new Lexer(input).lexToken());
            }
        } catch (ParseException e) {
            Assertions.assertFalse(success, e.getMessage());
        }
    }

    /**
     * Tests that lexing the input through {@link Lexer#lex()} matches the
     * expected token list.
     */
    private static void test(String input, List<Token> expected, boolean success) {
        try {
            if (success) {
                Assertions.assertEquals(expected, new Lexer(input).lex());
            } else {
                Assertions.assertNotEquals(expected, new Lexer(input).lex());
            }
        } catch (ParseException e) {
            Assertions.assertFalse(success, e.getMessage());
        }
    }

}
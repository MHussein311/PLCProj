package plc.project;

import java.util.ArrayList;
import java.util.List;

public final class Lexer {

    private final CharStream chars;

    public Lexer(String input) {
        this.chars = new CharStream(input);
    }

    public List<Token> lex() {
        List<Token> tokens = new ArrayList<>();
        while (chars.has(0)) {

            if (peek("[ \b\n\r\t\f\u000B\0]")) {
                while (chars.has(0) && peek("[ \b\n\r\t\f\u000B\0]")) {
                    chars.advance();
                }
                chars.skip();
            } else {
                tokens.add(lexToken());
            }
        }
        return tokens;
    }

    public Token lexToken() {

        if (peek("[A-Za-z_]")) {
            return lexIdentifier();
        }

        else if (peek("[0-9]")) {
            return lexNumber();
        }
        // see the isStartofNumber function
        else if (peek("[+-]") && peek("[0-9]", 1) && isStartOfNumber()) {
            return lexNumber();
        }
        else if (peek("'")) {
            return lexCharacter();
        }
        else if (peek("\"")) {
            return lexString();
        }
        else {
            return lexOperator();
        }
    }

    // Trying to see if the operator is the start of a number
    private boolean isStartOfNumber() {
        // Trying to do this by predicting based on previous character. I had trouble here and this probably isn't robust.
        int checkIndex = chars.index - 1;
        while (checkIndex >= 0 && chars.input.charAt(checkIndex) == ' ') {
            checkIndex--;
        }
        if (checkIndex < 0) return true; // Start of input
        char prevChar = chars.input.charAt(checkIndex);
        // The case where +/- is probably an operator
        return !Character.isDigit(prevChar) && !Character.isLetter(prevChar) && prevChar != ')';
    }

    public Token lexIdentifier() {
        match("[A-Za-z_]");
        while (match("[A-Za-z0-9_-]"));
        return chars.emit(Token.Type.IDENTIFIER);
    }

    public Token lexNumber() {
        match("[+-]?");
        // Disallow leading zeros unless it's the only digit.
        if (match("0")) {
            if (peek("[0-9]")) {
                return chars.emit(Token.Type.INTEGER);
            }
        } else {
            while (match("[0-9]"));
        }

        // A decimal requires digits on both sides of the point.
        if (peek("\\.") && peek("[0-9]", 1)) {
            match("\\.");
            while (match("[0-9]"));
            return chars.emit(Token.Type.DECIMAL);
        }
        return chars.emit(Token.Type.INTEGER);
    }

    public Token lexCharacter() {
        match("'");
        if (!chars.has(0) || peek("'")) {
            throw new ParseException("Empty or unterminated character.", chars.index);
        }
        if (peek("\\\\")) {
            lexEscape();
        } else if (peek("[\n\r]")) {
            throw new ParseException("Newline in character literal.", chars.index);
        } else {
            chars.advance();
        }
        if (!match("'")) {
            throw new ParseException("Unterminated character literal.", chars.index);
        }
        return chars.emit(Token.Type.CHARACTER);
    }

    public Token lexString() {
        match("\"");
        while (chars.has(0) && !peek("\"")) {
            if (peek("[\n\r]")) {
                throw new ParseException("Unterminated string.", chars.index);
            }
            if (peek("\\\\")) {
                lexEscape();
            } else {
                chars.advance();
            }
        }
        if (!match("\"")) {
            throw new ParseException("Unterminated string.", chars.index);
        }
        return chars.emit(Token.Type.STRING);
    }

    public void lexEscape() {
        match("\\\\");
        if (!chars.has(0)) {
            throw new ParseException("Invalid escape sequence.", chars.index);
        }

        // Handle Unicode escapes
        if (match("u")) {
            // Expect exactly 4 hex digits
            for (int i = 0; i < 4; i++) {
                if (!chars.has(0) || !match("[0-9A-Fa-f]")) {
                    throw new ParseException("Invalid escape sequence.", chars.index);
                }
            }
        } else if (!match("[bnrt'\"\\\\0]")) {
            // Standard escapes plus \0
            throw new ParseException("Invalid escape sequence.", chars.index);
        }
    }

    public Token lexOperator() {
        if (peek("=", "=", "=") || peek("!", "=", "=") || peek("<", "=", ">")) {
            match(".", ".", ".");
        } else if (peek("<", "=") || peek(">", "=") || peek("!", "=") || peek("=", "=") || peek(">", ">") || peek("\\.", "\\.")) {
            match(".", ".");
        } else {
            match(".");
        }
        return chars.emit(Token.Type.OPERATOR);
    }

    public boolean peek(String... patterns) {
        for (int i = 0; i < patterns.length; i++)

        {
            if (!chars.has(i) || !String.valueOf(chars.get(i)).matches(patterns[i]))
            {
                return false;
            }
        }
        return true;
    }

    private boolean peek(String pattern, int offset) {
        return chars.has(offset) && String.valueOf(chars.get(offset)).matches(pattern);
    }

    public boolean match(String... patterns) {
        boolean peek = peek(patterns);
        if (peek) {
            for (int i = 0; i < patterns.length; i++) {
                chars.advance();}
        }
        return peek;
    }

    public static final class CharStream {
        private final String input;
        private int index = 0;
        private int tokenStart = 0;

        public CharStream(String input) {
            this.input = input;
        }


        public boolean has(int offset) {

            return index + offset < input.length();
        }

        public char get(int offset) {
            return input.charAt(index + offset);
        }

        public void advance() {
            index++;
        }

        public void skip() {
            tokenStart = index;  // To mark new token start position after we skip
        }

        public Token emit(Token.Type type) {
            Token token = new Token(type, input.substring(tokenStart, index), tokenStart);
            skip();
            return token;
        }
    }
}
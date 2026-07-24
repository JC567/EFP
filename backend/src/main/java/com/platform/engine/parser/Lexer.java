package com.platform.engine.parser;

import java.util.ArrayList;
import java.util.List;

public class Lexer {
    private final String input;
    private int pos;
    private final int len;

    public Lexer(String input) {
        this.input = input.trim();
        this.pos = 0;
        this.len = this.input.length();
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        while (pos < len) {
            char c = peek();
            if (Character.isWhitespace(c)) {
                advance();
                continue;
            }
            if (c == '\'' || c == '"') {
                tokens.add(readString(c));
                continue;
            }
            if (Character.isDigit(c) || (c == '.' && pos + 1 < len && Character.isDigit(input.charAt(pos + 1)))) {
                tokens.add(readNumber());
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                tokens.add(readIdentifierOrKeyword());
                continue;
            }
            tokens.add(readOperatorOrDelimiter());
        }
        tokens.add(new Token(TokenType.EOF, "", pos));
        return tokens;
    }

    private char peek() { return input.charAt(pos); }

    private char advance() { return input.charAt(pos++); }

    private Token readString(char quote) {
        StringBuilder sb = new StringBuilder();
        advance();
        while (pos < len) {
            char c = advance();
            if (c == quote) break;
            if (c == '\\' && pos < len) {
                sb.append(advance());
            } else {
                sb.append(c);
            }
        }
        return new Token(TokenType.STRING, sb.toString(), pos);
    }

    private Token readNumber() {
        StringBuilder sb = new StringBuilder();
        boolean hasDot = false;
        while (pos < len) {
            char c = peek();
            if (Character.isDigit(c)) {
                sb.append(advance());
            } else if (c == '.' && !hasDot) {
                hasDot = true;
                sb.append(advance());
            } else {
                break;
            }
        }
        return new Token(TokenType.NUMBER, sb.toString(), pos);
    }

    private Token readIdentifierOrKeyword() {
        StringBuilder sb = new StringBuilder();
        while (pos < len) {
            char c = peek();
            if (Character.isLetterOrDigit(c) || c == '_') {
                sb.append(advance());
            } else {
                break;
            }
        }
        String word = sb.toString();
        switch (word.toUpperCase()) {
            case "AND": return new Token(TokenType.AND, word, pos);
            case "OR": return new Token(TokenType.OR, word, pos);
            case "LIKE": return new Token(TokenType.LIKE, word, pos);
            case "WHERE": return new Token(TokenType.WHERE, word, pos);
            case "TRUE": return new Token(TokenType.BOOLEAN, "true", pos);
            case "FALSE": return new Token(TokenType.BOOLEAN, "false", pos);
            default: return new Token(TokenType.IDENTIFIER, word, pos);
        }
    }

    private Token readOperatorOrDelimiter() {
        char c = advance();
        switch (c) {
            case '+': return new Token(TokenType.PLUS, "+", pos);
            case '-': return new Token(TokenType.MINUS, "-", pos);
            case '*': return new Token(TokenType.STAR, "*", pos);
            case '/': return new Token(TokenType.SLASH, "/", pos);
            case '(': return new Token(TokenType.LPAREN, "(", pos);
            case ')': return new Token(TokenType.RPAREN, ")", pos);
            case ',': return new Token(TokenType.COMMA, ",", pos);
            case '.': return new Token(TokenType.DOT, ".", pos);
            case '=':
                if (pos < len && peek() == '=') { advance(); return new Token(TokenType.EQ, "==", pos); }
                return new Token(TokenType.EQ, "=", pos);
            case '!':
                if (pos < len && peek() == '=') { advance(); return new Token(TokenType.NEQ, "!=", pos); }
                throw new RuntimeException("Unexpected character '!' at position " + pos);
            case '>':
                if (pos < len && peek() == '=') { advance(); return new Token(TokenType.GTE, ">=", pos); }
                return new Token(TokenType.GT, ">", pos);
            case '<':
                if (pos < len && peek() == '=') { advance(); return new Token(TokenType.LTE, "<=", pos); }
                return new Token(TokenType.LT, "<", pos);
            default:
                throw new RuntimeException("Unexpected character '" + c + "' at position " + pos);
        }
    }
}

package com.platform.engine.parser;

public enum TokenType {
    // Literals
    NUMBER, STRING, BOOLEAN,
    // Identifiers
    IDENTIFIER,
    // Operators
    PLUS, MINUS, STAR, SLASH,
    // Comparison
    EQ, NEQ, GT, LT, GTE, LTE, LIKE,
    // Logical
    AND, OR,
    // Delimiters
    LPAREN, RPAREN, COMMA, DOT,
    // Special
    WHERE, GROUP_BY,
    // End
    EOF
}

package org.vndba.support.vndbclient

enum class EqualityOperator(
    val symbol: String,
) {
    Equal("="),
    NotEqual("!="),
}

enum class OrderingOperator(
    val symbol: String,
) {
    Equal("="),
    NotEqual("!="),
    GreaterOrEqual(">="),
    Greater(">"),
    LessOrEqual("<="),
    Less("<"),
}

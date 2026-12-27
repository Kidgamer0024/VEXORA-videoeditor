package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.EasingType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

data class ExpressionContext(
    val tSeconds: Double = 0.0,
    val u: Double = 0.0,
    val durationSeconds: Double = 1.0,
    val fps: Double = 30.0,
    val baseValue: Double = 0.0
)

sealed class ExpressionResult {
    data class Ok(val value: Double) : ExpressionResult()
    data class Err(val message: String, val position: Int = -1) : ExpressionResult()
}

data class ExpressionPreset(
    val id: String,
    val label: String,
    val expression: String,
    val description: String
)

data class MotionCurveMathPreset(
    val id: String,
    val label: String,
    val easing: EasingType,
    val formulaHint: String
)

/**
 * Deterministic, sandboxed recursive-descent expression evaluator for motion parameters.
 * No reflection, no dynamic code loading, and strictly bounded step count to prevent runaway loops.
 *
 * Supported variables: t (sec), u (0..1 normalized), duration (sec), fps, val (base value), pi
 * Supported operators: +, -, *, /, ^, parentheses
 * Supported functions: sin, cos, abs, min, max, clamp(x,lo,hi), lerp(a,b,t), smoothstep(a,b,x),
 *                      pow(a,b), floor, ceil, round, step(edge,x), pingpong(x,len),
 *                      wiggle(freq,amp,t), spring(u,stiff,damp)
 */
object ExpressionCurveEngine {

    private const val MAX_TOKENS = 256
    private const val MAX_RECURSION_DEPTH = 48

    val presets: List<ExpressionPreset> = listOf(
        ExpressionPreset(
            id = "smooth_pulse",
            label = "Pulse 120 BPM",
            expression = "0.5 + 0.5 * sin(t * 2 * pi * 2)",
            description = "Locked 2 Hz cosine/sine beat pulse."
        ),
        ExpressionPreset(
            id = "gentle_wiggle",
            label = "Gentle Wiggle",
            expression = "wiggle(1.8, 0.25, t)",
            description = "Deterministic organic pseudo-noise drift."
        ),
        ExpressionPreset(
            id = "spring_settle",
            label = "Spring Settle",
            expression = "spring(u, 14, 0.65)",
            description = "Damped harmonic overshoot from 0 to 1."
        ),
        ExpressionPreset(
            id = "smooth_step",
            label = "Smoothstep",
            expression = "smoothstep(0.1, 0.9, u)",
            description = "Hermite ease with flat start and landing."
        ),
        ExpressionPreset(
            id = "pendulum",
            label = "Pendulum Loop",
            expression = "pingpong(t * 0.8, 1)",
            description = "Triangle ping-pong oscillation across 0..1."
        ),
        ExpressionPreset(
            id = "stepped_hold",
            label = "Stepped 4-Beat",
            expression = "floor(u * 4) / 3",
            description = "Quantized stop-motion 4-step hold curve."
        )
    )

    val curveMathPresets: List<MotionCurveMathPreset> = listOf(
        MotionCurveMathPreset(
            id = "cubic_whip",
            label = "Whip",
            easing = EasingType.CubicBezier(0.16f, 0.95f, 0.28f, 1.12f),
            formulaHint = "cubic(0.16, 0.95, 0.28, 1.12)"
        ),
        MotionCurveMathPreset(
            id = "spring_snappy",
            label = "Spring",
            easing = EasingType.Spring(stiffness = 220f, damping = 14f),
            formulaHint = "damped spring k=220 c=14"
        ),
        MotionCurveMathPreset(
            id = "bounce_land",
            label = "Bounce",
            easing = EasingType.Bounce,
            formulaHint = "piecewise quadratic bounce"
        ),
        MotionCurveMathPreset(
            id = "elastic_pop",
            label = "Elastic",
            easing = EasingType.Elastic,
            formulaHint = "exponentially decayed sine"
        ),
        MotionCurveMathPreset(
            id = "expo_out",
            label = "Expo Out",
            easing = EasingType.CubicBezier(0.16f, 1.0f, 0.30f, 1.0f),
            formulaHint = "rapid launch, soft glide"
        )
    )

    fun evaluate(expression: String, context: ExpressionContext): ExpressionResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) {
            return ExpressionResult.Err("Expression is empty", 0)
        }
        val tokens = tokenize(trimmed)
        if (tokens.error != null) {
            return ExpressionResult.Err(tokens.error, tokens.errorPos)
        }
        if (tokens.list.size > MAX_TOKENS) {
            return ExpressionResult.Err("Expression exceeds token limit ($MAX_TOKENS)")
        }
        return try {
            val parser = Parser(tokens.list, context)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                val tok = parser.peek()
                ExpressionResult.Err("Unexpected token '${tok.text}'", tok.pos)
            } else if (!result.isFinite()) {
                ExpressionResult.Err("Expression produced non-finite result (NaN/Infinity)")
            } else {
                ExpressionResult.Ok(result)
            }
        } catch (e: ParseException) {
            ExpressionResult.Err(e.message ?: "Syntax error", e.pos)
        }
    }

    fun validate(expression: String): ExpressionResult.Err? {
        val probe = evaluate(expression, ExpressionContext(tSeconds = 0.5, u = 0.5, durationSeconds = 2.0, fps = 30.0, baseValue = 1.0))
        return probe as? ExpressionResult.Err
    }

    fun sampleNormalizedCurve(
        expression: String,
        durationSeconds: Double = 2.0,
        fps: Double = 30.0,
        baseValue: Double = 0.0,
        samples: Int = 48
    ): List<Double> {
        val count = samples.coerceIn(4, 256)
        val dur = durationSeconds.coerceAtLeast(0.05)
        return List(count) { idx ->
            val u = idx.toDouble() / (count - 1).coerceAtLeast(1).toDouble()
            val res = evaluate(
                expression,
                ExpressionContext(
                    tSeconds = u * dur,
                    u = u,
                    durationSeconds = dur,
                    fps = fps.coerceAtLeast(1.0),
                    baseValue = baseValue
                )
            )
            when (res) {
                is ExpressionResult.Ok -> res.value
                is ExpressionResult.Err -> 0.0
            }
        }
    }

    private fun deterministicWiggle(freq: Double, amp: Double, t: Double): Double {
        val f = freq.coerceIn(0.0, 60.0)
        val x = t * f
        val i = floor(x)
        val frac = x - i
        val s = frac * frac * (3.0 - 2.0 * frac)
        val h0 = hashUnit(i)
        val h1 = hashUnit(i + 1.0)
        val base = (h0 + (h1 - h0) * s) * 2.0 - 1.0
        val detail = sin(x * PI * 2.13) * 0.18
        return ((base * 0.82) + detail) * amp
    }

    private fun hashUnit(n: Double): Double {
        val s = sin(n * 127.1 + 311.7) * 43758.5453123
        return s - floor(s)
    }

    private fun dampedSpring(u: Double, stiffness: Double, dampingRatio: Double): Double {
        val x = u.coerceIn(0.0, 1.0)
        val omega = stiffness.coerceIn(1.0, 80.0)
        val zeta = dampingRatio.coerceIn(0.1, 2.0)
        return if (zeta < 1.0) {
            val wd = omega * kotlin.math.sqrt(1.0 - zeta * zeta)
            val env = exp(-zeta * omega * x)
            1.0 - env * (cos(wd * x) + (zeta * omega / wd) * sin(wd * x))
        } else {
            1.0 - exp(-omega * x) * (1.0 + omega * x)
        }
    }

    // ─────────────── Tokenizer ───────────────

    private enum class TokenType { NUMBER, IDENT, PLUS, MINUS, STAR, SLASH, CARET, LPAREN, RPAREN, COMMA, EOF }
    private data class Token(val type: TokenType, val text: String, val pos: Int, val num: Double = 0.0)
    private data class TokenizeResult(val list: List<Token>, val error: String? = null, val errorPos: Int = -1)

    private fun tokenize(input: String): TokenizeResult {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c == '+' -> { tokens.add(Token(TokenType.PLUS, "+", i)); i++ }
                c == '-' -> { tokens.add(Token(TokenType.MINUS, "-", i)); i++ }
                c == '*' -> { tokens.add(Token(TokenType.STAR, "*", i)); i++ }
                c == '/' -> { tokens.add(Token(TokenType.SLASH, "/", i)); i++ }
                c == '^' -> { tokens.add(Token(TokenType.CARET, "^", i)); i++ }
                c == '(' -> { tokens.add(Token(TokenType.LPAREN, "(", i)); i++ }
                c == ')' -> { tokens.add(Token(TokenType.RPAREN, ")", i)); i++ }
                c == ',' -> { tokens.add(Token(TokenType.COMMA, ",", i)); i++ }
                c.isDigit() || c == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') dots++
                        i++
                    }
                    val raw = input.substring(start, i)
                    val value = raw.toDoubleOrNull()
                    if (dots > 1 || value == null) {
                        return TokenizeResult(emptyList(), "Invalid number '$raw'", start)
                    }
                    tokens.add(Token(TokenType.NUMBER, raw, start, value))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) {
                        i++
                    }
                    tokens.add(Token(TokenType.IDENT, input.substring(start, i), start))
                }
                else -> return TokenizeResult(emptyList(), "Unsupported character '$c'", i)
            }
        }
        tokens.add(Token(TokenType.EOF, "", input.length))
        return TokenizeResult(tokens)
    }

    // ─────────────── Recursive-Descent Parser ───────────────

    private class ParseException(message: String, val pos: Int) : RuntimeException(message)

    private class Parser(
        private val tokens: List<Token>,
        private val ctx: ExpressionContext
    ) {
        private var idx = 0
        private var depth = 0

        fun peek(): Token = tokens[idx]
        fun isAtEnd(): Boolean = peek().type == TokenType.EOF
        private fun advance(): Token = tokens[idx++]

        private fun enter() {
            if (++depth > MAX_RECURSION_DEPTH) {
                throw ParseException("Expression nested too deeply", peek().pos)
            }
        }

        private fun exit() {
            depth--
        }

        fun parseExpression(): Double {
            enter()
            try {
                var left = parseTerm()
                while (peek().type == TokenType.PLUS || peek().type == TokenType.MINUS) {
                    val op = advance()
                    val right = parseTerm()
                    left = if (op.type == TokenType.PLUS) left + right else left - right
                }
                return left
            } finally {
                exit()
            }
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (peek().type == TokenType.STAR || peek().type == TokenType.SLASH) {
                val op = advance()
                val right = parsePower()
                if (op.type == TokenType.SLASH) {
                    if (abs(right) < 1e-12) throw ParseException("Division by zero", op.pos)
                    left /= right
                } else {
                    left *= right
                }
            }
            return left
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (peek().type == TokenType.CARET) {
                advance()
                val expVal = parsePower()
                base.pow(expVal)
            } else {
                base
            }
        }

        private fun parseUnary(): Double = when (peek().type) {
            TokenType.PLUS -> { advance(); parseUnary() }
            TokenType.MINUS -> { advance(); -parseUnary() }
            else -> parsePrimary()
        }

        private fun parsePrimary(): Double {
            val tok = peek()
            return when (tok.type) {
                TokenType.NUMBER -> {
                    advance()
                    tok.num
                }
                TokenType.LPAREN -> {
                    advance()
                    val value = parseExpression()
                    if (peek().type != TokenType.RPAREN) {
                        throw ParseException("Missing closing ')'", peek().pos)
                    }
                    advance()
                    value
                }
                TokenType.IDENT -> {
                    advance()
                    val name = tok.text.lowercase()
                    if (peek().type == TokenType.LPAREN) {
                        advance()
                        val args = mutableListOf<Double>()
                        if (peek().type != TokenType.RPAREN) {
                            args.add(parseExpression())
                            while (peek().type == TokenType.COMMA) {
                                advance()
                                args.add(parseExpression())
                            }
                        }
                        if (peek().type != TokenType.RPAREN) {
                            throw ParseException("Expected ')' after arguments to '$name'", peek().pos)
                        }
                        advance()
                        evalFunction(name, args, tok.pos)
                    } else {
                        when (name) {
                            "t" -> ctx.tSeconds
                            "u" -> ctx.u
                            "duration", "dur" -> ctx.durationSeconds
                            "fps" -> ctx.fps
                            "val", "value" -> ctx.baseValue
                            "pi" -> PI
                            else -> throw ParseException("Unknown variable '${tok.text}'", tok.pos)
                        }
                    }
                }
                else -> throw ParseException("Unexpected '${tok.text.ifEmpty { "end of expression" }}'", tok.pos)
            }
        }

        private fun evalFunction(name: String, args: List<Double>, pos: Int): Double {
            fun requireArgs(count: Int) {
                if (args.size != count) {
                    throw ParseException("'$name' expects $count argument(s), got ${args.size}", pos)
                }
            }
            return when (name) {
                "sin" -> { requireArgs(1); sin(args[0]) }
                "cos" -> { requireArgs(1); cos(args[0]) }
                "abs" -> { requireArgs(1); abs(args[0]) }
                "floor" -> { requireArgs(1); floor(args[0]) }
                "ceil" -> { requireArgs(1); ceil(args[0]) }
                "round" -> { requireArgs(1); round(args[0]) }
                "min" -> { requireArgs(2); min(args[0], args[1]) }
                "max" -> { requireArgs(2); max(args[0], args[1]) }
                "pow" -> { requireArgs(2); args[0].pow(args[1]) }
                "step" -> { requireArgs(2); if (args[1] >= args[0]) 1.0 else 0.0 }
                "pingpong" -> {
                    requireArgs(2)
                    val len = abs(args[1]).coerceAtLeast(1e-6)
                    val cycle = ((args[0] % (2.0 * len)) + 2.0 * len) % (2.0 * len)
                    if (cycle <= len) cycle else (2.0 * len - cycle)
                }
                "clamp" -> {
                    requireArgs(3)
                    val lo = min(args[1], args[2])
                    val hi = max(args[1], args[2])
                    args[0].coerceIn(lo, hi)
                }
                "lerp" -> {
                    requireArgs(3)
                    args[0] + (args[1] - args[0]) * args[2]
                }
                "smoothstep" -> {
                    requireArgs(3)
                    val span = args[1] - args[0]
                    if (abs(span) < 1e-9) 0.0
                    else {
                        val k = ((args[2] - args[0]) / span).coerceIn(0.0, 1.0)
                        k * k * (3.0 - 2.0 * k)
                    }
                }
                "wiggle" -> {
                    when (args.size) {
                        2 -> deterministicWiggle(args[0], args[1], ctx.tSeconds)
                        3 -> deterministicWiggle(args[0], args[1], args[2])
                        else -> throw ParseException("'wiggle' expects 2 or 3 arguments", pos)
                    }
                }
                "spring" -> {
                    when (args.size) {
                        1 -> dampedSpring(args[0], 14.0, 0.65)
                        3 -> dampedSpring(args[0], args[1], args[2])
                        else -> throw ParseException("'spring' expects 1 or 3 arguments", pos)
                    }
                }
                else -> throw ParseException("Unknown function '$name'", pos)
            }
        }
    }
}

package com.example.engine

enum class SymbolCategory(val title: String, val shortLabel: String) {
    ARITHMETIC("Arithmetic", "Arith"),
    ALGEBRA("Algebra", "Alg"),
    FRACTIONS("Fractions", "Frac"),
    POWERS_ROOTS("Powers & Roots", "Pow"),
    TRIGONOMETRY("Trigonometry", "Trig"),
    LOGARITHMS("Logarithms", "Log"),
    GEOMETRY("Geometry", "Geom"),
    CALCULUS("Calculus", "Calc"),
    SET_LOGIC("Set Theory & Logic", "Logic"),
    NUMBER_THEORY("Number Theory", "Num"),
    SUM_PRODUCT("Summation & Products", "Sum"),
    COMPLEX("Complex Numbers", "ℂ"),
    OTHER("Other Symbols", "Misc"),
}

data class MathSymbolItem(
    val id: String,
    val glyph: String,
    val insertText: String,
    val name: String,
    val category: SymbolCategory,
    val description: String,
    val example: String,
    val isEvaluable: Boolean = true,
)

object MathSymbolCatalog {
    val allSymbols: List<MathSymbolItem> = listOf(
        // 1. Arithmetic (14)
        MathSymbolItem("arith_plus", "+", "+", "Addition", SymbolCategory.ARITHMETIC, "Adds two operands", "12 + 8"),
        MathSymbolItem("arith_minus", "−", "−", "Subtraction", SymbolCategory.ARITHMETIC, "Subtracts second operand from first", "15 − 6"),
        MathSymbolItem("arith_mul", "×", "×", "Multiplication", SymbolCategory.ARITHMETIC, "Multiplies two operands", "7 × 9"),
        MathSymbolItem("arith_div", "÷", "÷", "Division", SymbolCategory.ARITHMETIC, "Divides first operand by second (guards ÷0)", "24 ÷ 4"),
        MathSymbolItem("arith_pct", "%", "%", "Percent", SymbolCategory.ARITHMETIC, "Percentage (÷ 100)", "50%"),
        MathSymbolItem("arith_eq", "=", "=", "Equals", SymbolCategory.ARITHMETIC, "Equality test or evaluation", "2 + 2 = 4"),
        MathSymbolItem("arith_pm", "±", "±", "Plus-Minus", SymbolCategory.ARITHMETIC, "Sign toggle or ± uncertainty", "±5"),
        MathSymbolItem("arith_sqrt", "√", "√(", "Square Root", SymbolCategory.ARITHMETIC, "Principal square root", "√(144)"),
        MathSymbolItem("arith_cbrt", "∛", "∛(", "Cube Root", SymbolCategory.ARITHMETIC, "Real cube root", "∛(27)"),
        MathSymbolItem("arith_sq", "x²", "²", "Square", SymbolCategory.ARITHMETIC, "Raises operand to power 2", "9²"),
        MathSymbolItem("arith_cu", "x³", "³", "Cube", SymbolCategory.ARITHMETIC, "Raises operand to power 3", "4³"),
        MathSymbolItem("arith_pow", "xʸ", "^", "Exponent", SymbolCategory.ARITHMETIC, "Raises x to power y", "2^16"),
        MathSymbolItem("arith_inv", "1/x", "⁻¹", "Reciprocal", SymbolCategory.ARITHMETIC, "Multiplicative inverse 1/x", "4⁻¹"),
        MathSymbolItem("arith_fact", "!", "!", "Factorial", SymbolCategory.ARITHMETIC, "Exact BigInteger factorial n!", "20!"),

        // 2. Algebra (17)
        MathSymbolItem("alg_x", "x", "x", "Variable x", SymbolCategory.ALGEBRA, "Primary algebraic unknown", "x² + 2×x", isEvaluable = false),
        MathSymbolItem("alg_y", "y", "y", "Variable y", SymbolCategory.ALGEBRA, "Secondary algebraic unknown", "2×x + y", isEvaluable = false),
        MathSymbolItem("alg_z", "z", "z", "Variable z", SymbolCategory.ALGEBRA, "Third or complex variable", "z² − 1", isEvaluable = false),
        MathSymbolItem("alg_a", "a", "a", "Parameter a", SymbolCategory.ALGEBRA, "Coefficient or parameter a", "a×x + b", isEvaluable = false),
        MathSymbolItem("alg_b", "b", "b", "Parameter b", SymbolCategory.ALGEBRA, "Coefficient or parameter b", "a² + b²", isEvaluable = false),
        MathSymbolItem("alg_c", "c", "c", "Parameter c", SymbolCategory.ALGEBRA, "Constant or hypotenuse c", "a² + b² = c²", isEvaluable = false),
        MathSymbolItem("alg_eq", "=", "=", "Equal To", SymbolCategory.ALGEBRA, "Checks equality between expressions", "3 + 4 = 7"),
        MathSymbolItem("alg_neq", "≠", "≠", "Not Equal", SymbolCategory.ALGEBRA, "Checks inequality between expressions", "5 ≠ 8"),
        MathSymbolItem("alg_approx", "≈", "≈", "Approximately Equal", SymbolCategory.ALGEBRA, "Checks closeness within 1e-6", "π ≈ 3.141593"),
        MathSymbolItem("alg_lt", "<", "<", "Less Than", SymbolCategory.ALGEBRA, "Strict less-than comparison", "3 < 9"),
        MathSymbolItem("alg_gt", ">", ">", "Greater Than", SymbolCategory.ALGEBRA, "Strict greater-than comparison", "12 > 7"),
        MathSymbolItem("alg_le", "≤", "≤", "Less Than or Equal", SymbolCategory.ALGEBRA, "Less-than-or-equal comparison", "5 ≤ 5"),
        MathSymbolItem("alg_ge", "≥", "≥", "Greater Than or Equal", SymbolCategory.ALGEBRA, "Greater-than-or-equal comparison", "10 ≥ 4"),
        MathSymbolItem("alg_pm", "±", "±", "Plus or Minus", SymbolCategory.ALGEBRA, "Dual sign notation", "±1", isEvaluable = false),
        MathSymbolItem("alg_mp", "∓", "∓", "Minus or Plus", SymbolCategory.ALGEBRA, "Opposite dual sign notation", "a ∓ b", isEvaluable = false),
        MathSymbolItem("alg_prop", "∝", "∝", "Proportional To", SymbolCategory.ALGEBRA, "Direct proportionality relation", "F ∝ a", isEvaluable = false),
        MathSymbolItem("alg_inf", "∞", "∞", "Infinity", SymbolCategory.ALGEBRA, "Positive unbounded infinity", "1 ÷ ∞"),

        // 3. Fractions (14)
        MathSymbolItem("frac_half", "½", "½", "One Half", SymbolCategory.FRACTIONS, "Value 1/2 (0.5)", "½ + ¼"),
        MathSymbolItem("frac_third", "⅓", "⅓", "One Third", SymbolCategory.FRACTIONS, "Value 1/3 (0.333...)", "⅓ × 9"),
        MathSymbolItem("frac_two_third", "⅔", "⅔", "Two Thirds", SymbolCategory.FRACTIONS, "Value 2/3 (0.666...)", "⅔ × 6"),
        MathSymbolItem("frac_quarter", "¼", "¼", "One Quarter", SymbolCategory.FRACTIONS, "Value 1/4 (0.25)", "¼ + ¾"),
        MathSymbolItem("frac_three_quarter", "¾", "¾", "Three Quarters", SymbolCategory.FRACTIONS, "Value 3/4 (0.75)", "¾ × 16"),
        MathSymbolItem("frac_fifth", "⅕", "⅕", "One Fifth", SymbolCategory.FRACTIONS, "Value 1/5 (0.2)", "⅕ × 25"),
        MathSymbolItem("frac_eighth", "⅛", "⅛", "One Eighth", SymbolCategory.FRACTIONS, "Value 1/8 (0.125)", "⅛ × 8"),
        MathSymbolItem("frac_slash", "⁄", "⁄", "Fraction Slash", SymbolCategory.FRACTIONS, "Builds custom rational fraction a⁄b", "3⁄8 + 5⁄8"),
        MathSymbolItem("frac_two_fifths", "⅖", "⅖", "Two Fifths", SymbolCategory.FRACTIONS, "Value 2/5 (0.4)", "⅖ × 10"),
        MathSymbolItem("frac_three_fifths", "⅗", "⅗", "Three Fifths", SymbolCategory.FRACTIONS, "Value 3/5 (0.6)", "⅗ × 15"),
        MathSymbolItem("frac_sixth", "⅙", "⅙", "One Sixth", SymbolCategory.FRACTIONS, "Value 1/6", "⅙ × 12"),
        MathSymbolItem("frac_five_sixths", "⅚", "⅚", "Five Sixths", SymbolCategory.FRACTIONS, "Value 5/6", "⅚ × 12"),
        MathSymbolItem("frac_three_eighths", "⅜", "⅜", "Three Eighths", SymbolCategory.FRACTIONS, "Value 3/8 (0.375)", "⅜ × 16"),
        MathSymbolItem("frac_seven_eighths", "⅞", "⅞", "Seven Eighths", SymbolCategory.FRACTIONS, "Value 7/8 (0.875)", "⅞ × 8"),

        // 4. Powers & Roots (10)
        MathSymbolItem("pow_sqrt", "√", "√(", "Square Root", SymbolCategory.POWERS_ROOTS, "Square root √(x)", "√(256)"),
        MathSymbolItem("pow_cbrt", "∛", "∛(", "Cube Root", SymbolCategory.POWERS_ROOTS, "Cube root ∛(x)", "∛(125)"),
        MathSymbolItem("pow_4rt", "∜", "∜(", "Fourth Root", SymbolCategory.POWERS_ROOTS, "Fourth root ∜(x)", "∜(81)"),
        MathSymbolItem("pow_nrt", "ⁿ√", "ⁿ√(", "Nth Root", SymbolCategory.POWERS_ROOTS, "Nth root ⁿ√(n, x)", "ⁿ√(5, 32)"),
        MathSymbolItem("pow_sup2", "²", "²", "Power 2", SymbolCategory.POWERS_ROOTS, "Square superscript ²", "12²"),
        MathSymbolItem("pow_sup3", "³", "³", "Power 3", SymbolCategory.POWERS_ROOTS, "Cube superscript ³", "5³"),
        MathSymbolItem("pow_supn", "ⁿ", "^n", "Power n", SymbolCategory.POWERS_ROOTS, "Symbolic nth power", "2^n", isEvaluable = false),
        MathSymbolItem("pow_inv", "⁻¹", "⁻¹", "Inverse Power", SymbolCategory.POWERS_ROOTS, "Reciprocal exponent ⁻¹", "8⁻¹"),
        MathSymbolItem("pow_sup4", "⁴", "⁴", "Power 4", SymbolCategory.POWERS_ROOTS, "Fourth power superscript ⁴", "3⁴"),
        MathSymbolItem("pow_caret", "^", "^", "Exponentiation", SymbolCategory.POWERS_ROOTS, "General power operator x^y", "3^10"),

        // 5. Trigonometry (12)
        MathSymbolItem("trig_sin", "sin", "sin(", "Sine", SymbolCategory.TRIGONOMETRY, "Trigonometric sine (DEG/RAD)", "sin(30)"),
        MathSymbolItem("trig_cos", "cos", "cos(", "Cosine", SymbolCategory.TRIGONOMETRY, "Trigonometric cosine (DEG/RAD)", "cos(60)"),
        MathSymbolItem("trig_tan", "tan", "tan(", "Tangent", SymbolCategory.TRIGONOMETRY, "Trigonometric tangent (DEG/RAD)", "tan(45)"),
        MathSymbolItem("trig_asin", "asin", "asin(", "Arcsine", SymbolCategory.TRIGONOMETRY, "Inverse sine [-1, 1]", "asin(0.5)"),
        MathSymbolItem("trig_acos", "acos", "acos(", "Arccosine", SymbolCategory.TRIGONOMETRY, "Inverse cosine [-1, 1]", "acos(0.5)"),
        MathSymbolItem("trig_atan", "atan", "atan(", "Arctangent", SymbolCategory.TRIGONOMETRY, "Inverse tangent", "atan(1)"),
        MathSymbolItem("trig_sinh", "sinh", "sinh(", "Hyperbolic Sine", SymbolCategory.TRIGONOMETRY, "Hyperbolic sine (e^x - e^-x)/2", "sinh(1)"),
        MathSymbolItem("trig_cosh", "cosh", "cosh(", "Hyperbolic Cosine", SymbolCategory.TRIGONOMETRY, "Hyperbolic cosine (e^x + e^-x)/2", "cosh(0)"),
        MathSymbolItem("trig_tanh", "tanh", "tanh(", "Hyperbolic Tangent", SymbolCategory.TRIGONOMETRY, "Hyperbolic tangent", "tanh(1)"),
        MathSymbolItem("trig_sec", "sec", "sec(", "Secant", SymbolCategory.TRIGONOMETRY, "Reciprocal cosine 1/cos(x)", "sec(60)"),
        MathSymbolItem("trig_csc", "csc", "csc(", "Cosecant", SymbolCategory.TRIGONOMETRY, "Reciprocal sine 1/sin(x)", "csc(30)"),
        MathSymbolItem("trig_cot", "cot", "cot(", "Cotangent", SymbolCategory.TRIGONOMETRY, "Reciprocal tangent 1/tan(x)", "cot(45)"),

        // 6. Logarithms (7)
        MathSymbolItem("log_10_short", "log", "log(", "Common Log", SymbolCategory.LOGARITHMS, "Base-10 logarithm", "log(1000)"),
        MathSymbolItem("log_ln", "ln", "ln(", "Natural Log", SymbolCategory.LOGARITHMS, "Base-e natural logarithm", "ln(e)"),
        MathSymbolItem("log_2", "log₂", "log₂(", "Binary Log", SymbolCategory.LOGARITHMS, "Base-2 logarithm", "log₂(1024)"),
        MathSymbolItem("log_10", "log₁₀", "log₁₀(", "Base-10 Log", SymbolCategory.LOGARITHMS, "Explicit base-10 logarithm", "log₁₀(100)"),
        MathSymbolItem("log_a", "logₐ", "logₐ(", "Custom Base Log", SymbolCategory.LOGARITHMS, "Logarithm logₐ(base, value)", "logₐ(3, 81)"),
        MathSymbolItem("log_exp", "exp", "exp(", "Exponential", SymbolCategory.LOGARITHMS, "Euler exponential e^x", "exp(2)"),
        MathSymbolItem("log_e", "e", "e", "Euler's Number", SymbolCategory.LOGARITHMS, "Mathematical constant e ≈ 2.71828", "e^2"),

        // 7. Geometry (10)
        MathSymbolItem("geom_pi", "π", "π", "Pi", SymbolCategory.GEOMETRY, "Circle ratio π ≈ 3.14159265", "2 × π"),
        MathSymbolItem("geom_tau", "τ", "τ", "Tau", SymbolCategory.GEOMETRY, "Full circle constant τ = 2π", "τ ÷ 2"),
        MathSymbolItem("geom_deg", "°", "°", "Degree", SymbolCategory.GEOMETRY, "Converts degrees to radians (× π/180)", "180°"),
        MathSymbolItem("geom_angle", "∠", "∠", "Angle", SymbolCategory.GEOMETRY, "Geometric angle notation", "∠ABC = 60°", isEvaluable = false),
        MathSymbolItem("geom_perp", "⊥", "⊥", "Perpendicular", SymbolCategory.GEOMETRY, "Perpendicular lines relation", "AB ⊥ CD", isEvaluable = false),
        MathSymbolItem("geom_par", "∥", "∥", "Parallel", SymbolCategory.GEOMETRY, "Parallel lines relation", "L₁ ∥ L₂", isEvaluable = false),
        MathSymbolItem("geom_tri", "△", "△", "Triangle", SymbolCategory.GEOMETRY, "Triangle geometric figure", "△ABC", isEvaluable = false),
        MathSymbolItem("geom_sq", "□", "□", "Square", SymbolCategory.GEOMETRY, "Square / quadrilateral figure", "□ABCD", isEvaluable = false),
        MathSymbolItem("geom_cir", "○", "○", "Circle", SymbolCategory.GEOMETRY, "Circle geometric figure", "○O", isEvaluable = false),
        MathSymbolItem("geom_diam", "⌀", "⌀", "Diameter", SymbolCategory.GEOMETRY, "Circle diameter symbol", "⌀ = 2r", isEvaluable = false),

        // 8. Calculus (9)
        MathSymbolItem("calc_int", "∫", "∫(", "Definite Integral", SymbolCategory.CALCULUS, "Numerical integral ∫(a, b, expr(x))", "∫(0, π, sin(x))"),
        MathSymbolItem("calc_iint", "∬", "∬", "Double Integral", SymbolCategory.CALCULUS, "Surface / double integral notation", "∬ f(x,y) dA", isEvaluable = false),
        MathSymbolItem("calc_iiint", "∭", "∭", "Triple Integral", SymbolCategory.CALCULUS, "Volume / triple integral notation", "∭ f dV", isEvaluable = false),
        MathSymbolItem("calc_oint", "∮", "∮", "Contour Integral", SymbolCategory.CALCULUS, "Closed path line integral", "∮ F · dr", isEvaluable = false),
        MathSymbolItem("calc_partial", "∂", "∂", "Partial Derivative", SymbolCategory.CALCULUS, "Partial differentiation symbol", "∂f/∂x", isEvaluable = false),
        MathSymbolItem("calc_ddx", "d/dx", "d/dx(", "Derivative at Point", SymbolCategory.CALCULUS, "Numerical derivative d/dx(expr(x), x0)", "d/dx(x^3, 2)"),
        MathSymbolItem("calc_lim", "lim", "lim(", "Limit", SymbolCategory.CALCULUS, "Limit lim(expr(x), x0)", "lim(sin(x) ÷ x, 0)"),
        MathSymbolItem("calc_nabla", "∇", "∇", "Nabla / Gradient", SymbolCategory.CALCULUS, "Gradient / divergence operator", "∇f", isEvaluable = false),
        MathSymbolItem("calc_delta", "Δ", "Δ", "Delta / Change", SymbolCategory.CALCULUS, "Finite difference or Laplace operator", "Δy ÷ Δx", isEvaluable = false),

        // 9. Set Theory & Logic (17)
        MathSymbolItem("set_in", "∈", "∈", "Element Of", SymbolCategory.SET_LOGIC, "Set membership", "x ∈ ℝ", isEvaluable = false),
        MathSymbolItem("set_notin", "∉", "∉", "Not Element Of", SymbolCategory.SET_LOGIC, "Non-membership in set", "0 ∉ ℕ⁺", isEvaluable = false),
        MathSymbolItem("set_sub", "⊂", "⊂", "Proper Subset", SymbolCategory.SET_LOGIC, "Strict subset relation", "ℕ ⊂ ℤ", isEvaluable = false),
        MathSymbolItem("set_sup", "⊃", "⊃", "Proper Superset", SymbolCategory.SET_LOGIC, "Strict superset relation", "ℝ ⊃ ℚ", isEvaluable = false),
        MathSymbolItem("set_sube", "⊆", "⊆", "Subset or Equal", SymbolCategory.SET_LOGIC, "Subset relation", "A ⊆ B", isEvaluable = false),
        MathSymbolItem("set_supe", "⊇", "⊇", "Superset or Equal", SymbolCategory.SET_LOGIC, "Superset relation", "B ⊇ A", isEvaluable = false),
        MathSymbolItem("set_union", "∪", "∪", "Union", SymbolCategory.SET_LOGIC, "Set union", "A ∪ B", isEvaluable = false),
        MathSymbolItem("set_inter", "∩", "∩", "Intersection", SymbolCategory.SET_LOGIC, "Set intersection", "A ∩ B", isEvaluable = false),
        MathSymbolItem("set_empty", "∅", "∅", "Empty Set", SymbolCategory.SET_LOGIC, "Null / empty set (0 in bijective)", "∅"),
        MathSymbolItem("logic_forall", "∀", "∀", "Universal Quantifier", SymbolCategory.SET_LOGIC, "For all elements", "∀x ∈ ℝ", isEvaluable = false),
        MathSymbolItem("logic_exists", "∃", "∃", "Existential Quantifier", SymbolCategory.SET_LOGIC, "There exists", "∃n ∈ ℤ", isEvaluable = false),
        MathSymbolItem("logic_not", "¬", "¬", "Logical NOT", SymbolCategory.SET_LOGIC, "Boolean negation (¬0 = 1, ¬1 = 0)", "¬0"),
        MathSymbolItem("logic_and", "∧", "∧", "Logical AND", SymbolCategory.SET_LOGIC, "Boolean conjunction", "1 ∧ 1"),
        MathSymbolItem("logic_or", "∨", "∨", "Logical OR", SymbolCategory.SET_LOGIC, "Boolean disjunction", "1 ∨ 0"),
        MathSymbolItem("logic_xor", "⊕", "⊕", "Logical XOR", SymbolCategory.SET_LOGIC, "Exclusive OR", "1 ⊕ 1"),
        MathSymbolItem("logic_imp", "⇒", "⇒", "Implies", SymbolCategory.SET_LOGIC, "Logical implication (A ⇒ B)", "1 ⇒ 0"),
        MathSymbolItem("logic_iff", "⇔", "⇔", "If and Only If", SymbolCategory.SET_LOGIC, "Logical biconditional", "1 ⇔ 1"),

        // 10. Number Theory (7)
        MathSymbolItem("nt_cong", "≡", "≡", "Congruent", SymbolCategory.NUMBER_THEORY, "Modular congruence or identity", "17 ≡ 17"),
        MathSymbolItem("nt_mod", "mod", " mod ", "Modulo", SymbolCategory.NUMBER_THEORY, "Remainder a mod b", "100 mod 7"),
        MathSymbolItem("nt_gcd", "gcd", "gcd(", "Greatest Common Divisor", SymbolCategory.NUMBER_THEORY, "Exact BigInteger gcd(a, b)", "gcd(48, 18)"),
        MathSymbolItem("nt_lcm", "lcm", "lcm(", "Least Common Multiple", SymbolCategory.NUMBER_THEORY, "Exact BigInteger lcm(a, b)", "lcm(12, 18)"),
        MathSymbolItem("nt_prime", "prime", "prime(", "Primality / Nth Prime", SymbolCategory.NUMBER_THEORY, "Returns 1 if prime, 0 otherwise", "prime(97)"),
        MathSymbolItem("nt_phi", "φ", "φ(", "Euler Totient φ(n)", SymbolCategory.NUMBER_THEORY, "Count of integers ≤ n coprime to n", "φ(36)"),
        MathSymbolItem("nt_mu", "μ", "μ(", "Möbius Function μ(n)", SymbolCategory.NUMBER_THEORY, "Möbius μ(n) ∈ {-1, 0, 1}", "μ(30)"),

        // 11. Summation & Products (4)
        MathSymbolItem("sum_sigma", "Σ", "Σ(", "Summation", SymbolCategory.SUM_PRODUCT, "Sum Σ(start, end, expr(k))", "Σ(1, 10, k²)"),
        MathSymbolItem("sum_cap_pi", "Π", "Π(", "Capital Pi Product", SymbolCategory.SUM_PRODUCT, "Product Π(start, end, expr(k))", "Π(1, 5, k)"),
        MathSymbolItem("sum_prod", "∏", "∏(", "N-ary Product", SymbolCategory.SUM_PRODUCT, "Product ∏(start, end, expr(k))", "∏(1, 6, k)"),
        MathSymbolItem("sum_coprod", "∐", "∐", "Coproduct", SymbolCategory.SUM_PRODUCT, "Disjoint union / coproduct symbol", "∐ Aᵢ", isEvaluable = false),

        // 12. Complex Numbers (6)
        MathSymbolItem("cplx_i", "i", "i", "Imaginary Unit", SymbolCategory.COMPLEX, "Imaginary unit where i² = -1", "3 + 4×i"),
        MathSymbolItem("cplx_re", "Re", "Re(", "Real Part", SymbolCategory.COMPLEX, "Real component Re(a + bi)", "Re(3 + 4×i)"),
        MathSymbolItem("cplx_im", "Im", "Im(", "Imaginary Part", SymbolCategory.COMPLEX, "Imaginary component Im(a + bi)", "Im(3 + 4×i)"),
        MathSymbolItem("cplx_abs", "|z|", "abs(", "Modulus |z|", SymbolCategory.COMPLEX, "Complex magnitude √(a² + b²)", "abs(3 + 4×i)"),
        MathSymbolItem("cplx_arg", "arg", "arg(", "Argument arg(z)", SymbolCategory.COMPLEX, "Phase angle of complex number", "arg(1 + i)"),
        MathSymbolItem("cplx_conj", "z̄", "conj(", "Complex Conjugate", SymbolCategory.COMPLEX, "Conjugate a − bi", "conj(3 + 4×i)"),

        // 13. Other Symbols (10)
        MathSymbolItem("oth_n", "ℕ", "ℕ", "Natural Numbers", SymbolCategory.OTHER, "Set of natural numbers {1, 2, 3, ...}", "n ∈ ℕ", isEvaluable = false),
        MathSymbolItem("oth_z", "ℤ", "ℤ", "Integers", SymbolCategory.OTHER, "Set of all integers", "k ∈ ℤ", isEvaluable = false),
        MathSymbolItem("oth_q", "ℚ", "ℚ", "Rational Numbers", SymbolCategory.OTHER, "Set of rational fractions p/q", "r ∈ ℚ", isEvaluable = false),
        MathSymbolItem("oth_r", "ℝ", "ℝ", "Real Numbers", SymbolCategory.OTHER, "Set of real numbers", "x ∈ ℝ", isEvaluable = false),
        MathSymbolItem("oth_c", "ℂ", "ℂ", "Complex Numbers", SymbolCategory.OTHER, "Set of complex numbers a + bi", "z ∈ ℂ", isEvaluable = false),
        MathSymbolItem("oth_aleph", "ℵ", "ℵ", "Aleph Cardinal", SymbolCategory.OTHER, "Transfinite cardinal number", "ℵ₀", isEvaluable = false),
        MathSymbolItem("oth_therefore", "∴", "∴", "Therefore", SymbolCategory.OTHER, "Logical deduction conclusion", "∴ x = 5", isEvaluable = false),
        MathSymbolItem("oth_because", "∵", "∵", "Because", SymbolCategory.OTHER, "Logical premise justification", "∵ a = b", isEvaluable = false),
        MathSymbolItem("oth_tilde", "∼", "∼", "Similar / Equivalence", SymbolCategory.OTHER, "Similarity or asymptotic relation", "△ABC ∼ △DEF", isEvaluable = false),
        MathSymbolItem("oth_inf", "∞", "∞", "Infinity", SymbolCategory.OTHER, "Unbounded infinity symbol", "lim x → ∞"),
    )

    val totalCount: Int get() = allSymbols.size

    fun byCategory(category: SymbolCategory): List<MathSymbolItem> =
        allSymbols.filter { it.category == category }

    fun search(query: String, category: SymbolCategory? = null): List<MathSymbolItem> {
        val q = query.trim().lowercase()
        return allSymbols.filter { item ->
            val catMatch = category == null || item.category == category
            val textMatch = q.isEmpty() ||
                item.glyph.lowercase().contains(q) ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.title.lowercase().contains(q) ||
                item.insertText.lowercase().contains(q)
            catMatch && textMatch
        }
    }
}

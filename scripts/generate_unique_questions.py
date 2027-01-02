#!/usr/bin/env python3
"""Generate unique weekly-test questions with computed answers."""

from __future__ import annotations

import json
import math
import random
from fractions import Fraction
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COURSE_PATH = ROOT / "content" / "math" / "course.json"
BANK_PATH = ROOT / "content" / "math" / "weekly-generated.json"
TARGET_PER_LESSON = 86


def frac(value: Fraction | int) -> str:
    value = Fraction(value)
    if value.denominator == 1:
        return f"${value.numerator}$"
    sign = "-" if value < 0 else ""
    value = abs(value)
    return f"${sign}\\frac{{{value.numerator}}}{{{value.denominator}}}$"


def num(value: int | float) -> str:
    if isinstance(value, float) and value.is_integer():
        value = int(value)
    return f"${value}$"


def choices_from(correct: str, distractors: list[str], rng: random.Random) -> tuple[list[dict], str]:
    unique: list[str] = []
    for text in [correct, *distractors]:
        if text not in unique:
            unique.append(text)
    fallback = 1
    while len(unique) < 4:
        if correct.startswith("$") and correct.endswith("$") and correct[1:-1].lstrip("-").isdigit():
            candidate = num(int(correct[1:-1]) + fallback + 3)
        elif correct.startswith("$") and correct.endswith("$"):
            candidate = num(fallback + 3)
        else:
            candidate = f"{correct} ({fallback})"
        if candidate not in unique:
            unique.append(candidate)
        fallback += 1
    options = unique[:4]
    rng.shuffle(options)
    labeled = [{"id": letter, "text": text} for letter, text in zip("abcd", options)]
    answer = next(choice["id"] for choice in labeled if choice["text"] == correct)
    return labeled, answer


def question(
    lesson: dict,
    serial: int,
    difficulty: str,
    prompt: str,
    correct: str,
    distractors: list[str],
    explanation: str,
    rng: random.Random,
) -> dict:
    labeled, answer = choices_from(correct, distractors, rng)
    return {
        "id": f"{lesson['id']}-g{serial}",
        "lessonId": lesson["id"],
        "lessonTitle": lesson["title"],
        "unitId": lesson["unitId"],
        "difficulty": difficulty,
        "prompt": prompt,
        "choices": labeled,
        "answerId": answer,
        "explanation": explanation,
    }


def gen_place_value(lesson, serial, rng):
    digits = [rng.randint(1, 9), rng.randint(0, 9), rng.randint(0, 9), rng.randint(0, 9), rng.randint(1, 9)]
    number = digits[0] * 10000 + digits[1] * 1000 + digits[2] * 100 + digits[3] * 10 + digits[4]
    place = rng.choice([(1, 1000, "thousands"), (2, 100, "hundreds"), (3, 10, "tens")])
    digit = digits[place[0]]
    if digit == 0:
        digit = rng.randint(1, 9)
        digits[place[0]] = digit
        number = digits[0] * 10000 + digits[1] * 1000 + digits[2] * 100 + digits[3] * 10 + digits[4]
    value = digit * place[1]
    prompt = f"In the number ${number:,}$, what is the value of the digit ${digit}$ in the {place[2]} place?"
    return question(
        lesson, serial, "medium", prompt, num(value),
        [num(digit), num(digit * place[1] * 10), num(digit * max(place[1] // 10, 1))],
        f"The {place[2]} place is worth ${place[1]:,}$, so the value is ${digit} \\times {place[1]:,} = {value:,}$.",
        rng,
    )


def gen_four_operations(lesson, serial, rng):
    a, b = rng.randint(12, 60), rng.randint(3, 18)
    product = a * b
    prompt = f"Compute ${a} \\times {b}$."
    return question(
        lesson, serial, "easy", prompt, num(product),
        [num(a + b), num(a * (b + 1)), num(product + a)],
        f"${a} \\times {b} = {product}$.",
        rng,
    )


def gen_properties(lesson, serial, rng):
    a, b, c = rng.randint(2, 12), rng.randint(2, 12), rng.randint(2, 12)
    while b + c == b * c:
        c = rng.randint(2, 12)
    prompt = f"Which equation shows the distributive property for ${a}({b} + {c})$?"
    correct = f"${a}({b} + {c}) = {a}\\times{b} + {a}\\times{c}$"
    return question(
        lesson, serial, "medium", prompt, correct,
        [
            f"${a}({b} + {c}) = {a}\\times{b} + {c}$",
            f"${a}({b} + {c}) = {a} + {b} + {c}$",
            f"${a}({b} + {c}) = {a}\\times{b}\\times{c}$",
        ],
        f"The distributive property multiplies ${a}$ by each addend: ${a}\\times{b} + {a}\\times{c}$.",
        rng,
    )


def gen_order(lesson, serial, rng):
    a, b, c = rng.randint(2, 15), rng.randint(2, 12), rng.randint(2, 9)
    value = a + b * c
    prompt = f"Compute ${a} + {b} \\times {c}$."
    return question(
        lesson, serial, "easy", prompt, num(value),
        [num((a + b) * c), num(a + b + c), num(a * b + c)],
        f"Multiply first: ${b} \\times {c} = {b*c}$. Then ${a} + {b*c} = {value}$.",
        rng,
    )


def gen_factors(lesson, serial, rng):
    def is_prime(value: int) -> bool:
        return value > 1 and all(value % d for d in range(2, int(value**0.5) + 1))

    if serial % 2 == 0:
        n = 20 + serial
        while not is_prime(n):
            n += 1
        prompt = f"Is ${n}$ prime or composite?"
        return question(lesson, serial, "medium", prompt, "prime", ["composite", "neither", "both"],
                        f"${n}$ has exactly two factors, $1$ and ${n}$, so it is prime.", rng)
    n = 21 + 2 * serial
    while is_prime(n):
        n += 2
    prompt = f"Is ${n}$ prime or composite?"
    return question(lesson, serial, "easy", prompt, "composite", ["prime", "neither", "both"],
                    f"${n}$ has a factor other than $1$ and itself, so it is composite.", rng)


def gen_gcf_lcm(lesson, serial, rng):
    a, b = rng.randint(4, 36), rng.randint(4, 36)
    g = math.gcd(a, b)
    prompt = f"What is the greatest common factor of ${a}$ and ${b}$?"
    return question(
        lesson, serial, "medium", prompt, num(g),
        [num(a), num(b), num(g + 1 if g + 1 not in (a, b) else g + 2)],
        f"The greatest common factor of ${a}$ and ${b}$ is ${g}$.",
        rng,
    )


def gen_fractions(lesson, serial, rng):
    d = rng.choice([6, 8, 9, 10, 12, 14, 15, 16, 18])
    k = rng.randint(2, 5)
    n = rng.randint(1, d - 1)
    while math.gcd(n, d) != 1:
        n = rng.randint(1, d - 1)
    prompt = f"Simplify $\\frac{{{n*k}}}{{{d*k}}}$."
    correct = Fraction(n, d)
    return question(
        lesson, serial, "medium", prompt, frac(correct),
        [frac(Fraction(n * k, d)), frac(Fraction(n, d * k)), frac(Fraction(n + 1, d))],
        f"Divide the numerator and denominator by ${k}$: $\\frac{{{n*k}}}{{{d*k}}} = \\frac{{{n}}}{{{d}}}$.",
        rng,
    )


def gen_add_fractions(lesson, serial, rng):
    d = rng.choice([5, 6, 7, 8, 9, 10, 12])
    a, b = rng.randint(1, d - 2), rng.randint(1, d - 1)
    total = Fraction(a + b, d)
    prompt = f"Compute $\\frac{{{a}}}{{{d}}} + \\frac{{{b}}}{{{d}}}$."
    return question(
        lesson, serial, "easy", prompt, frac(total),
        [frac(Fraction(a + b, d + d)), frac(Fraction(a * b, d)), frac(Fraction(abs(a - b), d))],
        f"Add the numerators and keep the denominator: $\\frac{{{a}+{b}}}{{{d}}} = {frac(total)[1:-1]}$.",
        rng,
    )


def gen_mul_fractions(lesson, serial, rng):
    a, b, c, d = rng.randint(1, 6), rng.randint(2, 7), rng.randint(1, 6), rng.randint(2, 7)
    product = Fraction(a, b) * Fraction(c, d)
    prompt = f"Compute $\\frac{{{a}}}{{{b}}} \\times \\frac{{{c}}}{{{d}}}$. Write the product in simplest form."
    return question(
        lesson, serial, "medium", prompt, frac(product),
        [frac(Fraction(a + c, b + d)), frac(Fraction(a, b) / Fraction(c, d)), frac(Fraction(a * c, b))],
        f"Multiply numerators and denominators: $\\frac{{{a*c}}}{{{b*d}}}$. Simplify: $\\frac{{{a*c}}}{{{b*d}}} = {frac(product)[1:-1]}$.",
        rng,
    )


def gen_mixed(lesson, serial, rng):
    den = rng.randint(3, 9)
    whole = rng.randint(2, 8)
    rem = rng.randint(1, den - 1)
    improper = whole * den + rem
    prompt = f"Write $\\frac{{{improper}}}{{{den}}}$ as a mixed number."
    simplified = Fraction(rem, den)
    if simplified.denominator == 1:
        correct = num(whole + simplified.numerator)
        mixed = correct
    else:
        correct = f"${whole}\\frac{{{simplified.numerator}}}{{{simplified.denominator}}}$"
        mixed = correct
    raw_mixed = f"${whole}\\frac{{{rem}}}{{{den}}}$"
    return question(
        lesson, serial, "easy", prompt, correct,
        [f"${whole-1}\\frac{{{rem}}}{{{den}}}$", f"${whole}\\frac{{{rem+1 if rem+1 < den else 1}}}{{{den}}}$", f"${whole+1}\\frac{{{rem}}}{{{den}}}$"],
        f"${den} \\times {whole} = {whole*den}$, and ${improper} - {whole*den} = {rem}$, so the mixed number is {raw_mixed}"
        + (f" = {mixed}." if mixed != raw_mixed else "."),
        rng,
    )


def gen_decimals(lesson, serial, rng):
    a = rng.randint(11, 89) / 10
    b = rng.randint(11, 89) / 10
    total = round(a + b, 1)
    prompt = f"Compute ${a} + {b}$."
    return question(
        lesson, serial, "easy", prompt, num(total),
        [num(round(a + b + 0.1, 1)), num(round(abs(a - b), 1)), num(round(a * b, 1))],
        f"Line up the decimal points: ${a} + {b} = {total}$.",
        rng,
    )


def gen_integers(lesson, serial, rng):
    a, b = rng.randint(-12, -1), rng.randint(-12, -1)
    while a == b:
        b = rng.randint(-12, -1)
    correct = f"${a} < {b}$" if a < b else f"${b} < {a}$"
    prompt = f"Which comparison is true for ${a}$ and ${b}$?"
    wrong = f"${a} > {b}$" if a < b else f"${b} > {a}$"
    return question(
        lesson, serial, "easy", prompt, correct,
        [
            wrong,
            f"${a} = {b}$",
            (
                f"${abs(a)} > {abs(b)}$"
                if abs(a) < abs(b)
                else f"${abs(a)} < {abs(b)}$"
                if abs(a) > abs(b)
                else f"${a} > 0$"
            ),
        ],
        f"On a number line, the number farther left is smaller. The true comparison is {correct}.",
        rng,
    )


def gen_add_integers(lesson, serial, rng):
    a, b = rng.randint(-15, 15), rng.randint(-15, 15)
    prompt = f"Compute ${a} + ({b})$."
    return question(
        lesson, serial, "medium", prompt, num(a + b),
        [num(a - b), num(-a + b), num(abs(a) + abs(b))],
        f"${a} + ({b}) = {a+b}$.",
        rng,
    )


def gen_mul_integers(lesson, serial, rng):
    a, b = rng.randint(-9, 9), rng.randint(-9, 9)
    if a == 0:
        a = -3
    if b == 0:
        b = 4
    prompt = f"Compute $({a}) \\times ({b})$."
    return question(
        lesson, serial, "easy", prompt, num(a * b),
        [num(-(a * b)), num(a + b), num(a - b)],
        f"The product of ${a}$ and ${b}$ is ${a*b}$.",
        rng,
    )


def gen_ratios(lesson, serial, rng):
    a, b = rng.randint(2, 9), rng.randint(2, 9)
    k = rng.randint(2, 6)
    prompt = f"Write the ratio ${a*k}$ to ${b*k}$ in simplest form."
    g = math.gcd(a, b)
    correct = f"${a//g}:{b//g}$"
    return question(
        lesson, serial, "easy", prompt, correct,
        [f"${a*k}:{b*k}$", f"${b//g}:{a//g}$", f"${a}:{b*k}$"],
        f"Divide both parts by ${math.gcd(a*k, b*k)}$ to get ${a//g}:{b//g}$.",
        rng,
    )


def gen_units(lesson, serial, rng):
    meters = 2 + serial + rng.randint(0, 2)
    prompt = f"How many centimeters are in ${meters}$ meters?"
    return question(
        lesson, serial, "easy", prompt, num(meters * 100),
        [num(meters * 10), num(meters * 1000), num(meters + 100)],
        f"$1$ meter is $100$ centimeters, so ${meters}$ meters is ${meters*100}$ centimeters.",
        rng,
    )


def gen_percent(lesson, serial, rng):
    pct = rng.choice([5, 10, 15, 20, 25, 40, 50])
    whole = rng.choice([n for n in range(20, 401, 5) if (n * pct) % 100 == 0])
    value = whole * pct // 100
    prompt = f"What is ${pct}\\%$ of ${whole}$?"
    return question(
        lesson, serial, "easy", prompt, num(value),
        [num(whole * pct), num(whole - pct), num(value + pct)],
        f"${pct}\\%$ of ${whole}$ is ${pct}/100 \\times {whole} = {value}$.",
        rng,
    )


def gen_exponents(lesson, serial, rng):
    base = 2 + serial
    exp = 2 + (serial % 3)
    prompt = f"Compute ${base}^{exp}$."
    value = base ** exp
    return question(
        lesson, serial, "easy", prompt, num(value),
        [num(base * exp), num(base ** (exp - 1)), num(value + base)],
        f"${base}^{exp}$ means ${exp}$ factors of ${base}$, which equals ${value}$.",
        rng,
    )


def gen_scientific(lesson, serial, rng):
    coeff = 2 + (serial % 8)
    exp = 3 + serial // 8
    value = coeff * 10 ** exp
    prompt = f"Write ${value:,}$ in scientific notation."
    correct = f"${coeff} \\times 10^{{{exp}}}$"
    return question(
        lesson, serial, "medium", prompt, correct,
        [f"${coeff} \\times 10^{{{exp-1}}}$", f"${coeff} \\times 10^{{{exp+1}}}$", f"${coeff * 10} \\times 10^{{{exp}}}$"],
        f"${value:,} = {coeff} \\times 10^{{{exp}}}$.",
        rng,
    )


def gen_expressions(lesson, serial, rng):
    a, b, x = 2 + (serial % 6), 1 + (serial % 8), 2 + serial
    prompt = f"Evaluate ${a}x + {b}$ at $x = {x}$."
    value = a * x + b
    return question(
        lesson, serial, "easy", prompt, num(value),
        [num(a + x + b), num(a * x), num(a * (x + b))],
        f"${a}({x}) + {b} = {a*x} + {b} = {value}$.",
        rng,
    )


def gen_simplify(lesson, serial, rng):
    a, b, c = 2 + serial, 2 + (serial % 7), 1 + (serial % 6)
    prompt = f"Simplify ${a}x + {b}x + {c}$."
    correct = f"${a+b}x + {c}$"
    return question(
        lesson, serial, "easy", prompt, correct,
        [f"${a+b+c}x$", f"${a}x + {b+c}$", f"${a+b}x + {c}x$"],
        f"Combine like terms: ${a}x + {b}x = {a+b}x$, so the expression is ${a+b}x + {c}$.",
        rng,
    )


def gen_equations(lesson, serial, rng):
    x = 2 + serial
    a = 2 + (serial % 6)
    b = 1 + (serial % 8)
    prompt = f"Solve ${a}x + {b} = {a*x + b}$."
    return question(
        lesson, serial, "medium", prompt, f"$x = {x}$",
        [f"$x = {x+1}$", f"$x = {a*x + b}$", f"$x = {x-1}$"],
        f"Subtract ${b}$: ${a}x = {a*x}$. Divide by ${a}$: $x = {x}$.",
        rng,
    )


def gen_inequalities(lesson, serial, rng):
    x = 3 + serial
    b = 1 + (serial % 9)
    prompt = f"Solve $x + {b} > {x + b}$."
    return question(
        lesson, serial, "easy", prompt, f"$x > {x}$",
        [f"$x < {x}$", f"$x > {x+b}$", f"$x = {x}$"],
        f"Subtract ${b}$ from both sides: $x > {x}$.",
        rng,
    )


def gen_coordinate(lesson, serial, rng):
    x1, y1 = rng.randint(-4, 4), rng.randint(-4, 4)
    run = rng.randint(1, 4)
    rise = rng.randint(-4, 4)
    x2, y2 = x1 + run, y1 + rise
    slope = Fraction(rise, run)
    prompt = f"What is the slope of the line through $({x1}, {y1})$ and $({x2}, {y2})$?"
    return question(
        lesson, serial, "medium", prompt, frac(slope),
        [frac(Fraction(run, rise) if rise else Fraction(run, 1)), frac(slope + 1), frac(-slope if slope != 0 else Fraction(1, 2))],
        "Slope is rise over run: $\\frac{"
        + (f"{y2}-({y1})" if y1 < 0 else f"{y2}-{y1}")
        + "}{"
        + (f"{x2}-({x1})" if x1 < 0 else f"{x2}-{x1}")
        + f"}} = \\frac{{{rise}}}{{{run}}}$.",
        rng,
    )


def gen_systems(lesson, serial, rng):
    x, y = 1 + serial, 1 + (serial % 8)
    prompt = f"Solve the system $x + y = {x+y}$ and $x - y = {x-y}$."
    correct = f"$({x}, {y})$"
    return question(
        lesson, serial, "medium", prompt, correct,
        [f"$({y}, {x})$", f"$({x+y}, {x-y})$", f"$({x+1}, {y})$"],
        f"Add the equations: $2x = {(x+y)+(x-y)}$, so $x = {x}$. Then $y = {y}$.",
        rng,
    )


def gen_functions(lesson, serial, rng):
    m, b, x = 2 + (serial % 5), (serial % 9) - 4, 1 + serial
    prompt = f"If $f(x) = {m}x + ({b})$, what is $f({x})$?"
    value = m * x + b
    return question(
        lesson, serial, "easy", prompt, num(value),
        [num(m + x + b), num(m * x), num(m * x - b)],
        f"$f({x}) = {m}({x}) + ({b}) = {value}$.",
        rng,
    )


def gen_angles(lesson, serial, rng):
    if serial <= 78:
        a = 11 + serial
        prompt = f"Two angles are complementary. One measures ${a}^\\circ$. What is the other angle?"
        return question(
            lesson, serial, "easy", prompt, f"${90-a}^\\circ$",
            [f"${180-a}^\\circ$", f"${a}^\\circ$", f"${90+a}^\\circ$"],
            f"Complementary angles add to $90^\\circ$, so the other angle is $90 - {a} = {90-a}$.",
            rng,
        )
    a = 20 + serial
    prompt = f"Two angles are supplementary. One measures ${a}^\\circ$. What is the other angle?"
    return question(
        lesson, serial, "easy", prompt, f"${180-a}^\\circ$",
        [f"${90-a}^\\circ$" if a < 90 else f"${a-90}^\\circ$", f"${a}^\\circ$", f"${180+a}^\\circ$"],
        f"Supplementary angles add to $180^\\circ$, so the other angle is $180 - {a} = {180-a}$.",
        rng,
    )


def gen_parallel(lesson, serial, rng):
    a = 20 + serial
    prompt = f"Two parallel lines are cut by a transversal. One interior angle measures ${a}^\\circ$. What is the measure of its alternate interior angle?"
    return question(
        lesson, serial, "easy", prompt, f"${a}^\\circ$",
        [f"${180-a}^\\circ$", f"${90-a}^\\circ$", f"${a+10}^\\circ$"],
        f"Alternate interior angles are equal, so the angle measures ${a}^\\circ$.",
        rng,
    )


def gen_triangles(lesson, serial, rng):
    triples = [(3, 4, 5), (5, 12, 13), (6, 8, 10), (7, 24, 25), (8, 15, 17), (9, 12, 15)]
    a, b, c = triples[serial % len(triples)]
    scale = 1 + serial // len(triples)
    a, b, c = a * scale, b * scale, c * scale
    prompt = f"A right triangle has legs ${a}$ and ${b}$. What is the hypotenuse?"
    return question(
        lesson, serial, "medium", prompt, num(c),
        [num(a + b), num(c + scale), num(abs(b - a))],
        f"By the Pythagorean theorem, $c = \\sqrt{{{a}^2 + {b}^2}} = {c}$.",
        rng,
    )


def gen_polygons(lesson, serial, rng):
    n = 4 + serial
    total = (n - 2) * 180
    prompt = f"What is the interior angle sum of a convex polygon with ${n}$ sides?"
    return question(
        lesson, serial, "medium", prompt, f"${total}^\\circ$",
        [f"${n*180}^\\circ$", f"${(n-1)*180}^\\circ$", f"${360}^\\circ$"],
        f"The sum is $(n-2)\\times 180^\\circ = ({n}-2)\\times 180^\\circ = {total}^\\circ$.",
        rng,
    )


def gen_area(lesson, serial, rng):
    l, w = 4 + serial, 3 + (serial % 9)
    prompt = f"A rectangle is ${l}$ cm long and ${w}$ cm wide. What is its area?"
    return question(
        lesson, serial, "easy", prompt, f"${l*w}$ cm$^2$",
        [f"${2*(l+w)}$ cm$^2$", f"${l+w}$ cm$^2$", f"${l*w + l}$ cm$^2$"],
        f"Area is length times width: ${l} \\times {w} = {l*w}$.",
        rng,
    )


def gen_circles(lesson, serial, rng):
    r = 2 + serial
    prompt = f"A circle has radius ${r}$. What is its diameter?"
    return question(
        lesson, serial, "easy", prompt, num(2 * r),
        [num(r), num(r * r), num(2 * r + 1)],
        f"The diameter is twice the radius: $2 \\times {r} = {2*r}$.",
        rng,
    )


def gen_volume(lesson, serial, rng):
    l, w, h = 2 + serial, 2 + (serial % 6), 2 + (serial % 5)
    prompt = f"A rectangular box has edges ${l}$, ${w}$, and ${h}$. What is the volume?"
    return question(
        lesson, serial, "easy", prompt, num(l * w * h),
        [num(l + w + h), num(2 * (l * w + l * h + w * h)), num(l * w)],
        f"Volume is ${l} \\times {w} \\times {h} = {l*w*h}$.",
        rng,
    )


def gen_similarity(lesson, serial, rng):
    a, b = rng.randint(2, 5), rng.randint(3, 7)
    scale_from, scale_to = min(a, b), max(a, b)
    if scale_from == scale_to:
        scale_to = scale_from + 1
    small = rng.randint(4, 10)
    # corresponding side; ratio is written smaller:larger
    prompt = f"Two similar figures have side ratio ${scale_from}:{scale_to}$. A side on the smaller figure is ${small * scale_from}$. What is the corresponding side on the larger figure?"
    larger = small * scale_to
    return question(
        lesson, serial, "medium", prompt, num(larger),
        [num(small * scale_from), num(small * (scale_from + scale_to)), num(larger + scale_to)],
        f"The scale factor is $\\frac{{{scale_to}}}{{{scale_from}}}$, so the larger side is ${small * scale_from} \\times \\frac{{{scale_to}}}{{{scale_from}}} = {larger}$.",
        rng,
    )


def gen_mean(lesson, serial, rng):
    values = [rng.randint(2, 12) for _ in range(4)]
    if sum(values) % 4 != 0:
        values[0] += 4 - (sum(values) % 4)
    mean = sum(values) // 4
    listed = ", ".join(f"${v}$" for v in values)
    prompt = f"What is the mean of {listed}?"
    return question(
        lesson, serial, "easy", prompt, num(mean),
        [num(mean + 1), num(max(values)), num(sum(values))],
        f"Add the values and divide by $4$: ${sum(values)} \\div 4 = {mean}$.",
        rng,
    )


def gen_graphs(lesson, serial, rng):
    a, b, c = 2 + serial, 3 + (serial % 8), 4 + (serial % 6)
    prompt = f"A bar graph shows ${a}$ books on Monday, ${b}$ books on Tuesday, and ${c}$ books on Wednesday. How many books are shown in all?"
    return question(
        lesson, serial, "easy", prompt, num(a + b + c),
        [num(a + b), num(max(a, b, c)), num(a * b)],
        f"Add the three bar values: ${a} + {b} + {c} = {a+b+c}$.",
        rng,
    )


def gen_probability(lesson, serial, rng):
    red = 2 + serial
    blue = 3 + (serial % 9)
    total = red + blue
    prompt = f"A bag has ${red}$ red marbles and ${blue}$ blue marbles. One marble is drawn. What is the probability that it is red?"
    correct = Fraction(red, total)
    return question(
        lesson, serial, "easy", prompt, frac(correct),
        [frac(Fraction(red, blue)), frac(Fraction(blue, total)), frac(Fraction(1, total))],
        f"There are ${total}$ marbles, and ${red}$ are red, so the probability is $\\frac{{{red}}}{{{total}}}$.",
        rng,
    )


GENERATORS = {
    "place-value": gen_place_value,
    "four-operations": gen_four_operations,
    "properties": gen_properties,
    "order-of-operations": gen_order,
    "factors-primes": gen_factors,
    "gcf-lcm": gen_gcf_lcm,
    "fractions": gen_fractions,
    "add-subtract-fractions": gen_add_fractions,
    "multiply-divide-fractions": gen_mul_fractions,
    "mixed-numbers": gen_mixed,
    "decimals": gen_decimals,
    "integers": gen_integers,
    "add-subtract-integers": gen_add_integers,
    "multiply-divide-integers": gen_mul_integers,
    "ratios-proportions": gen_ratios,
    "units-conversions": gen_units,
    "percent": gen_percent,
    "exponents-roots": gen_exponents,
    "scientific-notation": gen_scientific,
    "expressions": gen_expressions,
    "simplifying-expressions": gen_simplify,
    "equations": gen_equations,
    "inequalities": gen_inequalities,
    "coordinate-plane": gen_coordinate,
    "systems": gen_systems,
    "functions": gen_functions,
    "points-lines-angles": gen_angles,
    "parallel-lines": gen_parallel,
    "triangles": gen_triangles,
    "polygons": gen_polygons,
    "perimeter-area": gen_area,
    "circles": gen_circles,
    "surface-volume": gen_volume,
    "congruence-similarity": gen_similarity,
    "mean-median-mode": gen_mean,
    "graphs": gen_graphs,
    "probability": gen_probability,
}


def verify(item: dict) -> None:
    texts = [choice["text"] for choice in item["choices"]]
    if len(texts) != 4 or len(set(texts)) != 4:
        raise SystemExit(f"{item['id']} needs 4 distinct choices")
    if item["answerId"] not in {choice["id"] for choice in item["choices"]}:
        raise SystemExit(f"{item['id']} has a bad answer id")
    if not item["prompt"] or not item["explanation"]:
        raise SystemExit(f"{item['id']} is missing text")


def main() -> None:
    course = json.loads(COURSE_PATH.read_text())
    lessons = []
    for meta in course["lessons"]:
        lesson = json.loads((COURSE_PATH.parent / meta["file"]).read_text())
        lessons.append(lesson)

    existing_prompts = set()
    for lesson in lessons:
        for exercise in lesson["exercises"]:
            existing_prompts.add(exercise["prompt"])

    generated: list[dict] = []
    used_prompts = set(existing_prompts)
    for lesson in lessons:
        maker = GENERATORS[lesson["id"]]
        made = 0
        serial = 1
        attempts = 0
        while made < TARGET_PER_LESSON:
            attempts += 1
            if attempts > TARGET_PER_LESSON * 80:
                raise SystemExit(f"Could not generate enough unique questions for {lesson['id']}")
            rng = random.Random(f"{lesson['id']}-{serial}-{attempts}")
            try:
                item = maker(lesson, serial, rng)
                verify(item)
            except Exception:
                serial += 1
                continue
            if item["prompt"] in used_prompts:
                serial += 1
                continue
            used_prompts.add(item["prompt"])
            generated.append(item)
            made += 1
            serial += 1

    BANK_PATH.write_text(json.dumps({"questions": generated}, indent=2, ensure_ascii=False) + "\n")
    print(f"Wrote {len(generated)} generated questions to {BANK_PATH}")


if __name__ == "__main__":
    main()

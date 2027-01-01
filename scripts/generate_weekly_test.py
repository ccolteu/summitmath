#!/usr/bin/env python3
"""Build weekly timed tests from the lesson exercise bank."""

from __future__ import annotations

import argparse
import json
import random
import sys
from datetime import date, datetime, timedelta
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COURSE_PATH = ROOT / "content" / "math" / "course.json"
GENERATED_PATH = ROOT / "content" / "math" / "weekly-generated.json"
TESTS_DIR = ROOT / "docs" / "tests"
INDEX_PATH = ROOT / "docs" / "index.html"
QUESTION_COUNT = 34
MINUTES = 45


def sunday_on_or_before(day: date) -> date:
    return day - timedelta(days=(day.weekday() + 1) % 7)


def week_file_id(day: date) -> str:
    return sunday_on_or_before(day).isoformat()


def display_week(day: date) -> tuple[int, int, str]:
    """Label a Sunday-start week. The week that contains January 1 is Week 1 of that year."""
    start = sunday_on_or_before(day)
    end = start + timedelta(days=6)
    year = end.year
    jan1 = date(year, 1, 1)
    week1_start = sunday_on_or_before(jan1)
    week = (start - week1_start).days // 7 + 1
    return week, year, week_file_id(day)


def load_json(path: Path) -> dict:
    return json.loads(path.read_text())


def collect_questions() -> list[dict]:
    course = load_json(COURSE_PATH)
    questions: list[dict] = []
    for lesson_meta in course["lessons"]:
        lesson = load_json(COURSE_PATH.parent / lesson_meta["file"])
        for exercise in lesson.get("exercises", []):
            choices = exercise.get("choices") or []
            if exercise.get("type") != "multiple-choice" or len(choices) != 4:
                continue
            if not any(choice.get("id") == exercise.get("answerId") for choice in choices):
                continue
            question = {
                "id": f"{lesson['id']}-{exercise['id']}",
                "lessonId": lesson["id"],
                "lessonTitle": lesson["title"],
                "unitId": lesson["unitId"],
                "difficulty": exercise["difficulty"],
                "grades": exercise.get("grades") or lesson.get("grades") or [],
                "prompt": exercise["prompt"],
                "choices": choices,
                "answerId": exercise["answerId"],
                "explanation": exercise["explanation"],
            }
            if exercise.get("figure") is not None:
                question["figure"] = exercise["figure"]
            questions.append(question)
    if GENERATED_PATH.exists():
        questions.extend(load_json(GENERATED_PATH).get("questions") or [])
    return questions


def used_question_ids(exclude: set[str] | None = None) -> set[str]:
    exclude = exclude or set()
    used: set[str] = set()
    for path in TESTS_DIR.glob("????-??-??.json"):
        if path.name in exclude:
            continue
        test = load_json(path)
        used.update(question["id"] for question in test.get("questions") or [])
    return used


def pick_questions(questions: list[dict], week_id: str, used_ids: set[str] | None = None) -> list[dict]:
    used_ids = used_ids or set()
    available = [question for question in questions if question["id"] not in used_ids]
    by_lesson: dict[str, list[dict]] = {}
    for question in available:
        by_lesson.setdefault(question["lessonId"], []).append(question)
    if len(available) < QUESTION_COUNT:
        raise SystemExit(
            f"Need {QUESTION_COUNT} unused questions for {week_id}, found {len(available)}."
        )

    rng = random.Random(week_id)
    lesson_ids = sorted(by_lesson, key=lambda lesson_id: (-len(by_lesson[lesson_id]), lesson_id))
    # Keep coverage broad, then break ties with the week seed.
    rng.shuffle(lesson_ids)
    lesson_ids.sort(key=lambda lesson_id: -len(by_lesson[lesson_id]))

    picked: list[dict] = []
    for lesson_id in lesson_ids:
        if len(picked) == QUESTION_COUNT:
            break
        choice = rng.choice(by_lesson[lesson_id])
        picked.append(choice)

    if len(picked) < QUESTION_COUNT:
        leftovers = [question for question in available if question not in picked]
        rng.shuffle(leftovers)
        picked.extend(leftovers[: QUESTION_COUNT - len(picked)])

    rng.shuffle(picked)
    return picked


def validate(test: dict) -> None:
    if not test.get("weekId"):
        raise SystemExit("Weekly test is missing a week id.")
    if test.get("week") not in range(1, 54):
        raise SystemExit("Weekly test week must be between 1 and 53.")
    if test.get("year") not in range(2000, 2101):
        raise SystemExit("Weekly test year is missing.")
    questions = test.get("questions") or []
    if len(questions) != QUESTION_COUNT:
        raise SystemExit(f"Weekly test needs {QUESTION_COUNT} questions.")
    seen: set[str] = set()
    for question in questions:
        question_id = question.get("id")
        if not question_id or question_id in seen:
            raise SystemExit(f"Weekly test has a missing or repeated question id: {question_id}")
        seen.add(question_id)
        choices = question.get("choices") or []
        if len(choices) != 4:
            raise SystemExit(f"Question {question_id} needs 4 choices.")
        if not any(choice.get("id") == question.get("answerId") for choice in choices):
            raise SystemExit(f"Question {question_id} has an answer that is not one of the choices.")


def write_index() -> None:
    files = sorted(path.stem for path in TESTS_DIR.glob("????-??-??.json"))
    items = "\n".join(
        f'<li><a href="tests/{week_id}.json">{week_id}</a></li>' for week_id in files
    )
    INDEX_PATH.write_text(
        "<!DOCTYPE html>\n"
        '<html lang="en">\n'
        "<head><meta charset=\"utf-8\"><title>Summit Math tests</title></head>\n"
        "<body>\n"
        "<h1>Summit Math weekly tests</h1>\n"
        "<p>Each file is named for the Sunday that starts that week.</p>\n"
        f"<ul>\n{items}\n</ul>\n"
        "</body>\n"
        "</html>\n"
    )


def build_test(day: date, questions: list[dict], used_ids: set[str] | None = None) -> dict:
    week, year, week_id = display_week(day)
    test = {
        "weekId": week_id,
        "week": week,
        "year": year,
        "minutes": MINUTES,
        "questions": pick_questions(questions, week_id, used_ids),
    }
    validate(test)
    return test


def write_test(test: dict, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(test, indent=2, ensure_ascii=False) + "\n")


def sundays_between(start: date, end: date) -> list[date]:
    day = sunday_on_or_before(start)
    last = sunday_on_or_before(end)
    weeks: list[date] = []
    while day <= last:
        weeks.append(day)
        day += timedelta(days=7)
    return weeks


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--date", help="Generate the week that contains YYYY-MM-DD.")
    parser.add_argument("--from-date", dest="from_date", help="First date in a range, YYYY-MM-DD.")
    parser.add_argument("--to-date", dest="to_date", help="Last date in a range, YYYY-MM-DD.")
    parser.add_argument("--force", action="store_true", help="Rewrite files that already exist.")
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    if args.from_date or args.to_date:
        if not args.from_date or not args.to_date:
            raise SystemExit("Use both --from-date and --to-date to generate a range.")
        days = sundays_between(date.fromisoformat(args.from_date), date.fromisoformat(args.to_date))
    else:
        day = date.fromisoformat(args.date) if args.date else datetime.now().date()
        days = [sunday_on_or_before(day)]

    questions = collect_questions()
    written = 0
    skipped = 0
    rewriting = {f"{sunday.isoformat()}.json" for sunday in days} if args.force else set()
    used_ids = used_question_ids(exclude=rewriting)
    for sunday in days:
        path = TESTS_DIR / f"{sunday.isoformat()}.json"
        if path.exists() and not args.force:
            skipped += 1
            used_ids.update(question["id"] for question in load_json(path).get("questions") or [])
            continue
        test = build_test(sunday, questions, used_ids)
        write_test(test, path)
        used_ids.update(question["id"] for question in test["questions"])
        written += 1
        print(f"Wrote {path.name} for Week {test['week']}, {test['year']}.")

    write_index()
    print(f"Wrote {written} file(s), skipped {skipped} existing file(s).")
    return 0


if __name__ == "__main__":
    sys.exit(main())

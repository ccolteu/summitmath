#!/usr/bin/env python3
"""Build this week's timed test from the lesson exercise bank."""

from __future__ import annotations

import argparse
import json
import random
import sys
from datetime import date, datetime, timedelta
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COURSE_PATH = ROOT / "content" / "math" / "course.json"
CURRENT_PATH = ROOT / "docs" / "tests" / "current.json"
INDEX_PATH = ROOT / "docs" / "index.html"
QUESTION_COUNT = 34
MINUTES = 45


def sunday_on_or_before(day: date) -> date:
    return day - timedelta(days=(day.weekday() + 1) % 7)


def week1_start(year: int) -> date:
    return sunday_on_or_before(date(year, 1, 1))


def app_week(day: date) -> tuple[int, int, str]:
    """Match the Android app: Sunday-start weeks, Calendar.YEAR and WEEK_OF_YEAR."""
    year = day.year
    this_week_start = sunday_on_or_before(day)
    if this_week_start >= week1_start(year + 1):
        week = 1
    else:
        week = (this_week_start - week1_start(year)).days // 7 + 1
    return week, year, f"{year}-{week}"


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
                "prompt": exercise["prompt"],
                "choices": choices,
                "answerId": exercise["answerId"],
                "explanation": exercise["explanation"],
            }
            if exercise.get("figure") is not None:
                question["figure"] = exercise["figure"]
            questions.append(question)
    return questions


def pick_questions(questions: list[dict], week_id: str) -> list[dict]:
    by_lesson: dict[str, list[dict]] = {}
    for question in questions:
        by_lesson.setdefault(question["lessonId"], []).append(question)
    if len(questions) < QUESTION_COUNT:
        raise SystemExit(f"Need {QUESTION_COUNT} lesson questions, found {len(questions)}.")

    rng = random.Random(week_id)
    lesson_ids = list(by_lesson)
    rng.shuffle(lesson_ids)

    picked: list[dict] = []
    used_ids: set[str] = set()
    for lesson_id in lesson_ids:
        if len(picked) == QUESTION_COUNT:
            break
        choice = rng.choice(by_lesson[lesson_id])
        picked.append(choice)
        used_ids.add(choice["id"])

    if len(picked) < QUESTION_COUNT:
        leftovers = [question for question in questions if question["id"] not in used_ids]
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


def write_index(week: int, year: int) -> None:
    INDEX_PATH.write_text(
        "<!DOCTYPE html>\n"
        '<html lang="en">\n'
        "<head><meta charset=\"utf-8\"><title>Summit Math tests</title></head>\n"
        "<body>\n"
        "<h1>Summit Math weekly tests</h1>\n"
        f'<p>Current test: Week {week}, {year} · <a href="tests/current.json">tests/current.json</a></p>\n'
        "</body>\n"
        "</html>\n"
    )


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--date", help="Override today as YYYY-MM-DD.")
    parser.add_argument("--out", type=Path, default=CURRENT_PATH, help="Output JSON path.")
    parser.add_argument("--force", action="store_true", help="Rewrite the file even if this week is already published.")
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    day = date.fromisoformat(args.date) if args.date else datetime.now().date()
    week, year, week_id = app_week(day)

    if (
        not args.force
        and args.out == CURRENT_PATH
        and CURRENT_PATH.exists()
        and load_json(CURRENT_PATH).get("weekId") == week_id
    ):
        print(f"Week {week}, {year} is already published.")
        return 0

    test = {
        "weekId": week_id,
        "week": week,
        "year": year,
        "minutes": MINUTES,
        "questions": pick_questions(collect_questions(), week_id),
    }
    validate(test)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(test, indent=2, ensure_ascii=False) + "\n")
    if args.out == CURRENT_PATH:
        write_index(week, year)
    print(f"Wrote {args.out} for Week {week}, {year} ({len(test['questions'])} questions).")
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Check lesson exercises and published weekly tests."""

from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
COURSE_PATH = ROOT / "content" / "math" / "course.json"
TESTS_DIR = ROOT / "docs" / "tests"
QUESTION_COUNT = 34


def load_json(path: Path) -> dict:
    return json.loads(path.read_text())


def check_question(question: dict, source: str) -> list[str]:
    errors: list[str] = []
    question_id = question.get("id") or "<missing>"
    choices = question.get("choices") or []
    if len(choices) != 4:
        errors.append(f"{source} {question_id}: needs 4 choices")
    texts = [choice.get("text") for choice in choices]
    if len(texts) != len(set(texts)):
        errors.append(f"{source} {question_id}: choice texts are not distinct")
    if question.get("answerId") not in {choice.get("id") for choice in choices}:
        errors.append(f"{source} {question_id}: answer is not one of the choices")
    if not question.get("prompt"):
        errors.append(f"{source} {question_id}: missing prompt")
    if not question.get("explanation"):
        errors.append(f"{source} {question_id}: missing explanation")
    return errors


def main() -> int:
    errors: list[str] = []
    course = load_json(COURSE_PATH)
    bank_ids: set[str] = set()
    for lesson_meta in course["lessons"]:
        lesson = load_json(COURSE_PATH.parent / lesson_meta["file"])
        for exercise in lesson.get("exercises", []):
            question = {
                "id": f"{lesson['id']}-{exercise['id']}",
                "prompt": exercise.get("prompt"),
                "choices": exercise.get("choices"),
                "answerId": exercise.get("answerId"),
                "explanation": exercise.get("explanation"),
            }
            errors.extend(check_question(question, lesson_meta["file"]))
            if question["id"] in bank_ids:
                errors.append(f"duplicate bank id {question['id']}")
            bank_ids.add(question["id"])

    used_ids: dict[str, str] = {}
    used_prompts: dict[str, str] = {}
    week_files = sorted(TESTS_DIR.glob("????-??-??.json"))
    for path in week_files:
        test = load_json(path)
        questions = test.get("questions") or []
        if len(questions) != QUESTION_COUNT:
            errors.append(f"{path.name}: needs {QUESTION_COUNT} questions")
        seen_ids: set[str] = set()
        for question in questions:
            errors.extend(check_question(question, path.name))
            question_id = question.get("id")
            prompt = question.get("prompt")
            if question_id in seen_ids:
                errors.append(f"{path.name}: repeated id {question_id}")
            seen_ids.add(question_id)
            if question_id in used_ids:
                errors.append(f"{path.name}: id {question_id} already used in {used_ids[question_id]}")
            else:
                used_ids[question_id] = path.name
            if prompt in used_prompts:
                errors.append(f"{path.name}: prompt already used in {used_prompts[prompt]}")
            else:
                used_prompts[prompt] = path.name

    generated_path = ROOT / "content" / "math" / "weekly-generated.json"
    if generated_path.exists():
        for question in load_json(generated_path).get("questions") or []:
            errors.extend(check_question(question, generated_path.name))
            if question["id"] in bank_ids:
                errors.append(f"duplicate bank id {question['id']}")
            bank_ids.add(question["id"])

    if errors:
        print(f"{len(errors)} problem(s):")
        for error in errors:
            print(f"- {error}")
        return 1
    print(f"Checked {len(bank_ids)} bank questions and {len(week_files)} weekly tests.")
    print(f"Published questions: {len(used_ids)} distinct ids.")
    return 0


if __name__ == "__main__":
    sys.exit(main())

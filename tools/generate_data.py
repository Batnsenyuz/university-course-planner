"""Generate the bundled synthetic curriculum. Run from the project root."""
from pathlib import Path

TITLES = [
    "Introductory Programming", "Discrete Mathematics", "Academic Writing",
    "Programming II", "Calculus I", "Digital Logic", "Data Structures",
    "Linear Algebra", "Technical Communication", "Computer Organization",
    "Algorithms", "Probability", "Databases", "Operating Systems",
    "Software Design", "Computer Networks", "Numerical Methods",
    "Data Engineering", "Distributed Systems", "Machine Learning",
    "Software Testing", "Network Applications", "Systems Integration",
    "Applied Data Analysis", "Capstone Project",
]

directory = Path("data")
directory.mkdir(exist_ok=True)
with (directory / "courses.tsv").open("w", encoding="utf-8") as courses, (
    directory / "prerequisites.tsv"
).open("w", encoding="utf-8") as prerequisites:
    courses.write("# course code\ttitle\n")
    prerequisites.write("# prerequisite code\tdependent code\n")
    for index, title in enumerate(TITLES):
        course = f"CS{101 + index}"
        courses.write(f"{course}\t{title}\n")
        if index >= 3:
            for distance in (2, 3):
                prerequisites.write(f"CS{101 + index - distance}\t{course}\n")

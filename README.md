# University Course Planner

Course: Data Structures  
Student: Batın Şenyüz  
Student ID: ########
Repository: https://github.com/Batnsenyuz/university-course-planner

This Java console application manages courses and prerequisite relationships. It can list direct prerequisites, identify eligible courses, produce valid completion orders, and report a specific cycle when a completion order is impossible.

## Run the application

Install JDK 21. The project includes Princeton's `lib/algs4.jar`. From the project root on macOS or Linux, run:

```sh
sh tools/run.sh demo
sh tools/run.sh test
```

On Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force build/classes | Out-Null
javac -encoding UTF-8 -cp lib/algs4.jar -d build/classes (Get-ChildItem src/planner/*.java).FullName
java -cp "lib/algs4.jar;build/classes" planner.Main data
javac -encoding UTF-8 -cp "lib/algs4.jar;build/classes" -d build/classes (Get-ChildItem tests/planner/*.java).FullName
java -cp "lib/algs4.jar;build/classes" planner.PlannerChecks
```

The `data` argument loads a synthetic curriculum. Omit it from the direct Java command to start empty. Changes made through the menu apply to the current session. The input files remain available for reproducible demonstrations.

## Try a prerequisite cycle

1. Choose **6** to view both valid completion orders.
2. Choose **3**. For the prerequisite, enter `CS104`. For the dependent course, enter `CS101`.
3. Choose **6** again. The application reports a closed path containing `CS104` and `CS101`.
4. Choose **4**, then enter the same two codes in the same order. Choose **6** again to confirm the cycle is gone.
5. Choose **7** and enter `CS101,CS102`. The planner lists `CS103` and `CS104` as eligible.

## Data, tests and report

- `data/` contains 25 synthetic courses and 44 prerequisite relationships. Each file is tab-separated. The columns in `prerequisites.tsv` are prerequisite code and dependent course code.
- `python3 tools/generate_data.py` regenerates both data files. Run it from the project root.
- `tests/planner/PlannerChecks.java` checks nine behaviors and measures the two algorithms on six graph sizes. A failed check terminates the suite with an error.
- `evidence/` contains a captured test run and a menu demonstration.
- `Technical Report.pdf` describes the design and findings. `Technical Report.md` is the editable source.
- `Presentation Notes.md` contains a short live demonstration and questions to practice.

Dependency and reference: [Princeton Algorithms, 4th Edition Java code](https://algs4.cs.princeton.edu/code/).

To rebuild the PDF after editing the student details, install Python 3 and ReportLab, then run `python3 tools/build_report.py` from the project root.

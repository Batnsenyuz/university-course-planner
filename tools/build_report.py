"""Render the editable report. Requires ReportLab. Run from the project root."""
import csv
from pathlib import Path
import os
from xml.sax.saxutils import escape

from reportlab.graphics.shapes import Drawing, Line, Rect, String
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import KeepTogether, PageBreak, Paragraph, SimpleDocTemplate, Spacer, Table, TableStyle

font_candidates = [
    (Path("/System/Library/Fonts/Supplemental"), "Arial.ttf", "Arial Bold.ttf"),
    (Path("/usr/share/fonts/truetype/dejavu"), "DejaVuSans.ttf", "DejaVuSans-Bold.ttf"),
    (Path(os.environ.get("WINDIR", "C:/Windows")) / "Fonts", "arial.ttf", "arialbd.ttf"),
]
for font_dir, regular, bold in font_candidates:
    if (font_dir / regular).is_file() and (font_dir / bold).is_file():
        pdfmetrics.registerFont(TTFont("ReportSans", str(font_dir / regular)))
        pdfmetrics.registerFont(TTFont("ReportSansBold", str(font_dir / bold)))
        break
else:
    raise SystemExit("Report rendering requires Arial or DejaVu Sans.")

BLUE = colors.HexColor("#173653")
GRAY = colors.HexColor("#42576A")
styles = getSampleStyleSheet()
styles.add(ParagraphStyle("ReportBody", fontName="ReportSans", fontSize=10.8,
                          leading=16, spaceAfter=9, textColor=BLUE))
styles.add(ParagraphStyle("ReportHeading", fontName="ReportSansBold", fontSize=14,
                          leading=19, spaceBefore=15, spaceAfter=6, textColor=BLUE,
                          keepWithNext=True))
styles.add(ParagraphStyle("ReportTitle", fontName="ReportSansBold", fontSize=28,
                          leading=32, spaceAfter=16, textColor=BLUE))
styles.add(ParagraphStyle("Cell", fontName="ReportSans", fontSize=9.2,
                          leading=13, textColor=BLUE))
styles.add(ParagraphStyle("TableHeader", parent=styles["Cell"], fontName="ReportSansBold",
                          textColor=colors.white))


def paragraph(text, style):
    return Paragraph(escape(text), styles[style])


def table(rows, widths):
    cells = [[paragraph(value, "TableHeader" if index == 0 else "Cell") for value in row]
             for index, row in enumerate(rows)]
    result = Table(cells, colWidths=widths, repeatRows=1, hAlign="LEFT")
    result.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), BLUE),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.HexColor("#EEF3F7"), colors.white]),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("TOPPADDING", (0, 0), (-1, -1), 7),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 7),
    ]))
    return result


def diagram():
    result = Drawing(490, 127)
    columns = [
        (0, 128, "Main", ["+ main(args)", "+ load(path)"]),
        (174, 142, "CoursePlanner", ["- courses: Map", "- prerequisites: Map", "+ snapshot(): Curriculum"]),
        (362, 128, "Curriculum", ["- graph: Digraph", "- codes: List", "+ cycle(): List"]),
    ]
    for x, width, title, fields in columns:
        result.add(Rect(x, 21, width, 82, fillColor=colors.HexColor("#EEF3F7"),
                        strokeColor=BLUE, strokeWidth=0.7))
        result.add(Rect(x, 82, width, 21, fillColor=BLUE, strokeColor=BLUE))
        result.add(String(x + 8, 89, title, fontName="ReportSansBold", fontSize=10,
                          fillColor=colors.white))
        for row, field in enumerate(fields):
            result.add(String(x + 7, 66 - row * 15, field, fontName="ReportSans", fontSize=8.4, fillColor=BLUE))
    for left, right, label in [(128, 174, "uses"), (316, 362, "creates")]:
        result.add(Line(left, 58, right, 58, strokeColor=GRAY, strokeDashArray=[3, 2]))
        result.add(Line(right - 6, 62, right, 58, strokeColor=GRAY))
        result.add(Line(right - 6, 54, right, 58, strokeColor=GRAY))
        result.add(String((left + right) / 2, 66, label, fontName="ReportSans", textAnchor="middle",
                          fontSize=7.5, fillColor=GRAY))
    result.add(String(0, 6, "Figure 1. UML class diagram of the planner and its graph snapshot.",
                      fontName="ReportSans", fontSize=9, fillColor=GRAY))
    return result


def footer(canvas, doc):
    canvas.setFillColor(GRAY)
    canvas.setFont("ReportSans", 9)
    canvas.drawString(52, 35, "Data Structures  |  University Course Planner")
    canvas.drawRightString(A4[0] - 52, 35, str(doc.page))


evidence = Path("evidence/test-run.txt").read_text(encoding="utf-8").splitlines()
checks = [line.split(" ", 2)[1:] for line in evidence if line.startswith("PASS ")]
measurements = list(csv.reader(line for line in evidence if line.count(",") == 3))[1:]
story = []
for line in Path("Technical Report.md").read_text(encoding="utf-8").splitlines():
    if line.startswith("# "):
        story.append(paragraph(line[2:], "ReportTitle"))
    elif line.startswith("## "):
        if line.startswith(("## 5.", "## 8.", "## 9.")):
            story.append(PageBreak())
        story.append(paragraph(line[3:], "ReportHeading"))
    elif line == "[UML]":
        story.append(diagram())
    elif line == "[TESTS]":
        story.append(table([["Test", "Behavior verified", "Result"]] +
                           [[test, description, "Pass"] for test, description in checks],
                           [55, 378, 57]))
    elif line == "[BENCHMARK]":
        story.append(KeepTogether([
            table([["Courses (V)", "Edges (E)", "DFS (µs)", "Kahn (µs)"]] + measurements,
                  [111, 111, 134, 134]),
            Spacer(1, 11),
        ]))
    elif line:
        story.append(paragraph(line, "ReportBody"))

SimpleDocTemplate("Technical Report.pdf", pagesize=A4, topMargin=54, bottomMargin=55,
                  leftMargin=52, rightMargin=52, title="University Course Planner",
                  author="Batın Şenyüz").build(story, onFirstPage=footer, onLaterPages=footer)

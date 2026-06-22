package qb.qr.kiarelemb.quiz.importer;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.QuestionOption;
import qb.qr.kiarelemb.quiz.model.QuestionType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: Word 表格试卷导入
 * @create 2026-06-20
 **/
public class DocxQuestionImporter {
	private static final Pattern OPTION_PREFIX = Pattern.compile("^\\s*([A-Ha-h])[\\.．、\\)]?\\s*(.*)$");
	private static final Pattern NUMBER_PREFIX = Pattern.compile("^\\s*(\\d+)[\\.．、\\)]?\\s*(.*)$");

	public List<Question> parse(Path file) throws IOException {
		try (InputStream input = Files.newInputStream(file); XWPFDocument document = new XWPFDocument(input)) {
			List<Question> questions = new ArrayList<>();
			StringBuilder context = new StringBuilder();
			for (IBodyElement element : document.getBodyElements()) {
				if (element instanceof XWPFParagraph paragraph) {
					collectParagraph(paragraph, questions, context);
				} else if (element instanceof XWPFTable table) {
					parseTable(table, questions, context);
				}
			}
			return questions;
		}
	}

	private void collectParagraph(XWPFParagraph paragraph, List<Question> questions, StringBuilder context) {
		String text = normalize(paragraph.getText());
		if (text.isBlank()) {
			return;
		}
		Matcher matcher = NUMBER_PREFIX.matcher(text);
		if (matcher.matches() && !matcher.group(2).isBlank()) {
			Question question = createQuestion(matcher.group(1), matcher.group(2));
			questions.add(question);
			context.setLength(0);
			return;
		}
		if (!context.isEmpty()) {
			context.append('\n');
		}
		context.append(text);
	}

	private void parseTable(XWPFTable table, List<Question> questions, StringBuilder context) {
		Question current = null;
		for (XWPFTableRow row : table.getRows()) {
			List<String> cells = row.getTableCells().stream()
					.map(this::cellText)
					.filter(text -> !text.isBlank())
					.toList();
			if (cells.isEmpty()) {
				continue;
			}
			RowQuestionStart start = readQuestionStart(cells);
			if (start != null) {
				current = createQuestion(start.number(), buildStem(start.stem(), context));
				questions.add(current);
				context.setLength(0);
				for (int i = start.nextCellIndex(); i < cells.size(); i++) {
					applyCell(current, cells.get(i));
				}
				continue;
			}
			if (current == null) {
				appendContext(context, cells);
				continue;
			}
			for (String cell : cells) {
				applyCell(current, cell);
			}
		}
	}

	private RowQuestionStart readQuestionStart(List<String> cells) {
		Matcher first = NUMBER_PREFIX.matcher(cells.get(0));
		if (!first.matches()) {
			return null;
		}
		String number = first.group(1);
		String stem = first.group(2);
		int next = 1;
		if (stem.isBlank() && cells.size() > 1 && !isOption(cells.get(1))) {
			stem = cells.get(1);
			next = 2;
		}
		return new RowQuestionStart(number, stem, next);
	}

	private void applyCell(Question question, String raw) {
		Matcher matcher = OPTION_PREFIX.matcher(raw);
		if (matcher.matches()) {
			String label = matcher.group(1).toUpperCase();
			String content = matcher.group(2);
			if (!content.isBlank()) {
				question.options().add(new QuestionOption(label, content, false));
			}
			return;
		}
		if (!raw.isBlank()) {
			String stem = question.stem();
			question.setStem((stem == null || stem.isBlank()) ? raw : stem + "\n" + raw);
		}
	}

	private Question createQuestion(String number, String stem) {
		Question question = new Question();
		question.setScope("校内小测");
		question.setStem(stem == null || stem.isBlank() ? "第" + number + "题（题干未在表格中识别）" : stem);
		question.setType(QuestionType.CHOICE);
		return question;
	}

	private String buildStem(String rowStem, StringBuilder context) {
		if (rowStem != null && !rowStem.isBlank()) {
			return rowStem;
		}
		return context.toString().trim();
	}

	private void appendContext(StringBuilder context, List<String> cells) {
		String text = String.join(" ", cells).trim();
		if (text.isBlank()) {
			return;
		}
		if (!context.isEmpty()) {
			context.append('\n');
		}
		context.append(text);
	}

	private boolean isOption(String text) {
		return OPTION_PREFIX.matcher(text).matches();
	}

	private String cellText(XWPFTableCell cell) {
		return normalize(cell.getText());
	}

	private String normalize(String text) {
		if (text == null) {
			return "";
		}
		return text
				.replace('\u00A0', ' ')
				.replaceAll("\\s+", " ")
				.trim();
	}

	private record RowQuestionStart(String number, String stem, int nextCellIndex) {
	}
}
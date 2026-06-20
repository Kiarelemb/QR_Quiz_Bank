package qb.qr.kiarelemb.quiz.importer;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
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
			for (XWPFTable table : document.getTables()) {
				for (XWPFTableRow row : table.getRows()) {
					Question question = parseRow(row, file.getFileName().toString());
					if (question != null) {
						questions.add(question);
					}
				}
			}
			if (questions.isEmpty()) {
				questions.addAll(parseParagraphs(document.getParagraphs(), file.getFileName().toString()));
			}
			return questions;
		}
	}

	private Question parseRow(XWPFTableRow row, String sourceName) {
		List<String> cells = row.getTableCells().stream()
				.map(this::cellText)
				.filter(text -> !text.isBlank())
				.toList();
		if (cells.size() < 2) {
			return null;
		}
		String number = "";
		String stem = cells.get(0);
		Matcher numberMatcher = NUMBER_PREFIX.matcher(stem);
		if (numberMatcher.matches()) {
			number = numberMatcher.group(1);
			stem = numberMatcher.group(2);
		} else if (cells.get(0).matches("\\d+")) {
			number = cells.get(0);
			stem = cells.get(1);
		}
		if (stem == null || stem.isBlank()) {
			return null;
		}

		Question question = new Question();
		question.setSourceId(number);
		question.setSourceName(sourceName);
		question.setStem(stem);
		question.setType(QuestionType.CHOICE);

		int optionStart = cells.get(0).matches("\\d+") ? 2 : 1;
		for (int i = optionStart; i < cells.size(); i++) {
			String raw = cells.get(i);
			Matcher matcher = OPTION_PREFIX.matcher(raw);
			String label = matcher.matches() ? matcher.group(1).toUpperCase() : String.valueOf((char) ('A' + question.options().size()));
			String content = matcher.matches() ? matcher.group(2) : raw;
			if (content != null && !content.isBlank()) {
				question.options().add(new QuestionOption(label, content, false));
			}
		}
		if (question.options().isEmpty()) {
			question.setType(QuestionType.OTHER);
		}
		return question;
	}

	private List<Question> parseParagraphs(List<XWPFParagraph> paragraphs, String sourceName) {
		List<Question> questions = new ArrayList<>();
		for (XWPFParagraph paragraph : paragraphs) {
			String text = paragraph.getText();
			if (text == null || text.isBlank()) {
				continue;
			}
			Matcher matcher = NUMBER_PREFIX.matcher(text.trim());
			if (!matcher.matches()) {
				continue;
			}
			Question question = new Question();
			question.setSourceId(matcher.group(1));
			question.setStem(matcher.group(2));
			question.setSourceName(sourceName);
			question.setType(QuestionType.OTHER);
			questions.add(question);
		}
		return questions;
	}

	private String cellText(XWPFTableCell cell) {
		return cell.getText()
				.replace('\u00A0', ' ')
				.replaceAll("\\s+", " ")
				.trim();
	}
}

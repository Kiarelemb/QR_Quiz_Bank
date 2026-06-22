package qb.qr.kiarelemb.quiz.exporter;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.QuestionOption;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 候选车导出
 * @create 2026-06-20
 **/
public class QuestionExporter {
	public void exportCsv(List<Question> questions, Path file) throws IOException {
		Files.createDirectories(file.toAbsolutePath().getParent());
		StringBuilder builder = new StringBuilder();
		builder.append("id,type,stem,options,answer,knowledge_point,total_count,correct_rate,option_distribution\n");
		for (Question question : questions) {
			builder.append(csv(question.id())).append(',')
					.append(csv(question.type().title())).append(',')
					.append(csv(question.stem())).append(',')
					.append(csv(optionsText(question))).append(',')
					.append(csv(question.answer())).append(',')
					.append(csv(question.knowledgePoint())).append(',')
					.append(csv(question.stats().totalCount())).append(',')
					.append(csv(String.format("%.2f%%", question.stats().correctRate()))).append(',')
					.append(csv(displayDistribution(question.stats().optionDistribution()))).append('\n');
		}
		Files.writeString(file, builder.toString(), StandardCharsets.UTF_8);
	}

	public void exportDocx(List<Question> questions, Path file) throws IOException {
		Files.createDirectories(file.toAbsolutePath().getParent());
		try (XWPFDocument document = new XWPFDocument()) {
			XWPFParagraph title = document.createParagraph();
			title.createRun().setText("题库导出");
			XWPFTable table = document.createTable(1, 6);
			XWPFTableRow header = table.getRow(0);
			header.getCell(0).setText("ID");
			header.getCell(1).setText("题型");
			header.getCell(2).setText("题干");
			header.getCell(3).setText("选项");
			header.getCell(4).setText("答案");
			header.getCell(5).setText("统计");
			for (Question question : questions) {
				XWPFTableRow row = table.createRow();
				row.getCell(0).setText(String.valueOf(question.id()));
				row.getCell(1).setText(question.type().title());
				row.getCell(2).setText(nullSafe(question.stem()));
				row.getCell(3).setText(optionsText(question));
				row.getCell(4).setText(nullSafe(question.answer()));
				row.getCell(5).setText("作答 " + question.stats().totalCount() + " 次，正确率 " + String.format("%.2f%%", question.stats().correctRate()));
			}
			try (OutputStream output = Files.newOutputStream(file)) {
				document.write(output);
			}
		}
	}

	private String optionsText(Question question) {
		if (!question.children().isEmpty()) {
			return question.children().stream()
					.map(child -> child.displayOrder() + ". " + child.stem() + "\n" + optionsText(child) + "\n答案：" + nullSafe(child.answer()))
					.collect(Collectors.joining("\n\n"));
		}
		return question.options().stream()
				.map(option -> option.label() + ". " + option.content())
				.collect(Collectors.joining("\n"));
	}

	private String csv(Object value) {
		String text = nullSafe(value == null ? "" : String.valueOf(value));
		return "\"" + text.replace("\"", "\"\"") + "\"";
	}

	private String displayDistribution(Map<String, Integer> distribution) {
		Map<String, Integer> display = new LinkedHashMap<>();
		for (Map.Entry<String, Integer> entry : distribution.entrySet()) {
			display.put(displayAnswerValue(entry.getKey()), entry.getValue());
		}
		return display.toString();
	}

	private String displayAnswerValue(String value) {
		if (value == null) {
			return "";
		}
		if ("Z".equalsIgnoreCase(value.trim())) {
			return "空答";
		}
		int split = value.indexOf(':');
		if (split > 0 && split < value.length() - 1 && "Z".equalsIgnoreCase(value.substring(split + 1).trim())) {
			return value.substring(0, split + 1) + "空答";
		}
		return value;
	}

	private String nullSafe(String text) {
		return text == null ? "" : text;
	}
}

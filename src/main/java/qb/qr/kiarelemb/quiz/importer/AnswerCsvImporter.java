package qb.qr.kiarelemb.quiz.importer;

import qb.qr.kiarelemb.quiz.db.QuestionRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 阅卷系统答题记录 CSV 导入
 * @create 2026-06-20
 **/
public class AnswerCsvImporter {
	private final QuestionRepository repository;

	public AnswerCsvImporter(QuestionRepository repository) {
		this.repository = repository;
	}

	public int importFile(Path file) throws IOException, SQLException {
		int count = 0;
		try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			String header = reader.readLine();
			if (header == null) {
				return 0;
			}
			Map<String, Integer> headerIndex = headerIndex(header);
			String[] headerValues = parseCsvLine(header);
			if (isWideTable(headerIndex)) {
				count = importWideTable(reader, headerValues, headerIndex);
				repository.recordImportSession(file.toString(), "answers_csv_wide", count);
				return count;
			}
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isBlank()) continue;
				String[] values = parseCsvLine(line);
				long questionId = questionId(values, headerIndex);
				String selected = answerValue(values, headerIndex);
				String session = value(values, headerIndex, "exam_session_id");
				repository.recordAnswer(questionId, selected, session);
				count++;
			}
		}
		repository.recordImportSession(file.toString(), "answers_csv", count);
		return count;
	}

	private int importWideTable(BufferedReader reader, String[] headerValues, Map<String, Integer> headerIndex) throws IOException, SQLException {
		List<AnswerColumn> columns = answerColumns(headerValues);
		int count = 0;
		String line;
		while ((line = reader.readLine()) != null) {
			if (line.isBlank()) continue;
			String[] values = parseCsvLine(line);
			String session = value(values, headerIndex, "exam_session_id");
			for (AnswerColumn column : columns) {
				if (column.index() >= values.length) {
					continue;
				}
				String answer = unquote(values[column.index()].trim());
				if (answer.isBlank()) {
					continue;
				}
				repository.recordAnswer(column.questionId(), answer, session);
				count++;
			}
		}
		return count;
	}

	private boolean isWideTable(Map<String, Integer> headerIndex) {
		return headerIndex.containsKey("exam_session_id")
				&& !headerIndex.containsKey("question_id")
				&& !headerIndex.containsKey("external_id")
				&& !headerIndex.containsKey("answer_value")
				&& !headerIndex.containsKey("selected_option")
				&& !headerIndex.containsKey("answer");
	}

	private List<AnswerColumn> answerColumns(String[] headerValues) throws SQLException {
		List<AnswerColumn> columns = new ArrayList<>();
		for (int i = 0; i < headerValues.length; i++) {
			String externalId = normalizeHeader(headerValues[i]);
			if (externalId.isBlank() || "exam_session_id".equalsIgnoreCase(externalId)) {
				continue;
			}
			Long questionId = repository.findIdByExternalId(externalId);
			if (questionId == null) {
				throw new IllegalArgumentException("CSV 表头题号未在题库中找到：" + externalId);
			}
			columns.add(new AnswerColumn(i, questionId));
		}
		if (columns.isEmpty()) {
			throw new IllegalArgumentException("CSV 表头缺少题号列。第一列应为 exam_session_id，后续列应为 external_id。");
		}
		return columns;
	}

	private Map<String, Integer> headerIndex(String header) {
		String[] names = parseCsvLine(header);
		Map<String, Integer> map = new HashMap<>();
		for (int i = 0; i < names.length; i++) {
			map.put(normalizeHeader(names[i]).toLowerCase(), i);
		}
		return map;
	}

	private String value(String[] values, Map<String, Integer> headerIndex, String name) {
		String value = optionalValue(values, headerIndex, name);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("CSV 缺少必填字段：" + name);
		}
		return value;
	}

	private String answerValue(String[] values, Map<String, Integer> headerIndex) {
		String value = optionalValue(values, headerIndex, "answer_value");
		if (value == null || value.isBlank()) {
			value = optionalValue(values, headerIndex, "selected_option");
		}
		if (value == null || value.isBlank()) {
			value = optionalValue(values, headerIndex, "answer");
		}
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("CSV 缺少必填字段：answer_value 或 selected_option");
		}
		return value;
	}

	private long questionId(String[] values, Map<String, Integer> headerIndex) throws SQLException {
		String value = optionalValue(values, headerIndex, "question_id");
		if (value != null && !value.isBlank()) {
			return Long.parseLong(value);
		}
		String externalId = optionalValue(values, headerIndex, "external_id");
		if (externalId == null || externalId.isBlank()) {
			throw new IllegalArgumentException("CSV 缺少必填字段：question_id 或 external_id");
		}
		Long questionId = repository.findIdByExternalId(externalId);
		if (questionId == null) {
			throw new IllegalArgumentException("CSV 题号未在题库中找到：" + externalId);
		}
		return questionId;
	}

	private String optionalValue(String[] values, Map<String, Integer> headerIndex, String name) {
		Integer index = headerIndex.get(name);
		if (index == null || index >= values.length) {
			return null;
		}
		return unquote(values[index].trim());
	}

	public static String[] parseCsvLine(String line) {
		return line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
	}

	private String unquote(String value) {
		if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
			return value.substring(1, value.length() - 1).replace("\"\"", "\"");
		}
		return value;
	}

	private String normalizeHeader(String value) {
		String text = unquote(value == null ? "" : value.trim());
		if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
			text = text.substring(1);
		}
		return text.trim();
	}

	private record AnswerColumn(int index, long questionId) {
	}
}

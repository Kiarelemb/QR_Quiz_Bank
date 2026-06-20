package qb.qr.kiarelemb.quiz.importer;

import qb.qr.kiarelemb.quiz.db.QuestionRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.HashMap;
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
			String line;
			while ((line = reader.readLine()) != null) {
				if (line.isBlank()) continue;
				String[] values = parseCsvLine(line);
				long questionId = Long.parseLong(value(values, headerIndex, "question_id"));
				String selected = value(values, headerIndex, "selected_option");
				String session = value(values, headerIndex, "exam_session_id");
				String studentId = optionalValue(values, headerIndex, "student_id");
				repository.recordAnswer(questionId, selected, session, studentId);
				count++;
			}
		}
		repository.recordImportSession(file.toString(), "answers_csv", count);
		return count;
	}

	private Map<String, Integer> headerIndex(String header) {
		String[] names = parseCsvLine(header);
		Map<String, Integer> map = new HashMap<>();
		for (int i = 0; i < names.length; i++) {
			map.put(names[i].trim().toLowerCase(), i);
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
}

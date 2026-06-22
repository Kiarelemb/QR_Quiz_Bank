package qb.qr.kiarelemb.quiz.importer;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import qb.qr.kiarelemb.quiz.db.QuestionRepository;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Kiarelemb QR
 * @program QR_Quiz_Bank
 * @description 阅卷系统答题记录 Excel 宽表导入
 * @create 2026-06-20
 */
public class AnswerExcelImporter {
	private final QuestionRepository repository;
	private final DataFormatter formatter = new DataFormatter();

	public AnswerExcelImporter(QuestionRepository repository) {
		this.repository = repository;
	}

	public int importFile(Path file) throws Exception {
		int count = 0;
		try (InputStream input = Files.newInputStream(file); Workbook workbook = WorkbookFactory.create(input)) {
			Sheet sheet = workbook.getSheetAt(0);
			Row header = sheet.getRow(sheet.getFirstRowNum());
			if (header == null) {
				return 0;
			}
			List<AnswerColumn> columns = answerColumns(header);
			for (int rowIndex = sheet.getFirstRowNum() + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
				Row row = sheet.getRow(rowIndex);
				if (row == null) {
					continue;
				}
				String session = firstNonBlank(cellText(row, 0), file.getFileName().toString());
				for (AnswerColumn column : columns) {
					String answer = cellText(row, column.index());
					if (answer.isBlank()) {
						continue;
					}
					repository.recordAnswer(column.questionId(), answer, session);
					count++;
				}
			}
		}
		repository.recordImportSession(file.toString(), "answers_excel", count);
		return count;
	}

	private List<AnswerColumn> answerColumns(Row header) throws SQLException {
		List<AnswerColumn> columns = new ArrayList<>();
		for (int i = 1; i < header.getLastCellNum(); i++) {
			String externalId = cellText(header, i);
			if (externalId.isBlank()) {
				continue;
			}
			Long questionId = repository.findIdByExternalId(externalId);
			if (questionId == null) {
				throw new IllegalArgumentException("Excel 表头题号未在题库中找到：" + externalId);
			}
			columns.add(new AnswerColumn(i, questionId));
		}
		if (columns.isEmpty()) {
			throw new IllegalArgumentException("Excel 表头缺少题号列。第一列应为 exam_session_id，第二列开始为 external_id。");
		}
		return columns;
	}

	private String cellText(Row row, int columnIndex) {
		Cell cell = row.getCell(columnIndex);
		return cell == null ? "" : formatter.formatCellValue(cell).trim();
	}

	private String firstNonBlank(String value, String defaultValue) {
		return value == null || value.isBlank() ? defaultValue : value.trim();
	}

	private record AnswerColumn(int index, long questionId) {
	}
}

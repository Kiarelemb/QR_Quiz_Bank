package qb.qr.kiarelemb.component;

import method.qr.kiarelemb.utils.QRLoggerUtils;
import qb.qr.kiarelemb.MainWindow;
import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.QuestionOption;
import qb.qr.kiarelemb.quiz.model.SearchField;
import qb.qr.kiarelemb.quiz.service.QuizBankService;
import qb.qr.kiarelemb.quiz.ui.DocxImportWizard;
import qb.qr.kiarelemb.quiz.ui.QuestionEditPanel;
import swing.qr.kiarelemb.basic.*;
import swing.qr.kiarelemb.inter.QRActionRegister;
import swing.qr.kiarelemb.listener.QRDocumentListener;
import swing.qr.kiarelemb.utils.QRClearableTextField;
import swing.qr.kiarelemb.utils.QRComponentUtils;
import swing.qr.kiarelemb.window.enhance.QRSmallTipShow;
import swing.qr.kiarelemb.window.utils.QRFileSelectDialog;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Kiarelemb
 * @projectName QR_Quiz_Bank
 * @className CenterPanel
 * @description 题库主工作台
 * @create 2026/6/20 06:41
 */
public class CenterPanel extends QRPanel {
	private static final Logger logger = QRLoggerUtils.getLogger(CenterPanel.class);
	public static final CenterPanel CENTER_PANEL = new CenterPanel();

	public final QRTextField searchField;
	private final QRClearableTextField clearableTextField;
	private final QuizBankService service = new QuizBankService();
	private final QRComboBox searchFieldBox = new QRComboBox("全部", "题干", "选项", "考点");
	private final QRComboBox matchBox = new QRComboBox("模糊查找", "精确查找");
	private final QRTextPane textPane = new QRTextPane();
	private final QuestionTableModel tableModel = new QuestionTableModel();
	private final QRTable resultTable = new QRTable(tableModel);
	private final QRList<String> cartList = new QRList<>();
	private final Map<Long, Question> cart = new LinkedHashMap<>();
	private final QRLabel statusLabel = new QRLabel("就绪");
	private final Timer searchTimer;
	private boolean autoSelectFirstResult;

	private List<Question> currentQuestions = new ArrayList<>();

	private CenterPanel() {
		super();
		setLayout(new BorderLayout(12, 12));
		setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));

		clearableTextField = new QRClearableTextField(false);
		this.searchField = clearableTextField.textField;
		this.searchField.setToolTipText("输入题干、选项或考点关键词");

		add(buildTopPanel(), BorderLayout.NORTH);
		add(buildCenterSplitPane(), BorderLayout.CENTER);
		add(statusLabel, BorderLayout.SOUTH);

		searchTimer = new Timer(300, _ -> search());
		searchTimer.setRepeats(false);

		QRActionRegister<DocumentEvent> restartAction = _ -> searchTimer.restart();
		searchField.addDocumentListenerAction(QRDocumentListener.TYPE.INSERT, restartAction);
		searchField.addDocumentListenerAction(QRDocumentListener.TYPE.REMOVE, restartAction);
		searchField.addDocumentListenerAction(QRDocumentListener.TYPE.CHANGED, restartAction);
		searchFieldBox.addItemChangeListener(_ -> search());
		matchBox.addItemChangeListener(_ -> search());
		resultTable.getSelectionModel().addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				showSelectedQuestion();
			}
		});
		textPane.setText("请输入关键词搜索题目，或在下方最近题目列表中选择一题查看。");
		SwingUtilities.invokeLater(this::loadInitialList);
	}

	private QRPanel buildTopPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(8, 8));
		QRPanel searchPanel = new QRPanel(false, new BorderLayout(8, 8));

		searchFieldBox.setPreferredSize(new Dimension(100, 35));
		matchBox.setPreferredSize(new Dimension(130, 35));

		searchPanel.add(searchFieldBox, BorderLayout.WEST);
		searchPanel.add(clearableTextField, BorderLayout.CENTER);
		searchPanel.add(matchBox, BorderLayout.EAST);

		QRPanel buttonPanel = new QRPanel(false, new FlowLayout(FlowLayout.RIGHT, 5, 0));

		Dimension buttonSize = new Dimension(100, 35);
		QRComponentUtils.addButtonAction(buttonPanel, new QRRoundButton("新增题目"), buttonSize, _ -> addQuestion());
		QRComponentUtils.addButtonAction(buttonPanel, new QRRoundButton("编辑题目"), buttonSize, _ -> editSelectedQuestion());
		QRComponentUtils.addButtonAction(buttonPanel, new QRRoundButton("加入候选"), buttonSize, _ -> addSelectedToCart());

		panel.add(searchPanel, BorderLayout.CENTER);
		panel.add(buttonPanel, BorderLayout.EAST);
		return panel;
	}

	private QRSplitPane buildCenterSplitPane() {
		textPane.setEditableFalseButCursorEdit();
		textPane.setLineWrap(true);
		textPane.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

		resultTable.setQRTableSelectionMode(QRTable.QRTableSelectionMode.SINGLE_ROW);
		resultTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		resultTable.setRowHeight(28);

		resultTable.getColumnModel().getColumn(0).setPreferredWidth(55);
		resultTable.getColumnModel().getColumn(1).setPreferredWidth(90);
		resultTable.getColumnModel().getColumn(2).setPreferredWidth(430);
		resultTable.getColumnModel().getColumn(3).setPreferredWidth(110);
		resultTable.getColumnModel().getColumn(4).setPreferredWidth(90);

		QRSplitPane leftSplit = new QRSplitPane(QRSplitPane.VERTICAL_SPLIT);
		leftSplit.setTopComponent(textPane.addInternalScrollPane());
		leftSplit.setBottomComponent(resultTable.addScrollPane());
		leftSplit.setResizeWeight(0.25);
		leftSplit.setDividerLocation(280);
		leftSplit.setBorder(null);

		QRSplitPane mainSplit = new QRSplitPane(QRSplitPane.HORIZONTAL_SPLIT);
		mainSplit.setLeftComponent(leftSplit);
		mainSplit.setRightComponent(buildCartPanel());
		mainSplit.setResizeWeight(0.85);
		mainSplit.setBorder(null);
		return mainSplit;
	}

	private QRPanel buildCartPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(8, 8));
		panel.setPreferredSize(new Dimension(260, 500));
		QRLabel title = new QRLabel("导出候选车");
		cartList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

		QRPanel buttons = new QRPanel(false, new GridLayout(0, 1, 6, 6));

		Dimension buttonSize = new Dimension(120, 35);
		QRComponentUtils.addButtonAction(buttons, new QRRoundButton("移除选中"), buttonSize, _ -> removeSelectedFromCart());
		QRComponentUtils.addButtonAction(buttons, new QRRoundButton("清空候选车"), buttonSize, _ -> clearCart());
		QRComponentUtils.addButtonAction(buttons, new QRRoundButton("导出 CSV"), buttonSize, _ -> exportCart("csv"));
		QRComponentUtils.addButtonAction(buttons, new QRRoundButton("导出 docx"), buttonSize, _ -> exportCart("docx"));

		panel.add(title, BorderLayout.NORTH);
		panel.add(cartList.addScrollPane(), BorderLayout.CENTER);
		panel.add(buttons, BorderLayout.SOUTH);
		return panel;
	}

	private void addQuestion() {
		new QuestionEditPanel(MainWindow.INSTANCE, this::refreshLatestList).setVisible(true);
	}

	private void editSelectedQuestion() {
		int row = resultTable.getSelectedRow();
		if (row < 0 || row >= currentQuestions.size()) {
			showMessage("请先在结果表中选中一道题。");
			return;
		}
		new QuestionEditPanel(MainWindow.INSTANCE, currentQuestions.get(row), this::refreshLatestList).setVisible(true);
	}

	private void search() {
		autoSelectFirstResult = true;
		searchInternal(false);
	}

	private void loadInitialList() {
		autoSelectFirstResult = false;
		searchInternal(true);
	}

	private void refreshLatestList() {
		autoSelectFirstResult = false;
		searchInternal(true);
	}

	private void searchInternal(boolean latestOnly) {
		String keyword = latestOnly ? "" : searchField.getText();
		SearchField field = selectedSearchField();
		boolean exact = matchBox.getSelectedIndex() == 1;
		runTask("正在搜索...", () -> {
			List<Question> questions = service.search(keyword, field == null ? SearchField.ALL : field, exact);
			return new SearchResult(questions, service.countQuestions());
		}, result -> {
			currentQuestions = result.questions();
			tableModel.setQuestions(result.questions());
			resultTable.clearSelection();
			if (autoSelectFirstResult && !result.questions().isEmpty()) {
				resultTable.setRowSelectionInterval(0, 0);
			} else if (autoSelectFirstResult) {
				textPane.setText("没有找到匹配题目。");
			}
			statusLabel.setText((latestOnly || keyword == null || keyword.trim().isEmpty())
					? "题库共 " + result.total() + " 道题"
					: "找到 " + result.questions().size() + " 道题，题库共 " + result.total() + " 道题");
		});
	}

	private void showSelectedQuestion() {
		int row = resultTable.getSelectedRow();
		if (row < 0 || row >= currentQuestions.size()) {
			return;
		}
		textPane.setText(formatQuestion(currentQuestions.get(row)));
		textPane.setCaretPosition(0);
	}

	private void addSelectedToCart() {
		int row = resultTable.getSelectedRow();
		if (row < 0 || row >= currentQuestions.size()) {
			showMessage("请先在结果表中选中一道题。");
			return;
		}
		Question question = currentQuestions.get(row);
		if (cart.putIfAbsent(question.id(), question) == null) {
			cartList.addItem("#" + question.id() + " " + shortText(question.stem(), 26));
			statusLabel.setText("候选车共有 " + cart.size() + " 道题");
		}
	}

	private void removeSelectedFromCart() {
		int index = cartList.getSelectedIndex();
		if (index < 0) return;
		Long id = new ArrayList<>(cart.keySet()).get(index);
		cart.remove(id);
		cartList.removeItem(index);
		statusLabel.setText("候选车共有 " + cart.size() + " 道题");
	}

	private void clearCart() {
		cart.clear();
		cartList.clear();
		statusLabel.setText("候选车已清空");
	}

	public void importDocx() {
		Path file = chooseOpenFile("选择 docx 试卷", "docx");
		if (file == null) return;
		new DocxImportWizard(MainWindow.INSTANCE, file, this::refreshLatestList).setVisible(true);
	}

	public void importAnswerCsv() {
		Path file = chooseOpenFile("选择答题记录 CSV/Excel", "csv", "xlsx", "xls");
		if (file == null) return;
		runTask("正在导入答题记录...", () -> service.importAnswerFile(file), count -> {
			statusLabel.setText("已导入 " + count + " 条答题记录");
			refreshLatestList();
		});
	}

	private void exportCart(String type) {
		if (cart.isEmpty()) {
			showMessage("候选车为空。");
			return;
		}
		Path file = chooseSaveFile("导出候选车", type);
		if (file == null) return;
		List<Question> questions = new ArrayList<>(cart.values());
		runTask("正在导出...", () -> {
			if ("csv".equals(type)) {
				service.exportCsv(questions, file);
			} else {
				service.exportDocx(questions, file);
			}
			return file;
		}, path -> statusLabel.setText("已导出：" + path));
	}

	public void backupDatabase() {
		Path file = chooseSaveFile("备份题库数据库", "db");
		if (file == null) return;
		runTask("正在备份数据库...", () -> {
			service.backupDatabase(file);
			return file;
		}, path -> statusLabel.setText("数据库已备份：" + path));
	}

	private Path chooseOpenFile(String title, String extension) {
		return chooseOpenFile(title, new String[]{extension});
	}

	private Path chooseOpenFile(String title, String... extensions) {
		String description = String.join("/", extensions).toUpperCase() + " 文件";
		QRFileSelectDialog dialog = new QRFileSelectDialog(MainWindow.INSTANCE, QRFileSelectDialog.SelectMode.FILE_ONLY, description, extensions);
		dialog.setTitle(title);
		dialog.setVisible(true);
		return dialog.selectedSucceeded() ? dialog.selectedFile().toPath() : null;
	}

	private Path chooseSaveFile(String title, String extension) {
		QRFileSelectDialog dialog = new QRFileSelectDialog(MainWindow.INSTANCE, QRFileSelectDialog.SelectMode.SAVE_FILE, extension.toUpperCase() + " 文件", extension);
		dialog.setTitle(title);
		dialog.setSelectedFile(Path.of("quiz_bank_export." + extension).toAbsolutePath().toFile());
		dialog.setVisible(true);
		if (!dialog.selectedSucceeded()) {
			return null;
		}
		Path file = dialog.selectedFile().toPath();
		if (!file.getFileName().toString().toLowerCase().endsWith("." + extension)) {
			file = file.resolveSibling(file.getFileName() + "." + extension);
		}
		return file;
	}

	private <T> void runTask(String message, Task<T> task, Success<T> success) {
		statusLabel.setText(message);
		new SwingWorker<T, Void>() {
			@Override
			protected T doInBackground() throws Exception {
				return task.run();
			}

			@Override
			protected void done() {
				try {
					success.accept(get());
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					statusLabel.setText("操作已中断");
					logger.log(Level.WARNING, message + " 中断", e);
					showMessage("操作已中断。");
				} catch (ExecutionException e) {
					Throwable cause = e.getCause() == null ? e : e.getCause();
					statusLabel.setText("操作失败：" + cause.getMessage());
					logger.log(Level.WARNING, message + " 失败", cause);
					showMessage("操作失败：\n" + cause.getMessage());
				} catch (Exception e) {
					statusLabel.setText("操作失败：" + e.getMessage());
					logger.log(Level.WARNING, message + " 失败", e);
					showMessage("操作失败：\n" + e.getMessage());
				}
			}
		}.execute();
	}

	private String formatQuestion(Question question) {
		StringBuilder builder = new StringBuilder();
		builder.append("#").append(question.id()).append("  ").append(question.type().title()).append('\n');
		if (question.scope() != null && !question.scope().isBlank()) {
			builder.append("范围：").append(question.scope()).append('\n');
		}
		builder.append('\n').append(question.stem()).append("\n\n");
		if (!question.children().isEmpty()) {
			for (Question child : question.children()) {
				builder.append("【").append(child.displayOrder()).append("】").append(child.stem()).append('\n');
				for (QuestionOption option : child.options()) {
					builder.append(option.label()).append(". ").append(option.content());
					if (option.correct()) builder.append("  √");
					builder.append('\n');
				}
				builder.append("答案：").append(nullText(child.answer())).append("\n\n");
				appendStats(builder, child, "小题统计");
				if (!child.stats().optionDistribution().isEmpty()) {
					builder.append("\n小题答案分布：").append(displayDistribution(child.stats().optionDistribution())).append("\n\n");
				}
			}
		} else {
			for (QuestionOption option : question.options()) {
				builder.append(option.label()).append(". ").append(option.content());
				if (option.correct()) builder.append("  √");
				builder.append('\n');
			}
		}
		builder.append("\n答案：").append(nullText(question.answer())).append('\n');
		builder.append("考点：").append(nullText(question.knowledgePoint())).append('\n');
		builder.append("难度：").append(nullText(question.difficulty())).append('\n');

		appendStats(builder, question, "统计");
		if (!question.stats().optionDistribution().isEmpty()) {
			builder.append("\n选项分布：").append(displayDistribution(question.stats().optionDistribution()));
		}
		return builder.toString();
	}

	private void appendStats(StringBuilder builder, Question question, String label) {
		if (question.stats().totalCount() > 0) {
			builder.append("\n").append(label).append("：作答 ")
					.append(question.stats().totalCount())
					.append(" 次，正确率 ")
					.append(String.format("%.2f%%", question.stats().correctRate()));
		}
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

	private String shortText(String text, int max) {
		if (text == null) return "";
		return text.length() <= max ? text : text.substring(0, max) + "...";
	}

	private String nullText(String text) {
		return text == null || text.isBlank() ? "未设置" : text;
	}

	private void showMessage(String message) {
//		QROpinionDialog.messageTellShow(MainWindow.INSTANCE, message);
		QRSmallTipShow.display(MainWindow.INSTANCE, message);
	}

	private SearchField selectedSearchField() {
		String text = searchFieldBox.getText();
		for (SearchField field : SearchField.values()) {
			if (field.title().equals(text)) {
				return field;
			}
		}
		return SearchField.ALL;
	}

	@FunctionalInterface
	private interface Task<T> {
		T run() throws Exception;
	}

	@FunctionalInterface
	private interface Success<T> {
		void accept(T value);
	}

	private record SearchResult(List<Question> questions, int total) {
	}

	private static class QuestionTableModel extends AbstractTableModel {
		private final String[] columns = {"ID", "题型", "题干", "考点", "正确率"};
		private List<Question> questions = List.of();

		void setQuestions(List<Question> questions) {
			this.questions = questions == null ? List.of() : questions;
			fireTableDataChanged();
		}

		@Override
		public int getRowCount() {
			return questions.size();
		}

		@Override
		public int getColumnCount() {
			return columns.length;
		}

		@Override
		public String getColumnName(int column) {
			return columns[column];
		}

		@Override
		public Object getValueAt(int rowIndex, int columnIndex) {
			Question question = questions.get(rowIndex);
			return switch (columnIndex) {
				case 0 -> question.id();
				case 1 -> question.type().title();
				case 2 -> question.stem();
				case 3 -> question.knowledgePoint();
				case 4 -> String.format("%.2f%%", question.stats().correctRate());
				default -> "";
			};
		}
	}
}
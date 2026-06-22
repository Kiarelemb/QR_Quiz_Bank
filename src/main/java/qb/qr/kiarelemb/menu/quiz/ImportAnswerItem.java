package qb.qr.kiarelemb.menu.quiz;

import qb.qr.kiarelemb.component.CenterPanel;
import qb.qr.kiarelemb.menu.MenuItem;

import java.awt.event.ActionEvent;

/**
 * @author Kiarelemb QR
 * @program QR_Quiz_Bank
 * @description 导入答题记录菜单项
 * @create 2026-06-20
 */
public class ImportAnswerItem extends MenuItem {
	public static final ImportAnswerItem IMPORT_ANSWER_ITEM = new ImportAnswerItem();

	private ImportAnswerItem() {
		super("导入答题", null);
	}

	@Override
	protected void actionEvent(ActionEvent o) {
		CenterPanel.CENTER_PANEL.importAnswerCsv();
	}
}

package qb.qr.kiarelemb.menu.quiz;

import qb.qr.kiarelemb.component.CenterPanel;
import qb.qr.kiarelemb.menu.MenuItem;

import java.awt.event.ActionEvent;

/**
 * @author Kiarelemb QR
 * @program QR_Quiz_Bank
 * @description 导入试卷菜单项
 * @create 2026-06-20
 */
public class ImportDocxItem extends MenuItem {
	public static final ImportDocxItem IMPORT_DOCX_ITEM = new ImportDocxItem();

	private ImportDocxItem() {
		super("导入试卷", null);
	}

	@Override
	protected void actionEvent(ActionEvent o) {
		CenterPanel.CENTER_PANEL.importDocx();
	}
}

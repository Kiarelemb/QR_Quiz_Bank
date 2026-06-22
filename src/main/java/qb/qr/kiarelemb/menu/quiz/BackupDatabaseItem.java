package qb.qr.kiarelemb.menu.quiz;

import qb.qr.kiarelemb.component.CenterPanel;
import qb.qr.kiarelemb.menu.MenuItem;

import java.awt.event.ActionEvent;

/**
 * @author Kiarelemb QR
 * @program QR_Quiz_Bank
 * @description 备份数据库菜单项
 * @create 2026-06-20
 */
public class BackupDatabaseItem extends MenuItem {
	public static final BackupDatabaseItem BACKUP_DATABASE_ITEM = new BackupDatabaseItem();

	private BackupDatabaseItem() {
		super("备份数据", null);
	}

	@Override
	protected void actionEvent(ActionEvent o) {
		CenterPanel.CENTER_PANEL.backupDatabase();
	}
}

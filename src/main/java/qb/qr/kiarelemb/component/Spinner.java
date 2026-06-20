package qb.qr.kiarelemb.component;

import qb.qr.kiarelemb.data.Keys;
import qb.qr.kiarelemb.menu.type.SettingsItem;
import swing.qr.kiarelemb.basic.QRSpinner;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description:
 * @create 2023-04-05 11:13
 **/
public class Spinner extends QRSpinner {
	public Spinner(String key) {
		setValue(Keys.intValue(key));
		addChangeListener(e -> {
			String value = getValue().toString();
			SettingsItem.CHANGE_MAP.put(key, value);
		});
	}
}
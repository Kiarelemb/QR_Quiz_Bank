package qb.qr.kiarelemb.menu.about;

import qb.qr.kiarelemb.MainWindow;
import qb.qr.kiarelemb.menu.MenuItem;
import swing.qr.kiarelemb.window.enhance.QRSmallTipShow;

import java.awt.event.ActionEvent;

/**
 * @author Kiarelemb
 * @projectName LYTyper
 * @className HotMapItem
 * @description TODO
 * @create 2024/4/13 20:37
 */
public class ExampleItem extends MenuItem {

    public static final ExampleItem Example_ITEM = new ExampleItem();

    private ExampleItem() {
        super("菜单条示例", null);
    }

    @Override
    protected void actionEvent(ActionEvent o) {
        QRSmallTipShow.display(MainWindow.INSTANCE, "你好");
    }
}
package dh13c4.minhduc.backend.reminder;

/**
 * Kenh gui nhac (SRS R12). Chon bang app.notify.sender trong {@link NotifyConfig}: log (dev, test) hoac telegram (lat
 * 5.4). Loi cua kenh tra ve qua {@link SendResult}, khong nem ra; neu van nem thi bo lap lich tinh la loi noi bo.
 */
public interface NotificationSender {

    SendResult send(String text);
}

package dh13c4.minhduc.backend.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Tai khoan chu (bang core.app_user). Chi map cac cot dang dung.
 */
@Entity
@Table(name = "app_user")
@Getter
@Setter
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    private String username;

    private String passwordHash;

    /**
     * Mui gio cua tai khoan (vi du Asia/Ho_Chi_Minh), dung de quy doi ngay gio dia phuong cua lich (SRS E2).
     * Chi doc trong 1.0: khong chen, khong sua tu Java (DB dien mac dinh); doi mui gio bat buoc neo lai su kien
     * ca ngay (SRS E7) nen chua mo.
     */
    @Column(insertable = false, updatable = false)
    private String timezone;

    /** chat_id Telegram nhan nhac viec (SRS R12); AdminSeeder dong bo tu APP_TELEGRAM_CHAT_ID moi lan khoi dong. */
    private String telegramChatId;
}

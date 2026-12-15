package dh13c4.minhduc.backend.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

/**
 * Hang rao cua test: ngay khi DataSource vua tao (TRUOC Flyway, truoc AdminSeeder, truoc moi cau ghi), hoi chinh
 * ket noi that dang tro toi database nao. Khac pis_test thi dung luon, de test khong bao gio ghi, migrate hay
 * don dep tren du lieu dev hoac du lieu that.
 *
 * <p>Kiem ket noi that thay vi doc chuoi cau hinh, de bat duoc moi duong lot: bien moi truong
 * SPRING_DATASOURCE_URL de len, cau hinh chay cua IDE, hay ai do sua src/test/resources/config.
 * Lop nay nam trong ma test nen khong bao gio co trong ban build that.
 */
@Component
public class TestDatabaseGuard implements BeanPostProcessor {

    /** Ten database duy nhat ma test duoc phep dung. */
    public static final String TEST_DATABASE = "pis_test";

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof DataSource dataSource) {
            String database = currentDatabase(dataSource);
            if (!TEST_DATABASE.equals(database)) {
                throw new IllegalStateException("Test dang noi toi database '" + database + "' thay vi '"
                        + TEST_DATABASE + "'. Dung lai de khong cham vao du lieu dev hoac du lieu that. Kiem tra "
                        + "src/test/resources/config/application.properties va bien moi truong "
                        + "SPRING_DATASOURCE_URL; tao pis_test theo README (muc Chay kiem thu).");
            }
        }
        return bean;
    }

    private static String currentDatabase(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("select current_database()")) {
            result.next();
            return result.getString(1);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Khong ket noi duoc database cua test. Da tao " + TEST_DATABASE
                            + " chua? Xem README, muc Chay kiem thu.",
                    exception);
        }
    }
}

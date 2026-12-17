package dh13c4.minhduc.backend.web;

import java.io.IOException;
import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Ban chay mot cong: Spring Boot tra luon giao dien React (thu muc static trong jar, do Dockerfile chep vao).
 * <ul>
 *   <li>File co that thi tra file. {@code /assets/*} (ten co ma bam noi dung do Vite dat) cache 1 nam;
 *       con lai (nhat la {@code index.html}) {@code no-cache} de ban cap nhat moi duoc lay ngay.</li>
 *   <li>Duong cua giao dien ({@code /tasks}, {@code /calendar}...) khong co file thi tra {@code index.html},
 *       React Router tu xu ly.</li>
 *   <li>Duong {@code /api...} va duong co dau cham o doan cuoi (file thieu nhu {@code /assets/cu.js})
 *       khong bao gio roi ve {@code index.html}: tra 404.</li>
 * </ul>
 * Duong {@code /} do trang chao mung cua Spring Boot chuyen tiep sang {@code index.html}.
 * Quy tac truy cap (mo GET cho phan ngoai /api) nam o SecurityConfig.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    private static final String STATIC_LOCATION = "classpath:/static/";
    private static final String INDEX = "index.html";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations(STATIC_LOCATION + "assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic());

        registry.addResourceHandler("/**")
                .addResourceLocations(STATIC_LOCATION)
                .setCacheControl(CacheControl.noCache())
                .resourceChain(true)
                .addResolver(new SpaFallbackResolver());
    }

    /** Luat fallback, tach rieng de doc va test: duong nao duoc tra index.html khi khong co file. */
    static boolean shouldFallBackToIndex(String resourcePath) {
        if (resourcePath.equals("api") || resourcePath.startsWith("api/")) {
            return false;
        }
        String lastSegment = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
        return !lastSegment.contains(".");
    }

    private static final class SpaFallbackResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            // Lop cha van kiem tra duong di ra ngoai thu muc static va file co doc duoc khong.
            Resource requested = super.getResource(resourcePath, location);
            if (requested != null) {
                return requested;
            }
            if (!shouldFallBackToIndex(resourcePath)) {
                return null;
            }
            return super.getResource(INDEX, location);
        }
    }
}

package dh13c4.minhduc.backend.data;

import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Trang Du lieu (SRS D14): tom tat, file xuat va Xoa toan bo. */
@RestController
@RequestMapping("/api/data")
public class DataController {

    private final DataExportService exportService;
    private final DataWipeService wipeService;

    public DataController(DataExportService exportService, DataWipeService wipeService) {
        this.exportService = exportService;
        this.wipeService = wipeService;
    }

    @GetMapping("/summary")
    public DataSummaryResponse summary() {
        return exportService.summary();
    }

    /** Tai ve thanh file (attachment), khong cho luu dem (no-store): file chua toan bo du lieu, khong ma hoa. */
    @GetMapping("/export")
    public ResponseEntity<DataExport> export() {
        DataExport export = exportService.export();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.fileName()).build().toString())
                .cacheControl(CacheControl.noStore())
                .body(export);
    }

    /** Mat khau kiem voi tai khoan dang dang nhap; tu choi tra 409 hoac 400 kem ma (SRS D8), khong bao gio 401. */
    @PostMapping("/wipe")
    public DataWipeResponse wipe(@Valid @RequestBody DataWipeRequest request, Principal principal) {
        return wipeService.wipe(principal.getName(), request.password(), request.instanceName());
    }
}

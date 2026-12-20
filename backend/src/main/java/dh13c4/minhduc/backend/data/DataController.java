package dh13c4.minhduc.backend.data;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Trang Du lieu (SRS D14): tom tat va file xuat. Xoa toan bo them o lat 7.2. */
@RestController
@RequestMapping("/api/data")
public class DataController {

    private final DataExportService exportService;

    public DataController(DataExportService exportService) {
        this.exportService = exportService;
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
}

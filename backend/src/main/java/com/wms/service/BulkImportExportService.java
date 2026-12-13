package com.wms.service;

import com.wms.dto.WmsDtos.ProductDto;
import com.wms.dto.WmsDtos.ProductRequest;
import com.wms.entity.CycleCountEntities.CycleCountLineEntity;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountLineRepo;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountPlanRepo;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides bulk CSV parsing/validation for catalog SKU imports and
 * structured CSV export templates for cycle count worksheets.
 */
@Service
public class BulkImportExportService {

    public record BulkImportReport(int processedRows, int importedCount, List<String> errors, List<ProductDto> created) {}

    private final WmsCoreService coreService;
    private final CycleCountPlanRepo planRepo;
    private final CycleCountLineRepo lineRepo;

    public BulkImportExportService(
            WmsCoreService coreService,
            CycleCountPlanRepo planRepo,
            CycleCountLineRepo lineRepo) {
        this.coreService = coreService;
        this.planRepo = planRepo;
        this.lineRepo = lineRepo;
    }

    @Transactional
    public BulkImportReport importProductsCsv(String csvBody, String actor) {
        if (csvBody == null || csvBody.isBlank()) {
            throw new BadRequestException("CSV payload cannot be empty");
        }

        String[] rawLines = csvBody.replace("\r\n", "\n").split("\n");
        List<ProductDto> created = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int processed = 0;

        for (int idx = 0; idx < rawLines.length; idx++) {
            String line = rawLines[idx].trim();
            if (line.isEmpty()) continue;
            if (idx == 0 && line.toLowerCase().startsWith("sku,")) {
                continue;
            }
            processed++;
            String[] cols = line.split(",");
            if (cols.length < 6) {
                errors.add("Row " + (idx + 1) + ": expected at least 6 CSV columns (sku,barcode,name,categoryId,purchasePrice,sellingPrice)");
                continue;
            }
            try {
                String sku = cols[0].trim();
                String barcode = cols[1].trim();
                String name = cols[2].trim();
                Long categoryId = Long.parseLong(cols[3].trim());
                BigDecimal buyPrice = new BigDecimal(cols[4].trim());
                BigDecimal sellPrice = new BigDecimal(cols[5].trim());
                Integer reorder = cols.length > 6 && !cols[6].trim().isEmpty() ? Integer.parseInt(cols[6].trim()) : 15;
                String brand = cols.length > 7 ? cols[7].trim() : "Generic";

                ProductDto dto = coreService.createProduct(
                        new ProductRequest(sku, barcode, name, categoryId, brand, "PCS", buyPrice, sellPrice, reorder),
                        actor
                );
                created.add(dto);
            } catch (Exception ex) {
                errors.add("Row " + (idx + 1) + ": " + ex.getMessage());
            }
        }

        return new BulkImportReport(processed, created.size(), errors, created);
    }

    public String exportCycleCountWorksheetCsv(Long planId) {
        var plan = planRepo.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Cycle count plan not found: " + planId));
        List<CycleCountLineEntity> lines = lineRepo.findByPlanId(planId);

        StringBuilder sb = new StringBuilder("PlanCode,LineId,SKU,BinCode,ExpectedQty,CountedQty,VarianceQty\n");
        for (CycleCountLineEntity line : lines) {
            String expectedDisplay = Boolean.TRUE.equals(plan.getBlindCount()) ? "BLIND" : String.valueOf(line.getExpectedQty());
            sb.append(plan.getPlanCode()).append(',')
              .append(line.getId()).append(',')
              .append(line.getSku()).append(',')
              .append(line.getBinCode() != null ? line.getBinCode() : "").append(',')
              .append(expectedDisplay).append(',')
              .append(line.getCountedQty() != null ? line.getCountedQty() : "").append(',')
              .append(line.getVarianceQty()).append('\n');
        }
        return sb.toString();
    }
}

package com.wms.service;

import com.wms.dto.WmsDtos.ProductDto;
import com.wms.entity.CycleCountEntities.CycleCountLineEntity;
import com.wms.entity.CycleCountEntities.CycleCountPlanEntity;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountLineRepo;
import com.wms.repository.EnterpriseWmsRepositories.CycleCountPlanRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulkImportExportServiceTest {

    @Mock private WmsCoreService coreService;
    @Mock private CycleCountPlanRepo planRepo;
    @Mock private CycleCountLineRepo lineRepo;

    private BulkImportExportService service;

    @BeforeEach
    void setUp() {
        service = new BulkImportExportService(coreService, planRepo, lineRepo);
    }

    @Test
    void parsesValidCsvRowsAndCollectsRowLevelErrorsWithoutAborting() {
        String csv = """
                sku,barcode,name,categoryId,purchasePrice,sellingPrice,reorderLevel,brand
                WMS-BULK-01,8909990001,Industrial Scanner,1,500.00,750.00,10,Zebra
                BAD-ROW-MISSING-COLS
                WMS-BULK-02,8909990002,Dup SKU,1,100.00,140.00,15,Bosch
                """;

        when(coreService.createProduct(argThat(r -> "WMS-BULK-01".equals(r.sku())), eq("admin@wms.demo")))
                .thenReturn(new ProductDto(201L, "WMS-BULK-01", "8909990001", "Industrial Scanner", "Cat 1", "Zebra", "PCS",
                        new BigDecimal("500.00"), new BigDecimal("750.00"), 10, true));
        when(coreService.createProduct(argThat(r -> "WMS-BULK-02".equals(r.sku())), eq("admin@wms.demo")))
                .thenThrow(new ConflictException("Duplicate SKU"));

        BulkImportExportService.BulkImportReport report = service.importProductsCsv(csv, "admin@wms.demo");

        assertThat(report.processedRows()).isEqualTo(3);
        assertThat(report.importedCount()).isEqualTo(1);
        assertThat(report.errors()).hasSize(2);
        assertThat(report.created().get(0).sku()).isEqualTo("WMS-BULK-01");
    }

    @Test
    void rejectsEmptyCsvPayload() {
        assertThatThrownBy(() -> service.importProductsCsv("   ", "admin@wms.demo"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void exportsBlindCycleCountWorksheetAsCsv() {
        CycleCountPlanEntity plan = new CycleCountPlanEntity();
        ReflectionTestUtils.setField(plan, "id", 10L);
        plan.setPlanCode("CC-1001");
        plan.setBlindCount(true);

        CycleCountLineEntity line = new CycleCountLineEntity();
        ReflectionTestUtils.setField(line, "id", 55L);
        line.setSku("WMS-SKU-0001");
        line.setBinCode("WH-HYD-Z1-B01");
        line.setExpectedQty(40);
        line.setVarianceQty(0);

        when(planRepo.findById(10L)).thenReturn(Optional.of(plan));
        when(lineRepo.findByPlanId(10L)).thenReturn(List.of(line));

        String csv = service.exportCycleCountWorksheetCsv(10L);
        assertThat(csv).contains("PlanCode,LineId,SKU,BinCode,ExpectedQty,CountedQty,VarianceQty");
        assertThat(csv).contains("CC-1001,55,WMS-SKU-0001,WH-HYD-Z1-B01,BLIND,,0");
    }
}

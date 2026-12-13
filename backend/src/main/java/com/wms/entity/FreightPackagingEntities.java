package com.wms.entity;

import com.wms.enums.FreightPackagingEnums.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JPA entities for shipping carton specifications, order cartonization plans,
 * packed box breakdowns, carrier rate cards, and freight quotes.
 */
public class FreightPackagingEntities {

    @Entity(name = "CartonDefinition")
    @Table(name = "fp_carton_definitions")
    public static class CartonDefinitionEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "carton_code", nullable = false, unique = true, length = 40)
        private String cartonCode;

        @Enumerated(EnumType.STRING)
        @Column(name = "carton_type", nullable = false, length = 35)
        private CartonType cartonType = CartonType.CORRUGATED_SINGLE_WALL;

        @Column(name = "inner_length_cm", precision = 8, scale = 2, nullable = false)
        private BigDecimal innerLengthCm;

        @Column(name = "inner_width_cm", precision = 8, scale = 2, nullable = false)
        private BigDecimal innerWidthCm;

        @Column(name = "inner_height_cm", precision = 8, scale = 2, nullable = false)
        private BigDecimal innerHeightCm;

        @Column(name = "tare_weight_kg", precision = 8, scale = 3, nullable = false)
        private BigDecimal tareWeightKg = BigDecimal.valueOf(0.45);

        @Column(name = "max_payload_kg", precision = 8, scale = 2, nullable = false)
        private BigDecimal maxPayloadKg = BigDecimal.valueOf(25.0);

        @Column(name = "unit_cost_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal unitCostInr = BigDecimal.valueOf(35.0);

        @Column(name = "active", nullable = false)
        private Boolean active = true;

        public Long getId() { return id; }
        public String getCartonCode() { return cartonCode; }
        public void setCartonCode(String cartonCode) { this.cartonCode = cartonCode; }
        public CartonType getCartonType() { return cartonType; }
        public void setCartonType(CartonType cartonType) { this.cartonType = cartonType; }
        public BigDecimal getInnerLengthCm() { return innerLengthCm; }
        public void setInnerLengthCm(BigDecimal innerLengthCm) { this.innerLengthCm = innerLengthCm; }
        public BigDecimal getInnerWidthCm() { return innerWidthCm; }
        public void setInnerWidthCm(BigDecimal innerWidthCm) { this.innerWidthCm = innerWidthCm; }
        public BigDecimal getInnerHeightCm() { return innerHeightCm; }
        public void setInnerHeightCm(BigDecimal innerHeightCm) { this.innerHeightCm = innerHeightCm; }
        public BigDecimal getTareWeightKg() { return tareWeightKg; }
        public void setTareWeightKg(BigDecimal tareWeightKg) { this.tareWeightKg = tareWeightKg; }
        public BigDecimal getMaxPayloadKg() { return maxPayloadKg; }
        public void setMaxPayloadKg(BigDecimal maxPayloadKg) { this.maxPayloadKg = maxPayloadKg; }
        public BigDecimal getUnitCostInr() { return unitCostInr; }
        public void setUnitCostInr(BigDecimal unitCostInr) { this.unitCostInr = unitCostInr; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "CartonizationPlan")
    @Table(name = "fp_cartonization_plans")
    public static class CartonizationPlanEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "plan_code", nullable = false, unique = true, length = 60)
        private String planCode;

        @Column(name = "warehouse_id", nullable = false)
        private Long warehouseId;

        @Column(name = "order_reference", nullable = false, length = 80)
        private String orderReference;

        @Column(name = "total_units", nullable = false)
        private Integer totalUnits = 0;

        @Column(name = "total_boxes", nullable = false)
        private Integer totalBoxes = 0;

        @Column(name = "total_gross_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal totalGrossWeightKg = BigDecimal.ZERO;

        @Column(name = "total_dim_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal totalDimWeightKg = BigDecimal.ZERO;

        @Column(name = "billable_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal billableWeightKg = BigDecimal.ZERO;

        @Column(name = "packaging_material_cost_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal packagingMaterialCostInr = BigDecimal.ZERO;

        @Column(name = "average_fill_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal averageFillPct = BigDecimal.ZERO;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 30)
        private PlanStatus status = PlanStatus.COMPUTED;

        @Column(name = "created_by", length = 150)
        private String createdBy;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getPlanCode() { return planCode; }
        public void setPlanCode(String planCode) { this.planCode = planCode; }
        public Long getWarehouseId() { return warehouseId; }
        public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
        public String getOrderReference() { return orderReference; }
        public void setOrderReference(String orderReference) { this.orderReference = orderReference; }
        public Integer getTotalUnits() { return totalUnits; }
        public void setTotalUnits(Integer totalUnits) { this.totalUnits = totalUnits; }
        public Integer getTotalBoxes() { return totalBoxes; }
        public void setTotalBoxes(Integer totalBoxes) { this.totalBoxes = totalBoxes; }
        public BigDecimal getTotalGrossWeightKg() { return totalGrossWeightKg; }
        public void setTotalGrossWeightKg(BigDecimal totalGrossWeightKg) { this.totalGrossWeightKg = totalGrossWeightKg; }
        public BigDecimal getTotalDimWeightKg() { return totalDimWeightKg; }
        public void setTotalDimWeightKg(BigDecimal totalDimWeightKg) { this.totalDimWeightKg = totalDimWeightKg; }
        public BigDecimal getBillableWeightKg() { return billableWeightKg; }
        public void setBillableWeightKg(BigDecimal billableWeightKg) { this.billableWeightKg = billableWeightKg; }
        public BigDecimal getPackagingMaterialCostInr() { return packagingMaterialCostInr; }
        public void setPackagingMaterialCostInr(BigDecimal packagingMaterialCostInr) { this.packagingMaterialCostInr = packagingMaterialCostInr; }
        public BigDecimal getAverageFillPct() { return averageFillPct; }
        public void setAverageFillPct(BigDecimal averageFillPct) { this.averageFillPct = averageFillPct; }
        public PlanStatus getStatus() { return status; }
        public void setStatus(PlanStatus status) { this.status = status; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    @Entity(name = "CartonizationBox")
    @Table(name = "fp_cartonization_boxes")
    public static class CartonizationBoxEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "plan_id", nullable = false)
        private Long planId;

        @Column(name = "box_sequence", nullable = false)
        private Integer boxSequence;

        @Column(name = "carton_code", nullable = false, length = 40)
        private String cartonCode;

        @Column(name = "item_summary", nullable = false, length = 500)
        private String itemSummary;

        @Column(name = "unit_count", nullable = false)
        private Integer unitCount;

        @Column(name = "gross_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal grossWeightKg;

        @Column(name = "dim_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal dimWeightKg;

        @Column(name = "volume_fill_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal volumeFillPct;

        public Long getId() { return id; }
        public Long getPlanId() { return planId; }
        public void setPlanId(Long planId) { this.planId = planId; }
        public Integer getBoxSequence() { return boxSequence; }
        public void setBoxSequence(Integer boxSequence) { this.boxSequence = boxSequence; }
        public String getCartonCode() { return cartonCode; }
        public void setCartonCode(String cartonCode) { this.cartonCode = cartonCode; }
        public String getItemSummary() { return itemSummary; }
        public void setItemSummary(String itemSummary) { this.itemSummary = itemSummary; }
        public Integer getUnitCount() { return unitCount; }
        public void setUnitCount(Integer unitCount) { this.unitCount = unitCount; }
        public BigDecimal getGrossWeightKg() { return grossWeightKg; }
        public void setGrossWeightKg(BigDecimal grossWeightKg) { this.grossWeightKg = grossWeightKg; }
        public BigDecimal getDimWeightKg() { return dimWeightKg; }
        public void setDimWeightKg(BigDecimal dimWeightKg) { this.dimWeightKg = dimWeightKg; }
        public BigDecimal getVolumeFillPct() { return volumeFillPct; }
        public void setVolumeFillPct(BigDecimal volumeFillPct) { this.volumeFillPct = volumeFillPct; }
    }

    @Entity(name = "CarrierRateCard")
    @Table(name = "fp_carrier_rate_cards")
    public static class CarrierRateCardEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "carrier_code", nullable = false, length = 40)
        private String carrierCode;

        @Column(name = "carrier_name", nullable = false, length = 120)
        private String carrierName;

        @Enumerated(EnumType.STRING)
        @Column(name = "service_tier", nullable = false, length = 40)
        private CarrierServiceTier serviceTier;

        @Column(name = "origin_zone", nullable = false, length = 30)
        private String originZone;

        @Column(name = "destination_zone", nullable = false, length = 30)
        private String destinationZone;

        @Column(name = "base_charge_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal baseChargeInr;

        @Column(name = "per_kg_rate_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal perKgRateInr;

        @Column(name = "fuel_surcharge_pct", precision = 5, scale = 2, nullable = false)
        private BigDecimal fuelSurchargePct = BigDecimal.valueOf(12.5);

        @Column(name = "dim_divisor", nullable = false)
        private Integer dimDivisor = 5000;

        @Column(name = "transit_days", nullable = false)
        private Integer transitDays = 3;

        @Column(name = "active", nullable = false)
        private Boolean active = true;

        public Long getId() { return id; }
        public String getCarrierCode() { return carrierCode; }
        public void setCarrierCode(String carrierCode) { this.carrierCode = carrierCode; }
        public String getCarrierName() { return carrierName; }
        public void setCarrierName(String carrierName) { this.carrierName = carrierName; }
        public CarrierServiceTier getServiceTier() { return serviceTier; }
        public void setServiceTier(CarrierServiceTier serviceTier) { this.serviceTier = serviceTier; }
        public String getOriginZone() { return originZone; }
        public void setOriginZone(String originZone) { this.originZone = originZone; }
        public String getDestinationZone() { return destinationZone; }
        public void setDestinationZone(String destinationZone) { this.destinationZone = destinationZone; }
        public BigDecimal getBaseChargeInr() { return baseChargeInr; }
        public void setBaseChargeInr(BigDecimal baseChargeInr) { this.baseChargeInr = baseChargeInr; }
        public BigDecimal getPerKgRateInr() { return perKgRateInr; }
        public void setPerKgRateInr(BigDecimal perKgRateInr) { this.perKgRateInr = perKgRateInr; }
        public BigDecimal getFuelSurchargePct() { return fuelSurchargePct; }
        public void setFuelSurchargePct(BigDecimal fuelSurchargePct) { this.fuelSurchargePct = fuelSurchargePct; }
        public Integer getDimDivisor() { return dimDivisor; }
        public void setDimDivisor(Integer dimDivisor) { this.dimDivisor = dimDivisor; }
        public Integer getTransitDays() { return transitDays; }
        public void setTransitDays(Integer transitDays) { this.transitDays = transitDays; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
    }

    @Entity(name = "FreightQuote")
    @Table(name = "fp_freight_quotes")
    public static class FreightQuoteEntity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "quote_code", nullable = false, unique = true, length = 60)
        private String quoteCode;

        @Column(name = "plan_id", nullable = false)
        private Long planId;

        @Column(name = "rate_card_id", nullable = false)
        private Long rateCardId;

        @Column(name = "carrier_name", nullable = false, length = 120)
        private String carrierName;

        @Enumerated(EnumType.STRING)
        @Column(name = "service_tier", nullable = false, length = 40)
        private CarrierServiceTier serviceTier;

        @Column(name = "billable_weight_kg", precision = 10, scale = 3, nullable = false)
        private BigDecimal billableWeightKg;

        @Column(name = "base_freight_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal baseFreightInr;

        @Column(name = "fuel_surcharge_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal fuelSurchargeInr;

        @Column(name = "total_freight_inr", precision = 10, scale = 2, nullable = false)
        private BigDecimal totalFreightInr;

        @Column(name = "estimated_transit_days", nullable = false)
        private Integer estimatedTransitDays;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 25)
        private QuoteStatus status = QuoteStatus.QUOTED;

        @Column(name = "created_at", nullable = false)
        private LocalDateTime createdAt = LocalDateTime.now();

        public Long getId() { return id; }
        public String getQuoteCode() { return quoteCode; }
        public void setQuoteCode(String quoteCode) { this.quoteCode = quoteCode; }
        public Long getPlanId() { return planId; }
        public void setPlanId(Long planId) { this.planId = planId; }
        public Long getRateCardId() { return rateCardId; }
        public void setRateCardId(Long rateCardId) { this.rateCardId = rateCardId; }
        public String getCarrierName() { return carrierName; }
        public void setCarrierName(String carrierName) { this.carrierName = carrierName; }
        public CarrierServiceTier getServiceTier() { return serviceTier; }
        public void setServiceTier(CarrierServiceTier serviceTier) { this.serviceTier = serviceTier; }
        public BigDecimal getBillableWeightKg() { return billableWeightKg; }
        public void setBillableWeightKg(BigDecimal billableWeightKg) { this.billableWeightKg = billableWeightKg; }
        public BigDecimal getBaseFreightInr() { return baseFreightInr; }
        public void setBaseFreightInr(BigDecimal baseFreightInr) { this.baseFreightInr = baseFreightInr; }
        public BigDecimal getFuelSurchargeInr() { return fuelSurchargeInr; }
        public void setFuelSurchargeInr(BigDecimal fuelSurchargeInr) { this.fuelSurchargeInr = fuelSurchargeInr; }
        public BigDecimal getTotalFreightInr() { return totalFreightInr; }
        public void setTotalFreightInr(BigDecimal totalFreightInr) { this.totalFreightInr = totalFreightInr; }
        public Integer getEstimatedTransitDays() { return estimatedTransitDays; }
        public void setEstimatedTransitDays(Integer estimatedTransitDays) { this.estimatedTransitDays = estimatedTransitDays; }
        public QuoteStatus getStatus() { return status; }
        public void setStatus(QuoteStatus status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}

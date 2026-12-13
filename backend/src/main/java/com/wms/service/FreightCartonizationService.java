package com.wms.service;

import com.wms.dto.FreightPackagingDtos.*;
import com.wms.entity.FreightPackagingEntities.*;
import com.wms.enums.FreightPackagingEnums.PlanStatus;
import com.wms.enums.FreightPackagingEnums.QuoteStatus;
import com.wms.exception.WmsExceptions.BadRequestException;
import com.wms.exception.WmsExceptions.ConflictException;
import com.wms.exception.WmsExceptions.ResourceNotFoundException;
import com.wms.repository.FreightPackagingRepositories.*;
import com.wms.repository.WmsRepositories.WarehouseRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Performs rotation-aware 3D cartonization bin-packing, dimensional weight calculation,
 * and multi-carrier freight rate shopping for outbound fulfillment orders.
 */
@Service
public class FreightCartonizationService {

    private static final AtomicLong PLAN_SEQ = new AtomicLong(8000);
    private static final AtomicLong QUOTE_SEQ = new AtomicLong(2000);
    private static final double PACKING_EFFICIENCY_FACTOR = 0.86;

    private final CartonDefinitionRepo cartonRepo;
    private final CartonizationPlanRepo planRepo;
    private final CartonizationBoxRepo boxRepo;
    private final CarrierRateCardRepo rateCardRepo;
    private final FreightQuoteRepo quoteRepo;
    private final WarehouseRepo warehouseRepo;
    private final WmsCoreService coreService;

    public FreightCartonizationService(
            CartonDefinitionRepo cartonRepo,
            CartonizationPlanRepo planRepo,
            CartonizationBoxRepo boxRepo,
            CarrierRateCardRepo rateCardRepo,
            FreightQuoteRepo quoteRepo,
            WarehouseRepo warehouseRepo,
            WmsCoreService coreService) {
        this.cartonRepo = cartonRepo;
        this.planRepo = planRepo;
        this.boxRepo = boxRepo;
        this.rateCardRepo = rateCardRepo;
        this.quoteRepo = quoteRepo;
        this.warehouseRepo = warehouseRepo;
        this.coreService = coreService;
    }

    public List<CartonDefinitionEntity> listCartons() {
        return cartonRepo.findByActiveTrueOrderByUnitCostInrAsc();
    }

    @Transactional
    public CartonDefinitionEntity upsertCarton(UpsertCartonDefinitionRequest req, String actor) {
        String code = req.cartonCode().trim().toUpperCase();
        CartonDefinitionEntity carton = cartonRepo.findByCartonCode(code)
                .orElseGet(CartonDefinitionEntity::new);

        carton.setCartonCode(code);
        carton.setCartonType(req.cartonType());
        carton.setInnerLengthCm(req.innerLengthCm());
        carton.setInnerWidthCm(req.innerWidthCm());
        carton.setInnerHeightCm(req.innerHeightCm());
        carton.setTareWeightKg(req.tareWeightKg());
        carton.setMaxPayloadKg(req.maxPayloadKg());
        carton.setUnitCostInr(req.unitCostInr());
        carton.setActive(!Boolean.FALSE.equals(req.active()));
        cartonRepo.save(carton);

        coreService.recordAudit(actor, "FP_CARTON_UPSERT", "CartonDefinition", String.valueOf(carton.getId()), code);
        return carton;
    }

    public List<CartonizationPlanEntity> listPlans() {
        return planRepo.findAllByOrderByCreatedAtDesc();
    }

    public CartonizationPlanDetail getPlanDetail(Long planId) {
        CartonizationPlanEntity plan = planRepo.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Cartonization plan not found: " + planId));
        return new CartonizationPlanDetail(
                plan,
                boxRepo.findByPlanIdOrderByBoxSequenceAsc(planId),
                quoteRepo.findByPlanIdOrderByTotalFreightInrAsc(planId)
        );
    }

    @Transactional
    public CartonizationPlanDetail computeCartonizationPlan(RunCartonizationRequest req, String actor) {
        warehouseRepo.findById(req.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + req.warehouseId()));

        List<CartonDefinitionEntity> cartons = cartonRepo.findByActiveTrueOrderByUnitCostInrAsc();
        if (cartons.isEmpty()) {
            throw new BadRequestException("At least one active carton definition is required before cartonization");
        }

        int dimDivisor = req.dimDivisor() != null ? req.dimDivisor() : 5000;
        List<ExpandedUnit> units = expandAndSortUnits(req.items());

        // Sort cartons by internal usable volume ascending so smallest suitable carton is chosen first
        List<CartonDefinitionEntity> sortedCartons = cartons.stream()
                .sorted(Comparator.comparingDouble(this::cartonVolumeCm3))
                .toList();

        List<OpenBoxState> packedBoxes = new ArrayList<>();

        for (ExpandedUnit unit : units) {
            boolean placed = false;
            for (OpenBoxState box : packedBoxes) {
                if (box.canAccommodate(unit)) {
                    box.addUnit(unit);
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                CartonDefinitionEntity selectedCarton = selectSmallestFittingCarton(unit, sortedCartons);
                if (selectedCarton == null) {
                    throw new BadRequestException("No active carton can physically hold SKU " + unit.sku);
                }
                OpenBoxState newBox = new OpenBoxState(selectedCarton);
                newBox.addUnit(unit);
                packedBoxes.add(newBox);
            }
        }

        CartonizationPlanEntity plan = new CartonizationPlanEntity();
        plan.setPlanCode("PACK-" + PLAN_SEQ.incrementAndGet());
        plan.setWarehouseId(req.warehouseId());
        plan.setOrderReference(req.orderReference().trim().toUpperCase());
        plan.setTotalUnits(units.size());
        plan.setTotalBoxes(packedBoxes.size());
        plan.setStatus(PlanStatus.COMPUTED);
        plan.setCreatedBy(actor);
        plan.setCreatedAt(LocalDateTime.now());
        planRepo.save(plan);

        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalDim = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        double fillSum = 0.0;

        List<CartonizationBoxEntity> savedBoxes = new ArrayList<>();
        int seq = 1;
        for (OpenBoxState state : packedBoxes) {
            BigDecimal grossKg = state.carton.getTareWeightKg()
                    .add(BigDecimal.valueOf(state.payloadWeightKg))
                    .setScale(3, RoundingMode.HALF_UP);
            double rawDim = cartonVolumeCm3(state.carton) / dimDivisor;
            BigDecimal dimKg = BigDecimal.valueOf(rawDim).setScale(3, RoundingMode.HALF_UP);
            double fillPct = Math.min(100.0, (state.usedVolumeCm3 * 100.0) / cartonVolumeCm3(state.carton));

            CartonizationBoxEntity boxEntity = new CartonizationBoxEntity();
            boxEntity.setPlanId(plan.getId());
            boxEntity.setBoxSequence(seq++);
            boxEntity.setCartonCode(state.carton.getCartonCode());
            boxEntity.setItemSummary(state.summarizeItems());
            boxEntity.setUnitCount(state.unitCount);
            boxEntity.setGrossWeightKg(grossKg);
            boxEntity.setDimWeightKg(dimKg);
            boxEntity.setVolumeFillPct(BigDecimal.valueOf(fillPct).setScale(2, RoundingMode.HALF_UP));
            boxRepo.save(boxEntity);
            savedBoxes.add(boxEntity);

            totalGross = totalGross.add(grossKg);
            totalDim = totalDim.add(dimKg);
            totalCost = totalCost.add(state.carton.getUnitCostInr());
            fillSum += fillPct;
        }

        BigDecimal billable = totalGross.max(totalDim).setScale(3, RoundingMode.HALF_UP);
        double avgFill = packedBoxes.isEmpty() ? 0.0 : fillSum / packedBoxes.size();

        plan.setTotalGrossWeightKg(totalGross);
        plan.setTotalDimWeightKg(totalDim);
        plan.setBillableWeightKg(billable);
        plan.setPackagingMaterialCostInr(totalCost.setScale(2, RoundingMode.HALF_UP));
        plan.setAverageFillPct(BigDecimal.valueOf(avgFill).setScale(2, RoundingMode.HALF_UP));
        planRepo.save(plan);

        coreService.recordAudit(actor, "FP_CARTONIZATION_COMPUTED", "CartonizationPlan",
                String.valueOf(plan.getId()), plan.getPlanCode() + " boxes=" + packedBoxes.size());
        return new CartonizationPlanDetail(plan, savedBoxes, List.of());
    }

    public List<CarrierRateCardEntity> listRateCards() {
        return rateCardRepo.findByActiveTrueOrderByBaseChargeInrAsc();
    }

    @Transactional
    public CarrierRateCardEntity createRateCard(CreateRateCardRequest req, String actor) {
        CarrierRateCardEntity card = new CarrierRateCardEntity();
        card.setCarrierCode(req.carrierCode().trim().toUpperCase());
        card.setCarrierName(req.carrierName().trim());
        card.setServiceTier(req.serviceTier());
        card.setOriginZone(req.originZone().trim().toUpperCase());
        card.setDestinationZone(req.destinationZone().trim().toUpperCase());
        card.setBaseChargeInr(req.baseChargeInr());
        card.setPerKgRateInr(req.perKgRateInr());
        card.setFuelSurchargePct(req.fuelSurchargePct() != null ? req.fuelSurchargePct() : BigDecimal.valueOf(12.5));
        card.setDimDivisor(req.dimDivisor() != null ? req.dimDivisor() : 5000);
        card.setTransitDays(req.transitDays() != null ? req.transitDays() : 3);
        card.setActive(true);
        rateCardRepo.save(card);

        coreService.recordAudit(actor, "FP_RATE_CARD_CREATED", "CarrierRateCard",
                String.valueOf(card.getId()), card.getCarrierCode() + " " + card.getServiceTier());
        return card;
    }

    @Transactional
    public List<FreightQuoteEntity> rateShopForPlan(RateShopRequest req, String actor) {
        CartonizationPlanEntity plan = planRepo.findById(req.planId())
                .orElseThrow(() -> new ResourceNotFoundException("Cartonization plan not found: " + req.planId()));

        String origin = req.originZone().trim().toUpperCase();
        String dest = req.destinationZone().trim().toUpperCase();
        List<CarrierRateCardEntity> cards = rateCardRepo.findByOriginZoneAndDestinationZoneAndActiveTrue(origin, dest);
        if (cards.isEmpty()) {
            cards = rateCardRepo.findByActiveTrueOrderByBaseChargeInrAsc();
        }
        if (cards.isEmpty()) {
            throw new BadRequestException("No active carrier rate cards available for lane " + origin + " -> " + dest);
        }

        List<CartonizationBoxEntity> boxes = boxRepo.findByPlanIdOrderByBoxSequenceAsc(plan.getId());
        Map<String, CartonDefinitionEntity> cartonMap = new HashMap<>();
        cartonRepo.findAll().forEach(c -> cartonMap.put(c.getCartonCode(), c));

        List<FreightQuoteEntity> generated = new ArrayList<>();
        for (CarrierRateCardEntity card : cards) {
            BigDecimal billableKg = computeBillableWeightForCarrier(boxes, cartonMap, plan, card.getDimDivisor());
            BigDecimal baseFreight = card.getBaseChargeInr()
                    .add(card.getPerKgRateInr().multiply(billableKg))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal fuel = baseFreight
                    .multiply(card.getFuelSurchargePct())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = baseFreight.add(fuel).setScale(2, RoundingMode.HALF_UP);

            FreightQuoteEntity quote = new FreightQuoteEntity();
            quote.setQuoteCode("FQ-" + QUOTE_SEQ.incrementAndGet());
            quote.setPlanId(plan.getId());
            quote.setRateCardId(card.getId());
            quote.setCarrierName(card.getCarrierName());
            quote.setServiceTier(card.getServiceTier());
            quote.setBillableWeightKg(billableKg);
            quote.setBaseFreightInr(baseFreight);
            quote.setFuelSurchargeInr(fuel);
            quote.setTotalFreightInr(total);
            quote.setEstimatedTransitDays(card.getTransitDays());
            quote.setStatus(QuoteStatus.QUOTED);
            quote.setCreatedAt(LocalDateTime.now());
            quoteRepo.save(quote);
            generated.add(quote);
        }

        generated.sort(Comparator.comparing(FreightQuoteEntity::getTotalFreightInr));
        coreService.recordAudit(actor, "FP_RATE_SHOPPED", "CartonizationPlan",
                String.valueOf(plan.getId()), "Generated " + generated.size() + " carrier quotes");
        return generated;
    }

    @Transactional
    public FreightQuoteEntity selectFreightQuote(Long quoteId, String actor) {
        FreightQuoteEntity chosen = quoteRepo.findById(quoteId)
                .orElseThrow(() -> new ResourceNotFoundException("Freight quote not found: " + quoteId));
        if (chosen.getStatus() == QuoteStatus.EXPIRED) {
            throw new ConflictException("Cannot select an expired freight quote");
        }

        List<FreightQuoteEntity> siblings = quoteRepo.findByPlanIdOrderByTotalFreightInrAsc(chosen.getPlanId());
        for (FreightQuoteEntity q : siblings) {
            q.setStatus(q.getId().equals(quoteId) ? QuoteStatus.SELECTED : QuoteStatus.QUOTED);
        }
        quoteRepo.saveAll(siblings);

        planRepo.findById(chosen.getPlanId()).ifPresent(plan -> {
            plan.setStatus(PlanStatus.RATE_LOCKED);
            planRepo.save(plan);
        });

        coreService.recordAudit(actor, "FP_QUOTE_SELECTED", "FreightQuote",
                String.valueOf(quoteId), chosen.getCarrierName() + " INR " + chosen.getTotalFreightInr());
        return chosen;
    }

    private BigDecimal computeBillableWeightForCarrier(
            List<CartonizationBoxEntity> boxes,
            Map<String, CartonDefinitionEntity> cartonMap,
            CartonizationPlanEntity plan,
            Integer carrierDimDivisor) {
        if (boxes.isEmpty()) {
            return plan.getBillableWeightKg();
        }
        int divisor = carrierDimDivisor != null && carrierDimDivisor > 0 ? carrierDimDivisor : 5000;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal dim = BigDecimal.ZERO;
        for (CartonizationBoxEntity box : boxes) {
            gross = gross.add(box.getGrossWeightKg());
            CartonDefinitionEntity carton = cartonMap.get(box.getCartonCode());
            if (carton != null) {
                double boxDim = cartonVolumeCm3(carton) / divisor;
                dim = dim.add(BigDecimal.valueOf(boxDim));
            } else {
                dim = dim.add(box.getDimWeightKg());
            }
        }
        return gross.max(dim).setScale(3, RoundingMode.HALF_UP);
    }

    private List<ExpandedUnit> expandAndSortUnits(List<PackItemSpec> items) {
        List<ExpandedUnit> expanded = new ArrayList<>();
        for (PackItemSpec spec : items) {
            double[] dims = sortedDims(
                    spec.lengthCm().doubleValue(),
                    spec.widthCm().doubleValue(),
                    spec.heightCm().doubleValue()
            );
            double vol = dims[0] * dims[1] * dims[2];
            double wt = spec.unitWeightKg().doubleValue();
            for (int i = 0; i < spec.quantity(); i++) {
                expanded.add(new ExpandedUnit(spec.sku().trim().toUpperCase(), dims[0], dims[1], dims[2], vol, wt));
            }
        }
        expanded.sort(Comparator.comparingDouble((ExpandedUnit u) -> u.volumeCm3).reversed());
        return expanded;
    }

    private CartonDefinitionEntity selectSmallestFittingCarton(
            ExpandedUnit unit,
            List<CartonDefinitionEntity> sortedCartons) {
        for (CartonDefinitionEntity c : sortedCartons) {
            if (unitFitsCartonOrientation(unit, c) && unit.weightKg <= c.getMaxPayloadKg().doubleValue()) {
                return c;
            }
        }
        return null;
    }

    private boolean unitFitsCartonOrientation(ExpandedUnit unit, CartonDefinitionEntity carton) {
        double[] cartonDims = sortedDims(
                carton.getInnerLengthCm().doubleValue(),
                carton.getInnerWidthCm().doubleValue(),
                carton.getInnerHeightCm().doubleValue()
        );
        return unit.dimSmall <= cartonDims[0]
                && unit.dimMed <= cartonDims[1]
                && unit.dimLarge <= cartonDims[2];
    }

    private double cartonVolumeCm3(CartonDefinitionEntity carton) {
        return carton.getInnerLengthCm().doubleValue()
                * carton.getInnerWidthCm().doubleValue()
                * carton.getInnerHeightCm().doubleValue();
    }

    private double[] sortedDims(double a, double b, double c) {
        double[] arr = {a, b, c};
        Arrays.sort(arr);
        return arr;
    }

    private record ExpandedUnit(
            String sku,
            double dimSmall,
            double dimMed,
            double dimLarge,
            double volumeCm3,
            double weightKg
    ) {}

    private class OpenBoxState {
        final CartonDefinitionEntity carton;
        final double usableVolumeCm3;
        final Map<String, Integer> skuCounts = new LinkedHashMap<>();
        double usedVolumeCm3 = 0.0;
        double payloadWeightKg = 0.0;
        int unitCount = 0;

        OpenBoxState(CartonDefinitionEntity carton) {
            this.carton = carton;
            this.usableVolumeCm3 = cartonVolumeCm3(carton) * PACKING_EFFICIENCY_FACTOR;
        }

        boolean canAccommodate(ExpandedUnit unit) {
            return unitFitsCartonOrientation(unit, carton)
                    && (usedVolumeCm3 + unit.volumeCm3) <= usableVolumeCm3
                    && (payloadWeightKg + unit.weightKg) <= carton.getMaxPayloadKg().doubleValue();
        }

        void addUnit(ExpandedUnit unit) {
            usedVolumeCm3 += unit.volumeCm3;
            payloadWeightKg += unit.weightKg;
            unitCount++;
            skuCounts.merge(unit.sku, 1, Integer::sum);
        }

        String summarizeItems() {
            List<String> parts = new ArrayList<>();
            skuCounts.forEach((sku, count) -> parts.add(sku + " x" + count));
            String joined = String.join(", ", parts);
            return joined.length() > 490 ? joined.substring(0, 490) + "..." : joined;
        }
    }
}

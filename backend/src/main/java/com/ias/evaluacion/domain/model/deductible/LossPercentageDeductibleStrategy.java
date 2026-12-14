package com.ias.evaluacion.domain.model.deductible;

/** Deducible = max(porcentaje × pérdida, mínimo), sin superar la pérdida. INCENDIO 10 %, DANOS_AGUA 10 %, HURTO 15 %. */
public final class LossPercentageDeductibleStrategy implements DeductibleStrategy {

    @Override
    public DeductibleMethod method() {
        return DeductibleMethod.PORCENTAJE_PERDIDA;
    }

    @Override
    public DeductibleQuote quote(DeductibleRequest request) {
        DeductibleCondition condition = request.condition();
        long deductible = condition.percentageWithMinimum(request.estimatedLoss());
        return DeductibleQuote.of(request.estimatedLoss(), deductible, null, condition.version());
    }
}

package com.ias.evaluacion.application.usecase;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.model.shared.PageResult;

public record PolicyClaims(Policy policy, PageResult<Claim> claims) {
}

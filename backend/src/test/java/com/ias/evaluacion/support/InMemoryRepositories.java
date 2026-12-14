package com.ias.evaluacion.support;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.deductible.DeductibleCondition;
import com.ias.evaluacion.domain.model.deductible.SeismicEventTotal;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.model.shared.PageResult;
import com.ias.evaluacion.domain.port.ClaimRepository;
import com.ias.evaluacion.domain.port.DeductibleConditionRepository;
import com.ias.evaluacion.domain.port.PolicyRepository;
import com.ias.evaluacion.domain.port.UnitOfWork;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Dobles en memoria de los puertos, para probar dominio y casos de uso sin Spring ni base de datos. */
public final class InMemoryRepositories {

    private InMemoryRepositories() {
    }

    public static final class Policies implements PolicyRepository {
        private final Map<String, Policy> byNumber;

        public Policies(List<Policy> policies) {
            this.byNumber = policies.stream().collect(Collectors.toMap(Policy::number, p -> p));
        }

        @Override
        public Optional<Policy> findByNumber(String number) {
            return Optional.ofNullable(byNumber.get(number));
        }

        @Override
        public Optional<Policy> findByNumberForUpdate(String number) {
            return findByNumber(number);
        }
    }

    public static final class Claims implements ClaimRepository {
        private final List<Claim> claims = new ArrayList<>();
        private final AtomicLong sequence = new AtomicLong(871);

        public List<Claim> all() {
            return List.copyOf(claims);
        }

        @Override
        public Optional<Claim> findSameDamage(UUID policyId, Coverage coverage, OffsetDateTime occurredAt, Reporter reporter) {
            return claims.stream()
                    .filter(c -> c.policyId().equals(policyId) && c.coverage() == coverage
                            && c.occurredAt().isEqual(occurredAt)
                            && c.reporter().documentType() == reporter.documentType()
                            && c.reporter().documentNumber().equals(reporter.documentNumber()))
                    .findFirst();
        }

        @Override
        public List<SeismicEventTotal> findSeismicEventTotals(UUID policyId, OffsetDateTime from, OffsetDateTime to) {
            Map<Instant, Long> totals = new TreeMap<>();
            Map<Instant, OffsetDateTime> starts = new TreeMap<>();
            claims.stream()
                    .filter(c -> c.policyId().equals(policyId) && c.seismicEventStart() != null)
                    .filter(c -> !c.seismicEventStart().isBefore(from) && !c.seismicEventStart().isAfter(to))
                    .forEach(c -> {
                        Instant key = c.seismicEventStart().toInstant();
                        totals.merge(key, c.deductible(), Long::sum);
                        starts.putIfAbsent(key, c.seismicEventStart());
                    });
            return totals.entrySet().stream()
                    .map(e -> new SeismicEventTotal(starts.get(e.getKey()), e.getValue()))
                    .toList();
        }

        @Override
        public long nextNumberSequence() {
            return sequence.incrementAndGet();
        }

        @Override
        public Claim save(Claim claim) {
            claims.add(claim);
            return claim;
        }

        @Override
        public PageResult<Claim> findByPolicy(UUID policyId, int page, int size) {
            List<Claim> ofPolicy = claims.stream()
                    .filter(c -> c.policyId().equals(policyId))
                    .sorted(Comparator.comparing(Claim::occurredAt).reversed())
                    .toList();
            List<Claim> content = ofPolicy.stream().skip((long) page * size).limit(size).toList();
            return new PageResult<>(content, page, size, ofPolicy.size());
        }
    }

    public static final class Conditions implements DeductibleConditionRepository {
        private final Map<Coverage, DeductibleCondition> byCoverage = new EnumMap<>(Coverage.class);

        public Conditions(List<DeductibleCondition> conditions) {
            conditions.forEach(this::put);
        }

        public void put(DeductibleCondition condition) {
            byCoverage.put(condition.coverage(), condition);
        }

        @Override
        public Optional<DeductibleCondition> findByCoverage(Coverage coverage) {
            return Optional.ofNullable(byCoverage.get(coverage));
        }
    }

    public static final class DirectUnitOfWork implements UnitOfWork {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            return work.get();
        }
    }
}

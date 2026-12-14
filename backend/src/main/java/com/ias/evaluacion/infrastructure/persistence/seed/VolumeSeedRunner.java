package com.ias.evaluacion.infrastructure.persistence.seed;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Comando de volumen (perfil {@code seed-volumen}): completa la carga de §4.1 hasta el volumen de producción
 * para medir rendimiento. 61.400 pólizas individuales (0,3 reclamaciones en promedio, máximo 8) y 38 de
 * copropiedad (900 a 11.400 reclamaciones; COP-2024-00011 = 11.380 y COP-2025-00004 = 7.012, de ellas 2.940
 * y 1.870 después del sismo). Inserta por lotes con JdbcTemplate; es idempotente (no repite si ya hay volumen).
 * Los datos son sintéticos y deterministas (semilla fija); el deducible se calcula con las condiciones iniciales.
 */
@Component
@Profile("seed-volumen")
@RequiredArgsConstructor
public class VolumeSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VolumeSeedRunner.class);

    private static final int TARGET_INDIVIDUAL = 61_400;
    private static final int TARGET_COPROPERTY = 38;
    private static final double INDIVIDUAL_CLAIMS_AVERAGE = 0.3;
    private static final int INDIVIDUAL_CLAIMS_MAX = 8;
    private static final int BATCH_SIZE = 1_000;
    private static final long MIN_DEDUCTIBLE = 1_000_000L;
    private static final Duration SEISMIC_WINDOW = Duration.ofHours(72);
    private static final OffsetDateTime HISTORY_START = OffsetDateTime.parse("2014-01-01T00:00:00-05:00");
    private static final OffsetDateTime INDIVIDUAL_HISTORY_START = OffsetDateTime.parse("2024-01-01T00:00:00-05:00");
    private static final OffsetDateTime EARTHQUAKE = OffsetDateTime.parse("2026-11-14T03:12:00-05:00");
    private static final OffsetDateTime REFERENCE_NOW = OffsetDateTime.parse("2026-11-19T10:00:00-05:00");
    private static final Map<String, int[]> KNOWN_COPROPERTY_CLAIMS = Map.of(
            "COP-2024-00011", new int[]{11_380, 2_940},
            "COP-2025-00004", new int[]{7_012, 1_870});
    private static final String[] CITIES = {"Bucaramanga", "Floridablanca", "Girón", "Piedecuesta"};

    private static final String INSERT_POLICY = """
            INSERT INTO poliza (id, numero, tipo, inmueble, ciudad, valor_asegurado, amparos, inicio_vigencia, fin_vigencia)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""";
    private static final String INSERT_CLAIM = """
            INSERT INTO reclamacion (id, numero, poliza_id, amparo, fecha_hora_ocurrencia, valor_estimado_perdida,
                deducible_aplicado, valor_neto_estimado, descripcion, estado, evento_sismico_inicio, version_condiciones,
                reportante_tipo_documento, reportante_numero_documento, reportante_nombre, reportante_telefono,
                asesor_id, registrada_en)
            VALUES (?, CONCAT('R-', ?, '-', LPAD(CAST(nextval('seq_numero_reclamacion') AS VARCHAR), 6, '0')),
                ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, 'seed-volumen', ?)""";

    private final JdbcTemplate jdbc;
    private final SplittableRandom random = new SplittableRandom(2026);
    private final List<Object[]> claimBatch = new ArrayList<>(BATCH_SIZE);
    private long insertedClaims;

    private record SeedPolicy(UUID id, long insuredValue) {
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer individuals = jdbc.queryForObject("SELECT COUNT(*) FROM poliza WHERE tipo = 'INDIVIDUAL'", Integer.class);
        if (individuals != null && individuals >= TARGET_INDIVIDUAL) {
            log.info("seed-volumen: el volumen ya está cargado ({} pólizas individuales); no se hace nada", individuals);
            return;
        }
        long startNanos = System.nanoTime();
        seedIndividualPolicies(TARGET_INDIVIDUAL - (individuals == null ? 0 : individuals));
        seedCopropertyPolicies();
        flushClaims();
        log.info("seed-volumen: {} reclamaciones insertadas en {} s", insertedClaims,
                Duration.ofNanos(System.nanoTime() - startNanos).toSeconds());
    }

    private void seedIndividualPolicies(int count) {
        List<SeedPolicy> policies = new ArrayList<>(count);
        List<Object[]> rows = new ArrayList<>(BATCH_SIZE);
        for (int i = 0; i < count; i++) {
            SeedPolicy policy = new SeedPolicy(UUID.randomUUID(), 150_000_000L + random.nextLong(600_000_000L));
            policies.add(policy);
            int year = 2025 + (i % 2);
            LocalDate start = LocalDate.of(year, 1 + random.nextInt(12), 1);
            rows.add(new Object[]{policy.id(), "HOG-%d-%05d".formatted(year, 10_000 + i), "INDIVIDUAL",
                    random.nextBoolean() ? "Apartamento" : "Casa", CITIES[random.nextInt(CITIES.length)],
                    policy.insuredValue(), "DANOS_AGUA,HURTO,INCENDIO,TERREMOTO", start, start.plusYears(1).minusDays(1)});
            if (rows.size() == BATCH_SIZE) {
                jdbc.batchUpdate(INSERT_POLICY, rows);
                rows.clear();
            }
        }
        if (!rows.isEmpty()) {
            jdbc.batchUpdate(INSERT_POLICY, rows);
        }
        log.info("seed-volumen: {} pólizas individuales insertadas", count);
        seedIndividualClaims(policies);
    }

    private void seedIndividualClaims(List<SeedPolicy> policies) {
        int[] claimsPerPolicy = new int[policies.size()];
        long total = Math.round(TARGET_INDIVIDUAL * INDIVIDUAL_CLAIMS_AVERAGE);
        for (long assigned = 0; assigned < total; ) {
            int index = random.nextInt(policies.size());
            if (claimsPerPolicy[index] < INDIVIDUAL_CLAIMS_MAX) {
                claimsPerPolicy[index]++;
                assigned++;
            }
        }
        long historyMinutes = ChronoUnit.MINUTES.between(INDIVIDUAL_HISTORY_START, REFERENCE_NOW);
        String[] coverages = {"INCENDIO", "DANOS_AGUA", "HURTO"};
        for (int p = 0; p < policies.size(); p++) {
            for (int c = 0; c < claimsPerPolicy[p]; c++) {
                OffsetDateTime occurredAt = INDIVIDUAL_HISTORY_START.plusMinutes(random.nextLong(historyMinutes));
                String coverage = coverages[random.nextInt(coverages.length)];
                long loss = 300_000L + random.nextLong(15_000_000L);
                long deductible = percentageDeductible(loss, "HURTO".equals(coverage) ? 15 : 10);
                addClaim(policies.get(p).id(), coverage, occurredAt, loss, deductible, null, "CERRADA",
                        "CC", String.valueOf(10_000_000L + random.nextLong(89_999_999L)));
            }
        }
    }

    private void seedCopropertyPolicies() {
        List<Map<String, Object>> existing = jdbc.queryForList(
                "SELECT id, numero, valor_asegurado FROM poliza WHERE tipo = 'COPROPIEDAD'");
        for (Map<String, Object> row : existing) {
            int[] known = KNOWN_COPROPERTY_CLAIMS.getOrDefault((String) row.get("numero"), randomCopropertyVolume());
            seedCopropertyClaims(new SeedPolicy((UUID) row.get("id"), ((Number) row.get("valor_asegurado")).longValue()),
                    known[0], known[1]);
        }
        List<Object[]> rows = new ArrayList<>();
        List<SeedPolicy> created = new ArrayList<>();
        for (int i = existing.size(); i < TARGET_COPROPERTY; i++) {
            SeedPolicy policy = new SeedPolicy(UUID.randomUUID(), 5_000_000_000L + random.nextLong(60_000_000_000L));
            created.add(policy);
            rows.add(new Object[]{policy.id(), "COP-2026-%05d".formatted(100 + i), "COPROPIEDAD",
                    "Conjunto residencial " + (i + 1), CITIES[random.nextInt(CITIES.length)], policy.insuredValue(),
                    "DANOS_AGUA,INCENDIO,TERREMOTO", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)});
        }
        jdbc.batchUpdate(INSERT_POLICY, rows);
        for (SeedPolicy policy : created) {
            int[] volume = randomCopropertyVolume();
            seedCopropertyClaims(policy, volume[0], volume[1]);
        }
        log.info("seed-volumen: {} pólizas de copropiedad con su histórico", TARGET_COPROPERTY);
    }

    private int[] randomCopropertyVolume() {
        int total = 900 + random.nextInt(10_501);
        return new int[]{total, total * (10 + random.nextInt(21)) / 100};
    }

    /** Histórico antes del sismo repartido desde 2014; después del sismo, TERREMOTO con deducible por evento. */
    private void seedCopropertyClaims(SeedPolicy policy, int total, int afterEarthquake) {
        String nit = "9%08d".formatted(random.nextInt(100_000_000)) + random.nextInt(10);
        int before = total - afterEarthquake;
        long beforeStep = Math.max(1, ChronoUnit.MINUTES.between(HISTORY_START, EARTHQUAKE) / Math.max(1, before));
        for (int i = 0; i < before; i++) {
            String coverage = random.nextBoolean() ? "INCENDIO" : "DANOS_AGUA";
            long loss = 500_000L + random.nextLong(20_000_000L);
            addClaim(policy.id(), coverage, HISTORY_START.plusMinutes(i * beforeStep), loss,
                    percentageDeductible(loss, 10), null, "CERRADA", "NIT", nit);
        }
        long afterStep = Math.max(1, ChronoUnit.MINUTES.between(EARTHQUAKE, REFERENCE_NOW) / Math.max(1, afterEarthquake));
        long eventDeductible = policy.insuredValue() * 2 / 100;
        OffsetDateTime eventStart = null;
        long consumed = 0;
        for (int i = 0; i < afterEarthquake; i++) {
            OffsetDateTime occurredAt = EARTHQUAKE.plusMinutes(i * afterStep);
            if (eventStart == null || !occurredAt.isBefore(eventStart.plus(SEISMIC_WINDOW))) {
                eventStart = occurredAt;
                consumed = 0;
            }
            long loss = 1_000_000L + random.nextLong(80_000_000L);
            long deductible = Math.min(loss, eventDeductible - consumed);
            consumed += deductible;
            addClaim(policy.id(), "TERREMOTO", occurredAt, loss, deductible, eventStart, "REGISTRADA", "NIT", nit);
        }
    }

    private static long percentageDeductible(long loss, int percentage) {
        return Math.min(loss, Math.max(Math.round(loss * percentage / 100.0), MIN_DEDUCTIBLE));
    }

    private void addClaim(UUID policyId, String coverage, OffsetDateTime occurredAt, long loss, long deductible,
                          OffsetDateTime seismicEventStart, String status, String documentType, String documentNumber) {
        claimBatch.add(new Object[]{UUID.randomUUID(), String.valueOf(occurredAt.getYear()), policyId, coverage,
                occurredAt, loss, deductible, loss - deductible, "Reclamación sintética de volumen.", status,
                seismicEventStart, documentType, documentNumber, "Reportante de prueba",
                "3" + "%09d".formatted(random.nextInt(1_000_000_000)), occurredAt.plusHours(2)});
        if (claimBatch.size() == BATCH_SIZE) {
            flushClaims();
        }
    }

    private void flushClaims() {
        if (claimBatch.isEmpty()) {
            return;
        }
        jdbc.batchUpdate(INSERT_CLAIM, claimBatch);
        insertedClaims += claimBatch.size();
        claimBatch.clear();
    }
}

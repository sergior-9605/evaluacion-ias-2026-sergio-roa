package com.ias.evaluacion.infrastructure.persistence.entity;

import com.ias.evaluacion.domain.model.policy.Coverage;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Guarda los amparos como texto separado por comas ("INCENDIO,TERREMOTO"). */
@Converter
public class CoverageSetConverter implements AttributeConverter<Set<Coverage>, String> {

    private static final String SEPARATOR = ",";

    @Override
    public String convertToDatabaseColumn(Set<Coverage> coverages) {
        return coverages.stream().sorted().map(Enum::name).collect(Collectors.joining(SEPARATOR));
    }

    @Override
    public Set<Coverage> convertToEntityAttribute(String value) {
        Set<Coverage> coverages = EnumSet.noneOf(Coverage.class);
        Arrays.stream(value.split(SEPARATOR))
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .map(Coverage::valueOf)
                .forEach(coverages::add);
        return coverages;
    }
}

package com.mariabekiarova.docsimilarity.config;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.service.ComparisonService;
import com.mariabekiarova.docsimilarity.service.DocumentAnalysisService;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.cfg.EnumFeature;

@Configuration(proxyBeanMethods = false)
public class EngineConfiguration {
    @Bean
    JsonMapperBuilderCustomizer strictIdentifiersAndText() {
        return builder -> builder.enable(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .withCoercionConfig(String.class, config -> config
                        .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
    }

    @Bean
    AnalysisLimits limits() {
        return AnalysisLimits.DEFAULT;
    }

    @Bean
    ComparisonService comparisons(AnalysisLimits limits) {
        return new ComparisonService(limits);
    }

    @Bean
    DocumentAnalysisService analyses(AnalysisLimits limits) {
        return new DocumentAnalysisService(limits);
    }
}

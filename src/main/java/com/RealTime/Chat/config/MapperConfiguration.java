package com.RealTime.Chat.config;

import org.apache.commons.collections4.CollectionUtils;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class MapperConfiguration {
    @Bean
    public ModelMapper modelMapper(final List<Converter<?, ?>> converters) {
        final ModelMapper mapper = new ModelMapper();
        if (CollectionUtils.isNotEmpty(converters)) {
            converters.forEach(mapper::addConverter);
        }
        return mapper;
    }
}

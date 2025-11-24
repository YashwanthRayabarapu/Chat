package com.RealTime.Chat.config;

import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.apache.commons.collections4.CollectionUtils;

import java.util.List;

@Configuration
public class MapperConfiguration {
    @Bean
    public ModelMapper modelMapper(List<Converter<?, ?>> converters) {
        ModelMapper mapper = new ModelMapper();
        if (CollectionUtils.isNotEmpty(converters)) {
            converters.forEach(mapper::addConverter);
        }
        return mapper;
    }
}

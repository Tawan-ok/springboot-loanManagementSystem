package com.example.loanManagementSystem.mapper;

import com.example.loanManagementSystem.dto.PaymentDto;
import com.example.loanManagementSystem.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface PaymentMapper {

    @Mapping(target = "loanId", expression = "java(payment.getLoan() != null ? payment.getLoan().getId() : null)")
    PaymentDto toDto(Payment payment);

    List<PaymentDto> toDtoList(List<Payment> payments);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "loan", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Payment toEntity(PaymentDto dto);
}
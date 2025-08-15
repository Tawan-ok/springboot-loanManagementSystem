package com.example.loanManagementSystem.mapper;

import com.example.loanManagementSystem.dto.CreateLoanRequest;
import com.example.loanManagementSystem.dto.LoanDto;
import com.example.loanManagementSystem.entity.Loan;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", 
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface LoanMapper {

    @Mapping(target = "userId", expression = "java(loan.getUser() != null ? loan.getUser().getId() : null)")
    @Mapping(target = "payments", ignore = true)
    LoanDto toDto(Loan loan);

    List<LoanDto> toDtoList(List<Loan> loans);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "monthlyPayment", ignore = true)
    @Mapping(target = "remainingBalance", ignore = true)
    @Mapping(target = "nextPaymentDate", ignore = true)
    @Mapping(target = "payments", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Loan toEntity(CreateLoanRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "payments", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDto(LoanDto dto, @MappingTarget Loan loan);
}
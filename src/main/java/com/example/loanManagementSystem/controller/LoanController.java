package com.example.loanManagementSystem.controller;

import com.example.loanManagementSystem.dto.CreateLoanRequest;
import com.example.loanManagementSystem.dto.LoanDto;
import com.example.loanManagementSystem.entity.Loan;
import com.example.loanManagementSystem.service.LoanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@Slf4j
public class LoanController {

    private final LoanService loanService;

    @PostMapping
    public ResponseEntity<LoanDto> createLoan(@Valid @RequestBody CreateLoanRequest request) {
        log.info("Creating loan for user ID: {}", request.getUserId());
        LoanDto createdLoan = loanService.createLoan(request);
        return new ResponseEntity<>(createdLoan, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanDto> getLoanById(@PathVariable Long id) {
        log.debug("Getting loan by ID: {}", id);
        LoanDto loan = loanService.getLoanById(id);
        return ResponseEntity.ok(loan);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<LoanDto>> getLoansByUserId(@PathVariable Long userId) {
        log.debug("Getting loans for user ID: {}", userId);
        List<LoanDto> loans = loanService.getLoansByUserId(userId);
        return ResponseEntity.ok(loans);
    }

    @GetMapping("/user/{userId}/page")
    public ResponseEntity<Page<LoanDto>> getLoansByUserIdWithPagination(
            @PathVariable Long userId, 
            Pageable pageable) {
        log.debug("Getting loans for user ID: {} with pagination", userId);
        Page<LoanDto> loans = loanService.getLoansByUserId(userId, pageable);
        return ResponseEntity.ok(loans);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<LoanDto>> getLoansByStatus(@PathVariable Loan.LoanStatus status) {
        log.debug("Getting loans by status: {}", status);
        List<LoanDto> loans = loanService.getLoansByStatus(status);
        return ResponseEntity.ok(loans);
    }

    @GetMapping
    public ResponseEntity<Page<LoanDto>> getAllLoans(Pageable pageable) {
        log.debug("Getting all loans with pagination");
        Page<LoanDto> loans = loanService.getAllLoans(pageable);
        return ResponseEntity.ok(loans);
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<LoanDto> approveLoan(@PathVariable Long id) {
        log.info("Approving loan with ID: {}", id);
        LoanDto approvedLoan = loanService.approveLoan(id);
        return ResponseEntity.ok(approvedLoan);
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<LoanDto> rejectLoan(@PathVariable Long id) {
        log.info("Rejecting loan with ID: {}", id);
        LoanDto rejectedLoan = loanService.rejectLoan(id);
        return ResponseEntity.ok(rejectedLoan);
    }

    @PutMapping("/{id}/activate")
    public ResponseEntity<LoanDto> activateLoan(@PathVariable Long id) {
        log.info("Activating loan with ID: {}", id);
        LoanDto activatedLoan = loanService.activateLoan(id);
        return ResponseEntity.ok(activatedLoan);
    }

    @GetMapping("/upcoming-payments")
    public ResponseEntity<List<LoanDto>> getLoansWithUpcomingPayments(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        log.debug("Getting loans with upcoming payments before: {}", date);
        List<LoanDto> loans = loanService.getLoansWithUpcomingPayments(date);
        return ResponseEntity.ok(loans);
    }

    @GetMapping("/user/{userId}/total-active-amount")
    public ResponseEntity<BigDecimal> getTotalActiveLoanAmount(@PathVariable Long userId) {
        log.debug("Getting total active loan amount for user ID: {}", userId);
        BigDecimal totalAmount = loanService.getTotalActiveLoanAmount(userId);
        return ResponseEntity.ok(totalAmount);
    }

    @GetMapping("/user/{userId}/active-count")
    public ResponseEntity<Long> getActiveLoanCount(@PathVariable Long userId) {
        log.debug("Getting active loan count for user ID: {}", userId);
        Long count = loanService.getActiveLoanCount(userId);
        return ResponseEntity.ok(count);
    }
}
package com.example.loanManagementSystem.controller;

import com.example.loanManagementSystem.dto.PaymentDto;
import com.example.loanManagementSystem.entity.Payment;
import com.example.loanManagementSystem.service.PaymentService;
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
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentDto> createPayment(@Valid @RequestBody PaymentDto paymentDto) {
        log.info("Creating payment for loan ID: {}", paymentDto.getLoanId());
        PaymentDto createdPayment = paymentService.createPayment(paymentDto);
        return new ResponseEntity<>(createdPayment, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentDto> getPaymentById(@PathVariable Long id) {
        log.debug("Getting payment by ID: {}", id);
        PaymentDto payment = paymentService.getPaymentById(id);
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/loan/{loanId}")
    public ResponseEntity<List<PaymentDto>> getPaymentsByLoanId(@PathVariable Long loanId) {
        log.debug("Getting payments for loan ID: {}", loanId);
        List<PaymentDto> payments = paymentService.getPaymentsByLoanId(loanId);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/loan/{loanId}/page")
    public ResponseEntity<Page<PaymentDto>> getPaymentsByLoanIdWithPagination(
            @PathVariable Long loanId, 
            Pageable pageable) {
        log.debug("Getting payments for loan ID: {} with pagination", loanId);
        Page<PaymentDto> payments = paymentService.getPaymentsByLoanId(loanId, pageable);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PaymentDto>> getPaymentsByUserId(@PathVariable Long userId) {
        log.debug("Getting payments for user ID: {}", userId);
        List<PaymentDto> payments = paymentService.getPaymentsByUserId(userId);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/user/{userId}/page")
    public ResponseEntity<Page<PaymentDto>> getPaymentsByUserIdWithPagination(
            @PathVariable Long userId, 
            Pageable pageable) {
        log.debug("Getting payments for user ID: {} with pagination", userId);
        Page<PaymentDto> payments = paymentService.getPaymentsByUserId(userId, pageable);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<PaymentDto>> getPaymentsByStatus(@PathVariable Payment.PaymentStatus status) {
        log.debug("Getting payments by status: {}", status);
        List<PaymentDto> payments = paymentService.getPaymentsByStatus(status);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/date-range")
    public ResponseEntity<List<PaymentDto>> getPaymentsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        log.debug("Getting payments between {} and {}", startDate, endDate);
        List<PaymentDto> payments = paymentService.getPaymentsByDateRange(startDate, endDate);
        return ResponseEntity.ok(payments);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<PaymentDto> updatePaymentStatus(
            @PathVariable Long id,
            @RequestParam Payment.PaymentStatus status) {
        log.info("Updating payment status for ID: {} to: {}", id, status);
        PaymentDto updatedPayment = paymentService.updatePaymentStatus(id, status);
        return ResponseEntity.ok(updatedPayment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long id) {
        log.info("Deleting payment with ID: {}", id);
        paymentService.deletePayment(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/loan/{loanId}/total-paid")
    public ResponseEntity<BigDecimal> getTotalPaidAmount(@PathVariable Long loanId) {
        log.debug("Getting total paid amount for loan ID: {}", loanId);
        BigDecimal totalPaid = paymentService.getTotalPaidAmount(loanId);
        return ResponseEntity.ok(totalPaid);
    }

    @GetMapping("/loan/{loanId}/completed-count")
    public ResponseEntity<Long> getCompletedPaymentCount(@PathVariable Long loanId) {
        log.debug("Getting completed payment count for loan ID: {}", loanId);
        Long count = paymentService.getCompletedPaymentCount(loanId);
        return ResponseEntity.ok(count);
    }

    @GetMapping("/loan/{loanId}/history")
    public ResponseEntity<List<PaymentDto>> getPaymentHistory(@PathVariable Long loanId) {
        log.debug("Getting payment history for loan ID: {}", loanId);
        List<PaymentDto> history = paymentService.getPaymentHistory(loanId);
        return ResponseEntity.ok(history);
    }
}
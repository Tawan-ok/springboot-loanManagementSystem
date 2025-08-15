package com.example.loanManagementSystem.service;

import com.example.loanManagementSystem.dto.PaymentDto;
import com.example.loanManagementSystem.entity.Loan;
import com.example.loanManagementSystem.entity.Payment;
import com.example.loanManagementSystem.exception.ResourceNotFoundException;
import com.example.loanManagementSystem.mapper.PaymentMapper;
import com.example.loanManagementSystem.repository.LoanRepository;
import com.example.loanManagementSystem.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final LoanRepository loanRepository;
    private final PaymentMapper paymentMapper;
    private final LoanService loanService;

    @Transactional
    public PaymentDto createPayment(PaymentDto paymentDto) {
        log.info("Creating payment for loan ID: {} with amount: {}", paymentDto.getLoanId(), paymentDto.getPaymentAmount());
        
        Loan loan = loanRepository.findById(paymentDto.getLoanId())
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + paymentDto.getLoanId()));
        
        if (loan.getStatus() != Loan.LoanStatus.ACTIVE) {
            throw new IllegalStateException("Cannot make payment for non-active loan. Current status: " + loan.getStatus());
        }
        
        Payment payment = paymentMapper.toEntity(paymentDto);
        payment.setLoan(loan);
        
        if (payment.getPaymentDate() == null) {
            payment.setPaymentDate(LocalDate.now());
        }
        
        if (payment.getPaymentType() == null) {
            payment.setPaymentType(Payment.PaymentType.REGULAR);
        }
        
        if (payment.getStatus() == null) {
            payment.setStatus(Payment.PaymentStatus.COMPLETED);
        }
        
        Payment savedPayment = paymentRepository.save(payment);
        
        if (savedPayment.getStatus() == Payment.PaymentStatus.COMPLETED) {
            loanService.updateLoanBalance(loan.getId(), savedPayment.getPaymentAmount());
        }
        
        log.info("Payment created successfully with ID: {}", savedPayment.getId());
        return paymentMapper.toDto(savedPayment);
    }

    public PaymentDto getPaymentById(Long id) {
        log.debug("Fetching payment by ID: {}", id);
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + id));
        return paymentMapper.toDto(payment);
    }

    public List<PaymentDto> getPaymentsByLoanId(Long loanId) {
        log.debug("Fetching payments for loan ID: {}", loanId);
        List<Payment> payments = paymentRepository.findByLoanId(loanId);
        return paymentMapper.toDtoList(payments);
    }

    public Page<PaymentDto> getPaymentsByLoanId(Long loanId, Pageable pageable) {
        log.debug("Fetching payments for loan ID: {} with pagination", loanId);
        Page<Payment> payments = paymentRepository.findByLoanId(loanId, pageable);
        return payments.map(paymentMapper::toDto);
    }

    public List<PaymentDto> getPaymentsByUserId(Long userId) {
        log.debug("Fetching payments for user ID: {}", userId);
        List<Payment> payments = paymentRepository.findByUserId(userId);
        return paymentMapper.toDtoList(payments);
    }

    public Page<PaymentDto> getPaymentsByUserId(Long userId, Pageable pageable) {
        log.debug("Fetching payments for user ID: {} with pagination", userId);
        Page<Payment> payments = paymentRepository.findByUserId(userId, pageable);
        return payments.map(paymentMapper::toDto);
    }

    public List<PaymentDto> getPaymentsByStatus(Payment.PaymentStatus status) {
        log.debug("Fetching payments by status: {}", status);
        List<Payment> payments = paymentRepository.findByStatus(status);
        return paymentMapper.toDtoList(payments);
    }

    public List<PaymentDto> getPaymentsByDateRange(LocalDate startDate, LocalDate endDate) {
        log.debug("Fetching payments between {} and {}", startDate, endDate);
        List<Payment> payments = paymentRepository.findByPaymentDateBetween(startDate, endDate);
        return paymentMapper.toDtoList(payments);
    }

    @Transactional
    public PaymentDto updatePaymentStatus(Long paymentId, Payment.PaymentStatus status) {
        log.info("Updating payment status for ID: {} to: {}", paymentId, status);
        
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + paymentId));
        
        Payment.PaymentStatus oldStatus = payment.getStatus();
        payment.setStatus(status);
        Payment savedPayment = paymentRepository.save(payment);
        
        if (oldStatus != Payment.PaymentStatus.COMPLETED && status == Payment.PaymentStatus.COMPLETED) {
            loanService.updateLoanBalance(payment.getLoan().getId(), payment.getPaymentAmount());
        } else if (oldStatus == Payment.PaymentStatus.COMPLETED && status != Payment.PaymentStatus.COMPLETED) {
            BigDecimal reverseAmount = payment.getPaymentAmount().negate();
            loanService.updateLoanBalance(payment.getLoan().getId(), reverseAmount);
        }
        
        log.info("Payment status updated successfully for ID: {}", paymentId);
        return paymentMapper.toDto(savedPayment);
    }

    @Transactional
    public void deletePayment(Long paymentId) {
        log.info("Deleting payment with ID: {}", paymentId);
        
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with ID: " + paymentId));
        
        if (payment.getStatus() == Payment.PaymentStatus.COMPLETED) {
            BigDecimal reverseAmount = payment.getPaymentAmount().negate();
            loanService.updateLoanBalance(payment.getLoan().getId(), reverseAmount);
        }
        
        paymentRepository.delete(payment);
        log.info("Payment deleted successfully with ID: {}", paymentId);
    }

    public BigDecimal getTotalPaidAmount(Long loanId) {
        log.debug("Calculating total paid amount for loan ID: {}", loanId);
        BigDecimal total = paymentRepository.getTotalPaidAmountByLoan(loanId);
        return total != null ? total : BigDecimal.ZERO;
    }

    public Long getCompletedPaymentCount(Long loanId) {
        log.debug("Getting completed payment count for loan ID: {}", loanId);
        return paymentRepository.countCompletedPaymentsByLoan(loanId);
    }

    public List<PaymentDto> getPaymentHistory(Long loanId) {
        log.debug("Fetching payment history for loan ID: {}", loanId);
        List<Payment> payments = paymentRepository.findByLoanIdOrderByPaymentDateDesc(loanId);
        return paymentMapper.toDtoList(payments);
    }
}
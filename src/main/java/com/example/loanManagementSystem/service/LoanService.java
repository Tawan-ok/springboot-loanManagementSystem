package com.example.loanManagementSystem.service;

import com.example.loanManagementSystem.dto.CreateLoanRequest;
import com.example.loanManagementSystem.dto.LoanDto;
import com.example.loanManagementSystem.entity.Loan;
import com.example.loanManagementSystem.entity.User;
import com.example.loanManagementSystem.exception.ResourceNotFoundException;
import com.example.loanManagementSystem.mapper.LoanMapper;
import com.example.loanManagementSystem.repository.LoanRepository;
import com.example.loanManagementSystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class LoanService {

    private final LoanRepository loanRepository;
    private final UserRepository userRepository;
    private final LoanMapper loanMapper;

    @Transactional
    public LoanDto createLoan(CreateLoanRequest request) {
        log.info("Creating loan for user ID: {} with amount: {}", request.getUserId(), request.getLoanAmount());
        
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + request.getUserId()));
        
        Loan loan = loanMapper.toEntity(request);
        loan.setUser(user);
        loan.setStatus(Loan.LoanStatus.PENDING);
        loan.setRemainingBalance(request.getLoanAmount());
        
        BigDecimal monthlyPayment = calculateMonthlyPayment(
                request.getLoanAmount(), 
                request.getInterestRate(), 
                request.getLoanTermMonths()
        );
        loan.setMonthlyPayment(monthlyPayment);
        
        Loan savedLoan = loanRepository.save(loan);
        log.info("Loan created successfully with ID: {}", savedLoan.getId());
        
        return loanMapper.toDto(savedLoan);
    }

    public LoanDto getLoanById(Long id) {
        log.debug("Fetching loan by ID: {}", id);
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + id));
        return loanMapper.toDto(loan);
    }

    public List<LoanDto> getLoansByUserId(Long userId) {
        log.debug("Fetching loans for user ID: {}", userId);
        List<Loan> loans = loanRepository.findByUserId(userId);
        return loanMapper.toDtoList(loans);
    }

    public Page<LoanDto> getLoansByUserId(Long userId, Pageable pageable) {
        log.debug("Fetching loans for user ID: {} with pagination", userId);
        Page<Loan> loans = loanRepository.findByUserId(userId, pageable);
        return loans.map(loanMapper::toDto);
    }

    public List<LoanDto> getLoansByStatus(Loan.LoanStatus status) {
        log.debug("Fetching loans by status: {}", status);
        List<Loan> loans = loanRepository.findByStatus(status);
        return loanMapper.toDtoList(loans);
    }

    public Page<LoanDto> getAllLoans(Pageable pageable) {
        log.debug("Fetching all loans with pagination");
        Page<Loan> loans = loanRepository.findAll(pageable);
        return loans.map(loanMapper::toDto);
    }

    @Transactional
    public LoanDto approveLoan(Long loanId) {
        log.info("Approving loan with ID: {}", loanId);
        
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + loanId));
        
        if (loan.getStatus() != Loan.LoanStatus.PENDING) {
            throw new IllegalStateException("Loan is not in pending status. Current status: " + loan.getStatus());
        }
        
        loan.setStatus(Loan.LoanStatus.APPROVED);
        Loan savedLoan = loanRepository.save(loan);
        
        log.info("Loan approved successfully with ID: {}", loanId);
        return loanMapper.toDto(savedLoan);
    }

    @Transactional
    public LoanDto rejectLoan(Long loanId) {
        log.info("Rejecting loan with ID: {}", loanId);
        
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + loanId));
        
        if (loan.getStatus() != Loan.LoanStatus.PENDING) {
            throw new IllegalStateException("Loan is not in pending status. Current status: " + loan.getStatus());
        }
        
        loan.setStatus(Loan.LoanStatus.REJECTED);
        Loan savedLoan = loanRepository.save(loan);
        
        log.info("Loan rejected successfully with ID: {}", loanId);
        return loanMapper.toDto(savedLoan);
    }

    @Transactional
    public LoanDto activateLoan(Long loanId) {
        log.info("Activating loan with ID: {}", loanId);
        
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + loanId));
        
        if (loan.getStatus() != Loan.LoanStatus.APPROVED) {
            throw new IllegalStateException("Loan must be approved before activation. Current status: " + loan.getStatus());
        }
        
        loan.setStatus(Loan.LoanStatus.ACTIVE);
        loan.setNextPaymentDate(LocalDate.now().plusMonths(1));
        
        Loan savedLoan = loanRepository.save(loan);
        
        log.info("Loan activated successfully with ID: {}", loanId);
        return loanMapper.toDto(savedLoan);
    }

    @Transactional
    public LoanDto updateLoanBalance(Long loanId, BigDecimal paymentAmount) {
        log.info("Updating loan balance for loan ID: {} with payment: {}", loanId, paymentAmount);
        
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + loanId));
        
        if (loan.getStatus() != Loan.LoanStatus.ACTIVE) {
            throw new IllegalStateException("Can only update balance for active loans. Current status: " + loan.getStatus());
        }
        
        BigDecimal newBalance = loan.getRemainingBalance().subtract(paymentAmount);
        
        if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
            loan.setRemainingBalance(BigDecimal.ZERO);
            loan.setStatus(Loan.LoanStatus.COMPLETED);
            loan.setNextPaymentDate(null);
            log.info("Loan completed with ID: {}", loanId);
        } else {
            loan.setRemainingBalance(newBalance);
            loan.setNextPaymentDate(loan.getNextPaymentDate().plusMonths(1));
        }
        
        Loan savedLoan = loanRepository.save(loan);
        return loanMapper.toDto(savedLoan);
    }

    public List<LoanDto> getLoansWithUpcomingPayments(LocalDate date) {
        log.debug("Fetching loans with upcoming payments before: {}", date);
        List<Loan> loans = loanRepository.findLoansWithUpcomingPayments(date);
        return loanMapper.toDtoList(loans);
    }

    public BigDecimal getTotalActiveLoanAmount(Long userId) {
        log.debug("Calculating total active loan amount for user ID: {}", userId);
        BigDecimal total = loanRepository.getTotalActiveLoanAmountByUser(userId);
        return total != null ? total : BigDecimal.ZERO;
    }

    public Long getActiveLoanCount(Long userId) {
        log.debug("Getting active loan count for user ID: {}", userId);
        return loanRepository.countActiveLoansByUser(userId);
    }

    private BigDecimal calculateMonthlyPayment(BigDecimal loanAmount, BigDecimal annualRate, Integer termMonths) {
        BigDecimal monthlyRate = annualRate.divide(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
        
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            return loanAmount.divide(BigDecimal.valueOf(termMonths), 2, RoundingMode.HALF_UP);
        }
        
        BigDecimal onePlusRate = BigDecimal.ONE.add(monthlyRate);
        BigDecimal factor = onePlusRate.pow(termMonths);
        
        BigDecimal numerator = loanAmount.multiply(monthlyRate).multiply(factor);
        BigDecimal denominator = factor.subtract(BigDecimal.ONE);
        
        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }
}
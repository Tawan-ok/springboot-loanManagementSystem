package com.example.loanManagementSystem.repository;

import com.example.loanManagementSystem.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByLoanId(Long loanId);

    Page<Payment> findByLoanId(Long loanId, Pageable pageable);

    List<Payment> findByStatus(Payment.PaymentStatus status);

    @Query("SELECT p FROM Payment p WHERE p.loan.user.id = :userId")
    List<Payment> findByUserId(@Param("userId") Long userId);

    @Query("SELECT p FROM Payment p WHERE p.loan.user.id = :userId")
    Page<Payment> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT p FROM Payment p WHERE p.paymentDate BETWEEN :startDate AND :endDate")
    List<Payment> findByPaymentDateBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT SUM(p.paymentAmount) FROM Payment p WHERE p.loan.id = :loanId AND p.status = 'COMPLETED'")
    BigDecimal getTotalPaidAmountByLoan(@Param("loanId") Long loanId);

    @Query("SELECT p FROM Payment p WHERE p.loan.id = :loanId ORDER BY p.paymentDate DESC")
    List<Payment> findByLoanIdOrderByPaymentDateDesc(@Param("loanId") Long loanId);

    @Query("SELECT COUNT(p) FROM Payment p WHERE p.loan.id = :loanId AND p.status = 'COMPLETED'")
    Long countCompletedPaymentsByLoan(@Param("loanId") Long loanId);
}
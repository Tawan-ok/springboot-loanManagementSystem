package com.example.loanManagementSystem.repository;

import com.example.loanManagementSystem.entity.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByUserId(Long userId);

    Page<Loan> findByUserId(Long userId, Pageable pageable);

    List<Loan> findByStatus(Loan.LoanStatus status);

    Page<Loan> findByStatus(Loan.LoanStatus status, Pageable pageable);

    @Query("SELECT l FROM Loan l LEFT JOIN FETCH l.payments WHERE l.id = :id")
    Optional<Loan> findByIdWithPayments(@Param("id") Long id);

    @Query("SELECT l FROM Loan l WHERE l.nextPaymentDate <= :date AND l.status = 'ACTIVE'")
    List<Loan> findLoansWithUpcomingPayments(@Param("date") LocalDate date);

    @Query("SELECT l FROM Loan l WHERE l.user.id = :userId AND l.status IN :statuses")
    List<Loan> findByUserIdAndStatusIn(@Param("userId") Long userId, @Param("statuses") List<Loan.LoanStatus> statuses);

    @Query("SELECT SUM(l.loanAmount) FROM Loan l WHERE l.user.id = :userId AND l.status = 'ACTIVE'")
    BigDecimal getTotalActiveLoanAmountByUser(@Param("userId") Long userId);

    @Query("SELECT COUNT(l) FROM Loan l WHERE l.user.id = :userId AND l.status = 'ACTIVE'")
    Long countActiveLoansByUser(@Param("userId") Long userId);
}
package com.example.loanManagementSystem.service

import com.example.loanManagementSystem.dto.CreateLoanRequest
import com.example.loanManagementSystem.dto.LoanDto
import com.example.loanManagementSystem.entity.Loan
import com.example.loanManagementSystem.entity.User
import com.example.loanManagementSystem.exception.ResourceNotFoundException
import com.example.loanManagementSystem.mapper.LoanMapper
import com.example.loanManagementSystem.repository.LoanRepository
import com.example.loanManagementSystem.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDate
import java.time.LocalDateTime

class LoanServiceSpec extends Specification {

    LoanRepository loanRepository = Mock()
    UserRepository userRepository = Mock()
    LoanMapper loanMapper = Mock()

    @Subject
    LoanService loanService = new LoanService(loanRepository, userRepository, loanMapper)

    User testUser
    Loan testLoan
    LoanDto testLoanDto
    CreateLoanRequest createLoanRequest

    def setup() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .build()

        testLoan = Loan.builder()
                .id(1L)
                .user(testUser)
                .loanAmount(new BigDecimal("10000.00"))
                .interestRate(new BigDecimal("5.50"))
                .loanTermMonths(24)
                .status(Loan.LoanStatus.PENDING)
                .purpose("Home renovation")
                .remainingBalance(new BigDecimal("10000.00"))
                .monthlyPayment(new BigDecimal("450.00"))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build()

        testLoanDto = LoanDto.builder()
                .id(1L)
                .userId(1L)
                .loanAmount(new BigDecimal("10000.00"))
                .interestRate(new BigDecimal("5.50"))
                .loanTermMonths(24)
                .status(Loan.LoanStatus.PENDING)
                .purpose("Home renovation")
                .remainingBalance(new BigDecimal("10000.00"))
                .monthlyPayment(new BigDecimal("450.00"))
                .build()

        createLoanRequest = CreateLoanRequest.builder()
                .userId(1L)
                .loanAmount(new BigDecimal("10000.00"))
                .interestRate(new BigDecimal("5.50"))
                .loanTermMonths(24)
                .purpose("Home renovation")
                .build()
    }

    def "createLoan should create loan successfully"() {
        given:
        userRepository.findById(1L) >> Optional.of(testUser)
        loanMapper.toEntity(createLoanRequest) >> testLoan
        loanRepository.save(_) >> testLoan
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.createLoan(createLoanRequest)

        then:
        result != null
        result.loanAmount == new BigDecimal("10000.00")
        result.status == Loan.LoanStatus.PENDING

        1 * userRepository.findById(1L)
        1 * loanRepository.save(_)
    }

    def "createLoan should throw exception when user not found"() {
        given:
        userRepository.findById(1L) >> Optional.empty()

        when:
        loanService.createLoan(createLoanRequest)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("User not found with ID: 1")

        0 * loanRepository.save(_)
    }

    def "getLoanById should return loan when found"() {
        given:
        loanRepository.findById(1L) >> Optional.of(testLoan)
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.getLoanById(1L)

        then:
        result != null
        result.id == 1L
        result.loanAmount == new BigDecimal("10000.00")
    }

    def "getLoanById should throw exception when loan not found"() {
        given:
        loanRepository.findById(1L) >> Optional.empty()

        when:
        loanService.getLoanById(1L)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("Loan not found with ID: 1")
    }

    def "getLoansByUserId should return list of loans"() {
        given:
        List<Loan> loans = [testLoan]
        List<LoanDto> loanDtos = [testLoanDto]

        loanRepository.findByUserId(1L) >> loans
        loanMapper.toDtoList(loans) >> loanDtos

        when:
        List<LoanDto> result = loanService.getLoansByUserId(1L)

        then:
        result.size() == 1
        result[0].userId == 1L
    }

    def "getLoansByUserId with pagination should return page of loans"() {
        given:
        Pageable pageable = PageRequest.of(0, 10)
        Page<Loan> loanPage = new PageImpl<>([testLoan])

        loanRepository.findByUserId(1L, pageable) >> loanPage
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        Page<LoanDto> result = loanService.getLoansByUserId(1L, pageable)

        then:
        result.content.size() == 1
        result.content[0].userId == 1L
    }

    def "getLoansByStatus should return loans with specified status"() {
        given:
        List<Loan> loans = [testLoan]
        List<LoanDto> loanDtos = [testLoanDto]

        loanRepository.findByStatus(Loan.LoanStatus.PENDING) >> loans
        loanMapper.toDtoList(loans) >> loanDtos

        when:
        List<LoanDto> result = loanService.getLoansByStatus(Loan.LoanStatus.PENDING)

        then:
        result.size() == 1
        result[0].status == Loan.LoanStatus.PENDING
    }

    def "getAllLoans should return page of loans"() {
        given:
        Pageable pageable = PageRequest.of(0, 10)
        Page<Loan> loanPage = new PageImpl<>([testLoan])

        loanRepository.findAll(pageable) >> loanPage
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        Page<LoanDto> result = loanService.getAllLoans(pageable)

        then:
        result.content.size() == 1
        result.content[0].id == 1L
    }

    def "approveLoan should approve pending loan successfully"() {
        given:
        loanRepository.findById(1L) >> Optional.of(testLoan)
        loanRepository.save(testLoan) >> testLoan
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.approveLoan(1L)

        then:
        result != null
        testLoan.status == Loan.LoanStatus.APPROVED

        1 * loanRepository.save(testLoan)
    }

    def "approveLoan should throw exception when loan is not pending"() {
        given:
        testLoan.status = Loan.LoanStatus.APPROVED
        loanRepository.findById(1L) >> Optional.of(testLoan)

        when:
        loanService.approveLoan(1L)

        then:
        IllegalStateException ex = thrown()
        ex.message.contains("Loan is not in pending status")

        0 * loanRepository.save(_)
    }

    def "rejectLoan should reject pending loan successfully"() {
        given:
        loanRepository.findById(1L) >> Optional.of(testLoan)
        loanRepository.save(testLoan) >> testLoan
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.rejectLoan(1L)

        then:
        result != null
        testLoan.status == Loan.LoanStatus.REJECTED

        1 * loanRepository.save(testLoan)
    }

    def "activateLoan should activate approved loan successfully"() {
        given:
        testLoan.status = Loan.LoanStatus.APPROVED
        loanRepository.findById(1L) >> Optional.of(testLoan)
        loanRepository.save(testLoan) >> testLoan
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.activateLoan(1L)

        then:
        result != null
        testLoan.status == Loan.LoanStatus.ACTIVE
        testLoan.nextPaymentDate != null

        1 * loanRepository.save(testLoan)
    }

    def "activateLoan should throw exception when loan is not approved"() {
        given:
        loanRepository.findById(1L) >> Optional.of(testLoan)

        when:
        loanService.activateLoan(1L)

        then:
        IllegalStateException ex = thrown()
        ex.message.contains("Loan must be approved before activation")

        0 * loanRepository.save(_)
    }

    def "updateLoanBalance should update balance and next payment date"() {
        given:
        testLoan.status = Loan.LoanStatus.ACTIVE
        testLoan.nextPaymentDate = LocalDate.now().plusMonths(1)
        BigDecimal paymentAmount = new BigDecimal("450.00")

        loanRepository.findById(1L) >> Optional.of(testLoan)
        loanRepository.save(testLoan) >> testLoan
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.updateLoanBalance(1L, paymentAmount)

        then:
        result != null
        testLoan.remainingBalance == new BigDecimal("9550.00")
        testLoan.status == Loan.LoanStatus.ACTIVE

        1 * loanRepository.save(testLoan)
    }

    def "updateLoanBalance should complete loan when balance reaches zero"() {
        given:
        testLoan.status = Loan.LoanStatus.ACTIVE
        testLoan.remainingBalance = new BigDecimal("450.00")
        BigDecimal paymentAmount = new BigDecimal("450.00")

        loanRepository.findById(1L) >> Optional.of(testLoan)
        loanRepository.save(testLoan) >> testLoan
        loanMapper.toDto(testLoan) >> testLoanDto

        when:
        LoanDto result = loanService.updateLoanBalance(1L, paymentAmount)

        then:
        result != null
        testLoan.remainingBalance == BigDecimal.ZERO
        testLoan.status == Loan.LoanStatus.COMPLETED
        testLoan.nextPaymentDate == null

        1 * loanRepository.save(testLoan)
    }

    def "updateLoanBalance should throw exception when loan is not active"() {
        given:
        BigDecimal paymentAmount = new BigDecimal("450.00")
        loanRepository.findById(1L) >> Optional.of(testLoan)

        when:
        loanService.updateLoanBalance(1L, paymentAmount)

        then:
        IllegalStateException ex = thrown()
        ex.message.contains("Can only update balance for active loans")

        0 * loanRepository.save(_)
    }

    def "getLoansWithUpcomingPayments should return loans with upcoming payments"() {
        given:
        LocalDate date = LocalDate.now().plusDays(7)
        List<Loan> loans = [testLoan]
        List<LoanDto> loanDtos = [testLoanDto]

        loanRepository.findLoansWithUpcomingPayments(date) >> loans
        loanMapper.toDtoList(loans) >> loanDtos

        when:
        List<LoanDto> result = loanService.getLoansWithUpcomingPayments(date)

        then:
        result.size() == 1

        1 * loanRepository.findLoansWithUpcomingPayments(date)
    }

    def "getTotalActiveLoanAmount should return total amount"() {
        given:
        BigDecimal totalAmount = new BigDecimal("25000.00")
        loanRepository.getTotalActiveLoanAmountByUser(1L) >> totalAmount

        when:
        BigDecimal result = loanService.getTotalActiveLoanAmount(1L)

        then:
        result == totalAmount
    }

    def "getTotalActiveLoanAmount should return zero when no amount found"() {
        given:
        loanRepository.getTotalActiveLoanAmountByUser(1L) >> null

        when:
        BigDecimal result = loanService.getTotalActiveLoanAmount(1L)

        then:
        result == BigDecimal.ZERO
    }

    def "getActiveLoanCount should return count of active loans"() {
        given:
        loanRepository.countActiveLoansByUser(1L) >> 3L

        when:
        Long result = loanService.getActiveLoanCount(1L)

        then:
        result == 3L
    }
}
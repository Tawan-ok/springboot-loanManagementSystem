package com.example.loanManagementSystem.service

import com.example.loanManagementSystem.dto.PaymentDto
import com.example.loanManagementSystem.entity.Loan
import com.example.loanManagementSystem.entity.Payment
import com.example.loanManagementSystem.entity.User
import com.example.loanManagementSystem.exception.ResourceNotFoundException
import com.example.loanManagementSystem.mapper.PaymentMapper
import com.example.loanManagementSystem.repository.LoanRepository
import com.example.loanManagementSystem.repository.PaymentRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDate
import java.time.LocalDateTime

class PaymentServiceSpec extends Specification {

    PaymentRepository paymentRepository = Mock()
    LoanRepository loanRepository = Mock()
    PaymentMapper paymentMapper = Mock()
    LoanService loanService = Mock()

    @Subject
    PaymentService paymentService = new PaymentService(paymentRepository, loanRepository, paymentMapper, loanService)

    User testUser
    Loan testLoan
    Payment testPayment
    PaymentDto testPaymentDto

    def setup() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .build()

        testLoan = Loan.builder()
                .id(1L)
                .user(testUser)
                .loanAmount(new BigDecimal("10000.00"))
                .status(Loan.LoanStatus.ACTIVE)
                .remainingBalance(new BigDecimal("9500.00"))
                .build()

        testPayment = Payment.builder()
                .id(1L)
                .loan(testLoan)
                .paymentAmount(new BigDecimal("500.00"))
                .paymentDate(LocalDate.now())
                .paymentType(Payment.PaymentType.REGULAR)
                .status(Payment.PaymentStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build()

        testPaymentDto = PaymentDto.builder()
                .id(1L)
                .loanId(1L)
                .paymentAmount(new BigDecimal("500.00"))
                .paymentDate(LocalDate.now())
                .paymentType(Payment.PaymentType.REGULAR)
                .status(Payment.PaymentStatus.COMPLETED)
                .build()
    }

    def "createPayment should create payment successfully"() {
        given:
        PaymentDto inputDto = PaymentDto.builder()
                .loanId(1L)
                .paymentAmount(new BigDecimal("500.00"))
                .build()

        loanRepository.findById(1L) >> Optional.of(testLoan)
        paymentMapper.toEntity(inputDto) >> testPayment
        paymentRepository.save(_) >> testPayment
        paymentMapper.toDto(testPayment) >> testPaymentDto

        when:
        PaymentDto result = paymentService.createPayment(inputDto)

        then:
        result != null
        result.paymentAmount == new BigDecimal("500.00")
        result.status == Payment.PaymentStatus.COMPLETED

        1 * loanRepository.findById(1L)
        1 * paymentRepository.save(_)
        1 * loanService.updateLoanBalance(1L, new BigDecimal("500.00"))
    }

    def "createPayment should throw exception when loan not found"() {
        given:
        PaymentDto inputDto = PaymentDto.builder()
                .loanId(1L)
                .paymentAmount(new BigDecimal("500.00"))
                .build()

        loanRepository.findById(1L) >> Optional.empty()

        when:
        paymentService.createPayment(inputDto)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("Loan not found with ID: 1")

        0 * paymentRepository.save(_)
    }

    def "createPayment should throw exception when loan is not active"() {
        given:
        testLoan.status = Loan.LoanStatus.PENDING
        PaymentDto inputDto = PaymentDto.builder()
                .loanId(1L)
                .paymentAmount(new BigDecimal("500.00"))
                .build()

        loanRepository.findById(1L) >> Optional.of(testLoan)

        when:
        paymentService.createPayment(inputDto)

        then:
        IllegalStateException ex = thrown()
        ex.message.contains("Cannot make payment for non-active loan")

        0 * paymentRepository.save(_)
    }

    def "getPaymentById should return payment when found"() {
        given:
        paymentRepository.findById(1L) >> Optional.of(testPayment)
        paymentMapper.toDto(testPayment) >> testPaymentDto

        when:
        PaymentDto result = paymentService.getPaymentById(1L)

        then:
        result != null
        result.id == 1L
        result.paymentAmount == new BigDecimal("500.00")
    }

    def "getPaymentById should throw exception when payment not found"() {
        given:
        paymentRepository.findById(1L) >> Optional.empty()

        when:
        paymentService.getPaymentById(1L)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("Payment not found with ID: 1")
    }

    def "getPaymentsByLoanId should return list of payments"() {
        given:
        List<Payment> payments = [testPayment]
        List<PaymentDto> paymentDtos = [testPaymentDto]

        paymentRepository.findByLoanId(1L) >> payments
        paymentMapper.toDtoList(payments) >> paymentDtos

        when:
        List<PaymentDto> result = paymentService.getPaymentsByLoanId(1L)

        then:
        result.size() == 1
        result[0].loanId == 1L
    }

    def "getPaymentsByLoanId with pagination should return page of payments"() {
        given:
        Pageable pageable = PageRequest.of(0, 10)
        Page<Payment> paymentPage = new PageImpl<>([testPayment])

        paymentRepository.findByLoanId(1L, pageable) >> paymentPage
        paymentMapper.toDto(testPayment) >> testPaymentDto

        when:
        Page<PaymentDto> result = paymentService.getPaymentsByLoanId(1L, pageable)

        then:
        result.content.size() == 1
        result.content[0].loanId == 1L
    }

    def "getPaymentsByUserId should return list of payments"() {
        given:
        List<Payment> payments = [testPayment]
        List<PaymentDto> paymentDtos = [testPaymentDto]

        paymentRepository.findByUserId(1L) >> payments
        paymentMapper.toDtoList(payments) >> paymentDtos

        when:
        List<PaymentDto> result = paymentService.getPaymentsByUserId(1L)

        then:
        result.size() == 1
        result[0].loanId == 1L
    }

    def "getPaymentsByStatus should return payments with specified status"() {
        given:
        List<Payment> payments = [testPayment]
        List<PaymentDto> paymentDtos = [testPaymentDto]

        paymentRepository.findByStatus(Payment.PaymentStatus.COMPLETED) >> payments
        paymentMapper.toDtoList(payments) >> paymentDtos

        when:
        List<PaymentDto> result = paymentService.getPaymentsByStatus(Payment.PaymentStatus.COMPLETED)

        then:
        result.size() == 1
        result[0].status == Payment.PaymentStatus.COMPLETED
    }

    def "getPaymentsByDateRange should return payments in date range"() {
        given:
        LocalDate startDate = LocalDate.now().minusDays(7)
        LocalDate endDate = LocalDate.now()
        List<Payment> payments = [testPayment]
        List<PaymentDto> paymentDtos = [testPaymentDto]

        paymentRepository.findByPaymentDateBetween(startDate, endDate) >> payments
        paymentMapper.toDtoList(payments) >> paymentDtos

        when:
        List<PaymentDto> result = paymentService.getPaymentsByDateRange(startDate, endDate)

        then:
        result.size() == 1

        1 * paymentRepository.findByPaymentDateBetween(startDate, endDate)
    }

    def "updatePaymentStatus should update status successfully"() {
        given:
        paymentRepository.findById(1L) >> Optional.of(testPayment)
        paymentRepository.save(testPayment) >> testPayment
        paymentMapper.toDto(testPayment) >> testPaymentDto

        when:
        PaymentDto result = paymentService.updatePaymentStatus(1L, Payment.PaymentStatus.PENDING)

        then:
        result != null
        testPayment.status == Payment.PaymentStatus.PENDING

        1 * paymentRepository.save(testPayment)
    }

    def "updatePaymentStatus from pending to completed should update loan balance"() {
        given:
        testPayment.status = Payment.PaymentStatus.PENDING
        paymentRepository.findById(1L) >> Optional.of(testPayment)
        paymentRepository.save(testPayment) >> testPayment
        paymentMapper.toDto(testPayment) >> testPaymentDto

        when:
        PaymentDto result = paymentService.updatePaymentStatus(1L, Payment.PaymentStatus.COMPLETED)

        then:
        result != null
        testPayment.status == Payment.PaymentStatus.COMPLETED

        1 * loanService.updateLoanBalance(1L, new BigDecimal("500.00"))
    }

    def "deletePayment should delete payment and reverse loan balance"() {
        given:
        paymentRepository.findById(1L) >> Optional.of(testPayment)

        when:
        paymentService.deletePayment(1L)

        then:
        1 * loanService.updateLoanBalance(1L, new BigDecimal("-500.00"))
        1 * paymentRepository.delete(testPayment)
    }

    def "deletePayment should not update loan balance for non-completed payments"() {
        given:
        testPayment.status = Payment.PaymentStatus.PENDING
        paymentRepository.findById(1L) >> Optional.of(testPayment)

        when:
        paymentService.deletePayment(1L)

        then:
        0 * loanService.updateLoanBalance(_, _)
        1 * paymentRepository.delete(testPayment)
    }

    def "getTotalPaidAmount should return total amount"() {
        given:
        BigDecimal totalAmount = new BigDecimal("2500.00")
        paymentRepository.getTotalPaidAmountByLoan(1L) >> totalAmount

        when:
        BigDecimal result = paymentService.getTotalPaidAmount(1L)

        then:
        result == totalAmount
    }

    def "getTotalPaidAmount should return zero when no amount found"() {
        given:
        paymentRepository.getTotalPaidAmountByLoan(1L) >> null

        when:
        BigDecimal result = paymentService.getTotalPaidAmount(1L)

        then:
        result == BigDecimal.ZERO
    }

    def "getCompletedPaymentCount should return count"() {
        given:
        paymentRepository.countCompletedPaymentsByLoan(1L) >> 5L

        when:
        Long result = paymentService.getCompletedPaymentCount(1L)

        then:
        result == 5L
    }

    def "getPaymentHistory should return payment history"() {
        given:
        List<Payment> payments = [testPayment]
        List<PaymentDto> paymentDtos = [testPaymentDto]

        paymentRepository.findByLoanIdOrderByPaymentDateDesc(1L) >> payments
        paymentMapper.toDtoList(payments) >> paymentDtos

        when:
        List<PaymentDto> result = paymentService.getPaymentHistory(1L)

        then:
        result.size() == 1

        1 * paymentRepository.findByLoanIdOrderByPaymentDateDesc(1L)
    }
}
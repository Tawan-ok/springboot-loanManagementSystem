package com.example.loanManagementSystem.controller

import com.example.loanManagementSystem.dto.CreateLoanRequest
import com.example.loanManagementSystem.dto.LoanDto
import com.example.loanManagementSystem.entity.Loan
import com.example.loanManagementSystem.exception.ResourceNotFoundException
import com.example.loanManagementSystem.service.LoanService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.http.MediaType
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.servlet.MockMvc
import spock.lang.Specification

import java.time.LocalDate

import static org.mockito.ArgumentMatchers.any
import static org.mockito.ArgumentMatchers.anyLong
import static org.mockito.Mockito.when
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

@WebMvcTest(LoanController)
@ContextConfiguration
class LoanControllerSpec extends Specification {

    @Autowired
    MockMvc mockMvc

    @MockBean
    LoanService loanService

    @Autowired
    ObjectMapper objectMapper

    LoanDto testLoanDto
    CreateLoanRequest createLoanRequest

    def setup() {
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

    def "POST /api/v1/loans should create loan successfully"() {
        given:
        when(loanService.createLoan(any(CreateLoanRequest))).thenReturn(testLoanDto)

        when:
        def result = mockMvc.perform(post("/api/v1/loans")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createLoanRequest)))

        then:
        result.andExpect(status().isCreated())
                .andExpect(jsonPath('$.id').value(1L))
                .andExpect(jsonPath('$.userId').value(1L))
                .andExpect(jsonPath('$.loanAmount').value(10000.00))
                .andExpect(jsonPath('$.interestRate').value(5.50))
                .andExpect(jsonPath('$.loanTermMonths').value(24))
                .andExpect(jsonPath('$.status').value("PENDING"))
    }

    def "POST /api/v1/loans should return 400 when validation fails"() {
        given:
        CreateLoanRequest invalidRequest = CreateLoanRequest.builder()
                .userId(null) // required field
                .loanAmount(new BigDecimal("500.00")) // below minimum
                .interestRate(new BigDecimal("-1.00")) // negative
                .loanTermMonths(0) // below minimum
                .build()

        when:
        def result = mockMvc.perform(post("/api/v1/loans")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))

        then:
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value("Validation Failed"))
    }

    def "GET /api/v1/loans/{id} should return loan when found"() {
        given:
        when(loanService.getLoanById(1L)).thenReturn(testLoanDto)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/1"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.id').value(1L))
                .andExpect(jsonPath('$.loanAmount').value(10000.00))
    }

    def "GET /api/v1/loans/{id} should return 404 when loan not found"() {
        given:
        when(loanService.getLoanById(1L))
                .thenThrow(new ResourceNotFoundException("Loan not found with ID: 1"))

        when:
        def result = mockMvc.perform(get("/api/v1/loans/1"))

        then:
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath('$.error').value("Resource Not Found"))
    }

    def "GET /api/v1/loans/user/{userId} should return loans for user"() {
        given:
        List<LoanDto> loans = [testLoanDto]
        when(loanService.getLoansByUserId(1L)).thenReturn(loans)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/user/1"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$').isArray())
                .andExpect(jsonPath('$[0].userId').value(1L))
    }

    def "GET /api/v1/loans/user/{userId}/page should return paginated loans for user"() {
        given:
        Page<LoanDto> loanPage = new PageImpl<>([testLoanDto])
        when(loanService.getLoansByUserId(anyLong(), any())).thenReturn(loanPage)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/user/1/page")
                .param("page", "0")
                .param("size", "10"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.content').isArray())
                .andExpect(jsonPath('$.content[0].userId').value(1L))
    }

    def "GET /api/v1/loans/status/{status} should return loans by status"() {
        given:
        List<LoanDto> loans = [testLoanDto]
        when(loanService.getLoansByStatus(Loan.LoanStatus.PENDING)).thenReturn(loans)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/status/PENDING"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$').isArray())
                .andExpect(jsonPath('$[0].status').value("PENDING"))
    }

    def "GET /api/v1/loans should return all loans with pagination"() {
        given:
        Page<LoanDto> loanPage = new PageImpl<>([testLoanDto])
        when(loanService.getAllLoans(any())).thenReturn(loanPage)

        when:
        def result = mockMvc.perform(get("/api/v1/loans")
                .param("page", "0")
                .param("size", "10"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.content').isArray())
                .andExpect(jsonPath('$.content[0].id').value(1L))
    }

    def "PUT /api/v1/loans/{id}/approve should approve loan successfully"() {
        given:
        LoanDto approvedLoan = testLoanDto.toBuilder()
                .status(Loan.LoanStatus.APPROVED)
                .build()
        when(loanService.approveLoan(1L)).thenReturn(approvedLoan)

        when:
        def result = mockMvc.perform(put("/api/v1/loans/1/approve"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value("APPROVED"))
    }

    def "PUT /api/v1/loans/{id}/reject should reject loan successfully"() {
        given:
        LoanDto rejectedLoan = testLoanDto.toBuilder()
                .status(Loan.LoanStatus.REJECTED)
                .build()
        when(loanService.rejectLoan(1L)).thenReturn(rejectedLoan)

        when:
        def result = mockMvc.perform(put("/api/v1/loans/1/reject"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value("REJECTED"))
    }

    def "PUT /api/v1/loans/{id}/activate should activate loan successfully"() {
        given:
        LoanDto activatedLoan = testLoanDto.toBuilder()
                .status(Loan.LoanStatus.ACTIVE)
                .nextPaymentDate(LocalDate.now().plusMonths(1))
                .build()
        when(loanService.activateLoan(1L)).thenReturn(activatedLoan)

        when:
        def result = mockMvc.perform(put("/api/v1/loans/1/activate"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value("ACTIVE"))
    }

    def "PUT /api/v1/loans/{id}/approve should return 400 when loan cannot be approved"() {
        given:
        when(loanService.approveLoan(1L))
                .thenThrow(new IllegalStateException("Loan is not in pending status"))

        when:
        def result = mockMvc.perform(put("/api/v1/loans/1/approve"))

        then:
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value("Bad Request"))
    }

    def "GET /api/v1/loans/upcoming-payments should return loans with upcoming payments"() {
        given:
        List<LoanDto> loans = [testLoanDto]
        LocalDate date = LocalDate.now().plusDays(7)
        when(loanService.getLoansWithUpcomingPayments(date)).thenReturn(loans)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/upcoming-payments")
                .param("date", date.toString()))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$').isArray())
                .andExpect(jsonPath('$[0].id').value(1L))
    }

    def "GET /api/v1/loans/user/{userId}/total-active-amount should return total active amount"() {
        given:
        BigDecimal totalAmount = new BigDecimal("25000.00")
        when(loanService.getTotalActiveLoanAmount(1L)).thenReturn(totalAmount)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/user/1/total-active-amount"))

        then:
        result.andExpect(status().isOk())
                .andExpect(content().string("25000.00"))
    }

    def "GET /api/v1/loans/user/{userId}/active-count should return active loan count"() {
        given:
        when(loanService.getActiveLoanCount(1L)).thenReturn(3L)

        when:
        def result = mockMvc.perform(get("/api/v1/loans/user/1/active-count"))

        then:
        result.andExpect(status().isOk())
                .andExpect(content().string("3"))
    }
}
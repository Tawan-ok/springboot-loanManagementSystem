package com.example.loanManagementSystem.controller

import com.example.loanManagementSystem.dto.CreateUserRequest
import com.example.loanManagementSystem.dto.UserDto
import com.example.loanManagementSystem.exception.ResourceAlreadyExistsException
import com.example.loanManagementSystem.exception.ResourceNotFoundException
import com.example.loanManagementSystem.service.UserService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.servlet.MockMvc
import spock.lang.Specification

import static org.mockito.ArgumentMatchers.any
import static org.mockito.ArgumentMatchers.anyLong
import static org.mockito.Mockito.doThrow
import static org.mockito.Mockito.when
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

@WebMvcTest(UserController)
@ContextConfiguration
class UserControllerSpec extends Specification {

    @Autowired
    MockMvc mockMvc

    @MockBean
    UserService userService

    @Autowired
    ObjectMapper objectMapper

    UserDto testUserDto
    CreateUserRequest createUserRequest

    def setup() {
        testUserDto = UserDto.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("1234567890")
                .build()

        createUserRequest = CreateUserRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("1234567890")
                .build()
    }

    def "POST /api/v1/users should create user successfully"() {
        given:
        when(userService.createUser(any(CreateUserRequest))).thenReturn(testUserDto)

        when:
        def result = mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createUserRequest)))

        then:
        result.andExpect(status().isCreated())
                .andExpect(jsonPath('$.id').value(1L))
                .andExpect(jsonPath('$.username').value("testuser"))
                .andExpect(jsonPath('$.email').value("test@example.com"))
                .andExpect(jsonPath('$.firstName').value("Test"))
                .andExpect(jsonPath('$.lastName').value("User"))
    }

    def "POST /api/v1/users should return 409 when username already exists"() {
        given:
        when(userService.createUser(any(CreateUserRequest)))
                .thenThrow(new ResourceAlreadyExistsException("Username already exists: testuser"))

        when:
        def result = mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createUserRequest)))

        then:
        result.andExpect(status().isConflict())
                .andExpect(jsonPath('$.error').value("Resource Already Exists"))
                .andExpect(jsonPath('$.message').value("Username already exists: testuser"))
    }

    def "POST /api/v1/users should return 400 when validation fails"() {
        given:
        CreateUserRequest invalidRequest = CreateUserRequest.builder()
                .username("ab") // too short
                .email("invalid-email") // invalid format
                .password("123") // too short
                .firstName("")
                .lastName("")
                .build()

        when:
        def result = mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))

        then:
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value("Validation Failed"))
    }

    def "GET /api/v1/users/{id} should return user when found"() {
        given:
        when(userService.getUserById(1L)).thenReturn(testUserDto)

        when:
        def result = mockMvc.perform(get("/api/v1/users/1"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.id').value(1L))
                .andExpect(jsonPath('$.username').value("testuser"))
    }

    def "GET /api/v1/users/{id} should return 404 when user not found"() {
        given:
        when(userService.getUserById(1L))
                .thenThrow(new ResourceNotFoundException("User not found with ID: 1"))

        when:
        def result = mockMvc.perform(get("/api/v1/users/1"))

        then:
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath('$.error').value("Resource Not Found"))
                .andExpect(jsonPath('$.message').value("User not found with ID: 1"))
    }

    def "GET /api/v1/users/username/{username} should return user when found"() {
        given:
        when(userService.getUserByUsername("testuser")).thenReturn(testUserDto)

        when:
        def result = mockMvc.perform(get("/api/v1/users/username/testuser"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.username').value("testuser"))
    }

    def "GET /api/v1/users/email/{email} should return user when found"() {
        given:
        when(userService.getUserByEmail("test@example.com")).thenReturn(testUserDto)

        when:
        def result = mockMvc.perform(get("/api/v1/users/email/test@example.com"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.email').value("test@example.com"))
    }

    def "GET /api/v1/users should return all users"() {
        given:
        List<UserDto> users = [testUserDto]
        when(userService.getAllUsers()).thenReturn(users)

        when:
        def result = mockMvc.perform(get("/api/v1/users"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$').isArray())
                .andExpect(jsonPath('$[0].id').value(1L))
    }

    def "GET /api/v1/users with name parameter should search users by name"() {
        given:
        List<UserDto> users = [testUserDto]
        when(userService.searchUsersByName("Test")).thenReturn(users)

        when:
        def result = mockMvc.perform(get("/api/v1/users")
                .param("name", "Test"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$').isArray())
                .andExpect(jsonPath('$[0].firstName').value("Test"))
    }

    def "GET /api/v1/users/page should return paginated users"() {
        given:
        Page<UserDto> userPage = new PageImpl<>([testUserDto])
        when(userService.getAllUsers(any())).thenReturn(userPage)

        when:
        def result = mockMvc.perform(get("/api/v1/users/page")
                .param("page", "0")
                .param("size", "10"))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.content').isArray())
                .andExpect(jsonPath('$.content[0].id').value(1L))
    }

    def "PUT /api/v1/users/{id} should update user successfully"() {
        given:
        UserDto updatedUserDto = testUserDto.toBuilder()
                .firstName("Updated")
                .lastName("Name")
                .build()

        when(userService.updateUser(anyLong(), any(UserDto))).thenReturn(updatedUserDto)

        when:
        def result = mockMvc.perform(put("/api/v1/users/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatedUserDto)))

        then:
        result.andExpect(status().isOk())
                .andExpect(jsonPath('$.firstName').value("Updated"))
                .andExpect(jsonPath('$.lastName').value("Name"))
    }

    def "DELETE /api/v1/users/{id} should delete user successfully"() {
        when:
        def result = mockMvc.perform(delete("/api/v1/users/1"))

        then:
        result.andExpect(status().isNoContent())
    }

    def "DELETE /api/v1/users/{id} should return 404 when user not found"() {
        given:
        doThrow(new ResourceNotFoundException("User not found with ID: 1"))
                .when(userService).deleteUser(1L)

        when:
        def result = mockMvc.perform(delete("/api/v1/users/1"))

        then:
        result.andExpect(status().isNotFound())
    }

    def "GET /api/v1/users/exists should check username existence"() {
        given:
        when(userService.existsByUsername("testuser")).thenReturn(true)

        when:
        def result = mockMvc.perform(get("/api/v1/users/exists")
                .param("username", "testuser"))

        then:
        result.andExpect(status().isOk())
                .andExpect(content().string("true"))
    }

    def "GET /api/v1/users/exists should check email existence"() {
        given:
        when(userService.existsByEmail("test@example.com")).thenReturn(false)

        when:
        def result = mockMvc.perform(get("/api/v1/users/exists")
                .param("email", "test@example.com"))

        then:
        result.andExpect(status().isOk())
                .andExpect(content().string("false"))
    }

    def "GET /api/v1/users/exists should return 400 when no parameters provided"() {
        when:
        def result = mockMvc.perform(get("/api/v1/users/exists"))

        then:
        result.andExpect(status().isBadRequest())
    }
}
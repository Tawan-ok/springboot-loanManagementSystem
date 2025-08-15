package com.example.loanManagementSystem.service

import com.example.loanManagementSystem.dto.CreateUserRequest
import com.example.loanManagementSystem.dto.UserDto
import com.example.loanManagementSystem.entity.User
import com.example.loanManagementSystem.exception.ResourceAlreadyExistsException
import com.example.loanManagementSystem.exception.ResourceNotFoundException
import com.example.loanManagementSystem.mapper.UserMapper
import com.example.loanManagementSystem.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.security.crypto.password.PasswordEncoder
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime

class UserServiceSpec extends Specification {

    UserRepository userRepository = Mock()
    UserMapper userMapper = Mock()
    PasswordEncoder passwordEncoder = Mock()

    @Subject
    UserService userService = new UserService(userRepository, userMapper, passwordEncoder)

    User testUser
    UserDto testUserDto
    CreateUserRequest createUserRequest

    def setup() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("hashedpassword")
                .firstName("Test")
                .lastName("User")
                .phoneNumber("1234567890")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build()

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

    def "createUser should create user successfully"() {
        given:
        userRepository.existsByUsername(_) >> false
        userRepository.existsByEmail(_) >> false
        userMapper.toEntity(_) >> testUser
        passwordEncoder.encode(_) >> "hashedpassword"
        userRepository.save(_) >> testUser
        userMapper.toDto(_) >> testUserDto

        when:
        UserDto result = userService.createUser(createUserRequest)

        then:
        result != null
        result.username == "testuser"
        result.email == "test@example.com"

        1 * userRepository.existsByUsername("testuser")
        1 * userRepository.existsByEmail("test@example.com")
        1 * passwordEncoder.encode("password123")
        1 * userRepository.save(_)
    }

    def "createUser should throw exception when username already exists"() {
        given:
        userRepository.existsByUsername(_) >> true

        when:
        userService.createUser(createUserRequest)

        then:
        ResourceAlreadyExistsException ex = thrown()
        ex.message.contains("Username already exists")

        0 * userRepository.save(_)
    }

    def "createUser should throw exception when email already exists"() {
        given:
        userRepository.existsByUsername(_) >> false
        userRepository.existsByEmail(_) >> true

        when:
        userService.createUser(createUserRequest)

        then:
        ResourceAlreadyExistsException ex = thrown()
        ex.message.contains("Email already exists")

        0 * userRepository.save(_)
    }

    def "getUserById should return user when found"() {
        given:
        userRepository.findById(1L) >> Optional.of(testUser)
        userMapper.toDto(testUser) >> testUserDto

        when:
        UserDto result = userService.getUserById(1L)

        then:
        result != null
        result.id == 1L
        result.username == "testuser"
    }

    def "getUserById should throw exception when user not found"() {
        given:
        userRepository.findById(1L) >> Optional.empty()

        when:
        userService.getUserById(1L)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("User not found with ID: 1")
    }

    def "getUserByUsername should return user when found"() {
        given:
        userRepository.findByUsername("testuser") >> Optional.of(testUser)
        userMapper.toDto(testUser) >> testUserDto

        when:
        UserDto result = userService.getUserByUsername("testuser")

        then:
        result != null
        result.username == "testuser"
    }

    def "getUserByEmail should return user when found"() {
        given:
        userRepository.findByEmail("test@example.com") >> Optional.of(testUser)
        userMapper.toDto(testUser) >> testUserDto

        when:
        UserDto result = userService.getUserByEmail("test@example.com")

        then:
        result != null
        result.email == "test@example.com"
    }

    def "getAllUsers should return list of users"() {
        given:
        List<User> users = [testUser]
        List<UserDto> userDtos = [testUserDto]

        userRepository.findAll() >> users
        userMapper.toDtoList(users) >> userDtos

        when:
        List<UserDto> result = userService.getAllUsers()

        then:
        result.size() == 1
        result[0].username == "testuser"
    }

    def "getAllUsers with pagination should return page of users"() {
        given:
        Pageable pageable = PageRequest.of(0, 10)
        Page<User> userPage = new PageImpl<>([testUser])

        userRepository.findAll(pageable) >> userPage
        userMapper.toDto(testUser) >> testUserDto

        when:
        Page<UserDto> result = userService.getAllUsers(pageable)

        then:
        result.content.size() == 1
        result.content[0].username == "testuser"
    }

    def "searchUsersByName should return users matching name"() {
        given:
        String searchName = "Test"
        List<User> users = [testUser]
        List<UserDto> userDtos = [testUserDto]

        userRepository.findByNameContaining(searchName) >> users
        userMapper.toDtoList(users) >> userDtos

        when:
        List<UserDto> result = userService.searchUsersByName(searchName)

        then:
        result.size() == 1
        result[0].firstName == "Test"
    }

    def "updateUser should update user successfully"() {
        given:
        UserDto updateDto = UserDto.builder()
                .username("updateduser")
                .email("updated@example.com")
                .firstName("Updated")
                .lastName("User")
                .build()

        userRepository.findById(1L) >> Optional.of(testUser)
        userRepository.existsByUsername("updateduser") >> false
        userRepository.existsByEmail("updated@example.com") >> false
        userRepository.save(_) >> testUser
        userMapper.toDto(_) >> updateDto

        when:
        UserDto result = userService.updateUser(1L, updateDto)

        then:
        result != null

        1 * userMapper.updateEntityFromDto(updateDto, testUser)
        1 * userRepository.save(testUser)
    }

    def "updateUser should throw exception when user not found"() {
        given:
        UserDto updateDto = UserDto.builder().username("updateduser").build()
        userRepository.findById(1L) >> Optional.empty()

        when:
        userService.updateUser(1L, updateDto)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("User not found with ID: 1")

        0 * userRepository.save(_)
    }

    def "updateUser should throw exception when username already exists for different user"() {
        given:
        UserDto updateDto = UserDto.builder()
                .username("existinguser")
                .email("test@example.com")
                .build()

        userRepository.findById(1L) >> Optional.of(testUser)
        userRepository.existsByUsername("existinguser") >> true

        when:
        userService.updateUser(1L, updateDto)

        then:
        ResourceAlreadyExistsException ex = thrown()
        ex.message.contains("Username already exists")

        0 * userRepository.save(_)
    }

    def "deleteUser should delete user successfully"() {
        given:
        userRepository.findById(1L) >> Optional.of(testUser)

        when:
        userService.deleteUser(1L)

        then:
        1 * userRepository.delete(testUser)
    }

    def "deleteUser should throw exception when user not found"() {
        given:
        userRepository.findById(1L) >> Optional.empty()

        when:
        userService.deleteUser(1L)

        then:
        ResourceNotFoundException ex = thrown()
        ex.message.contains("User not found with ID: 1")

        0 * userRepository.delete(_)
    }

    def "existsByUsername should return #expected when username #condition"() {
        given:
        userRepository.existsByUsername("testuser") >> exists

        when:
        boolean result = userService.existsByUsername("testuser")

        then:
        result == expected

        where:
        exists | expected | condition
        true   | true     | "exists"
        false  | false    | "does not exist"
    }

    def "existsByEmail should return #expected when email #condition"() {
        given:
        userRepository.existsByEmail("test@example.com") >> exists

        when:
        boolean result = userService.existsByEmail("test@example.com")

        then:
        result == expected

        where:
        exists | expected | condition
        true   | true     | "exists"
        false  | false    | "does not exist"
    }
}
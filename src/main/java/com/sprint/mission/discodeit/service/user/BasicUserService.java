package com.sprint.mission.discodeit.service.user;

import com.nimbusds.jwt.JWTClaimsSet;
import com.sprint.mission.discodeit.common.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.common.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.dto.auth.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentCreateRequestDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserIdRequestDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.user.data.UserDto;
import com.sprint.mission.discodeit.entity.base.TokenType;
import com.sprint.mission.discodeit.entity.binarycontent.BinaryContent;
import com.sprint.mission.discodeit.entity.user.User;
import com.sprint.mission.discodeit.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.event.BinaryContentEventPublisher;
import com.sprint.mission.discodeit.exception.user.UserDuplicateEmailException;
import com.sprint.mission.discodeit.exception.user.UserDuplicateNameException;
import com.sprint.mission.discodeit.exception.user.UserUnauthorizedException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.auth.AuthService;
import com.sprint.mission.discodeit.service.binarycontent.BinaryContentValidator;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicUserService implements UserService {
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final UserValidator userValidator;
    private final BinaryContentValidator binaryContentValidator;
    private final UserMapper userMapper;
    private final BinaryContentStorage binaryContentStorage;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtRegistry jwtRegistry;
    private final BinaryContentEventPublisher binaryContentEventPublisher;

    @Override
    @Transactional
    public User save(
            UserCreateRequest requestDto,
            BinaryContentCreateRequestDto profileCreateRequest
    ) {
        boolean hasDuplicateName = userRepository.existsByUsername(requestDto.username());
        boolean hasDuplicateEmail = userRepository.existsByEmail(requestDto.email());

        // 이름 중복 검증
        if (hasDuplicateName) {
            log.warn("사용자 생성 실패 : 중복 이름");
            throw new UserDuplicateNameException(Map.of("요청 이름", requestDto.username()));
        }
        // 이메일 중복 검증
        if (hasDuplicateEmail) {
            log.warn("사용자 생성 실패 : 중복 이메일");
            throw new UserDuplicateEmailException(Map.of("요청 이메일", requestDto.username()));
        }

        String encoded = passwordEncoder.encode(requestDto.password());
        User savedUser = requestDto.toEntity(encoded); // 저장될 User Entity

        // 프로필 있으면 생성 후 UUID 반환
        BinaryContent profile = Optional.ofNullable(profileCreateRequest)
                .map((profileRequest) -> {
                    log.info("프로필 생성");
                    BinaryContent binaryContent = profileRequest.toEntity();
                    BinaryContent savedContent = binaryContentRepository.save(binaryContent);
//                    binaryContentStorage.put(savedContent.getId(), profileRequest.bytes())
                    binaryContentEventPublisher.publish(new BinaryContentCreatedEvent(savedContent.getId(), profileRequest.bytes()));
                    return savedContent;
                }).orElse(null);

        savedUser.updateProfile(profile); // 프로필 ID 업데이트
        log.info("사용자 생성");
        userRepository.save(savedUser); // 저장


        return savedUser;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto find(UserIdRequestDto requestDto) {
        User currentUser = userValidator.getOrThrow(requestDto.getId());

        return userMapper.toDto(currentUser, authService.isOnline(requestDto.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        List<User> users = userRepository.findAll();
        return users.stream()
                .map(user -> userMapper.toDto(user, authService.isOnline(user.getId())))
                .toList();
    }

    @Override
    @Transactional
    public UserDto update(
            UserIdRequestDto userId, UserUpdateRequest userUpdateRequest,
            BinaryContentCreateRequestDto profileCreateRequest
    ) {
        User currentUser = userValidator.getOrThrow(userId.getId());

        boolean hasDuplicateName = userRepository.existsByUsername(userUpdateRequest.newUsername());

        boolean hasDuplicateEmail = userRepository.existsByEmail(userUpdateRequest.newEmail());

        // 이름 중복 검증
        if (hasDuplicateName) {
            log.warn("사용자 수정 실패 : 중복 이름");
            throw new UserDuplicateNameException(Map.of("요쳥 이름", userUpdateRequest.newUsername()));
        }
        // 이메일 중복 검증
        if (hasDuplicateEmail) {
            log.warn("사용자 수정 실패 : 중복 이메일");
            throw new UserDuplicateEmailException(Map.of("요청 이메일", userUpdateRequest.newEmail()));
        }

        String encoded = passwordEncoder.encode(userUpdateRequest.newPassword());
        currentUser.update(userUpdateRequest.newUsername(), userUpdateRequest.newEmail(), encoded);

        // 새로운 프로필 데이터가 들어오면 기존 프로필 데이터 삭제 -> 신규 프로필 저장 -> User 엔티티 연계
        Optional.ofNullable(profileCreateRequest)
                .ifPresent(profileCommand -> {
                    // 이미 프로필이 있다면 제거
                    log.info("사용자 수정 - 기존 프로필 이미지 제거");
                    Optional.ofNullable(currentUser.getProfile())
                            .ifPresent(content -> {
                                binaryContentValidator.getOrThrow(content.getId());
                                binaryContentStorage.delete(content.getId());
                                binaryContentRepository.delete(content);
                            });

                    // 프로필 저장
                    log.info("사용자 수정 - 신규 프로필 이미지 생성");
                    BinaryContent binaryContent = profileCommand.toEntity();
                    binaryContentRepository.save(binaryContent);
                    binaryContentEventPublisher.publish(new BinaryContentCreatedEvent(binaryContent.getId(), profileCommand.bytes()));
//                    binaryContentStorage.put(binaryContent.getId(), profileCommand.bytes());

                    currentUser.updateProfile(binaryContent);
                });

        return userMapper.toDto(currentUser, authService.isOnline(currentUser.getId()));
    }

    @Override
    @Transactional
    public void delete(UserIdRequestDto requestDto) {
        User deleteUser = userValidator.getOrThrow(requestDto.getId());

        Optional.ofNullable(deleteUser.getProfile())
                .ifPresent(binaryContent -> {
                    log.info("사용자 프로필 삭제");
                    UUID deletedId = binaryContent.getId();
                    binaryContentStorage.delete(deletedId);
                    binaryContentRepository.delete(binaryContent);
                });

        log.info("사용자 삭제");
        userRepository.delete(deleteUser); // 유저 삭제
    }

    @Override
    @Transactional
    public UserDto updateUserRole(UserRoleUpdateRequest request) {

        User entity = userValidator.getOrThrow(request.userId());

        entity.updateRole(request.newRole());

        jwtRegistry.invalidateJwtInformationByUserId(entity.getId());

        return userMapper.toDto(entity, authService.isOnline(entity.getId()));
    }

    @Override
    @Transactional
    public JwtInformation reissueAccessToken(String refreshToken) {
        // 1. 레지스트리에 활성 상태인지 확인 (로그아웃·권한 변경·다른 기기 로그인으로 무효화된 토큰 차단)
        if (!jwtRegistry.hasActiveJwtInformationByRefreshToken(refreshToken)) {
            throw new UserUnauthorizedException(Map.of("reason", "잘못된 토큰입니다."));
        }

        // 2. 리프레시 토큰 검증 (서명·만료·타입)
        JWTClaimsSet claims;
        try {
            claims = jwtTokenProvider.getClaims(refreshToken, TokenType.REFRESH_TOKEN);
        } catch (IllegalArgumentException e) {
            throw new UserUnauthorizedException(Map.of("reason", e.getMessage()));
        }

        // 3. 사용자 조회
        User user = userRepository.findByUsername(claims.getSubject())
                .orElseThrow(() -> new UserUnauthorizedException(Map.of("reason", "사용자 없음")));

        // 4. 새 액세스 토큰 발급
        String accessToken = jwtTokenProvider.generateAccessToken(user.getUsername(), user.getRole().name());
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getUsername(), user.getRole().name());
        UserDto userDto = userMapper.toDto(user, true);

        // 5. 레지스트리 정보 교체 및 응답
        JwtInformation jwtInformation = JwtInformation.of(userDto, accessToken, newRefreshToken);
        jwtRegistry.rotateJwtInformation(refreshToken, jwtInformation);


        return JwtInformation.of(userDto, accessToken, newRefreshToken);
    }
}

package com.sprint.mission.discodeit.common.security.jwt;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;


/**
 * JWT 발급 정보를 메모리에 보관하는 레지스트리
 * - 키: 사용자 ID / 값: 해당 사용자의 토큰 정보 Queue
 * - 동시 로그인 수는 maxActiveJwtCount로 제한
 * - 메모리 저장이라 서버 재시작 시 초기화됨
 */
@Component
@RequiredArgsConstructor
public class InMemoryJwtRegistry implements JwtRegistry {

    // 여러 요청(스레드)이 동시에 접근하므로 ConcurrentHashMap 사용
    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();


    // 사용자당 최대 동시 로그인 수
    private final int maxActiveJwtCount = 1;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 로그인 성공 시 토큰 정보 등록
     * 최대 동시 로그인 수를 넘으면 오래된 토큰부터 제거
     * compute 사용 → 같은 사용자의 동시 요청에도 안전
     */
    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        UUID userId = jwtInformation.getId();

        origin.compute(userId, (id, queue) -> {
            // 첫 로그인이면 Queue 생성
            if (queue == null) {
                queue = new ConcurrentLinkedQueue<>();
            }
            // 넘치면 오래된 거 제거 → 새 거 추가
            while (queue.size() >= maxActiveJwtCount) {
                queue.poll();
            }

            queue.add(jwtInformation);
            return queue;
        });
    }

    /**
     * 해당 사용자의 모든 토큰 정보 삭제 (로그아웃, 권한 변경 시)
     */
    @Override
    public void invalidateJwtInformationByUserId(UUID userId) {
        origin.remove(userId);
    }

    /**
     * 해당 사용자에게 활성 토큰이 하나라도 있는지 확인
     */
    @Override
    public boolean hasActiveJwtInformationByUserId(UUID userId) {
        Queue<JwtInformation> queue = origin.get(userId);

        // queue가 null이면 && 뒤는 실행 안 됨 → NPE 방지
        return queue != null && !queue.isEmpty();
    }

    /**
     * 액세스 토큰이 레지스트리에 있는지 확인 (필터에서 사용)
     * 서명/만료 검증은 JwtTokenProvider 담당, 여기선 등록 여부만 확인
     */
    @Override
    public boolean hasActiveJwtInformationByAccessToken(UUID userId, String accessToken) {
        Queue<JwtInformation> queue = origin.get(userId);
        return queue != null && queue.stream()
                .anyMatch(info -> info.accessToken().equals(accessToken));
    }

    /**
     * 리프레시 토큰이 레지스트리에 있는지 확인
     */
    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return origin.values().stream()
                .flatMap(Queue::stream)
                .anyMatch(info -> info.refreshToken().equals(refreshToken));
    }

    /**
     * 토큰 재발급 시 로테이션
     * 리프레시 토큰이 일치하는 기존 정보를 새 정보로 교체 (재발급된 액세스 토큰 반영)
     * 호출 전에 hasActiveJwtInformationByRefreshToken으로 존재 여부를 먼저 확인할 것
     */
    @Override
    public void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        UUID userId = newJwtInformation.getId();
        origin.compute(userId, (id, queue) -> {
            if (queue == null) {
                return null;   // 이미 무효화된 사용자면 아무것도 하지 않음
            }
            // 기존 토큰이 있었을 때만 새 토큰으로 교체
            if (queue.removeIf(info -> info.refreshToken().equals(refreshToken))) {
                queue.add(newJwtInformation);
            }
            return queue;
        });
    }

    /**
     * 리프레시 토큰이 만료된 정보 정리 (주기적으로 실행)
     * 액세스 토큰이 만료돼도 리프레시 토큰이 살아있으면 재발급에 필요하므로 리프레시 기준으로 판단
     */
    @Override
    @Scheduled(fixedDelay = 1000 * 60 * 5)
    public void clearExpiredJwtInformation() {
        for (UUID userId : origin.keySet()) {
            origin.computeIfPresent(userId, (id, queue) -> {
                // 서명/만료 검증 실패한 토큰 정보 제거
                queue.removeIf(info -> !jwtTokenProvider.validateToken(info.refreshToken()));
                return queue.isEmpty() ? null : queue;  // 비면 키 삭제
            });
        }
    }
}

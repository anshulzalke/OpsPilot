package com.opspilot.security;

import com.opspilot.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TokenRevocationService {

    private final RefreshTokenRepository refreshTokenRepository;

    public TokenRevocationService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamilyNow(String tokenFamily) {
        refreshTokenRepository.revokeFamily(tokenFamily, Instant.now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeAllForUserNow(Long userId) {
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }
}

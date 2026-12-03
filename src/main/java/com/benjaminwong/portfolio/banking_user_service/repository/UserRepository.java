package com.benjaminwong.portfolio.banking_user_service.repository;

import com.benjaminwong.portfolio.entity.UserEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface UserRepository extends ReactiveCrudRepository<UserEntity, Long> {
    @Query("SELECT * FROM users ORDER BY id OFFSET :offset ROWS FETCH NEXT :limit ROWS ONLY")
    Flux<UserEntity> findPaginated(int offset, int limit);
}

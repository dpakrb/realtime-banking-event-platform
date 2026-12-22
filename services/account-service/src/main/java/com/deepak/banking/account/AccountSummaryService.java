package com.deepak.banking.account;

import java.time.Duration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/**
 * CQRS read side for account summaries.
 *
 * <p>Writes (debits, credits, reservations) go to the account service's
 * database and emit events; this query service serves the denormalized
 * {@link AccountSummary} read model, which a Kafka consumer keeps up to
 * date. Reads use the cache-aside pattern against Redis: check the cache,
 * on a miss load from the read-model store and populate the cache with a
 * short TTL. Balance-changing events evict the key so the next read
 * reloads fresh state.
 */
@Service
public class AccountSummaryService {

    private static final Duration CACHE_TTL = Duration.ofSeconds(30);

    private final AccountSummaryRepository summaries;
    private final RedisTemplate<String, AccountSummary> redis;

    public AccountSummaryService(AccountSummaryRepository summaries,
                                 RedisTemplate<String, AccountSummary> redis) {
        this.summaries = summaries;
        this.redis = redis;
    }

    public AccountSummary getSummary(String accountId) {
        String key = cacheKey(accountId);

        AccountSummary cached = redis.opsForValue().get(key);
        if (cached != null) {
            return cached;
        }

        AccountSummary summary = summaries.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        redis.opsForValue().set(key, summary, CACHE_TTL);
        return summary;
    }

    /** Called by the event consumer whenever an account balance changes. */
    public void evict(String accountId) {
        redis.delete(cacheKey(accountId));
    }

    private String cacheKey(String accountId) {
        return "account-summary:" + accountId;
    }
}

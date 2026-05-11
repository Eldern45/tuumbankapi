package com.tuum.bankapi.account;

import com.tuum.bankapi.account.model.Balance;
import com.tuum.bankapi.account.model.Currency;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Mapper
public interface BalanceMapper {

    @Insert("""
            INSERT INTO balance (account_id, currency, available)
            VALUES (#{accountId}, #{currency}, #{available})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(Balance balance);

    @Select("""
            SELECT id, account_id, currency, available, created_at, updated_at
            FROM balance
            WHERE account_id = #{accountId}
            ORDER BY currency
            """)
    List<Balance> findByAccountId(@Param("accountId") UUID accountId);

    @Select("""
            SELECT id, account_id, currency, available, created_at, updated_at
            FROM balance
            WHERE account_id = #{accountId} AND currency = #{currency}
            FOR UPDATE
            """)
    Optional<Balance> selectForUpdate(@Param("accountId") UUID accountId,
                                       @Param("currency") Currency currency);

    @Update("""
            UPDATE balance
            SET available = #{available}, updated_at = now()
            WHERE id = #{id}
            """)
    int updateAvailable(@Param("id") UUID id, @Param("available") BigDecimal available);
}

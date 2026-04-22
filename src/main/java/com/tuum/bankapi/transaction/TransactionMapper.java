package com.tuum.bankapi.transaction;

import com.tuum.bankapi.transaction.model.Transaction;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface TransactionMapper {

    @Insert("""
            INSERT INTO transaction (account_id, currency, amount, direction, description, balance_after)
            VALUES (#{accountId}, #{currency}, #{amount}, #{direction}, #{description}, #{balanceAfter})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(Transaction tx);

    @Select("""
            SELECT id, account_id, currency, amount, direction, description, balance_after, created_at
            FROM transaction
            WHERE account_id = #{accountId}
            ORDER BY created_at ASC
            """)
    List<Transaction> findByAccountId(@Param("accountId") UUID accountId);
}

package com.tuum.bankapi.account;

import com.tuum.bankapi.account.model.Account;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;
import java.util.UUID;

@Mapper
public interface AccountMapper {

    @Insert("""
            INSERT INTO account (customer_id, country)
            VALUES (#{customerId}, #{country})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(Account account);

    @Select("""
            SELECT id, customer_id, country, created_at
            FROM account
            WHERE id = #{id}
            """)
    Optional<Account> findById(@Param("id") UUID id);
}

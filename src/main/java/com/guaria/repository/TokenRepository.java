package com.guaria.repository;

import com.guaria.domain.Token;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenRepository extends JpaRepository<Token, Integer> {

    Optional<Token> findByValorAndTipo(String valor, Token.Tipo tipo);
}

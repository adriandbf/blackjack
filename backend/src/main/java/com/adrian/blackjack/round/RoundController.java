package com.adrian.blackjack.round;

import com.adrian.blackjack.api.ActionRequest;
import com.adrian.blackjack.api.DealRequest;
import com.adrian.blackjack.api.RoundDto;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/players/{playerId}/rounds")
public class RoundController {

    private final RoundService service;

    public RoundController(RoundService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoundDto deal(@PathVariable UUID playerId, @Valid @RequestBody DealRequest request) {
        return service.deal(playerId, request.bet());
    }

    @GetMapping("/active")
    public ResponseEntity<RoundDto> active(@PathVariable UUID playerId) {
        return service.active(playerId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/{roundId}/actions")
    public RoundDto act(@PathVariable UUID playerId, @PathVariable UUID roundId,
                        @Valid @RequestBody ActionRequest request) {
        return service.act(playerId, roundId, request.action(), request.expectedVersion());
    }
}

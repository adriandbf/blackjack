package com.adrian.blackjack.player;

import com.adrian.blackjack.api.PlayerDto;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/players")
public class PlayerController {

    private final PlayerService service;

    public PlayerController(PlayerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlayerDto create() {
        return service.create();
    }

    @GetMapping("/{id}")
    public PlayerDto get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/refill")
    public PlayerDto refill(@PathVariable UUID id) {
        return service.refill(id);
    }
}

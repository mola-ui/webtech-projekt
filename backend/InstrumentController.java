package de.htwberlin.webtech.backend;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/instruments")
@CrossOrigin(origins = "*")
public class InstrumentController {

    private final InstrumentRepository repository;

    public InstrumentController(InstrumentRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<Instrument> createInstrument(@RequestBody Instrument request) {
        if (request.getSymbol() == null || request.getSymbol().isBlank()
                || request.getName() == null || request.getName().isBlank()
                || request.getType() == null || request.getType().isBlank()
                || request.getPrice() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "symbol, name, type und price sind Pflichtfelder"
            );
        }

        request.setId(null);
        Instrument saved = repository.save(request);
        return ResponseEntity
                .created(URI.create("/api/instruments/" + saved.getId()))
                .body(saved);
    }
}

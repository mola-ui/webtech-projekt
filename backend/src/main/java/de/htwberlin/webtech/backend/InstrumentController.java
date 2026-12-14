package de.htwberlin.webtech.backend;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    @GetMapping
    public List<Instrument> getInstruments() {
        List<Instrument> stored = repository.findAll();
        if (!stored.isEmpty()) {
            return stored;
        }

        List<Instrument> fallback = new ArrayList<>();
        fallback.add(buildFallbackInstrument("AAPL", "Apple", "Stock", 227.45, "Yahoo Finance"));
        fallback.add(buildFallbackInstrument("VWCE", "Vanguard All-World ETF", "ETF", 132.18, "Xetra"));
        fallback.add(buildFallbackInstrument("BTC", "Bitcoin", "Crypto", 67420.50, "CoinGecko"));
        fallback.add(buildFallbackInstrument("EURUSD", "Euro / US Dollar", "Pair", 1.08, "ECB"));
        return fallback;
    }

    @PostMapping
    public ResponseEntity<Instrument> createInstrument(@RequestBody Instrument request) {
        validateInstrument(request);
        request.setId(null);
        Instrument saved = repository.save(request);
        return ResponseEntity
                .created(URI.create("/api/instruments/" + saved.getId()))
                .body(saved);
    }

    @PutMapping("/{id}")
    public Instrument updateInstrument(@PathVariable Long id, @RequestBody Instrument request) {
        validateInstrument(request);
        Instrument existing = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Instrument mit ID " + id + " nicht gefunden"
                ));

        existing.setSymbol(request.getSymbol().trim());
        existing.setName(request.getName().trim());
        existing.setType(request.getType().trim());
        existing.setPrice(request.getPrice());
        existing.setSource(request.getSource() != null ? request.getSource().trim() : null);
        return repository.save(existing);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteInstrument(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Instrument mit ID " + id + " nicht gefunden"
            );
        }
        repository.deleteById(id);
    }

    private void validateInstrument(Instrument request) {
        if (request == null
                || request.getSymbol() == null || request.getSymbol().isBlank()
                || request.getName() == null || request.getName().isBlank()
                || request.getType() == null || request.getType().isBlank()
                || request.getPrice() == null
                || Double.isNaN(request.getPrice())
                || Double.isInfinite(request.getPrice())
                || request.getPrice() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "symbol, name, type sind Pflichtfelder und price muss größer als 0 sein"
            );
        }
    }

    private Instrument buildFallbackInstrument(
            String symbol,
            String name,
            String type,
            double price,
            String source
    ) {
        Instrument item = new Instrument();
        item.setSymbol(symbol);
        item.setName(name);
        item.setType(type);
        item.setPrice(price);
        item.setSource(source);
        return item;
    }
}

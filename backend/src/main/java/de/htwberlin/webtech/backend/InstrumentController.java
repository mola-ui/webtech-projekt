package de.htwberlin.webtech.backend;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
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
public List<Instrument> getInstruments(
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String q,
        @RequestParam(required = false, defaultValue = "false") boolean watchlistOnly
) {
    return repository.findAll().stream()
            .filter(item -> matchesType(item, type))
            .filter(item -> matchesQuery(item, q))
            .filter(item -> !watchlistOnly || item.isWatchlist())
            .toList();
}


    @PostMapping
    public ResponseEntity<Instrument> createInstrument(@RequestBody Instrument request) {
        validateInstrument(request);

        Instrument entity = new Instrument();
        entity.setSymbol(request.getSymbol().trim().toUpperCase(Locale.ROOT));
        entity.setName(request.getName().trim());
        entity.setType(request.getType().trim());
        entity.setPrice(request.getPrice());
        entity.setSource(normalizeSource(request.getSource()));
        entity.setWatchlist(request.isWatchlist());

        Instrument saved = repository.save(entity);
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

        existing.setSymbol(request.getSymbol().trim().toUpperCase(Locale.ROOT));
        existing.setName(request.getName().trim());
        existing.setType(request.getType().trim());
        existing.setPrice(request.getPrice());
        existing.setSource(normalizeSource(request.getSource()));
        existing.setWatchlist(request.isWatchlist());

        return repository.save(existing);
    }

    @PatchMapping("/{id}/watchlist")
    public Instrument toggleWatchlist(@PathVariable Long id) {
        Instrument existing = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Instrument mit ID " + id + " nicht gefunden"
                ));

        existing.setWatchlist(!existing.isWatchlist());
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
                    "symbol, name, type sind Pflichtfelder und price muss groesser als 0 sein"
            );
        }
    }

    private String normalizeSource(String source) {
        if (source == null || source.isBlank()) {
            return "Manuell";
        }
        return source.trim();
    }

    private boolean matchesType(Instrument item, String type) {
        if (type == null || type.isBlank() || type.equalsIgnoreCase("ALL")) {
            return true;
        }
        return item.getType() != null && item.getType().equalsIgnoreCase(type.trim());
    }

    private boolean matchesQuery(Instrument item, String q) {
        if (q == null || q.isBlank()) {
            return true;
        }
        String needle = q.trim().toLowerCase(Locale.ROOT);
        return containsIgnoreCase(item.getSymbol(), needle)
                || containsIgnoreCase(item.getName(), needle)
                || containsIgnoreCase(item.getSource(), needle);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private List<Instrument> buildFallbackInstruments() {
        List<Instrument> fallback = new ArrayList<>();
        fallback.add(new Instrument("AAPL", "Apple", "Stock", 227.45, "Yahoo Finance", true));
        fallback.add(new Instrument("VWCE", "Vanguard All-World ETF", "ETF", 132.18, "Xetra", false));
        fallback.add(new Instrument("BTC", "Bitcoin", "Crypto", 67420.50, "CoinGecko", true));
        fallback.add(new Instrument("EURUSD", "Euro / US Dollar", "Pair", 1.08, "ECB", false));
        return fallback;
    }

    @GetMapping("/{id}")
public Instrument getInstrumentById(@PathVariable Long id) {
    return findOrThrow(id);
}

@PatchMapping("/{id}")
public Instrument patchInstrument(@PathVariable Long id, @RequestBody Instrument request) {
    Instrument existing = findOrThrow(id);

    if (request == null) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body darf nicht leer sein");
    }

    if (request.getSymbol() != null) {
        if (request.getSymbol().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "symbol darf nicht leer sein");
        }
        existing.setSymbol(request.getSymbol().trim().toUpperCase(Locale.ROOT));
    }

    if (request.getName() != null) {
        if (request.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name darf nicht leer sein");
        }
        existing.setName(request.getName().trim());
    }

    if (request.getType() != null) {
        if (request.getType().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "type darf nicht leer sein");
        }
        existing.setType(request.getType().trim());
    }

    if (request.getPrice() != null) {
        if (Double.isNaN(request.getPrice())
                || Double.isInfinite(request.getPrice())
                || request.getPrice() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "price muss groesser als 0 sein"
            );
        }
        existing.setPrice(request.getPrice());
    }

    if (request.getSource() != null) {
        existing.setSource(normalizeSource(request.getSource()));
    }

    return repository.save(existing);
}

private Instrument findOrThrow(Long id) {
    return repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Instrument mit ID " + id + " nicht gefunden"
            ));
}

}

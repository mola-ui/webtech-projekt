//package de.htwberlin.webtech.backend;

//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RestController;

//import java.util.ArrayList;
//import java.util.List;

//@RestController
//public class InstrumentController {

  //  @GetMapping("/instruments")
    //public List<Instrument> getInstruments() {
      //  List<Instrument> list = new ArrayList<>();
        //list.add(new Instrument(1L, "AAPL", "Apple", "Stock", 227.45, "Yahoo Finance"));
       // list.add(new Instrument(2L, "VWCE", "Vanguard All-World ETF", "ETF", 132.18, "Xetra"));
       // list.add(new Instrument(3L, "BTC", "Bitcoin", "Crypto", 67420.50, "CoinGecko"));
       // list.add(new Instrument(4L, "EURUSD", "Euro / US Dollar", "Pair", 1.08, "ECB"));
       // return list;
   // }
//}


package de.htwberlin.webtech.backend;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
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

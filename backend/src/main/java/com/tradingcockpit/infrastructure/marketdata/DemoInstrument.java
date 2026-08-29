package com.tradingcockpit.infrastructure.marketdata;

import com.tradingcockpit.application.port.InstrumentDescriptor;

import java.math.BigDecimal;
import java.util.List;

/**
 * A demo instrument. The symbols are intentionally fictional so nobody confuses the generated
 * price history with the real listing of a company.
 */
public record DemoInstrument(
        String symbol,
        String name,
        String exchange,
        String currency,
        String assetType,
        BigDecimal basePrice,
        boolean index
) {

    public InstrumentDescriptor toDescriptor() {
        return new InstrumentDescriptor(symbol, name, exchange, currency, assetType, BigDecimal.valueOf(0.01));
    }

    public static List<DemoInstrument> defaultUniverse() {
        return List.of(
                new DemoInstrument("DEMO-IDX", "Demo Composite Index", "DEMOEX", "USD", "INDEX",
                        BigDecimal.valueOf(4200), true),
                new DemoInstrument("DEMO-TECH", "Demo Technology Index", "DEMOEX", "USD", "INDEX",
                        BigDecimal.valueOf(15800), true),
                new DemoInstrument("DEMO-SMALL", "Demo Small Cap Index", "DEMOEX", "USD", "INDEX",
                        BigDecimal.valueOf(1900), true),
                new DemoInstrument("ACME", "Acme Robotics Corp.", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(185.20), false),
                new DemoInstrument("BOLT", "Bolt Energy Ltd.", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(42.75), false),
                new DemoInstrument("CIRR", "Cirrus Cloud Systems", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(97.40), false),
                new DemoInstrument("DUNE", "Dune Materials Inc.", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(23.10), false),
                new DemoInstrument("EVER", "Evergreen Foods", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(61.85), false),
                new DemoInstrument("FLUX", "Flux Semiconductors", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(312.60), false),
                new DemoInstrument("GRID", "Grid Utilities Group", "DEMOEX", "USD", "STOCK",
                        BigDecimal.valueOf(78.30), false));
    }
}
